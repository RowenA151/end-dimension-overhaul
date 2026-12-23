package io.github.rowena151.endoverhaul.deadlattice;

import io.github.rowena151.endoverhaul.block.DeadPortalBlock;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.fml.ModList;

/**
 * The First's small frame in every Ancient City (docs/07): in the lower hall behind vanilla's great frame, never inside
 * it. Vanilla's frame is left untouched for whatever Mojang does with it. Positions are in the city-centre template's
 * own coordinates, carried through the piece's rotation the way the template itself is. All three variants share the
 * great frame (x = 13, y 17..24, z 10..31) and, under it, a side bay at x 14..16, z 1..5 (standing level y 3, floor
 * y 2, brick wall at x 17). The frame stands against that wall, on cells that are structure void in every variant, so
 * the bay's redstone lamp post (x 15, z 1..4) keeps working. With the Dungeons and Taverns Ancient City Overhaul, whose
 * centres keep the bay but put a loot chest at (15, 4, 2), it stands three blocks further along the wall. Only cities generated after the mod is added have one.
 */
public final class CityFrames {
    private CityFrames() {}

    private static final Set<ResourceLocation> CENTRES = Set.of(
            ResourceLocation.withDefaultNamespace("ancient_city/city_center/city_center_1"),
            ResourceLocation.withDefaultNamespace("ancient_city/city_center/city_center_2"),
            ResourceLocation.withDefaultNamespace("ancient_city/city_center/city_center_3"));

    /** The frame's doorway: one wide, two tall, facing -x from the bay's back wall. */
    public static final int PX = 16, PY = 3;
    private static final int PZ = 2, PZ_TAVERNS = 5;
    private static final String TAVERNS = "mr_dungeons_andtavernsancientcityoverhaul";

    public static boolean isCityCentre(ResourceLocation id) {
        return CENTRES.contains(id);
    }

    /** Called per chunk as the centre piece is placed; only writes inside {@code box}. Thread safe: world-gen level only. */
    public static void place(WorldGenLevel level, BoundingBox box, BlockPos origin, Rotation rotation) {
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
        BlockState frame = Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), air = Blocks.CAVE_AIR.defaultBlockState(),
                portal = ModDeadLattice.DEAD_PORTAL.get().defaultBlockState().setValue(DeadPortalBlock.AXIS, Direction.Axis.Z).rotate(rotation);
        int pz = ModList.get().isLoaded(TAVERNS) ? PZ_TAVERNS : PZ;
        // Backing (the bay's brick wall, reinforced) and frame; the doorway's plane runs along z.
        for (int z = pz - 1; z <= pz + 1; z++)
            for (int y = PY - 1; y <= PY + 2; y++) {
                set(level, box, origin, settings, PX + 1, y, z, frame);
                boolean opening = z == pz && y >= PY && y <= PY + 1;
                set(level, box, origin, settings, PX, y, z, opening ? portal : frame);
            }
        // Keep the way to it open.
        for (int y = PY; y <= PY + 1; y++) set(level, box, origin, settings, PX - 1, y, pz, air);
    }

    private static void set(WorldGenLevel level, BoundingBox box, BlockPos origin, StructurePlaceSettings settings, int x, int y, int z, BlockState s) {
        BlockPos p = StructureTemplate.calculateRelativePosition(settings, new BlockPos(x, y, z)).offset(origin);
        if (box.isInside(p)) level.setBlock(p, s, 2);
    }
}
