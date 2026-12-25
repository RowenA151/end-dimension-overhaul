package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.antic.Antic.Cue;
import io.github.rowena151.endoverhaul.brewer.Cultures;
import io.github.rowena151.endoverhaul.brewer.BrewNoises;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.HeldWatch;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** What Brewers and Ingestors, Puffwisps and Void Motes do about a player. Clips: {@code scripts/models/brew_antics.py}. */
public final class BrewAntics {
    private BrewAntics() {}

    /** What an Overfull Brewer does that is after nobody ({@link SideWatch}: its clips are for another body). */
    public static final List<Antic> OVERFULL = List.of(
            new Antic("full_notice", Cue.SEEN, 10, 52).act((me, p, t) -> {
                if (t == 2 || t == 13) say(me, ModSounds.END_BREWER_GIVE, 0.5F, 1.5F);
                if (t == 9 || t == 18) slap(me);
            }),
            new Antic("full_bow", Cue.BOW, 8, 64).act((me, p, t) -> {
                if (t == 15) say(me, ModSounds.END_BREWER_GIVE, 0.6F, 1.2F);
                if (t > 14 && t < 36 && t % 5 == 0) vent(me, 1);
                if (t == 37) slap(me);
            }),
            new Antic("full_beg", Cue.TREAT, 8, 54).when((me, p) -> holds(p, s -> s.is(Items.CHORUS_FRUIT))).act((me, p, t) -> {
                if (t == 4) say(me, ModSounds.END_BREWER_AMBIENT, 0.9F, 1.4F);
                if (t > 9 && t < 44 && t % 4 == 1) say(me, ModSounds.END_BREWER_STEP, 0.6F, 1.2F);
            }),
            new Antic("full_sigh", Cue.LEFT, 14, 60).act((me, p, t) -> {
                if (t == 10) say(me, ModSounds.END_BREWER_DRINK, 0.8F, 0.6F);
                if (t > 10 && t < 36 && t % 3 == 0) vent(me, 2);
                if (t == 39) slap(me);
            }));

    /** What a Brewer does whose brew is done, when somebody it knows comes up. */
    public static final List<Antic> READY = List.of(
            // to an empty hand it shows them by itself, for as long as that is there (HeldWatch)
            new Antic("offer_clump", Cue.NEAR, 5, 56).when((me, p) -> !p.getMainHandItem().isEmpty()).act((me, p, t) -> {
                if (t == 8) say(me, ModSounds.END_BREWER_AMBIENT, 0.8F, 1.2F);
                if (t == 17 || t == 27) say(me, ModSounds.END_BREWER_READY, 0.35F, 1.3F);
                if (t == 44) clack(me);
            }));

    /** What a giant Puffwisp does: slowly, and turned to them no faster than it drifts. */
    public static final List<Antic> GIANT = List.of(
            new Antic("giant_reach", Cue.SEEN, 30, 112).moving((me, p, t) -> {
                hang(me, p, 2);
                if (t == 42) say(me, ModSounds.PUFFWISP_PULSE, 1.4F, 0.5F);
            }),
            new Antic("giant_lower", Cue.BOW, 24, 128).moving((me, p, t) -> {
                hang(me, p, 2);
                if (t == 14) say(me, ModSounds.PUFFWISP_AMBIENT, 1.6F, 0.5F);
            }),
            new Antic("giant_draw_up", Cue.FLYBY, 20, 100).moving((me, p, t) -> {
                hang(me, p, 1);
                if (t == 3) say(me, ModSounds.PUFFWISP_AMBIENT, 1.6F, 0.65F);
            }));

