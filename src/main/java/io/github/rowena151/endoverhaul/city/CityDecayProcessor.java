package io.github.rowena151.endoverhaul.city;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Ages a Decaying City as it is placed (docs/10), the way centuries would ({@link CityRuin}, {@link CitySettle}):
 * sheltered quarters stand nearly whole while ruined ones have lost their towers' tops along a slanting break;
 * breaches open in connected blobs with crumbled edges, and the stone over them has followed them down; what fell
 * lies in heaps on the floors below; light gets in and the End's plants take the floors and hang from broken
 * ceilings; the lights (end rods, stained glass) are mostly gone. Purpur keeps its shape as it crumbles. Rolls come
 * from the world seed and the position, so overlapping chunks agree.
 */
public class CityDecayProcessor extends StructureProcessor {
    public static final MapCodec<CityDecayProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.LONG.fieldOf("seed").forGetter(p -> p.seed),
            Codec.floatRange(0, 1).fieldOf("crumble").forGetter(p -> p.crumble),
            Codec.floatRange(0, 1).fieldOf("holes").forGetter(p -> p.holes),
            Codec.floatRange(0, 10).fieldOf("trim_holes").forGetter(p -> p.trimHoles),
            Codec.floatRange(0, 1).fieldOf("lights_lost").forGetter(p -> p.lightsLost),
            Codec.floatRange(0, 1).optionalFieldOf("rubble", 0f).forGetter(p -> p.rubble),
            Codec.floatRange(0, 1).optionalFieldOf("tear_pools", 0f).forGetter(p -> p.tearPools),
            Codec.BOOL.optionalFieldOf("amethyst", false).forGetter(p -> p.amethyst),
            Codec.floatRange(0, 1).optionalFieldOf("first", 0f).forGetter(p -> p.first),
            Ruin.CODEC.optionalFieldOf("ruin", Ruin.NONE).forGetter(p -> p.ruin)).apply(i, CityDecayProcessor::new));

    /**
     * The age on a city beyond the per-block wear: its base height (for collapse and height-driven wear), how far its
     * towers have fallen, how much sags over holes, how much of what fell lies in heaps, how overgrown, and whether this
     * piece is a base floor (whose middle keeps clear for the altar).
     */
    public record Ruin(int baseY, float collapse, float sag, float debris, float overgrowth, boolean baseFloor, int leanCut) {
        public static final Ruin NONE = new Ruin(CityRuin.NO_BASE, 0, 0, 0, 0, false);

        public Ruin(int baseY, float collapse, float sag, float debris, float overgrowth, boolean baseFloor) {
            this(baseY, collapse, sag, debris, overgrowth, baseFloor, CityPiece.NO_CUT);
        }
        public static final Codec<Ruin> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("base_y", CityRuin.NO_BASE).forGetter(Ruin::baseY),
                Codec.floatRange(0, 2).optionalFieldOf("collapse", 0f).forGetter(Ruin::collapse),
                Codec.floatRange(0, 1).optionalFieldOf("sag", 0f).forGetter(Ruin::sag),
                Codec.floatRange(0, 2).optionalFieldOf("debris", 0f).forGetter(Ruin::debris),
                Codec.floatRange(0, 1).optionalFieldOf("overgrowth", 0f).forGetter(Ruin::overgrowth),
                Codec.BOOL.optionalFieldOf("base_floor", false).forGetter(Ruin::baseFloor),
                Codec.INT.optionalFieldOf("lean_cut", CityPiece.NO_CUT).forGetter(Ruin::leanCut)).apply(i, Ruin::new));

        boolean settles() {
            return collapse > 0 || sag > 0 || debris > 0 || overgrowth > 0;
        }
    }

    private final long seed;
    private final float crumble, holes, trimHoles, lightsLost, rubble, tearPools;
    /** A living domain's city, dressed in amethyst: pillars of amethyst, purple glass. */
    private final boolean amethyst;
    /** Share of 4-block patches First architecture has grown over ({@link FirstGrowth}). */
    private final float first;
    private final Ruin ruin;

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools) {
        this(seed, crumble, holes, trimHoles, lightsLost, rubble, tearPools, false);
    }

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools, boolean amethyst) {
        this(seed, crumble, holes, trimHoles, lightsLost, rubble, tearPools, amethyst, 0f);
    }

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools, boolean amethyst, float first) {
        this(seed, crumble, holes, trimHoles, lightsLost, rubble, tearPools, amethyst, first, Ruin.NONE);
    }

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools, boolean amethyst, float first, Ruin ruin) {
        this.first = first;
        this.amethyst = amethyst;
        this.tearPools = tearPools;
        this.seed = seed;
        this.crumble = crumble;
        this.holes = holes;
        this.trimHoles = trimHoles;
        this.lightsLost = lightsLost;
        this.rubble = rubble;
        this.ruin = ruin;
    }

    /**
     * Void tears seeping up through a floor (docs/10): a floor block becomes a tears source when its 2x2 cell of the
     * floor rolls a pool, it has open space above, and floor on all four sides and floor or solid ground below, so the
     * pool holds and never spills. Every roll is seeded from the position, so overlapping chunks agree.
     */
    private boolean pool(ServerLevelAccessor level, BlockPos at, Set<BlockPos> floors, Set<BlockPos> open) {
        if (CityState.roll(seed, at.getX() >> 1, at.getY(), at.getZ() >> 1, 5) >= tearPools) return false;
        if (!open.contains(at.above())) return false;
        for (var d : Direction.Plane.HORIZONTAL) if (!floors.contains(at.relative(d))) return false;
        BlockPos below = at.below();
        if (floors.contains(below)) return true;
        if (open.contains(below)) return false;
        // The bottom layer of a piece: the tears come up from the ground under it, so only over solid ground. The
        // column is the pool's own chunk, the one being placed whenever the pool block itself is.
        if (!level.hasChunk(below.getX() >> 4, below.getZ() >> 4)) return false;
        BlockState ground = level.getBlockState(below);
        return ground.getFluidState().isEmpty() && ground.isCollisionShapeFullBlock(level, below);
    }

    /** The base floor's altar spot (EndCities.ALTAR_LOCAL) in the world. */
    private static BlockPos altar(BlockPos origin, StructurePlaceSettings settings) {
        return origin.offset(StructureTemplate.calculateRelativePosition(settings, EndCities.ALTAR_LOCAL));
    }

    /** Whether a floor block is under or beside the base floor's altar, which stays on dry floor. */
    private static boolean besideAltar(BlockPos at, BlockPos origin, StructurePlaceSettings settings) {
        BlockPos altar = altar(origin, settings);
        return at.getY() == altar.getY() - 1 && Math.abs(at.getX() - altar.getX()) <= 1 && Math.abs(at.getZ() - altar.getZ()) <= 1;
    }

    /** What rubble can lie on: a city floor still standing. */
    private static boolean floor(BlockState s) {
        return s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.END_STONE_BRICKS) || s.is(ModCities.CRUMBLED_PURPUR.get())
                || s.is(ModCities.CRUMBLED_PURPUR_PILLAR.get()) || FirstGrowth.stone(s);
    }

    /** Furniture the city's functions hang on (vault chests, Brewer stands, Relays): it and what it stands on are never touched. */
    private static boolean furniture(StructureTemplate.StructureBlockInfo b) {
        BlockState s = b.state();
        return b.nbt() != null || s.is(Blocks.CHEST) || s.is(Blocks.ENDER_CHEST) || s.is(Blocks.BREWING_STAND)
                || s.is(io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY.get());
    }

    /**
     * After every block has worn: the city settles ({@link CitySettle}: sagging, hanging clumps falling, heaps,
     * overgrowth), then Fragment Rubble, void tears and the First's veins on the floors. Runs once the whole piece has
     * been processed, so it sees the decayed piece, not the original.
     */
    @Override
    public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos offset,
            BlockPos pos, List<StructureTemplate.StructureBlockInfo> original, List<StructureTemplate.StructureBlockInfo> processed,
            StructurePlaceSettings settings) {
        if (rubble <= 0 && tearPools <= 0 && first <= 0 && !ruin.settles()) return processed;
        if (ruin.settles()) processed = settle(level, offset, original, processed, settings);
        if (rubble <= 0 && tearPools <= 0 && first <= 0) return processed;
        Set<BlockPos> floors = new HashSet<>(), open = new HashSet<>();
        for (var b : processed) {
            if (floor(b.state())) floors.add(b.pos());
            else if (b.state().isAir()) open.add(b.pos());
        }
        if (floors.isEmpty()) return processed;
        List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processed.size());
        BlockState heap = ModCities.FRAGMENT_RUBBLE.get().defaultBlockState();
        BlockState tears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        BlockPos altarAt = altar(offset, settings);
        Set<BlockPos> pooled = new HashSet<>();
        for (var b : processed) {
            BlockPos at = b.pos();
            if (tearPools > 0 && floors.contains(at) && !besideAltar(at, offset, settings) && pool(level, at, floors, open)) {
                out.add(new StructureTemplate.StructureBlockInfo(at, tears, null));
                pooled.add(at);
            } else if (rubble > 0 && b.state().isAir() && floors.contains(at.below()) && !(ruin.baseFloor() && at.equals(altarAt))
                    && CityState.roll(seed, at.getX(), at.getY(), at.getZ(), 4) < rubble)
                out.add(new StructureTemplate.StructureBlockInfo(at, heap, null));
            else if (b.state().isAir() && floors.contains(at.below()) && !(ruin.baseFloor() && at.equals(altarAt)) && FirstGrowth.patch(seed, at.getX(), at.getY() - 1, at.getZ(), first)
                    && FirstGrowth.vein(seed, at.getX(), at.getY(), at.getZ(), EndOverhaulConfig.cityFirstVeins()) instanceof BlockState v)
                out.add(new StructureTemplate.StructureBlockInfo(at, v, null)); // the First walked here
            else out.add(b);
        }
        // Nothing lies or grows on a pool.
        if (!pooled.isEmpty()) out.replaceAll(b -> !b.state().isAir() && b.state().getFluidState().isEmpty() && b.nbt() == null
                && !b.state().isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && pooled.contains(b.pos().below())
                ? new StructureTemplate.StructureBlockInfo(b.pos(), Blocks.AIR.defaultBlockState(), null) : b);
        return out;
    }

    /** The settle step over the whole piece: the blocks as a map, what decay emptied, what must stay as it is. */
    private List<StructureTemplate.StructureBlockInfo> settle(ServerLevelAccessor level, BlockPos offset, List<StructureTemplate.StructureBlockInfo> original,
            List<StructureTemplate.StructureBlockInfo> processed, StructurePlaceSettings settings) {
        // The original list holds template-local positions, index for index with the processed (world) list.
        Map<BlockPos, BlockState> was = new HashMap<>();
        if (original.size() == processed.size())
            for (int i = 0; i < original.size(); i++) was.put(processed.get(i).pos(), original.get(i).state());
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        Map<BlockPos, StructureTemplate.StructureBlockInfo> keep = new HashMap<>();
        Set<BlockPos> removed = new HashSet<>(), protect = new HashSet<>();
        for (var b : processed) {
            blocks.put(b.pos(), b.state());
            if (b.nbt() != null) keep.put(b.pos(), b);
            BlockState before = was.get(b.pos());
            // What a leaning or fallen top took with it is drawn whole elsewhere (CityLeanPiece), not heaped here.
            if (b.state().isAir() && before != null && CitySettle.decayable(before)
                    && !CityLeanPiece.above(seed, ruin.leanCut(), b.pos().getX(), b.pos().getY(), b.pos().getZ())) removed.add(b.pos());
            if (furniture(b)) {
                protect.add(b.pos());
                protect.add(b.pos().below());
                protect.add(b.pos().above());
            }
        }
        if (ruin.baseFloor()) { // the altar's spot, the space over it and the floor round it
            BlockPos a = altar(offset, settings);
            protect.add(a);
            protect.add(a.above());
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) protect.add(a.offset(dx, -1, dz));
        }
        // What decay took from under a piece of furniture or the altar stays, crumbled.
        for (BlockPos q : protect) {
            BlockState before = was.get(q);
            if (removed.remove(q) && before != null) {
                BlockState c = ModCities.crumbledShape(before);
                blocks.put(q, c != null ? c : before);
            }
        }
        // What falls off the piece lands on the ground beside it, read only inside the chunk being placed (the only
        // place it could be placed), so every chunk agrees.
        var box = settings.getBoundingBox();
        CitySettle.Ground ground = box == null ? null : (x, y, z) -> CitySettle.ground(level, box, x, y, z);
        CitySettle.settle(blocks, removed, protect, new CitySettle.Params(seed, ruin.baseY(), ruin.sag(), ruin.debris(), ruin.overgrowth()), ground);
        List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(blocks.size());
        for (var e : blocks.entrySet()) {
            var k = keep.get(e.getKey());
            out.add(k != null && k.state() == e.getValue() ? k : new StructureTemplate.StructureBlockInfo(e.getKey(), e.getValue(), null));
        }
        return out;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        if (current == null) return null;
        BlockState s = current.state();
        BlockPos at = current.pos();
        // Where a tower broke off, nothing of it stands: stone, banners, lamps and furniture went down together.
        if (!s.isAir() && CityRuin.collapsed(seed, ruin.baseY(), at.getX(), at.getY(), at.getZ(), ruin.collapse())) return air(current);
        // A tower whose top leans or fell: from its cut up, the lean piece draws it tipped ({@link CityLeanPiece}).
        if (CityLeanPiece.above(seed, ruin.leanCut(), at.getX(), at.getY(), at.getZ())) return s.isAir() ? current : air(current);
        // docs/10: the ender chest becomes the Ender Relay (no screens in the End), facing the same way
        if (s.is(Blocks.ENDER_CHEST)) return new StructureTemplate.StructureBlockInfo(at,
                io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, s.getValue(net.minecraft.world.level.block.EnderChestBlock.FACING)), null);
        if (amethyst) {
            if (s.is(Blocks.PURPUR_PILLAR)) return new StructureTemplate.StructureBlockInfo(at, Blocks.AMETHYST_BLOCK.defaultBlockState(), null);
            if (s.is(Blocks.MAGENTA_STAINED_GLASS)) return new StructureTemplate.StructureBlockInfo(at, Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), null);
            if (s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)) return new StructureTemplate.StructureBlockInfo(at,
                    Blocks.PURPLE_STAINED_GLASS_PANE.withPropertiesOf(s), null);
        }
        int x = at.getX(), y = at.getY(), z = at.getZ();
        boolean stone = s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR), trim = s.is(Blocks.PURPUR_STAIRS) || s.is(Blocks.PURPUR_SLAB);
        // First architecture has grown over whole patches: what they built stands, with no holes in it.
        if (FirstGrowth.patch(seed, x, y, z, first)) {
            BlockState grown = FirstGrowth.over(s, seed, x, y, z, EndOverhaulConfig.cityFirstObsidian(), EndOverhaulConfig.cityFirstCrying());
            if (grown != null) return new StructureTemplate.StructureBlockInfo(at, grown, null);
        }
        if (stone || trim) {
            // Playtest: the trim wears like the walls, into the crumbled stairs and slabs, keeping its shape.
            return switch (CityRuin.fate(seed, ruin.baseY(), x, y, z, crumble, holes, 0, trim ? trimHoles : 1)) {
                case GONE -> air(current);
                case CRUMBLE -> new StructureTemplate.StructureBlockInfo(at, ModCities.crumbledShape(s), null);
                case KEEP -> current;
            };
        }
        if (s.is(Blocks.END_ROD) || s.is(Blocks.MAGENTA_STAINED_GLASS) || s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)) {
            if (CityRuin.lightLost(seed, ruin.baseY(), x, y, z, lightsLost)) return air(current);
        }
        return current;
    }

    private static StructureTemplate.StructureBlockInfo air(StructureTemplate.StructureBlockInfo current) {
        return new StructureTemplate.StructureBlockInfo(current.pos(), Blocks.AIR.defaultBlockState(), null);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ModCities.DECAY_PROCESSOR.get();
    }
}
