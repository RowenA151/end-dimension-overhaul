package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.first.WellSink;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.WellRoute;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import io.github.rowena151.endoverhaul.travel.LatticeTrip;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Into the well (Rowen, 2026-12-20): a player who stands in a full First well sinks into it and is carried through the
 * Lattice toward the next well (or their locked star); a dry well takes no one; no well takes them again for a while;
 * crouching while sinking cancels it; and the trip sets them down on the rim of a well, not in its liquid. Each test
 * builds its own small well in the End, far from the others, and takes it away after.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WellEntryGameTests {
    private WellEntryGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, ServerLevel end, BlockPos heart) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        StarLock.clear(p);
        p.getPersistentData().remove(WellSink.REST);
        p.getPersistentData().remove(WellSink.FROM);
        // On the well's liquid beside its Heart, shin-deep (the full surface gives to 4/16).
        p.teleportTo(end, heart.getX() + 1.5, heart.getY() + 0.25, heart.getZ() + 0.5, 0, 0);
        WellSink.forget(p);
        return p;
    }

    /** A 3x3 well (Heart in the middle) in a rim and a little end stone ground, at End ({@code x}, 200, {@code z}). */
    private static BlockPos well(ServerLevel end, int x, int z) {
        BlockPos h = new BlockPos(x, 200, z);
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++) {
                end.setBlock(h.offset(dx, -1, dz), Blocks.OBSIDIAN.defaultBlockState(), 3);
                boolean in = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                end.setBlock(h.offset(dx, 0, dz), in ? ModFirst.VOID_WELL.get().defaultBlockState()
                        : Math.max(Math.abs(dx), Math.abs(dz)) == 2 ? Blocks.END_STONE_BRICKS.defaultBlockState() : Blocks.END_STONE.defaultBlockState(), 3);
                for (int dy = 1; dy <= 3; dy++) end.setBlock(h.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
            }
        end.setBlock(h, ModFirst.WELL_HEART.get().defaultBlockState(), 3);
        return h;
    }

    private static WellHeartBlockEntity heart(GameTestHelper h, ServerLevel end, BlockPos at) {
        if (end.getBlockEntity(at) instanceof WellHeartBlockEntity be) return be;
        throw new net.minecraft.gametest.framework.GameTestAssertException("the test well has no Heart");
    }

    private static void clear(GameTestHelper h, ServerLevel end, BlockPos heart, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++)
                for (int dy = -1; dy <= 3; dy++) end.setBlock(heart.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
        for (var f : end.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.TheFirst.class, new AABB(heart).inflate(48))) f.discard();
    }

    private static ServerLevel end(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        return end;
    }

    /**
     * Standing in a full well: it sinks for entrySinkTicks, then opens the Lattice on a guided trip to the locked star
     * (the lock spent, the well left dry); with no Lattice in the game-test world the way is refused and nothing is spent.
     * Unaimed, the way leads where an unaimed Sealed drink at the Heart would: the nearest standing well past
     * sealedDrinkIgnoreWithin.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void steppingIntoAFullWellStartsATripTowardTheNextWell(GameTestHelper h) {
        ServerLevel end = end(h);
        BlockPos at = well(end, 41000, 41000);
        WellHeartBlockEntity heart = heart(h, end, at);
        ServerPlayer p = player(h, end, at);
        try {
            h.assertTrue(WellSink.basin(p) == heart, "a player on the well's liquid is not in its basin");
            var expect = io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem.target(end, p, at.getX() + 0.5, at.getZ() + 0.5, p.getYRot(), true);
            var road = io.github.rowena151.endoverhaul.first.Wells.road(end, at.getX() + 0.5, at.getZ() + 0.5, p.getYRot(), null, EndOverhaulConfig.sealedDrinkIgnoreWithin());
            h.assertTrue(!WellEntryConfig.road() || road.isEmpty() || expect.isPresent() && expect.get()[0] == road.get().x() && expect.get()[1] == road.get().z(),
                    "unaimed, the well's way is not its well road");
            // With no well road (no other well near), the nearest standing well out to firstWells.locateFar (w5).
            var far = io.github.rowena151.endoverhaul.first.Wells.locateFar(end, at.getX() + 0.5, at.getZ() + 0.5, EndOverhaulConfig.sealedDrinkIgnoreWithin());
            h.assertTrue(!WellEntryConfig.road() || road.isPresent() || expect.isPresent() == far.isPresent() && (far.isEmpty() || expect.get()[0] == far.get().x() && expect.get()[1] == far.get().z()),
                    "unaimed with no well road, the well's way is not the nearest well out to locateFar");
            StarLock.set(p, 4242L, -600, 800);
            WellSink.Result r = null;
            for (int t = 1; t < WellEntryConfig.sinkTicks(); t++) {
                r = WellSink.tick(p);
                h.assertTrue(r.kind() == WellSink.Kind.SINKING, "tick " + t + " of standing in the well: " + r.kind());
            }
            h.assertTrue(r != null && r.target().map(a -> a[0] == -600 && a[1] == 800).orElse(false), "the sinking does not lead to the locked star");
            r = WellSink.tick(p);
            boolean lattice = h.getLevel().getServer().getLevel(ModLattice.LATTICE) != null;
            if (lattice) {
                h.assertTrue(r.kind() == WellSink.Kind.ENTERED, "the well did not take the player: " + r.kind());
                h.assertTrue(p.level().dimension() == ModLattice.LATTICE, "the well did not open the Lattice");
                LatticeTrip trip = p.getData(ModLattice.TRIP);
                h.assertTrue(trip.active() && trip.guided() && trip.targetX() == -600 && trip.targetZ() == 800, "the trip is not bound for the star: " + trip);
                h.assertTrue(StarLock.of(p).isEmpty(), "the well's way did not spend the lock");
                h.assertTrue(heart.full() != WellEntryConfig.empties(), "the liquid did not go with the traveller");
                h.assertTrue(heart.drains() == 0 || WellEntryConfig.countsAsDrain(), "entering counted as a draining");
            } else {
                h.assertTrue(r.kind() == WellSink.Kind.NO_LATTICE, "with no Lattice the well did something: " + r.kind());
                h.assertTrue(heart.full() && StarLock.of(p).isPresent() && p.level() == end, "a well with no Lattice to open spent something");
                h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.NO_LATTICE, "a refused way began sinking again without stepping out");
            }
        } finally {
            clear(h, end, at, p);
        }
        h.succeed();
    }

    /** A dry well (drained) takes no one, however long they stand in it; it does once it holds liquid again. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aDrainedWellTakesNoOne(GameTestHelper h) {
        ServerLevel end = end(h);
        BlockPos at = well(end, 41200, 41000);
        WellHeartBlockEntity heart = heart(h, end, at);
        ServerPlayer p = player(h, end, at);
        try {
            StarLock.set(p, 4243L, -600, 800);
            heart.drain(end);
            h.assertFalse(heart.full(), "the bottle did not drain the well");
            // Dry, the surface is the floor it looks: the player is lifted back onto it (aWellGoingDryLiftsWhoStandsInIt), and still in the basin.
            p.teleportTo(at.getX() + 1.5, at.getY() + 0.5, at.getZ() + 0.5);
            for (int t = 0; t < WellEntryConfig.sinkTicks() * 2; t++)
                h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.DRY, "a dry well began to take the player");
            h.assertTrue(p.level() == end && StarLock.of(p).isPresent(), "a dry well spent something");
            heart.rewind(EndOverhaulConfig.wellRefillTicks() + 20);
            heart.update(end);
            h.assertTrue(heart.full(), "the well did not refill");
            h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.SINKING, "a refilled well does not take the player");
        } finally {
            clear(h, end, at, p);
        }
        h.succeed();
    }

    /** A well going dry firms up under whoever stands shin-deep in it: they are lifted onto the surface, not left inside it. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aWellGoingDryLiftsWhoStandsInIt(GameTestHelper h) {
        BlockPos heart = new BlockPos(2, 2, 2);
        h.setBlock(heart, ModFirst.WELL_HEART.get().defaultBlockState());
        h.setBlock(heart.east(), ModFirst.VOID_WELL.get().defaultBlockState());
        var stand = h.spawn(net.minecraft.world.entity.EntityType.ARMOR_STAND, new net.minecraft.world.phys.Vec3(heart.east().getX() + 0.5, heart.getY() + 0.25, heart.getZ() + 0.5));
        h.runAfterDelay(2, () -> {
            h.assertTrue(stand.getY() < h.absolutePos(heart).getY() + 0.5, "the full surface did not give underfoot: y " + stand.getY());
            io.github.rowena151.endoverhaul.block.VoidWellBlock.setFull(h.getLevel(), h.absolutePos(heart), false);
            double y = stand.getY() - h.absolutePos(heart).getY();
            h.assertTrue(y >= 0.5 - 1.0E-6, "going dry left the stand inside the surface at " + y);
            h.succeed();
        });
    }

    /** No well takes a player again within entryCooldownTicks of an entry or a Lattice arrival. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aWellWaitsBeforeTakingTheSamePlayerAgain(GameTestHelper h) {
        ServerLevel end = end(h);
        BlockPos at = well(end, 41400, 41000);
        ServerPlayer p = player(h, end, at);
        try {
            StarLock.set(p, 4244L, -600, 800);
            WellSink.rest(p);
            if (WellEntryConfig.cooldownTicks() > 0)
                for (int t = 0; t < WellEntryConfig.sinkTicks() * 2; t++)
                    h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.COOLING, "a well took a player straight after a trip");
            long now = h.getLevel().getServer().overworld().getGameTime();
            p.getPersistentData().putLong(WellSink.REST, now - WellEntryConfig.cooldownTicks() - 1);
            h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.SINKING, "past its cooldown the well still waits");
        } finally {
            clear(h, end, at, p);
        }
        h.succeed();
    }

    /** Crouching while sinking cancels it (and stepping out does too): the sinking starts over, so it is never an accident. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void crouchingOutOfTheWellCancelsTheSinking(GameTestHelper h) {
        ServerLevel end = end(h);
        BlockPos at = well(end, 41600, 41000);
        WellHeartBlockEntity heart = heart(h, end, at);
        ServerPlayer p = player(h, end, at);
        try {
            StarLock.set(p, 4245L, -600, 800);
            int n = WellEntryConfig.sinkTicks();
            for (int t = 1; t < n; t++) WellSink.tick(p);
            p.setShiftKeyDown(true);
            h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.HELD, "crouching did not hold the player out of the liquid");
            p.setShiftKeyDown(false);
            for (int t = 1; t < n; t++)
                h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.SINKING, "after crouching the sinking did not start over (tick " + t + ")");
            // Stepped out onto the rim: nothing; back in, it starts over again.
            p.teleportTo(at.getX() + 2.5, at.getY() + 1, at.getZ() + 0.5);
            h.assertTrue(WellSink.basin(p) == null, "the rim counts as the well's liquid");
            h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.NONE, "out of the well, still sinking");
            p.teleportTo(at.getX() + 1.5, at.getY() + 0.25, at.getZ() + 0.5);
            for (int t = 1; t < n; t++)
                h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.SINKING, "stepping out did not cancel the sinking (tick " + t + ")");
            h.assertTrue(heart.full() && p.level() == end, "a cancelled sinking took the player or the liquid");
        } finally {
            clear(h, end, at, p);
        }
        h.succeed();
    }

    /**
     * A sinking that broke off (the player left the End mid-sink, or the ticks stopped) starts over when they are next in
     * the well: no stay is finished in a few ticks on the strength of an old one.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aBrokenOffSinkingStartsOver(GameTestHelper h) {
        ServerLevel end = end(h);
        BlockPos at = well(end, 42000, 41000);
        ServerPlayer p = player(h, end, at);
        StarLock.set(p, 4246L, -600, 800);
        int n = WellEntryConfig.sinkTicks();
        for (int t = 1; t < n; t++) WellSink.tick(p);
        BlockPos away = h.absolutePos(new BlockPos(1, 2, 1));
        p.teleportTo(h.getLevel(), away.getX() + 0.5, away.getY(), away.getZ() + 0.5, 0, 0); // out of the End a moment
        h.runAfterDelay(5, () -> {
            try {
                p.teleportTo(end, at.getX() + 1.5, at.getY() + 0.25, at.getZ() + 0.5, 0, 0);
                for (int t = 1; t < n; t++)
                    h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.SINKING, "a broken-off sinking carried on (tick " + t + " back)");
            } finally {
                clear(h, end, at, p);
            }
            h.succeed();
        });
    }

    /** The nearest standing seeded well to End (x, z) within 2048 blocks, or null. */
    private static FirstWellSites.Site seededWell(ServerLevel end, int x, int z) {
        for (FirstWellSites.Site s : EndLattice.wells(end.getSeed()).near(x, z, 2048))
            if (io.github.rowena151.endoverhaul.first.Wells.stands(end, s)) return s;
        return null;
    }

    /**
     * Well roads (w4 audit ticket A): a player facing east as the sinking begins is bound for a far well that way (within
     * roadConeDegrees of east, roadMinHop..roadMaxHop out), and the sinking line names the way. The test well stands
     * 1500 blocks due west of a seeded well, so at least one well lies dead ahead.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void facingEastTheWellLeadsEast(GameTestHelper h) {
        ServerLevel end = end(h);
        if (!WellEntryConfig.road()) {
            h.succeed();
            return;
        }
        FirstWellSites.Site east = seededWell(end, 46000, 41000);
        h.assertTrue(east != null, "no seeded well to aim at");
        int hop = (int) Math.round(Math.min(Math.max(1500, WellEntryConfig.roadMinHop() + 64), WellEntryConfig.roadMaxHop() - 64));
        BlockPos at = well(end, east.x() - hop, east.z());
        ServerPlayer p = player(h, end, at);
        try {
            p.setYRot(-90); // east
            WellSink.Result r = WellSink.tick(p);
            h.assertTrue(r.kind() == WellSink.Kind.SINKING && r.target().isPresent(), "facing east the well did not begin to take the player: " + r.kind());
            int[] to = r.target().get();
            double dx = to[0] - at.getX(), dz = to[1] - at.getZ(), d = Math.hypot(dx, dz);
            double off = Math.toDegrees(Math.acos(dx / d));
            h.assertTrue(dx > 0 && off <= WellEntryConfig.roadConeDegrees() + 1.0E-6, "facing east the road leads " + Math.round(off) + " degrees off east, to " + to[0] + "," + to[1]);
            h.assertTrue(d >= WellEntryConfig.roadMinHop() && d <= WellEntryConfig.roadMaxHop(), "the road east is " + Math.round(d) + " blocks");
            // Turning while sinking does not change the way; stepping out and back in facing west picks again.
            p.setYRot(90);
            WellSink.Result held = WellSink.tick(p);
            h.assertTrue(held.target().map(a -> a[0] == to[0] && a[1] == to[1]).orElse(false), "turning mid-sink changed the road");
            p.teleportTo(at.getX() + 2.5, at.getY() + 1, at.getZ() + 0.5);
            WellSink.tick(p);
            p.teleportTo(at.getX() + 1.5, at.getY() + 0.25, at.getZ() + 0.5);
            WellSink.Result west = WellSink.tick(p);
            h.assertTrue(west.target().map(a -> a[0] < at.getX() || a[0] != to[0] || a[1] != to[1]).orElse(true), "facing west after stepping out the road still led east");
            // The line names the way.
            var line = WellSink.sinkingLine(at, to);
            h.assertTrue(line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                    && tc.getKey().equals("message.endoverhaul.well_entry.sinking_to"), "the sinking line names no way: " + line.getString());
        } finally {
            clear(h, end, at, p);
        }
        h.succeed();
    }

    /**
     * A trip and its return never pick the source well: out of seeded well A facing B, then back at B facing A, the road
     * leads elsewhere (the player's endoverhaul_well_from remembers A), unless A is the only well in reach.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aReturnTripNeverLeadsStraightBack(GameTestHelper h) {
        ServerLevel end = end(h);
        if (!WellEntryConfig.road() || !WellEntryConfig.roadSkipLast()) {
            h.succeed();
            return;
        }
        FirstWellSites.Site a = seededWell(end, 43000, 41000);
        h.assertTrue(a != null, "no seeded well to start from");
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            StarLock.clear(p);
            p.getPersistentData().remove(WellSink.FROM);
            double ignore = EndOverhaulConfig.sealedDrinkIgnoreWithin();
            int checked = 0;
            for (double yaw : new double[] {-90, 90, 0, 180}) {
                var b = io.github.rowena151.endoverhaul.first.Wells.road(end, a.x(), a.z(), yaw, null, ignore);
                if (b.isEmpty()) continue;
                WellSink.markFrom(p, a.x(), a.z()); // as entering A does
                h.assertTrue(WellSink.lastFrom(p).equals(new WellRoute.Point(a.x(), a.z())), "the well entered is not remembered");
                double back = Math.toDegrees(Math.atan2(-(a.x() - b.get().x()), a.z() - b.get().z()));
                var ret = io.github.rowena151.endoverhaul.first.Wells.road(end, b.get().x(), b.get().z(), back, WellSink.lastFrom(p), ignore);
                h.assertTrue(ret.isPresent(), "no road back out of " + b.get());
                WellRoute.Point src = new WellRoute.Point(a.x(), a.z());
                if (ret.get().equals(src)) // allowed only when A is the one well in reach of B, whichever way they face
                    for (double y : new double[] {-90, 90, 0, 180})
                        h.assertTrue(io.github.rowena151.endoverhaul.first.Wells.road(end, b.get().x(), b.get().z(), y, null, ignore).map(src::equals).orElse(true),
                                "the return from " + b.get() + " led straight back to " + a);
                checked++;
            }
            h.assertTrue(checked > 0, "no road out of the seeded well at " + a.x() + "," + a.z());
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** A trip that ends at a well (or back out where one was entered) sets the traveller on its rim, never in its liquid. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTripToAWellLandsBesideItNotInIt(GameTestHelper h) {
        ServerLevel end = end(h);
        BlockPos at = well(end, 41800, 41000);
        try {
            BlockPos in = io.github.rowena151.endoverhaul.travel.PositionalTravel.endLanding(end, at.getX(), at.getZ());
            h.assertTrue(Math.abs(in.getX() - at.getX()) <= 1 && Math.abs(in.getZ() - at.getZ()) <= 1, "the plain landing was not in the well: " + in);
            BlockPos land = LatticeTravel.besideWell(end, in, at.getX() + 100, at.getZ() + 0.5);
            int d = WellEntryConfig.landDistance();
            h.assertTrue(land.getX() - at.getX() == d && Math.abs(land.getZ() - at.getZ()) <= 1, "the landing is not on the rim toward where the trip came from: " + land);
            BlockPos back = LatticeTravel.besideWell(end, in, at.getX() + 0.5, at.getZ() + 0.5); // crouched out at the well
            h.assertTrue(Math.max(Math.abs(back.getX() - at.getX()), Math.abs(back.getZ() - at.getZ())) >= 2, "a crouch-out landed in the well: " + back);
        } finally {
            for (int dx = -6; dx <= 6; dx++)
                for (int dz = -6; dz <= 6; dz++)
                    for (int dy = -1; dy <= 3; dy++) end.setBlock(at.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
        }
        h.succeed();
    }
}
