package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomPiece;
import io.github.rowena151.endoverhaul.structure.ArrivalStory;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the Overworld's builders left in the arrival rooms ({@link ArrivalStory}): there, whole across chunks, and out of the way. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ArrivalRoomGameTests {
    private ArrivalRoomGameTests() {}

    private static final int ROOMS = 24;
    /** Not the test world's, which is another one each run. */
    private static final long SEED = 20261214;

    @GameTest(template = "empty27", batch = "arrivalroom", timeoutTicks = 200)
    public static void anArrivalRoomShowsWhatTheBuildersDidThere(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(13, 14, 13));
        Set<Integer> stories = new HashSet<>();
        for (int k = 0; k < ROOMS; k++) {
            var piece = new ArrivalRoomPiece(o, SEED + k * 7919L, false);
            BoundingBox box = piece.getBoundingBox();
            Map<BlockPos, BlockState> halves = build(level, piece, o, List.of(
                    new BoundingBox(box.minX(), box.minY(), box.minZ(), o.getX() - 8, box.maxY(), box.maxZ()),
                    new BoundingBox(o.getX() - 7, box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())));
            Map<BlockPos, BlockState> whole = build(level, piece, o, List.of(box));
            String what = "room " + k + " (story " + piece.story() + ")";
            h.assertTrue(blocks(whole).equals(blocks(halves)), what + ": made in two parts it is another room");
            stories.add(piece.story());
            tells(h, whole, piece.story(), what);
            // on the level from where the frame lets you out: the door, the gate's shrine and at least one chapel
            Set<BlockPos> walked = walk(level, o.above(), box);
            h.assertTrue(walked.contains(o.offset(1, 1, 7)), what + ": no way out by the door");
            h.assertTrue(walked.stream().anyMatch(p -> p.distManhattan(o.offset(-4, 1, -4)) <= 3), what + ": no way to the gate");
            h.assertTrue(walked.contains(o.offset(-7, 1, 0)) || walked.contains(o.offset(7, 1, 0)), what + ": no way into a chapel");
            for (var e : whole.entrySet()) {
                h.assertTrue(e.getValue().canSurvive(level, e.getKey()), what + ": " + e.getValue() + " cannot stay at " + e.getKey().subtract(o));
                h.assertFalse(EyrieGameTests.overworldFurniture(e.getValue()), what + " has Overworld furniture: " + e.getValue());
            }
        }
        h.assertTrue(stories.size() == ArrivalStory.STORIES, "only stories " + stories + " in " + ROOMS + " rooms");
        h.succeed();
    }

    private static void tells(GameTestHelper h, Map<BlockPos, BlockState> room, int story, String what) {
        long chains = room.values().stream().filter(s -> s.is(Blocks.CHAIN)).count(),
                urns = room.values().stream().filter(s -> s.is(ModEndStone.FIRST_URN.get())).count(), gates = room.values().stream().filter(s -> s.is(ModRift.RIFT_GATE.get())).count(),
                lights = room.values().stream().filter(s -> s.is(ModTearPond.PALE_FROGLIGHT.get())).count();
        h.assertTrue(gates == 1, what + ": " + gates + " gates");
        switch (story) {
            case ArrivalStory.MASONS -> h.assertTrue(chains == 2, what + ": no derrick over the second frame");
            case ArrivalStory.SURVEY -> h.assertTrue(lights >= 2 && urns == 1, what + ": " + lights + " lights, " + urns + " urns");
            default -> h.assertTrue(urns == 1 && chains == 1, what + ": " + urns + " urns, " + chains + " ropes");
        }
    }

    private static Map<BlockPos, BlockState> build(ServerLevel level, ArrivalRoomPiece piece, BlockPos o, List<BoundingBox> parts) {
        BoundingBox box = piece.getBoundingBox();
        for (BlockPos p : all(box)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        for (BoundingBox part : parts)
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), part, new ChunkPos(o), o);
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (BlockPos p : all(box)) if (!level.getBlockState(p).isAir()) out.put(p.immutable(), level.getBlockState(p));
        return out;
    }

    /** The blocks alone: a wall at the seam may join its neighbours another way. */
    private static Map<BlockPos, Block> blocks(Map<BlockPos, BlockState> room) {
        Map<BlockPos, Block> out = new HashMap<>();
        room.forEach((p, s) -> out.put(p, s.getBlock()));
        return out;
    }

    private static Iterable<BlockPos> all(BoundingBox b) {
        return BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
    }

    /** Every cell that can be walked to on the level from {@code from}. */
    private static Set<BlockPos> walk(ServerLevel level, BlockPos from, BoundingBox box) {
        Set<BlockPos> out = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty()) {
            BlockPos q = next.poll();
            if (!box.isInside(q) || !level.getBlockState(q.below()).blocksMotion() || !open(level, q) || !open(level, q.above()) || !out.add(q)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) next.add(q.relative(d));
        }
        return out;
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).max(Direction.Axis.Y) <= 0.5;
    }
}
