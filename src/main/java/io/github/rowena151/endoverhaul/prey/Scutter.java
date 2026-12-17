package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Scutter (2026-12-17): a small plated forager of the End Wastes, an isopod the colour of End Stone. It wanders in
 * little groups, stops now and then to nose the dust, and scuttles away from a player who is not sneaking and from the
 * First, who hunt it. Hurt, it rolls into a ball for a few seconds and takes less damage. It breeds on Chorus Fruit.
 */
public class Scutter extends Animal implements GeoEntity, EndPrey {
    private static final EntityDataAccessor<Boolean> CURLED = SynchedEntityData.defineId(Scutter.class, EntityDataSerializers.BOOLEAN);
    /** Ticks left rolled up (server). */
    private int curl;

    public Scutter(EntityType<? extends Scutter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CURLED, false);
    }

    @Override
    protected void registerGoals() {
        float scare = EndOverhaulConfig.scutterScareRange();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new HoldStillGoal(this, this::curled));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        if (scare > 0) {
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, scare, 1.0, 1.4,
                    e -> e instanceof Player p && !p.isDiscrete() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p)));
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, TheFirst.class, scare + 4, 1.0, 1.4));
        }
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new ForageGoal());
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    // ---- rolling up ----

    public boolean curled() {
        return entityData.get(CURLED);
    }

    /** Rolls up for {@code ticks} (0 unrolls). Public for tests. */
    public void curl(int ticks) {
        curl = Math.max(0, ticks);
        if (curl > 0 && !curled()) {
            getNavigation().stop();
            playSound(ModSounds.SCUTTER_CURL.get(), 0.7F, 1.0F + random.nextFloat() * 0.2F);
        }
        entityData.set(CURLED, curl > 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float a = curled() ? (float) (amount * EndOverhaulConfig.scutterCurlDamage()) : amount;
        boolean hit = super.hurt(source, a);
        if (hit && isAlive() && !level().isClientSide && EndOverhaulConfig.scutterCurlTicks() > 0) curl(EndOverhaulConfig.scutterCurlTicks());
        return hit;
    }

    /** Counts its roll down here, not in the AI step, so it unrolls whatever its goals are doing. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && curl > 0 && --curl == 0) entityData.set(CURLED, false);
    }

    @Override
    public boolean huntable() {
        return true;
    }

    /** Stops and noses the dust for two seconds, throwing up a little of the ground under it. */
    private class ForageGoal extends Goal {
        private int ticks;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !curled() && onGround() && !isBaby() && random.nextInt(EndOverhaulConfig.scutterForageInterval()) == 0
                    && !level().getBlockState(blockPosition().below()).isAir();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !curled() && getLastHurtByMob() == null;
        }

        @Override
        public void start() {
            ticks = 40;
            getNavigation().stop();
            triggerAnim(Anims.ACTION, "forage");
        }

        @Override
        public void tick() {
            ticks--;
            if (ticks % 8 == 4 && level() instanceof ServerLevel sl) {
                BlockState below = level().getBlockState(blockPosition().below());
                if (below.isAir()) return;
                double yaw = Math.toRadians(getYRot());
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), getX() - Math.sin(yaw) * 0.45, getY() + 0.05,
                        getZ() + Math.cos(yaw) * 0.45, 3, 0.1, 0.02, 0.1, 0.05);
            }
        }
    }

    // ---- breeding ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.CHORUS_FRUIT);
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && level().getEntitiesOfClass(Scutter.class, getBoundingBox().inflate(32)).size() < EndOverhaulConfig.scutterBreedCap();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Scutter child = ModPrey.SCUTTER.get().create(level);
        if (child != null) child.setPersistenceRequired();
        return child;
    }

    /** One a player has fed stays. */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        boolean food = isFood(player.getItemInHand(hand));
        var r = super.mobInteract(player, hand);
        if (food && r.consumesAction() && !level().isClientSide) setPersistenceRequired();
        return r;
    }

    // ---- spawning and keeping ----

    /** Placed by {@link PreySpawner}, which keeps to the Wastes: no light rule (the End is dark). */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 128 * 128;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Curl", curl);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        curl = Math.max(0, tag.getInt("Curl"));
        entityData.set(CURLED, curl > 0);
    }

    // ---- sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SCUTTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SCUTTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCUTTER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.1F, 1.3F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "scutter";
    private static final RawAnimation IDLE = Anims.loop(MODEL, "idle");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk");
    private static final RawAnimation CURL = Anims.hold(MODEL, "curl");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 4, state -> {
            RawAnimation pose = curled() ? CURL : state.isMoving() ? WALK : IDLE;
            state.setControllerSpeed(pose == WALK ? Anims.gait(this, 2.0, 0.5F, 2.2F) : 1.0F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.actions(this, MODEL, "forage"));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
