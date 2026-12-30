package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.TripConfig;
import io.github.rowena151.endoverhaul.firstsight.FirstSightTrip;
import io.github.rowena151.endoverhaul.firstsight.TripCost;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.sky.StarLock;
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
 * The First-sight trip (Rowen, 2026-12-21): the price, refunds on a cancelled charge, nothing spent when the levels fall
 * short, the per-player cooldown, no charge while shaken by a hurt, and friends who join by crouching and pay their share.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FirstSightTripGameTests {
    private FirstSightTripGameTests() {}

    private static int nextId = 0;

    /** A survival player in the End at (x, z), {@code levels} levels, a First-sight spyglass raised. */
    @SuppressWarnings("removal")
    private static ServerPlayer traveller(GameTestHelper h, double x, double z, int levels) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        StarLock.clear(p);
        p.getPersistentData().remove(FirstSightTrip.COOLDOWN);
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        p.teleportTo(end, x, 140, z, 0, 0);
        p.hasChangedDimension(); // a mock client never says it has loaded the End: it would stay invulnerable
        p.getAbilities().flying = true;
        p.setExperienceLevels(levels);
        raise(h, p);
        return p;
    }

    private static void raise(GameTestHelper h, ServerPlayer p) {
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        glass.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(io.github.rowena151.endoverhaul.enchant.SightGlass.KEY), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        p.startUsingItem(InteractionHand.MAIN_HAND);
    }

    /** A well target {@code d} blocks east of {@code p}, locked. */
    private static FirstSightTrip.Lock lockWell(ServerPlayer p, double d) {
        FirstSightTrip.Target t = new FirstSightTrip.Target(0x7121_0000L + nextId++, FirstSightTrip.Kind.WELL, p.getX() + d, p.getZ(), -1);
        io.github.rowena151.endoverhaul.sky.SkyLore.get(p.server).visit(p.getUUID(), t.id());
        return FirstSightTrip.lockEnd(p, t);
    }

    /** The glass names a place its holder has never been to and says so, but starts no trip there; once they have been, it does. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theGlassCarriesOnlyWhereYouHaveBeen(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_200.5, 3_000.5, 50);
        FirstSightTrip.Target t = new FirstSightTrip.Target(0x7121_0000L + nextId++, FirstSightTrip.Kind.WELL, p.getX() + 900, p.getZ(), -1);
        FirstSightTrip.lockEnd(p, t);
        h.assertTrue(FirstSightTrip.locked(p).isPresent(), "a place they have never been to is not named");
        h.assertTrue(FirstSightTrip.hold(p, t.id(), false) == FirstSightTrip.Start.UNKNOWN && !FirstSightTrip.charging(p) && p.experienceLevel == 50,
                "the glass charges toward a place they have never been to");
        io.github.rowena151.endoverhaul.sky.SkyLore.get(p.server).visit(p.getUUID(), t.id());
        h.assertTrue(FirstSightTrip.hold(p, t.id(), false) == FirstSightTrip.Start.STARTED, "the glass does not charge toward a place they have been to");
        gone(h, p);
        h.succeed();
    }

    private static void gone(GameTestHelper h, ServerPlayer... ps) {
        for (ServerPlayer p : ps) {
            FirstSightTrip.cancelAll(p, "lost");
            h.getLevel().getServer().getPlayerList().remove(p);
        }
    }

    /** The price follows the plan's formula: trip km + 2 x km off a well, +5 from the Overworld; creative is free. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void thePriceFollowsTheFormula(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_000.5, 3_000.5, 50);
        FirstSightTrip.Lock l = lockWell(p, 900);
        h.assertTrue(StarLock.of(p).map(s -> s.id() == l.target().id()).orElse(false), "locking did not set the star lock");
        double d = Math.hypot(l.landX() - p.getX(), l.landZ() - p.getZ());
        int want = TripCost.base(TripConfig.cost(), d, l.offWell(), false);
        FirstSightTrip.Quote q = FirstSightTrip.quote(p, l);
        h.assertTrue(q.cost() == want && q.base() == want, "price " + q.cost() + ", formula " + want);
        if (!l.walled()) h.assertTrue(q.cost() == 3, "900 blocks to a well should cost 3 levels, got " + q.cost());
        // From the Overworld: the crossing on top, measured from your place x8.
        ServerPlayer o = traveller(h, 0, 0, 50);
        o.teleportTo(h.getLevel(), 10.5, -50, 10.5, 0, 0);
        o.hasChangedDimension();
        raise(h, o);
        FirstSightTrip.Lock ol = FirstSightTrip.lock(o, l.target());
        double od = Math.hypot(ol.landX() - o.getX() * 8, ol.landZ() - o.getZ() * 8);
        int owWant = TripCost.base(TripConfig.cost(), od, ol.offWell(), true);
        h.assertTrue(FirstSightTrip.quote(o, ol).cost() == owWant, "Overworld price " + FirstSightTrip.quote(o, ol).cost() + ", formula " + owWant);
        p.getAbilities().instabuild = true;
        h.assertTrue(FirstSightTrip.quote(p, l).cost() == 0, "creative is not free");
        gone(h, p, o);
        h.succeed();
    }

    /** Too few levels: no charge, nothing spent, the lock kept. In the Nether nothing at all. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tooFewLevelsSpendsNothing(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_100.5, 3_000.5, 1);
        FirstSightTrip.Lock l = lockWell(p, 5000);
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.POOR, "a charge began without the levels");
        h.assertTrue(p.experienceLevel == 1 && !FirstSightTrip.charging(p), "levels were spent");
        h.assertTrue(StarLock.of(p).isPresent(), "the lock was lost");
        gone(h, p);
        h.succeed();
    }

    /** A charge drains levels as it runs; moving before launch cancels it and gives every level back. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aCancelledChargeRefundsEveryLevel(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_200.5, 3_000.5, 30);
        FirstSightTrip.Lock l = lockWell(p, 6000);
        int cost = FirstSightTrip.quote(p, l).cost();
        h.assertTrue(cost >= 4, "the test trip is too cheap: " + cost);
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.STARTED, "the charge did not start");
        h.onEachTick(() -> FirstSightTrip.hold(p, l.target().id(), false));
        int half = TripConfig.chargeTicks() / 2;
        h.runAfterDelay(half, () -> {
            h.assertTrue(FirstSightTrip.charging(p), "the charge stopped by itself");
            h.assertTrue(p.experienceLevel < 30, "nothing drained halfway through the charge");
            p.teleportTo(p.getX() + 3, p.getY(), p.getZ());
        });
        h.runAfterDelay(half + 3, () -> {
            h.assertFalse(FirstSightTrip.charging(p), "moving did not cancel the charge (or a held glass restarted it at once)");
            h.assertTrue(p.experienceLevel == 30, "the refund gave back " + p.experienceLevel + " of 30 levels");
            h.assertTrue(p.level().dimension() == Level.END, "a cancelled charge launched");
            gone(h, p);
            h.succeed();
        });
    }

    /** Lowering the glass cancels and refunds too; so does losing the light (the client's pings stop). */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void loweringTheGlassOrLosingTheLightRefunds(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_300.5, 3_000.5, 30);
        ServerPlayer q = traveller(h, 3_300.5, 3_100.5, 30);
        FirstSightTrip.Lock lp = lockWell(p, 6000), lq = lockWell(q, 6000);
        h.assertTrue(FirstSightTrip.hold(p, lp.target().id(), false) == FirstSightTrip.Start.STARTED, "p's charge did not start");
        h.assertTrue(FirstSightTrip.hold(q, lq.target().id(), false) == FirstSightTrip.Start.STARTED, "q's charge did not start");
        h.onEachTick(() -> FirstSightTrip.hold(p, lp.target().id(), false)); // q's pings stop: q loses the light
        h.runAfterDelay(10, () -> p.stopUsingItem());
        h.runAfterDelay(TripConfig.loseTicks() + 4, () -> {
            h.assertFalse(FirstSightTrip.charging(p), "lowering the glass did not cancel");
            h.assertFalse(FirstSightTrip.charging(q), "losing the light did not cancel");
            h.assertTrue(p.experienceLevel == 30 && q.experienceLevel == 30, "not refunded: " + p.experienceLevel + ", " + q.experienceLevel);
            gone(h, p, q);
            h.succeed();
        });
    }

    /** After a launch the glass rests (tripCooldownTicks); within tripCombatTicks of being hurt it will not charge. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void cooldownAndCombatStopACharge(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_400.5, 3_000.5, 30);
        FirstSightTrip.Lock l = lockWell(p, 3000);
        p.getPersistentData().putLong(FirstSightTrip.COOLDOWN, h.getLevel().getServer().overworld().getGameTime());
        h.assertTrue(FirstSightTrip.cooling(p) > 0, "no cooldown after a launch");
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.COOLING, "a resting glass charged");
        p.getPersistentData().putLong(FirstSightTrip.COOLDOWN, h.getLevel().getServer().overworld().getGameTime() - TripConfig.cooldownTicks() - 1);
        h.assertTrue(FirstSightTrip.cooling(p) == 0, "the cooldown did not end");
        p.hurt(p.damageSources().fellOutOfWorld(), 1.0F);
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.SHAKEN, "a charge began straight after a hurt");
        h.assertTrue(p.experienceLevel == 30, "a refused charge spent levels");
        gone(h, p);
        h.succeed();
    }

    /** Being hurt mid-charge cancels it and refunds. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hurtMidChargeRefunds(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_500.5, 3_000.5, 30);
        FirstSightTrip.Lock l = lockWell(p, 6000);
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.STARTED, "the charge did not start");
        h.onEachTick(() -> FirstSightTrip.hold(p, l.target().id(), false));
        h.runAfterDelay(15, () -> p.hurt(p.damageSources().fellOutOfWorld(), 1.0F));
        h.runAfterDelay(17, () -> {
            h.assertFalse(FirstSightTrip.charging(p), "a hurt did not cancel the charge");
            h.assertTrue(p.experienceLevel == 30, "not refunded: " + p.experienceLevel);
            gone(h, p);
            h.succeed();
        });
    }

    /**
     * A friend crouching close by joins and pays half the base from their own levels; one who cannot pay stays behind
     * with nothing spent; both travellers launch into the Lattice together, landing in a ring.
     */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void friendsJoinByCrouchingAndPayHalf(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_600.5, 3_000.5, 30);
        ServerPlayer f = traveller(h, 3_601.5, 3_000.5, 20);
        ServerPlayer poor = traveller(h, 3_600.5, 3_001.5, 0);
        f.stopUsingItem();
        poor.stopUsingItem();
        f.setShiftKeyDown(true);
        poor.setShiftKeyDown(true);
        FirstSightTrip.Lock l = lockWell(p, 3240);
        FirstSightTrip.Quote q = FirstSightTrip.quote(p, l);
        int share = TripCost.companion(TripConfig.cost(), q.base());
        h.assertTrue(share >= 1, "the friend's share is nothing");
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.STARTED, "the charge did not start");
        h.onEachTick(() -> {
            if (FirstSightTrip.charging(p)) FirstSightTrip.hold(p, l.target().id(), false);
        });
        h.runAfterDelay(5, () -> {
            h.assertTrue(FirstSightTrip.friends(p).contains(f.getUUID()), "the crouching friend did not join");
            h.assertFalse(FirstSightTrip.friends(p).contains(poor.getUUID()), "a friend with no levels joined");
        });
        h.runAfterDelay(TripConfig.chargeTicks() - 5, () -> {
            h.assertTrue(FirstSightTrip.charging(p), "the charge stopped before launch (levels " + p.experienceLevel + ")");
            h.assertTrue(f.experienceLevel < 20, "the friend's levels did not drain");
        });
        h.runAfterDelay(TripConfig.chargeTicks() + 4, () -> {
            h.assertFalse(FirstSightTrip.charging(p), "the charge never ended");
            h.assertTrue(poor.experienceLevel == 0 && poor.level().dimension() == Level.END, "the poor friend was taken");
            if (h.getLevel().getServer().getLevel(ModLattice.LATTICE) != null) {
                h.assertTrue(p.level().dimension() == ModLattice.LATTICE, "the leader did not launch");
                h.assertTrue(f.level().dimension() == ModLattice.LATTICE, "the friend did not launch with them");
                h.assertTrue(p.experienceLevel == 30 - q.cost(), "the leader paid " + (30 - p.experienceLevel) + ", not " + q.cost());
                h.assertTrue(f.experienceLevel == 20 - share, "the friend paid " + (20 - f.experienceLevel) + ", not " + share);
                h.assertTrue(f.getPersistentData().getCompound(FirstSightTrip.STASH).getInt("ring") == 1, "the friend has no place in the landing ring");
                h.assertTrue(FirstSightTrip.cooling(p) > 0 && FirstSightTrip.cooling(f) > 0, "no cooldown after the launch");
                h.assertTrue(StarLock.of(p).isEmpty(), "the trip did not spend the lock");
            } else {
                // The game-test world (a flat preset) has no Lattice: the launch fails and everyone is refunded where they stand.
                h.assertTrue(p.level().dimension() == Level.END && f.level().dimension() == Level.END, "a traveller left with no Lattice");
                h.assertTrue(p.experienceLevel == 30 && f.experienceLevel == 20, "no Lattice, but levels kept: " + p.experienceLevel + ", " + f.experienceLevel);
                h.assertFalse(FirstSightTrip.onTrip(p) || FirstSightTrip.onTrip(f), "a failed launch left a stash");
            }
            gone(h, p, f, poor);
            h.succeed();
        });
    }

    /** A sky light locked from the Overworld is a trip target too (the lock line names it and prices it). */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anOverworldSkyLockIsATripTarget(GameTestHelper h) {
        ServerPlayer p = traveller(h, 0, 0, 30);
        p.teleportTo(h.getLevel(), 5.5, -50, 5.5, 0, 0);
        p.hasChangedDimension();
        raise(h, p);
        SkyGraph.Node star = new SkyGraph.Node(4000, 300, SkyGraph.Kind.EYRIE, SkyGraph.Tint.NONE, false, 0x7121_5EEDL);
        StarLock.aim(p, star);
        h.assertTrue(FirstSightTrip.locked(p).map(l -> l.target().id() == star.id()).orElse(false), "the sky lock is not a trip target");
        h.assertTrue(FirstSightTrip.quote(p, FirstSightTrip.locked(p).get()).cost() >= TripConfig.cost().base() + TripConfig.cost().cross(),
                "the Overworld trip lacks the crossing");
        gone(h, p);
        h.succeed();
    }

    /**
     * A ridden mount adds its levels to the price and comes along: stashed on the rider while the trip lasts, and put back
     * under them (here: the flat game-test world has no Lattice, so the launch fails and the mount is put straight back).
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aRiddenMountIsPricedAndComesBack(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_700.5, 3_000.5, 30);
        ServerLevel end = p.serverLevel();
        var pig = net.minecraft.world.entity.EntityType.PIG.create(end);
        h.assertTrue(pig != null, "no pig");
        pig.moveTo(p.getX(), p.getY(), p.getZ());
        pig.setNoGravity(true);
        pig.setNoAi(true);
        end.addFreshEntity(pig);
        h.assertTrue(p.startRiding(pig, true), "could not ride the pig");
        FirstSightTrip.Lock l = lockWell(p, 3000);
        FirstSightTrip.Quote q = FirstSightTrip.quote(p, l);
        h.assertTrue(q.mount() && q.cost() == q.base() + TripConfig.cost().mount(), "the mount is not priced: " + q);
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.STARTED, "the charge did not start");
        h.onEachTick(() -> {
            if (FirstSightTrip.charging(p)) FirstSightTrip.hold(p, l.target().id(), false);
        });
        h.runAfterDelay(TripConfig.chargeTicks() + 4, () -> {
            h.assertFalse(FirstSightTrip.charging(p), "the charge never ended");
            if (h.getLevel().getServer().getLevel(ModLattice.LATTICE) != null) {
                h.assertTrue(pig.isRemoved(), "the mount stayed behind");
                h.assertTrue(FirstSightTrip.onTrip(p) && p.getPersistentData().getCompound(FirstSightTrip.STASH).contains("mount"), "the mount was not stashed");
            } else {
                h.assertTrue(p.getVehicle() instanceof net.minecraft.world.entity.animal.Pig, "the mount was not put back under its rider");
                h.assertTrue(p.experienceLevel == 30, "no Lattice, but levels kept");
                h.assertTrue(StarLock.of(p).isPresent(), "a failed launch spent the lock");
            }
            if (p.getVehicle() != null) p.getVehicle().discard();
            gone(h, p);
            h.succeed();
        });
    }

    /** Levels spent elsewhere mid-charge cancel it, and only the levels really taken come back (never more than was paid). */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void levelsSpentMidChargeRefundOnlyWhatWasTaken(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_800.5, 3_000.5, 30);
        FirstSightTrip.Lock l = lockWell(p, 3240);
        h.assertTrue(FirstSightTrip.quote(p, l).cost() >= 4, "the price is too small to test");
        h.assertTrue(FirstSightTrip.hold(p, l.target().id(), false) == FirstSightTrip.Start.STARTED, "the charge did not start");
        h.onEachTick(() -> {
            if (FirstSightTrip.charging(p)) FirstSightTrip.hold(p, l.target().id(), false);
        });
        int[] taken = new int[1];
        h.runAfterDelay(TripConfig.chargeTicks() / 4, () -> {
            taken[0] = 30 - p.experienceLevel;
            p.setExperienceLevels(0); // spent at an anvil, say
        });
        h.runAfterDelay(TripConfig.chargeTicks() / 4 + 6, () -> {
            h.assertFalse(FirstSightTrip.charging(p), "a charge with no levels left ran on");
            h.assertTrue(p.experienceLevel == taken[0], "refunded " + p.experienceLevel + " levels, but only " + taken[0] + " were taken");
            gone(h, p);
            h.succeed();
        });
    }

    /** A leashed creature riding the mount comes with the mount only: it is not priced or stashed a second time. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aLeashedPassengerIsNotCountedTwice(GameTestHelper h) {
        ServerPlayer p = traveller(h, 3_900.5, 3_000.5, 30);
        ServerLevel end = p.serverLevel();
        var boat = net.minecraft.world.entity.EntityType.BOAT.create(end);
        var pig = net.minecraft.world.entity.EntityType.PIG.create(end);
        h.assertTrue(boat != null && pig != null, "no boat or pig");
        boat.moveTo(p.getX(), p.getY(), p.getZ());
        boat.setNoGravity(true);
        end.addFreshEntity(boat);
        pig.moveTo(p.getX(), p.getY(), p.getZ());
        pig.setNoAi(true);
        end.addFreshEntity(pig);
        h.assertTrue(p.startRiding(boat, true) && pig.startRiding(boat, true), "could not seat the rider and the pig");
        pig.setLeashedTo(p, true);
        FirstSightTrip.Quote q = FirstSightTrip.quote(p, lockWell(p, 3000));
        h.assertTrue(q.mount() && q.leashed() == 0, "the leashed passenger was counted on its own: " + q);
        p.stopRiding();
        pig.discard();
        boat.discard();
        gone(h, p);
        h.succeed();
    }
}
