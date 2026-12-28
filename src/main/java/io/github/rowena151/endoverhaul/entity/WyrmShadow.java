package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.config.FlyerCombatConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.mixin.PhantomAnchorAccessor;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Wyrm's shadow (see {@link WyrmShadows}): a phantom in every rule, with its own type so clients can draw it as the
 * shadow it is (a vanilla phantom's tags never reach the client).
 */
public class WyrmShadow extends Phantom implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, InSight.Kept {
    private static final String MODEL = "wyrm_shadow";
    /** Its glide and the glide's variations (it never perches: its idles are in the air). */
    private static final Anims.Idles GLIDES = Anims.idles(MODEL, "glide", "glide_ripple", "glide_roll", "glide_snap", "glide_soar", "glide_fold", "glide_wake");
    private static final RawAnimation CIRCLE_LEFT = Anims.loop(MODEL, "circle_left"), CIRCLE_RIGHT = Anims.loop(MODEL, "circle_right"),
            SWOOP = Anims.loop(MODEL, "swoop"), CLIMB = Anims.loop(MODEL, "climb"), DEATH = Anims.hold(MODEL, "death");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public WyrmShadow(EntityType<? extends WyrmShadow> type, Level level) {
        super(type, level);
    }

    // ---- the Wyrm that cast it ----

    private static final EntityDataAccessor<Boolean> GUARD = SynchedEntityData.defineId(WyrmShadow.class, EntityDataSerializers.BOOLEAN);
    /** How far from its Wyrm it still finds back. */
    private static final double HOMING = 96;
    @javax.annotation.Nullable private java.util.UUID caster;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(GUARD, false);
    }

    /** {@code wyrm} cast it. A tended Wyrm knows people, and so does its shadow. */
    public void castBy(Wyrm wyrm) {
        caster = wyrm.getUUID();
        entityData.set(GUARD, wyrm.isTended() && MobUsesConfig.shadowGuard() > 0);
    }

    /** Cast by a tended Wyrm: it goes for monsters that hunt a player, never for the player. */
    public boolean isGuard() {
        return entityData.get(GUARD);
    }

    /** The Wyrm that cast it, if that is alive and near. */
    @javax.annotation.Nullable
    public Wyrm caster() {
        return caster != null && level() instanceof ServerLevel sl && sl.getEntity(caster) instanceof Wyrm w && w.isAlive() && w.distanceToSqr(this) < HOMING * HOMING ? w : null;
    }

    /** With nobody to hunt it goes back to its Wyrm and circles that: follow one home and it shows you where the Wyrm is. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        hurry();
        gapes();
        io.github.rowena151.endoverhaul.alive.antic.GreatAntics.meet(this);
        // Whoever else is under its swoop is bitten in its target's stead, and the swoop is over.
        if (!isGuard() && flare == 0 && turnOn != null && getDeltaMovement().y < -0.1
                && io.github.rowena151.endoverhaul.fray.Strays.touched(this, turnOn, getBoundingBox().inflate(0.2), getDeltaMovement(), false) instanceof net.minecraft.world.entity.LivingEntity other) {
            doHurtTarget(other);
            if (getTarget() == turnOn) setTarget(null);
        }
        if (tickCount % 20 != 0 || getTarget() != null) return;
        if (isGuard()) {
            net.minecraft.world.entity.Mob prey = threat();
            if (prey != null) {
                setTarget(prey);
                return;
            }
        }
        Wyrm w = caster();
        if (w != null) ((PhantomAnchorAccessor) this).endoverhaul$anchor(w.blockPosition().above(6));
    }

    /** The nearest monster in sight that hunts a player, or null. */
    @javax.annotation.Nullable
    private net.minecraft.world.entity.Mob threat() {
        int r = MobUsesConfig.shadowGuard();
        return level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(r), m -> m instanceof net.minecraft.world.entity.monster.Enemy && m.isAlive()
                && !(m instanceof WyrmShadow s && s.isGuard()) && m.getTarget() instanceof Player && m.distanceToSqr(this) <= r * r && hasLineOfSight(m))
                .stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(this))).orElse(null);
    }

    /** Swept into a Glass Bottle {@code by} holds up: what is in it then hides whoever drinks it. Returns whether it went in. */
    public boolean bottle(Player by, InteractionHand hand) {
        ItemStack held = by.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE) || !MobUsesConfig.shadowBottling() || isGuard() || getTags().contains(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG) || !isAlive() || !(level() instanceof ServerLevel sl)) return false;
        by.setItemInHand(hand, ItemUtils.createFilledResult(held, by, PotionContents.createItemStack(Items.POTION, Potions.INVISIBILITY)));
        by.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
        level().playSound(null, by.blockPosition(), net.minecraft.sounds.SoundEvents.BOTTLE_FILL_DRAGONBREATH, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.8F);
        gameEvent(net.minecraft.world.level.gameevent.GameEvent.FLUID_PICKUP, by);
        sl.sendParticles(ModWeather.ABYSS_BREATH.get(), getX(), getY() + 0.2, getZ(), 16, 0.5, 0.2, 0.5, 0.02);
        if (turnOn != null) AttackTurns.release(this, turnOn);
        turnOn = null;
        discard();
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).is(Items.GLASS_BOTTLE) || isGuard() || !isAlive()) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        return bottle(player, hand) ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
    }

    /** Its box is much smaller than its wings: by that it would go out at 37 blocks. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = io.github.rowena151.endoverhaul.config.SkyLifeConfig.shadowSeenFrom() * getViewScale();
        return distance < far * far;
    }

    /** Never out of clear air before a player's eyes. Nobody looking, it may go, or they would pile up. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return super.removeWhenFarAway(distance) && !InSight.lately(this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (caster != null) tag.putUUID("Caster", caster);
        tag.putBoolean("Guard", isGuard());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        caster = tag.hasUUID("Caster") ? tag.getUUID("Caster") : null;
        entityData.set(GUARD, tag.getBoolean("Guard"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 6, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(poseSpeed(pose));
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.fightActions(this, MODEL, "spawn", "gape", "bite", "bite_miss", "recoil", "hurt", "flare"));
        controllers.add(Anims.manners(this, MODEL, true, (me, clip) -> true, java.util.List.of()));
    }

    /**
     * The beats follow its speed through the air, the climb and dive included (it flies with gravity off but is not
     * NoGravity): the glide, circles and climb made for ~5 blocks/s, the dive for ~10; the death and the glide's
     * variations (idles, sized to an idle slot) at their own pace.
     */
    private float poseSpeed(RawAnimation pose) {
        if (pose == DEATH || (pose != GLIDES.clips().get(0) && GLIDES.clips().contains(pose))) return 1.0F;
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        double speed = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20;
        return pose == SWOOP ? Anims.gaitFor(speed, 10.0, 0.8F, 1.4F) : Anims.gaitFor(speed, 5.0, 0.75F, 1.4F);
    }

    /** Client: its turn rate (degrees a tick, smoothed; + to the right) and which way it is circling (0 straight). */
    private float turnRate;
    private int turning;

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            turnRate += (net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO) - turnRate) * 0.3F;
            if (Math.abs(turnRate) > 1.6F) turning = turnRate > 0 ? 1 : -1;
            else if (Math.abs(turnRate) < 0.7F || Math.signum(turnRate) != turning) turning = 0;
        }
    }

    /** Ticks it still hangs in the air before the swoop it has called, and how much longer it may wait for its turn. */
    private int flare, wait;
    /** Whom it holds a turn on, from the end of its flare to the end of its swoop. */
    @javax.annotation.Nullable private net.minecraft.world.entity.LivingEntity turnOn;

    /** Vanilla drops the target as each swoop ends, whether it bit, was struck or met a wall: its turn is over then. */
    @Override
    public void setTarget(@javax.annotation.Nullable net.minecraft.world.entity.LivingEntity target) {
        if (isGuard() && target instanceof Player) return; // vanilla offers it one every few seconds: it keeps to the monster it is after
        if (turnOn != null && target != turnOn) {
            AttackTurns.release(this, turnOn);
            turnOn = null;
        }
        if (target == null) swooping = false;
        super.setTarget(target);
    }

    /** In a fight with another creature it doesn't circle for ten seconds between two swoops. */
    private void hurry() {
        if (io.github.rowena151.endoverhaul.fray.Frays.foe(this) == null) return;
        for (var g : goalSelector.getAvailableGoals()) if (g.getGoal() instanceof io.github.rowena151.endoverhaul.mixin.PhantomSweepAccessor s) {
            int most = io.github.rowena151.endoverhaul.fray.Frays.pace(this, getTarget(), 100); // it counts every other tick
            if (s.endoverhaul$nextSweep() > most) s.endoverhaul$nextSweep(most);
        }
    }

    /** Ticks its jaws have been open over whoever it dives at (0: shut; below it, ticks until they may open again), and whether it is on its way down in a swoop. */
    private int gape;
    private boolean swooping;

    /** Its jaws open just before it is on its prey, so the bite shuts them. They clap on air if the prey is not there. */
    private void gapes() {
        net.minecraft.world.entity.LivingEntity t = getTarget();
        net.minecraft.world.phys.Vec3 v = getDeltaMovement();
        net.minecraft.world.phys.Vec3 to = t == null ? net.minecraft.world.phys.Vec3.ZERO : t.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
        boolean nearing = t != null && swooping && to.dot(v) > 0;
        if (gape < 0) gape++;
        else if (gape == 0) {
            double gap = to.length() - (t == null ? 0 : (t.getBbWidth() + getBbWidth()) / 2);
            if (nearing && gap < v.length() * FlyerCombatConfig.gapeLead()) {
                gape = 1;
                triggerAnim(Anims.ACTION, "gape");
            }
        } else if (++gape > FlyerCombatConfig.gapeMost() || !nearing) {
            shut();
            triggerAnim(Anims.ACTION, "bite_miss");
            missed++;
            playSound(ModSounds.WYRM_SHADOW_BITE.get(), 0.5F, 1.25F);
        }
    }

    private void shut() {
        gape = -FlyerCombatConfig.gapeRest();
        swooping = false;
    }

    private int missed;

    /** Tests: how often its jaws have clapped on nothing. */
    public int missedForTests() {
        return missed;
    }

    /** Are its jaws open over its prey? */
    public boolean isGaping() {
        return gape > 0;
    }

    /** Is it hanging there, about to swoop? */
    public boolean isFlaring() {
        return flare > 0;
    }

    /** The swoop begins (vanilla calls out as it does): first it hangs there, wings spread, for all to see. */
    private void beginFlare() {
        swooping = FlyerCombatConfig.flareTicks() <= 0;
        if (swooping) {
            super.playSound(ModSounds.WYRM_SHADOW_SWOOP.get(), 10.0F, 1.0F);
            return;
        }
        flare = FlyerCombatConfig.flareTicks();
        wait = FlyerCombatConfig.flareWait();
        triggerAnim(Anims.ACTION, "flare");
        super.playSound(ModSounds.WYRM_SHADOW_FLARE.get(), 4.0F, 0.95F + random.nextFloat() * 0.1F);
    }

    /** Where what it does with itself takes it ({@code alive/antic/GreatPastimes}), blocks a tick; for this tick only. */
    @javax.annotation.Nullable private net.minecraft.world.phys.Vec3 drift;
    private float driftYaw;
    /** Where it is on its way to for that, and until when. */
    @javax.annotation.Nullable private net.minecraft.world.phys.Vec3 bound;
    private int boundUntil;

    public void drift(net.minecraft.world.phys.Vec3 way, float yaw) {
        drift = way;
        driftYaw = yaw;
        bound = null;
    }

    public void sendTo(net.minecraft.world.phys.Vec3 to, int ticks) {
        bound = to;
        boundUntil = tickCount + ticks;
    }

    /** At peace, it goes its own way instead of a phantom's. */
    private void stray() {
        if (bound != null && (tickCount > boundUntil || getTarget() != null || distanceToSqr(bound) < 0.5)) bound = null;
        if (getTarget() != null) drift = null;
        if (drift == null && bound != null) {
            net.minecraft.world.phys.Vec3 way = bound.subtract(position());
            drift = getDeltaMovement().lerp(way.normalize().scale(Math.min(0.3, 0.06 + way.length() * 0.12)), 0.25);
            driftYaw = net.minecraft.util.Mth.approachDegrees(getYRot(), (float) (net.minecraft.util.Mth.atan2(way.z, way.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90, 12);
        }
        if (drift == null) return;
        setDeltaMovement(getDeltaMovement().lerp(drift, 0.6));
        setYRot(driftYaw);
        yBodyRot = yHeadRot = driftYaw;
        setXRot(getXRot() * 0.7F);
        drift = null;
    }

    @Override
    public void travel(net.minecraft.world.phys.Vec3 input) {
        if (!level().isClientSide) stray();
        if (flare > 0 && !level().isClientSide) {
            net.minecraft.world.entity.LivingEntity t = getTarget();
            if (t == null || !isAlive()) {
                flare = 0;
                stopTriggeredAnim(Anims.ACTION, "flare");
            }
            else {
                setDeltaMovement(getDeltaMovement().multiply(0.7, 0.5, 0.7).add(0, 0.015, 0));
                float yaw = (float) (net.minecraft.util.Mth.atan2(t.getZ() - getZ(), t.getX() - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
                setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 15.0F));
                yBodyRot = getYRot();
                // The last tick waits for its turn, a while.
                boolean mine = flare <= 1 && AttackTurns.claim(this, t, 20);
                if (mine) turnOn = t;
                if (flare > 1 || mine || --wait <= 0) flare--;
                if (flare == 0) stopTriggeredAnim(Anims.ACTION, "flare");
                if (flare == 0) swooping = true;
                if (flare == 0) super.playSound(ModSounds.WYRM_SHADOW_SWOOP.get(), 10.0F, 0.95F + random.nextFloat() * 0.1F);
            }
        }
        super.travel(input);
    }

    /** Dead, diving on its prey, climbing away after it, circling (banked into the turn), or gliding (with its idles). */
    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        double dy = getY() - yo;
        if (dy < -0.15) return SWOOP;
        if (dy > 0.12) return CLIMB;
        if (turning != 0) return turning > 0 ? CIRCLE_RIGHT : CIRCLE_LEFT;
        return GLIDES.pick(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** It unfolds out of the Wyrm's shadow (once, when cast: not again whenever a client starts to see it). */
    public void unfold() {
        if (!level().isClientSide) triggerAnim(Anims.ACTION, "spawn");
    }

    /** A shadow is the End's only phantom: its slayer gets the phantom's lines in Monster Hunter and Monsters Hunted. */
    /** However it spawns (a spawn egg too), it is a Wyrm's shadow: tagged, smaller, half the health and bite (T22a). */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType type, @javax.annotation.Nullable net.minecraft.world.entity.SpawnGroupData data) {
        net.minecraft.world.entity.SpawnGroupData out = super.finalizeSpawn(level, difficulty, type, data);
        WyrmShadows.shade(this);
        return out;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
            award(p, "adventure/kill_a_mob");
            award(p, "adventure/kill_all_mobs");
        }
        super.die(source);
    }

    private static void award(net.minecraft.server.level.ServerPlayer p, String advancement) {
        var holder = p.server.getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(advancement));
        if (holder != null) p.getAdvancements().award(holder, "minecraft:phantom");
    }

    private boolean snapped;

    /** Whether its last swoop ended in a bite, landed or blocked, and not in a bottle or a brush with a hanging one: only then is one heard. */
    public boolean snapped() {
        return snapped;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        snapped = false;
        if (flare > 0) { // brushed against as it hangs there: no bite out of a warning; vanilla breaks the swoop off
            flare = 0;
            stopTriggeredAnim(Anims.ACTION, "flare");
            return false;
        }
        if (target instanceof Player p && bottle(p, InteractionHand.MAIN_HAND)) return false;
        snapped = true;
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide) {
            shut();
            triggerAnim(Anims.ACTION, "bite");
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean flared = flare > 0, hit = super.hurt(source, amount);
        if (hit && flared) flare = 0; // struck as it hangs there: vanilla breaks its swoop off
        // A hit while it swoops throws it back up; any other hit is a flinch.
        if (hit) shut();
        if (hit && isAlive() && !level().isClientSide) triggerAnim(Anims.ACTION, getDeltaMovement().y < -0.15 ? "recoil" : "hurt");
        return hit;
    }

    /** Ticks it lies dying: long enough for its death animation (1.8 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 36;

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SHADOW_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SHADOW_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SHADOW_DEATH.get();
    }

    @Override
    public void playSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (sound == net.minecraft.sounds.SoundEvents.PHANTOM_SWOOP) {
            if (!level().isClientSide) beginFlare();
        } else super.playSound(sound, volume, pitch);
    }
}
