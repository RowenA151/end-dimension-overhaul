package io.github.rowena151.endoverhaul.gametest;

import static io.github.rowena151.endoverhaul.gametest.PartyMeetings.*;
import static io.github.rowena151.endoverhaul.gametest.PartyTestSupport.*;

import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boss.WyrmStarBlock;
import io.github.rowena151.endoverhaul.enhance.Charged;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The scenes of {@link PartyTest} in the Overworld, among friends: enhanced blows, a handed over charge, a Lith and a Drifter for two, a Wyrm Star. */
final class PartyHome {
    private PartyHome() {}

    private static final String A = NAMES.get(0), B = NAMES.get(1), C = NAMES.get(2);

    static void home() {
        deck(24, Blocks.END_STONE.defaultBlockState());
        blows();
        jumps();
        charge();
        lith();
    }

    static void guests() {
        trip();
        star();
    }

    private static double up(String n) {
        return on(() -> p(n).getY() - deckAt(0, 0).y);
    }

    /** {@code A} strikes {@code B} once, well rested, with a sword that has {@code enhancement}. */
    private static void strike(String enhancement) {
        at(A, over(), deckAt(0, 0));
        at(B, over(), deckAt(0, 2));
        at(C, over(), deckAt(6, 0));
        command("item replace entity " + A + " hotbar.0 with wooden_sword[endoverhaul:enhancements=[\"" + enhancement + "\"]]");
        run(() -> p(B).setHealth(20));
        tell(A, "slot 0");
        pause(1.5);
        until("they stand before each other", 10, () -> agree(p(A), 0.5) && agree(p(B), 0.5), () -> apart(p(B)));
        tell(A, "hit " + on(() -> p(B).getId()));
        until("a blow lands (" + enhancement + ")", 5, () -> p(B).getHealth() < 20, () -> p(B).getHealth());
        tell(A, "idle");
    }

    private static void blows() {
        strike("upfall");
        double high = 0, lag = 0;
        for (int i = 0; i < 30; i++) {
            high = Math.max(high, up(B));
            Vec3 s = seen(C, p(B));
            lag = Math.max(lag, s == null ? 99 : on(() -> s.distanceTo(p(B).position())));
            sleep(50);
        }
        check("Upfall throws a friend up, on their own screen", high > 1.8, f(high));
        check("and the third sees it", lag < 3, f(lag) + " behind at most");
        until("they come down where everybody sees them", 5, () -> up(B) < 0.1 && agree(p(B), 0.5), () -> up(B) + " " + apart(p(B)));

        strike("drift");
        pause(0.6);
        double low = 99;
        for (int i = 0; i < 5; i++) {
            low = Math.min(low, up(B));
            sleep(50);
        }
        check("Drift leaves a friend hanging", low > 0.3, f(low));
        until("and lets go", 6, () -> up(B) < 0.1 && !p(B).hasEffect(ModEnhance.ADRIFT), () -> up(B));

        strike("chained");
        until("a chain holds a friend", 2, () -> !GearChain.on(p(B)).isEmpty(), () -> "");
        Vec3 stood = on(() -> p(B).position());
        tell(B, "keys fp 30 0 0");
        double far = 0;
        for (int i = 0; i < 25; i++) {
            far = Math.max(far, on(() -> p(B).position().distanceTo(stood)));
            sleep(50);
        }
        check("who can't run off with it", far < 4, f(far));
        leave(B, 3);
        until("they leave the game on the chain", 10, () -> p(B) == null, () -> "");
        pause(1);
        check("the chain is gone with them", on(() -> over().getEntitiesOfClass(GearChain.class, p(A).getBoundingBox().inflate(40)).isEmpty()), "");
        until("they come back", 60, () -> p(B) != null, () -> "");
        pause(2);
        Vec3 back = on(() -> p(B).position());
        tell(B, "keys f 30 0 0");
        until("free to go", 5, () -> p(B).position().distanceTo(back) > 4, () -> p(B).position().distanceTo(back));
    }

