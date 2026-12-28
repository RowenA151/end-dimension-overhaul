package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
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
 * riveted to its back, a collar and a trailing chain, one green Eye among its slits. They hatch from the Bound Cocoon
 * in the Keeper's dungeon. Unlike a Seam Crawler it is past fearing light (so it follows a player into the Keeper's lit hall) and it moves
 * steadily, with no bursts and freezes; plated, it has armour. At {@code lashMinRange}–{@code lashMaxRange} blocks it
 * throws its chain at a target in sight ({@code chain/ChainShot}): a yank toward it and a moment of Slowness, a small copy of the Keeper's
 * chain pull. Its plates turn projectiles from the front, except while it rears to lash ({@code crawlerCombat.chainbound}).
 * Those near a Threshold Keeper turn on whoever hurts it ({@link io.github.rowena151.endoverhaul.entity.KeeperCompanions}).
 */
public class ChainboundCrawler extends SeamCrawler implements io.github.rowena151.endoverhaul.entity.KeeperAlly {
    private int lashCooldown = 40;
    static final String MODEL = "chainbound_crawler";

    public ChainboundCrawler(EntityType<? extends ChainboundCrawler> type, Level level) {
        super(type, level);
        xpReward = io.github.rowena151.endoverhaul.config.KeeperCombatConfig.chainboundXp();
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
    protected Swing bite() {
        return Swing.of(MobCombatConfig.CHAINBOUND_BITE, "bite_windup", "bite", "bite_miss", 3, ModSounds.CHAINBOUND_REAR, ModSounds.CHAINBOUND_BITE);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(3, new LashGoal(this));
    }

    /** Light neither draws nor bars it, so it may also spawn where it is lit (its cocoon and the dungeon's waves). */
    @Override
    public float getWalkTargetValue(net.minecraft.core.BlockPos pos, net.minecraft.world.level.LevelReader level) {
        return 0.0F;
    }

    /** Ticks its front is still open: from the start of its wind-up until {@code exposedTicks} after it. */
    private int exposed;

    public boolean isExposed() {
        return exposed > 0;
    }

    /** Would a projectile coming from {@code from} glance off its plates? From the front, unless it is rearing to lash. */
    public boolean deflects(Vec3 from) {
        double arc = CrawlerCombatConfig.deflectArc();
        if (arc <= 0 || exposed > 0 || isDeadOrDying()) return false;
        Vec3 to = new Vec3(from.x - getX(), 0, from.z - getZ());
        if (to.lengthSqr() < 1.0E-4) return false;
        return Vec3.directionFromRotation(0, yBodyRot).dot(to.normalize()) >= Math.cos(Math.toRadians(Math.min(360, arc) / 2));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && source.getSourcePosition() != null && deflects(source.getSourcePosition())) {
            playAction("deflect");
            playSound(ModSounds.CHAINBOUND_CLANK.get(), 1.0F, 1.0F);
            if (level() instanceof ServerLevel sl) {
                Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.6)).add(0, 0.5, 0);
                sl.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.2, 0.15, 0.2, 0.1);
            }
            // unhurt, but it knows who shot
            if (source.getEntity() instanceof LivingEntity shooter && getTarget() == null && canAttack(shooter) && !isAlliedTo(shooter)) setTarget(shooter);
            return false;
        }
        return super.hurt(source, amount);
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
        if (level().isClientSide) return;
        if (lashCooldown > 0) lashCooldown--;
        if (exposed > 0) exposed--;
    }

    /** May it lash {@code t} now? In range, in sight, and its chain is ready. */
    public boolean canLash(LivingEntity t) {
        return canLash(t, 0.0);
    }

    /** As {@link #canLash(LivingEntity)}, with {@code slack} blocks of extra reach past {@code lashMaxRange}. */
    boolean canLash(LivingEntity t, double slack) {
        if (t == null || !t.isAlive() || lashCooldown > 0) return false;
        if (t instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        double d = distanceTo(t);
        return d >= EndOverhaulConfig.chainboundLashMin() && d <= EndOverhaulConfig.chainboundLashMax() + slack && hasLineOfSight(t);
    }

    /** Its chain while it is out. */
    @javax.annotation.Nullable
    private io.github.rowena151.endoverhaul.chain.ChainShot chain;
    /** Client: until when (its own ticks) its chain is out there and not on its back. */
    private int chainOutUntil;

    /** Where its chain is fixed: the end of its body, over the ground. */
    public Vec3 chainRoot(float partialTick) {
        return getPosition(partialTick).add(Vec3.directionFromRotation(0, net.minecraft.util.Mth.rotLerp(partialTick, yBodyRotO, yBodyRot)).scale(-0.75 * getScale())).add(0, 0.45 * getScale(), 0);
    }

    /** Client: its chain is out this tick. */
    public void chainIsOut() {
        chainOutUntil = tickCount + 2;
    }

    public boolean chainOut() {
        return tickCount < chainOutUntil;
    }

    /** It whips its chain at {@code t}, who has it round them {@code out} ticks on. */
    private void throwChain(ServerLevel level, LivingEntity t, int out) {
        dropChain();
        playAction("lash");
        playSound(ModSounds.CHAINBOUND_CLANK.get(), 1.0F, 1.2F);
        chain = io.github.rowena151.endoverhaul.chain.ChainShot.lash(level, this, t, out);
    }

    /** It comes back empty, if it is still out. */
    private void dropChain() {
        if (chain != null) chain.haul(null);
        chain = null;
    }

    /** The lash lands: its chain is round {@code t}, who is yanked toward it and slowed for a moment. */
    public void lash(LivingEntity t) {
        lashCooldown = EndOverhaulConfig.chainboundLashCooldown();
        if (chain == null && level() instanceof ServerLevel sl) throwChain(sl, t, 1);
        if (chain != null) chain.haul(t);
        chain = null;
        Vec3 dir = position().subtract(t.position());
        double h = Math.max(1.0E-4, dir.horizontalDistance());
        double pull = EndOverhaulConfig.chainboundLashPull();
        t.push(dir.x / h * pull, 0.25, dir.z / h * pull);
        t.hurtMarked = true;
        int slow = EndOverhaulConfig.chainboundLashSlow();
        if (slow > 0) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 0), this);
        level().playSound(null, blockPosition(), ModSounds.CHAINBOUND_LASH.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /**
     * It rears and swings its chain up over its back ({@code lashWindup} ticks) and throws it in the last {@code lashThrowTicks} of them;
     * it catches if it may still lash the same target (range with {@code lashReachSlack}, sight, nothing solid in the chain's way, not creative
     * or spectator); otherwise the chain comes back empty and it waits {@code lashMissCooldown}. A change of target during the wind-up drops the swing.
     */
    static final class LashGoal extends Goal implements WindUp {
        private final ChainboundCrawler crawler;
        private LivingEntity aim;
        private int windup;

        LashGoal(ChainboundCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = crawler.getTarget();
            return crawler.canLash(t) && AttackTurns.claim(crawler, t, EndOverhaulConfig.chainboundLashWindup());
        }

        @Override
        public boolean windingUp() {
            return aim != null && windup >= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return windup >= 0 && aim != null && aim.isAlive() && crawler.getTarget() == aim;
        }

        @Override
        public void start() {
            aim = crawler.getTarget();
            windup = EndOverhaulConfig.chainboundLashWindup();
            crawler.exposed = windup + CrawlerCombatConfig.exposedTicks();
            if (windup > 0) {
                crawler.playAction("lash_windup");
                crawler.playSound(ModSounds.CHAINBOUND_WINDUP.get(), 1.0F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.CHAINBOUND_WINDUP.get(), windup));
            }
        }

        @Override
        public void stop() {
            if (aim != null) AttackTurns.release(crawler, aim);
            crawler.dropChain();
            aim = null;
            windup = -1;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            crawler.getLookControl().setLookAt(aim, 30.0F, 30.0F);
            if (windup == Math.min(CrawlerCombatConfig.lashThrow(), EndOverhaulConfig.chainboundLashWindup()) && windup > 0 && crawler.level() instanceof ServerLevel sl)
                crawler.throwChain(sl, aim, Math.max(1, windup - 1)); // round them a tick before it bites
            if (--windup >= 0) return;
            // the same target, still lashable (a little past max reach: it is already swinging): the lash lands
            if (crawler.getTarget() == aim && (crawler.chain == null || !crawler.chain.blocked()) && crawler.canLash(aim, EndOverhaulConfig.chainboundLashReachSlack())) crawler.lash(aim);
            else {
                crawler.dropChain();
                crawler.setLashCooldown(EndOverhaulConfig.chainboundLashMissCooldown());
            }
        }
    }

    // ---- model: its own clips beside the shared ones (scripts/models/chainbound_crawler.py)

    @Override
    protected String model() {
        return MODEL;
    }

    @Override
    protected String[] idles() {
        return new String[] {"idle_groom", "idle_taste", "idle_twitch", "idle_shift", "idle_drowse", "idle_itch", "idle_links"};
    }

    /** The Seam Crawler's actions, its wind-up, and the lash: the whip over its head, then the haul back on the chain. */
    @Override
    protected io.github.rowena151.endoverhaul.anim.BlowController<SeamCrawler> actions() {
        var c = actions("lash_windup", "deflect");
        c.triggerableAnim("lash", software.bernie.geckolib.animation.RawAnimation.begin()
                .thenPlay(io.github.rowena151.endoverhaul.anim.Anims.name(MODEL, "lash"))
                .thenPlay(io.github.rowena151.endoverhaul.anim.Anims.name(MODEL, "yank")));
        c.atOnce("lash"); // the chain is out as it whips
        return c;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHAINBOUND_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CHAINBOUND_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CHAINBOUND_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.CHAINBOUND_STEP.get(), 0.2F, 1.0F);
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
