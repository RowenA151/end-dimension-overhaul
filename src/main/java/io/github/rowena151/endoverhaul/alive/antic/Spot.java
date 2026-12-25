package io.github.rowena151.endoverhaul.alive.antic;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Looks for a place that suits a {@link Pastime}, near {@code me}; null if there is none it can see from here. Server only, and cheap: a few dozen block looks. */
public interface Spot {
    /** {@code stand}: where its feet go; {@code look}: what it turns to; {@code block}, {@code other}: what that is, if it is one. */
    record Place(Vec3 stand, Vec3 look, @Nullable BlockPos block, @Nullable Entity other) {}

    @Nullable
    Place find(Mob me);

    /** Cells looked at in one search. */
    int TRIES = 40;

    /** For one that floats: {@code off} blocks over the place. It drifts there first; any other that is afloat begins where it is, and its row steers it. */
    record Flown(Spot over, double off) implements Spot {
        @Override
        @Nullable
        public Place find(Mob me) {
            Place p = over.find(me);
            return p == null ? null : new Place(p.stand().add(0, off, 0), p.look(), p.block(), p.other());
        }
    }

    /** Right where it is, facing as it does. */
    static Spot here() {
        return me -> new Place(me.position(), me.getEyePosition().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(3)), null, null);
    }

    /** On a brink, looking down it: ground to stand on, and beside it a drop of {@code drop} blocks or more. Its feet go {@code out} blocks past the middle of the last block. */
    static Spot edge(int reach, int drop, double out) {
        return me -> {
            Level level = me.level();
            RandomSource r = me.getRandom();
            for (int i = 0; i < TRIES; i++) {
                BlockPos at = floor(level, me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 0, r.nextInt(2 * reach + 1) - reach), 2);
                if (at == null || !fits(me, at)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
                    if (!falls(level, at.relative(d), drop)) continue;
                    Vec3 mid = Vec3.atBottomCenterOf(at), way = Vec3.atLowerCornerOf(d.getNormal());
                    return new Place(mid.add(way.scale(out)), mid.add(way.scale(1.6)).add(0, -1.2, 0), at.relative(d), null);
                }
            }
            return null;
        };
    }

    /** Beside a block that is {@code what}, within {@code reach}, no higher than {@code high} over its feet nor lower than them by more than one; facing it, {@code off} blocks from its middle. */
    static Spot beside(Predicate<BlockState> what, int reach, int high, double off) {
        return beside(what, reach, -1, high, off);
    }

    /** The same, looked for from {@code low} blocks over its feet: 0 leaves out the ground it stands on. */
    static Spot beside(Predicate<BlockState> what, int reach, int low, int high, double off) {
        return me -> {
            Level level = me.level();
            RandomSource r = me.getRandom();
            // the nearest of what a look round finds
            BlockPos best = null;
            for (int i = 0; i < 3 * TRIES; i++) {
                BlockPos at = me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, r.nextInt(high - low + 1) + low, r.nextInt(2 * reach + 1) - reach);
                if ((best == null || at.distSqr(me.blockPosition()) < best.distSqr(me.blockPosition())) && level.isLoaded(at) && what.test(level.getBlockState(at))) best = at;
            }
            if (best == null) return null;
            Place near = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos at = floor(level, new BlockPos(best.getX() + d.getStepX(), me.getBlockY(), best.getZ() + d.getStepZ()), 1);
                if (at == null || !fits(me, at)) continue;
                Vec3 mid = Vec3.atCenterOf(best), stand = new Vec3(mid.x + d.getStepX() * off, at.getY(), mid.z + d.getStepZ() * off);
                if (near == null || stand.distanceToSqr(me.position()) < near.stand().distanceToSqr(me.position())) near = new Place(stand, mid, best, null);
            }
            return near;
        };
    }

    /** Beside a wall two blocks high or more, {@code off} blocks from its face. */
    static Spot wall(int reach, double off) {
        return me -> {
            Level level = me.level();
            RandomSource r = me.getRandom();
            for (int i = 0; i < TRIES; i++) {
                BlockPos at = floor(level, me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 0, r.nextInt(2 * reach + 1) - reach), 1);
                if (at == null || !fits(me, at)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
                    BlockPos w = at.relative(d);
                    if (!solid(level, w) || !solid(level, w.above())) continue;
                    Vec3 face = Vec3.atBottomCenterOf(at).add(Vec3.atLowerCornerOf(d.getNormal()).scale(0.5));
                    return new Place(face.subtract(Vec3.atLowerCornerOf(d.getNormal()).scale(off)), Vec3.atCenterOf(w), w, null);
                }
            }
            return null;
        };
    }

    /** Up on something: ground a block or two higher than where it is, with lower ground round most of it. */
    static Spot high(int reach) {
        return me -> {
            Level level = me.level();
            RandomSource r = me.getRandom();
            for (int i = 0; i < TRIES; i++) {
                BlockPos at = floor(level, me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 1, r.nextInt(2 * reach + 1) - reach), 1);
                if (at == null || at.getY() <= me.getBlockY() || !fits(me, at)) continue;
                int low = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) if (!solid(level, at.relative(d).below())) low++;
                if (low >= 2) return new Place(Vec3.atBottomCenterOf(at), Vec3.atCenterOf(at).add(Vec3.directionFromRotation(0, r.nextInt(360)).scale(4)), at, null);
            }
            return null;
        };
    }

    /** Beside somebody or something that is {@code who}, {@code off} blocks from its side. */
    static Spot by(Predicate<Entity> who, double reach, double off) {
        return me -> {
            Entity best = null;
            for (Entity e : me.level().getEntities(me, me.getBoundingBox().inflate(reach, 2, reach), e -> e.isAlive() && who.test(e)))
                if (best == null || e.distanceToSqr(me) < best.distanceToSqr(me)) best = e;
            if (best == null || !me.hasLineOfSight(best)) return null;
            Vec3 from = me.position().subtract(best.position()).multiply(1, 0, 1);
            from = from.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : from.normalize();
            return new Place(best.position().add(from.scale(off + (best.getBbWidth() + me.getBbWidth()) / 2)), best.getBoundingBox().getCenter(), null, best);
        };
    }

    /** The first of these with a place. */
    static Spot or(Spot... spots) {
        return me -> {
            for (Spot s : spots) if (s.find(me) instanceof Place p) return p;
            return null;
        };
    }

    /** The free cell on the ground nearest over or under {@code at}, within {@code by} blocks; null for none. */
    @Nullable
    static BlockPos floor(Level level, BlockPos at, int by) {
        if (!level.isLoaded(at)) return null;
        for (int i = 0; i <= 2 * by; i++) {
            BlockPos p = at.above(i % 2 == 0 ? -i / 2 : i / 2 + 1);
            if (!solid(level, p) && solid(level, p.below()) && level.getFluidState(p).isEmpty()) return p;
        }
        return null;
    }

    static boolean solid(Level level, BlockPos p) {
        return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private static boolean falls(Level level, BlockPos p, int drop) {
        for (int i = 0; i <= drop; i++) if (solid(level, p.below(i)) || !level.getFluidState(p.below(i)).isEmpty()) return false;
        return true;
    }

    private static boolean fits(Mob me, BlockPos at) {
        for (int i = 1; i < Mth.ceil(me.getBbHeight()); i++) if (solid(me.level(), at.above(i))) return false;
        return true;
    }
}
