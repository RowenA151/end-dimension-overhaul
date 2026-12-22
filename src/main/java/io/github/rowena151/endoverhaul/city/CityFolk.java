package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.StilledConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Who stands in an End City's rooms as it is placed: at most one of the Stilled to a room, held in a Domain City and
 * already free in a Decaying one. Its spot comes from the seed and the room's template alone, so every chunk of the
 * room agrees on it and only the one that holds it places it. World gen: thread safe, never touches the server level.
 */
public final class CityFolk {
    private CityFolk() {}

    private static final Set<String> ROOMS = Set.of("base_floor", "second_floor_1", "second_floor_2", "third_floor_1", "third_floor_2");
    /** Salts of the seed's rolls for this (CityState.roll). */
    private static final int CHANCE = 70, SPOT = 71, TURN = 72, LADEN = 73;
    /** Share of the held ones first met with a block already in their hands. */
    private static final double LADEN_SHARE = 0.4;
    /** Each room template's open floor, in its own coordinates; a template goes when its resources are reloaded. */
    private static final Map<StructureTemplate, List<BlockPos>> FLOORS = Collections.synchronizedMap(new WeakHashMap<>());

    /** {@code cityAt}: where the whole city stands, which decides whose it is; its outer rooms can lie past the domain's edge. */
    public static void place(WorldGenLevel level, String name, StructureTemplate template, BlockPos at, BlockPos cityAt, StructurePlaceSettings settings, CityState state) {
        if (!ROOMS.contains(name)) return;
        long seed = level.getSeed();
        int x = at.getX(), y = at.getY(), z = at.getZ();
        boolean decaying = state == CityState.DECAYING;
        if (CityState.roll(seed, x, y, z, CHANCE) >= (decaying ? StilledConfig.decayedRoomChance() : StilledConfig.roomChance())) return;
        List<BlockPos> floor = FLOORS.computeIfAbsent(template, CityFolk::floor);
        if (floor.isEmpty()) return;
        BlockPos local = floor.get((int) (CityState.roll(seed, x, y, z, SPOT) * floor.size()));
        BlockPos spot = at.offset(StructureTemplate.calculateRelativePosition(settings, local));
        if (settings.getBoundingBox() != null && !settings.getBoundingBox().isInside(spot)) return;
        // The template's own floor can be gone (a decayed city) or something can have been put on it (a vault, an altar).
        if (!level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) return;
        for (int i = 0; i < 3; i++) if (!level.getBlockState(spot.above(i)).isAir()) return;
        Stilled s = ModCityFolk.STILLED.get().create(level.getLevel());
        if (s == null) return;
        s.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, (float) (CityState.roll(seed, x, y, z, TURN) * 360), 0);
        s.setHome(spot);
        if (decaying) s.setFree();
        else {
            s.setDomainKey(EndCities.nearestKey(seed, cityAt.getX(), cityAt.getZ()));
            if (CityState.roll(seed, x, y, z, LADEN) < LADEN_SHARE) s.setCarrying(true);
        }
        level.addFreshEntity(s);
    }

    /** Where one could stand in a room: on its purpur floor with air over it, and a wall on every side of it. */
    static List<BlockPos> floor(StructureTemplate t) {
        Set<BlockPos> air = blocks(t, Blocks.AIR), walls = blocks(t, Blocks.END_STONE_BRICKS);
        List<BlockPos> out = new ArrayList<>();
        int top = t.getSize().getY();
        for (BlockPos p : blocks(t, Blocks.PURPUR_BLOCK)) {
            boolean open = p.getY() + 3 < top;
            for (int i = 1; i <= 3 && open; i++) open = air.contains(p.above(i));
            if (!open) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) open &= walled(p.above(), d, air, walls);
            if (open) out.add(p.above());
        }
        Collections.sort(out); // the same order whatever order the template lists its blocks in
        return List.copyOf(out);
    }

    private static boolean walled(BlockPos from, Direction d, Set<BlockPos> air, Set<BlockPos> walls) {
        BlockPos p = from;
        while (air.contains(p)) p = p.relative(d);
        return walls.contains(p);
    }

    private static Set<BlockPos> blocks(StructureTemplate t, Block b) {
        Set<BlockPos> out = new HashSet<>();
        for (var info : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), b)) out.add(info.pos().immutable());
        return out;
    }
}
