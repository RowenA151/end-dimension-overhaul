package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.FolkCompany;
import io.github.rowena151.endoverhaul.alive.antic.Antic.Cue;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The Yoked, the Wick, the Stilled, Shellless Shulkers, Shellwards and the Custodian: what each does about a player ({@link Antics}).
 * Clips: {@code scripts/models/city_antics.py}. What a Shellward does while it stands shut at its post is in its own class.
 */
final class CityAntics {
    private CityAntics() {}

    static void fill(Antics.Table t) {
        yoked(t);
        wick(t);
        stilled(t);
        shellless(t);
        shellward(t);
        custodian(t);
        t.clips(ModPeeled.PEELED.get(), "half_salute");
    }

    private static final BiPredicate<Mob, Player> BOUND = (me, p) -> !((FolkCompany.Folk) me).isUnbound(), FREE = BOUND.negate();

    private static void yoked(Antics.Table t) {
        t.of(ModCityFolk.YOKED.get(),
                new Antic("irons_haul", Cue.SEEN, 12, 78).when(BOUND).act((me, p, n) -> {
                    if (n == 9) say(me, ModSounds.YOKED_AMBIENT, 1, 0.8F);
                    if (n == 13) {
                        say(me, ModSounds.YOKED_IRONS, 1, 0.8F);
                        ground(me, 0.8, 14, 0.12);
                    }
                    if (n == 30) say(me, ModSounds.YOKED_IRONS, 0.6F, 1);
                }),
                new Antic("irons_show", Cue.BOW, 10, 72).when(BOUND).act((me, p, n) -> {
                    if (n == 18) say(me, ModSounds.YOKED_IRONS, 0.4F, 1.15F);
                    if (n == 34) say(me, ModSounds.YOKED_AMBIENT, 0.6F, 1.1F);
                    if (n == 57) {
                        say(me, ModSounds.YOKED_IRONS, 0.8F, 0.85F);
                        ground(me, 1.0, 10, 0.08);
                    }
                }),
                new Antic("heave_up", Cue.SEEN, 14, 72).when(FREE.and((me, p) -> !knows(me, p))).act((me, p, n) -> {
                    if (n == 11) say(me, ModSounds.YOKED_FREE, 1, 0.75F);
                    if (n == 32) {
                        say(me, ModSounds.YOKED_KNEEL, 1, 0.7F);
                        Stir.shake((ServerLevel) me.level(), me.position(), 5, 0.6);
                        Stir.blow((ServerLevel) me.level(), me.position(), 2.2, 0.4);
                    }
                }),
                new Antic("deep_bow", Cue.BOW, 12, 70).when(FREE).act((me, p, n) -> {
                    if (n == 24) {
                        say(me, ModSounds.YOKED_KNEEL, 0.8F, 0.9F);
                        ground(me, 1.2, 10, 0.06);
                    }
                    if (n == 33) say(me, ModSounds.YOKED_FREE, 0.7F, 0.7F);
                }),
                new Antic("basket_dip", Cue.TREAT, 5, 64).when(FREE.and((me, p) -> knows(me, p) && !p.getMainHandItem().isEmpty())).act((me, p, n) -> {
                    if (n == 24 || n == 31) say(me, ModSounds.YOKED_STOW, 0.5F, 1.1F);
                    if (n == 38) say(me, ModSounds.YOKED_FREE, 0.6F, 1.1F);
                }));
    }

    private static void wick(Antics.Table t) {
        t.of(ModCityFolk.WICK.get(),
                new Antic("hide_flame", Cue.SEEN, 10, 68).when(BOUND).act((me, p, n) -> {
                    if (n == 1) say(me, ModSounds.WICK_COWER, 0.6F, 1.1F);
                    if (n == 28) say(me, ModSounds.WICK_AMBIENT, 0.5F, 1.15F);
                }),
                new Antic("latch_show", Cue.BOW, 10, 74).when(BOUND).act((me, p, n) -> {
                    if (n == 20 || n == 24 || n == 36 || n == 40) me.level().playSound(null, me, net.minecraft.sounds.SoundEvents.CHAIN_HIT, me.getSoundSource(), 0.6F, 1.3F);
                    if (n == 48) say(me, ModSounds.WICK_AMBIENT, 0.7F, 0.9F);
                }),
                // (its friend it leads in earnest)
                new Antic("lead_on", Cue.SEEN, 14, 68).when(FREE.and((me, p) -> !knows(me, p))).act((me, p, n) -> {
                    if (n == 9) say(me, ModSounds.WICK_FREE, 0.8F, 1);
                }),
                new Antic("flame_dip", Cue.BOW, 12, 64).when(FREE).act((me, p, n) -> {
                    if (n == 5) say(me, ModSounds.WICK_BOW, 0.8F, 1);
                    if (n == 33) puff(me, ParticleTypes.END_ROD, 0.2, 1.4, 9, 0.12, 0.04);
                }),
                new Antic("cap_hop", Cue.JUMP, 6, 54).when(FREE).act((me, p, n) -> {
                    if (n == 8) say(me, ModSounds.WICK_FREE, 0.7F, 1.25F);
                    if (n != 17) return;
                    say(me, ModSounds.WICK_STEP, 1, 0.9F);
                    ground(me, 0, 6, 0.06);
                }));
        t.clips(ModCityFolk.WICK.get(), "hearth_warm");
    }

