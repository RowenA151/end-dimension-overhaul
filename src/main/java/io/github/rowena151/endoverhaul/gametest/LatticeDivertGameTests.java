package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.LatticeSkyConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.LatticeNav;
import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.skylayer.KnownStars;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import io.github.rowena151.endoverhaul.travel.LatticeRoad;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import io.github.rowena151.endoverhaul.travel.LatticeTrip;
import io.github.rowena151.endoverhaul.worldgen.FirstSites;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Lattice shows the road (w5 B): a traveller who holds their gaze on a passing well's figure and jumps comes out at
 * that well, on its rim; a jump with the gaze elsewhere does nothing. Mock players have no channel, so this asserts on
 * the trip, not the view.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LatticeDivertGameTests {
    private LatticeDivertGameTests() {}

    /** Whether a ride past the well at {@code s} shows it to {@code p}. */
    private static boolean passes(ServerPlayer p, FirstWellSites.Site s) {
        int x = s.x() - 200, z = s.z();
        int[] seen = LatticeRoad.look(p, LatticeTrip.guided(new LatticeNav.State(x, z, 0, 0, 0, false, x - 3000, z), 0, x, z + 9000), x, z);
        for (int i = 0; i + 1 < seen.length; i += 2) if (seen[i] == s.x() && seen[i + 1] == s.z()) return true;
        return false;
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aGazeAndAJumpTurnTheTripAsideToAPassingWell(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        var l = EndLattice.get(h.getLevel().getServer());
        FirstWellSites.Site s = null;
        for (FirstWellSites.Site c : FirstSites.wells(l).near(52000, -52000, 4000))
            if (FirstSites.standing(l, c.ri(), c.rj()).isPresent()) {
                s = c;
                break;
            }
        h.assertTrue(s != null, "no standing seeded well near (52000, -52000)");
        BlockPos heart = well(end, s.x(), s.z());
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        StarLock.clear(p);
        // Bound well off to the side, so the passing well stands clear of the bound figure (one inside it can never be picked).
        p.setData(ModLattice.KNOWN_WELLS, io.github.rowena151.endoverhaul.first.KnownWells.NONE);
        h.assertTrue(!passes(p, s), "a well the traveller has never been to shows as a stop");
        p.setData(ModLattice.KNOWN_WELLS, io.github.rowena151.endoverhaul.first.KnownWells.NONE.with(s.x(), s.z()));
        int ex = s.x() - 800, ez = s.z(), tx = s.x() + 200, tz = s.z() + 1400;
        try {
            p.teleportTo(end, ex + 0.5, 120, ez + 0.5, 0, 0);
            p.setData(ModLattice.TRIP, LatticeTrip.guided(new LatticeNav.State(ex + 0.5, ez + 0.5, 0, 0, 0, false, ex, ez), 0, tx, tz));
            double floor = LatticeTravel.parking(0).y;
            int hold = EndOverhaulConfig.latticeHoldTicks(), look = LatticeSkyConfig.divertLookTicks();
            boolean blindJumped = false, diverted = false;
            int aimedFor = 0;
            for (int t = 0; t < 2400 && p.getData(ModLattice.TRIP).active() && !diverted; t++) {
                LatticeTrip trip = p.getData(ModLattice.TRIP);
                boolean flying = trip.flown() > hold + 1;
                if (flying && !blindJumped) {
                    // A jump with the gaze straight down: no well is in the cone, nothing happens.
                    p.setXRot(90);
                    p.teleportTo(LatticeTravel.parking(0).x, floor + 0.6, LatticeTravel.parking(0).z);
                    LatticeTravel.tick(p);
                    h.assertTrue(p.getData(ModLattice.TRIP).diverts() == 0 && p.getData(ModLattice.TRIP).targetX() == tx, "a blind jump turned the trip");
                    p.teleportTo(LatticeTravel.parking(0).x, floor, LatticeTravel.parking(0).z);
                    blindJumped = true;
                    continue;
                }
                if (flying) {
                    // Gaze on the well's figure as the sky draws it from where the trip is.
                    var c = LatticeSky.wells(trip.x(), trip.z(), List.<int[]>of(new int[] {s.x(), s.z()}), LatticeSkyConfig.wellLook(), EndOverhaulConfig.latticeSky()).get(0);
                    p.setYRot((float) Math.toDegrees(Math.atan2(-c.centre().x(), c.centre().z())));
                    p.setXRot((float) -Math.toDegrees(Math.asin(c.centre().y())));
                    aimedFor++;
                    if (aimedFor > look + 2) p.teleportTo(LatticeTravel.parking(0).x, floor + 0.6, LatticeTravel.parking(0).z);
                }
                LatticeTravel.tick(p);
                LatticeTrip after = p.getData(ModLattice.TRIP);
                if (after.active() && after.diverts() > 0) {
                    h.assertTrue(after.targetX() == s.x() && after.targetZ() == s.z(), "the trip turned to the wrong place: " + after.targetX() + " " + after.targetZ());
                    h.assertTrue(after.entryX() == ex && after.entryZ() == ez, "turning aside lost the way home");
                    diverted = true;
                }
            }
            h.assertTrue(diverted, "a held gaze and a jump never turned the trip aside");
            p.teleportTo(LatticeTravel.parking(0).x, floor, LatticeTravel.parking(0).z);
            int ticks = 0;
            while (ticks < 2400 && p.getData(ModLattice.TRIP).active()) {
                LatticeTravel.tick(p);
                ticks++;
            }
            h.assertTrue(ticks >= EndOverhaulConfig.latticeFlight().ticks(0) - 2, "the turned leg was over in " + ticks + " ticks");
            h.assertTrue(p.level() == end, "the trip did not end in the End");
            double dx = p.getX() - heart.getX() - 0.5, dz = p.getZ() - heart.getZ() - 0.5;
            double off = Math.max(Math.abs(dx), Math.abs(dz));
            h.assertTrue(off >= 2 && off <= WellEntryConfig.landDistance() + 1.5, "the traveller did not come out on the passing well's rim: " + p.blockPosition() + " heart " + heart);
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
            for (int dx = -6; dx <= 6; dx++)
                for (int dz = -6; dz <= 6; dz++)
                    for (int dy = -1; dy <= 3; dy++) end.setBlock(heart.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
        }
        h.succeed();
    }

    /**
     * The Lattice shows the Fixed Stars by a trip's way without being asked, and carries no one to them: a gaze and a jump
     * does nothing until they have touched the star, and once they have touched the star turns the trip to its Halo.
     */
    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aFixedStarIsAStopTheTravellerMayChoose(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ServerLevel end = server.getLevel(Level.END);
        var along = SkyLayout.halosAlong(EndLattice.get(server), SkyConfig.layout(), 90000, 90000, 90000, 90000, 12000, 1);
        h.assertTrue(!along.isEmpty(), "no Halo near (90000, 90000)");
        SkyLayout.Halo halo = along.get(0);
        int[] land = SkyLayout.haloLanding(halo);
        int ex = halo.x() - 900, ez = halo.z(), tx = halo.x() - 900, tz = halo.z() + 2500;
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        StarLock.clear(p);
        try {
            p.teleportTo(end, ex + 0.5, 120, ez + 0.5, 0, 0);
            h.assertTrue(!SkyRuntime.skyOpen(p), "a new player's sky is open");
            for (boolean touched : new boolean[] {false, true}) {
                if (touched) p.setData(ModLattice.KNOWN_STARS, KnownStars.NONE.with(halo.x(), halo.z()));
                p.setData(ModLattice.TRIP, LatticeTrip.guided(new LatticeNav.State(ex + 0.5, ez + 0.5, 0, 0, 0, false, ex, ez), 0, tx, tz));
                var park = LatticeTravel.parking(0);
                int flying = 0;
                for (int t = 0; t < 2400; t++) {
                    LatticeTrip trip = p.getData(ModLattice.TRIP);
                    h.assertTrue(trip.active() && trip.targetX() == tx && trip.targetZ() == tz || trip.diverts() > 0, "the trip did not keep to its own way");
                    if (trip.diverts() > 0 || flying > LatticeSkyConfig.divertLookTicks() + 10) break;
                    int[] stars = LatticeRoad.stars(p, trip);
                    int shown = -1;
                    for (int i = 0; i < stars.length; i += 3) if (stars[i] == halo.x() && stars[i + 1] == halo.z()) shown = stars[i + 2];
                    h.assertTrue(shown == (touched ? 1 : 0), "the star by the way shows as " + shown + ", touched " + touched);
                    if (trip.flown() > EndOverhaulConfig.latticeHoldTicks() + 1) {
                        var c = LatticeRoad.starDirs(List.<int[]>of(new int[] {halo.x(), halo.z()}), trip.x(), trip.z(), tx, tz).get(0);
                        p.setYRot((float) Math.toDegrees(Math.atan2(-c.x(), c.z())));
                        p.setXRot((float) -Math.toDegrees(Math.asin(c.y())));
                        flying++;
                        p.teleportTo(park.x, park.y + (flying > LatticeSkyConfig.divertLookTicks() + 2 && flying % 2 == 0 ? 0.6 : 0), park.z);
                    }
                    LatticeTravel.tick(p);
                }
                LatticeTrip after = p.getData(ModLattice.TRIP);
                if (!touched) h.assertTrue(after.diverts() == 0, "a star shut to the traveller took them");
                else h.assertTrue(after.diverts() == 1 && after.targetX() == land[0] && after.targetZ() == land[2],
                        "a gaze and a jump did not turn the trip to the star: " + after.diverts() + " " + after.targetX() + " " + after.targetZ());
            }
        } finally {
            server.getPlayerList().remove(p);
        }
        h.succeed();
    }

    /**
     * The parking cell leaves room for the jump that turns a trip aside: a real player's jump is stopped by the cell's
     * ceiling, and under a 2-high cell it rose 0.2, never the divertRise the server waits for (game tests teleport).
     */
    @GameTest(template = "empty5")
    public static void theParkingCellLeavesRoomForAJump(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        LatticeTravel.buildCell(h.getLevel(), net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(floor)));
        int air = 0;
        while (air < 8 && h.getBlockState(floor.above(air)).isAir()) air++;
        h.assertTrue(h.getBlockState(floor.below()).is(Blocks.BARRIER), "no floor under the parking spot");
        h.assertTrue(h.getBlockState(floor.above(air)).is(Blocks.BARRIER), "no ceiling over the parking spot");
        // Standing height 1.8, plus the rise that counts as a jump, must fit under the ceiling.
        h.assertTrue(air - 1.8 > LatticeSkyConfig.divertRise(), "a jump in the cell can rise only " + (air - 1.8) + ", divertRise is " + LatticeSkyConfig.divertRise());
        h.succeed();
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
}