    /** The small one's, which one that belongs to a sky shoal does by itself too. */
    public static final List<Antic> SMALL = List.of(
            new Antic("ring_round", Cue.SEEN, 16, 72).when(BrewAntics::small).moving(BrewAntics::ringRound),
            new Antic("crown_over", Cue.BOW, 12, 68).when(BrewAntics::small).moving((me, p, t) -> {
                hang(me, p, 14);
                if (t == 19) say(me, ModSounds.PUFFWISP_AMBIENT, 1, 0.8F);
            }),
            new Antic("reach_gel", Cue.TREAT, 9, 54).when((me, p) -> small(me, p) && holds(p, ((Puffwisp) me)::isFood)).moving((me, p, t) -> {
                hang(me, p, 14);
                Vec3 to = p.getEyePosition().subtract(me.position());
                if (t > 5 && t < 34 && to.length() > 2.2) me.setDeltaMovement(me.getDeltaMovement().add(to.normalize().scale(0.012)));
                if (t == 6) say(me, ModSounds.PUFFWISP_AMBIENT, 1, 1.3F);
            }),
            new Antic("huff", Cue.JUMP, 7, 56).when(BrewAntics::small).moving((me, p, t) -> {
                hang(me, p, 14);
                if (t == 7) say(me, ModSounds.PUFFWISP_PULSE, 0.9F, 0.8F);
                if (t == 29) say(me, ModSounds.PUFFWISP_AMBIENT, 1.2F, 0.6F);
            }),
            new Antic("trail_after", Cue.LEFT, 14, 66).when(BrewAntics::small).moving((me, p, t) -> {
                hang(me, p, 14);
                Vec3 to = p.getEyePosition().add(0, 0.6, 0).subtract(me.position());
                if (t > 6 && t < 28 && to.length() > 3) me.setDeltaMovement(me.getDeltaMovement().add(to.normalize().scale(0.022)));
                if (t == 34) say(me, ModSounds.PUFFWISP_AMBIENT, 0.8F, 0.7F);
            }));

