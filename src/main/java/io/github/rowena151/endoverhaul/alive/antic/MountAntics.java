package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Vaulters, Breath Grazers and Void Drifters: what each does about a player ({@link Antics}). */
final class MountAntics {
    private MountAntics() {}

    static void fill(Antics.Table t) {
        vaulter(t);
        grazer(t);
        drifter(t);
    }

    private static boolean holds(Player p, Predicate<ItemStack> what) {
        return what.test(p.getMainHandItem()) || what.test(p.getOffhandItem());
    }

    // ---- Vaulter ----

    /** Where {@code dash_play} stops running and rears (scripts/models/mount_antics.py DASH), and how it runs: once round. */
    private static final int DASH = 60, TURN_OUT = 5, ROUND = 48;
    private static final double DASH_SPEED = 0.24;

    private static void vaulter(Antics.Table t) {
        BiPredicate<Mob, Player> grown = (m, p) -> !m.isBaby(), calf = (m, p) -> m.isBaby(), wild = (m, p) -> !((Vaulter) m).isTame(), own = (m, p) -> ((Vaulter) m).isOwnedBy(p);
        t.of(ModVaulters.VAULTER.get(),
                new Antic("tower_notice", Antic.Cue.SEEN, 16, 64).when(grown.and(wild)),
                new Antic("arch_glad", Antic.Cue.SEEN, 16, 58).when(grown.and(own)).act((me, p, n) -> {
                    // its nubs run alight with each hoop, as they do before a leap
                    if (n >= 1 && n <= 11) ((Vaulter) me).showNubs(1 + n * 6 / 11);
                    if (n >= 16 && n <= 23) ((Vaulter) me).showNubs(n - 16);
                    if (n == 12 || n == 24) thump(me, 0.25, 0.4F, 1.3F);
                }),
                new Antic("dash_play", Antic.Cue.SEEN, 12, 80).when(calf.and((m, p) -> roomToRun(m))).moving(MountAntics::dash),
                // nearer than this it runs from a stare
                new Antic("hide_peek", Antic.Cue.STARED, 20, 74).when(wild.and((m, p) -> m.distanceTo(p) > 10.5)),
                new Antic("ripple_greet", Antic.Cue.BOW, 10, 58).when(grown).act((me, p, n) -> {
                    if (n == 29) me.playSound(ModSounds.VAULTER_STEP.get(), 0.7F, 0.7F);
                }),
                new Antic("topple_play", Antic.Cue.BOW, 10, 56).when(calf).act((me, p, n) -> {
                    if (n == 20) thump(me, 0.4, 0.4F, 1.5F); // on its back
                }),
                new Antic("reach_taste", Antic.Cue.TREAT, 7, 72).when((m, p) -> holds(p, ((Vaulter) m)::isFood)),
                new Antic("spring_play", Antic.Cue.JUMP, 8, 48).when(grown).moving((me, p, n) -> {
                    if (n >= 3 && n < 14) ((Vaulter) me).showNubs(n / 2);
                    if (n == 14 && me.onGround()) {
                        Vec3 v = me.getDeltaMovement();
                        me.setDeltaMovement(v.x, 0.44, v.z);
                        me.hasImpulse = true;
                        me.playSound(ModSounds.VAULTER_LEAP.get(), 0.5F, 1.3F);
                        thump(me, 0.3, 0, 1);
                    }
                    if (n == 26) thump(me, 0.6, 0.8F, 1.0F);
                }),
                new Antic("after_wonder", Antic.Cue.LEFT, 24, 72).when(own.or(calf)));
        t.movingClips(ModVaulters.VAULTER.get(), "gauge_up", "pounce_play", "startle_up");
        t.clips(ModVaulters.VAULTER.get(), "proud_shake", "hole_sniff");
        t.movingClips(ModTearPond.TEAR_CUBE.get(), "dodge_perk", "loom_display");
        t.clips(ModPrey.SHARDMOLE.get(), "behind_peek");
    }

