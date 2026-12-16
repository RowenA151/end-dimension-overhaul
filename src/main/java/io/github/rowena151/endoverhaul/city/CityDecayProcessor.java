package io.github.rowena151.endoverhaul.city;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Crumbles a Decaying City as it is placed: purpur blocks, pillars, stairs and slabs turn to Crumbled Purpur of the same shape, some purpur falls away
 * altogether, and the lights (end rods) and stained glass are mostly gone. Rolls come from the world seed and the
 * block's position, so overlapping chunks agree.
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
            Codec.floatRange(0, 1).optionalFieldOf("first", 0f).forGetter(p -> p.first)).apply(i, CityDecayProcessor::new));

    private final long seed;
    private final float crumble, holes, trimHoles, lightsLost, rubble, tearPools;
    /** A living domain's city, dressed in amethyst: pillars of amethyst, purple glass. */
    private final boolean amethyst;
    /** Share of 4-block patches First architecture has grown over ({@link FirstGrowth}). */
    private final float first;

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools) {
        this(seed, crumble, holes, trimHoles, lightsLost, rubble, tearPools, false);
    }

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools, boolean amethyst) {
        this(seed, crumble, holes, trimHoles, lightsLost, rubble, tearPools, amethyst, 0f);
    }

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble, float tearPools, boolean amethyst, float first) {
        this.first = first;
        this.amethyst = amethyst;
        this.tearPools = tearPools;
        this.seed = seed;
        this.crumble = crumble;
        this.holes = holes;
        this.trimHoles = trimHoles;
        this.lightsLost = lightsLost;
        this.rubble = rubble;
    }

    /**
     * Void tears seeping up through a floor (docs/10): a floor block becomes a tears source when its 2x2 cell of the
     * floor rolls a pool, it has open space above, and floor on all four sides and floor or solid ground below, so the
     * pool holds and never spills. Every roll is seeded from the position, so overlapping chunks agree.
     */
    private boolean pool(net.minecraft.world.level.ServerLevelAccessor level, BlockPos at, java.util.Set<BlockPos> floors, java.util.Set<BlockPos> open) {
        if (CityState.roll(seed, at.getX() >> 1, at.getY(), at.getZ() >> 1, 5) >= tearPools) return false;
        if (!open.contains(at.above())) return false;
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (!floors.contains(at.relative(d))) return false;
        BlockPos below = at.below();
        if (floors.contains(below)) return true;
        if (open.contains(below)) return false;
        // The bottom layer of a piece: the tears come up from the ground under it, so only over solid ground. The
        // column is the pool's own chunk, the one being placed whenever the pool block itself is.
        if (!level.hasChunk(below.getX() >> 4, below.getZ() >> 4)) return false;
        BlockState ground = level.getBlockState(below);
        return ground.getFluidState().isEmpty() && ground.isCollisionShapeFullBlock(level, below);
    }

    /** Whether a floor block is under or beside the base floor's altar (EndCities.ALTAR_LOCAL), which stays on dry floor. */
    private static boolean besideAltar(BlockPos at, BlockPos origin, StructurePlaceSettings settings) {
        BlockPos altar = origin.offset(StructureTemplate.calculateRelativePosition(settings, EndCities.ALTAR_LOCAL));
        return at.getY() == altar.getY() - 1 && Math.abs(at.getX() - altar.getX()) <= 1 && Math.abs(at.getZ() - altar.getZ()) <= 1;
    }

    /** What rubble can lie on: a city floor still standing. */
    private static boolean floor(BlockState s) {
        return s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.END_STONE_BRICKS) || s.is(ModCities.CRUMBLED_PURPUR.get())
                || s.is(ModCities.CRUMBLED_PURPUR_PILLAR.get()) || FirstGrowth.stone(s);
    }

    /**
     * Fragment Rubble on the floors (docs/10): an open space whose block below, after decay, is still floor, rolled
     * from the seed and position like the rest of the decay. Runs once the whole piece has been processed, so it sees
     * the decayed floor, not the original.
     */
    @Override
    public java.util.List<StructureTemplate.StructureBlockInfo> finalizeProcessing(net.minecraft.world.level.ServerLevelAccessor level, BlockPos offset,
            BlockPos pos, java.util.List<StructureTemplate.StructureBlockInfo> original, java.util.List<StructureTemplate.StructureBlockInfo> processed,
            StructurePlaceSettings settings) {
        if (rubble <= 0 && tearPools <= 0 && first <= 0) return processed;
        java.util.Set<BlockPos> floors = new java.util.HashSet<>(), open = new java.util.HashSet<>();
        for (var b : processed) {
            if (floor(b.state())) floors.add(b.pos());
            else if (b.state().isAir()) open.add(b.pos());
        }
        if (floors.isEmpty()) return processed;
        java.util.List<StructureTemplate.StructureBlockInfo> out = new java.util.ArrayList<>(processed.size());
        BlockState heap = ModCities.FRAGMENT_RUBBLE.get().defaultBlockState();
        BlockState tears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        java.util.Set<BlockPos> pooled = new java.util.HashSet<>();
        for (var b : processed) {
            BlockPos at = b.pos();
            if (tearPools > 0 && floors.contains(at) && !besideAltar(at, offset, settings) && pool(level, at, floors, open)) {
                out.add(new StructureTemplate.StructureBlockInfo(at, tears, null));
                pooled.add(at);
            } else if (rubble > 0 && b.state().isAir() && floors.contains(at.below()) && CityState.roll(seed, at.getX(), at.getY(), at.getZ(), 4) < rubble)
                out.add(new StructureTemplate.StructureBlockInfo(at, heap, null));
            else if (b.state().isAir() && floors.contains(at.below()) && FirstGrowth.patch(seed, at.getX(), at.getY() - 1, at.getZ(), first)
                    && FirstGrowth.vein(seed, at.getX(), at.getY(), at.getZ(), EndOverhaulConfig.cityFirstVeins()) instanceof BlockState v)
                out.add(new StructureTemplate.StructureBlockInfo(at, v, null)); // the First walked here
            else out.add(b);
        }
        // Rubble and veins never sit on a pool.
        if (!pooled.isEmpty()) out.replaceAll(b -> (b.state() == heap || b.state().is(Blocks.SCULK_VEIN)) && pooled.contains(b.pos().below())
                ? new StructureTemplate.StructureBlockInfo(b.pos(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), null) : b);
        return out;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        if (current == null) return null;
        BlockState s = current.state();
        BlockPos at = current.pos();
        // docs/10: the ender chest becomes the Ender Relay (no screens in the End), facing the same way
        if (s.is(Blocks.ENDER_CHEST)) return new StructureTemplate.StructureBlockInfo(at,
                io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, s.getValue(net.minecraft.world.level.block.EnderChestBlock.FACING)), null);
        double r = CityState.roll(seed, at.getX(), at.getY(), at.getZ(), 0);
        if (amethyst) {
            if (s.is(Blocks.PURPUR_PILLAR)) return new StructureTemplate.StructureBlockInfo(at, Blocks.AMETHYST_BLOCK.defaultBlockState(), null);
            if (s.is(Blocks.MAGENTA_STAINED_GLASS)) return new StructureTemplate.StructureBlockInfo(at, Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), null);
            if (s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)) return new StructureTemplate.StructureBlockInfo(at,
                    Blocks.PURPLE_STAINED_GLASS_PANE.withPropertiesOf(s), null);
        }
        // First architecture has grown over whole patches: what they built stands, with no holes in it.
        if (FirstGrowth.patch(seed, at.getX(), at.getY(), at.getZ(), first)) {
            BlockState grown = FirstGrowth.over(s, seed, at.getX(), at.getY(), at.getZ(), EndOverhaulConfig.cityFirstObsidian(), EndOverhaulConfig.cityFirstCrying());
            if (grown != null) return new StructureTemplate.StructureBlockInfo(at, grown, null);
        }
        if (s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR)) {
            if (r < holes) return air(current);
            if (r < holes + crumble) return new StructureTemplate.StructureBlockInfo(at, ModCities.crumbledShape(s), null);
        } else if (s.is(Blocks.PURPUR_STAIRS) || s.is(Blocks.PURPUR_SLAB)) {
            if (r < holes * trimHoles) return air(current);
            // Playtest: the trim wears like the walls, into the crumbled stairs and slabs, keeping its shape.
            if (r < holes * trimHoles + crumble) return new StructureTemplate.StructureBlockInfo(at, ModCities.crumbledShape(s), null);
        } else if (s.is(Blocks.END_ROD) || s.is(Blocks.MAGENTA_STAINED_GLASS) || s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)) {
            if (r < lightsLost) return air(current);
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
