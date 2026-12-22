package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Wyrm's shadow (see {@link WyrmShadows}): a phantom in every rule, with its own type so clients can draw it as the
 * shadow it is (a vanilla phantom's tags never reach the client).
 */
public class WyrmShadow extends Phantom implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private static final String MODEL = "wyrm_shadow";
    /** Its glide and the glide's variations (it never perches: its idles are in the air). */
    private static final Anims.Idles GLIDES = Anims.idles(MODEL, "glide", "glide_ripple", "glide_roll", "glide_snap", "glide_soar");
    private static final RawAnimation CIRCLE_LEFT = Anims.loop(MODEL, "circle_left"), CIRCLE_RIGHT = Anims.loop(MODEL, "circle_right"),
            SWOOP = Anims.loop(MODEL, "swoop"), CLIMB = Anims.loop(MODEL, "climb"), DEATH = Anims.hold(MODEL, "death");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public WyrmShadow(EntityType<? extends WyrmShadow> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 6, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(poseSpeed(pose));
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.actions(this, MODEL, "spawn", "bite", "recoil", "hurt"));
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

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide) triggerAnim(Anims.ACTION, "bite");
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        // A hit while it swoops throws it back up; any other hit is a flinch.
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
        super.playSound(sound == net.minecraft.sounds.SoundEvents.PHANTOM_SWOOP ? io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SHADOW_SWOOP.get() : sound, volume, pitch);
    }
}
