package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.CommonGoodsConfig;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The item lift (Rowen 2026-12-23): a strand of Void Tendrils that hangs from a container passes any item in it up, curl to
 * curl, and into that container. A tendril with a redstone signal is limp: nothing gets past it, and what the strand holds
 * under it falls. A full container leaves the item hanging under it. Client and server move the item by the same rule, so
 * it climbs smoothly without a packet for each tick.
 */
public final class TendrilLift {
    private TendrilLift() {}

    /** What a tendril under {@code pos} can feed: the container there, or null. */
    @Nullable
    static IItemHandler container(Level level, BlockPos pos) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
    }

    private static boolean carries(BlockState s) {
        return s.getBlock() instanceof VoidTendrilBlock && !s.getValue(VoidTendrilBlock.RISING) && !s.getValue(VoidTendrilBlock.POWERED);
    }

    /** One tick of an item inside the tendril at {@code pos}. */
    static void carry(Level level, BlockPos pos, ItemEntity item) {
        double speed = CommonGoodsConfig.tendrilLift();
        // It can touch two tendrils of a strand at once: only the one its middle is in moves it.
        if (speed <= 0 || !item.isAlive() || !pos.equals(BlockPos.containing(item.getBoundingBox().getCenter()))) return;
        BlockPos.MutableBlockPos top = pos.mutable();
        while (carries(level.getBlockState(top))) top.move(Direction.UP);
        if (top.getY() == pos.getY()) return;
        IItemHandler into = container(level, top);
        if (into == null) return;
        double under = top.getY() - item.getBoundingBox().maxY;
        // Each curl takes hold slowly and flings it on to the next.
        double curl = item.getY() - Math.floor(item.getY());
        double up = under < 0.06 ? 0 : Math.min(under, speed * (1 + 0.7 * Math.sin(curl * 2 * Math.PI)));
        double g = item.isInWater() ? 0 : item.getGravity();
        item.setDeltaMovement(new Vec3((pos.getX() + 0.5 - item.getX()) * 0.2, up + g, (pos.getZ() + 0.5 - item.getZ()) * 0.2));
        item.setOnGround(false);
        item.fallDistance = 0;
        if (level.isClientSide) {
            if (level.random.nextInt(4) == 0) level.addParticle(ModGrowth.mote(ModGrowth.CYAN), item.getX(), item.getY() + 0.1, item.getZ(), 0, 0.01, 0);
            return;
        }
        if (under >= 0.06 || (item.tickCount + item.getId()) % 4 != 0) return; // asks at a hopper's pace, not every tick
        ItemStack all = item.getItem(), left = ItemHandlerHelper.insertItemStacked(into, all.copy(), false);
        if (left.getCount() == all.getCount()) return; // full: it hangs there and waits
        level.playSound(null, pos, ModSounds.CHORUS_PICK.get(), SoundSource.BLOCKS, 0.35F, 1.3F + level.random.nextFloat() * 0.2F);
        if (left.isEmpty()) item.discard();
        else item.setItem(left);
    }
}
