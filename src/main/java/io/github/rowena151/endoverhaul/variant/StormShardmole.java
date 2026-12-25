package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyStormConfig;
import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.domain.SkyBanks;
import io.github.rowena151.endoverhaul.dragon.Roost;
import io.github.rowena151.endoverhaul.prey.HoldStillGoal;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.mixin.LightningBoltAccessor;
import io.github.rowena151.endoverhaul.registry.ModSky;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * The Storm Shardmole (2026-12-23): the Shardmole of the sky's islands, rods of Stormglass on its back. Lightning near it comes to it, a
 * thunderstorm's or a dragon's, and does it no harm: it holds the charge and crackles, and whoever strikes it then gets it all. Fed an
 * Amethyst Shard it sheds its rods; they grow back in a day, or at once when lightning finds it again.
 *
 * <p>Frightened on thin ground it digs right through and walks about on the underside, upside down, until all is quiet over its head.
 */
public class StormShardmole extends Shardmole {
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(StormShardmole.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RODS = SynchedEntityData.defineId(StormShardmole.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HANGING = SynchedEntityData.defineId(StormShardmole.class, EntityDataSerializers.BOOLEAN);
    /** Ticks it takes to dig itself in, before it digs on. */
    private static final int DIGS_ON = 30;
    /** Server: ticks of charge left, until its rods are back, dug in, hanging in peace, and of its walk down there. */
    private int charge, bare, dug, peace, walk;

    public StormShardmole(EntityType<? extends StormShardmole> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CHARGED, false);
        b.define(RODS, true);
        b.define(HANGING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new HoldStillGoal(this, this::hanging));
    }

    @Override
    public boolean courts() {
        return !hanging() && super.courts();
    }

    public boolean charged() {
        return entityData.get(CHARGED);
    }

    /** Whether it has its rods of Stormglass. */
    public boolean rods() {
        return entityData.get(RODS);
    }

    /** Walking about on the underside of the ground. */
    public boolean hanging() {
        return entityData.get(HANGING);
    }

    // ---- lightning ----

    /** The bolts of a thunderstorm go to the nearest one that has no charge yet; one that somebody called down stays on its target. */
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || e.loadedFromDisk() || !(e.getEntity() instanceof LightningBolt bolt) || bolt.getCause() != null || ((LightningBoltAccessor) bolt).endoverhaul$visualOnly()) return;
        StormShardmole m = draws(level, bolt.position(), List.of());
        if (m != null) bolt.moveTo(m.position());
    }

    /** The one that a bolt meant for {@code at} goes to, if it is none of {@code taken}; null for none. */
    @Nullable
    public static StormShardmole draws(ServerLevel level, Vec3 at, Collection<StormShardmole> taken) {
        double r = VariantConfig.STORM_RANGE.get();
        if (r <= 0) return null;
        return level.getEntitiesOfClass(StormShardmole.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r), m -> m.isAlive() && !m.isBaby() && !m.charged() && !m.hanging() && !taken.contains(m) && m.distanceToSqr(at) <= r * r)
                .stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(at))).orElse(null);
    }

    /** It takes all of the bolt: the fire a bolt has just lit round itself goes out, or one kept at home would burn the house down. */
    @Override
    public void thunderHit(ServerLevel level, LightningBolt bolt) {
        for (BlockPos p : BlockPos.betweenClosed(bolt.blockPosition().offset(-1, -1, -1), bolt.blockPosition().offset(1, 1, 1)))
            if (level.getBlockState(p).is(BlockTags.FIRE)) level.removeBlock(p, false);
        if (!charged() && !isBaby()) struck(level); // a bolt strikes more than once
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_LIGHTNING) || super.isInvulnerableTo(source);
    }

    /** Lightning has come down on it: it holds the charge, and its rods are whole. */
    public void struck(ServerLevel level) {
        charge = VariantConfig.STORM_CHARGE.i();
        bare = 0;
        entityData.set(CHARGED, true);
        entityData.set(RODS, true);
        playSound(ModSounds.STORM_SHARDMOLE_CHARGE.get(), 1.0F, getVoicePitch());
        sparks(level, 24, 0.35);
    }

    private void sparks(ServerLevel level, int n, double speed) {
        for (int i = 0; i < n; i++)
            level.sendParticles(ModWeather.STORM_SPARK.get(), getX() + (random.nextDouble() - 0.5) * 0.4, getY() + (hanging() ? -0.1 : 0.7) + random.nextDouble() * 0.4, getZ() + (random.nextDouble() - 0.5) * 0.4,
                    0, random.nextGaussian() * speed, Math.abs(random.nextGaussian()) * speed * (hanging() ? -1 : 1), random.nextGaussian() * speed, 1.0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean full = charged(), hit = super.hurt(source, amount);
        if (!hit || !(level() instanceof ServerLevel sl)) return hit;
        if (full && source.getDirectEntity() instanceof LivingEntity by && by != this) {
            charge = 0;
            entityData.set(CHARGED, false);
            sparks(sl, 30, 0.5);
            playSound(ModSounds.STORM_SHARDMOLE_SHOCK.get(), 1.0F, getVoicePitch());
            by.hurt(damageSources().lightningBolt(), VariantConfig.STORM_SHOCK.f());
        }
        if (hanging() && isAlive()) up(sl);
        return hit;
    }

    // ---- its rods ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(FOOD) || !isAlive() || isBaby()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel sl && !burrowed() && !hanging()) {
            if (rods()) {
                held.consume(1, player);
                setPersistenceRequired();
                gameEvent(GameEvent.EAT, player);
                shed(sl);
            }
            triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "idle_shake"); // without rods it only shakes itself, and leaves the shard
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Its rods come off as Stormglass. Public for tests. */
    public void shed(ServerLevel level) {
        int lo = VariantConfig.STORM_SHED.i(), n = lo + random.nextInt(Math.max(0, VariantConfig.STORM_SHED_MOST.i() - lo) + 1);
        if (n > 0) spawnAtLocation(new ItemStack(ModSky.STORMGLASS_ITEM.get(), n), 0.5F);
        entityData.set(RODS, false);
        bare = VariantConfig.STORM_REGROW.i();
        playSound(ModSounds.STORM_SHARDMOLE_SHED.get(), 1.0F, getVoicePitch());
    }

    // ---- every tick ----

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (charge > 0) {
            if (--charge == 0) entityData.set(CHARGED, false);
            if (random.nextInt(7) == 0) sparks(sl, 2, 0.12);
        }
        if (bare > 0 && --bare == 0) entityData.set(RODS, true);
        if (isNoAi()) return;
        if (!charged() && !isBaby() && (tickCount + getId()) % 100 == 0 && random.nextDouble() < VariantConfig.STORM_CLOUD.get() && inStorm(sl)) {
            Roost.strike(sl, blockPosition(), ModWeather.DRAGON_LIGHTNING.get());
            struck(sl);
        }
        if (hanging()) hang(sl);
        else if (burrowed() && ore() == null && !isLeashed()) {
            if (++dug == DIGS_ON) down(sl);
        } else dug = 0;
    }

    private boolean inStorm(ServerLevel sl) {
        return sl.dimension() == Level.END && SkyStormConfig.banks() && getY() > SkyConfig.biomeBottom() && !hanging()
                && SkyBanks.density(getX(), getY() + 4, getZ(), sl.getGameTime(), SkyStormConfig.params()) > 0.3;
    }

    // ---- the underside ----

    /** Whether it can hold on with its feet to the block over {@code feet}'s space, and has room there. */
    private boolean holds(ServerLevel sl, BlockPos feet) {
        BlockState over = sl.getBlockState(feet.above());
        return sl.isLoaded(feet) && over.isFaceSturdy(sl, feet.above(), Direction.DOWN) && over.getDestroySpeed(sl, feet.above()) >= 0
                && sl.getBlockState(feet).isAir() && sl.getBlockState(feet.below()).isAir();
    }

    /** Through the ground under it to the open air below, if it is no thicker than it can dig; false if it stays where it is. Public for tests. */
    public boolean down(ServerLevel sl) {
        BlockPos p = blockPosition().below();
        for (int i = 1; i <= VariantConfig.STORM_THICK.i(); i++, p = p.below()) {
            BlockState s = sl.getBlockState(p.below());
            if (sl.isOutsideBuildHeight(p.below()) || !sl.getBlockState(p).getFluidState().isEmpty() || !s.getFluidState().isEmpty() || sl.getBlockState(p).getDestroySpeed(sl, p) < 0) return false;
            if (!s.isAir()) continue;
            if (!holds(sl, p.below())) return false; // a hole, not the underside
            entityData.set(HANGING, true);
            setBurrowed(false);
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
            moveTo(p.getX() + 0.5, p.getY() - getBbHeight(), p.getZ() + 0.5, getYRot(), 0);
            peace = walk = dug = 0;
            crumbs(sl, p);
            return true;
        }
        return false;
    }

    /** Back up through the ground over it, onto its top; false if it finds no way. Public for tests. */
    public boolean up(ServerLevel sl) {
        BlockPos p = blockPosition().above();
        for (int i = 0; i <= VariantConfig.STORM_THICK.i() + 2; i++, p = p.above()) {
            BlockState s = sl.getBlockState(p); // a plant on the ground is no part of it: it comes up in it
            if (!s.getFluidState().isEmpty()) return false;
            if (!s.getCollisionShape(sl, p).isEmpty()) continue;
            if (i == 0 || !sl.getBlockState(p.below()).isFaceSturdy(sl, p.below(), Direction.UP)) return false;
            letGo();
            moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, getYRot(), 0);
            crumbs(sl, p.below());
            playSound(ModSounds.SHARDMOLE_EMERGE.get(), 0.8F, getVoicePitch());
            return true;
        }
        return false;
    }

    private void letGo() {
        entityData.set(HANGING, false);
        setNoGravity(false);
        resetFallDistance();
    }

    private void crumbs(ServerLevel sl, BlockPos ground) {
        sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, sl.getBlockState(ground)), getX(), hanging() ? ground.getY() - 0.1 : ground.getY() + 1.1, getZ(),
                16, 0.35, 0.05, 0.35, 0.08);
    }

    private void hang(ServerLevel sl) {
        if (!holds(sl, blockPosition())) {
            if (!up(sl)) letGo(); // the ground it held on to is gone
            return;
        }
        if ((tickCount + getId()) % 5 == 0) {
            peace = threatened() ? 0 : peace + 5;
            if (peace >= EndOverhaulConfig.shardmoleEmergeTicks() && !up(sl)) peace = 0; // no way up here: it walks on, and tries elsewhere
        }
    }

    /** Upside down it walks a stretch, waits, and turns another way, always under something it can hold on to. */
    @Override
    public void travel(Vec3 input) {
        if (!hanging() || !(level() instanceof ServerLevel sl)) {
            super.travel(input);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        setOnGround(true); // it has the ground under its feet, whichever way that is
        resetFallDistance();
        if (isLeashed() || isNoAi()) return;
        if (walk == 0) {
            if (random.nextInt(30) == 0) {
                walk = 30 + random.nextInt(50);
                setYRot(random.nextFloat() * 360);
            }
            return;
        }
        walk--;
        double yaw = Math.toRadians(getYRot());
        Vec3 way = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        if (!holds(sl, BlockPos.containing(position().add(way.scale(0.6))))) {
            walk = 0;
            return;
        }
        yBodyRot = yHeadRot = getYRot();
        double y = getY();
        move(MoverType.SELF, way.scale(VariantConfig.STORM_CRAWL.get()));
        setPos(getX(), y, getZ());
        setOnGround(true);
    }

    @Override
    public boolean isPushable() {
        return !hanging() && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!hanging()) super.knockback(strength, x, z);
    }

    /** Nobody reaches it down there. */
    @Override
    public boolean huntable() {
        return !hanging() && super.huntable();
    }

    @Override
    public boolean canDig() {
        return !hanging() && super.canDig();
    }

    // ---- kept, and heard ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Charge", charge);
        tag.putInt("Bare", bare);
        tag.putBoolean("Hanging", hanging());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        charge = Math.max(0, tag.getInt("Charge"));
        bare = Math.max(0, tag.getInt("Bare"));
        entityData.set(CHARGED, charge > 0);
        entityData.set(RODS, bare == 0);
        entityData.set(HANGING, tag.getBoolean("Hanging"));
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Voice.of(this, sound), volume, pitch);
    }
}
