package io.github.rowena151.endoverhaul.peeled;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The Peeled (bestiary sphere 2): an Enderman far from every anchor, unwinding toward the First it once was. It wanders
 * alone and takes no blocks. A glance does nothing, but hold its eyes a few seconds and it slowly looks back, then comes
 * for you; struck, it fights like an Enderman. Unlike an Enderman it can be leashed; led to a First well's Void Well
 * it steps in, and the well is supercharged.
 */
public class Peeled extends EnderMan implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.entity.InSight.Kept, io.github.rowena151.endoverhaul.alive.Manners.Mannered {
    private static final String MODEL = "peeled";
    /**
     * Standing (scripts/models/peeled_anims.py): its unsteady idle, picking at its peeling arm, a twitch, a too-slow look
     * round, scratching its peeling back, losing its balance, staring at a hand that half remembers the stretch-phase.
     */
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES = io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle",
            "idle_pick", "idle_twitch", "idle_look", "idle_scratch", "idle_stumble", "idle_remember", "idle_doze", "idle_sway");
    /**
     * Blocks a second each locomotion clip's feet are planted at: step / (stance * length) / 16 with the step, stance
     * and length in peeled_anims.py (walk 22 px, 0.62, 1.1 s; run 29, 0.4, 0.55 s; led 14, 0.7, 1.6 s).
     */
    private static final double WALK_SPEED = 2.02, RUN_SPEED = 8.24, LED_SPEED = 0.78;
    private static final software.bernie.geckolib.animation.RawAnimation WALK = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "walk"),
            RUN = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "run"),
            LED = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "led"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    private int lastGlimpse = -20;
    /** The player whose stare it is returning, and the game time it attacks; null when it isn't looking back. */
    @Nullable
    private java.util.UUID lookingBackAt;
    private long lookBackEnds;

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 50);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && getTarget() == null && lookingBackAt == null && !isLeashed() && hurtTime == 0;
    }

    /** Swims chest deep; the usual 0.4 blocks would stand one this tall on the water. Against a bank it rises to climb out. */
    @Override
    public double getFluidJumpThreshold() {
        return horizontalCollision ? super.getFluidJumpThreshold() : Math.max(super.getFluidJumpThreshold(), 0.5 * getBbHeight());
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new io.github.rowena151.endoverhaul.anim.GaitController<>(this, "base", 5, state -> {
            software.bernie.geckolib.animation.RawAnimation pose = basePose(state.isMoving());
            double nominal = pose == WALK ? WALK_SPEED : pose == RUN ? RUN_SPEED : pose == LED ? LED_SPEED : 0;
            state.setControllerSpeed(nominal > 0 ? io.github.rowena151.endoverhaul.anim.Anims.gait(this, nominal, 0.5F, 1.8F) : 1F);
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, false, (p, clip) -> !p.isLeashed() && !p.isCreepy(), MOMENTS.keySet()));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.fightActions(this, MODEL, "provoked", "swipe_windup", "swipe", "backhand_windup", "backhand", "swipe_miss",
                "whip_windup", "whip", "whip_miss", "stretch_glimpse", "step_in", "hurt"));
    }

    /** Dead, on a lead, running at what provoked it, walking, or standing. */
    private software.bernie.geckolib.animation.RawAnimation basePose(boolean moving) {
        if (isDeadOrDying()) return DEATH;
        if (isLeashed()) return LED;
        if (moving) return isCreepy() ? RUN : WALK;
        return IDLES.pick(this);
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    public void setTarget(@Nullable net.minecraft.world.entity.LivingEntity target) {
        boolean fresh = target != null && getTarget() == null;
        super.setTarget(target);
        if (fresh) playAction("provoked");
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !WindUp.of(this)) playAction("hurt");
        return hit;
    }

    public Peeled(EntityType<? extends Peeled> type, Level level) {
        super(type, level);
        xpReward = io.github.rowena151.endoverhaul.config.FirstConfig.peeledXp(); // peeledDrops.xp (an Enderman gives 5)
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EnderMan.createAttributes().add(Attributes.MAX_HEALTH, 30.0);
    }

    @Override
    protected void registerGoals() {
        // An Enderman's goals without the stare, the block taking and the Endermite hunting.
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookBackGoal());
        goalSelector.addGoal(2, new SwingGoal(this, 1.0,
                Swing.of(MobCombatConfig.PEELED_RIGHT, "swipe_windup", "swipe", "swipe_miss", 3, ModSounds.PEELED_WINDUP, ModSounds.PEELED_SWIPE).then(1),
                Swing.of(MobCombatConfig.PEELED_LEFT, "backhand_windup", "backhand", "swipe_miss", 3, null, ModSounds.PEELED_SWIPE).asFollowUp(),
                Swing.of(MobCombatConfig.PEELED_WHIP, "whip_windup", "whip", "whip_miss", 3, ModSounds.PEELED_STRETCH, ModSounds.PEELED_WHIP).marked()) {
            /** Sparks run into the claw it lifts for a swipe; for the whip its hand rakes up the ground as well. */
            @Override
            protected void mark(Swing s, int left) {
                super.mark(s, left);
                if (!(level() instanceof ServerLevel sl) || left <= s.lead()) return;
                net.minecraft.world.phys.Vec3 back = net.minecraft.world.phys.Vec3.directionFromRotation(0, yBodyRot).scale(-1);
                if (s.line()) io.github.rowena151.endoverhaul.combat.Effort.rake(sl, getRandom(), position().add(back), position().add(back.scale(1.4)).add(0, 1.2, 0), 0.7, 2);
                else io.github.rowena151.endoverhaul.combat.Effort.gather(sl, getRandom(), position().add(back.scale(0.3)).add(0, getBbHeight() * 0.95, 0), 1.1, 2);
            }
        });
        goalSelector.addGoal(5, new io.github.rowena151.endoverhaul.alive.Manners.Hold(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8, 0.0F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean canBeLeashed() {
        return isAlive() && getTarget() == null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel sl && isAlive()) {
            if (isLeashed() && tickCount % 10 == 0)
                BottledVoidMoteItem.nearestWell(sl, blockPosition(), EndOverhaulConfig.peeledWellRange()).ifPresent(w -> stepIn(sl, w));
            if (isAlive()) stareBack(sl);
            if (!isRemoved()) manners.tick(sl);
        }
    }

    /**
     * Eye contact: a player who holds its eyes for peeled.stareTicks (tracked by EndermanCalm, like an Enderman's stare)
     * is noticed. It stops, turns its head and looks back for peeled.lookBackTicks, then attacks. Looking away during
     * the look back doesn't save you. A carved pumpkin or a dragon head hides the gaze;
     * one on a lead pays stares no mind.
     */
    protected void stareBack(ServerLevel sl) {
        var target = letGo(sl);
        if (target != null || isLeashed()) {
            lookingBackAt = null;
            return;
        }
        long now = sl.getGameTime();
        if (lookingBackAt == null) {
            if (tickCount % 2 != 0) return;
            double r = EndOverhaulConfig.stareRange();
            for (Player p : sl.players()) {
                if (p.distanceToSqr(this) > r * r || !p.canBeSeenAsEnemy() || io.github.rowena151.endoverhaul.domain.EndermanCalm.hidesGaze(p, this)) continue;
                if (io.github.rowena151.endoverhaul.domain.EndermanCalm.stareTicks(p, this, now) >= EndOverhaulConfig.peeledStareTicks()) {
                    lookingBackAt = p.getUUID();
                    lookBackEnds = now + EndOverhaulConfig.peeledLookBackTicks();
                    sl.playSound(null, getX(), getEyeY(), getZ(), ModSounds.PEELED_AMBIENT.get(), getSoundSource(), 1.0F, 0.75F);
                    break;
                }
            }
            if (lookingBackAt == null) return;
        }
        Player p = sl.getPlayerByUUID(lookingBackAt);
        if (p == null || !p.isAlive() || !p.canBeSeenAsEnemy() || p.level() != sl || io.github.rowena151.endoverhaul.domain.EndermanCalm.hidesGaze(p, this)
                || p.distanceToSqr(this) > EndOverhaulConfig.stareRange() * (double) EndOverhaulConfig.stareRange()) {
            lookingBackAt = null;
            return;
        }
        // LookBackGoal holds it frozen, its head turned on you, until then.
        if (now >= lookBackEnds) {
            lookingBackAt = null;
            setTarget(p);
        }
    }

    /** Its target still, once it has let go of one who died, left, or got away: a target set here has no target goal to drop it. */
    @Nullable
    protected net.minecraft.world.entity.LivingEntity letGo(ServerLevel sl) {
        var target = getTarget();
        if (target != null && (!target.isAlive() || target.isRemoved() || target.level() != sl || !canAttack(target)
                || distanceToSqr(target) > getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE)
                        * getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE))) {
            setTarget(null);
            return null;
        }
        return target;
    }

    /** While it looks back at a starer: it stands still and its head stays on them. */
    private final class LookBackGoal extends net.minecraft.world.entity.ai.goal.Goal {
        LookBackGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return lookingBackAt != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (lookingBackAt != null && level().getPlayerByUUID(lookingBackAt) instanceof Player p)
                getLookControl().setLookAt(p, 360F, 360F);
        }
    }

    /** Whether it is looking back at a player who held its eyes (about to attack). Public for tests. */
    public boolean isLookingBack() {
        return lookingBackAt != null;
    }

    /**
     * At a village well: the First gather, it steps in, and the well is supercharged; a moment later a First steps out
     * and joins the village (below its {@code peeled.villageCap}). Returns the Heart, or null.
     */
    @Nullable
    public WellHeartBlockEntity stepIn(ServerLevel level, BlockPos well) {
        WellHeartBlockEntity heart = WellHeartBlockEntity.near(level, well);
        // Only a living village's well: one with a Heart and First still keeping it.
        // First must be there to gather: not a village gone quiet (hidden) or emptied.
        if (heart == null || heart.hidden(level.getGameTime()) || heart.first(level).isEmpty()) return null;
        heart.supercharge(level);
        // ...and a moment later, unless the village is at its ceiling, a full First steps out and joins it (docs/19).
        heart.peeledSteppedIn(level);
        for (TheFirst f : level.getEntitiesOfClass(TheFirst.class, new AABB(well).inflate(EndOverhaulConfig.firstOfferRadius() * 2), TheFirst::isAlive))
            f.getLookControl().setLookAt(getX(), getEyeY(), getZ());
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), well.getX() + 0.5, well.getY() + 1, well.getZ() + 0.5, 60, 0.6, 1.2, 0.6, 0.05);
        level.sendParticles(ParticleTypes.SCULK_SOUL, well.getX() + 0.5, well.getY() + 1, well.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
        level.playSound(null, well, ModSounds.WELL_SWALLOW.get(), SoundSource.NEUTRAL, 1.2F, 0.6F);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(getLeashHolder(), io.github.rowena151.endoverhaul.advancement.Moment.PEELED_RETURNED);
        dropLeash(true, true);
        // it goes to the well and down into it (the clip itself takes the last quarter of a block)
        double top = Math.max(0, level.getBlockState(well).getShape(level, well).max(net.minecraft.core.Direction.Axis.Y));
        net.minecraft.world.phys.Vec3 middle = new net.minecraft.world.phys.Vec3(well.getX() + 0.5, well.getY() + top, well.getZ() + 0.5);
        net.minecraft.world.phys.Vec3 way = middle.subtract(position()).multiply(1, 0, 1);
        io.github.rowena151.endoverhaul.anim.Parting.leave(this, "step_in", STEP_IN_TICKS, middle.subtract(way.normalize().scale(Math.min(0.25, way.length()))), 26);
        discard();
        return heart;
    }

    /** How long it is seen to go down into a well: its clip, to where it is out of sight. */
    private static final int STEP_IN_TICKS = 57;

    /** It no longer teleports: where an Enderman would blink away, the Peeled only half remembers how (a glimpse). */
    @Override
    protected boolean teleport() {
        // At most once a second: vanilla may ask again and again in one tick.
        if (tickCount - lastGlimpse >= 20) {
            lastGlimpse = tickCount;
            if (!WindUp.of(this)) playAction("stretch_glimpse");
        }
        return false;
    }

    /** A Peeled on a lead is being taken somewhere: it never despawns, nor in Peaceful (it only fights back). Nobody sees one blink out. */
    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return !isLeashed() && !io.github.rowena151.endoverhaul.entity.InSight.lately(this);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true; // placed by its own spawner, whose rules are the habitat
    }

    /** Ticks it lies dying: long enough for its death animation (2.2 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 44;

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isCreepy() ? io.github.rowena151.endoverhaul.registry.ModSounds.PEELED_SCREAM.get() : io.github.rowena151.endoverhaul.registry.ModSounds.PEELED_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.PEELED_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.PEELED_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds

    /** Its own stare, heard only by who it stares at (vanilla's plays the Enderman's). */
    @Override
    public void playStareSound() {
        if (isSilent() || tickCount < nextStare) return;
        nextStare = tickCount + 400;
        level().playLocalSound(getX(), getEyeY(), getZ(), ModSounds.PEELED_STARE.get(), getSoundSource(), 2.5F, 1.0F, false);
    }

    private int nextStare;
}
