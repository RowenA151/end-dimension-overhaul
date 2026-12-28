package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.endfolk.Gestures.Gesture;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.mixin.ShulkerLidAccess;
import io.github.rowena151.endoverhaul.registry.ModEndFolk;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Shulker, Shellless Shulker and Shellward are one kind (Rowen 2026-12-23): a soft body, in the shell it grew, in none, or
 * in a box somebody built. So a hurt Shellless crawls into a Shulker's shell to mend, one goes for a shell you throw down,
 * a Shulker opens a crack to look at its own, a Shellless knocks at a Shellward's box, and they stand up for each other.
 * And a Shulker you stand against snaps its shell shut on you. In the End only; a Trial's are left as they are.
 */
public final class ShulkerKin {
    private ShulkerKin() {}

    /** Blocks whose use wakes a Shellward near them: what it was set to guard. */
    public static final TagKey<Block> MINDS = TagKey.create(Registries.BLOCK, EndOverhaul.id("shellward_minds"));
    private static final int SHUT = 0, CRACK = 30, WIDE = 100;

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!(e.getLevel() instanceof ServerLevel)) return;
            if (e.getEntity() instanceof Shulker s && ours(s) && lacks(s, SnapGoal.class)) {
                s.goalSelector.addGoal(0, new SnapGoal(s));
                s.goalSelector.addGoal(2, new HostGoal(s));
                s.goalSelector.addGoal(6, new LookOutGoal(s));
            } else if (e.getEntity() instanceof ShelllessShulker s && ours(s) && lacks(s, ShelterGoal.class)) {
                s.goalSelector.addGoal(1, new ShelterGoal(s));
                s.goalSelector.addGoal(1, new ThrownShellGoal(s));
                s.goalSelector.addGoal(5, new KnockGoal(s));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity() instanceof Shulker s && s.level() instanceof ServerLevel) letOut(s);
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (e.getEntity() instanceof Mob m && e.getSource().getEntity() instanceof Player p && e.getNewDamage() > 0) alarm(m, p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END && level.getBlockState(e.getPos()).is(MINDS)) touched(level, e.getPos().getCenter(), e.getEntity());
        });
    }

    private static boolean lacks(Mob m, Class<? extends Goal> goal) {
        return m.goalSelector.getAvailableGoals().stream().noneMatch(g -> goal.isInstance(g.getGoal()));
    }

    /** Vanilla's own Shulker or one of its kin, in the End, and not one of a Trial's. */
    private static boolean ours(Mob m) {
        return (m.getType() == EntityType.SHULKER || m instanceof ShelllessShulker || m instanceof Shellward)
                && EndFolk.inEnd(m) && !EndFolk.ofATrial(m);
    }

    private static boolean survivor(@Nullable LivingEntity t) {
        return t != null && t.isAlive() && (!(t instanceof Player p) || !p.isSpectator() && !p.getAbilities().instabuild);
    }

    private static ShulkerLidAccess lid(Shulker s) {
        return (ShulkerLidAccess) s;
    }

    /** Both sides: the lid comes down in a tick or two instead of the twenty vanilla takes. */
    static void slam(Shulker s) {
        lid(s).endoverhaul$lidNow(Math.min(lid(s).endoverhaul$lidNow(), 0.1F));
    }

    // ---- they stand up for each other ----

    /** A player hurt {@code m}: Shellwards near it wake, and its kin with nobody to fight take the player on. */
    private static void alarm(Mob m, Player by) {
        double r = EndFolkConfig.alarmRange();
        if (!EndFolkConfig.alarm() || r <= 0 || !ours(m) || !survivor(by) || m.level().getDifficulty() == Difficulty.PEACEFUL) return;
        for (Mob kin : m.level().getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(r), o -> o != m && o.isAlive() && ours(o))) {
            if (kin instanceof Shellward w) w.wake(by);
            else if (kin.getTarget() == null && !(kin instanceof ShelllessShulker s && s.donning())) kin.setTarget(by);
        }
    }

    /** {@code by} used what the Shellwards near {@code at} were set to guard. */
    public static void touched(ServerLevel level, Vec3 at, Player by) {
        if (EndFolkConfig.wardHears() <= 0 || !survivor(by) || level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (Shellward w : level.getEntitiesOfClass(Shellward.class, AABB.ofSize(at, 1, 1, 1).inflate(EndFolkConfig.wardHears()), ShulkerKin::ours)) w.wake(by);
    }

    // ---- shelter ----

    /** Whether somebody is in {@code s}'s shell with it. */
    public static boolean hosts(Shulker s) {
        return s.hasData(ModEndFolk.LODGER);
    }

    /** {@code guest} crawls in with {@code s}. */
    public static void takeIn(Shulker s, ShelllessShulker guest) {
        guest.stopRiding();
        guest.ejectPassengers();
        guest.getNavigation().stop();
        guest.setTarget(null);
        CompoundTag tag = new CompoundTag();
        guest.saveWithoutId(tag);
        tag.putInt("LodgedFor", 0);
        s.setData(ModEndFolk.LODGER, tag);
        guest.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_LODGE.get(), 1.0F, 1.0F);
        guest.discard();
        Gestures.play(s, Gesture.THUMP, 12);
    }

    /** The one in {@code s}'s shell comes out in front of it; null if nobody was in there. */
    @Nullable
    public static ShelllessShulker letOut(Shulker s) {
        if (!hosts(s) || !(s.level() instanceof ServerLevel level)) return null;
        CompoundTag tag = s.removeData(ModEndFolk.LODGER);
        ShelllessShulker out = io.github.rowena151.endoverhaul.registry.ModShellless.SHELLLESS.get().create(level);
        if (out == null || tag == null) return null;
        out.load(tag);
        Direction way = s.getAttachFace().getOpposite();
        Vec3 at = Vec3.atBottomCenterOf(s.blockPosition());
        // where its lid opens, or beside it, or up on it: with ground under it if there is any such place
        boolean found = false;
        for (Direction d : new Direction[] {way, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP}) {
            BlockPos cell = s.blockPosition().relative(d);
            Vec3 p = Vec3.atBottomCenterOf(cell);
            if (!level.noCollision(out, out.getDimensions(out.getPose()).makeBoundingBox(p))) continue;
            boolean stands = d == Direction.UP && s.isAlive() || footing(level, cell);
            if (stands || !found) at = p;
            found = true;
            if (stands) break;
        }
        out.moveTo(at.x, at.y, at.z, way.getAxis().isHorizontal() ? way.toYRot() : s.getRandom().nextFloat() * 360, 0);
        out.resetFallDistance();
        out.setDeltaMovement(Vec3.ZERO);
        out.emerge();
        level.addFreshEntity(out);
        return out;
    }

    /** Whether one let go in {@code cell} lands within a few blocks. */
    private static boolean footing(Level level, BlockPos cell) {
        for (int i = 1; i <= 4; i++) if (!level.getBlockState(cell.below(i)).getCollisionShape(level, cell.below(i)).isEmpty()) return true;
        return false;
    }

    /** Somebody is in its shell: it keeps shut but for a crack, rocks now and then as they shift about, and lets them out mended. */
    private static final class HostGoal extends Goal {
        private final Shulker s;
        private int rock;

        HostGoal(Shulker s) {
            this.s = s;
        }

        @Override
        public boolean canUse() {
            return hosts(s);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            CompoundTag tag = s.getData(ModEndFolk.LODGER);
            int t = tag.getInt("LodgedFor") + 1;
            tag.putInt("LodgedFor", t);
            float health = tag.getFloat("Health");
            if (t % EndFolkConfig.shelterHealTicks() == 0) tag.putFloat("Health", ++health);
            if (--rock <= 0 && !WindUp.of(s)) { // or it would wipe the warning of a snap
                rock = 30 + s.getRandom().nextInt(40);
                Gestures.play(s, Gesture.THUMP, 10);
                s.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHELL_KNOCK.get(), 0.4F, 1.5F);
            }
            if (ShelllessShulker.ofCrew(tag)) return; // out of a Keeper (entity/KeeperCrew), it came to stay
            if (t < EndFolkConfig.shelterTicks() && health < ShelllessShulker.HEALTH) return;
            if (s.getTarget() == null) lid(s).endoverhaul$lid(CRACK);
            letOut(s);
        }
    }

    /** Badly hurt, it runs for the nearest Shulker with nobody in with it. */
    private static final class ShelterGoal extends Goal {
        private final ShelllessShulker self;
        @Nullable private Shulker host;
        private int ticks, readyAt;

        ShelterGoal(ShelllessShulker self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (self.getHealth() >= self.getMaxHealth() * EndFolkConfig.shelterHealth() || self.tickCount < readyAt || self.donning() || self.lodged() || self.isLeashed() || self.isPassenger()
                    || (self.tickCount + self.getId()) % 5 > 1) return false;
            host = null;
            double best = EndFolkConfig.shelterRange() * EndFolkConfig.shelterRange();
            for (Shulker s : self.level().getEntitiesOfClass(Shulker.class, self.getBoundingBox().inflate(EndFolkConfig.shelterRange()), ShulkerKin::takes)) {
                double d = s.distanceToSqr(self);
                if (d < best) {
                    best = d;
                    host = s;
                }
            }
            if (host == null) return false;
            var path = self.getNavigation().createPath(host, 1);
            if (path != null && path.canReach() || near()) return true;
            readyAt = self.tickCount + 60;
            return false;
        }

        private boolean near() {
            return host != null && self.getBoundingBox().inflate(1.2).intersects(host.getBoundingBox());
        }

        @Override
        public boolean canContinueToUse() {
            return host != null && takes(host) && ticks < 160 && !self.donning() && !self.lodged();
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
            if (host == null) return;
            self.getLookControl().setLookAt(host);
            if (ticks++ % 10 == 0) self.getNavigation().moveTo(host, 1.5);
            if (near() && host.getTarget() == null && lid(host).endoverhaul$lidWanted() < CRACK) lid(host).endoverhaul$lid(CRACK); // it opens for its own
            if (near()) takeIn(host, self);
        }

        @Override
        public void stop() {
            host = null;
            readyAt = self.tickCount + 60;
            self.getNavigation().stop();
        }
    }

    /** Whether {@code s} would let one of its kind in with it now. */
    public static boolean takes(Shulker s) {
        return s.isAlive() && ours(s) && !hosts(s);
    }

    // ---- a shell thrown down ----

    /** A Shulker Shell a player threw down is worth more to it than the player. */
    private static final class ThrownShellGoal extends Goal {
        private static final int GIVE_UP = 300;
        private final ShelllessShulker self;
        @Nullable private net.minecraft.world.entity.item.ItemEntity shell;
        private int ticks, readyAt;

        ThrownShellGoal(ShelllessShulker self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private static boolean thrown(net.minecraft.world.entity.item.ItemEntity i) {
            return i.isAlive() && i.getItem().is(net.minecraft.world.item.Items.SHULKER_SHELL) && i.getOwner() instanceof Player;
        }

        @Override
        public boolean canUse() {
            if (!EndFolkConfig.thrownShell() || !io.github.rowena151.endoverhaul.config.MobUsesConfig.takesShell() || self.donning() || self.lodged() || self.tickCount < readyAt || (self.tickCount + self.getId()) % 10 > 1) return false;
            List<net.minecraft.world.entity.item.ItemEntity> all = self.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    self.getBoundingBox().inflate(EndFolkConfig.thrownShellRange(), 4, EndFolkConfig.thrownShellRange()), i -> thrown(i) && self.hasLineOfSight(i));
            shell = all.stream().min(java.util.Comparator.comparingDouble(self::distanceToSqr)).orElse(null);
            if (shell == null || !self.onGround() || !shell.onGround()) return false;
            if (canGetTo(shell)) return true;
            readyAt = self.tickCount + GIVE_UP; // on a ledge, or over a gap: it isn't fooled by that for long
            shell = null;
            return false;
        }

        private boolean canGetTo(net.minecraft.world.entity.item.ItemEntity i) {
            if (self.getBoundingBox().inflate(0.7, 0.6, 0.7).intersects(i.getBoundingBox())) return true;
            var path = self.getNavigation().createPath(i, 0);
            return path != null && path.getEndNode() != null && path.getEndNode().asVec3().add(0.5, 0, 0.5).distanceToSqr(i.position()) < 3 && footing(self.level(), i.blockPosition());
        }

        @Override
        public boolean canContinueToUse() {
            return shell != null && thrown(shell) && ticks < 160 && !self.donning();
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
            if (shell == null) return;
            self.getLookControl().setLookAt(shell);
            // a path ends a block short of it: the last step is its own
            if (self.distanceToSqr(shell) < 4) self.getMoveControl().setWantedPosition(shell.getX(), shell.getY(), shell.getZ(), 1.0);
            else if (ticks % 8 == 0) self.getNavigation().moveTo(shell, 1.3);
            ticks++;
            if (!self.getBoundingBox().inflate(0.7, 0.6, 0.7).intersects(shell.getBoundingBox()) || shell.hasPickUpDelay() && ticks < 10) return;
            shell.getItem().shrink(1);
            if (shell.getItem().isEmpty()) shell.discard();
            else shell.setItem(shell.getItem().copy());
            self.don();
        }

        @Override
        public void stop() {
            shell = null;
            readyAt = self.tickCount + (ticks >= 160 ? GIVE_UP : 40);
        }
    }

    // ---- at peace ----

    /** One of its kind goes by: a Shulker with nobody to shoot at opens a crack and turns to look at it. */
    private static final class LookOutGoal extends Goal {
        private final Shulker s;
        @Nullable private Mob kin;
        private int ticks, readyAt;

        LookOutGoal(Shulker s) {
            this.s = s;
            setFlags(EnumSet.of(Flag.LOOK));
            readyAt = s.getRandom().nextInt(100);
        }

        @Override
        public boolean canUse() {
            if (EndFolkConfig.kinRange() <= 0 || s.getTarget() != null || s.tickCount < readyAt || (s.tickCount + s.getId()) % 20 > 1 || lid(s).endoverhaul$lidWanted() != SHUT || hosts(s)) return false;
            List<Mob> all = s.level().getEntitiesOfClass(Mob.class, s.getBoundingBox().inflate(EndFolkConfig.kinRange()), o -> o.isAlive() && (o instanceof ShelllessShulker || o instanceof Shellward w && w.isAwake()) && s.hasLineOfSight(o));
            kin = all.isEmpty() ? null : all.get(s.getRandom().nextInt(all.size()));
            return kin != null;
        }

        @Override
        public boolean canContinueToUse() {
            return s.getTarget() == null && kin != null && kin.isAlive() && ticks > 0;
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(70);
            lid(s).endoverhaul$lid(CRACK);
        }

        @Override
        public void tick() {
            ticks--;
            if (kin != null) s.getLookControl().setLookAt(kin, 60, 60);
        }

        @Override
        public void stop() {
            if (s.getTarget() == null) lid(s).endoverhaul$lid(SHUT);
            readyAt = s.tickCount + EndFolkConfig.kinRest() + s.getRandom().nextInt(EndFolkConfig.kinRest());
            kin = null;
        }
    }

    /** Whether {@code m} is at a Shellward's box to knock, or on its way there. */
    public static boolean knocking(Mob m) {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof KnockGoal);
    }

    /** It goes up to a Shellward shut at its post and knocks; the one inside lifts the lid, and they look at each other a while. */
    private static final class KnockGoal extends Goal {
        private static final int LOOK = 60;
        private final ShelllessShulker self;
        @Nullable private Shellward box;
        private int ticks, knocks, readyAt;

        KnockGoal(ShelllessShulker self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            readyAt = 40 + self.getRandom().nextInt(200);
        }

        private boolean shut(Shellward w) {
            return w.isAlive() && ours(w) && !w.isAwake() && !w.isOpen();
        }

        @Override
        public boolean canUse() {
            if (EndFolkConfig.kinRange() <= 0 || self.getTarget() != null || self.donning() || self.lodged() || self.tickCount < readyAt || (self.tickCount + self.getId()) % 20 > 1) return false;
            box = self.level().getEntitiesOfClass(Shellward.class, self.getBoundingBox().inflate(EndFolkConfig.kinRange(), 3, EndFolkConfig.kinRange()), this::shut)
                    .stream().min(java.util.Comparator.comparingDouble(self::distanceToSqr)).orElse(null);
            return box != null;
        }

        @Override
        public boolean canContinueToUse() {
            return box != null && box.isAlive() && !box.isAwake() && self.getTarget() == null && self.hurtTime == 0 && !self.donning() && ticks < 200 && knocks < 22 + LOOK;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = knocks = 0;
        }

        @Override
        public void tick() {
            if (box == null) return;
            self.getLookControl().setLookAt(box, 40, 40);
            if (knocks == 0 && self.distanceToSqr(box) > 2.6) {
                if (ticks++ % 10 == 0) self.getNavigation().moveTo(box, 0.9);
                return;
            }
            self.getNavigation().stop();
            int k = knocks++;
            if (k == 2 || k == 9) {
                self.bump();
                box.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHELLWARD_KNOCK.get(), 0.4F, 1.5F);
            }
            if (k == 20) box.holdOpen(LOOK);
            if (k == 36) self.bump();
        }

        @Override
        public void stop() {
            box = null;
            // called away before it had knocked, it soon tries again
            readyAt = self.tickCount + (knocks < 3 && ticks < 200 ? 40 : EndFolkConfig.knockRest() + self.getRandom().nextInt(EndFolkConfig.knockRest()));
        }
    }

    // ---- the snap ----

    /** Whoever stands against it while it fights: it gapes, shivering, then slams its shell on them. Gaping, it has no armour. */
    public static final class SnapGoal extends Goal implements WindUp {
        private final Shulker s;
        @Nullable private LivingEntity prey;
        private int ticks, readyAt, windup;

        SnapGoal(Shulker s) {
            this.s = s;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean windingUp() {
            return prey != null && ticks <= windup;
        }

        private boolean within(LivingEntity t) {
            return new AABB(s.blockPosition()).inflate(EndFolkConfig.snapReach()).intersects(t.getBoundingBox()) && s.hasLineOfSight(t); // not through a wall
        }

        @Override
        public boolean canUse() {
            LivingEntity t = s.getTarget();
            return EndFolkConfig.snapWindup() > 0 && s.tickCount >= readyAt && ours(s) && survivor(t) && within(t) && s.level().getDifficulty() != Difficulty.PEACEFUL
                    && AttackTurns.claim(s, t, EndFolkConfig.snapWindup());
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < windup + EndFolkConfig.snapShut() && (ticks > windup || prey != null && prey.isAlive());
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            prey = s.getTarget();
            ticks = 0;
            windup = EndFolkConfig.snapWindup();
            lid(s).endoverhaul$lid(WIDE);
            Gestures.play(s, Gesture.SHIVER, windup);
            s.playSound(SoundEvents.SHULKER_AMBIENT, 1.2F, 0.5F);
        }

        @Override
        public void tick() {
            if (prey == null) return;
            s.getLookControl().setLookAt(prey, 180, 180);
            if (++ticks != windup) return;
            lid(s).endoverhaul$lid(SHUT);
            slam(s);
            Gestures.play(s, Gesture.SNAP, 6);
            s.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHULKER_SNAP.get(), 1.0F, 1.0F);
            AttackTurns.release(s, prey);
            if (!survivor(prey) || !within(prey)) return;
            prey.hurt(s.damageSources().mobAttack(s), (float) EndFolkConfig.snapDamage());
            Vec3 off = prey.position().subtract(s.position()).multiply(1, 0, 1);
            Direction way = s.getAttachFace().getOpposite();
            if (way.getAxis().isHorizontal()) off = off.normalize().add(way.getStepX(), 0, way.getStepZ());
            if (off.lengthSqr() < 1.0E-4) off = new Vec3(s.getRandom().nextDouble() - 0.5, 0, s.getRandom().nextDouble() - 0.5);
            prey.knockback(EndFolkConfig.snapKnockback(), -off.x, -off.z);
            prey.hurtMarked = true;
        }

        @Override
        public void stop() {
            if (prey != null && ticks < windup) {
                AttackTurns.release(s, prey);
                Gestures.play(s, Gesture.NONE, 0);
                lid(s).endoverhaul$lid(SHUT);
            }
            readyAt = s.tickCount + EndFolkConfig.snapCooldown();
            prey = null;
        }
    }
}