    static void fill(Antics.Table t) {
        var brewer = ModBrewer.END_BREWER.get();
        t.of(brewer,
                // a wild one runs from whoever is nearer than this
                new Antic("pretend", Cue.SEEN, 16, 80).when((me, p) -> wild(me) && me.distanceTo(p) > 9).act((me, p, n) -> {
                    if (n == 2) say(me, ModSounds.END_BREWER_REFUSE, 0.6F, 1.5F);
                    if (n == 10) {
                        clack(me);
                        dust(me, 0, 10);
                    }
                }),
                new Antic("show_bowl", Cue.SEEN, 9, 60).when((me, p) -> !wild(me)).act((me, p, n) -> {
                    if (n == 6) say(me, ModSounds.END_BREWER_AMBIENT, 0.8F, 1.15F);
                    if (n == 43) clack(me);
                }),
                new Antic("tip_bow", Cue.BOW, 14, 64).act((me, p, n) -> {
                    if (n == 20) say(me, ModSounds.END_BREWER_AMBIENT, 0.8F, 1.4F);
                    if (n == 37) clack(me);
                }),
                new Antic("beg_sniff", Cue.TREAT, 7, 56).when((me, p) -> holds(p, s -> !s.isEmpty() && me.level().potionBrewing().isIngredient(s))).act((me, p, n) -> {
                    if (n == 28) say(me, ModSounds.END_BREWER_AMBIENT, 0.8F, 1.3F);
                    if (n > 29 && n < 46 && n % 3 == 0) say(me, ModSounds.END_BREWER_STEP, 0.5F, 1.5F);
                }),
                new Antic("look_after", Cue.LEFT, 14, 68).act((me, p, n) -> {
                    if (n == 38) say(me, ModSounds.END_BREWER_AMBIENT, 0.8F, 0.75F);
                }),
                // somebody right beside it, with nothing in their hands
                new Antic("peer_up", Cue.NEAR, 4, 56).when((me, p) -> !wild(me) && p.getMainHandItem().isEmpty() && ((EndBrewer) me).state() == EndBrewer.IDLE).act((me, p, n) -> BrewNoises.tick(me, "peer_up", n)));
        t.clips(brewer, "answer_call", "offer_clump", "bowl_show", "bowl_look", "big_stare");
        t.clips(brewer, HeldWatch.CLIPS.toArray(String[]::new));

        Predicate<Mob> free = me -> me instanceof Ingestor i && i.change() == EndBrewer.STEADY && i.pourTo() == null;
        var ingestor = ModBrewer.INGESTOR.get();
        t.of(ingestor,
                new Antic("lean_look", Cue.SEEN, 12, 76).when((me, p) -> free.test(me)).act((me, p, n) -> {
                    if (n == 8) say(me, ModSounds.INGESTOR_AMBIENT, 0.9F, 0.85F);
                    if (n == 40) say(me, ModSounds.INGESTOR_REFUSE, 0.6F, 0.8F);
                }),
                new Antic("kneel_low", Cue.BOW, 12, 80).when((me, p) -> free.test(me)).act((me, p, n) -> {
                    if (n == 22) {
                        say(me, ModSounds.INGESTOR_STEP, 1.2F, 0.7F);
                        dust(me, 1.3, 14);
                        Stir.shake((ServerLevel) me.level(), me.position(), 3, 0.3);
                    }
                    if (n == 46) say(me, ModSounds.INGESTOR_AMBIENT, 1, 0.75F);
                }),
                new Antic("gape", Cue.TREAT, 8, 64).when((me, p) -> free.test(me) && holds(p, s -> !s.isEmpty() && !Cultures.of(me.level(), s).isEmpty()
                        && !ItemStack.isSameItemSameComponents(Cultures.of(me.level(), s), ((Ingestor) me).seed()))).act((me, p, n) -> {
                    if (n == 8) say(me, ModSounds.INGESTOR_AMBIENT, 1, 1.2F);
                    if (n == 25 || n == 34) {
                        say(me, ModSounds.INGESTOR_STEP, 1.2F, 0.9F);
                        dust(me, 1.2, 8);
                    }
                    if (n == 42) say(me, ModSounds.INGESTOR_GULP, 0.8F, 1);
                }),
                new Antic("rear_stamp", Cue.JUMP, 9, 72).when((me, p) -> free.test(me)).act((me, p, n) -> {
                    if (n == 9) say(me, ModSounds.INGESTOR_AMBIENT, 1.1F, 0.7F);
                    if (n != 28) return;
                    say(me, ModSounds.INGESTOR_STEP, 1.6F, 0.55F);
                    dust(me, 1.3, 40);
                    Stir.shake((ServerLevel) me.level(), me.position(), 6, 0.7);
                }));
        t.clips(ingestor, "call_over", "turn_down", "bend_over");
        t.clips(ingestor, HeldWatch.BIG_CLIPS.toArray(String[]::new));

        var wisp = ModPuffwisps.PUFFWISP.get();
        t.of(wisp, SMALL.toArray(Antic[]::new));
        t.movingClips(wisp, "giant_reach", "giant_lower", "giant_draw_up");

        var mote = ModMotes.VOID_MOTE.get();
        t.afloat(mote);
        t.of(mote,
                new Antic("flare_open", Cue.SEEN, 7, 48).act((me, p, n) -> {
                    toward(me, p, 2.6);
                    if (n == 9) say(me, ModSounds.VOID_MOTE_AMBIENT, 1, 1.3F);
                }),
                new Antic("dim_answer", Cue.BOW, 7, 62).act((me, p, n) -> {
                    if (n == 32) say(me, ModSounds.VOID_MOTE_AMBIENT, 1, 0.8F);
                }),
                new Antic("shut_tight", Cue.TREAT, 5, 52).when((me, p) -> !((VoidMote) me).released() && holds(p, s -> s.is(Items.GLASS_BOTTLE))).act((me, p, n) -> {
                    if (n == 2) say(me, ModSounds.VOID_MOTE_HURT, 0.6F, 1.3F);
                    Vec3 off = me.position().subtract(p.getEyePosition());
                    if (n < 40 && off.lengthSqr() > 0.01) ((VoidMote) me).drawTo(me.position().add(off.normalize().scale(1.5)));
                }),
                new Antic("unfold_near", Cue.STILL, 5, 80).act((me, p, n) -> {
                    toward(me, p, 1.9);
                    if (n == 38 || n == 50) say(me, ModSounds.VOID_MOTE_AMBIENT, 0.9F, n == 38 ? 1 : 1.2F);
                }));
    }

