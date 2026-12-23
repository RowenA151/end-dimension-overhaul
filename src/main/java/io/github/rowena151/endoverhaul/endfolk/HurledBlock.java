package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.registry.ModEndFolk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** A block in flight, thrown by an Enderman: it hurts whoever it hits, then drops and lies there as the block it was. */
public class HurledBlock extends ThrowableProjectile {
    public static final double GRAVITY = 0.045;
    private static final EntityDataAccessor<BlockState> DATA_BLOCK = SynchedEntityData.defineId(HurledBlock.class, EntityDataSerializers.BLOCK_STATE);
    /** Torn up where Endermen may take nothing: it goes to pieces instead of lying there. */
    private boolean rubble;

    public HurledBlock(EntityType<? extends HurledBlock> type, Level level) {
        super(type, level);
    }

    public HurledBlock(Level level, LivingEntity by, BlockState block, boolean rubble) {
        super(ModEndFolk.HURLED_BLOCK.get(), level);
        setOwner(by);
        entityData.set(DATA_BLOCK, block);
        this.rubble = rubble;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_BLOCK, Blocks.END_STONE.defaultBlockState());
    }

    public BlockState block() {
        return entityData.get(DATA_BLOCK);
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof EnderMan);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide) return;
        LivingEntity by = getOwner() instanceof LivingEntity l ? l : null;
        if (hit.getEntity().hurt(damageSources().mobProjectile(this, by), (float) EndFolkConfig.hurlDamage()) && hit.getEntity() instanceof LivingEntity t) {
            Vec3 way = getDeltaMovement().multiply(1, 0, 1).normalize();
            t.knockback(0.7, -way.x, -way.z);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        BlockState s = block();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), getX(), getY(0.5), getZ(), 24, 0.3, 0.3, 0.3, 0.15);
        level.playSound(null, getX(), getY(), getZ(), s.getSoundType().getPlaceSound(), SoundSource.HOSTILE, 1.4F, 0.6F);
        if (!rubble) settle(level, s, hit instanceof BlockHitResult b ? b.getBlockPos().relative(b.getDirection()) : BlockPos.containing(getX(), getY(0.5), getZ()));
        discard();
    }

    /** From the open cell it stopped in it falls, and lies as falling sand would: a block, or an item where none fits. */
    private void settle(ServerLevel level, BlockState s, BlockPos at) {
        // where it may set nothing down (mobGriefing, a claim) the block it brought is left as an item
        boolean may = getOwner() instanceof LivingEntity by ? EventHooks.canEntityGrief(level, by) && !EventHooks.onBlockPlace(by, BlockSnapshot.create(level.dimension(), level, at), Direction.UP)
                : level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        if (may && level.getBlockState(at).isAir()) FallingBlockEntity.fall(level, at, s);
        else spawnAtLocation(s.getBlock());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Block", NbtUtils.writeBlockState(block()));
        tag.putBoolean("Rubble", rubble);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Block")) entityData.set(DATA_BLOCK, NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Block")));
        rubble = tag.getBoolean("Rubble");
    }
}
