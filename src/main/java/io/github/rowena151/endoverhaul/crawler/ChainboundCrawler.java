package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Chainbound Crawler (2026-12-17): a Seam Crawler the Keeper's builders yoked into its service, an End Stone plate
 * riveted to its back, a collar and a trailing chain, one green Eye among its slits. The Keeper dungeon's spawner makes
 * them. Unlike a Seam Crawler it is past fearing light (so it follows a player into the Keeper's lit hall) and it moves
 * steadily, with no bursts and freezes; plated, it has armour. At {@code lashMinRange}–{@code lashMaxRange} blocks it
 * lashes its chain at a target in sight: a yank toward it and a moment of Slowness, a small copy of the Keeper's chain
 * pull. Those near a Threshold Keeper turn on whoever hurts it ({@link io.github.rowena151.endoverhaul.entity.KeeperCompanions}).
 */
public class ChainboundCrawler extends SeamCrawler implements io.github.rowena151.endoverhaul.entity.KeeperAlly {
    private int lashCooldown = 40;

    public ChainboundCrawler(EntityType<? extends ChainboundCrawler> type, Level level) {
        super(type, level);
        xpReward = 7;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SeamCrawler.createAttributes()
                .add(Attributes.MAX_HEALTH, EndOverhaulConfig.chainboundHealth())
                .add(Attributes.ATTACK_DAMAGE, EndOverhaulConfig.chainboundDamage())
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.chainboundSpeed())
                .add(Attributes.ARMOR, EndOverhaulConfig.chainboundArmor())
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new LashGoal(this));
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return io.github.rowena151.endoverhaul.entity.KeeperAlly.allied(this, other) || super.isAlliedTo(other);
    }

    @Override
    public boolean lightShy() {
        return false;
    }

    /** Steady: the Keeper's crawlers don't stop and start. */
    @Override
    public boolean isFrozen() {
        return false;
    }

    public int lashCooldown() {
        return lashCooldown;
    }

    /** Test hook: ticks before it may lash again. */
    public void setLashCooldown(int ticks) {
        lashCooldown = ticks;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && lashCooldown > 0) lashCooldown--;
    }

    /** May it lash {@code t} now? In range, in sight, and its chain is ready. */
    public boolean canLash(LivingEntity t) {
        if (t == null || !t.isAlive() || lashCooldown > 0) return false;
        if (t instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        double d = distanceTo(t);
        return d >= EndOverhaulConfig.chainboundLashMin() && d <= EndOverhaulConfig.chainboundLashMax() && hasLineOfSight(t);
    }

    /** The lash: a yank toward it and a moment of Slowness; the chain shows as a line of portal motes. */
    public void lash(LivingEntity t) {
        lashCooldown = EndOverhaulConfig.chainboundLashCooldown();
        playAction("attack");
        Vec3 dir = position().subtract(t.position());
        double h = Math.max(1.0E-4, dir.horizontalDistance());
        double pull = EndOverhaulConfig.chainboundLashPull();
        t.push(dir.x / h * pull, 0.25, dir.z / h * pull);
        t.hurtMarked = true;
        int slow = EndOverhaulConfig.chainboundLashSlow();
        if (slow > 0) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 0), this);
        level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.CHAINBOUND_LASH.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        if (level() instanceof ServerLevel sl) {
            for (int i = 0; i <= 8; i++) {
                Vec3 p = position().add(0, 0.4, 0).lerp(t.position().add(0, t.getBbHeight() * 0.5, 0), i / 8.0);
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, 2, 0.04, 0.04, 0.04, 0);
            }
        }
    }

    static final class LashGoal extends Goal {
        private final ChainboundCrawler crawler;

        LashGoal(ChainboundCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return crawler.canLash(crawler.getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity t = crawler.getTarget();
            crawler.getLookControl().setLookAt(t, 30.0F, 30.0F);
            crawler.lash(t);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHAINBOUND_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHAINBOUND_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHAINBOUND_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CHAINBOUND_STEP.get(), 0.2F, 1.0F);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LashCooldown", lashCooldown);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lashCooldown = tag.getInt("LashCooldown");
    }
}
