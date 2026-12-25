package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.lang.ref.WeakReference;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * How a Brewer or an Ingestor is seen to take what it is given, to work on it and to bring it up (server side): clips, sounds
 * and motes, in the colour of what is in it. What it takes, how long it works and what comes of it is {@link EndBrewer}'s and
 * {@link Ingestor}'s own; nothing here changes that, and nothing waits for it.
 */
final class BrewShow {
    /** Ticks after it was given something until that drops into the brew (its clip starts a blend late). */
    static final int LANDS = EndBrewer.BLEND + 23, LANDS_BIG = EndBrewer.BLEND + 30;
    /** Ticks the thing itself is drawn for ({@code client/TakenItem}). */
    static final int DRAWN = 46;
    /** Ticks into "brew_done" at which each of its clumps comes through. */
    static final int[] BIRTHS = {15, 22, 32};
    private static final int DONE = 74;

    /** What it does over its brew: from which part of the brew on, and out of what. */
    private record Turn(double from, List<Job> jobs) {}

    private record Job(String clip, int ticks) {}

    private static final Job TEND = new Job("brew_tend", 72), CHECK = new Job("brew_check", 60), HICCUP = new Job("brew_hiccup", 50), HOLD = new Job("brew_hold", 56), LISTEN = new Job("brew_listen", 52);
    private static final List<Turn> TURNS = List.of(new Turn(0.21, List.of(TEND, TEND, CHECK)), new Turn(0.4, List.of(CHECK, HICCUP, TEND)), new Turn(0.6, List.of(HOLD)),
            new Turn(0.75, List.of(HICCUP, HOLD, CHECK)), new Turn(0.87, List.of(LISTEN)));

    private final EndBrewer me;
    /** The clip it is at, ticks into it, and how long it is. */
    @Nullable private String clip;
    private int t, length;
    /** Ticks since it was given something (-1: a while ago), and by whom. */
    private int took = -1;
    @Nullable private WeakReference<Entity> from;
    private boolean brews;
    /** How long this brew takes in all (0: not known yet), and the next of its turns. */
    private int whole, turn;
    @Nullable private String last;
    /** Ticks since its brew was done (-1: no clumps to come). */
    private int born = -1;
    /** A bud just gone from it, and ticks until the two greet. */
    @Nullable private WeakReference<EndBrewer> bud;
    private int greets;

    BrewShow(EndBrewer me) {
        this.me = me;
    }

    /** Whether it is in the middle of something of these. */
    boolean busy() {
        return clip != null;
    }

    @Nullable
    String clip() {
        return clip;
    }

    /** {@code name} from now on, before anything else it was at. */
    void play(String name, int ticks) {
        me.playAction(name);
        clip = name;
        t = -EndBrewer.BLEND;
        length = ticks;
    }

    // ---- taking ----