    private static boolean wild(Mob me) {
        return me instanceof EndBrewer b && b.feral();
    }

    private static boolean small(Mob me, Player p) {
        return me instanceof Puffwisp w && !w.giant();
    }

    private static boolean holds(Player p, Predicate<ItemStack> what) {
        return what.test(p.getMainHandItem()) || what.test(p.getOffhandItem());
    }

    /** Round them once, or as near as makes no difference: out of reach over their head it circles where it is, a little lower. */
    private static void ringRound(Mob me, Player p, int t) {
        if (t == 7 || t == 23 || t == 39) say(me, ModSounds.PUFFWISP_PULSE, 0.4F, 1.2F);
        Vec3 to = p.position().subtract(me.position()).multiply(1, 0, 1);
        double far = to.length(), r = Mth.clamp(far, 2.4, 3.2);
        if (t > 56 || far < 0.01) {
            hang(me, p, 14);
            return;
        }
        Vec3 in = to.scale(1 / far), along = new Vec3(-in.z, 0, in.x);
        double share = Mth.clamp((far - r) / 2, -1, 1); // from farther off it comes in first
        double speed = 0.27 * Mth.clamp(t / 10.0, 0, 1) * Mth.clamp((58 - t) / 12.0, 0.1, 1);
        double up = Mth.clamp((p.getEyeY() + 0.6 - me.getY()) * 0.05, -0.08, 0.08);
        Vec3 way = along.scale(Math.sqrt(1 - 0.9 * share * share)).add(in.scale(share + speed * speed / r * 2)).normalize().scale(speed);
        me.setDeltaMovement(way.x, up, way.z);
        me.setYRot(Mth.approachDegrees(me.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 18));
        me.yBodyRot = me.getYRot();
    }

    /** It comes to rest in the air and turns to them, at most {@code most} degrees a tick. */
    private static void hang(Mob me, Player p, float most) {
        me.setDeltaMovement(me.getDeltaMovement().scale(0.88));
        SideWatch.face(me, p, most);
    }

    /** A mote drawn to {@code gap} blocks before their eyes, where they look. */
    private static void toward(Mob me, Player p, double gap) {
        Vec3 eye = p.getEyePosition(), at = eye.add(me.position().subtract(eye).normalize().scale(gap));
        ((VoidMote) me).drawTo(at);
    }

    private static void say(Mob me, Supplier<SoundEvent> what, float volume, float pitch) {
        me.level().playSound(null, me.getX(), me.getY() + me.getBbHeight() / 2, me.getZ(), what.get(), me.getSoundSource(), volume, pitch * (0.95F + me.getRandom().nextFloat() * 0.1F));
    }

    /** A bowl set down on its pegs. */
    private static void clack(Mob me) {
        say(me, ModSounds.END_BREWER_STEP, 1, 0.7F);
        say(me, ModSounds.END_BREWER_FILL, 0.4F, 1.3F);
    }

    /** A cork driven home. */
    private static void slap(Mob me) {
        say(me, ModSounds.END_BREWER_STEP, 1, 1.4F);
        vent(me, 3);
    }

    /** A little of its potion spits out round the cork. */
    private static void vent(Mob me, int n) {
        if (me instanceof EndBrewer b && me.level() instanceof ServerLevel level)
            level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | b.liquidColor()), me.getX(), me.getY() + me.getBbHeight(), me.getZ(), n, 0.12, 0.05, 0.12, 1.0);
    }

    /** What it stands on jumps, {@code ahead} blocks before its middle. */
    private static void dust(Mob me, double ahead, int n) {
        if (!(me.level() instanceof ServerLevel level) || me.getBlockStateOn().isAir()) return;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(ahead));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), at.x, at.y + 0.1, at.z, n, me.getBbWidth() * 0.35, 0.05, me.getBbWidth() * 0.35, 0.12);
    }
}
