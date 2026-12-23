package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityFolk;
import io.github.rowena151.endoverhaul.city.CityRooms;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.CityStone;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the First left in the End Cities' rooms ({@link CityRooms}): there, out of the way, and whole across a chunk's edge. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CityRoomsGameTests {
    private CityRoomsGameTests() {}

    @GameTest(template = "empty27", batch = "cityrooms")
    public static void aCityRoomShowsWhatTheFirstWereDoing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (String name : CityRooms.ROOMS) {
            int worn = 0;
            for (Rotation turn : Rotation.values()) {
                int whole = furnished(h, level, name, turn, CityState.DOMAIN);
                h.assertTrue(whole >= 7, name + " " + turn + ": only " + whole + " blocks in it");
                worn += furnished(h, level, name, turn, CityState.DECAYING);
            }
            // what is gone from a decaying room hangs on where it stands, so one may be nearly bare: four together are not
            h.assertTrue(worn >= 4, name + ": only " + worn + " blocks in four decaying ones");
        }
        h.succeed();
    }

    /** How many blocks were set in it. */
    private static int furnished(GameTestHelper h, ServerLevel level, String name, Rotation turn, CityState state) {
        String what = name + " " + turn + " " + state;
        StructureTemplate t = level.getStructureManager().get(ResourceLocation.withDefaultNamespace("end_city/" + name)).orElseThrow();
        // turned about its corner, a room lies to another side of it: put it in the middle all the same
        BoundingBox lies = t.getBoundingBox(new StructurePlaceSettings().setRotation(turn), BlockPos.ZERO);
        BlockPos at = h.absolutePos(new BlockPos(13, 2 + turn.ordinal(), 13)).offset(-lies.getCenter().getX(), 0, -lies.getCenter().getZ());
        BoundingBox all = t.getBoundingBox(new StructurePlaceSettings().setRotation(turn), at);
        Map<BlockPos, BlockState> bare = room(level, t, at, turn, all);
        java.util.Set<BlockPos> walked = walk(level, at, turn, name);
        CityRooms.furnish(level, name, t, at, new StructurePlaceSettings().setRotation(turn).setBoundingBox(all), state, null);
        Map<BlockPos, BlockState> whole = read(level, all);
        // nothing may cut the room in two: a corner behind a post may be lost, a way through may not
        java.util.Set<BlockPos> lost = new java.util.HashSet<>(walked);
        lost.removeAll(walk(level, at, turn, name));
        lost.removeIf(p -> !bare.get(p).equals(whole.get(p)) || !whole.get(p.above()).isAir());
        h.assertTrue(lost.size() <= 4, what + ": " + lost.size() + " places of " + walked.size() + " can no longer be walked to: " + lost);
        room(level, t, at, turn, all);
        int cut = all.getCenter().getX();
        CityRooms.furnish(level, name, t, at, new StructurePlaceSettings().setRotation(turn).setBoundingBox(new BoundingBox(cut, all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())), state, null);
        CityRooms.furnish(level, name, t, at, new StructurePlaceSettings().setRotation(turn).setBoundingBox(new BoundingBox(all.minX(), all.minY(), all.minZ(), cut - 1, all.maxY(), all.maxZ())), state, null);
        h.assertTrue(whole.equals(read(level, all)), what + ": made in two halves it is another room");
        int set = 0;
        for (var e : whole.entrySet()) {
            BlockState was = bare.get(e.getKey());
            if (was.equals(e.getValue())) continue;
            set++;
            h.assertTrue(was.isAir() || e.getValue().is(ModEndStone.CHISELED_END_STONE_BRICKS.get()), what + ": " + was + " gave way to " + e.getValue());
            h.assertTrue(e.getValue().canSurvive(level, e.getKey()), what + ": " + e.getValue() + " cannot stay");
            h.assertTrue(e.getValue() == CityStone.of(state, e.getValue()), what + ": " + e.getValue() + " is not what this city is built of");
        }
        BlockPos stands = CityFolk.standing(level.getSeed(), name, t, at);
        for (int i = 0; stands != null && i < 3; i++) {
            BlockPos p = at.offset(StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(turn), stands.above(i)));
            h.assertTrue(level.getBlockState(p).isAir(), what + ": " + level.getBlockState(p) + " stands where its keeper should");
        }
        clear(level, all);
        return set;
    }

    /** Every cell of a room that can be walked to on the level, with no jump over a stairwell. */
    private static java.util.Set<BlockPos> walk(ServerLevel level, BlockPos at, Rotation turn, String name) {
        BlockPos from = switch (name) {
            case "base_floor" -> new BlockPos(4, 1, 6);
            case "second_floor_1" -> new BlockPos(4, 5, 7);
            case "third_floor_1" -> new BlockPos(5, 5, 9);
            case "ship" -> new BlockPos(6, 3, 12);
            default -> new BlockPos(5, 1, 10);
        };
        BlockPos p = at.offset(StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(turn), from));
        java.util.Set<BlockPos> out = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(List.of(p));
        while (!next.isEmpty()) {
            BlockPos q = next.poll();
            if (!level.getBlockState(q.below()).blocksMotion() || !open(level, q) || !open(level, q.above()) || !out.add(q)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) next.add(q.relative(d));
        }
        return out;
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).max(Direction.Axis.Y) <= 0.5;
    }

    private static Map<BlockPos, BlockState> room(ServerLevel level, StructureTemplate t, BlockPos at, Rotation turn, BoundingBox all) {
        clear(level, all);
        t.placeInWorld(level, at, at, new StructurePlaceSettings().setRotation(turn).setIgnoreEntities(true), RandomSource.create(1), 2);
        for (var marker : t.filterBlocks(at, new StructurePlaceSettings().setRotation(turn), Blocks.STRUCTURE_BLOCK)) level.setBlock(marker.pos(), Blocks.AIR.defaultBlockState(), 2);
        return read(level, all);
    }

    private static void clear(ServerLevel level, BoundingBox all) {
        for (BlockPos p : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        level.getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.EndBrewer.class, net.minecraft.world.phys.AABB.of(all).inflate(2)).forEach(net.minecraft.world.entity.Entity::discard); // the loft's
    }

    private static Map<BlockPos, BlockState> read(ServerLevel level, BoundingBox all) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) out.put(p.immutable(), level.getBlockState(p));
        return out;
    }
}