    /** It comes down: dust out from under it, and the sound of its landing. */
    private static void thump(Mob me, double power, float loud, float pitch) {
        if (me.level() instanceof ServerLevel sl) {
            if (power >= 0.5) Stir.blow(sl, me.position(), 1.2, power);
            var under = me.getBlockStateOn();
            if (!under.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), me.getX(), me.getY() + 0.1, me.getZ(), (int) (30 * power), me.getBbWidth() * 0.4, 0.05, me.getBbWidth() * 0.4, 0.1);
        }
        if (loud > 0) me.playSound(ModSounds.VAULTER_LAND.get(), loud, pitch);
    }

    private static float side(Mob me) {
        return me.getId() % 2 == 0 ? 1 : -1;
    }

    /** Off to one side, once round in a ring that comes no nearer to the player than it stood, and up short facing them. */
    private static void dash(Mob me, Player p, int n) {
        if (n == 0) return;
        if (n > DASH - 6) {
            float to = (float) (Mth.atan2(p.getZ() - me.getZ(), p.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
            turn(me, Mth.approachDegrees(me.getYRot(), to, 18));
            if (n == DASH + 3) thump(me, 0.35, 0.3F, 1.5F);
            if (n > DASH - 2) return;
        } else if (n <= TURN_OUT) turn(me, me.getYRot() + side(me) * 90F / TURN_OUT);
        else turn(me, me.getYRot() + side(me) * 360F / ROUND);
        Vec3 way = Vec3.directionFromRotation(0, me.getYRot());
        if (!me.onGround() || !clear(me, me.position().add(way.scale(0.9)))) return;
        double v = DASH_SPEED * Math.min(1, n / 6.0) * Math.min(1, (DASH - n) / 5.0);
        me.setDeltaMovement(way.x * v, me.getDeltaMovement().y, way.z * v);
        if (n % 4 == 0) thump(me, 0.12, 0, 1);
        if (n % 5 == 0) me.playSound(ModSounds.VAULTER_STEP.get(), 0.4F, 1.4F);
    }

    private static void turn(Mob me, float yaw) {
        me.setYRot(yaw);
        me.yBodyRot = me.yHeadRot = yaw;
    }

    /** Whether the ring {@link #dash} runs is all level floor. */
    private static boolean roomToRun(Mob me) {
        double r = DASH_SPEED * ROUND / (Math.PI * 2);
        Vec3 back = Vec3.directionFromRotation(0, me.getYRot() + side(me) * 180).scale(r), mid = me.position().add(back);
        for (int i = 0; i < 8; i++) if (!clear(me, mid.add(r * Math.cos(i * Math.PI / 4), 0, r * Math.sin(i * Math.PI / 4)))) return false;
        return true;
    }

    private static boolean clear(Mob me, Vec3 at) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.1, at.z);
        return me.level().getBlockState(under).isFaceSturdy(me.level(), under, Direction.UP) && me.level().noBlockCollision(me, me.getBoundingBox().move(at.subtract(me.position())).move(0, 0.05, 0));
    }

    // ---- Breath Grazer ----

    private static void grazer(Antics.Table t) {
        BiPredicate<Mob, Player> friend = (m, p) -> ((BreathGrazer) m).knows(p), stranger = friend.negate();
        t.of(ModGrazers.BREATH_GRAZER.get(),
                new Antic("sail_display", Antic.Cue.SEEN, 18, 72).when(stranger).act((me, p, n) -> {
                    if (n == 14) me.playSound(ModSounds.BREATH_GRAZER_CALL.get(), 0.7F, 0.9F);
                }),
                new Antic("loop_play", Antic.Cue.SEEN, 18, 52).when(friend.and((m, p) -> m.level().noBlockCollision(m, m.getBoundingBox().inflate(0.4, 0, 0.4).expandTowards(0, 1.2, 0)))),
                new Antic("guard_ruffle", Antic.Cue.NEAR, 6, 66).when(stranger),
                new Antic("bow_gust", Antic.Cue.BOW, 10, 72).act((me, p, n) -> {
                    if (n == 31) ((BreathGrazer) me).breathe(22);
                }),
                new Antic("gape_taste", Antic.Cue.TREAT, 16, 66).when((m, p) -> holds(p, ((BreathGrazer) m)::isFood)),
                new Antic("roll_wonder", Antic.Cue.STARED, 14, 76),
                new Antic("bank_sail", Antic.Cue.FLYBY, 30, 52));
        t.movingClips(ModGrazers.BREATH_GRAZER.get(), "sail_display", "loop_play", "guard_ruffle", "bow_gust", "gape_taste", "roll_wonder", "bank_sail", // it hangs in the air: no foot to slide
                "duck_notice", "huff_ruffle", "hand_glad");
    }

    // ---- Void Drifter ----

    private static void drifter(Antics.Table t) {
        BiPredicate<Mob, Player> easy = (m, p) -> {
            VoidDrifter d = (VoidDrifter) m;
            return !Double.isNaN(d.tearsSurface()) && !d.leaping() && !d.isInLove() && !d.pod().still() && !d.pod().withFriend() && !d.pod().hurrying();
        };
        t.of(ModDrifters.VOID_DRIFTER.get(),
                new Antic("flank_notice", Antic.Cue.SEEN, 26, 66).when(easy.and(MountAntics::onRight)).act(MountAntics::flop),
                new Antic("flank_left_notice", Antic.Cue.SEEN, 26, 66).when(easy.and((m, p) -> !onRight(m, p))).act(MountAntics::flop),
                new Antic("fluke_greet", Antic.Cue.BOW, 20, 64).when(easy).act((me, p, n) -> {
                    if (n == 32 || n == 44) splash(me, -0.75, n == 32 ? 0.8 : 1);
                }),
                new Antic("spyhop_peek", Antic.Cue.STARED, 24, 76).when(easy).act((me, p, n) -> {
                    if (n == 8) splash(me, 0.2, 0.35);
                    if (n == 66) splash(me, 0, 0.6);
                }),
                new Antic("gape_beg", Antic.Cue.TREAT, 14, 54).when(easy.and((m, p) -> holds(p, ((VoidDrifter) m)::isFood))).act((me, p, n) -> {
                    if (n == 12 || n == 22 || n == 31) me.playSound(ModSounds.VOID_DRIFTER_EAT.get(), 0.6F, 0.8F);
                }),
                new Antic("gather_play", Antic.Cue.JUMP, 18, 38).when(easy).act((me, p, n) -> {
                    if (n == 26) ((VoidDrifter) me).breach();
                }),
                new Antic("race_sail", Antic.Cue.FLYBY, 48, 54).when(easy).act((me, p, n) -> {
                    Vec3 way = p.getKnownMovement();
                    if (n % 10 == 0 && way.horizontalDistanceSqr() > 0.01) ((VoidDrifter) me).swimTo((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 14);
                    if (n >= 10 && n < 46 && n % 5 == 0) splash(me, -0.8, 0.15);
                }));
        t.afloat(ModDrifters.VOID_DRIFTER.get());
        // it is never quite still
        t.movingClips(ModDrifters.VOID_DRIFTER.get(), "flank_notice", "flank_left_notice", "fluke_greet", "spyhop_peek", "gape_beg", "gather_play", "race_sail");
    }

    /** The side it must roll up to have an eye on them. */
    private static boolean onRight(Mob me, Player p) {
        return Vec3.directionFromRotation(0, me.yBodyRot + 90).dot(p.position().subtract(me.position())) > 0;
    }

    /** Off its side again and flat. */
    private static void flop(Mob me, Player p, int n) {
        if (n == 49) splash(me, 0, 1);
    }

    /** The tears thrown up at {@code along} body widths ahead of its middle. */
    private static void splash(Mob me, double along, double power) {
        if (!(me.level() instanceof ServerLevel sl)) return;
        double w = me.getBbWidth(), surface = ((VoidDrifter) me).tearsSurface(), y = Double.isNaN(surface) ? me.getY() + 0.3 : surface + 0.1;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(along * w));
        sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x, y, at.z, (int) (50 * power), w * 0.3, 0.1, w * 0.3, 0.18);
        if (power > 0.3) sl.playSound(null, at.x, y, at.z, ModSounds.VOID_DRIFTER_SPLASH.get(), me.getSoundSource(), (float) (0.9 * power), 1.1F);
    }
}
