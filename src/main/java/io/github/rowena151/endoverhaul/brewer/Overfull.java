package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OverfullConfig;
import io.github.rowena151.endoverhaul.entity.GrazerPack;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * An End Brewer with too much gunpowder in it (Rowen 2026-12-22): stretched to its limit round the potion it holds, it runs
 * up to someone, swells and bursts. The potion lands on everyone near as a splash potion would, the blast itself only
 * shoves, and no block breaks. Killed, it bursts at once. One a player filled carries a harmful potion to monsters, and
 * any other to the player who filled it when they are hurt; a wild one is after players. A Chorus Fruit settles it.
 *
 * <p>Each {@link EndBrewer} has one of these, which does nothing until it is Overfull.
 */
public final class Overfull {
    static final EntityDimensions SIZE = EntityDimensions.scalable(0.95F, 1.9F).withEyeHeight(1.6F);
    /** Its clips ({@code scripts/models/overfull_anims.py}); {@link #TIP} is the one it is stretched by, this many ticks long. */
    static final String MODEL = "overfull", TIP = "overfill";
    static final int TIP_TICKS = 26;
    /** What a wild one may hold. */
    private static final List<Holder<Potion>> WILD = List.of(Potions.POISON, Potions.SLOWNESS, Potions.WEAKNESS, Potions.HARMING);
    /** How long it remembers who struck it, or that the player who filled it was hurt. */
    private static final int MEMORY = 100;
    /** Monsters that harm nobody who leaves them alone: it lets them be until they are after someone. */
    private static final TagKey<EntityType<?>> KEEPS_TO_ITSELF = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("keeps_to_itself"));

    private final EndBrewer b;
    /** Who filled it; null for a wild one. */
    @Nullable private UUID maker;
    /** How far it has swollen, 0 to 1, now and a tick ago. Counted on both sides. */
    private float swell, swellBefore;
    private int lastFuse = 30, tipping, careFor, lookAgain;
    private boolean burst;

    Overfull(EndBrewer brewer) {
        b = brewer;
    }

    // ---- becoming one ----

    /** Whether {@code b} has the room to swell, and no cage round it. */
    static boolean fits(EndBrewer b) {
        return !(b.level().getBlockState(b.blockPosition()).is(ModBrewer.BREWER_CAGE.get()) && !b.level().getBlockState(b.blockPosition()).getValue(BrewerCageBlock.BROKEN))
                && b.level().noCollision(b, SIZE.makeBoundingBox(b.position()));
    }

    /** One gunpowder too many: it is Overfull from now on. {@code by} filled it. */
    void tipOver(ServerLevel level, Player by) {
        maker = by.getUUID();
        b.stopRiding();
        b.getNavigation().stop();
        tipping = TIP_TICKS;
        b.playAction(TIP);
        level.playSound(null, b.blockPosition(), ModSounds.END_BREWER_OVERFILL.get(), SoundSource.NEUTRAL, 1.2F, 1.0F);
        level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | b.liquidColor()), b.getX(), b.getY() + 1.2, b.getZ(), 16, 0.4, 0.5, 0.4, 1.0);
        io.github.rowena151.endoverhaul.alive.Minds.duck(b);
    }

    /** Sometimes makes {@code b}, wild and just placed, an Overfull one. False if not. */
    public static boolean maybeWild(EndBrewer b, RandomSource random) {
        return random.nextDouble() < OverfullConfig.wildChance() && wild(b, random);
    }

    /** Makes {@code b} a wild Overfull Brewer with one of {@link #WILD}'s potions. False if it has no room. */
    public static boolean wild(EndBrewer b, RandomSource random) {
        if (b instanceof Ingestor || b.isBaby() || !fits(b)) return false;
        b.setFeral(true);
        b.holdOverfull(WILD.get(random.nextInt(WILD.size())));
        return true;
    }

    /** {@link #wild} where it stands, or else on free ground right beside it (a broken cage is too narrow). */
    static boolean wildBeside(EndBrewer b, RandomSource random) {
        if (wild(b, random)) return true;
        Vec3 was = b.position();
        for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            BlockPos at = b.blockPosition().relative(d);
            if (!b.level().getBlockState(at.below()).isFaceSturdy(b.level(), at.below(), Direction.UP)) continue;
            b.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            if (wild(b, random)) return true;
            b.setPos(was);
        }
        return false;
    }

    /** Settled, it has nothing left to finish. */
    void settled() {
        tipping = careFor = 0;
    }

    /** Led off on a lead, a wild one takes to whoever leads it. */
    void ledBy(Player player) {
        maker = player.getUUID();
    }

    // ---- swelling ----

    /** Both sides, every tick. */
    void tick() {
        int fuse = b.fuse();
        if (fuse > 0) lastFuse = fuse;
        swellBefore = swell;
        swell = Mth.clamp(swell + (fuse > 0 ? 1F : -1F) / lastFuse, 0, 1);
        if (!(b.level() instanceof ServerLevel level) || !b.overfull()) return;
        if (tipping > 0) tipping--;
        if (careFor > 0) careFor--;
        // it hears the player who filled it get hurt
        if (maker() instanceof Player p && p.hurtTime > 0 && b.closerThan(p, OverfullConfig.range() * 1.5)) careFor = MEMORY;
        if (held() && fuse > 0) setSwelling(false);
        if (swell > 0 && b.tickCount % 2 == 0) {
            // its potion spits out round the cork
            level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | b.liquidColor()), b.getX(), b.getY() + b.getBbHeight(), b.getZ(), 1 + (int) (swell * 4), 0.15, 0.05, 0.15, 1.0);
            if (swell > 0.4F) Stir.shake(level, b.position(), 0.8 + swell, 0.4 * swell);
        }
        if (swell >= 1 && fuse > 0) burst(level, null);
    }

    void setSwelling(boolean on) {
        if (on == b.fuse() > 0) return;
        b.setFuse(on ? OverfullConfig.fuseTicks() : 0);
        if (!on) return;
        b.level().playSound(null, b.blockPosition(), ModSounds.END_BREWER_FUSE.get(), SoundSource.HOSTILE, 1.2F,
                io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.END_BREWER_FUSE.get(), OverfullConfig.fuseTicks()));
        b.gameEvent(GameEvent.PRIME_FUSE);
        io.github.rowena151.endoverhaul.alive.Minds.duck(b);
    }

    /** 0 to 1. */
    public float swell(float partialTick) {
        return Mth.lerp(partialTick, swellBefore, swell);
    }

    /** Just stretched, it stands still a moment. */
    public boolean tipping() {
        return tipping > 0;
    }

    /** On a lead or in a boat it neither runs nor swells. */
    private boolean held() {
        return b.isLeashed() || b.isPassenger();
    }

    // ---- bursting ----

    /** It bursts where it stands and is gone. {@code killer} struck it down (null: it did it itself). */
    void burst(ServerLevel level, @Nullable LivingEntity killer) {
        if (burst || b.isRemoved()) return;
        burst = true;
        PotionContents potion = b.potion() == null ? PotionContents.EMPTY : new PotionContents(b.potion());
        LivingEntity by = killer != null ? killer : maker() instanceof Player p ? p : b;
        Vec3 at = b.position().add(0, b.getBbHeight() * 0.45, 0);
        double radius = OverfullConfig.radius();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> e != b && e.isAlive() && !e.isSpectator())) {
            double far = Math.sqrt(e.getBoundingBox().distanceToSqr(at));
            if (far >= radius) continue;
            double share = (1 - far / radius) * Explosion.getSeenPercent(at, e);
            if (share <= 0) continue;
            Vec3 motion = e.getDeltaMovement();
            splash(e, potion, by, Math.min(1, share * 1.3)); // right beside it you get all of it
            e.setDeltaMovement(motion); // harm knocks back too, and knows nothing of edges: only the shove below moves anyone
            shove(level, e, at, share);
        }
        int colour = 0xFF000000 | b.liquidColor();
        level.playSound(null, b.getX(), b.getY(), b.getZ(), ModSounds.END_BREWER_BURST.get(), SoundSource.HOSTILE, 2.0F, 0.95F + level.random.nextFloat() * 0.1F);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.5, 0.3, 0.5, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), at.x, at.y, at.z, 40, 0.4, 0.5, 0.4, 0.25);
        level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, colour), at.x, at.y, at.z, 70, radius * 0.4, 0.7, radius * 0.4, 1.0);
        level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, colour), at.x, at.y, at.z, 50, 0.5, 0.6, 0.5, 1.0);
        Stir.blow(level, b.position(), radius, 1.0);
        b.gameEvent(GameEvent.EXPLODE);
        b.popped();
    }

    private void splash(LivingEntity e, PotionContents potion, LivingEntity by, double share) {
        if (!e.isAffectedByPotions()) return;
        for (MobEffectInstance i : potion.getAllEffects()) {
            if (i.getEffect().value().isInstantenous()) {
                i.getEffect().value().applyInstantenousEffect(b, by, e, i.getAmplifier(), share);
                continue;
            }
            var part = new MobEffectInstance(i.getEffect(), i.mapDuration(t -> (int) (share * t + 0.5)), i.getAmplifier(), i.isAmbient(), i.isVisible());
            if (!part.endsWithin(20)) e.addEffect(part, by);
        }
    }

    private static void shove(ServerLevel level, LivingEntity e, Vec3 at, double share) {
        Vec3 away = new Vec3(e.getX() - at.x, 0, e.getZ() - at.z);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1).yRot(level.random.nextFloat() * Mth.TWO_PI) : away.normalize();
        double power = OverfullConfig.shove() * share;
        if (!(e instanceof Enemy) || e.hasPassenger(p -> p instanceof Player)) {
            // no player, mount or animal off an edge: only as far as there is ground to land on
            double far = 1 + power * 6;
            power *= Mth.clamp((GrazerPack.footing(level, e.position(), away, far) - 1) / (far - 1), 0, 1);
        }
        if (power < 0.02) return;
        e.knockback(power, -away.x, -away.z);
        e.hurtMarked = true;
    }

    // ---- whom it runs at ----

    @Nullable
    private Player maker() {
        return maker == null ? null : b.level().getPlayerByUUID(maker);
    }

    /** Whether its potion does harm and no good: one of both (Turtle Master) is for a friend. */
    boolean harms() {
        if (b.potion() == null) return false;
        boolean harm = false;
        for (MobEffectInstance i : b.potion().value().getEffects()) {
            if (i.getEffect().value().isBeneficial()) return false;
            harm |= i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
        }
        return harm;
    }

    /** Whether its potion would do {@code e} any harm: no Poison or Harming for the undead. */
    private boolean worksOn(LivingEntity e) {
        if (b.potion() == null || !e.isAffectedByPotions()) return false;
        for (MobEffectInstance i : b.potion().value().getEffects()) {
            if (i.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) continue;
            if (i.getEffect().is(MobEffects.HARM) ? !e.isInvertedHealAndHarm() : e.canBeAffected(i)) return true;
        }
        return false;
    }

    /** A monster one that a player filled goes for: none that keeps its peace, and no dragon or Keeper. */
    private boolean prey(LivingEntity e) {
        return e instanceof Enemy && !(e instanceof NeutralMob n && !n.isAngry()) && !(e instanceof Mob m && m.getTarget() == null && e.getType().is(KEEPS_TO_ITSELF)) && !e.getType().is(Tags.EntityTypes.BOSSES) && worksOn(e);
    }

    /** Whom it runs at now, or null. */
    @Nullable
    private LivingEntity choose(ServerLevel level) {
        double range = OverfullConfig.range();
        Player own = maker();
        if (harms()) {
            LivingEntity foe = b.getLastHurtByMob();
            if (foe != null && foe != own && !(foe instanceof EndBrewer) && b.tickCount - b.getLastHurtByMobTimestamp() < MEMORY && b.closerThan(foe, range) && b.canAttack(foe) && worksOn(foe)) return foe;
        }
        if (maker != null && !harms()) return own != null && own.isAlive() && careFor > 0 && b.closerThan(own, range * 1.5) ? own : null;
        if (b.tickCount < lookAgain) return null;
        lookAgain = b.tickCount + 10;
        TargetingConditions near = TargetingConditions.forCombat().range(range);
        if (maker == null) return level.getNearestPlayer(near, b);
        return level.getNearestEntity(level.getEntitiesOfClass(LivingEntity.class, b.getBoundingBox().inflate(range, range / 2, range), this::prey), near, b, b.getX(), b.getEyeY(), b.getZ());
    }

    /** Picks whom to run at, and lets them go when they are gone. */
    static final class SeekGoal extends Goal {
        private final EndBrewer b;

        SeekGoal(EndBrewer brewer) {
            b = brewer;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            Overfull o = b.overfullness();
            if (!b.overfull() || o.held()) return false;
            LivingEntity to = o.choose((ServerLevel) b.level());
            if (to == null) return false;
            b.setTarget(to);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity to = b.getTarget();
            return b.overfull() && !b.overfullness().held() && to != null && to.isAlive() && b.closerThan(to, OverfullConfig.range() * 1.5)
                    && (to == b.overfullness().maker() ? b.overfullness().careFor > 0 : b.canAttack(to));
        }

        @Override
        public void stop() {
            b.setTarget(null);
        }
    }

    /** Runs at its target, and swells once it is beside it. */
    static final class RushGoal extends Goal {
        private final EndBrewer b;
        private int repath;

        RushGoal(EndBrewer brewer) {
            b = brewer;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return b.overfull() && !b.overfullness().held() && b.getTarget() != null && b.getTarget().isAlive();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            b.overfullness().setSwelling(false);
            b.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity to = b.getTarget();
            if (to == null) return;
            b.getLookControl().setLookAt(to, 30, 30);
            double far = Math.sqrt(b.getBoundingBox().distanceToSqr(to.getBoundingBox().getCenter()));
            // a wild one can be left to burst by itself; one that a player filled isn't wasted on somebody its burst wouldn't reach any more
            double off = b.overfullness().maker == null ? OverfullConfig.callOffDistance() : Math.min(OverfullConfig.callOffDistance(), OverfullConfig.radius() - 0.5);
            boolean near = far <= (b.fuse() > 0 ? Math.max(off, OverfullConfig.swellDistance()) : OverfullConfig.swellDistance());
            b.overfullness().setSwelling(near && b.getSensing().hasLineOfSight(to));
            if (b.fuse() > 0) b.getNavigation().stop();
            else if (--repath <= 0) {
                repath = 6 + b.getRandom().nextInt(5);
                b.getNavigation().moveTo(to, OverfullConfig.speed());
            }
        }
    }

    // ---- saved ----

    void save(CompoundTag tag) {
        if (maker != null) tag.putUUID("OverfullMaker", maker);
    }

    void load(CompoundTag tag) {
        maker = tag.hasUUID("OverfullMaker") ? tag.getUUID("OverfullMaker") : null;
    }
}
