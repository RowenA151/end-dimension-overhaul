package io.github.rowena151.endoverhaul.travel;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * A traveller in the Lattice only looks, jumps and crouches (Rowen, 2026-12-25: "make sure ... you can't place blocks"):
 * nothing is placed, broken, used, struck or dropped there, in any game mode. The interaction events fire on both sides, so
 * the client doesn't show a block for a moment that the server then takes back. What the client hides is {@code client.LatticeClient}.
 */
public final class LatticeStill {
    private LatticeStill() {}

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        // First in line, so no other listener acts on a click that comes to nothing.
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.RightClickBlock e) -> {
            if (!still(e.getEntity())) return;
            e.setCancellationResult(InteractionResult.FAIL);
            e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.RightClickItem e) -> {
            if (!still(e.getEntity())) return;
            e.setCancellationResult(InteractionResult.FAIL);
            e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.LeftClickBlock e) -> {
            if (still(e.getEntity())) e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.EntityInteract e) -> {
            if (still(e.getEntity())) e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.EntityInteractSpecific e) -> {
            if (still(e.getEntity())) e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (AttackEntityEvent e) -> {
            if (still(e.getEntity())) e.setCanceled(true);
        });
        // An item another mod starts by a key of its own, and blocks it sets or breaks without a click.
        bus.addListener(EventPriority.HIGHEST, (LivingEntityUseItemEvent.Start e) -> {
            if (e.getEntity() instanceof Player p && still(p)) e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (BlockEvent.BreakEvent e) -> {
            if (still(e.getPlayer())) e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (BlockEvent.EntityPlaceEvent e) -> {
            if (e.getEntity() instanceof Player p && still(p)) e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, LatticeStill::onToss);
    }

    private static boolean still(Player p) {
        return LatticeTravel.inLattice(p.level());
    }

    /** A meal, a drawn bow or a raised spyglass brought in from outside is put down. */
    public static void letGo(Player p) {
        if (p.isUsingItem()) p.stopUsingItem();
    }

    /** A dropped item would be left behind in the void, so it goes back where it came from. */
    private static void onToss(ItemTossEvent e) {
        Player p = e.getPlayer();
        if (!still(p)) return;
        // Cancelling alone would destroy it: the stack has already left the inventory.
        Inventory inv = p.getInventory();
        ItemStack stack = e.getEntity().getItem();
        if (inv.getSelected().isEmpty()) {
            inv.setItem(inv.selected, stack.copy());
            e.setCanceled(true);
        } else if (inv.add(stack) && stack.isEmpty()) {
            e.setCanceled(true);
        }
    }
}
