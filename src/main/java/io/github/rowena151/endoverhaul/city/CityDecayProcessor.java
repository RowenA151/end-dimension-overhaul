package io.github.rowena151.endoverhaul.city;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
 * Crumbles a Decaying City as it is placed: purpur blocks and pillars turn to Crumbled Purpur, some purpur falls away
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
            Codec.floatRange(0, 1).optionalFieldOf("rubble", 0f).forGetter(p -> p.rubble)).apply(i, CityDecayProcessor::new));

    private final long seed;
    private final float crumble, holes, trimHoles, lightsLost, rubble;

    public CityDecayProcessor(long seed, float crumble, float holes, float trimHoles, float lightsLost, float rubble) {
        this.seed = seed;
        this.crumble = crumble;
        this.holes = holes;
        this.trimHoles = trimHoles;
        this.lightsLost = lightsLost;
        this.rubble = rubble;
    }

    /** What rubble can lie on: a city floor still standing. */
    private static boolean floor(BlockState s) {
        return s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.END_STONE_BRICKS) || s.is(ModCities.CRUMBLED_PURPUR.get());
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
        if (rubble <= 0) return processed;
        java.util.Set<BlockPos> floors = new java.util.HashSet<>();
        for (var b : processed) if (floor(b.state())) floors.add(b.pos());
        if (floors.isEmpty()) return processed;
        java.util.List<StructureTemplate.StructureBlockInfo> out = new java.util.ArrayList<>(processed.size());
        BlockState heap = ModCities.FRAGMENT_RUBBLE.get().defaultBlockState();
        for (var b : processed) {
            BlockPos at = b.pos();
            if (b.state().isAir() && floors.contains(at.below()) && CityState.roll(seed, at.getX(), at.getY(), at.getZ(), 4) < rubble)
                out.add(new StructureTemplate.StructureBlockInfo(at, heap, null));
            else out.add(b);
        }
        return out;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        if (current == null) return null;
        BlockState s = current.state();
        BlockPos at = current.pos();
        double r = CityState.roll(seed, at.getX(), at.getY(), at.getZ(), 0);
        if (s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR)) {
            if (r < holes) return air(current);
            if (r < holes + crumble) return new StructureTemplate.StructureBlockInfo(at, ModCities.CRUMBLED_PURPUR.get().defaultBlockState(), null);
        } else if (s.is(Blocks.PURPUR_STAIRS) || s.is(Blocks.PURPUR_SLAB)) {
            if (r < holes * trimHoles) return air(current);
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
