package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.endfolk.ShulkerKin;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Who moves the Threshold Keeper (Rowen 2026-12-23: a crew of Shellless Shulkers): its builders walled in {@link #ABOARD}
 * of them, one for each arm, one for the legs, one at the chain, and the Eye gives the orders. At each new phase one
 * breaks out through the plate it sat behind and runs, and its arm hangs slack until the others have it; the last two
 * climb out of the rubble. They fight nobody: they make for the nearest Shellward or Shulker and squeeze in with it.
 */
public final class KeeperCrew {
    private KeeperCrew() {}

    public static final int ABOARD = 4;
    /** Which arm hangs slack: none, its free one, the one with the chain. */
    public static final int NONE = 0, FREE_ARM = 1, CHAIN_ARM = 2;
    /** Ticks into its fall at which the last of them come out: it lies still by then. */
    static final int RUBBLE = 58;

    /** One breaks out of the arm that {@code aboard} says is next, out to the side and away from whoever it fights. */
    static void breakOut(ThresholdKeeper k, ServerLevel level, int arm) {
        float yaw = k.yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
        double side = arm == FREE_ARM ? 1 : -1;
        Vec3 out = new Vec3(Math.cos(yaw) * side, 0, Math.sin(yaw) * side), at = k.position().add(out.scale(1.15)).add(0, 1.3, 0);
        burst(level, at, 40);
        if (k.getTarget() != null) { // more behind it than in front
            Vec3 off = k.position().subtract(k.getTarget().position()).multiply(1, 0, 1).normalize();
            out = out.add(off.scale(0.5)).normalize();
        }
        ShelllessShulker s = one(level, k, at);
        if (s != null) spring(s, out.scale(0.42).add(0, 0.34, 0));
    }

    /** The last {@code n} climb out of what is left of it. */
    static void climbOut(ThresholdKeeper k, ServerLevel level, int n) {
        for (int i = 0; i < n; i++) {
            double way = (k.yBodyRot + 70 + 360.0 * i / n) * net.minecraft.util.Mth.DEG_TO_RAD;
            Vec3 out = new Vec3(Math.cos(way), 0, Math.sin(way)), at = k.position().add(out.scale(0.5)).add(0, 0.6, 0);
            burst(level, at, 16);
            ShelllessShulker s = one(level, k, at);
            if (s != null) spring(s, out.scale(0.2).add(0, 0.3, 0));
        }
    }

    /** Those who had squeezed into a box come out of it when it breaks. */
    static void spill(Mob box, ServerLevel level, int n) {
        for (int i = 0; i < n; i++) {
            double way = box.getRandom().nextDouble() * Math.PI * 2;
            ShelllessShulker s = one(level, box, box.position().add(0, 0.4, 0));
            if (s != null) spring(s, new Vec3(Math.cos(way) * 0.2, 0.3, Math.sin(way) * 0.2));
        }
    }

    /** Clear of walls, or where the one it comes from stands. */
    @Nullable
    private static ShelllessShulker one(ServerLevel level, Mob from, Vec3 at) {
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return null; // it would be gone at once
        ShelllessShulker s = ModShellless.SHELLLESS.get().create(level);
        if (s == null) return null;
        if (!level.noCollision(s, s.getDimensions(s.getPose()).makeBoundingBox(at))) at = from.position().add(0, 0.3, 0);
        s.moveTo(at.x, at.y, at.z, from.yBodyRot, 0);
        s.joinCrew();
        s.emerge();
        return level.addFreshEntity(s) ? s : null;
    }

    private static void spring(ShelllessShulker s, Vec3 v) {
        s.setDeltaMovement(v);
        s.hasImpulse = true;
        s.playSound(ModSounds.SHELLLESS_SHULKER_LEAVE.get(), 1.2F, 0.9F);
    }

    private static void burst(ServerLevel level, Vec3 at, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE_BRICKS.defaultBlockState()), at.x, at.y, at.z, n, 0.25, 0.3, 0.25, 0.2);
        level.playSound(null, at.x, at.y, at.z, ModSounds.THRESHOLD_KEEPER_HURT.get(), SoundSource.HOSTILE, 1.2F, 0.7F);
    }

    /** What one that got out does, given to every Shellless and idle in all others. */
    public static void goals(ShelllessShulker s, net.minecraft.world.entity.ai.goal.GoalSelector goals) {
        goals.addGoal(1, new HomeGoal(s));
        goals.addGoal(4, new AvoidEntityGoal<>(s, Player.class, 7, 1.1, 1.4, KeeperCrew::survivor) {
            @Override
            public boolean canUse() {
                return s.ofCrew() && super.canUse();
            }
        });
    }

    private static boolean survivor(LivingEntity p) {
        return !(p instanceof Player q) || !q.isSpectator() && !q.getAbilities().instabuild;
    }

    /** It runs for the nearest box or shell with room in it, and is gone. */
    private static final class HomeGoal extends Goal {
        private final ShelllessShulker self;
        @Nullable private Mob box;
        private int ticks, readyAt;

        HomeGoal(ShelllessShulker self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** A box only counts who is in it, so one with a name goes to a Shulker, which keeps all of it. */
        private boolean room(Mob m) {
            return m.isAlive() && (m instanceof Shellward w ? w.guests() < KeeperCombatConfig.crewPerBox() && !self.hasCustomName() : m instanceof Shulker s && ShulkerKin.takes(s));
        }

        @Override
        public boolean canUse() {
            if (!self.ofCrew() || self.donning() || self.lodged() || self.isLeashed() || self.isPassenger() || !self.onGround() || self.tickCount < readyAt) return false;
            readyAt = self.tickCount + 20;
            double r = KeeperCombatConfig.crewRange();
            var all = self.level().getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(r, 6, r), this::room);
            all.sort(java.util.Comparator.comparingDouble(self::distanceToSqr));
            box = null;
            for (int i = 0; i < Math.min(3, all.size()) && box == null; i++) {
                var path = self.getNavigation().createPath(all.get(i), 1);
                if (path != null && path.canReach() || near(all.get(i))) box = all.get(i);
            }
            return box != null;
        }

        private boolean near(Mob m) {
            return self.getBoundingBox().inflate(0.6).intersects(m.getBoundingBox());
        }

        @Override
        public boolean canContinueToUse() {
            return box != null && room(box) && ticks < 240 && !self.donning();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (box == null) return;
            self.getLookControl().setLookAt(box);
            if (ticks++ % 8 == 0) self.getNavigation().moveTo(box, 1.5);
            if (!near(box)) return;
            if (box instanceof Shellward w) w.squeezeIn(self);
            else if (box instanceof Shulker s) ShulkerKin.takeIn(s, self);
        }

        @Override
        public void stop() {
            readyAt = self.tickCount + 60;
            box = null;
            self.getNavigation().stop();
        }
    }

    /** Still below at its post, they can be heard and seen to shift about: a knock, an answer, and grit that jumps on the floor. */
    static void stirBelow(ThresholdKeeper k, ServerLevel level) {
        if (level.getNearestPlayer(k, 16) == null) return;
        // one knocks, now and then twice, and somebody on the other side of it answers
        var roll = net.minecraft.util.RandomSource.create(k.getId() * 31L + k.tickCount / 24);
        int beat = k.tickCount % 24;
        if (roll.nextInt(6) != 0) return;
        double side = roll.nextDouble() * Math.PI * 2;
        boolean twice = roll.nextBoolean(), answered = roll.nextInt(3) > 0;
        if (beat != 0 && !(beat == 5 && twice) && !(answered && (beat == 14 || beat == 19 && twice))) return;
        double off = 0.5 + 0.4 * roll.nextDouble(), way = beat < 14 ? side : side + Math.PI;
        double x = k.getX() + Math.cos(way) * off, z = k.getZ() + Math.sin(way) * off;
        BlockPos floor = BlockPos.containing(x, k.getY() - 0.2, z);
        var s = level.getBlockState(floor);
        if (s.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), x, k.getY() + 0.05, z, 7, 0.15, 0.02, 0.15, 0.05);
        level.playSound(null, x, k.getY(), z, ModSounds.THRESHOLD_KEEPER_KNOCK.get(), SoundSource.HOSTILE, 0.8F, 0.85F + k.getRandom().nextFloat() * 0.3F);
    }
}