    private static void stilled(Antics.Table t) {
        t.of(ModCityFolk.STILLED.get(),
                new Antic("draw_up", Cue.SEEN, 12, 82).when(BOUND).act((me, p, n) -> {
                    if (n == 12) say(me, ModSounds.STILLED_AMBIENT, 0.8F, 0.85F);
                    if (n == 26 || n == 55 || n == 66) say(me, ModSounds.STILLED_CHAIN, 0.7F, n == 26 ? 1.1F : 0.85F);
                }),
                new Antic("bow_caught", Cue.BOW, 10, 70).when(BOUND).act((me, p, n) -> {
                    if (n == 18) {
                        say(me, ModSounds.STILLED_LAY, 0.8F, 0.8F);
                        say(me, ModSounds.STILLED_CHAIN, 0.8F, 0.9F);
                        ground(me, 0.9, 12, 0.08);
                    }
                    if (n == 43) say(me, ModSounds.STILLED_LIFT, 0.7F, 0.85F);
                }),
                new Antic("stare_shield", Cue.STARED, 8, 66).when(BOUND).act((me, p, n) -> flinch(me, n)),
                new Antic("free_stare_shield", Cue.STARED, 8, 66).when(FREE).act((me, p, n) -> flinch(me, n)),
                new Antic("arms_wide", Cue.SEEN, 14, 78).when(FREE).act((me, p, n) -> {
                    if (n == 20) say(me, ModSounds.STILLED_FREE, 0.9F, 0.85F);
                }),
                new Antic("knee_down", Cue.BOW, 12, 72).when(FREE).act((me, p, n) -> {
                    if (n != 18) return;
                    say(me, ModSounds.STILLED_LAY, 0.8F, 0.8F);
                    ground(me, 0.7, 12, 0.08);
                }));
        t.clips(ModCityFolk.STILLED.get(), "flower_take");
    }

    private static void flinch(Mob me, int n) {
        if (n == 2) say(me, ModSounds.STILLED_HURT, 0.35F, 1.2F);
        if (n == 38) say(me, ModSounds.STILLED_AMBIENT, 0.5F, 1.15F);
    }

