package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The thin cloud around a well (docs/07): a glass bottle waved through it gathers slowly, a little each time, and
 * fills after several passes. The well itself is left undisturbed.
 */
public final class WellCloud {
    private WellCloud() {}

    /** The heart whose cloud the player stands in, or null. */
    public static WellHeartBlockEntity cloudAt(ServerLevel level, BlockPos at) {
        int r = (int) Math.ceil(EndOverhaulConfig.wellCloudRadius());
        double r2 = EndOverhaulConfig.wellCloudRadius() * EndOverhaulConfig.wellCloudRadius();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -3, -r), at.offset(r, 2, r)))
            if (p.distToCenterSqr(at.getX() + 0.5, p.getY() + 0.5, at.getZ() + 0.5) <= r2 && level.getBlockEntity(p) instanceof WellHeartBlockEntity be
                    && be.population() != 0)
                return be;
        return null;
    }

    /** One pass of a bottle through the cloud; true if the player was in a cloud. Fills the bottle after enough passes. */
    public static boolean gather(ServerLevel level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE)) return false;
        WellHeartBlockEntity heart = cloudAt(level, player.blockPosition());
        if (heart == null) return false;
        // One pass a second at most (kept on the player, not as an item cooldown, so other bottling is never blocked).
        long now = level.getGameTime();
        Long last = LAST_PASS.get(player.getUUID());
        if (last != null && now - last < EndOverhaulConfig.wellCloudCooldown() && now >= last) return true;
        LAST_PASS.put(player.getUUID(), now);
        int n = player.getData(ModFirst.CLOUD_GATHERED) + 1;
        int need = EndOverhaulConfig.wellCloudPasses();
        if (n >= need && !heart.takeFromCloud(level)) {
            // The cloud is thin now: the bottle stays one pass short until it thickens again.
            player.setData(ModFirst.CLOUD_GATHERED, need - 1);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.3F, 0.5F);
            return true;
        }
        if (n >= need) {
            player.setData(ModFirst.CLOUD_GATHERED, 0);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModFirst.FIRST_LIQUID.get())));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 1.0F, 0.6F);
        } else {
            player.setData(ModFirst.CLOUD_GATHERED, n);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.3F, 0.5F + 0.5F * n / need);
        }
        return true;
    }

    private static final java.util.Map<java.util.UUID, Long> LAST_PASS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Tests: forget pass timing. */
    public static void resetPasses() {
        LAST_PASS.clear();
    }

    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        if (!e.getItemStack().is(Items.GLASS_BOTTLE)) return;
        Player p = e.getEntity();
        // A bottle aimed at the well itself is the well's business (drain), and water is the bottle's.
        var hit = p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getViewVector(1).scale(p.blockInteractionRange())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, p));
        if (hit.getType() == HitResult.Type.BLOCK) {
            var s = p.level().getBlockState(hit.getBlockPos());
            if (s.is(ModFirst.VOID_WELL.get()) || s.is(ModFirst.WELL_HEART.get()) || !s.getFluidState().isEmpty()) return;
        }
        if (p.level() instanceof ServerLevel sl) {
            if (!gather(sl, p, e.getHand())) return;
        } else {
            // The client can't see the village's number; it trusts a cloud it can see around it.
            return;
        }
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
    }
}
