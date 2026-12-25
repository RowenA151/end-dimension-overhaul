package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.antic.Antic.Cue;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Arrays;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The First, the Peeled, the Hollow, the Threshold Keeper and the Onlookers: what each does about a player ({@link Antics}).
 * Clips: {@code scripts/models/first_antics.py}.
 */
final class FirstAntics {
    private FirstAntics() {}

    static void fill(Antics.Table t) {
        first(t);
        peeled(t);
        hollow(t);
        keeper(t);
        onlooker(t);
        t.clips(ModCityFolk.STILLED.get(), "free_kin", "free_kin_answer");
        t.clips(ModCityFolk.WICK.get(), "free_kin", "free_kin_answer");
    }

    /** Each by its work: the tool it carries is what it answers with. */
    private static void first(Antics.Table t) {
        var type = ModFirst.THE_FIRST.get();
        t.of(type,
                new Antic("regard_tall", Cue.SEEN, 14, 76).when(is(FirstRole.NONE, FirstRole.MENDER, FirstRole.GATHERER, FirstRole.ELDER)).act((me, p, n) -> {
                    if (n == 14) say(me, ModSounds.THE_FIRST_AMBIENT, 0.8F, 0.85F);
                }),
                new Antic("lantern_lift", Cue.SEEN, 16, 76).when(is(FirstRole.WAYFINDER)).act((me, p, n) -> {
                    if (n == 10) say(me, ModSounds.THE_FIRST_AMBIENT, 0.7F, 1.05F);
                }),
                new Antic("vessel_heed", Cue.SEEN, 14, 78).when(is(FirstRole.WELLKEEPER)).act((me, p, n) -> {
                    if (n == 40) say(me, ModSounds.THE_FIRST_ANSWER, 0.5F, 0.9F);
                }),
                new Antic("veil_lift", Cue.SEEN, 12, 88).when(is(FirstRole.MOURNER)).act((me, p, n) -> {
                    if (n == 34) say(me, ModSounds.THE_FIRST_AMBIENT, 0.6F, 0.75F);
                }),
                new Antic("mend_look", Cue.NEAR, 5, 82).when(is(FirstRole.MENDER)),
                new Antic("glean", Cue.STILL, 6, 90).when(is(FirstRole.GATHERER)).act((me, p, n) -> {
                    if (n == 25) ground(me, 1.0, 0.1, 10, 0.12);
                    if (n == 58 || n == 62 || n == 66) ground(me, 0.9, 1.6, 4, 0.05); // what it let run through its fingers
                }),
                new Antic("stoop", Cue.BOW, 12, 82).when((me, p) -> role(me) != FirstRole.ELDER).act((me, p, n) -> {
                    if (n == 36) say(me, ModSounds.THE_FIRST_ANSWER, 0.7F, 0.9F);
                }),
                new Antic("elder_halo", Cue.BOW, 14, 88).when(is(FirstRole.ELDER)).act((me, p, n) -> {
                    if (n == 20) say(me, ModSounds.THE_FIRST_ANSWER, 1, 0.7F);
                }),
                new Antic("reach_near", Cue.STARED, 7, 80).act((me, p, n) -> {
                    if (n == 14) say(me, ModSounds.THE_FIRST_AMBIENT, 0.6F, 1.1F);
                    if (n != 44) return;
                    say(me, ModSounds.THE_FIRST_RECOIL, 0.5F, 1.2F);
                    puff(me, ModWeather.VOID_SPARK.get(), 1.3, 2.0, 8, 0.12, 0.03);
                }),
                new Antic("shard_shy", Cue.TREAT, 7, 82).when((me, p) -> holds(p, s -> s.is(Items.ECHO_SHARD))).act((me, p, n) -> {
                    if (n == 9) say(me, ModSounds.THE_FIRST_RECOIL, 0.6F, 0.9F);
                }));
        t.clips(type, "kin_halo");
    }

