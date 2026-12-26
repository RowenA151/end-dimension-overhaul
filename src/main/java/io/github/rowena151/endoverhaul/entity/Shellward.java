package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import io.github.rowena151.endoverhaul.telegraph.Stirred;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Shellward (2026-12-17): a small guard of the Keeper's hall. The builders housed a Shellless Shulker in a box of
 * the Keeper's banded End Stone, bound it shut with chain and set it on four stubby stone feet. It stands shut at its
 * post until a player comes within {@code wakeRange}, hurts it, or the Keeper wakes; with no one to fight for a while
 * it walks home and shuts again.
 * <ul>
 * <li>Shut, it takes only {@code shutDamageTaken} of any damage.
 * <li>To attack at range it opens its lid and its Eye charges a small Glare ({@code glareWindup} ticks: air streams into
 *     it, faster and faster, and its seams flicker) that only lands if the target is still in sight when it fires: the hall's pillars are
 *     the answer, as with the Keeper's own Glare. It stays open {@code openAfterGlare} ticks after; open, it takes full
 *     damage.
 * <li>Up close it shoves with its shell (a heavy knockback).
 * </ul>
 * When it breaks, the Shellless inside crawls out at {@code releaseChance}; the Keeper's death breaks every Shellward of
 * its hall ({@link KeeperCompanions}).
 */
