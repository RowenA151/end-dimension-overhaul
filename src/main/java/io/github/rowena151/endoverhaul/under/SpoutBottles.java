package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A glass bottle used while standing in a Tearspout fills a Bottle of Void Tears: the spouts are a renewable tear source. */
public final class SpoutBottles {
    private SpoutBottles() {}

    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        Player p = e.getEntity();
        if (!e.getItemStack().is(Items.GLASS_BOTTLE) || !inSpout(p)) return;
        if (!p.level().isClientSide) {
            ItemStack filled = ItemUtils.createFilledResult(e.getItemStack(), p, new ItemStack(ModItems.VOID_TEARS_BOTTLE.get()));
            p.setItemInHand(e.getHand(), filled);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 0.7F); // as from a pool
            p.level().gameEvent(p, GameEvent.FLUID_PICKUP, p.blockPosition());
            p.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
        }
        e.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide));
        e.setCanceled(true);
    }

    /** Whether the player's feet or eyes are in a Tearspout. */
    public static boolean inSpout(Player p) {
        return p.level().getBlockState(p.blockPosition()).is(ModUnder.TEARSPOUT.get())
                || p.level().getBlockState(BlockPos.containing(p.getX(), p.getEyeY(), p.getZ())).is(ModUnder.TEARSPOUT.get());
    }
}
