package io.github.rowena151.endoverhaul.alive.antic;

import static io.github.rowena151.endoverhaul.alive.antic.MountAntics.clear;
import static io.github.rowena151.endoverhaul.alive.antic.MountAntics.side;
import static io.github.rowena151.endoverhaul.alive.antic.MountAntics.splash;
import static io.github.rowena151.endoverhaul.alive.antic.MountAntics.thump;
import static io.github.rowena151.endoverhaul.alive.antic.MountAntics.turn;

import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What Vaulters, Void Drifters and Breath Grazers do with themselves ({@link Pastimes}); clips and their moments: scripts/models/mount_pastimes.py. */
final class MountPastimes {
    private MountPastimes() {}

    static void fill(Antics.Table t) {
        vaulter(t);
        grazer(t);
        drifter(t);
    }

    private static final Predicate<BlockState> TRUNK = s -> s.is(Blocks.CHORUS_PLANT), MOSS = s -> s.is(ModBloom.BREATH_MOSS.get());

    /** Bits of {@code of} thrown about {@code at}. */
    private static void bits(Mob me, BlockState of, Vec3 at, int n, double wide, double speed) {
        if (me.level() instanceof ServerLevel sl && !of.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, of), at.x, at.y, at.z, n, wide, wide * 0.5, wide, speed);
    }

    private static Vec3 ahead(Mob me, double by) {
        return Vec3.directionFromRotation(0, me.yBodyRot).scale(by);
    }

    /** Goes on turning to its place: a row that moves by itself begins before it is quite round. */
    private static void toward(Mob me, Spot.Place at) {
        Vec3 way = at.look().subtract(me.position());
        me.setYRot(Mth.approachDegrees(me.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 14));
        me.yBodyRot = me.yHeadRot = me.getYRot();
    }

    // ---- Vaulter ----

    /** RUN and HOPS in scripts/models/mount_pastimes.py: ticks. */
    private static final int RUN_FROM = 12, RUN_TO = 30, STOPPED = 36;
    private static final int[] HOPS = {10, 28, 49}, DOWN = {19, 37, 60};
    /** How far it gets in its run, and how far short of the brink its middle stops, grown. */
    private static final double RUN = 4.7, SHORT = 1.75;

    private static double size(Mob me) {
        return me.isBaby() ? 0.5 : 1;
    }

    private static void vaulter(Antics.Table t) {
        Predicate<Mob> room = m -> level(m, 1.9 * size(m));
        t.pastimes(ModVaulters.VAULTER.get(),
                new Pastime("edge_peek", 144, walk(MountPastimes::runUp)).weight(1.6).moving(MountPastimes::edge),
                new Pastime("hop_play", 104, Spot.here()).when(room).moving(MountPastimes::hops),
                new Pastime("dust_shake", 126, Spot.here()).when(room).act((me, at, n) -> {
                    BlockState dust = me.getBlockStateOn();
                    if (n == 6 || n == 14 || n == 22) bits(me, dust, me.position().add(ahead(me, 1.8 * size(me))), 5, 0.25, 0.05);
                    if (n == 34) thump(me, 0.5 * size(me), 0.5F, 1.1F); // over onto its back
                    if (n > 38 && n < 62 && n % 4 == 0) bits(me, dust, me.position().add(0, 0.15, 0).add(ahead(me, (me.getRandom().nextDouble() - 0.5) * 3 * size(me))), 7, 0.5 * size(me), 0.09);
                    if (n == 87) thump(me, 0.4 * size(me), 0.4F, 1.2F);
                    if (n > 96 && n < 114 && n % 3 == 0) bits(me, dust, me.position().add(0, 0.6 * size(me), 0).add(ahead(me, (105 - n) * 0.18 * size(me))), 7, 0.35, 0.12); // from the face to the tail
                }),
                new Pastime("trunk_rub", 136, walk(me -> Spot.or(Spot.beside(TRUNK, 9, 1, me.isBaby() ? 1.3 : 2.35), Spot.wall(8, me.isBaby() ? 1.05 : 2.1)).find(me))).act((me, at, n) -> {
                    BlockState bark = me.level().getBlockState(at.block());
                    Vec3 on = me.position().add(ahead(me, 1.95 * size(me))).add(0, 1.3 * size(me), 0);
                    if (n >= 22 && n <= 50 && n % 7 == 1) {
                        bits(me, bark, on, 5, 0.2, 0.03);
                        me.playSound(bark.getSoundType().getHitSound(), 0.35F, 0.6F);
                    }
                    if (n == 78) thump(me, 0.4 * size(me), 0.7F, 0.9F);
                    if (n > 100 && n < 114 && n % 4 == 0) bits(me, bark, on.add(0, -0.8 * size(me), 0), 4, 0.2, 0.03);
                    if (n == 102) me.playSound(bark.getSoundType().getHitSound(), 0.35F, 0.5F);
                }),
                new Pastime("tail_chase_play", 144, Spot.here()).when(room).act((me, at, n) -> {
                    if (n > 36 && n < 80 && n % 4 == 0) thump(me, 0.15 * size(me), 0, 1);
                    if (n > 36 && n < 80 && n % 5 == 0) me.playSound(ModSounds.VAULTER_STEP.get(), 0.4F, 1.3F);
                    if (n == 99) thump(me, 0.3 * size(me), 0.4F, 1.3F);
                }),
                new Pastime("moss_sneeze", 116, walk(me -> Spot.beside(MOSS, 9, 0, me.isBaby() ? 1.0 : 2.0).find(me))).weight(1.4).moving((me, at, n) -> {
                    if (n < 14) toward(me, at);
                    BlockState moss = me.level().getBlockState(at.block());
                    Vec3 nose = me.position().add(ahead(me, 2 * size(me))).add(0, 0.15, 0);
                    if (n == 12 || n == 20 || n == 27) bits(me, moss, nose, 3, 0.2, 0.02);
                    if (n != 66) {
                        if (n == 73) thump(me, 0.4 * size(me), 0.5F, 1.2F);
                        return;
                    }
                    bits(me, moss, nose, 16, 0.3, 0.16);
                    Vec3 back = ahead(me, -1).scale(0.17 * size(me));
                    boolean ok = clear(me, me.position().add(back.scale(9))) && clear(me, me.position().add(back.scale(16)));
                    me.setDeltaMovement(ok ? back.x : 0, 0.2, ok ? back.z : 0);
                    me.hasImpulse = true;
                }));
        t.movingClips(ModVaulters.VAULTER.get(), "wrestle_play", "wrestled_play", "hoop_play");
    }

    /** Level ground under all of it, {@code r} blocks out every way. */
    private static boolean level(Mob me, double r) {
        for (int i = 0; i < 8; i++) if (!clear(me, me.position().add(r * Math.cos(i * Math.PI / 4), 0, r * Math.sin(i * Math.PI / 4)))) return false;
        return true;
    }

    /** Where it sets off for a brink, with clear ground all the way there. */
    @Nullable
    private static Spot.Place runUp(Mob me) {
        double k = size(me);
        Spot.Place brink = Spot.edge(9, 3, 0.5).find(me);
        if (brink == null) return null;
        Vec3 way = brink.look().subtract(brink.stand()).multiply(1, 0, 1).normalize();
        for (double d = SHORT * k; d <= (SHORT + RUN) * k + 0.01; d += RUN * k / 5) if (!clear(me, brink.stand().subtract(way.scale(d)))) return null;
        return new Spot.Place(brink.stand().subtract(way.scale((SHORT + RUN) * k)), brink.stand().add(0, 0.2, 0), brink.block(), null);
    }

    private static void edge(Mob me, Spot.Place at, int n) {
        double k = size(me);
        Vec3 way = at.look().subtract(me.position()).multiply(1, 0, 1), dir = way.normalize();
        double left = way.length() - SHORT * k;
        if (n < STOPPED) turn(me, Mth.approachDegrees(me.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 10));
        if (n >= RUN_FROM && n < STOPPED && me.onGround()) {
            // whatever it has run, it stops in time
            double v = Math.min(0.26 * k * Math.min(1, (n - RUN_FROM + 1) / 4.0), Math.max(0, left * 0.42));
            if (!clear(me, me.position().add(dir.scale(v + 0.1)))) v = 0;
            me.setDeltaMovement(dir.x * v, me.getDeltaMovement().y, dir.z * v);
            if (n < RUN_TO && n % 4 == 0) thump(me, 0.15 * k, 0, 1);
            if (n < RUN_TO && n % 5 == 0) me.playSound(ModSounds.VAULTER_STEP.get(), 0.45F, 1.3F);
        }
        Vec3 brim = at.look().add(0, -0.1, 0);
        BlockState ground = me.getBlockStateOn();
        if (n == RUN_TO || n == RUN_TO + 2) bits(me, ground, me.position().add(dir.scale(k)).add(0, 0.1, 0), 12, 0.4, 0.12);
        if (n == 34 || n == 40 || n == 101) bits(me, ground, brim, n == 101 ? 8 : 5, 0.25, 0.04); // over it goes
        if (n == 101) me.playSound(ground.getSoundType().getBreakSound(), 0.4F, 1.2F);
        if (n >= 103 && n < 113 && me.onGround()) {
            double v = 0.13 * k * Math.min(1, (113 - n) / 4.0);
            if (clear(me, me.position().subtract(dir.scale(v + 0.3)))) me.setDeltaMovement(-dir.x * v, me.getDeltaMovement().y, -dir.z * v);
            if (n % 3 == 0) thump(me, 0.1 * k, 0, 1);
        }
    }

    /** To one side, to the other, and then as far as it goes; over nothing but clear ground, else on the spot. */
    private static void hops(Mob me, Spot.Place at, int n) {
        double k = size(me);
        for (int i = 0; i < HOPS.length; i++) {
            int up = HOPS[i], from = up - 9;
            float to = side(me) * (i == 0 ? 42 : i == 1 ? -76 : 48);
            if (n >= from && n < up) {
                turn(me, me.getYRot() + to / 9);
                ((Vaulter) me).showNubs(1 + (n - from) * (i == 2 ? 7 : 5) / 9);
            }
            if (n == up && me.onGround()) {
                double far = (i == 2 ? 0.2 : 0.13) * k;
                Vec3 v = Vec3.directionFromRotation(0, me.getYRot());
                boolean ok = clear(me, me.position().add(v.scale(far * 5))) && clear(me, me.position().add(v.scale(far * 11)));
                me.setDeltaMovement(ok ? v.x * far : 0, i == 2 ? 0.44 : 0.34, ok ? v.z * far : 0);
                me.hasImpulse = true;
                me.playSound(ModSounds.VAULTER_LEAP.get(), 0.4F, i == 2 ? 1.1F : 1.4F);
            }
            // it keeps its speed in the air
            if (n > up && n < DOWN[i] && !me.onGround()) me.setDeltaMovement(me.getDeltaMovement().multiply(1.09, 1, 1.09));
            if (n == DOWN[i]) thump(me, (i == 2 ? 0.7 : 0.3) * k, i == 2 ? 0.8F : 0.4F, i == 2 ? 0.9F : 1.3F);
        }
    }

    // ---- Breath Grazer ----

    private static void grazer(Antics.Table t) {
        t.pastimes(ModGrazers.BREATH_GRAZER.get(),
                new Pastime("trunk_scratch", 142, to(me -> against(me, 1.2, 0.95, 0))).weight(1.4).act((me, at, n) -> {
                    boolean rub = n > 26 && n < 52 && n % 6 == 0 || n > 62 && n < 86 && n % 5 == 0 || n == 102 || n == 114;
                    if (!rub || at.block() == null) return;
                    BlockState bark = me.level().getBlockState(at.block());
                    bits(me, bark, me.position().lerp(at.look(), 0.75).add(0, 0.3, 0), 5, 0.25, 0.02);
                    me.playSound(bark.getSoundType().getHitSound(), 0.3F, 0.7F);
                }),
                new Pastime("nod_bump", 150, to(me -> against(me, 1.35 + DOZED, 1.1 + DOZED, DOZED))).weight(1.2).moving(MountPastimes::bump),
                new Pastime("orb_play", 130, to(Spot.here())).when(m -> open(m, 0.6)).act((me, at, n) -> {
                    if (n == 68) me.playSound(ModSounds.BREATH_GRAZER_CALL.get(), 0.35F, 1.5F);
                }),
                new Pastime("wheel_sail", 144, to(MountPastimes::ring)).weight(1.4).moving((me, at, n) -> {
                    if (n < 10) return;
                    double k = Math.min(1, (n - 10) / 22.0) * Math.min(1, Math.max(0, (118 - n) / 14.0));
                    turn(me, me.getYRot() + (float) (360 / WHEEL_TICKS * k));
                    Vec3 v = Vec3.directionFromRotation(0, me.getYRot()).scale(WHEEL * 2 * Math.PI / WHEEL_TICKS * k);
                    ((BreathGrazer) me).fly(me.level().noBlockCollision(me, me.getBoundingBox().move(v.scale(5))) ? v : Vec3.ZERO);
                }),
                new Pastime("blow_taste", 128, to(MountPastimes::overGround)).weight(1.4).act((me, at, n) -> {
                    if (at.block() == null) return;
                    BlockState ground = me.level().getBlockState(at.block());
                    if (n == 35) ((BreathGrazer) me).breathe(16);
                    if (n >= 38 && n < 56 && n % 3 == 0) bits(me, ground, Vec3.atCenterOf(at.block()).add(0, 0.6, 0), 9, 0.45, 0.14);
                    if (n >= 48 && n < 100 && n % 6 == 0 && me.level() instanceof ServerLevel sl) // it hangs in the air before it a good while
                        sl.sendParticles(ModWeather.VOID_SPARK.get(), at.look().x, me.getY() + 0.8, at.look().z, 2, 0.6, 0.4, 0.6, 0.01);
                }),
                new Pastime("draft_sail", 160, to(MountPastimes::overDrop)).weight(1.3).moving((me, at, n) -> {
                    // up on it, off the side of it, and up again
                    double up = n < 14 ? 0 : n < 78 ? 0.018 : n < 94 ? -0.05 : n < 134 ? 0.02 : -0.012;
                    Vec3 right = Vec3.directionFromRotation(0, me.yBodyRot + 90).scale(0.02 * Math.sin(n * 0.13) - (n >= 78 && n < 92 ? 0.05 : n >= 96 && n < 112 ? -0.04 : 0));
                    ((BreathGrazer) me).fly(me.getDeltaMovement().scale(0.5).add(right.x * 0.5, up * 0.5, right.z * 0.5));
                }));
        t.movingClips(ModGrazers.BREATH_GRAZER.get(), "trunk_scratch", "orb_play", "blow_taste", "brow_rub"); // no foot to slide
    }

    /** How far it slides on, asleep, till there is something there; the radius of its wheel, and what one round takes. */
    private static final double DOZED = 1.3, WHEEL = 2.3;
    private static final int BUMP = 68;
    private static final float WHEEL_TICKS = 88;

    /** A Vaulter's: a place at hand, or a good way off. Between the two a path is over for one as long as it is before it is there, and it gives up. */
    private static Spot walk(Spot spot) {
        return me -> {
            for (int i = 0; i < 4; i++) {
                Spot.Place at = spot.find(me);
                if (at == null) return null;
                double far = at.stand().subtract(me.position()).horizontalDistance();
                if (far < 1.25 || far > 1.3 + me.getBbWidth()) return at;
            }
            return null;
        };
    }

    /** A Grazer's: the last bit of the way there it steers itself. */
    private static Spot to(Spot spot) {
        return me -> {
            Spot.Place at = spot.find(me);
            if (at != null) ((BreathGrazer) me).headFor(at.stand());
            return at;
        };
    }

    private static boolean fits(Mob me, Vec3 at) {
        return me.level().noBlockCollision(me, me.getBoundingBox().move(at.subtract(me.position())));
    }

    /** Air round it, {@code r} blocks every way. */
    private static boolean open(Mob me, double r) {
        return me.level().noBlockCollision(me, me.getBoundingBox().inflate(r, 0.2, r).move(0, 0.25, 0));
    }

    /** Up against a trunk, {@code off} blocks from its middle, or a wall two blocks high, {@code face} from it, at about the height it is at; {@code run} blocks of that are clear air. */
    @Nullable
    private static Spot.Place against(Mob me, double off, double face, double run) {
        Level level = me.level();
        RandomSource r = me.getRandom();
        for (int i = 0; i < 2 * Spot.TRIES; i++) {
            BlockPos p = me.blockPosition().offset(r.nextInt(13) - 6, r.nextInt(4) - 2, r.nextInt(13) - 6);
            if (!level.isLoaded(p)) continue;
            boolean trunk = TRUNK.test(level.getBlockState(p)) && TRUNK.test(level.getBlockState(p.above()));
            if (!trunk && !(level.getBlockState(p).isCollisionShapeFullBlock(level, p) && Spot.solid(level, p.above()))) continue;
            Vec3 mid = Vec3.atBottomCenterOf(p);
            for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
                Vec3 out = Vec3.atLowerCornerOf(d.getNormal()), stand = mid.add(out.scale(trunk ? off : 0.5 + face)).add(0, 0.15, 0);
                if (fits(me, stand) && (run == 0 || fits(me, stand.subtract(out.scale(run * 0.5))) && fits(me, stand.subtract(out.scale(run - 0.1))))) return new Spot.Place(stand, mid.add(0, 0.7, 0), p, null);
            }
        }
        return null;
    }

    /** Asleep it slides on till it is stopped, and off it again a little faster than it came. */
    private static void bump(Mob me, Spot.Place at, int n) {
        if (n < 14) toward(me, at);
        Vec3 way = at.look().subtract(me.position()).multiply(1, 0, 1).normalize();
        double v = 0;
        if (n >= 8 && n < BUMP) v = DOZED / 60 * (n < 16 ? (n - 8) / 4.0 : 1);
        else if (n >= BUMP && n < BUMP + 14) v = -0.05 * (BUMP + 14 - n) / 14;
        else if (n >= 118 && n < 140) v = -0.03;
        ((BreathGrazer) me).fly(way.scale(v));
        if (n != BUMP || at.block() == null) {
            if (n == 110) ((BreathGrazer) me).breathe(8); // it gives it a breath to be going on with
            return;
        }
        BlockState wall = me.level().getBlockState(at.block());
        bits(me, wall, me.position().add(way.scale(1.05)).add(0, 0.6, 0), 9, 0.25, 0.04);
        me.playSound(wall.getSoundType().getHitSound(), 0.7F, 0.6F);
        me.playSound(ModSounds.BREATH_GRAZER_CALL.get(), 0.4F, 1.4F);
    }

    /** Where there is room for the ring it flies, which goes off to its right: here, or a little way off and up. */
    @Nullable
    private static Spot.Place ring(Mob me) {
        RandomSource r = me.getRandom();
        for (int i = 0; i < 7; i++) {
            float yaw = i == 0 ? me.getYRot() : r.nextInt(360);
            Vec3 way = Vec3.directionFromRotation(0, yaw), at = i == 0 ? me.position() : me.position().add(way.scale(1.5 + r.nextDouble() * 2)).add(0, r.nextDouble() * 1.6, 0);
            if (round(me, at, yaw)) return new Spot.Place(at, at.add(way.scale(4)).add(0, me.getEyeHeight(), 0), null, null);
        }
        return null;
    }

    private static boolean round(Mob me, Vec3 at, float yaw) {
        Vec3 mid = at.add(Vec3.directionFromRotation(0, yaw + 90).scale(WHEEL));
        for (int i = 0; i < 8; i++) if (!fits(me, mid.add(WHEEL * Math.cos(i * Math.PI / 4), 0.1, WHEEL * Math.sin(i * Math.PI / 4)))) return false;
        return fits(me, at);
    }

    /** Low over moss, or over any ground at all if there is none. */
    @Nullable
    private static Spot.Place overGround(Mob me) {
        Level level = me.level();
        RandomSource r = me.getRandom();
        Spot.Place other = null;
        for (int i = 0; i < Spot.TRIES; i++) {
            BlockPos at = Spot.floor(level, me.blockPosition().offset(r.nextInt(13) - 6, -r.nextInt(3), r.nextInt(13) - 6), 3);
            if (at == null) continue;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            Vec3 out = Vec3.atLowerCornerOf(d.getNormal()), stand = Vec3.atBottomCenterOf(at).add(out.scale(1.6)).add(0, 0.75, 0);
            if (!fits(me, stand) || !fits(me, stand.add(out)) || !fits(me, stand.subtract(out))) continue; // it is longer than its box
            Spot.Place p = new Spot.Place(stand, Vec3.atBottomCenterOf(at), at.below(), null);
            if (MOSS.test(level.getBlockState(at.below()))) return p;
            other = p;
        }
        return other;
    }

    /** Out over a drop, a block from the brink, looking along it or away: where the air comes up. */
    @Nullable
    private static Spot.Place overDrop(Mob me) {
        Spot.Place brink = Spot.edge(7, 3, 0.5).find(me);
        if (brink == null) return null;
        Vec3 way = brink.look().subtract(brink.stand()).multiply(1, 0, 1).normalize(), stand = brink.stand().add(way.scale(1.5)).add(0, 0.6, 0);
        return fits(me, stand) && fits(me, stand.add(0, 1.2, 0)) ? new Spot.Place(stand, stand.add(way.yRot((me.getRandom().nextBoolean() ? 1 : -1) * 1.2F).scale(4)), null, null) : null;
    }

    // ---- Void Drifter ----

    private static void drifter(Antics.Table t) {
        Predicate<Mob> easy = m -> {
            VoidDrifter d = (VoidDrifter) m;
            return !Double.isNaN(d.tearsSurface()) && !d.leaping() && !d.isInLove() && !d.pod().still() && !d.pod().withFriend() && !d.pod().hurrying() && !d.pod().rising();
        };
        Predicate<Mob> atEase = easy.and(m -> !((VoidDrifter) m).turningBack());
        t.pastimes(ModDrifters.VOID_DRIFTER.get(),
                new Pastime("floe_sniff", 140, Spot.here()).when(easy.and(m -> ((VoidDrifter) m).atFloe())).weight(3).act((me, at, n) -> {
                    if (n == 40 || n == 75) {
                        splash(me, 0.3, 0.3);
                        me.playSound(ModSounds.VOID_DRIFTER_SPLASH.get(), 0.35F, 0.7F);
                    }
                    if (n > 40 && n < 56 && n % 5 == 0 || n == 80) splash(me, -0.7, 0.2); // the tail driving
                    if (n == 109) splash(me, 0.4, 0.7); // off it, and in
                    if (n == 136) ((VoidDrifter) me).leaveFloe();
                }),
                new Pastime("fin_splash", 106, Spot.here()).when(atEase).act((me, at, n) -> {
                    if (n == 1) ((VoidDrifter) me).lieStill(95);
                    if (n == 30 || n == 43) flat(me, 0.6);
                    if (n == 71) flat(me, 1.3);
                }),
                new Pastime("belly_float", 156, Spot.here()).when(atEase).act((me, at, n) -> {
                    if (n == 6) ((VoidDrifter) me).lieStill(120);
                    if (n == 26) splash(me, 0, 0.5);
                    if (n == 142) splash(me, 0, 0.8);
                }),
                new Pastime("lure_hide", 128, Spot.here()).when(atEase).act((me, at, n) -> {
                    if (n == 1) ((VoidDrifter) me).lieStill(112);
                    if (n == 24) splash(me, 0, 0.2);
                    if (n == 58 || n == 65) splash(me, -0.6, 0.05);
                    if (n == 88) splash(me, 0.3, 0.9);
                    if (n == 99) splash(me, 0, 1.1);
                }),
                new Pastime("spout_play", 112, Spot.here()).when(atEase).act((me, at, n) -> {
                    if (n == 14) ((VoidDrifter) me).lieStill(80);
                    if (n == 12) splash(me, 0.45, 0.25);
                    // out over one side, over the other; and the rest of it as far as it goes
                    if (n >= 35 && n < 55) spout(me, n < 45 ? -34 : 34, 0.12, 5);
                    if (n >= 73 && n < 80) spout(me, 0, 0.55, 9);
                    if (n == 73) me.playSound(ModSounds.VOID_DRIFTER_SPLASH.get(), 0.4F, 1.7F);
                }),
                new Pastime("spin_play", 104, Spot.here()).when(atEase).act((me, at, n) -> {
                    if (n > 10 && n < 60 && n % 7 == 0) splash(me, 0, 0.35);
                    if (n == 60) splash(me, 0, 0.6);
                }));
        t.movingClips(ModDrifters.VOID_DRIFTER.get(), "floe_sniff", "fin_splash", "belly_float", "lure_hide", "spout_play", "spin_play", "wheel_play", "nip_play", "nip_flick"); // it is never quite still
    }

    /** All the fins of its right side down on the tears at once. */
    private static void flat(Mob me, double power) {
        splash(me, 0, power * 0.4);
        if (!(me.level() instanceof ServerLevel sl)) return;
        double w = me.getBbWidth(), surface = ((VoidDrifter) me).tearsSurface();
        Vec3 side = Vec3.directionFromRotation(0, me.yBodyRot + 90).scale(w * 0.3);
        for (int i = -1; i <= 1; i++) {
            Vec3 at = me.position().add(side).add(ahead(me, i * w * 0.22));
            sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x, surface + 0.1, at.z, (int) (18 * power), w * 0.07, 0.1, w * 0.07, 0.2);
        }
        sl.playSound(null, me.blockPosition(), ModSounds.VOID_DRIFTER_SPLASH.get(), me.getSoundSource(), (float) Math.min(1, 0.7 * power), 1.3F);
    }

    /** Tears out of its mouth, {@code yaw} degrees off its nose. */
    private static void spout(Mob me, float yaw, double speed, int n) {
        if (!(me.level() instanceof ServerLevel sl)) return;
        double w = me.getBbWidth();
        Vec3 way = Vec3.directionFromRotation(-22, me.yBodyRot + yaw);
        Vec3 at = me.position().add(ahead(me, 0.2 * w)).add(way.scale(0.2 * w)).add(0, 0.16 * w, 0);
        for (int i = 0; i < n; i++) { // a count of 0: this way, this fast
            Vec3 v = way.scale(speed * (0.7 + 0.5 * me.getRandom().nextDouble())).add((me.getRandom().nextDouble() - 0.5) * 0.05, 0, (me.getRandom().nextDouble() - 0.5) * 0.05);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, 0, v.x, v.y, v.z, 1);
        }
    }
}