public class Shellward extends Monster implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered, KeeperAlly {
    private static final EntityDataAccessor<Boolean> DATA_OPEN = SynchedEntityData.defineId(Shellward.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(Shellward.class, EntityDataSerializers.BOOLEAN);
    /** Charging a Glare (synced: the model braces and its Eye swells, the seams brighten). */
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(Shellward.class, EntityDataSerializers.BOOLEAN);
    private int glareCooldown = 20, glareWindup = -1, openFor, idle;
    @Nullable
    private LivingEntity aim;

    public Shellward(EntityType<? extends Shellward> type, Level level) {
        super(type, level);
        xpReward = io.github.rowena151.endoverhaul.config.KeeperCombatConfig.shellwardXp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, EndOverhaulConfig.shellwardHealth())
                .add(Attributes.ARMOR, EndOverhaulConfig.shellwardArmor())
                .add(Attributes.ATTACK_DAMAGE, EndOverhaulConfig.shellwardBash())
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.shellwardSpeed())
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_OPEN, false);
        b.define(DATA_AWAKE, false);
        b.define(DATA_CHARGING, false);
    }

    /** Lid up: its Eye is out and it takes full damage (synced, for the model). */
    public boolean isOpen() {
        return entityData.get(DATA_OPEN);
    }

    public boolean isAwake() {
        return entityData.get(DATA_AWAKE);
    }

    public boolean isCharging() {
        return level().isClientSide ? entityData.get(DATA_CHARGING) : glareWindup >= 0;
    }

    /** Stand guard here: it keeps within {@code leash} of the post. */
    public void setPost(BlockPos post) {
        restrictTo(post, EndOverhaulConfig.shellwardLeash());
    }

    /**
     * Stands one shut at {@code pos}, its face to {@code facing}, for as long as it lives: for a structure's guard. It wakes at
     * a player close by, at a blow, and at a chest or vault near it being used. World gen: thread safe; false if it couldn't.
     */
    public static boolean place(net.minecraft.world.level.ServerLevelAccessor level, BlockPos pos, net.minecraft.core.Direction facing) {
        Shellward ward = io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.SHELLWARD.get().create(level.getLevel());
        if (ward == null) return false;
        float turn = facing.toYRot();
        ward.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, turn, 0);
        ward.setYHeadRot(turn);
        ward.setYBodyRot(turn);
        ward.setPost(pos);
        ward.setPersistenceRequired();
        ward.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level.addFreshEntityWithPassengers(ward);
        return true;
    }

    /** Wake it (the Keeper waking, a player close by or a blow); {@code target} is who to turn on, if anyone. */
    public void wake(@Nullable LivingEntity target) {
        if (target != null && KeeperAlly.allied(this, target)) target = null;
        if (!isAwake()) {
            entityData.set(DATA_AWAKE, true);
            playSound(ModSounds.SHELLWARD_OPEN.get(), 1.0F, 0.8F);
        }
        idle = 0;
        if (target != null && validTarget(target) && (getTarget() == null || !getTarget().isAlive())) setTarget(target);
    }

    /** Test hook: lift the lid for {@code ticks}. */
    public void holdOpen(int ticks) {
        openFor = ticks;
        entityData.set(DATA_OPEN, ticks > 0);
    }

    /** Test hook: ticks before it may Glare again. */
    public void setGlareCooldown(int ticks) {
        glareCooldown = ticks;
    }

    private static boolean validTarget(LivingEntity e) {
        return !(e instanceof KeeperAlly) && (!(e instanceof Player p) || (!p.isCreative() && !p.isSpectator()));
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return KeeperAlly.allied(this, other) || super.isAlliedTo(other);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GlareGoal());
        goalSelector.addGoal(2, new AwakeGoal(new SwingGoal(this, 1.1,
                Swing.of(MobCombatConfig.SHELLWARD_BASH, "bash_windup", "bash", "bash_miss", 3, ModSounds.SHELLWARD_REAR, ModSounds.SHELLWARD_LUNGE))));
        goalSelector.addGoal(3, new AwakeGoal(new MoveTowardsRestrictionGoal(this, 0.9)));
        goalSelector.addGoal(4, new AwakeGoal(new GoHomeGoal()));
        goalSelector.addGoal(5, new io.github.rowena151.endoverhaul.alive.Manners.Hold(this));
        goalSelector.addGoal(7, new AwakeGoal(new LookAtPlayerGoal(this, Player.class, 10.0F)));
        // Target goals keep running through a Glare (stopping one drops the target): they only need it awake.
        targetSelector.addGoal(1, new AwakeGoal(new HurtByTargetGoal(this), true));
        targetSelector.addGoal(2, new AwakeGoal(new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> validTarget(p) && tickCount >= rearing), true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (glareCooldown > 0) glareCooldown--;
        if (openFor > 0) openFor--;
        boolean open = glareWindup >= 0 || openFor > 0;
        if (open != isOpen()) {
            entityData.set(DATA_OPEN, open);
            playSound(open ? ModSounds.SHELLWARD_OPEN.get() : ModSounds.SHELLWARD_CLOSE.get(), 1.0F, 1.0F);
        }
        if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && getTarget() != null) super.setTarget(null);
        if (level() instanceof ServerLevel msl) manners.tick(msl);
        if (!isAwake()) {
            peek();
            if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return; // it stands shut at its post
            Player p = level().getNearestPlayer(getX(), getY(), getZ(), EndOverhaulConfig.shellwardWakeRange(),
                    e -> e instanceof Player q && !q.isSpectator() && validTarget(q));
            if (p != null) rouse(p);
            else bowedTo();
            return;
        }
        LivingEntity t = getTarget();
        if (t != null && t.isAlive() || io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) != null || io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null
                || io.github.rowena151.endoverhaul.alive.Encounters.busy(this)) {
            idle = 0;
        } else if (++idle > EndOverhaulConfig.shellwardRestTicks() && atPost() && !open) {
            entityData.set(DATA_AWAKE, false); // home and no one about: it shuts and stands guard again
            playSound(ModSounds.SHELLWARD_CLOSE.get(), 1.0F, 0.8F);
            idle = 0;
        }
    }

    private static final String PEEK = "dormant_peek", CAUGHT_AT_IT = "dormant_caught", BOW = "dormant_bow";
    /** Until when, just woken, it only rears up at whoever woke it, and from when it would do that again (its own ticks). */
    private int rearing = -1, rearAgain;

    /** Somebody has come too near its post: it is up on its hind feet at them first, and then it goes for them. */
    private void rouse(Player p) {
        boolean show = io.github.rowena151.endoverhaul.config.MobLifeConfig.anticRate() > 0 && tickCount >= rearAgain && onGround() && !getTags().contains(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG)
                && io.github.rowena151.endoverhaul.alive.antic.Antics.ask(this, "rear_up");
        wake(show ? null : p);
        if (!show) return;
        rearing = tickCount + 80;
        rearAgain = tickCount + io.github.rowena151.endoverhaul.config.MobLifeConfig.anticWarnCooldown();
    }

    /** Who last crouched to it, how often, and until when that counts. */
    private boolean crouched;
    private int bows, bowUntil, bowAgain;

    /** Shut at its post, it knows a bow from outside its reach: two crouches, and it gets up, dips and sits again. */
    private void bowedTo() {
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), 14, q -> !q.isSpectator() && !q.isInvisible());
        if (p == null) {
            crouched = false;
            bows = 0;
            return;
        }
        boolean down = p.isCrouching();
        if (down && !crouched) {
            bows = tickCount < bowUntil ? bows + 1 : 1;
            bowUntil = tickCount + 40;
        }
        crouched = down;
        if (bows < 2 || down) return;
        bows = 0;
        if (tickCount < bowAgain || io.github.rowena151.endoverhaul.config.MobLifeConfig.anticRate() <= 0 || peeking() || !hasLineOfSight(p)) return;
        if (manners.show(BOW, p.getEyePosition())) bowAgain = tickCount + 400;
    }

    /** Plays one of its moments at its post at once. For films. */
    public boolean showAtPost(String clip) {
        return manners.show(clip, null);
    }

    /** Ticks into its peek at which the Eye is open, and shut again. As cosines: your look that near to it has it in view, and catches it; further off than UNSEEN your back is turned; and how far to its side it sees. */
    private static final int PEEK_FROM = 24, PEEK_TO = 118;
    private static final double CAUGHT = 0.65, UNSEEN = 0.1, SEES = 0.35;
    /** When its peek began, and from when it may peek again (its own ticks). */
    private int peekedAt = -10000, peekAgain = 100;

    /** Shut at its post, it lifts the lid a crack to look at whoever has their back to it; caught at it, the lid drops. */
    private void peek() {
        if (peekedAt >= 0) {
            int in = tickCount - peekedAt;
            if (in >= PEEK_TO || !PEEK.equals(manners.shown())) peekedAt = -10000;
            else if (in >= PEEK_FROM && lookedAt(CAUGHT)) {
                peekedAt = -10000;
                peekAgain = tickCount + 2 * EndFolkConfig.wardPeekRest();
                io.github.rowena151.endoverhaul.alive.antic.Antics.play(this, CAUGHT_AT_IT, 34);
                playSound(ModSounds.SHELLWARD_CLOSE.get(), 0.9F, 1.1F);
            }
            return;
        }
        if (tickCount < peekAgain || (tickCount + getId()) % 10 != 0 || EndFolkConfig.wardPeeks() <= 0) return;
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), EndFolkConfig.wardPeeks(), q -> !q.isSpectator() && !q.isInvisible()); // nearer than its wake range it wakes
        if (p != null && !lookedAt(UNSEEN)) peekAt(p);
    }

    /** The lid lifts a crack, and the Eye looks at {@code who}. False if it can't see them from where it sits, or has something else on. */
    public boolean peekAt(LivingEntity who) {
        Vec3 to = who.getEyePosition().subtract(eyeAt()).normalize();
        if (isAwake() || to.dot(Vec3.directionFromRotation(0, yBodyRot)) < SEES || !hasLineOfSight(who) || !manners.show(PEEK, who.getEyePosition())) return false;
        peekedAt = tickCount;
        peekAgain = tickCount + EndFolkConfig.wardPeekRest() + random.nextInt(EndFolkConfig.wardPeekRest());
        return true;
    }

    /** Whether it has its lid up a crack to look at somebody. */
    public boolean peeking() {
        return peekedAt >= 0;
    }

    /** Whether anyone who could see it looks its way, to within {@code cos}. */
    private boolean lookedAt(double cos) {
        for (Player p : level().players()) {
            if (p.isSpectator() || p.distanceToSqr(this) > 32 * 32) continue;
            if (p.getViewVector(1.0F).dot(getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize()) > cos && p.hasLineOfSight(this)) return true;
        }
        return false;
    }

    /** Shut and asleep it doesn't stir. */
    @Override
    public void travel(Vec3 input) {
        super.travel(!level().isClientSide && !isAwake() ? Vec3.ZERO : input);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && !KeeperAlly.allied(this, attacker)) wake(attacker);
        float dealt = amount;
        boolean shut = !isOpen() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (shut) dealt *= (float) EndOverhaulConfig.shellwardShutDamage();
        boolean hit = super.hurt(source, dealt);
        if (hit && isAlive() && !WindUp.of(this)) playAction(isOpen() ? "hurt_open" : "hurt_shut");
        return hit;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) playSound(ModSounds.SHELLWARD_BASH.get(), 1.0F, 1.0F);
        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl && random.nextDouble() < EndOverhaulConfig.shellwardRelease()) release(sl);
        if (level() instanceof ServerLevel sl && guests > 0) KeeperCrew.spill(this, sl, guests);
        guests = 0;
    }

    /** Shellless from a broken Keeper that squeezed in with the one inside. */
    private int guests;

    public int guests() {
        return guests;
    }

    /** Room for one more: it knocks about in there, and the lid sits still again. */
    public void squeezeIn(ShelllessShulker s) {
        if (s.isRemoved()) return;
        guests++;
        s.discard();
        playSound(ModSounds.SHELLLESS_SHULKER_LODGE.get(), 1.0F, 1.0F);
        if (!isCharging()) playAction(isOpen() ? "hurt_open" : "hurt_shut");
    }

    /** The Shellless inside crawls out of the broken box, still in the fight. */
    private void release(ServerLevel sl) {
        ShelllessShulker s = io.github.rowena151.endoverhaul.registry.ModShellless.SHELLLESS.get().create(sl);
        if (s == null) return;
        s.moveTo(getX(), getY() + 0.3, getZ(), getYRot(), 0);
        s.finalizeSpawn(sl, sl.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        if (isPersistenceRequired()) s.setPersistenceRequired();
        io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.passStrength(this, s);
        LivingEntity t = getTarget() != null ? getTarget() : getLastHurtByMob();
        if (t != null && t.isAlive() && validTarget(t)) s.setTarget(t);
        sl.addFreshEntity(s);
        sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 8, 0.3, 0.3, 0.3, 0.02);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** A hall's guard outlasts Peaceful (audit 2026-12-19): it stands shut at its post instead of vanishing for good. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return !io.github.rowena151.endoverhaul.config.KeeperCombatConfig.shellwardStaysOnPeaceful();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return; // on Peaceful it picks no fights
        super.setTarget(target);
    }

    @Override
    public boolean isPushable() {
        return isAwake();
    }

    /** An awake guard's goal: nothing runs while it stands shut at its post. */
    private class AwakeGoal extends Goal implements WindUp {
        private final Goal inner;
        /** Runs through a Glare too (target goals); movement goals wait while it charges. */
        private final boolean duringGlare;

        AwakeGoal(Goal inner, boolean duringGlare) {
            this.inner = inner;
            this.duringGlare = duringGlare;
            setFlags(inner.getFlags());
        }

        AwakeGoal(Goal inner) {
            this(inner, false);
        }

        @Override
        public boolean windingUp() {
            return inner instanceof WindUp w && w.windingUp();
        }

        @Override
        public boolean isInterruptable() {
            return inner.isInterruptable();
        }

        private boolean free() {
            return isAwake() && (duringGlare || glareWindup < 0);
        }

        @Override
        public boolean canUse() {
            return free() && inner.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return free() && inner.canContinueToUse();
        }

        @Override
        public void start() {
            inner.start();
        }

        @Override
        public void stop() {
            inner.stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return inner.requiresUpdateEveryTick();
        }

        @Override
        public void tick() {
            inner.tick();
        }
    }

    /** The small Glare: open, gather air into its Eye (see trackStates), and burn the target if it is still in sight. */
    private class GlareGoal extends Goal {
        GlareGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (!isAwake() || t == null || !t.isAlive() || glareCooldown > 0 || !validTarget(t)) return false;
            double d = distanceTo(t);
            return d > EndOverhaulConfig.shellwardGlareMin() && d <= EndOverhaulConfig.shellwardGlareRange() && hasLineOfSight(t)
                    && AttackTurns.claim(Shellward.this, t, EndOverhaulConfig.shellwardGlareWindup()); // one after another, not all at once
        }

        @Override
        public boolean canContinueToUse() {
            return glareWindup >= 0 && aim != null && aim.isAlive() && isAwake();
        }

        @Override
        public void start() {
            aim = getTarget();
            glareWindup = EndOverhaulConfig.shellwardGlareWindup();
            entityData.set(DATA_CHARGING, true);
            getNavigation().stop();
            playSound(ModSounds.SHELLWARD_GLARE.get(), 1.0F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.SHELLWARD_GLARE.get(), glareWindup));
        }

        @Override
        public void stop() {
            if (aim != null) AttackTurns.release(Shellward.this, aim);
            glareWindup = -1;
            entityData.set(DATA_CHARGING, false);
            aim = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (glareWindup < 0) return; // fired already: a goal can tick once more before it is stopped
            getNavigation().stop();
            getLookControl().setLookAt(aim, 30.0F, 30.0F);
            if (--glareWindup >= 0) return;
            playAction("fire");
            if (hasLineOfSight(aim) && distanceTo(aim) <= EndOverhaulConfig.shellwardGlareRange()) {
                // the first in the light takes it
                LivingEntity first = io.github.rowena151.endoverhaul.fray.Strays.between(Shellward.this, eyeAt(), aim), struck = first != null ? first : aim;
                if (level() instanceof ServerLevel sl) breatheOut(sl, struck);
                struck.hurt(damageSources().indirectMagic(Shellward.this, Shellward.this), (float) EndOverhaulConfig.shellwardGlareDamage());
                level().playSound(null, struck.blockPosition(), ModSounds.SHELLWARD_GLARE_HIT.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            } else {
                level().playSound(null, blockPosition(), ModSounds.SHELLWARD_GLARE_MISS.get(), SoundSource.HOSTILE, 0.8F, 1.0F);
            }
            glareCooldown = EndOverhaulConfig.shellwardGlareCooldown();
            openFor = EndOverhaulConfig.shellwardOpenAfter();
        }
    }

    /** What its Eye drew in goes out again, loose, all the way to whoever it burns (as with the Keeper's own Glare). */
    private void breatheOut(ServerLevel level, LivingEntity struck) {
        Vec3 from = eyeAt();
        double wide = struck.getBbWidth(), tall = struck.getBbHeight();
        for (int i = 0; i < 22; i++) { // each to a spot of its own on the body, or they would draw a line
            Vec3 to = struck.position().add((random.nextDouble() - 0.5) * wide, tall * (0.2 + 0.7 * random.nextDouble()), (random.nextDouble() - 0.5) * wide);
            Vec3 at = from.lerp(to, random.nextDouble() * 0.9).offsetRandom(random, 1.4F), left = to.subtract(at);
            level.sendParticles(ModWeather.DRAWN_AIR.get(), at.x, at.y, at.z, 0, left.x, left.y, left.z, 1.0);
        }
    }

    /** Back at its post (within a block and a half of it), or it has none. */
    private boolean atPost() {
        return !hasRestriction() || getRestrictCenter().distToCenterSqr(getX(), getY(), getZ()) <= 2.25;
    }

    /** With no one to fight it walks back to its very post (MoveTowardsRestriction only brings it inside its leash). */
    private class GoHomeGoal extends Goal {
        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && hasRestriction() && !atPost();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            BlockPos p = getRestrictCenter();
            getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.9);
        }
    }

    /** Where the Eye looks out from with the lid up. */
    private Vec3 eyeAt() {
        return position().add(0, getBbHeight() * 0.95, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", isAwake());
        if (hasRestriction()) tag.putLong("Post", getRestrictCenter().asLong()); // vanilla saves no restriction
        tag.putInt("GlareCooldown", glareCooldown);
        if (guests > 0) tag.putInt("Guests", guests);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_AWAKE, tag.getBoolean("Awake"));
        if (tag.contains("Post")) setPost(BlockPos.of(tag.getLong("Post")));
        glareCooldown = tag.getInt("GlareCooldown");
        guests = tag.getInt("Guests");
    }

    // ---- sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return isAwake() ? ModSounds.SHELLWARD_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isOpen() ? ModSounds.SHELLWARD_HURT.get() : ModSounds.SHELLWARD_HURT_SHUT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHELLWARD_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds

    // ---- model (GeckoLib) ----

    private static final String MODEL = "shellward";
    /**
     * The clips' own ground speeds at controller speed 1 (scripts/models/shellward.py prints them): a four-beat walk
     * (home at 0.9 of its speed, about 1.4 blocks a second) and a trot (closing in at 1.1, about 2.1).
     */
    private static final double WALK_BPS = 1.25, RUN_BPS = 2.10;
    /** Clip lengths in ticks (settle, wake, close). */
    private static final int SETTLE_TICKS = 36, WAKE_TICKS = 46, CLOSE_TICKS = 14;
    private static final software.bernie.geckolib.animation.RawAnimation DEATH = Anims.hold(MODEL, "death"),
            SETTLE = Anims.hold(MODEL, "settle"),
            WAKE = RawAnimation.begin().thenPlay(Anims.name(MODEL, "wake")).thenLoop(Anims.name(MODEL, "idle")),
            WALK = Anims.loop(MODEL, "walk"), RUN = Anims.loop(MODEL, "run"), BRACE = Anims.loop(MODEL, "brace"),
            OPEN = RawAnimation.begin().thenPlay(Anims.name(MODEL, "open")).thenLoop(Anims.name(MODEL, "open_idle")),
            OPEN_IDLE = Anims.loop(MODEL, "open_idle"),
            CLOSE = Anims.once(MODEL, "close"),
            CHARGE = RawAnimation.begin().thenPlay(Anims.name(MODEL, "charge")).thenLoop(Anims.name(MODEL, "charge_hold"));
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_peek", "idle_shift", "idle_rattle", "idle_yawn", "idle_tap"),
            DORMANTS = Anims.idles(MODEL, "dormant", "dormant_knock", "dormant_turn", "dormant_shuffle"); // dormant_peek is for somebody: peek
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /**
     * Client side: when it last woke or shut down, opened or closed, began charging (tickCount), its gait, and whether
     * its last opening was a plain one (held open), not the lid going up for a Glare, which the charge clip shows.
     */
    private int awakeAt = -10000, openAt = -10000, chargeAt = -10000;
    private boolean seenAwake, seenOpen, seenCharging, running, plainOpen;

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) trackStates();
    }

    /** Client side: notes each change of its synced states, so the model plays the clip that goes into the new one. */
    private void trackStates() {
        boolean awake = isAwake(), open = isOpen(), charging = isCharging();
        if (tickCount < 5) { // its first states arrive with it: already awake or open, it doesn't wake or open again
            seenAwake = awake;
            seenOpen = open;
            seenCharging = charging;
            return;
        }
        if (awake != seenAwake) {
            seenAwake = awake;
            awakeAt = tickCount;
            dust(awake ? 14 : 6);
        }
        if (open != seenOpen) {
            seenOpen = open;
            openAt = tickCount;
            // DATA_OPEN can arrive a tick after DATA_CHARGING: opening while charging is the Glare's, not a fresh open
            plainOpen = open && !charging;
        }
        if (charging != seenCharging) {
            seenCharging = charging;
            if (charging) chargeAt = tickCount;
        }
        if (charging && isAlive()) { // air streams into its Eye from the side it stares to, thicker and thicker: whoever is there sees it coming
            float far = Math.min(1, (tickCount - chargeAt) / (float) Math.max(1, EndOverhaulConfig.shellwardGlareWindup()));
            Stirred.air(level(), eyeAt(), getViewVector(1.0F), 3.5, 1.2, Vec3.ZERO, 2 + (int) (4 * far));
        }
    }

    /** Dust shaken off its stone as it wakes (or settles). */
    private void dust(int n) {
        var p = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState());
        for (int i = 0; i < n; i++)
            level().addParticle(p, getX() + (random.nextDouble() - 0.5) * 0.9, getY() + 0.5 + random.nextDouble() * 0.5, getZ() + (random.nextDouble() - 0.5) * 0.9, 0, 0, 0);
    }

    /**
     * How bright its seams glow now, 0..1 (client side, for ShellwardRenderer): a faint slow pulse while it stands
     * dormant, steady when awake, brighter open, rising to a flicker at full as a Glare charges; dark as it dies.
     */
    public float seamGlow(float partialTick) {
        float t = (tickCount + partialTick) / 20.0F;
        if (isDeadOrDying()) return Math.max(0, 1 - (deathTime + partialTick) / 30.0F) * (deathTime < 6 ? 1.0F : 0.6F);
        if (!isAwake()) return seamGlowFor(false, false, -1, t);
        return seamGlowFor(true, isOpen(), isCharging() ? (tickCount - chargeAt + partialTick) / Math.max(1, EndOverhaulConfig.shellwardGlareWindup()) : -1, t);
    }

    /** The pure part of {@link #seamGlow}: charge is the share of the Glare's wind-up gone (-1 when not charging), t seconds. */
    public static float seamGlowFor(boolean awake, boolean open, float charge, float t) {
        if (!awake) return 0.22F + 0.12F * (float) Math.sin(t * Math.PI * 2 / 6.0);
        if (charge >= 0) {
            float c = Math.min(1, charge);
            return Math.min(1, 0.65F + 0.35F * c + 0.08F * c * (float) Math.sin(t * Math.PI * 2 * (3 + 6 * c)));
        }
        return (open ? 0.7F : 0.5F) + 0.06F * (float) Math.sin(t * Math.PI * 2 / 3.0);
    }

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 28, "look_up", 60, "greet", 46, "stir", 52, PEEK, 160, CAUGHT_AT_IT, 34, BOW, 62);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && getTarget() == null && !isOpen() && !isCharging();
    }

    @Override
    public boolean dormant() {
        return !isAwake();
    }

    /** Its own, and the Keeper they guard. */
    @Override
    public boolean kin(net.minecraft.world.entity.Mob other) {
        return other instanceof KeeperAlly;
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // Base (the box and its legs): asleep at its post it sits down on its feet; it settles into that and wakes out of
        // it; awake it stands guard (peeking out, re-setting its feet, the Shellless knocking about inside), walks home
        // in a heavy four-beat walk, trots to close in, and braces planted while it charges. Its feet keep pace with the
        // ground.
        controllers.add(new io.github.rowena151.endoverhaul.anim.GaitController<>(this, "base", 4, state -> {
            state.setControllerSpeed(1);
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            if (!isAwake()) return state.setAndContinue(tickCount - awakeAt < SETTLE_TICKS ? SETTLE : DORMANTS.pick(this, EndOverhaulConfig.animIdleSlotTicks(), EndOverhaulConfig.animIdleMainShare(),
                    level().getGameTime() - (tickCount - awakeAt) + SETTLE_TICKS));
            if (tickCount - awakeAt < WAKE_TICKS) return state.setAndContinue(WAKE);
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20;
            if (state.isMoving() || ground > 0.15) {
                running = ground > (running ? 1.5 : 1.8);
                state.setControllerSpeed(Anims.gaitFor(ground, running ? RUN_BPS : WALK_BPS, 0.5F, 2.0F));
                return state.setAndContinue(running ? RUN : WALK);
            }
            running = false;
            if (isCharging()) return state.setAndContinue(BRACE);
            return state.setAndContinue(IDLES.pick(this));
        }));
        // Shell (the lid and the Shellless, over the base): it opens to charge a Glare (or when held open) and holds
        // open, looking about; it shuts with a slam. Shut, it leaves the lid to the base clips (their peeks and rattles).
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "shell", 4, state -> {
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            if (Anims.tourPose(this) != null) return software.bernie.geckolib.animation.PlayState.STOP;
            if (isCharging()) return state.setAndContinue(CHARGE);
            // A plain opening plays open and runs on into open_idle in the one clip (swapping to OPEN_IDLE would restart
            // the loop); open after a Glare, or open when it came into view, it just holds open.
            if (isOpen()) return state.setAndContinue(plainOpen && openAt > chargeAt ? OPEN : OPEN_IDLE);
            if (tickCount - openAt < CLOSE_TICKS) return state.setAndContinue(CLOSE);
            return software.bernie.geckolib.animation.PlayState.STOP;
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, false, (s, clip) -> !s.isOpen() && !s.isCharging() && s.isAwake() != (clip.equals(STIR) || clip.startsWith("dormant_")), MOMENTS.keySet()));
        controllers.add(Anims.actions(this, MODEL, "bash", "bash_windup", "bash_miss", "fire", "hurt_shut", "hurt_open").atOnce("fire"));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    /**
     * Its death (the legs giving way, the box cracking, the lid thrown off, the Shellless slumping out) plays out before it
     * goes: the 1.9 s clip after a 4-tick blend is 42 ticks, and it lies still for two more.
     */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 44 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }
}
