package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** A lump of ground the Great Crab tore up and threw: it goes to pieces where it lands, over everybody there. The ground it came from stays whole. */
public class CrabBoulder extends ThrowableProjectile {
    public static final double GRAVITY = 0.06;
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(CrabBoulder.class, EntityDataSerializers.BLOCK_STATE);

    public CrabBoulder(EntityType<? extends CrabBoulder> type, Level level) {
        super(type, level);
    }

    public CrabBoulder(Level level, LivingEntity by, BlockState of) {
        super(ModBosses.CRAB_BOULDER.get(), level);
        setOwner(by);
        entityData.set(BLOCK, of);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(BLOCK, Blocks.END_STONE.defaultBlockState());
    }

    public BlockState block() {
        return entityData.get(BLOCK);
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity e) {
        return super.canHitEntity(e) && !(e instanceof CrabBoulder) && e != getOwner();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % 2 == 0)
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, block()), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0, 0);
    }

    @Override
    protected void onHit(@NotNull HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        double r = BossConfig.boulderRadius();
        LivingEntity by = getOwner() instanceof LivingEntity l ? l : null;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e != by && !(e instanceof io.github.rowena151.endoverhaul.boneshoals.Knucklebone) && e.distanceToSqr(position()) < (r + 1) * (r + 1))) {
            if (!e.hurt(damageSources().mobProjectile(this, by), (float) BossConfig.boulderDamage())) continue;
            Vec3 way = e.position().subtract(position()).multiply(1, 0, 1).add(getDeltaMovement().multiply(1, 0, 1)).normalize();
            e.knockback(0.9, -way.x, -way.z);
        }
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block()), getX(), getY(0.5), getZ(), 90, 0.7, 0.6, 0.7, 0.25);
        Stir.burst(sl, position(), 0, r, 1);
        Stir.blow(sl, position(), r + 1, 0.7);
        sl.playSound(null, getX(), getY(), getZ(), ModSounds.GREAT_CRAB_SMASH.get(), SoundSource.HOSTILE, 2, 0.95F + random.nextFloat() * 0.1F);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Block", NbtUtils.writeBlockState(block()));
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Block")) entityData.set(BLOCK, NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Block")));
    }
}
