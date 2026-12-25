package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Scutters, Shardmoles and Chorus Moths, with their kin of the sky and the deep: what each does about a player ({@link Antics}). */
final class SmallAntics {
    private SmallAntics() {}

    private static final DustParticleOptions MOTH_DUST = new DustParticleOptions(new org.joml.Vector3f(0.86F, 0.78F, 0.96F), 0.7F);

    static void fill(Antics.Table t) {
        // All back and feelers: it stands up on its last legs to smell who that is, and falls flat again.
        t.of(ModPrey.SCUTTER.get(),
                new Antic("rear_notice", Antic.Cue.SEEN, 11, 54).act((me, p, n) -> { if (n == 44) thump(me, 0, 10); }),
                new Antic("bow_greet", Antic.Cue.BOW, 9, 58),
                new Antic("clamp_peek", Antic.Cue.STARED, 9, 72),
                new Antic("fruit_taste", Antic.Cue.TREAT, 5, 62).when(SmallAntics::feeds),
                new Antic("tail_rattle", Antic.Cue.JUMP, 8, 46).act((me, p, n) -> { if (n == 10 || n == 19 || n == 28) thump(me, -0.45, 6); }));
        // The wind has it before it has made up its mind.
        t.of(ModVariants.GALE_SCUTTER.get(),
                new Antic("gust_sail", Antic.Cue.SEEN, 11, 54).act((me, p, n) -> {
                    if (n > 4 && n < 40 && n % 2 == 0) puff(me, ModWeather.WIND_DUST.get(), 0.5, 3);
                    if (n == 43) thump(me, 0.3, 6);
                }),
                new Antic("hop_unfurl", Antic.Cue.BOW, 9, 48).moving((me, p, n) -> {
                    if (n == 9 && me.onGround()) {
                        me.setDeltaMovement(0, 0.52, 0);
                        me.hasImpulse = true;
                        puff(me, ModWeather.WIND_DUST.get(), 0.1, 8);
                    }
                    if (n > 14 && !me.onGround()) { // down like a leaf
                        Vec3 v = me.getDeltaMovement();
                        me.setDeltaMovement(v.x, Math.max(v.y, -0.12), v.z);
                    }
                    me.resetFallDistance();
                }),
                new Antic("clamp_peek", Antic.Cue.STARED, 9, 72),
                new Antic("fruit_taste", Antic.Cue.TREAT, 5, 62).when(SmallAntics::feeds));
        // It has no eyes: nobody can stare at it, and it knows them by the ground.
        t.of(ModVariants.HUSHED_SCUTTER.get(),
                new Antic("ground_listen", Antic.Cue.SEEN, 11, 66),
                new Antic("feeler_greet", Antic.Cue.BOW, 9, 62),
                new Antic("clamp_peek", Antic.Cue.JUMP, 8, 72),
                new Antic("fruit_taste", Antic.Cue.TREAT, 5, 62).when(SmallAntics::feeds));

        Antic scent = new Antic("stand_scent", Antic.Cue.SEEN, 12, 64).act((me, p, n) -> { if (n == 55) thump(me, 0.5, 14); });
        Antic taste = new Antic("shard_taste", Antic.Cue.TREAT, 6, 64).when((me, p) -> p.isHolding(s -> s.is(Shardmole.FOOD)));
        t.of(ModPrey.SHARDMOLE.get(), scent, taste,
                new Antic("spades_greet", Antic.Cue.BOW, 12, 62).act((me, p, n) -> { if (n == 20 || n == 32) thump(me, 0.6, n == 20 ? 14 : 7); }),
                new Antic("crystal_rattle", Antic.Cue.STARED, 12, 70),
                new Antic("thump_listen", Antic.Cue.JUMP, 11, 66));
        t.of(ModVariants.STORM_SHARDMOLE.get(), taste, scent.when((me, p) -> !((StormShardmole) me).rods()),
                new Antic("rods_bristle", Antic.Cue.SEEN, 12, 56).when((me, p) -> ((StormShardmole) me).rods() && !((StormShardmole) me).hanging())
                        .act((me, p, n) -> { if (n > 10 && n < 44 && n % 4 == 0) puff(me, ModWeather.STORM_SPARK.get(), 0.9, 2); }),
                new Antic("spark_greet", Antic.Cue.BOW, 12, 54).when((me, p) -> !((StormShardmole) me).hanging())
                        .act((me, p, n) -> { if (n >= 15 && n <= 26) spark(me, (n - 15) / 11.0); }));

        // In the air it speaks with its wings; on a flower it only opens them for those who keep still.
        t.afloat(ModPrey.CHORUS_MOTH.get());
        t.of(ModPrey.CHORUS_MOTH.get(),
                new Antic("air_notice", Antic.Cue.SEEN, 7, 108).when((me, p) -> flies(me) && !((ChorusMoth) me).fed()).moving((me, p, n) -> {
                    Vec3 eye = p.getEyePosition(), look = p.getLookAngle().multiply(1, 0.4, 1).normalize();
                    visit((ChorusMoth) me, eye.add(look.scale(1.9)).add(0, -0.1, 0), eye, n, "air_notice", 60);
                }),
                // one that they feed goes once round them
                new Antic("air_waltz", Antic.Cue.SEEN, 9, 66).when((me, p) -> flies(me) && ((ChorusMoth) me).fed()).moving((me, p, n) -> {
                    double a = Math.atan2(me.getZ() - p.getZ(), me.getX() - p.getX()) + 0.45;
                    me.getMoveControl().setWantedPosition(p.getX() + Math.cos(a) * 1.7, p.getEyeY() + 0.2, p.getZ() + Math.sin(a) * 1.7, 1.4);
                }),
                new Antic("air_display", Antic.Cue.BOW, 9, 50).when((me, p) -> flies(me)).moving((me, p, n) -> ((ChorusMoth) me).hangAt(me.position(), 1, p.getEyePosition())),
                new Antic("greet", Antic.Cue.BOW, 9, 26).when((me, p) -> !flies(me)),
                new Antic("air_ruffle", Antic.Cue.STARED, 9, 42).when((me, p) -> flies(me)).moving((me, p, n) -> {
                    ((ChorusMoth) me).hangAt(me.position(), 1, p.getEyePosition());
                    if (n > 3 && n < 22 && n % 2 == 0 || n == 27) puff(me, MOTH_DUST, 0.3, n == 27 ? 10 : 3);
                }),
                new Antic("air_sip", Antic.Cue.TREAT, 7, 104).when((me, p) -> flies(me) && p.isHolding(s -> s.is(ChorusMoth.FOOD))).moving((me, p, n) -> {
                    Vec3 at = p.getEyePosition().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.3)).add(0, -0.45, 0);
                    visit((ChorusMoth) me, at, p.getEyePosition(), n, "air_sip", 56);
                }),
                new Antic("land_unfurl", Antic.Cue.STILL, 6, 74).when((me, p) -> !flies(me)));

        // at their meetings (alive/Encounters, alive/FarMeetings)
        t.clips(ModPrey.SCUTTER.get(), "crumb_pick", "lean_rub", "look_shake");
        t.movingClips(ModPrey.SCUTTER.get(), "lift_play");
        t.movingClips(ModPrey.CHORUS_MOTH.get(), "air_stagger", "air_shiver");
        t.movingClips(ModGrazers.BREATH_GRAZER.get(), "moth_wonder", "crumb_shake");
        t.clips(ModBrewer.END_BREWER.get(), "moth_wonder");
        t.clips(ModTearPond.TEAR_FROG.get(), "moth_hold", "miss_shake");
        t.movingClips(ModPuffwisps.PUFFWISP.get(), "lift_tend");
        t.clips(ModCityFolk.WICK.get(), "moth_tend", "free_moth_tend");
        t.clips(ModCityFolk.STILLED.get(), "free_moth_wonder");
        t.clips(ModCityFolk.YOKED.get(), "kneel_heed_left", "kneel_heed_right");
    }

    private static boolean feeds(Mob me, Player p) {
        return p.isHolding(s -> ((Scutter) me).isFood(s) || Scutter.nibbles(s));
    }

    private static boolean flies(Mob me) {
        return !((ChorusMoth) me).resting();
    }

    /** It flies to {@code spot}, does its {@code clip} there from the start, and is off again. */
    private static void visit(ChorusMoth me, Vec3 spot, Vec3 eye, int n, String clip, int ticks) {
        if (n == 0) me.cameAt = -1;
        if (me.cameAt >= 0 && n > me.cameAt + ticks) return;
        if (me.hangAt(spot, 2.0, eye) && me.cameAt < 0) {
            me.cameAt = n;
            if (n > 2) Antics.play(me, clip, ticks);
        }
    }

    /** It comes down on the ground {@code ahead} blocks before its middle, and the ground shows it. */
    private static void thump(Mob me, double ahead, int bits) {
        if (!(me.level() instanceof ServerLevel level)) return;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(ahead));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), at.x, at.y + 0.08, at.z, bits, 0.25, 0.03, 0.25, 0.06);
        me.playSound((me instanceof Shardmole ? ModSounds.SHARDMOLE_STEP : ModSounds.SCUTTER_STEP).get(), 1.0F, 0.75F);
    }

    private static void puff(Mob me, ParticleOptions what, double up, int n) {
        if (me.level() instanceof ServerLevel level) level.sendParticles(what, me.getX(), me.getY() + up, me.getZ(), n, 0.3, 0.12, 0.3, 0.02);
    }

    /** A spark on its rods, {@code part} of the way from its tail to its neck. */
    private static void spark(Mob me, double part) {
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(part - 0.5)).add(0, me.getBbHeight() + 0.25, 0);
        if (me.level() instanceof ServerLevel level) level.sendParticles(ModWeather.STORM_SPARK.get(), at.x, at.y, at.z, 2, 0.05, 0.08, 0.05, 0.01);
    }
}
