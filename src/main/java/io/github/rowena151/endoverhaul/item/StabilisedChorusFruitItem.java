package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * Stabilised Chorus Fruit (bestiary, placed features): chorus that grew in stable space teleports like it. Eaten, it
 * takes you to the furthest safe surface straight ahead within reach, never at random. Also the Anchoring brew's
 * second ingredient.
 */
public class StabilisedChorusFruitItem extends TooltipItem {
    private final boolean charged;

    /** {@code charged}: the fruit of a bud Crawlers charged, eaten faster and with (by default) no cooldown. */
    public StabilisedChorusFruitItem(Properties props, boolean charged) {
        super(props);
        this.charged = charged;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity eater) {
        int ticks = super.getUseDuration(stack, eater);
        return charged ? Math.max(1, (int) Math.round(ticks * EndOverhaulConfig.chargedEatShare())) : ticks;
    }

    private void coolDown(Player p) {
        int ticks = charged ? EndOverhaulConfig.chargedCooldownTicks() : 20;
        if (ticks > 0) p.getCooldowns().addCooldown(this, ticks);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        ItemStack rest = super.finishUsingItem(stack, level, eater);
        if (level instanceof ServerLevel sl) {
            Vec3 to = target(sl, eater);
            var event = to == null ? null : net.neoforged.neoforge.event.EventHooks.onChorusFruitTeleport(eater, to.x, to.y, to.z);
            if (event != null && !event.isCanceled()) {
                Vec3 from = eater.position();
                if (eater.isPassenger()) eater.stopRiding();
                eater.teleportTo(event.getTargetX(), event.getTargetY(), event.getTargetZ());
                eater.resetFallDistance();
                if (eater instanceof Player p) p.resetCurrentImpulseContext();
                level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(eater));
                level.playSound(null, from.x, from.y, from.z, ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
                level.playSound(null, eater.getX(), eater.getY(), eater.getZ(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
            }
            if (eater instanceof Player p) coolDown(p);
        }
        return rest;
    }

    /**
     * The furthest safe spot along the eater's facing (by yaw, so looking down still means ahead), within reach and a
     * few blocks up or down, that it can see: it does not pass through walls.
     */
    public static Vec3 target(ServerLevel level, LivingEntity e) {
        Vec3 look = Vec3.directionFromRotation(0, e.getYRot());
        double dx = look.x, dz = look.z;
        int reach = EndOverhaulConfig.stabilisedChorusReach();
        for (int d = reach; d >= 2; d--) {
            BlockPos column = BlockPos.containing(e.getX() + dx * d, e.getY(), e.getZ() + dz * d);
            for (int dy = 0; dy <= 4; dy = dy <= 0 ? 1 - dy : -dy) {
                BlockPos at = column.above(dy);
                if (standable(level, e, at) && clear(level, e, at)) return Vec3.atBottomCenterOf(at);
                if (dy == -4) break;
            }
        }
        return null;
    }

    private static boolean standable(ServerLevel level, LivingEntity e, BlockPos at) {
        if (!level.isLoaded(at) || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) return false;
        Vec3 c = Vec3.atBottomCenterOf(at);
        var box = e.getBoundingBox().move(c.subtract(e.position()));
        if (!level.noCollision(e, box) || level.containsAnyLiquid(box)) return false;
        // Nothing that hurts or holds: fire, portals, webs, berry bushes, wither roses, powder snow, magma or a campfire underfoot.
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ)))
            if (hazard(level.getBlockState(p))) return false;
        var under = level.getBlockState(at.below());
        return !under.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) && !under.is(net.minecraft.tags.BlockTags.CAMPFIRES);
    }

    private static boolean hazard(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.FIRE) || s.is(net.minecraft.tags.BlockTags.PORTALS) || s.is(net.minecraft.world.level.block.Blocks.COBWEB)
                || s.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH) || s.is(net.minecraft.world.level.block.Blocks.WITHER_ROSE)
                || s.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW) || s.is(net.minecraft.world.level.block.Blocks.END_PORTAL)
                || s.is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModStray.STRAY_DOOR.get());
    }

    /** It can see where it is going: nothing solid between its eyes and the spot's head height. */
    private static boolean clear(ServerLevel level, LivingEntity e, BlockPos at) {
        Vec3 to = Vec3.atBottomCenterOf(at).add(0, e.getEyeHeight(), 0);
        return level.clip(new net.minecraft.world.level.ClipContext(e.getEyePosition(), to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }
}
