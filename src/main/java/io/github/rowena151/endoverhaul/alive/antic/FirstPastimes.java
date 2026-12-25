package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * What the First, the Hollow, the Peeled, the Threshold Keeper and the Onlookers do with themselves ({@link Pastimes}).
 * Clips: {@code scripts/models/first_pastimes.py}. What two of them do together: {@code alive/FirstMeetings}.
 */
final class FirstPastimes {
    private FirstPastimes() {}

    static void fill(Antics.Table t) {
        first(t);
        hollow(t);
        peeled(t);
        keeper(t);
        onlooker(t);
    }

    // ---- the First: each at its own work, and what they all do

    private static void first(Antics.Table t) {
        var type = ModFirst.THE_FIRST.get();
        t.pastimes(type,
                new Pastime("vessel_pour", 134, Spot.here()).weight(2).when(is(FirstRole.WELLKEEPER)).act((me, at, n) -> {
                    if (n == 38) FirstAntics.say(me, ModSounds.THE_FIRST_AMBIENT, 0.4F, 1.3F);
                    if (n >= 86 && n < 96 && n % 3 == 0) FirstAntics.puff(me, ModWeather.VOID_SPARK.get(), 0.8, 2.2 - (n - 86) * 0.2, 2, 0.04, 0); // the drop
                }),
                new Pastime("crack_press", 148, tall(Spot.wall(7, 1.05), 3)).weight(2).when(is(FirstRole.MENDER)).act((me, at, n) -> {
                    if (n > 24 && n < 44 && n % 4 == 0) bits(me, at, 0.9, 2.6 - (n - 24) * 0.05, 2);
                    if (n == 66 || n == 116) bits(me, at, 0.9, 2.1, 8);
                    if (n > 66 && n < 90 && n % 6 == 0) FirstAntics.puff(me, ModWeather.VOID_SPARK.get(), 0.95, 2.1, 1, 0.15, 0.01);
                }),
                new Pastime("chorus_try", 134, Spot.beside(s -> s.is(Blocks.CHORUS_PLANT), 7, 2, 0.95)).weight(3).when(is(FirstRole.GATHERER)).act((me, at, n) -> {
                    if (n == 66 || n == 77) puff(me, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHORUS_PLANT.defaultBlockState()), at.look().x, me.getY() + 3.2, at.look().z, 8, 0.3);
                }),
                new Pastime("bearing", 130, Spot.or(Spot.edge(7, 3, 0), Spot.high(6), Spot.here())).weight(2).when(is(FirstRole.WAYFINDER)),
                new Pastime("dust_pour", 160, Spot.here()).weight(2).when(is(FirstRole.MOURNER)).act((me, at, n) -> {
                    if (n == 32) FirstAntics.ground(me, 0.9, 0.1, 6, 0.05);
                    if (n > 46 && n < 86 && n % 2 == 0) FirstAntics.ground(me, 0.9, 1.1, 1, 0);
                }),
                new Pastime("ground_mark", 154, Spot.here()).weight(2).when(is(FirstRole.ELDER)).act((me, at, n) -> {
                    if (n > 32 && n < 78 && n % 4 == 0) FirstAntics.ground(me, 1.1, 0.05, 2, 0.03);
                    if (n == 122) FirstAntics.ground(me, 0.9, 0.05, 10, 0.05);
                }),
                new Pastime("brink_foot", 136, Spot.edge(7, 3, 0.2)).act((me, at, n) -> {
                    if (n == 68) FirstAntics.ground(me, 0.3, 0, 5, 0.02);
                }),
                new Pastime("rock_listen", 136, tall(Spot.wall(7, 1.0), 3)).when(m -> FirstAntics.role(m) != FirstRole.MENDER).act((me, at, n) -> {
                    if (n == 79 || n == 84) me.level().playSound(null, me.getX(), me.getEyeY(), me.getZ(), ModSounds.THRESHOLD_KEEPER_KNOCK.get(), me.getSoundSource(), 0.15F, 1.7F);
                }),
                new Pastime("robe_dust", 116, Spot.here()).weight(0.6).act((me, at, n) -> {
                    if (n == 46) FirstAntics.puff(me, ParticleTypes.ASH, 0.5, 1.7, 6, 0.08, 0);
                }));
        t.clips(type, "kin_robe", "kin_robed", "hand_give", "hand_take", "mark_show", "mark_look");
    }

    private static Predicate<Mob> is(FirstRole role) {
        return m -> FirstAntics.role(m) == role;
    }

    // ---- the Hollow: the motions of its old work, with nothing in its hands

    private static void hollow(Antics.Table t) {
        var type = ModHollow.HOLLOW.get();
        Predicate<Mob> whole = m -> m instanceof Hollow h && h.fade() < 0.45F;
        t.pastimes(type,
                stay("tend_gone", 150, low()).when(whole),
                stay("lay_stone", 138, low()).when(whole),
                stay("flake_chase", 142, Spot.here()).when(whole),
                stay("ground_feel", 134, low()).when(whole),
                stay("wall_press", 132, tall(Spot.wall(5, 1.7), 3)).when(whole));
        t.clips(type, "eye_ask");
    }

    /** Down on the ground under it. */
    private static Spot low() {
        return me -> {
            BlockPos at = Spot.floor(me.level(), me.blockPosition(), 3);
            if (at == null) return null;
            Vec3 stand = new Vec3(me.getX(), at.getY(), me.getZ());
            return new Spot.Place(stand, stand.add(Vec3.directionFromRotation(0, me.yBodyRot).scale(3)), null, null);
        };
    }

    // ---- the Peeled: an Enderman or a First, whichever comes back to it

    private static void peeled(Antics.Table t) {
        var type = ModPeeled.PEELED.get();
        t.pastimes(type,
                new Pastime("brink_step", 118, Spot.edge(7, 3, 0.2)).act((me, at, n) -> {
                    if (n == 29) FirstAntics.say(me, ModSounds.PEELED_AMBIENT, 0.8F, 1.35F);
                    if (n == 34) FirstAntics.ground(me, 0.3, 0, 8, 0.03);
                }),
                new Pastime("heave_block", 148, Spot.here()).act((me, at, n) -> {
                    if (n == 38 || n == 106) FirstAntics.ground(me, 1.3, 0.1, 10, 0.08);
                    if (n > 90 && n < 106 && n % 4 == 0) FirstAntics.ground(me, 1.3, 0.1, 2, 0.02);
                    if (n == 26 || n == 90) FirstAntics.say(me, ModSounds.PEELED_STRETCH, 0.6F, 0.8F);
                }),
                new Pastime("back_rub", 116, turned(Spot.wall(7, 0.4))).act((me, at, n) -> {
                    if (n > 18 && n < 80 && n % 14 == 5) FirstAntics.puff(me, ParticleTypes.ASH, -0.35, 1.9, 4, 0.15, 0);
                    if (n == 20 || n == 62) FirstAntics.say(me, ModSounds.PEELED_AMBIENT, 0.5F, 0.7F);
                }),
                new Pastime("pool_burn", 132, Spot.beside(s -> !s.getFluidState().isEmpty(), 8, 0, 1.25)).weight(2).act((me, at, n) -> {
                    if (n != 52) return;
                    FirstAntics.say(me, ModSounds.PEELED_AMBIENT, 0.9F, 1.4F);
                    puff(me, ParticleTypes.SPLASH, at.look().x, me.getY(), at.look().z, 6, 0.1);
                }),
                new Pastime("halo_feel", 140, Spot.here()).act((me, at, n) -> {
                    if (n == 98) FirstAntics.say(me, ModSounds.PEELED_AMBIENT, 0.6F, 0.7F);
                }));
        t.clips(type, "echo_lead", "echo_follow");

        t.pastimes(ModVariants.HUSHED_PEELED.get(),
                new Pastime("edge_feel", 128, Spot.edge(7, 3, 0.2)).act((me, at, n) -> {
                    if (n == 50) FirstAntics.ground(me, 0.6, -0.4, 5, 0.02);
                }),
                new Pastime("wall_read", 134, tall(Spot.wall(7, 1.4), 3)).act((me, at, n) -> {
                    if (n == 78) FirstAntics.say(me, ModSounds.HUSHED_PEELED_AMBIENT, 0.5F, 0.8F);
                }),
                new Pastime("sculk_listen", 144, sculk()).weight(2).act((me, at, n) -> {
                    if (n == 40 || n == 58 || n == 76 || n == 94) me.level().playSound(null, me.getX(), me.getY(), me.getZ(), ModSounds.HEARTVEIN_PULSE.get(), me.getSoundSource(), 0.25F, 0.7F);
                }),
                new Pastime("face_feel", 124, Spot.here()));
    }

    /** With its back to what {@code spot} faces. */
    private static Spot turned(Spot spot) {
        return me -> spot.find(me) instanceof Spot.Place p ? new Spot.Place(p.stand(), p.stand().add(p.stand().subtract(p.look()).multiply(1, 0, 1).normalize().scale(3)).add(0, me.getEyeHeight(), 0), p.block(), null) : null;
    }

    /** On sculk, or by it where there is any near. */
    private static Spot sculk() {
        return me -> {
            var r = me.getRandom();
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos at = Spot.floor(me.level(), me.blockPosition().offset(r.nextInt(13) - 6, 0, r.nextInt(13) - 6), 1);
                if (at == null || !me.level().getBlockState(at.below()).is(Blocks.SCULK)) continue;
                Vec3 on = Vec3.atBottomCenterOf(at);
                if (!me.level().noCollision(me, me.getDimensions(me.getPose()).makeBoundingBox(on).deflate(1.0E-3))) continue;
                Vec3 way = on.subtract(me.position()).multiply(1, 0, 1);
                return new Spot.Place(on, on.add(way.lengthSqr() < 0.1 ? Vec3.directionFromRotation(0, me.yBodyRot).scale(2) : way.normalize().scale(2)), at, null);
            }
            return null;
        };
    }

    // ---- the Threshold Keeper, awake with nobody to fight: it minds its door

    private static void keeper(Antics.Table t) {
        var type = ModEntities.THRESHOLD_KEEPER.get();
        t.pastimes(type,
                new Pastime("door_try", 144, tall(Spot.wall(8, 1.68), 3)).weight(2).act((me, at, n) -> {
                    if (n == 26 || n == 34) FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_CRACK, 0.3F, 0.6F);
                    if (n == 42) bits(me, at, 1.6, 1.4, 6);
                    if (n == 68 || n == 75) {
                        FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 0.8F, 0.9F);
                        bits(me, at, 1.6, 1.6, 4);
                    }
                }),
                new Pastime("stone_swing", 140, Spot.here()).act((me, at, n) -> {
                    if (n == 68) FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 0.4F, 1.2F);
                }),
                new Pastime("sweep_sill", 140, Spot.here()).act((me, at, n) -> {
                    if (n > 29 && n < 42 && n % 3 == 0 || n > 58 && n < 70 && n % 3 == 0) FirstAntics.ground(me, 0.8, 0.05, 3, 0.05);
                    if (n != 91) return;
                    FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_STEP, 1, 0.8F);
                    FirstAntics.ground(me, 0.6, 0.05, 14, 0.08);
                }),
                new Pastime("brink_plumb", 148, Spot.edge(8, 3, 0.05)).weight(2).act((me, at, n) -> {
                    if (n == 33 || n == 44 || n == 56 || n == 92 || n == 102 || n == 112) FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_CRACK, 0.2F, 1.4F);
                }),
                new Pastime("crew_squabble", 124, Spot.here()).act((me, at, n) -> {
                    if (n == 8 || n == 13 || n == 19 || n == 24 || n == 31) FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 0.35F, 1.1F);
                    if (n == 53) FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_KNOCK, 0.9F, 0.7F);
                    if (n == 79 || n == 92 || n == 106) FirstAntics.say(me, ModSounds.THRESHOLD_KEEPER_CRACK, 0.25F, 0.9F);
                }));
        t.clips(type, "kin_visor");
    }

    // ---- the Onlooker: it looks

    private static void onlooker(Antics.Table t) {
        var type = ModOnlookers.ONLOOKER.get();
        Predicate<Mob> free = m -> m instanceof Onlooker o && o.atLeisure(), wild = free.and(m -> ((Onlooker) m).skyHome() == null);
        t.pastimes(type,
                new Pastime("study_small", WAY + 130, small()).weight(3).when(wild).moving((me, at, n) -> {
                    Vec3 it = at.other() == null ? at.look() : at.other().getBoundingBox().getCenter(); // it goes on with it
                    Vec3 off = me.position().subtract(it).multiply(1, 0, 1);
                    off = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
                    if (visit(me, "study_small", 128, it, it.add(off.scale(2.3)).add(0, 0.35, 0), n) == 40) FirstAntics.say(me, ModOnlookers.AMBIENT, 0.4F, 1.25F);
                }),
                new Pastime("study_round", WAY + 150, thing()).weight(2).when(wild).moving((me, at, n) -> {
                    Vec3 off = at.stand().subtract(at.look());
                    int m = me instanceof Onlooker o ? o.studied() : 0;
                    double a = Math.atan2(off.z, off.x) + Math.PI * 2 * smooth((m - 14) / 118.0), r = Math.hypot(off.x, off.z);
                    visit(me, "study_round", 148, at.look(), at.look().add(Math.cos(a) * r, off.y, Math.sin(a) * r), n);
                }),
                new Pastime("mirror_eye", WAY + 136, pool()).weight(3).when(wild).moving((me, at, n) -> {
                    if (visit(me, "mirror_eye", 134, at.look(), at.stand(), n) == 100) FirstAntics.say(me, ModOnlookers.AMBIENT, 0.5F, 1.2F);
                }),
                new Pastime("thread_chase", 130, Spot.here()).when(free),
                new Pastime("grit_rub", 120, Spot.here()).weight(0.7).when(free));
        t.clips(type, "eye_follow", "match_lead", "match_answer");
    }

    /** Somebody small, near enough under it. */
    private static Spot small() {
        return me -> {
            LivingEntity best = null;
            for (LivingEntity e : me.level().getEntitiesOfClass(LivingEntity.class, me.getBoundingBox().inflate(12, 16, 12),
                    e -> e.isAlive() && !(e instanceof Player) && !(e instanceof Onlooker) && !e.isInvisible() && e.getBbHeight() < 1.3 && e.getBbWidth() < 1.5))
                if (best == null || e.distanceToSqr(me) < best.distanceToSqr(me)) best = e;
            return best == null || !me.hasLineOfSight(best) ? null : new Spot.Place(best.position(), best.getBoundingBox().getCenter(), null, best);
        };
    }

    /** Something on the ground under it that is not ground: a plant, a crystal, a lamp. */
    private static Spot thing() {
        return top(Heightmap.Types.WORLD_SURFACE, 9, (level, at, s) -> s.getFluidState().isEmpty() && (!s.isCollisionShapeFullBlock(level, at) || s.getLightEmission(level, at) > 0) && !(s.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock), 2.6, -0.3);
    }

    private static Spot pool() {
        return top(Heightmap.Types.MOTION_BLOCKING, 9, (level, at, s) -> !s.getFluidState().isEmpty(), 0.9, 0.6);
    }

    private interface Worth {
        boolean is(Level level, BlockPos at, BlockState s);
    }

    /** The first of a few looks down that falls on what is {@code worth} one; {@code off} blocks beside its middle and {@code up} over it. */
    private static Spot top(Heightmap.Types map, int reach, Worth worth, double off, double up) {
        return me -> {
            Level level = me.level();
            var r = me.getRandom();
            for (int i = 0; i < 2 * Spot.TRIES; i++) {
                int x = me.getBlockX() + r.nextInt(2 * reach + 1) - reach, z = me.getBlockZ() + r.nextInt(2 * reach + 1) - reach;
                if (!level.isLoaded(new BlockPos(x, me.getBlockY(), z))) continue;
                BlockPos at = new BlockPos(x, level.getHeight(map, x, z) - 1, z);
                if (at.getY() > me.getY() + 2 || at.getY() < me.getY() - 22 || !worth.is(level, at, level.getBlockState(at))) continue;
                Vec3 mid = Vec3.atCenterOf(at), way = me.position().subtract(mid).multiply(1, 0, 1);
                way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
                return new Spot.Place(mid.add(way.scale(off)).add(0, up, 0), mid, at, null);
            }
            return null;
        };
    }

    // ---- what they share

    /** The longest one that floats is on its way to a place, ticks. */
    static final int WAY = 90;

    /**
     * For one that floats, whose clip would begin before it is there: goes to {@code from} and looks at {@code at}, and begins
     * {@code clip} once there. Returns the ticks since then, 0 on the way. {@code t}: the act's own count.
     */
    static int visit(Mob me, String clip, int ticks, Vec3 at, Vec3 from, int t) {
        if (t == 0) ((GeoEntity) me).stopTriggeredAnim(Anims.MOOD, clip);
        boolean now = t >= WAY;
        int n = me instanceof Onlooker o ? o.regard(at, from, now) : me instanceof Hollow h ? h.work(at, from, now) : 0;
        if (n == 1) Antics.play(me, clip, ticks);
        return n;
    }

    /** The Hollow's: it goes to the place by itself, and keeps there. */
    private static Pastime stay(String clip, int ticks, Spot spot) {
        return new Pastime(clip, WAY + ticks, spot).moving((me, at, n) -> {
            int m = visit(me, clip, ticks, at.look(), at.stand(), n);
            switch (clip) {
                case "flake_chase" -> {
                    if (m == 104) FirstAntics.puff(me, ParticleTypes.ASH, 0.3, 2.2, 6, 0.1, 0.01);
                }
                case "ground_feel" -> {
                    if (m == 30) FirstAntics.ground(me, 0, 0.05, 4, 0.02);
                    if (m == 94) FirstAntics.puff(me, ParticleTypes.ASH, 0, 0.6, 20, 0.3, 0.01);
                }
                case "wall_press" -> {
                    if (m == 82) FirstAntics.puff(me, ParticleTypes.ASH, 1.4, 2.9, 8, 0.1, 0.01);
                }
                case "tend_gone" -> {
                    if (m == 106) FirstAntics.say(me, ModSounds.HOLLOW_AMBIENT, 0.6F, 0.8F);
                }
                case "lay_stone" -> {
                    if (m == 108) FirstAntics.say(me, ModSounds.HOLLOW_AMBIENT, 0.6F, 0.9F);
                }
                default -> {}
            }
        });
    }

    /** A wall that goes on {@code up} blocks high: whoever leans to it is tall. */
    private static Spot tall(Spot wall, int up) {
        return me -> {
            for (int i = 0; i < 4; i++) {
                if (!(wall.find(me) instanceof Spot.Place p) || p.block() == null) return null;
                boolean all = true;
                for (int y = 2; y < up; y++) all &= Spot.solid(me.level(), p.block().above(y));
                if (all) return p;
            }
            return null;
        };
    }

    private static double smooth(double u) {
        u = Math.clamp(u, 0, 1);
        return u * u * (3 - 2 * u);
    }

    /** Bits of the rock it is at. */
    private static void bits(Mob me, Spot.Place at, double ahead, double up, int n) {
        if (at.block() != null) FirstAntics.puff(me, new BlockParticleOption(ParticleTypes.BLOCK, me.level().getBlockState(at.block())), ahead, up, n, 0.1, 0.03);
    }

    private static void puff(Mob me, ParticleOptions what, double x, double y, double z, int n, double wide) {
        if (me.level() instanceof ServerLevel level) level.sendParticles(what, x, y, z, n, wide, wide * 0.5, wide, 0.02);
    }
}