    private static void peeled(Antics.Table t) {
        var type = ModPeeled.PEELED.get();
        t.of(type,
                new Antic("carry_nothing", Cue.SEEN, 16, 76).act((me, p, n) -> {
                    if (n == 26) say(me, ModSounds.PEELED_AMBIENT, 0.8F, 0.8F);
                }),
                new Antic("fold_over", Cue.BOW, 12, 80).act((me, p, n) -> {
                    if (n == 10) say(me, ModSounds.PEELED_STRETCH, 0.7F, 0.8F);
                }),
                new Antic("shy_back", Cue.NEAR, 5, 68).act((me, p, n) -> {
                    if (n == 3) say(me, ModSounds.PEELED_AMBIENT, 0.8F, 1.3F);
                }),
                new Antic("want_block", Cue.TREAT, 8, 78).when((me, p) -> holds(p, s -> s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().is(BlockTags.ENDERMAN_HOLDABLE))).act((me, p, n) -> {
                    if (n == 12) say(me, ModSounds.PEELED_STRETCH, 0.6F, 1.1F);
                    if (n == 48) say(me, ModSounds.PEELED_AMBIENT, 0.7F, 0.75F);
                }),
                // it would be gone, as it once could
                new Antic("no_blink", Cue.LEFT, 16, 72).act((me, p, n) -> {
                    if (n != 21) return;
                    say(me, ModSounds.PEELED_TELEPORT, 0.5F, 0.7F);
                    puff(me, ModWeather.VOID_SPARK.get(), 0, 1.5, 24, 0.5, 0.06);
                }));
        t.clips(type, "regard_lean", "regard_gone", "lead_show", "lead_wait", "lead_met", "reach_cup", "reach_let");

        // it has no eyes: all it knows of them is what the ground and the air tell it
        var blind = ModVariants.HUSHED_PEELED.get();
        t.of(blind,
                new Antic("feel_ground", Cue.SEEN, 9, 84).act((me, p, n) -> {
                    if (n == 16) ground(me, 0.9, 0.1, 8, 0.08);
                    if (n == 40) say(me, ModSounds.HUSHED_PEELED_AMBIENT, 0.6F, 0.9F);
                }),
                new Antic("feel_air", Cue.BOW, 7, 78).act((me, p, n) -> {
                    if (n == 8) say(me, ModSounds.HUSHED_PEELED_STRETCH, 0.5F, 1.1F);
                }),
                new Antic("lose_you", Cue.STILL, 6, 84).act((me, p, n) -> {
                    if (n == 44) say(me, ModSounds.HUSHED_PEELED_AMBIENT, 0.7F, 0.75F);
                }));
        t.clips(blind, "lead_hear", "lead_met");
    }

    /** It drifts on by itself: it is held up for as long as one lasts ({@link Hollow#mind}). */
    private static void hollow(Antics.Table t) {
        var type = ModHollow.HOLLOW.get();
        t.afloat(type);
        t.of(type,
                new Antic("almost_whole", Cue.SEEN, 14, 90).act((me, p, n) -> {
                    heed(me, p, n, 86);
                    if (n == 18) say(me, ModSounds.HOLLOW_AMBIENT, 1, 0.9F);
                    if (n == 52) {
                        say(me, ModSounds.HOLLOW_FADE, 0.4F, 1.3F);
                        puff(me, ParticleTypes.ASH, 0, 1.6, 30, 0.5, 0.01);
                    }
                }),
                new Antic("bow_apart", Cue.BOW, 12, 74).act((me, p, n) -> {
                    heed(me, p, n, 70);
                    if (n == 16) say(me, ModSounds.HOLLOW_AMBIENT, 1, 0.75F);
                    if (n == 26) puff(me, ParticleTypes.ASH, 0.4, 1.4, 20, 0.4, 0.01);
                }),
                new Antic("hold_together", Cue.NEAR, 6, 78).act((me, p, n) -> {
                    heed(me, p, n, 74);
                    if (n == 6) say(me, ModSounds.HOLLOW_AMBIENT, 1, 1.2F);
                }),
                new Antic("mote_yearn", Cue.TREAT, 10, 82).when((me, p) -> holds(p, s -> s.is(ModMotes.BOTTLED_VOID_MOTE.get()))).act((me, p, n) -> {
                    heed(me, p, n, 78);
                    if (n == 10) say(me, ModSounds.HOLLOW_AMBIENT, 1, 1.1F);
                }));
    }

