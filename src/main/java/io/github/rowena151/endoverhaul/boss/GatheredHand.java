package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** One of The Gathered's hands, up out of the ground under a noise: its fingertips first, then it closes on whoever is still there. */
public class GatheredHand extends Entity implements SafeGeoEntity {
    public static final String MODEL = "gathered_hand";
    private static final RawAnimation GRAB = Anims.hold(MODEL, "grab");
    /** How long the clip lasts after it has closed, and when in the clip it does (the_gathered_anims.py). */
    private static final int AFTER = 24, CLOSES = 16;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private TheGathered owner;

    public GatheredHand(EntityType<? extends GatheredHand> type, Level level) {
        super(type, level);
    }

    /** One at the ground under {@code at}, if there is any. */
    @Nullable
    static GatheredHand at(ServerLevel level, Vec3 at, TheGathered owner) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at.x, at.y + 0.5, at.z).mutable();
        for (int down = 0; down < 12; down++, p.move(0, -1, 0)) {
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            GatheredHand h = ModBosses.GATHERED_HAND.get().create(level);
            if (h == null) return null;
            h.owner = owner;
            h.moveTo(at.x, p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), at.z, level.random.nextFloat() * 360, 0);
            level.addFreshEntity(h);
            level.playSound(null, h.getX(), h.getY(), h.getZ(), ModSounds.THE_GATHERED_HAND.get(), SoundSource.HOSTILE, 1.2F, 0.95F + level.random.nextFloat() * 0.1F);
            return h;
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        int warns = BossConfig.handWarns();
        if (tickCount < warns && tickCount % 3 == 1) {
            Stir.shake(sl, position(), 1.1, 0.5);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState()), getX(), getY() + 0.1, getZ(), 6, 0.4, 0.05, 0.4, 0.05);
        }
        if (tickCount == warns) {
            if (owner != null && (owner.isRemoved() || owner.isDeadOrDying())) owner = null;
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0, 0.35), e -> e.isAlive() && (owner == null ? !(e instanceof SummonedBoss) : owner.mayHurt(e)))) {
                if (!e.hurt(owner == null ? damageSources().generic() : damageSources().mobAttack(owner), (float) BossConfig.handDamage())) continue;
                if (BossConfig.handHolds() > 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, BossConfig.handHolds(), 4, false, false), this);
            }
            level().playSound(null, getX(), getY(), getZ(), ModSounds.THE_GATHERED_CLOSE.get(), SoundSource.HOSTILE, 1.2F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (tickCount >= warns + AFTER) discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void defineSynchedData(@NotNull SynchedEntityData.Builder b) {}

    /** It is gone in two seconds: no world keeps it. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "grab", 0, state -> {
            // closes in the clip when it does in the game, whatever the config says
            state.setControllerSpeed(tickCount < BossConfig.handWarns() ? CLOSES / (float) BossConfig.handWarns() : 1);
            return state.setAndContinue(GRAB);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
