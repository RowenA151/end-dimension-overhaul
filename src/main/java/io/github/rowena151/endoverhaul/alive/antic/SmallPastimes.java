package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What Scutters, Shardmoles and Chorus Moths, with their kin of the sky and the deep do with themselves ({@link Pastimes}). Clips: scripts/models/small_pastimes.py. */
final class SmallPastimes {
    private SmallPastimes() {}

    static void fill(Antics.Table t) {
        // it goes by its feelers, and has to know what is over there, up there and under there
        Pastime dust = new Pastime("dust_roll", 156, open(4)).moving(SmallPastimes::roll);
        Pastime reach = new Pastime("stem_reach", 172, Spot.or(Spot.beside(s -> s.is(Blocks.CHORUS_PLANT), 7, 2, 1), Spot.wall(7, 0.7)))
                .act((me, at, n) -> { if (n == 45 || n == 49 || n == 53 || n == 108 || n == 116 || n == 124) scrape(me, 0.5, 3); });
        Pastime bury = new Pastime("dust_bury", 148, on(s -> true)).act(SmallPastimes::bury);
        Pastime tip = new Pastime("tip_over", 162, Spot.here()).weight(0.6).act((me, at, n) -> { if (n == 44 || n == 110) thump(me, 0, n == 44 ? 10 : 6); });
        t.pastimes(ModPrey.SCUTTER.get(),
                new Pastime("brink_feel", 168, Spot.edge(4, 2, 0.2)).weight(2).act((me, at, n) -> {
                    if (n == 86) fling(me, 0.45, 0.1, 0.02, 6); // the edge gives under its foot
                    if (n == 86 || n == 92) step(me, 0.8F, 1.3F);
                }),
                dust, reach, bury, tip);
        t.pastimes(ModVariants.GALE_SCUTTER.get(),
                new Pastime("brink_sail", 148, Spot.edge(4, 2, 0.2)).weight(2).act(SmallPastimes::sail),
                new Pastime("hop_unfurl", 48, open(4)).moving(SmallPastimes::hop),
                dust, reach, tip);
        t.pastimes(ModVariants.HUSHED_SCUTTER.get(),
                new Pastime("brink_sound", 160, Spot.edge(4, 2, 0.2)).weight(1.5).act((me, at, n) -> {
                    if (n == 57) fling(me, 0.45, 0.14, 0.04, 4);
                    if (n == 57) step(me, 0.6F, 1.4F);
                    if (n == 109) step(me, 0.25F, 0.6F); // down there, a long time after
                }),
                new Pastime("sculk_drum", 152, on(s -> s.is(Blocks.SCULK))).weight(2).act((me, at, n) -> {
                    if (n == 12 || n == 15 || n == 18 || n == 21 || n == 44 || n == 47 || n == 50 || n == 53 || n == 119 || n == 122 || n == 128) step(me, 0.5F, 1.5F);
                    if (n == 69) { // somebody under it has heard
                        for (int i = 0; i < 3; i++) fling(me, 0.5, 0.02, 0.12, 4);
                        play(me, ModSounds.HUSHED_SCUTTER_DIG.get(), 0.8F, 0.5F);
                    }
                    if (n == 76) thump(me, 0, 5);
                }),
                bury, reach);

        Predicate<Mob> down = m -> !(m instanceof StormShardmole s && s.hanging());
        Pastime dig = new Pastime("dig_try", 188, on(s -> true)).weight(1.5).when(down).act(SmallPastimes::dig);
        Pastime polish = new Pastime("polish_rub", 168, along(Spot.wall(5, 0.66))).when(down).act((me, at, n) -> {
            if (n > 20 && n < 92 && n % 8 == 0 && (n < 52 || n > 62) || n == 124) {
                play(me, ModSounds.SHARDMOLE_STEP.get(), 0.4F, 1.7F);
                Vec3 v = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot - 90).scale(0.45)).add(0, 0.55, 0);
                bits(me, v, new Vec3(0, 0, 0), 2);
            }
        });
        Pastime sniff = new Pastime("brink_sniff", 176, Spot.edge(4, 2, 0.05)).weight(1.5).when(down).act((me, at, n) -> {
            if (n == 12 || n == 22) step(me, 0.7F, 1.2F);
            if (n == 118) {
                step(me, 0.9F, 0.8F);
                for (int i = 0; i < 3; i++) fling(me, 0.5, 0.16, 0.05, 5);
            }
        });
        t.pastimes(ModPrey.SHARDMOLE.get(), dig, polish, sniff,
                new Pastime("shard_tap", 156, Spot.beside(SmallPastimes::crystal, 7, 1, 1.05)).weight(1.5).act((me, at, n) -> {
                    if (n == 32 || n == 38 || n == 74 || n == 80 || n == 85) play(me, ModSounds.SHARDMOLE_STEP.get(), 0.7F, 2.0F);
                    if (n == 50 || n == 92) play(me, ModSounds.SHARDMOLE_AMBIENT.get(), n == 50 ? 0.25F : 0.45F, 1.8F); // its own crystals
                }),
                new Pastime("belly_flop", 180, Spot.or(on(s -> s.is(ModBloom.BREATH_MOSS.get()) || crystal(s)), Spot.here())).act((me, at, n) -> { if (n == 23) thump(me, 0.1, 9); }));
        t.pastimes(ModVariants.STORM_SHARDMOLE.get(),
                new Pastime("rods_raise", 112, Spot.or(Spot.high(7), Spot.here())).weight(2).when(m -> down.test(m) && ((StormShardmole) m).rods()).act((me, at, n) -> {
                    if (n >= 47 && n <= 57 && n % 2 == 1) { // along its rods, tail to neck
                        Vec3 v = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale((n - 52) / 14.0)).add(0, me.getBbHeight() + 0.55, 0);
                        if (me.level() instanceof ServerLevel l) l.sendParticles(ModWeather.STORM_SPARK.get(), v.x, v.y, v.z, 2, 0.05, 0.08, 0.05, 0.01);
                    }
                    if (n == 47) play(me, ModSounds.STORM_SHARDMOLE_SHOCK.get(), 0.25F, 1.7F);
                    if (n == 66) thump(me, 0.4, 9);
                }),
                dig, sniff, polish);

        // a thing of the air: all its own but the last are flown
        Predicate<Mob> flies = m -> m instanceof ChorusMoth c && !c.resting() && !c.full();
        t.pastimes(ModPrey.CHORUS_MOTH.get(),
                new Pastime("air_visit", 230, SmallPastimes::flower).weight(2).when(flies).moving(SmallPastimes::visit),
                new Pastime("air_plunge", 68, SmallPastimes::height).when(flies).moving(SmallPastimes::plunge),
                new Pastime("air_dart", 190, SmallPastimes::ground).when(flies).moving(SmallPastimes::dart),
                new Pastime("air_waltz", 190, SmallPastimes::lamp).weight(2).when(flies).moving(SmallPastimes::lampRound),
                new Pastime("rest_turn", 152, Spot.here()).weight(0.5).when(m -> m instanceof ChorusMoth c && c.resting() && !c.sleeping()));

        // at their meetings (alive/SmallMeetings)
        t.movingClips(ModPrey.SCUTTER.get(), "trail_feel");
        t.clips(ModPrey.SCUTTER.get(), "feeler_fence", "perch_sway");
        t.clips(ModPrey.SHARDMOLE.get(), "tussle_shove", "tussle_yield");
        t.movingClips(ModPrey.CHORUS_MOTH.get(), "air_spiral");
    }

    // ---- places ----

    private static boolean crystal(BlockState s) {
        return s.is(ModShelf.SHELF_CRYSTAL_CLUSTER.get()) || s.is(ModShelf.LARGE_SHELF_CRYSTAL_BUD.get()) || s.is(ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get()) || s.is(ModShelf.SHELF_CRYSTAL.get());
    }

    /** {@code run} blocks of level ground straight ahead of a place near it. */
    private static Spot open(int run) {
        return me -> {
            Level level = me.level();
            for (int i = 0; i < 8; i++) {
                BlockPos at = i == 0 ? me.blockPosition() : near(me, 4);
                if (at == null || Spot.floor(level, at, 0) == null) continue;
                Direction d = i == 0 ? Direction.fromYRot(me.yBodyRot) : Direction.Plane.HORIZONTAL.getRandomDirection(me.getRandom());
                int n = 1;
                while (n <= run && Spot.floor(level, at.relative(d, n), 0) != null) n++;
                if (n <= run) continue;
                Vec3 from = Vec3.atBottomCenterOf(at);
                return new Spot.Place(from, from.add(Vec3.atLowerCornerOf(d.getNormal()).scale(run + 1)), null, null);
            }
            return null;
        };
    }

    /** On ground that is {@code what}, with nothing against its nose. */
    private static Spot on(Predicate<BlockState> what) {
        return me -> {
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos at = near(me, 5);
                if (at == null || !what.test(me.level().getBlockState(at.below()))) continue;
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(me.getRandom());
                if (Spot.floor(me.level(), at.relative(d), 0) == null || Spot.floor(me.level(), at.relative(d.getOpposite()), 0) == null) continue;
                Vec3 mid = Vec3.atBottomCenterOf(at);
                return new Spot.Place(mid, mid.add(Vec3.atLowerCornerOf(d.getNormal()).scale(3)), at.below(), null);
            }
            return null;
        };
    }

    /** By a wall, but along it: that is on its left. */
    private static Spot along(Spot wall) {
        return me -> {
            if (!(wall.find(me) instanceof Spot.Place p) || p.block() == null) return null;
            Vec3 in = Vec3.atBottomCenterOf(p.block()).subtract(p.stand()).multiply(1, 0, 1).normalize();
            return new Spot.Place(p.stand(), p.stand().add(-in.z * 3, 0, in.x * 3), p.block(), null);
        };
    }

    @Nullable
    private static BlockPos near(Mob me, int reach) {
        var r = me.getRandom();
        return Spot.floor(me.level(), me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 0, r.nextInt(2 * reach + 1) - reach), 1);
    }

    /** Before the nearest flower it can see. */
    @Nullable
    private static Spot.Place flower(Mob me) {
        BlockPos p = search(me, s -> s.is(Blocks.CHORUS_FLOWER) || s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock);
        return p == null ? null : before(me, p);
    }

    /** Before a light. */
    @Nullable
    private static Spot.Place lamp(Mob me) {
        BlockPos p = search(me, s -> s.is(Blocks.END_ROD) || s.getBlock() instanceof net.minecraft.world.level.block.LanternBlock);
        return p == null ? null : before(me, p);
    }

    private static Spot.Place before(Mob me, BlockPos p) {
        Vec3 mid = Vec3.atCenterOf(p), off = me.position().subtract(mid).multiply(1, 0, 1);
        off = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
        return new Spot.Place(mid.add(off.scale(1.05)).add(0, 0.1, 0), mid, p, null);
    }

    @Nullable
    private static BlockPos search(Mob me, Predicate<BlockState> what) {
        var r = me.getRandom();
        BlockPos best = null;
        for (int i = 0; i < 3 * Spot.TRIES; i++) {
            BlockPos at = me.blockPosition().offset(r.nextInt(13) - 6, r.nextInt(8) - 3, r.nextInt(13) - 6);
            if ((best == null || at.distSqr(me.blockPosition()) < best.distSqr(me.blockPosition())) && me.level().isLoaded(at) && what.test(me.level().getBlockState(at))) best = at;
        }
        return best == null || !sees(me, best) ? null : best;
    }

    private static boolean sees(Mob me, BlockPos p) {
        var hit = me.level().clip(new net.minecraft.world.level.ClipContext(me.getEyePosition(), Vec3.atCenterOf(p), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, me));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(p);
    }

    /** The ground under it, six blocks down at most, and air over it to climb into. */
    @Nullable
    private static Spot.Place height(Mob me) {
        Spot.Place g = ground(me);
        for (int i = 1; i <= 2; i++) if (Spot.solid(me.level(), me.blockPosition().above(i))) return null;
        return g;
    }

    @Nullable
    private static Spot.Place ground(Mob me) {
        for (int i = 0; i <= 6; i++) {
            BlockPos p = me.blockPosition().below(i);
            if (Spot.solid(me.level(), p.below())) {
                Vec3 at = new Vec3(me.getX(), p.getY(), me.getZ());
                return new Spot.Place(at, at.add(Vec3.directionFromRotation(0, me.getYRot()).scale(3)), p.below(), null);
            }
        }
        return null;
    }

    // ---- what goes with the clips ----

    /** It pushes a bit of dust before it, which slips away to one side, and it has it again. */
    private static void roll(Mob me, Spot.Place at, int n) {
        Vec3 way = at.look().subtract(me.position()).multiply(1, 0, 1).normalize();
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        boolean push = n > 20 && n < 60 || n > 99 && n < 134;
        if (push && me.onGround()) me.setDeltaMovement(way.x * 0.045, me.getDeltaMovement().y, way.z * 0.045);
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw + (push ? 9 * Mth.sin(n * 0.35F) : 0), 6));
        me.yBodyRot = me.getYRot();
        Vec3 nose = me.position().add(way.scale(0.62)).add(0, 0.05, 0);
        if (push && n % 2 == 0) bits(me, nose, way.scale(0.05), 2);
        if (push && n % 6 == 0) step(me, 0.25F, 1.5F);
        if (n == 60 || n == 63) bits(me, nose.add(way.yRot(1.2F).scale(0.3)), way.yRot(1.2F).scale(0.12).add(0, 0.05, 0), 5); // there it goes
        if (n == 91) thump(me, 0.5, 6);
    }

    private static void bury(Mob me, Spot.Place at, int n) {
        if (n > 8 && n < 32 && n % 6 == 0) scrape(me, 0.45, 4);
        if (n == 40 || n == 50 || n == 61) { // over its own back
            step(me, 0.6F, 1.2F);
            Vec3 way = Vec3.directionFromRotation(0, me.yBodyRot);
            for (int i = 0; i < 3; i++) bits(me, me.position().add(way.scale(-0.5)).add(0, 0.15, 0), way.scale(0.09).add(0, 0.17 + 0.03 * i, 0), 5);
        }
        if (n >= 119 && n <= 138 && n % 3 == 0 && me.level() instanceof ServerLevel l)
            l.sendParticles(crumbs(me), me.getX(), me.getY() + 0.3, me.getZ(), 5, 0.22, 0.08, 0.22, 0.08);
        if (n == 119) thump(me, 0, 4);
    }

    /** The wind that comes up a cliff. */
    private static void sail(Mob me, Spot.Place at, int n) {
        boolean gust = n > 54 && n < 73;
        if ((n > 16 && n < 74 || n > 104 && n < 132) && (gust || n % 3 == 0) && me.level() instanceof ServerLevel l) {
            Vec3 v = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(0.75));
            for (int i = 0; i < (gust ? 3 : 1); i++) l.sendParticles(ModWeather.WIND_DUST.get(), v.x + 0.6 * (me.getRandom().nextDouble() - 0.5), v.y - 0.9, v.z + 0.6 * (me.getRandom().nextDouble() - 0.5), 0, 0, 1, 0, gust ? 0.3 : 0.16);
        }
        if (n == 55) play(me, ModSounds.GALE_SCUTTER_GUST.get(), 0.5F, 1.2F);
        if (n == 75) thump(me, 0.2, 7);
    }

    /** Up, open, and the wind takes it a few steps. */
    private static void hop(Mob me, Spot.Place at, int n) {
        Vec3 way = at.look().subtract(at.stand()).normalize();
        if (n == 9 && me.onGround()) {
            me.setDeltaMovement(way.x * 0.12, 0.52, way.z * 0.12);
            me.hasImpulse = true;
            puff(me, ModWeather.WIND_DUST.get(), 0.1, 0.02, 8);
            play(me, ModSounds.GALE_SCUTTER_GUST.get(), 0.35F, 1.5F);
        }
        if (n > 9 && !me.onGround()) {
            boolean room = me.position().subtract(at.stand()).horizontalDistance() < 3.2;
            Vec3 v = me.getDeltaMovement();
            me.setDeltaMovement(room ? way.x * 0.11 : 0, n > 14 ? Math.max(v.y, -0.1) : v.y, room ? way.z * 0.11 : 0);
        }
        me.resetFallDistance();
    }

    private static void dig(Mob me, Spot.Place at, int n) {
        if (n > 20 && n < 48 && n % 4 == 0) {
            scrape(me, 0.45, 3);
            fling(me, -0.3, -0.12, 0.13, 5);
        }
        if (n == 76 || n == 87 || n == 98) { // both hands
            thump(me, 0.5, 4);
            for (int i = 0; i < 3; i++) fling(me, -0.3, -0.17, 0.17, 6);
        }
        if (n == 121) thump(me, -0.3, 9);
        if (n == 145) {
            play(me, ModSounds.SHARDMOLE_SQUEAK.get(), 0.25F, 1.9F);
            fling(me, 0.6, 0.12, 0.02, 7);
        }
        if (n == 161 || n == 170) {
            step(me, 0.6F, 1.1F);
            fling(me, -0.2, 0.14, 0.06, 6);
        }
    }

    /** It flies to {@code spot}; how many ticks ago it got there and began its clip there anew, or -1. */
    private static int arrived(Mob mob, Vec3 spot, Vec3 to, int n, String clip, int ticks) {
        ChorusMoth me = (ChorusMoth) mob;
        if (n == 0) me.cameAt = -1;
        if (me.hangAt(spot, 1.6, to) && me.cameAt < 0) {
            me.cameAt = n;
            if (n > 2) Antics.play(me, clip, ticks);
        }
        return me.cameAt < 0 ? -1 : n - me.cameAt;
    }

    /** At a flower: from one side, then from the next. */
    private static void visit(Mob me, Spot.Place at, int n) {
        if (((ChorusMoth) me).resting()) return;
        int k = n == 0 ? -1 : ((ChorusMoth) me).cameAt < 0 ? -1 : n - ((ChorusMoth) me).cameAt;
        double round = 1.25 * Mth.smoothstep(Mth.clamp((k - 66) / 24.0, 0, 1)), off = k >= 51 && k < 63 || k >= 101 && k < 113 || k >= 134 ? 1.4 : 1;
        Vec3 from = at.stand().subtract(at.look()).yRot((float) round).multiply(off, 1, off);
        k = arrived(me, at.look().add(from), at.look(), n, "air_visit", 148);
        if (k == 52 || k == 102 || k == 107) puff(me, SmallAntics.MOTH_DUST, 0.1, 0.01, 4);
    }

    /** Up, wings shut, down, and caught a hand's breadth over the ground. */
    private static void plunge(Mob me, Spot.Place at, int n) {
        ChorusMoth moth = (ChorusMoth) me;
        double floor = at.stand().y + 0.45;
        me.getMoveControl().setWantedPosition(me.getX(), me.getY(), me.getZ(), 0);
        if (n < 20) me.setDeltaMovement(0, me.getY() > at.stand().y + 5 ? 0.03 : 0.13, 0);
        else if (n < 36) me.setDeltaMovement(0, -Math.min(0.55, Math.max(0, me.getY() - floor) / Math.max(1, 36 - n) * Math.min(1.25, 0.4 + (n - 20) * 0.1)), 0);
        else moth.hangAt(new Vec3(at.stand().x, at.stand().y + (n < 42 ? 0.6 : 1.5), at.stand().z), 1, at.look());
        if (n == 37 && me.level() instanceof ServerLevel l) {
            BlockParticleOption ground = new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(at.block()));
            l.sendParticles(ground, me.getX(), at.stand().y + 0.1, me.getZ(), 14, 0.35, 0.03, 0.35, 0.08);
            puff(me, SmallAntics.MOTH_DUST, 0, 0.02, 6);
        }
    }

    /** Low down it fans up dust and goes after it. */
    private static void dart(Mob me, Spot.Place at, int n) {
        ChorusMoth moth = (ChorusMoth) me;
        int k = n == 0 || moth.cameAt < 0 ? -1 : n - moth.cameAt;
        Vec3 way = at.look().subtract(at.stand()).normalize();
        double on = k < 24 ? 0 : k < 54 ? 1.1 : k < 84 ? 2.0 : 1.5; // it is blown back a little by the last
        Vec3 spot = at.stand().add(way.scale(on)).add(0, k >= 84 && k < 104 ? 0.75 : 0.42, 0);
        if (Spot.solid(me.level(), BlockPos.containing(spot))) spot = at.stand().add(0, 0.42, 0);
        k = arrived(me, spot, spot.add(way.scale(3)), n, "air_dart", 116);
        if ((k == 18 || k == 22 || k == 48 || k == 52 || k == 78 || k == 82) && me.level() instanceof ServerLevel l) {
            BlockParticleOption ground = new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(at.block()));
            Vec3 v = me.position().add(way.scale(0.45));
            for (int i = 0; i < 5; i++) l.sendParticles(ground, v.x, at.stand().y + 0.08, v.z, 0, way.x * (k < 70 ? 0.16 : -0.03) + me.getRandom().nextGaussian() * 0.03, 0.14, way.z * (k < 70 ? 0.16 : -0.03) + me.getRandom().nextGaussian() * 0.03, 1);
        }
    }

    /** Round a light, nearer each time, and against it. */
    private static void lampRound(Mob me, Spot.Place at, int n) {
        ChorusMoth moth = (ChorusMoth) me;
        if (moth.resting()) return;
        if (n < 128) {
            double r = 1.35 - 0.005 * n, a = Math.atan2(me.getZ() - at.look().z, me.getX() - at.look().x) + 0.5;
            me.getMoveControl().setWantedPosition(at.look().x + Math.cos(a) * r, at.look().y + 0.2 + 0.3 * Mth.sin(n * 0.09F), at.look().z + Math.sin(a) * r, 1.3);
            if (n == 64) Antics.play(me, "air_waltz", 64);
            if (n == 127) moth.cameAt = -1;
            return;
        }
        Vec3 out = me.position().subtract(at.look()).multiply(1, 0, 1).normalize();
        int k = moth.cameAt < 0 ? 0 : n - moth.cameAt;
        boolean bump = k == 9 || k == 20 || k == 27; // against it, and off
        if (moth.hangAt(at.look().add(out.scale(bump || k == 8 || k == 19 || k == 26 ? 0.35 : 0.7)), 1.2, at.look()) && moth.cameAt < 0) {
            moth.cameAt = n;
            Antics.play(me, "air_shiver", 44);
        }
        if (bump) puff(me, SmallAntics.MOTH_DUST, 0.1, 0.01, 4);
    }

    // ---- small things ----

    private static BlockParticleOption crumbs(Mob me) {
        return new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn());
    }

    /** {@code n} bits of the ground it stands on, from {@code at}, going {@code way}. */
    private static void bits(Mob me, Vec3 at, Vec3 way, int n) {
        if (!(me.level() instanceof ServerLevel l) || me.getBlockStateOn().isAir()) return;
        var r = me.getRandom();
        for (int i = 0; i < n; i++) l.sendParticles(crumbs(me), at.x + 0.1 * r.nextGaussian(), at.y, at.z + 0.1 * r.nextGaussian(), 0,
                way.x + 0.025 * r.nextGaussian(), way.y + 0.02 * r.nextDouble(), way.z + 0.025 * r.nextGaussian(), 1);
    }

    /** Bits of the ground from {@code ahead} of its middle, thrown {@code fore} (behind it, if less than 0) and {@code up}. */
    private static void fling(Mob me, double ahead, double fore, double up, int n) {
        Vec3 way = Vec3.directionFromRotation(0, me.yBodyRot);
        bits(me, me.position().add(way.scale(ahead)).add(0, 0.12, 0), way.scale(fore).add(0, up, 0), n);
    }

    private static void scrape(Mob me, double ahead, int n) {
        play(me, (me instanceof Shardmole ? ModSounds.SHARDMOLE_STEP : ModSounds.SCUTTER_DIG).get(), 0.4F, 1.3F);
        fling(me, ahead, 0, 0.03, n);
    }

    private static void thump(Mob me, double ahead, int n) {
        SmallAntics.thump(me, ahead, n);
    }

    private static void step(Mob me, float loud, float pitch) {
        play(me, (me instanceof Shardmole ? ModSounds.SHARDMOLE_STEP : ModSounds.SCUTTER_STEP).get(), loud, pitch);
    }

    private static void play(Mob me, SoundEvent s, float loud, float pitch) {
        me.playSound(s, loud, pitch * (0.95F + 0.1F * me.getRandom().nextFloat()));
    }

    private static void puff(Mob me, ParticleOptions what, double up, double speed, int n) {
        if (me.level() instanceof ServerLevel l) l.sendParticles(what, me.getX(), me.getY() + up, me.getZ(), n, 0.25, 0.08, 0.25, speed);
    }
}