    /** They go for a player at sight: the first look at one is {@code ShelllessShulker.sizesUp}. The rest is for one they can't harm. */
    private static void shellless(Antics.Table t) {
        t.of(ModShellless.SHELLLESS.get(),
                new Antic("puff_up", Cue.SEEN, 14, 56).act((me, p, n) -> {
                    if (n == 9) say(me, ModSounds.SHELLLESS_SHULKER_WINDUP, 0.9F, 0.75F);
                    if (n == 32 || n == 37) say(me, ModSounds.SHELLLESS_SHULKER_BITE, 0.6F, 0.9F);
                    if (n == 43) flop(me, 8);
                }),
                new Antic("shut_tight", Cue.BOW, 10, 62).act((me, p, n) -> {
                    if (n == 7) flop(me, 4);
                    if (n == 30) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.4F, 1.3F);
                    if (n == 52) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.7F, 1.1F);
                }),
                new Antic("reach_shell", Cue.TREAT, 9, 62).when((me, p) -> holdsShell(p)).act((me, p, n) -> {
                    if (n == 4 || n == 33) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.8F, 1.25F);
                    if (n == 24) flop(me, 4);
                }),
                new Antic("bounce", Cue.JUMP, 7, 56).act((me, p, n) -> {
                    if (n == 3 || n == 11 || n == 21) say(me, ModSounds.SHELLLESS_SHULKER_LEAP, 0.6F, n == 21 ? 0.95F : 1.2F);
                    if (n == 19) say(me, ModSounds.SHELLLESS_SHULKER_STEP, 0.8F, 0.9F);
                    if (n == 32) flop(me, 12);
                }));
        t.clips(ModShellless.SHELLLESS.get(), "knock", "press_close", "shooed");
    }

    static boolean holdsShell(Player p) {
        return p.isHolding(s -> s.is(Items.SHULKER_SHELL) || s.is(net.neoforged.neoforge.common.Tags.Items.SHULKER_BOXES));
    }

    /** All of it lands at once. */
    private static void flop(Mob me, int bits) {
        say(me, ModSounds.SHELLLESS_SHULKER_SPLAT, 0.6F, 1.05F);
        ground(me, 0, bits, 0.08);
    }

    private static void shellward(Antics.Table t) {
        t.of(ModKeeperCompanions.SHELLWARD.get(),
                new Antic("rear_up", Cue.SEEN, 12, 70).act((me, p, n) -> {
                    if (n == 8) say(me, ModSounds.SHELLWARD_REAR, 1, 0.8F);
                    if (n == 12) say(me, ModSounds.SHELLWARD_OPEN, 1, 0.8F);
                    if (n == 47) {
                        say(me, ModSounds.SHELLWARD_BASH, 0.8F, 0.75F);
                        Stir.shake((ServerLevel) me.level(), me.position(), 5, 0.7);
                        Stir.blow((ServerLevel) me.level(), me.position(), 2.2, 0.5);
                    }
                    if (n == 50) say(me, ModSounds.SHELLWARD_CLOSE, 1, 0.8F);
                }),
                new Antic("lid_bow", Cue.BOW, 12, 68).act((me, p, n) -> {
                    if (n == 15) {
                        say(me, ModSounds.SHELLWARD_STEP, 1, 0.8F);
                        ground(me, 0.8, 8, 0.06);
                    }
                    if (n == 16) say(me, ModSounds.SHELLWARD_OPEN, 0.8F, 1);
                    if (n == 47) say(me, ModSounds.SHELLWARD_CLOSE, 0.9F, 0.9F);
                }),
                new Antic("stare_back", Cue.STARED, 9, 80).act((me, p, n) -> {
                    if (n == 4 || n == 11) say(me, ModSounds.SHELLWARD_OPEN, 0.35F, 1.3F);
                    if (n == 18) say(me, ModSounds.SHELLWARD_OPEN, 0.7F, 0.9F);
                    if (n != 53) return;
                    say(me, ModSounds.SHELLWARD_CLOSE, 1, 0.8F);
                    ground(me, 0, 14, 0.1);
                }));
    }

    private static void custodian(Antics.Table t) {
        t.of(ModCustodian.CUSTODIAN.get(),
                new Antic("bar_way", Cue.SEEN, 16, 72).act((me, p, n) -> {
                    if (n == 11) {
                        say(me, ModSounds.CUSTODIAN_STEP, 1, 0.7F);
                        Stir.shake((ServerLevel) me.level(), me.position(), 4, 0.5);
                    }
                    if (n == 12 || n == 52 || n == 58 || n == 64) say(me, ModSounds.CUSTODIAN_CRACK, n == 12 ? 0.9F : 0.5F, n == 12 ? 0.8F : 1);
                    if (n == 19) say(me, ModSounds.CUSTODIAN_CRACK, 0.5F, 1.2F);
                }),
                new Antic("knee_salute", Cue.BOW, 14, 86).act((me, p, n) -> {
                    if (n == 4 || n == 16 || n == 60 || n == 68 || n == 76) say(me, ModSounds.CUSTODIAN_CRACK, 0.5F, 1);
                    if (n != 24) return;
                    say(me, ModSounds.CUSTODIAN_STEP, 1, 0.7F);
                    Stir.shake((ServerLevel) me.level(), me.position(), 4, 0.5);
                    ground(me, 1.1, 12, 0.08);
                }),
                new Antic("stoop_look", Cue.STILL, 6, 82).act((me, p, n) -> {
                    if (n == 5 || n == 12 || n == 19 || n == 67 || n == 74) say(me, ModSounds.CUSTODIAN_CRACK, 0.5F, 0.9F);
                    if (n == 28 || n == 43) say(me, ModSounds.CUSTODIAN_CRACK, 0.3F, 1.3F);
                }));
        t.clips(ModCustodian.CUSTODIAN.get(), "reach_kin");
    }

    private static boolean knows(Mob me, Player p) {
        return me instanceof FolkCompany.Folk f && f.knows(p);
    }

    private static void say(Mob me, Supplier<SoundEvent> what, float volume, float pitch) {
        me.level().playSound(null, me.getX(), me.getY(0.6), me.getZ(), what.get(), me.getSoundSource(), volume, pitch * (0.96F + me.getRandom().nextFloat() * 0.08F));
    }

    /** {@code n} of {@code what} in the air, {@code ahead} blocks before it and {@code up} blocks over its feet. */
    private static void puff(Mob me, ParticleOptions what, double ahead, double up, int n, double wide, double speed) {
        if (!(me.level() instanceof ServerLevel level)) return;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(ahead));
        level.sendParticles(what, at.x, at.y + up, at.z, n, wide, wide, wide, speed);
    }

    /** Bits of what it stands on. */
    private static void ground(Mob me, double ahead, int n, double speed) {
        if (!me.getBlockStateOn().isAir()) puff(me, new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), ahead, 0.1, n, 0.25, speed);
    }
}
