package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * An Elytra in hand never gets in a gravity crystal's way (Rowen 2026-12-22): using a Drift Crystal or an Upfall Cluster
 * works as with an empty hand, crouching too, instead of putting the wings on; and with a Gravity Crystal in the off hand,
 * the crystal is used. Runs on both sides, so they agree.
 */
public final class WingsInHand {
    private WingsInHand() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WingsInHand::onBlock);
        NeoForge.EVENT_BUS.addListener(WingsInHand::onItem);
    }

    /** Whether {@code s} is an Elytra: vanilla's, a Dragonwing, or another mod's made the same way. */
    public static boolean wings(ItemStack s) {
        return s.getItem() instanceof ElytraItem;
    }

    /** Whether {@code p} holds nothing but wings, and at least one pair. */
    private static boolean onlyWings(Player p) {
        ItemStack main = p.getMainHandItem(), off = p.getOffhandItem();
        return (wings(main) || wings(off)) && (main.isEmpty() || wings(main)) && (off.isEmpty() || wings(off));
    }

    private static void onBlock(PlayerInteractEvent.RightClickBlock e) {
        BlockState s = e.getLevel().getBlockState(e.getPos());
        if (!s.is(ModShelf.DRIFT_CRYSTAL.get()) && !s.is(ModGravity.UPFALL_CLUSTER.get())) return;
        // a crouch skips the block for any held item; wings alone don't count
        if (onlyWings(e.getEntity())) e.setUseBlock(TriState.TRUE);
        if (!wings(e.getItemStack())) return;
        e.setUseItem(TriState.FALSE);
        // a crystal with nothing to give: the click was still for it, so the wings aren't put on
        if (s.is(ModGravity.UPFALL_CLUSTER.get()) ? !s.getValue(UpfallClusterBlock.RIPE) : s.getValue(DriftCrystalBlock.NATURAL)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static void onItem(PlayerInteractEvent.RightClickItem e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || !wings(e.getItemStack())
                || !e.getEntity().getOffhandItem().is(ModGravity.GRAVITY_CRYSTAL.get())) return;
        // where the crystal can do nothing, the wings go on as usual
        Player p = e.getEntity();
        if (!Upfall.flipped(p) && (!GravityCrystalItem.allowed(e.getLevel()) || !GravityCrystalItem.ceilingAbove(e.getLevel(), p))) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.PASS); // on to the off hand
    }
}
