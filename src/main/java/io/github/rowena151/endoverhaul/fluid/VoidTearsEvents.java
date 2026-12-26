package io.github.rowena151.endoverhaul.fluid;

import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Glass bottles fill with void tears, in the End only. */
public final class VoidTearsEvents {
    private VoidTearsEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VoidTearsEvents::onUseItem);
    }

    private static void onUseItem(PlayerInteractEvent.RightClickItem e) {
        ItemStack stack = e.getItemStack();
        if (!stack.is(Items.GLASS_BOTTLE) || e.getLevel().dimension() != Level.END) return;
        HitResult hit = e.getEntity().pick(e.getEntity().blockInteractionRange(), 1.0F, true);
        if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) return;
        FluidState fluid = e.getLevel().getFluidState(bh.getBlockPos());
        if (!fluid.is(ModFluids.VOID_TEARS.get())) return;
        e.getLevel().playSound(e.getEntity(), e.getEntity().blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 0.7F);
        if (!e.getLevel().isClientSide) {
            e.getLevel().gameEvent(e.getEntity(), GameEvent.FLUID_PICKUP, bh.getBlockPos());
            e.getEntity().awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
            e.getEntity().setItemInHand(e.getHand(), ItemUtils.createFilledResult(stack, e.getEntity(), new ItemStack(ModItems.VOID_TEARS_BOTTLE.get())));
        }
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        e.setCanceled(true);
    }
}
