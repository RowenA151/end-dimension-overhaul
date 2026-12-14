package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * The Threshold Keeper: end stone and chains animated by a single Eye, guarding a satellite ruin's survey.
 * Slow heavy melee; a chain pull at range that previews domain grounding; a telegraphed chain sweep, after which it
 * is vulnerable (double damage) for a few seconds. Drops the Trial Key. Built on the golem body so it reads as a
 * construct; it never helps villages and can't be repaired.
 */
public class ThresholdKeeper extends IronGolem implements net.minecraft.world.entity.monster.Enemy {
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("entities/threshold_keeper"));

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.translatable("entity.endoverhaul.threshold_keeper"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
    private int pullCooldown = 40, sweepCooldown = 60, sweepWindup = -1, vulnerable;

    public ThresholdKeeper(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
        setPlayerCreated(false);
        xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes().add(Attributes.MAX_HEALTH, EndOverhaulConfig.keeperHealth())
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.keeperSpeed()).add(Attributes.ATTACK_DAMAGE, EndOverhaulConfig.keeperAttack())
                .add(Attributes.ARMOR, EndOverhaulConfig.keeperArmor()).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    public void setHome(BlockPos home) {
        restrictTo(home, EndOverhaulConfig.keeperLeash());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SweepGoal());
        goalSelector.addGoal(1, new PullGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 0.9, true));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !((Player) p).isCreative()));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS; // no iron-ingot repairs
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    public boolean isVulnerable() {
        return vulnerable > 0;
    }

    public boolean isWindingUp() {
        return sweepWindup >= 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, isVulnerable() ? amount * (float) EndOverhaulConfig.keeperVulnerableMultiplier() : amount);
    }

    private boolean peaceful() {
        return level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
    }

    @Override
    public void setTarget(@javax.annotation.Nullable LivingEntity target) {
        if (target != null && peaceful()) return; // on Peaceful it holds its post and picks no fights
        super.setTarget(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // On Peaceful the Keeper stands its post without fighting (it never despawns: it holds the ruin's only key).
        if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && getTarget() != null) setTarget(null);
        if (pullCooldown > 0) pullCooldown--;
        if (sweepCooldown > 0) sweepCooldown--;
        if (vulnerable > 0) {
            vulnerable--;
            if (tickCount % 5 == 0 && level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.2, getZ(), 6, 0.4, 0.3, 0.4, 0.1);
        }
        bossBar.setProgress(getHealth() / getMaxHealth());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % 10 == 0) updateBossBarPlayers();
    }

    public java.util.Collection<ServerPlayer> bossBarViewers() {
        return bossBar.getPlayers();
    }

    /** Only players in the fight see the bar: inside the hall's reach, not everyone who can see the Keeper's chunk. */
    private void updateBossBarPlayers() {
        double r = EndOverhaulConfig.keeperBossBarRange();
        for (ServerPlayer p : new java.util.ArrayList<>(bossBar.getPlayers()))
            if (!inFight(p, r)) bossBar.removePlayer(p);
        if (level() instanceof ServerLevel sl)
            for (ServerPlayer p : sl.players()) if (inFight(p, r)) bossBar.addPlayer(p);
    }

    private boolean inFight(ServerPlayer p, double r) {
        return isAlive() && p.isAlive() && !p.isSpectator() && p.level() == level()
                && Math.abs(p.getY() - getY()) <= EndOverhaulConfig.keeperBossBarVerticalRange() && p.distanceToSqr(getX(), p.getY(), getZ()) <= r * r;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PullCooldown", pullCooldown);
        tag.putInt("SweepCooldown", sweepCooldown);
        if (hasRestriction()) tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        pullCooldown = tag.getInt("PullCooldown");
        sweepCooldown = tag.getInt("SweepCooldown");
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }

    /** Chain pull: at pullMinRange–pullMaxRange blocks (config), yank the target toward the Keeper. */
    private class PullGoal extends Goal {
        PullGoal() {
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (t == null || peaceful() || pullCooldown > 0 || isWindingUp()) return false;
            double d = distanceTo(t);
            return d >= EndOverhaulConfig.keeperPullMin() && d <= EndOverhaulConfig.keeperPullMax() && hasLineOfSight(t);
        }

        @Override
        public void start() {
            LivingEntity t = getTarget();
            Vec3 dir = position().subtract(t.position()).normalize();
            t.push(dir.x * 1.6, 0.5, dir.z * 1.6);
            t.hurtMarked = true;
            pullCooldown = EndOverhaulConfig.keeperPullCooldown();
            level().playSound(null, blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
            if (level() instanceof ServerLevel sl) {
                for (int i = 0; i <= 10; i++) {
                    Vec3 p = position().add(0, 1.5, 0).lerp(t.position().add(0, 1, 0), i / 10.0);
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
                }
            }
        }
    }

    /** Chain sweep: wind up (stand still, rattle), then hit everyone close and expose the Eye. */
    private class SweepGoal extends Goal {
        SweepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && !peaceful() && sweepCooldown <= 0 && distanceTo(t) < EndOverhaulConfig.keeperSweepRadius();
        }

        @Override
        public boolean canContinueToUse() {
            return sweepWindup >= 0 && !peaceful();
        }

        @Override
        public void stop() {
            sweepWindup = -1;
        }

        @Override
        public void start() {
            sweepWindup = EndOverhaulConfig.keeperSweepWindup();
            getNavigation().stop();
            level().playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2.0F, 0.4F);
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (level() instanceof ServerLevel sl && sweepWindup % 4 == 0)
                sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.2, getZ(), 10, 1.2, 0.2, 1.2, 0.01);
            if (--sweepWindup < 0) {
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(EndOverhaulConfig.keeperSweepRadius()), e -> e != ThresholdKeeper.this)) {
                    e.hurt(damageSources().mobAttack(ThresholdKeeper.this), (float) EndOverhaulConfig.keeperSweepDamage());
                    Vec3 away = e.position().subtract(position()).normalize();
                    e.push(away.x * 1.4, 0.4, away.z * 1.4);
                    e.hurtMarked = true;
                }
                level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 2.0F, 0.5F);
                sweepCooldown = EndOverhaulConfig.keeperSweepCooldown();
                vulnerable = EndOverhaulConfig.keeperVulnerableTicks();
            }
        }
    }
}