    /** It was given {@code what} by {@code who}: it turns to them and takes it. {@code brews}: a brew begins when it lands. */
    void take(ItemStack what, @Nullable Entity who, boolean brews) {
        ItemStack one = what.copyWithCount(1);
        me.showTaken(one);
        took = 0;
        from = who == null ? null : new WeakReference<>(who);
        this.brews = brews;
        if (me instanceof Ingestor) {
            play("eat", 78);
            return;
        }
        if (what.is(Items.GUNPOWDER) || what.is(net.neoforged.neoforge.common.Tags.Items.GUNPOWDERS)) play("take_fizz", 62);
        else if (what.is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get())) play("take_gel", 64);
        else if (what.is(io.github.rowena151.endoverhaul.registry.ModBrewer.BUD_FOOD)) play("take_chew", 78);
        else if (what.is(io.github.rowena151.endoverhaul.registry.ModBrewer.BOTTLED_CULTURE.get()) || what.getCraftingRemainingItem().is(Items.GLASS_BOTTLE)) play("take_glug", 66);
        else if (hot(what)) play("take_fizz", 62);
        else if (nasty()) play("take_bitter", 68);
        else play("take_sweet", 62);
    }

    private static boolean hot(ItemStack what) {
        return what.is(Items.BLAZE_POWDER) || what.is(Items.MAGMA_CREAM) || what.is(Items.BREEZE_ROD);
    }

    /** What it is about to brew does nobody any good. */
    private boolean nasty() {
        Potion p = me.potion() == null ? null : me.potion().value();
        return p != null && !p.getEffects().isEmpty() && p.getEffects().getFirst().getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }

    private void taking(ServerLevel sl) {
        if (took < 0) return;
        took++;
        int lands = me instanceof Ingestor ? LANDS_BIG : LANDS;
        Entity who = from == null ? null : from.get();
        if (took < lands && who != null && who.level() == me.level()) {
            float yaw = (float) (Mth.atan2(who.getZ() - me.getZ(), who.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
            me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, me instanceof Ingestor ? 12 : 45));
            me.yBodyRot = me.getYRot();
            me.setYHeadRot(me.getYRot());
        }
        if (took == lands) {
            Vec3 top = collar();
            splash(sl, top, me instanceof Ingestor ? 24 : 14, me instanceof Ingestor ? 0.5 : 0.16);
            if (brews) BrewNoises.say(me, ModSounds.END_BREWER_START, 1, 1);
            from = null;
        }
        if (took >= DRAWN) {
            took = -1;
            me.showTaken(ItemStack.EMPTY);
        }
    }

    /** Where its neck or mouth is open. */
    private Vec3 collar() {
        return new Vec3(me.getX(), me.getY() + me.getBbHeight() * (me instanceof Ingestor ? 1 : 0.95), me.getZ());
    }

    /** What is in it, thrown up out of it. */
    void splash(ServerLevel sl, Vec3 at, int n, double wide) {
        sl.sendParticles(colour(), at.x, at.y, at.z, n, wide, 0.08, wide, 1);
        sl.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, n / 2, wide, 0.1, wide, 0.02);
    }

    private ColorParticleOption colour() {
        return ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | me.liquidColor());
    }

    // ---- brewing ----

    /** A brew of {@code ticks} begins. */
    void begun(int ticks) {
        whole = ticks;
        turn = 0;
        last = null;
        born = -1;
        me.showBrewed(0);
    }

    /** One tick of a brew with {@code left} to go, {@code step} at a time. */
    void brewing(ServerLevel sl, int left, double step) {
        if (whole < left) whole = Math.max(left, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.brewerBrewTicks()); // loaded in the middle of it
        double part = 1 - (double) left / Math.max(1, whole);
        me.showBrewed((int) (part * EndBrewer.PARTS));
        if (took >= 0 && took < LANDS) return; // it is not in there yet
        int stage = EndBrewer.stage(part);
        Vec3 top = collar();
        double mid = me.getY() + me.getBbHeight() * 0.6;
        switch (stage) {
            case 0 -> {
                if (me.tickCount % 7 == 0) sl.sendParticles(colour(), me.getX(), mid, me.getZ(), 1, 0.2, 0.2, 0.2, 1);
                if (me.tickCount % 22 == 0) sl.sendParticles(ParticleTypes.BUBBLE_POP, top.x, top.y, top.z, 1, 0.05, 0.02, 0.05, 0);
            }
            case 1 -> {
                if (me.tickCount % 4 == 0) {
                    sl.sendParticles(colour(), me.getX(), mid, me.getZ(), 2, 0.25, 0.3, 0.25, 1);
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, top.x, top.y, top.z, 1, 0.12, 0.05, 0.12, 0);
                }
            }
            case 2 -> {
                if (me.tickCount % 2 == 0) sl.sendParticles(colour(), me.getX(), mid, me.getZ(), 2, 0.28, 0.3, 0.28, 1);
                if (me.tickCount % 3 == 0) sl.sendParticles(colour(), top.x, top.y + 0.1, top.z, 1, 0.03, 0.02, 0.03, 1); // the steam
                if (me.tickCount % 2 == 0) sl.sendParticles(ParticleTypes.BUBBLE_POP, top.x, top.y, top.z, 2, 0.2, 0.05, 0.2, 0.02);
            }
            default -> {
                if (me.tickCount % 6 == 0) sl.sendParticles(colour(), top.x, top.y, top.z, 1, 0.05, 0.02, 0.05, 1);
            }
        }
        if (turn >= TURNS.size() || part < TURNS.get(turn).from) return;
        List<Job> jobs = TURNS.get(turn).jobs;
        Job job = jobs.get(me.getRandom().nextInt(jobs.size()));
        if (busy() || me.watched() || !me.onGround()) return; // as soon as it has its arms free again
        turn++;
        if (job.clip.equals(last) || left / Math.max(1, step) < job.ticks + 6) return;
        last = job.clip;
        play(job.clip, job.ticks);
    }

    /** Its brew is done, and there are clumps to bring up. */
    void done() {
        born = 0;
        me.showClumps(0);
        play("brew_done", DONE);
    }

    private void births(ServerLevel sl) {
        if (born < 0) return;
        if (me.state() != EndBrewer.READY || me.overfull()) {
            born = -1;
            return;
        }
        int at = ++born - EndBrewer.BLEND, all = Math.min(BIRTHS.length, me.clumps());
        for (int i = 0; i < all; i++) if (at == BIRTHS[BIRTHS.length - all + i]) {
            me.showClumps(i + 1);
            sl.sendParticles(colour(), me.getX(), me.getY() + 0.12, me.getZ(), 6, 0.12, 0.05, 0.12, 1);
        }
        if (at < BIRTHS[2]) return;
        BrewNoises.say(me, ModSounds.END_BREWER_READY, 1, 1);
        splash(sl, collar(), 10, 0.12);
        allThere();
    }

    /** Every clump it holds is to be seen. */
    void allThere() {
        born = -1;
        me.showClumps(me.clumps());
    }

    // ---- giving ----

    /** One was taken from under it, with {@code left} still there. */
    void gave(int left) {
        allThere();
        if (left > 0) play("give_clump", 48);
        else play("give_last", 72);
        if (me.level() instanceof ServerLevel sl) sl.sendParticles(colour(), me.getX(), me.getY() + 0.15, me.getZ(), 5, 0.12, 0.05, 0.12, 1);
    }

    /** It no longer has what it had. */
    void emptied() {
        born = -1;
        whole = 0;
        me.showBrewed(0);
        me.showClumps(0);
    }

    /** {@code baby} has just gone from it. */
    void budded(EndBrewer baby) {
        play("brew_hiccup", 50);
        bud = new WeakReference<>(baby);
        greets = 62;
    }

    // ---- every tick ----

    void tick(ServerLevel sl) {
        taking(sl);
        births(sl);
        if (clip != null) {
            if (++t >= 0) {
                BrewNoises.tick(me, clip, t);
                extras(sl, clip, t);
            }
            if (t >= length) clip = null;
        }
        if (greets > 0 && --greets == 0 && bud != null && bud.get() instanceof EndBrewer b && b.isAlive() && b.distanceToSqr(me) < 36 && me.isAlive()) {
            me.getLookControl().setLookAt(b);
            Antics.play(me, "greet", 24);
            Antics.play(b, "play", 40);
        }
        if (greets == 0) bud = null;
    }

    /** What else is seen of a clip than the creature moving. */
    private void extras(ServerLevel sl, String clip, int t) {
        switch (clip) {
            case "take_fizz" -> {
                if (t == 39) splash(sl, collar().add(0, 0.2, 0), 14, 0.1);
                if (t == 45) dust(sl, me, 0, 8);
            }
            case "take_bitter" -> {
                if (t == 40 || t == 48) splash(sl, collar(), 4, 0.08);
            }
            case "take_glug" -> {
                if (t == 24 || t == 31 || t == 37) splash(sl, collar(), 4, 0.06);
            }
            case "take_chew" -> {
                if (t == 63) splash(sl, collar(), 6, 0.08);
            }
            case "brew_check" -> {
                if (t == 9) splash(sl, collar(), 8, 0.08);
            }
            case "brew_hiccup" -> {
                if (t == 8 || t == 35) splash(sl, collar().add(0, 0.15, 0), t == 8 ? 10 : 5, 0.08);
                if (t == 11) dust(sl, me, 0, 6);
            }
            case "brew_hold" -> {
                if (t < 40 && t % 4 == 1) splash(sl, collar(), t < 20 ? 7 : 3, 0.14);
            }
            case "heave" -> {
                if (t != 23 || !(me instanceof Ingestor)) return;
                Vec3 lip = collar().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(0.9));
                splash(sl, lip, 18, 0.25);
            }
            case "grow_one", "grown_full" -> {
                if (t == 10 && me instanceof Ingestor i) {
                    Vec3 top = collar();
                    splash(sl, top, 14, 0.4);
                    if (!i.seed().isEmpty()) sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, i.seed()), top.x, top.y - 0.6, top.z, 6, 0.2, 0.2, 0.2, 0.08);
                }
            }
            default -> {}
        }
    }

    static void dust(ServerLevel sl, EndBrewer me, double ahead, int n) {
        BlockState on = me.getBlockStateOn();
        if (on.isAir()) return;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(ahead));
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, on), at.x, at.y + 0.1, at.z, n, me.getBbWidth() * 0.35, 0.05, me.getBbWidth() * 0.35, 0.1);
    }

    /** Who is giving it something, if somebody is. */
    @Nullable
    Player giver() {
        return took >= 0 && from != null && from.get() instanceof Player p ? p : null;
    }
}