    private static void jumps() {
        at(A, over(), deckAt(0, 0));
        command("item replace entity " + A + " armor.feet with diamond_boots[endoverhaul:enhancements=[\"upfall\"]]");
        pause(1);
        tell(A, "keys j 3 0 0");
        pause(0.35);
        tell(A, "keys j 3 0 0");
        double high = 0, lag = 0;
        for (int i = 0; i < 30; i++) {
            high = Math.max(high, up(A));
            Vec3 s = seen(B, p(A));
            lag = Math.max(lag, s == null ? 99 : on(() -> s.distanceTo(p(A).position())));
            sleep(50);
        }
        check("a jump in the air counts for the server", high > 1.7, f(high));
        check("and for a friend's screen", lag < 2.5, f(lag));
        until("back on the ground", 5, () -> up(A) < 0.1, () -> up(A));
    }

    /** The charged thing goes to who gave it, though a friend stands nearer. */
    private static void charge() {
        Knucklebone k = put(ModBoneShoals.KNUCKLEBONE.get(), deckAt(0.3, 0));
        at(A, over(), deckAt(-2.5, 0));
        at(B, over(), deckAt(1.6, 1.4));
        for (String n : NAMES) run(() -> p(n).getInventory().clearContent());
        run(() -> p(A).getInventory().setItem(0, new ItemStack(Items.SHULKER_SHELL, 1)));
        tell(A, "slot 0");
        pause(1);
        tell(A, "use " + on(k::getId));
        until("a friend's Knucklebone takes the shell", 5, () -> count(A, Items.SHULKER_SHELL) == 0, () -> count(A, Items.SHULKER_SHELL));
        until("and throws it back to the giver", 15, () -> p(A).getInventory().hasAnyMatching(Charged::is), () -> "the friend has it: " + p(B).getInventory().hasAnyMatching(Charged::is));
        run(k::discard);
    }

    private static void lith() {
        long now = on(() -> over().getGameTime());
        LithLanes.Lane lane = on(() -> LithLanes.get(over()).add(deckAt(0, 27.5), deckAt(0, 90), LithVariant.BARE, 60, now - Lith.GROW_TICKS));
        Lith l = on(() -> LithManager.spawn(over(), lane, now, false));
        at(A, over(), deckAt(0, 22));
        until("a Lith comes to the shore", 180, () -> Lith.state(lane, over().getGameTime()).dock() == io.github.rowena151.endoverhaul.lith.LithPath.Dock.A, () -> l.position());
        for (String n : NAMES) run(() -> p(n).setHealth(20));
        for (String n : NAMES) at(n, over(), on(() -> l.position().add(0, l.getBbHeight() + 0.5, 0)));
        pause(1);
        tell(A, "use " + on(l::getId));
        tell(B, "use " + on(l::getId));
        until("two sit on it", 5, () -> p(A).getVehicle() == l && p(B).getVehicle() == l, () -> l.getPassengers().size());
        note("the third stands {} over it, it is at {}", f(on(() -> p(C).getY() - l.getY())), on(l::position));
        until("it sets out", 60, () -> l.getZ() > deckAt(0, 40).z, () -> l.position());
        double worst = 0;
        for (int i = 0; i < 40; i++) {
            for (String n : NAMES) for (String o : NAMES) {
                Vec3 s = seen(n, p(o)), t = seen(n, l);
                worst = Math.max(worst, s == null || t == null ? 99 : on(() -> s.subtract(t).distanceTo(p(o).position().subtract(l.position()))));
            }
            sleep(100);
        }
        check("all three are carried, and each screen shows them on its back", worst < 1.5, f(worst) + " off at most");
        check("the one standing is still on it", on(() -> p(C).position().distanceTo(l.position()) < 6), on(() -> p(C).position() + " " + l.position()));
        leave(B, 3);
        until("one leaves the game in mid air", 10, () -> p(B) == null, () -> "");
        check("the other sits on", on(() -> p(A).getVehicle() == l), "");
        leave(C, 3);
        until("and so does the one standing on it", 10, () -> p(C) == null, () -> "");
        for (String n : List.of(B, C)) {
            until(n + " comes back on the shore, not in the air", 60, () -> p(n) != null && p(n).onGround() && p(n).position().distanceTo(deckAt(0, 24)) < 4, () -> p(n) == null ? "away" : p(n).position());
            check(n + " is unhurt", on(() -> p(n).getHealth()) >= 20, on(() -> p(n).getHealth()));
        }
        for (String n : NAMES) at(n, over(), deckAt(0, 0));
        run(() -> {
            LithLanes.get(over()).removeLane(lane.id);
            l.discard();
        });
    }