    /** Only while it has nobody to fight ({@code ThresholdKeeper.calm}). */
    private static void keeper(Antics.Table t) {
        t.of(ModEntities.THRESHOLD_KEEPER.get(),
                new Antic("bar_way", Cue.SEEN, 20, 76).act((me, p, n) -> {
                    if (n == 5) say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 0.6F, 0.8F);
                    if (n != 22) return;
                    say(me, ModSounds.THRESHOLD_KEEPER_STEP, 1.4F, 0.6F);
                    say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 1.2F, 0.55F);
                    ground(me, 1.6, 0.1, 40, 0.15);
                    Stir.shake((ServerLevel) me.level(), me.position(), 8, 0.5);
                }),
                new Antic("visor_open", Cue.BOW, 14, 86).act((me, p, n) -> {
                    if (n == 10 || n == 19 || n == 28) say(me, ModSounds.THRESHOLD_KEEPER_CRACK, 0.35F, 0.7F);
                    if (n == 32) say(me, ModSounds.THRESHOLD_KEEPER_EYE_OPENS, 0.7F, 0.9F);
                    if (n == 56) {
                        say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 1, 0.9F);
                        puff(me, stone(me), 0.6, me.getBbHeight() * 0.85, 10, 0.2, 0.05);
                    }
                }),
                new Antic("slack_arm", Cue.STILL, 9, 84).act((me, p, n) -> {
                    if (n == 19) say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 1, 0.7F);
                    if (n == 47 || n == 54) say(me, ModSounds.THRESHOLD_KEEPER_CRACK, 0.5F, 0.8F);
                }));
    }

    private static void onlooker(Antics.Table t) {
        var type = ModOnlookers.ONLOOKER.get();
        t.afloat(type);
        t.of(type,
                new Antic("take_in", Cue.SEEN, 20, 76).act((me, p, n) -> {
                    if (n == 14) say(me, ModOnlookers.AMBIENT, 0.8F, 0.85F);
                }),
                new Antic("close_lids", Cue.BOW, 16, 70).act((me, p, n) -> {
                    if (n == 12) say(me, ModOnlookers.AMBIENT, 0.6F, 0.7F);
                }),
                new Antic("stare_back", Cue.STARED, 14, 76).act((me, p, n) -> {
                    if (n == 10) say(me, ModOnlookers.AMBIENT, 0.8F, 1.15F);
                }),
                new Antic("follow_hop", Cue.JUMP, 14, 66),
                new Antic("thirst", Cue.TREAT, 12, 78).when((me, p) -> holds(p, s -> s.is(Items.EXPERIENCE_BOTTLE))).act((me, p, n) -> {
                    if (n == 12) say(me, ModOnlookers.DRAW, 0.4F, 0.7F);
                }),
                // whatever else they hold: it comes down to see it
                new Antic("look_over", Cue.TREAT, 16, 158).when((me, p) -> (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty())
                        && !holds(p, s -> s.is(Items.EXPERIENCE_BOTTLE)) && me instanceof io.github.rowena151.endoverhaul.onlooker.Onlooker o && o.atLeisure()).act((me, p, n) -> {
                    Vec3 hand = p.position().add(Vec3.directionFromRotation(0, p.yBodyRot).scale(0.6)).add(0, 1, 0);
                    Vec3 off = me.position().subtract(p.position()).multiply(1, 0, 1);
                    off = off.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, p.yBodyRot) : off.normalize();
                    int m = FirstPastimes.visit(me, "look_over", 100, hand, p.position().add(off.scale(3.4)).add(0, 0.7, 0), n == 0 ? 0 : n + 34);
                    if (m == 66) say(me, ModOnlookers.AMBIENT, 0.6F, 1.1F);
                }));
    }

    static FirstRole role(Mob me) {
        return me instanceof TheFirst f ? f.role() : FirstRole.NONE;
    }

    private static BiPredicate<Mob, Player> is(FirstRole... roles) {
        return (me, p) -> Arrays.asList(roles).contains(role(me));
    }

    private static boolean holds(Player p, Predicate<ItemStack> what) {
        return what.test(p.getMainHandItem()) || what.test(p.getOffhandItem());
    }

    /** From the first tick of an antic, a Hollow minds {@code p} for {@code ticks}. */
    private static void heed(Mob me, Player p, int t, int ticks) {
        if (t == 0 && me instanceof Hollow h) h.mind(p, ticks);
    }

    static void say(Mob me, Supplier<SoundEvent> what, float volume, float pitch) {
        me.level().playSound(null, me.getX(), me.getY() + me.getBbHeight() * 0.7, me.getZ(), what.get(), me.getSoundSource(), volume, pitch * (0.96F + me.getRandom().nextFloat() * 0.08F));
    }

    static ParticleOptions stone(Mob me) {
        return new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.END_STONE_BRICKS.defaultBlockState());
    }

    /** {@code n} of {@code what} in the air, {@code ahead} blocks before it and {@code up} blocks over its feet. */
    static void puff(Mob me, ParticleOptions what, double ahead, double up, int n, double wide, double speed) {
        if (!(me.level() instanceof ServerLevel level)) return;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(ahead));
        level.sendParticles(what, at.x, at.y + up, at.z, n, wide, wide, wide, speed);
    }

    /** Bits of what it stands on. */
    static void ground(Mob me, double ahead, double up, int n, double speed) {
        if (!me.getBlockStateOn().isAir()) puff(me, new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), ahead, up, n, 0.2, speed);
    }
}
