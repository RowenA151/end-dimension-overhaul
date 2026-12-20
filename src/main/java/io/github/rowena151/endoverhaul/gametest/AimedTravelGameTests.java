package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.sky.SkyLore;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import io.github.rowena151.endoverhaul.travel.LatticeTrip;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Aimed travel (Rowen, 2026-12-18): a star read through a First-sight spyglass is locked as a travel target; Dimensional
 * Phase from the Overworld lands at it, a Sealed First Liquid drunk in the End crosses the Lattice to it (or to the
 * nearest First well); unaimed, Phase shifts as it always did.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class AimedTravelGameTests {
    private AimedTravelGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        StarLock.clear(p);
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static double flat(ServerPlayer p, double x, double z) {
        return Math.hypot(p.getX() - x - 0.5, p.getZ() - z - 0.5);
    }

    private static ItemStack firstSightGlass(GameTestHelper h) {
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        glass.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.FIRST_SIGHT), 1);
        return glass;
    }

    /** A star aimed at, then Phase drunk in the Overworld: the End, at the star's place; the lock is spent. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void phaseWithALockedStarLandsAtItInTheEnd(GameTestHelper h) {
        h.assertTrue(h.getLevel().dimension() == Level.OVERWORLD, "the game-test level is not the Overworld");
        ServerPlayer p = player(h);
        // The lock a First-sight scan makes: the light's place in End space, saved on the player.
        SkyGraph.Node star = new SkyGraph.Node(700, -900, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false, 0x5EEDL);
        StarLock.aim(p, star);
        h.assertTrue(StarLock.of(p).map(l -> l.id() == star.id() && l.x() == 700 && l.z() == -900).orElse(false), "aiming did not lock the star");
        var reg = h.getLevel().registryAccess();
        StarLock back = StarLock.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,
                StarLock.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, p.getData(ModLattice.STAR_LOCK)).getOrThrow()).getOrThrow();
        h.assertTrue(back.equals(p.getData(ModLattice.STAR_LOCK)), "the lock does not save");
        // It lapses after sky.lockMinutes.
        h.assertFalse(back.holds(back.until()), "a lock holds past its time");
        ModPotions.PHASE.get().applyInstantenousEffect(null, p, p, 0, 1.0);
        h.assertTrue(StarLock.of(p).isEmpty(), "Phase did not spend the lock");
        double r = EndOverhaulConfig.endLandingSearchRadius() * Math.sqrt(2) + 2; // the search walks square rings
        h.succeedWhen(() -> {
            h.assertTrue(p.level().dimension() == Level.END, "Phase with a locked star did not reach the End");
            h.assertTrue(flat(p, 700, -900) <= r, "landed " + Math.round(flat(p, 700, -900)) + " blocks from the star");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** No star aimed: Phase shifts Overworld to End at the standard scale, as before. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void unaimedPhaseStillShiftsAtTheStandardScale(GameTestHelper h) {
        ServerPlayer p = player(h);
        double x = p.getX(), z = p.getZ();
        double f = EndOverhaulConfig.scale().factor(Level.OVERWORLD.location().toString(), Level.END.location().toString()).orElse(8.0);
        // An expired lock counts for nothing.
        p.setData(ModLattice.STAR_LOCK, new StarLock(true, 1, 5000, 5000, h.getLevel().getServer().overworld().getGameTime() - 1));
        ModPotions.PHASE.get().applyInstantenousEffect(null, p, p, 0, 1.0);
        double r = EndOverhaulConfig.endLandingSearchRadius() * Math.sqrt(2) + 2; // the search walks square rings
        h.succeedWhen(() -> {
            h.assertTrue(p.level().dimension() == Level.END, "unaimed Phase did not reach the End");
            double d = Math.hypot(p.getX() - x * f, p.getZ() - z * f);
            h.assertTrue(d <= r, "unaimed Phase landed " + Math.round(d) + " blocks from x" + f);
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /**
     * A Sealed First Liquid drunk in the End with a star locked: into the Lattice on a guided trip to the star, which
     * ends on the island surface there. Outside the End it is not drunk; sneak-used it unseals.
     */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sealedFirstLiquidCarriesThroughTheLatticeToTheLockedStar(GameTestHelper h) {
        ServerPlayer p = player(h);
        ItemStack sealed = new ItemStack(ModFirst.SEALED_FIRST_LIQUID.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, sealed);
        // Not in the End: nothing happens.
        var r0 = sealed.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertFalse(r0.getResult().consumesAction() || p.isUsingItem(), "a Sealed First Liquid was drunk outside the End");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "a refused drink used the liquid");
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        p.teleportTo(end, 400.5, 120, 400.5, 0, 0);
        h.assertTrue(p.level() == end, "the player is not in the End");
        StarLock.set(p, 77L, -600, 800);
        boolean lattice = h.getLevel().getServer().getLevel(ModLattice.LATTICE) != null;
        ItemStack after = p.getMainHandItem().finishUsingItem(end, p);
        if (lattice) {
            h.assertTrue(p.level().dimension() == ModLattice.LATTICE, "the drink did not open the Lattice");
            LatticeTrip trip = p.getData(ModLattice.TRIP);
            h.assertTrue(trip.active() && trip.guided() && trip.targetX() == -600 && trip.targetZ() == 800,
                    "the trip is not bound for the star: " + trip);
            h.assertTrue(trip.entryX() == 400 && trip.entryZ() == 400, "the trip does not start where it was drunk: " + trip);
            h.assertTrue(StarLock.of(p).isEmpty(), "the drink did not spend the lock");
            h.assertTrue(after.getCount() == 1 && p.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the drink did not use one liquid for a bottle");
        } else {
            // The game-test world (a flat preset) has no Lattice dimension: the drink is refused and nothing is spent;
            // the trip itself is driven by hand below (LatticeTravel.tick never asks which level it is in).
            h.assertTrue(after.getCount() == 2 && StarLock.of(p).isPresent(), "a drink with no Lattice to open spent something");
            p.setData(ModLattice.TRIP, LatticeTrip.guided(new io.github.rowena151.endoverhaul.lattice.LatticeNav.State(400.5, 400.5, 0, 0, 0, false, 400, 400), 0, -600, 800));
            StarLock.clear(p);
        }
        // The gaze steers nothing: looking away, the trip still ends at the star.
        p.setXRot(-80);
        for (int t = 0; t < 2400 && p.getData(ModLattice.TRIP).active(); t++) LatticeTravel.tick(p);
        h.assertTrue(p.level().dimension() == Level.END, "the guided trip never arrived");
        double r = EndOverhaulConfig.endLandingSearchRadius() * Math.sqrt(2) + 2; // the search walks square rings
        h.assertTrue(flat(p, -600, 800) <= r, "arrived " + Math.round(flat(p, -600, 800)) + " blocks from the star");
        h.assertFalse(p.getData(ModLattice.TRIP).active(), "the trip did not end on arrival");
        // No star locked: bound along the well road the drinker faces (or, with none, the nearest First well; with none in reach, not drunk at all).
        var well = io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem.target(end, p);
        boolean road = io.github.rowena151.endoverhaul.config.WellEntryConfig.road() && io.github.rowena151.endoverhaul.config.WellEntryConfig.roadForSealed();
        var expect = road
                ? io.github.rowena151.endoverhaul.first.Wells.road(end, p.getX(), p.getZ(), p.getYRot(), io.github.rowena151.endoverhaul.first.WellSink.lastFrom(p), EndOverhaulConfig.sealedDrinkIgnoreWithin()).map(s -> new int[] {s.x(), s.z()})
                : io.github.rowena151.endoverhaul.first.Wells.nearest(end, p.getX(), p.getZ(), EndOverhaulConfig.sealedDrinkIgnoreWithin()).map(s -> new int[] {s.x(), s.z()});
        if (expect.isEmpty()) // with neither, the nearest well out to firstWells.locateFar (w5)
            expect = io.github.rowena151.endoverhaul.first.Wells.locateFar(end, p.getX(), p.getZ(), EndOverhaulConfig.sealedDrinkIgnoreWithin()).map(s -> new int[] {s.x(), s.z()});
        h.assertTrue(well.isPresent() == expect.isPresent() && (expect.isEmpty() || well.get()[0] == expect.get()[0] && well.get()[1] == expect.get()[1]),
                "unaimed, the drink is not bound along the well road");
        // The drink's chat line is measured from where it was drunk: 1,200 blocks east and 1,200 north reads northeast, about 1,700.
        var line = io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem.boundLine(100.5, 100.5, new int[] {1300, -1100});
        h.assertTrue(line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                && tc.getArgs().length == 2 && tc.getArgs()[0] instanceof net.minecraft.network.chat.Component w
                && w.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents wc
                && wc.getKey().equals("message.endoverhaul.well_entry.dir.northeast") && "1,700".equals(tc.getArgs()[1]),
                "the drink's line is wrong: " + line.getString());
        // Sneak-used, it unseals into First Liquid as before.
        p.setShiftKeyDown(true);
        p.getMainHandItem().use(end, p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(ModFirst.FIRST_LIQUID.get()) == EndOverhaulConfig.sealedLiquidYield(), "sneak-use did not unseal");
        done(h, p);
    }

    /**
     * 2026-12-20 "even the liquid instantly forces you to exit": a guided trip is a flight of seconds (holdSeconds still,
     * then at least flightMinSeconds), and a crouch carried in from before the trip never ends it: only one begun in
     * the Lattice, after letting go, takes the traveller back out where they came in.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aLatticeTripLastsSecondsAndOnlyAFreshCrouchLeavesIt(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        p.teleportTo(end, 400.5, 120, 400.5, 0, 0);
        var start = new io.github.rowena151.endoverhaul.lattice.LatticeNav.State(400.5, 400.5, 0, 0, 0, false, 400, 400);
        p.setData(ModLattice.TRIP, LatticeTrip.guided(start, 0, 460, 400)); // a well 60 blocks off: no trip to speak of, once
        int least = EndOverhaulConfig.latticeHoldTicks() + EndOverhaulConfig.latticeFlight().ticks(60);
        // Sneaking all the while (as at the well): the trip goes on, and lasts its full flight.
        p.setShiftKeyDown(true);
        int ticks = 0;
        while (ticks < 2000 && p.getData(ModLattice.TRIP).active()) {
            LatticeTravel.tick(p);
            ticks++;
        }
        h.assertTrue(p.level().dimension() == Level.END, "the trip did not end in the End");
        h.assertTrue(ticks >= least, "the trip was over in " + ticks + " ticks, not at least " + least);
        h.assertTrue(flat(p, 460, 400) < flat(p, 400, 400), "a held crouch took the traveller back, not on to the well");
        // A fresh crouch, after letting go, takes them back to where they came in.
        p.teleportTo(end, 400.5, 120, 400.5, 0, 0);
        p.setData(ModLattice.TRIP, LatticeTrip.guided(start, 0, 9000, 400));
        p.setShiftKeyDown(false);
        LatticeTravel.tick(p);
        p.setShiftKeyDown(true);
        for (int t = 0; t <= EndOverhaulConfig.latticeLeaveTicks() && p.getData(ModLattice.TRIP).active(); t++) LatticeTravel.tick(p);
        h.assertFalse(p.getData(ModLattice.TRIP).active(), "a fresh crouch did not end the trip");
        h.assertTrue(flat(p, 400, 400) < flat(p, 9000, 400), "a fresh crouch did not go back where the trip began");
        p.setShiftKeyDown(false);
        done(h, p);
    }

    /**
     * Spyglass Improvements' hotkey zooms with no item raised; the client says so with its scan. The server then reads
     * only a glass the player really has: none in survival (a worn one needs Curios, which the game tests lack; the
     * choice among worn glasses is unit-tested in GlassPickTest), a First-sight glass from the inventory in creative.
     */
    @GameTest(template = "empty")
    public static void aHotkeyScanNeedsAFirstSightGlassThePlayerHas(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().clearContent();
        p.getInventory().add(firstSightGlass(h));
        h.assertFalse(SkyLore.canScan(p, true), "a survival player with no glass worn or raised scanned by the hotkey");
        h.assertFalse(SkyLore.canScan(p, false), "a glass in the inventory scanned without the hotkey");
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(SkyLore.canScan(p, true), "a creative hotkey zoom did not read through the First-sight glass carried");
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.SPYGLASS));
        h.assertFalse(SkyLore.canScan(p, true), "a creative hotkey zoom through a plain glass read names");
        done(h, p);
    }

    /**
     * The server checks a scan before it locks anything: the star must be one the player's glass could show, at night
     * in the Overworld. Beyond a plain spyglass's reach (sky.spyglassRange) it is refused; within it, it locks; by day
     * nothing is read. Time, rain and the lights shown are set and put back within this one tick.
     */
    @GameTest(template = "empty")
    public static void aScanOfAStarOutOfTheGlassesReachIsRefused(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setGameMode(GameType.CREATIVE);
        p.getInventory().clearContent();
        p.getInventory().add(firstSightGlass(h));
        ServerLevel level = h.getLevel();
        p.teleportTo(level, p.getX(), level.getMaxBuildHeight() - 4, p.getZ(), 0, 0);
        double s = io.github.rowena151.endoverhaul.sky.SkySync.viewerScale(), ex = p.getX() * s, ez = p.getZ() * s;
        double range = EndOverhaulConfig.skySpyglassRange();
        SkyGraph.Node near = new SkyGraph.Node(ex + range * 0.5, ez, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false, 0xA11CEL);
        SkyGraph.Node far = new SkyGraph.Node(ex, ez + range * 1.05, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false, 0xB0BL);
        long day = level.getDayTime();
        float rain = level.getRainLevel(1.0F);
        try {
            level.setRainLevel(0);
            level.setDayTime(18000);
            io.github.rowena151.endoverhaul.sky.SkySync.withShown(java.util.List.of(near, far), () -> {
                SkyLore.scanned(p, far.id(), true);
                h.assertTrue(StarLock.of(p).isEmpty(), "a star past the spyglass's reach was locked");
                SkyLore.scanned(p, near.id(), true);
                h.assertTrue(StarLock.of(p).map(l -> l.id() == near.id()).orElse(false), "a star within the spyglass's reach did not lock");
                StarLock.clear(p);
                level.setDayTime(6000);
                SkyLore.scanned(p, near.id(), true);
                h.assertTrue(StarLock.of(p).isEmpty(), "a star was read by day");
            });
        } finally {
            level.setDayTime(day);
            level.setRainLevel(rain);
        }
        done(h, p);
    }

    /** A locked star past the End's world border lands inside it, the same for Phase and the Sealed First Liquid. */
    @GameTest(template = "empty")
    public static void aLockedStarPastTheBorderIsKeptInside(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        var border = end.getWorldBorder();
        double far = border.getCenterX() + border.getSize();
        StarLock.set(p, 99L, far, -far);
        p.teleportTo(end, 400.5, 120, 400.5, 0, 0);
        var target = io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem.target(end, p);
        int[] at = StarLock.of(p).orElseThrow().endBlock(border);
        h.assertTrue(target.isPresent() && target.get()[0] == at[0] && target.get()[1] == at[1], "the drink and Phase disagree on where the star is");
        h.assertTrue(border.isWithinBounds(at[0], at[1]) && border.getDistanceToBorder(at[0] + 0.5, at[1] + 0.5) >= StarLock.BORDER_MARGIN - 1,
                "the landing is not inside the border: " + at[0] + ", " + at[1]);
        StarLock.clear(p);
        done(h, p);
    }
}
