package io.github.rowena151.endoverhaul.elder;

import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Feeding an Elder Wyrm from its back: a rider can't click the creature they sit on, so Coral Dust used in the air goes to it. */
public final class ElderWyrmEvents {
    private ElderWyrmEvents() {}

    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity().getVehicle() instanceof ElderWyrm w)) return;
        if (!e.getItemStack().is(io.github.rowena151.endoverhaul.registry.ModCoral.CORAL_DUST.get())) return;
        if (e.getLevel().isClientSide) {
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
            return;
        }
        if (w.feedFromBack(e.getEntity(), e.getHand())) {
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }
}
