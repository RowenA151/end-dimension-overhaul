package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityPlan;
import io.github.rowena151.endoverhaul.city.CityRoomPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.custodian.CustodianRoom;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End Cities' own rooms ({@link CityRoomPiece}): whole across a chunk's edge, nothing hanging in the air, fit to walk and fight in. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CityOwnRoomsGameTests {
    private CityOwnRoomsGameTests() {}

    /** One of each room, built in the middle of the test's plot, and looked at by {@code look}. */
    private static void each(GameTestHelper h, java.util.function.BiConsumer<CityRoomPiece, String> look) {
        for (CityRoomPiece.Room room : CityRoomPiece.Room.values())
            for (int kind = 0; kind < room.kinds(); kind++)
                for (CityState state : CityState.values()) {
                    Rotation turn = Rotation.values()[(kind + state.ordinal()) & 3];
                    BoundingBox lies = CityRoomPiece.alone(room, kind, BlockPos.ZERO, turn, state).getBoundingBox();
                    BlockPos corner = h.absolutePos(new BlockPos(13, 2, 13)).offset(-lies.getCenter().getX(), -lies.minY(), -lies.getCenter().getZ());
                    CityRoomPiece piece = CityRoomPiece.alone(room, kind, corner, turn, state);
                    piece.endoverhaul$setSound();
                    look.accept(piece, room + " " + kind + " " + state + " " + turn);
                    clear(h.getLevel(), piece.getBoundingBox());
                }
    }

    @GameTest(template = "empty27", batch = "cityownrooms", timeoutTicks = 400)
    public static void aCitysOwnRoomIsWholeAndHoldsTogether(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        each(h, (piece, what) -> {
            BoundingBox all = piece.getBoundingBox();
            clear(level, all);
            piece.build(level, all, all.getCenter());
            Map<BlockPos, BlockState> whole = read(level, all);
            clear(level, all);
            int cut = all.getCenter().getX();
            piece.build(level, new BoundingBox(cut, all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ()), all.getCenter());
            piece.build(level, new BoundingBox(all.minX(), all.minY(), all.minZ(), cut - 1, all.maxY(), all.maxZ()), all.getCenter());
            Map<BlockPos, BlockState> halves = read(level, all);
            // litter blows in by what lies there already: the one thing that may differ by which chunk came first
            for (var e : whole.entrySet()) h.assertTrue(e.getValue().getBlock() == halves.get(e.getKey()).getBlock() || litter(e.getValue()) || litter(halves.get(e.getKey())), what + ": made in two halves " + e.getValue() + " at " + e.getKey() + " is " + halves.get(e.getKey()));
            holds(h, level, piece, what);
            // the living one's city falls about it
            if (piece.endoverhaul$cityState() == CityState.DOMAIN) {
                h.assertTrue(piece.fall(level, all) > 0, what + ": its city fell and nothing in it did");
                // what a player left hanging in it is theirs
                BlockPos mine = BlockPos.betweenClosedStream(all).filter(q -> level.getBlockState(q).isAir()
                        && java.util.Arrays.stream(net.minecraft.core.Direction.values()).allMatch(d -> level.getBlockState(q.relative(d)).isAir())).map(BlockPos::immutable).findFirst().orElseThrow();
                level.setBlock(mine, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                piece.drop(level, all, Set.of());
                h.assertTrue(level.getBlockState(mine).is(Blocks.OAK_PLANKS), what + ": its fall took a player's block");
                level.setBlock(mine, Blocks.AIR.defaultBlockState(), 2);
                holds(h, level, piece, what + " after its city's fall");
            }
        });
        h.succeed();
    }

    private static boolean litter(BlockState s) {
        return s.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LITTER.get());
    }

    /** Nothing in it hangs in the air or cannot stay where it is. */
    private static void holds(GameTestHelper h, ServerLevel level, CityRoomPiece piece, String what) {
        Set<BlockPos> small = new HashSet<>();
        for (var e : read(level, piece.getBoundingBox()).entrySet()) {
            h.assertTrue(e.getValue().canSurvive(level, e.getKey()), what + ": " + e.getValue() + " cannot stay at " + e.getKey());
            h.assertTrue(!e.getValue().is(Blocks.CHEST) && !e.getValue().is(Blocks.LADDER), what + ": " + e.getValue() + " is left at " + e.getKey());
            if (CityPlan.small(e.getValue())) small.add(e.getKey());
        }
        Set<BlockPos> loose = CityPlan.loose(small, level::getBlockState);
        h.assertTrue(loose.isEmpty(), what + ": hanging in the air: " + loose.stream().map(p -> level.getBlockState(p) + " at " + p.toShortString()).toList());
    }

    /** The Custodian stands upright before its vault, its room is the hall and not the porch, and one can walk up to it from the way up. */
    @GameTest(template = "empty27", batch = "cityownrooms", timeoutTicks = 400)
    public static void theCustodiansHallFitsIt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        each(h, (piece, what) -> {
            if (piece.room() != CityRoomPiece.Room.HALL) return;
            BoundingBox all = piece.getBoundingBox();
            clear(level, all);
            piece.build(level, all, all.getCenter());
            BlockPos vault = piece.heart(), porch = piece.at(new BlockPos(10, 1, 11)), step = piece.at(new BlockPos(10, 2, 23));
            FootPath feet = new FootPath(level);
            var from = feet.standing(porch, 1);
            var way = from == null ? null : feet.find(from, step, s -> s.block().closerThan(step, 1.5), 20_000);
            h.assertTrue(way != null && way.path() != null, what + ": no way on foot from the porch to the vault, got to " + (way == null ? "nothing" : way.best()));
            var below = feet.standing(piece.at(new BlockPos(5, 1, 4)), 1);
            h.assertTrue(below != null && feet.find(from, below.block(), s -> s.block().equals(below.block()), 20_000).path() != null, what + ": no way to the ladder out on the roof");
            if (piece.endoverhaul$cityState() != CityState.DOMAIN) return;
            var keepers = level.getEntitiesOfClass(Custodian.class, AABB.of(all));
            h.assertTrue(keepers.size() == 1, what + ": " + keepers.size() + " Custodians in it");
            Custodian c = keepers.get(0);
            h.assertTrue(c.blockPosition().equals(step) && c.getBbHeight() > 3 && level.noCollision(c), what + ": it stands at " + c.blockPosition() + ", " + c.getBbHeight() + " high");
            BoundingBox room = CustodianRoom.measure(level, vault, EndOverhaulConfig.custodianHomeRadius(), EndOverhaulConfig.custodianHomeAbove());
            for (int[] q : new int[][] {{3, 1, 15}, {17, 1, 15}, {3, 1, 26}, {17, 1, 26}, {10, 9, 18}, {10, 1, 14}})
                h.assertTrue(room.isInside(piece.at(new BlockPos(q[0], q[1], q[2]))), what + ": its room " + room + " leaves out " + java.util.Arrays.toString(q));
            h.assertFalse(room.isInside(porch), what + ": its room reaches out into the porch");
        });
        h.succeed();
    }

    /** Whoever belongs in a room stands in it, held, with room to stand, and everything in it can be walked to. The gallery's Shulkers sit at three heights or more. */
    @GameTest(template = "empty27", batch = "cityownrooms", timeoutTicks = 400)
    public static void aCitysOwnRoomHasItsPeople(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        each(h, (piece, what) -> {
            if (piece.room() == CityRoomPiece.Room.HALL) return;
            BoundingBox all = piece.getBoundingBox();
            clear(level, all);
            piece.build(level, all, all.getCenter());
            boolean living = piece.endoverhaul$cityState() == CityState.DOMAIN;
            int wanted = switch (piece.room()) {
                case WORKSHOP -> io.github.rowena151.endoverhaul.config.CityRoomsConfig.workshopStilled();
                case LAMP, YARD -> 1;
                default -> 0;
            };
            var folk = level.getEntitiesOfClass(net.minecraft.world.entity.PathfinderMob.class, AABB.of(all), e -> switch (piece.room()) {
                case WORKSHOP -> e instanceof io.github.rowena151.endoverhaul.stilled.Stilled;
                case LAMP -> e instanceof io.github.rowena151.endoverhaul.wick.Wick;
                case YARD -> e instanceof io.github.rowena151.endoverhaul.yoked.Yoked;
                default -> false;
            });
            h.assertTrue(living ? folk.size() == wanted : folk.size() <= wanted, what + ": " + folk.size() + " of its " + wanted + " people");
            for (var one : folk) h.assertTrue(level.noCollision(one), what + ": " + one + " stands in the stone");
            if (piece.room() == CityRoomPiece.Room.GALLERY && living) {
                var guards = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Shulker.class, AABB.of(all));
                long heights = guards.stream().map(s -> s.blockPosition().getY()).distinct().count();
                h.assertTrue(guards.size() == io.github.rowena151.endoverhaul.config.CityRoomsConfig.galleryShulkers() && heights >= 3, what + ": " + guards.size() + " Shulkers at " + heights + " heights");
            }
            if (piece.room() == CityRoomPiece.Room.LAMP) return; // its parts meet only in the tower, which isn't here
            FootPath feet = new FootPath(level);
            var from = feet.standing(piece.walk().get(0), 1);
            h.assertTrue(from != null, what + ": nowhere to stand where one comes in");
            for (BlockPos q : piece.walk()) {
                if (piece.room() == CityRoomPiece.Room.YARD && !piece.getBoundingBox().isInside(q)) continue; // the ground past its ramp
                h.assertTrue(feet.find(from, q, s -> Math.abs(s.y() - q.getY()) < 1.6 && q.closerThan(s.block(), 2.3), 20_000).path() != null, what + ": no way to " + q.subtract(piece.corner()).toShortString());
            }
        });
        h.succeed();
    }

    private static void clear(ServerLevel level, BoundingBox all) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, AABB.of(all).inflate(2), e -> !(e instanceof net.minecraft.world.entity.player.Player))) e.discard();
        for (BlockPos p : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        for (Entity e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AABB.of(all).inflate(2))) e.discard();
    }

    private static Map<BlockPos, BlockState> read(ServerLevel level, BoundingBox all) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) out.put(p.immutable(), level.getBlockState(p));
        return out;
    }
}