    /** One of two on a Drifter breaks a Dimensional Phase over both: it takes only who threw it. */
    private static void trip() {
        deck(24, ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
        VoidDrifter d = put(ModDrifters.VOID_DRIFTER.get(), deckAt(0, 0));
        run(() -> {
            d.setLarge(true);
            d.setAge(0);
        });
        for (String n : NAMES) at(n, over(), deckAt(n.equals(A) ? 1.5 : n.equals(B) ? -1.5 : 0, n.equals(C) ? 25 : 0.5));
        until("everybody sees the Drifter", 20, () -> agree(d, 1.5), () -> apart(d));
        for (String n : List.of(A, B)) {
            run(() -> p(n).getInventory().clearContent());
            mount(n, d);
            until(n + " gets on", 5, () -> p(n).getVehicle() == d, () -> d.getPassengers().size());
        }
        command("item replace entity " + A + " hotbar.0 with splash_potion[potion_contents={potion:'endoverhaul:dimensional_phase'}]");
        pause(1);
        tell(A, "keys x 2 0 -90"); // straight up: it comes down on them
        pause(0.3);
        tell(A, "item");
        until("who threw it is in the End", 60, () -> p(A).level() == end, () -> p(A).level().dimension().location());
        pause(1);
        check("their friend keeps the Drifter at home, and steers it", on(() -> p(B).level() == over() && p(B).getVehicle() == d && d.getControllingPassenger() == p(B)), on(() -> String.valueOf(p(B).getVehicle())));
        Vec3 was = on(d::position);
        tell(B, "keys f 40 180 0");
        until("on their own screen too", 6, () -> d.position().distanceTo(was) > 2, () -> d.position().distanceTo(was));
        run(d::discard);
    }

    /**
     * Two fly by a Wyrm Star; one leaves the game up there and comes back. Not too high: a development server counts every
     * fall as floating (its decompiled handleMovePlayer lost a variable) and throws players out after 80 ticks of one.
     */
    private static void star() {
        deck(24, Blocks.END_STONE.defaultBlockState());
        BlockPos at = on(() -> BlockPos.containing(deckAt(0, 0)));
        run(() -> over().setBlockAndUpdate(at, ModBosses.WYRM_STAR.get().defaultBlockState()));
        for (String n : NAMES) {
            command("gamemode survival " + n);
            at(n, over(), deckAt(n.equals(A) ? 3 : n.equals(B) ? -3 : 0, 3));
            run(() -> p(n).setHealth(20));
        }
        until("the star lifts all three", 10, () -> NAMES.stream().allMatch(n -> WyrmStarBlock.lifts(p(n))), () -> "");
        for (String n : List.of(A, B)) {
            for (int i = 0; i < 6 && !on(() -> p(n).getAbilities().flying); i++) { // two taps, and not every pair is quick enough
                tell(n, "keys j 2 0 0");
                pause(0.3);
                tell(n, "keys j 2 0 0");
                pause(1);
            }
            tell(n, "keys j 24 0 0");
        }
        until("two fly up", 10, () -> p(A).getAbilities().flying && p(B).getAbilities().flying && up(A) > 6 && up(B) > 6, () -> up(A) + " " + up(B));
        pause(2);
        double high = up(A), other = up(B);
        leave(A, 3);
        until("one leaves up there", 10, () -> p(A) == null, () -> "");
        until("and comes back, falling slowly", 60, () -> p(A) != null && p(A).hasEffect(MobEffects.SLOW_FALLING), () -> p(A) == null ? "away" : p(A).getActiveEffects());
        until("down on the ground", 40, () -> p(A).onGround() || p(A).isDeadOrDying(), () -> up(A));
        check("unhurt, from " + f(high) + " up", on(() -> p(A).getHealth()) >= 20, on(() -> p(A).getHealth()));
        check("the other flies on", Math.abs(up(B) - other) < 1, up(B));
        run(() -> over().removeBlock(at, false));
        until("the star is gone: down softly", 40, () -> p(B).onGround() || p(B).isDeadOrDying(), () -> up(B));
        check("unhurt too", on(() -> p(B).getHealth()) >= 20, on(() -> p(B).getHealth()));
    }
}
