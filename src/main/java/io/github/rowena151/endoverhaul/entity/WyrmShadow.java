package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Wyrm's shadow (see {@link WyrmShadows}): a phantom in every rule, with its own type so clients can draw it as the
 * shadow it is (a vanilla phantom's tags never reach the client).
 */
public class WyrmShadow extends Phantom implements GeoEntity {
    private static final String MODEL = "wyrm_shadow";
    private static final RawAnimation GLIDE = Anims.loop(MODEL, "glide"), CIRCLE = Anims.loop(MODEL, "circle"),
            SWOOP = Anims.loop(MODEL, "swoop"), DEATH = Anims.hold(MODEL, "death");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public WyrmShadow(EntityType<? extends WyrmShadow> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 5, state -> state.setAndContinue(basePose())));
        controllers.add(Anims.actions(this, MODEL, "spawn", "bite", "recoil", "hurt"));
    }

    /** Dead, swooping (diving fast), circling (turning) or gliding straight. */
    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (getDeltaMovement().y < -0.15) return SWOOP;
        return Math.abs(net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO)) > 1.0F ? CIRCLE : GLIDE;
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
}
