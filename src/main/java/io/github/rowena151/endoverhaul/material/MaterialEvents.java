package io.github.rowena151.endoverhaul.material;

import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.GlowInkSacItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Breath Moss Carpet works as a Glow Ink Sac on signs (Rowen: it substitutes for the sac in recipes and uses). */
public final class MaterialEvents {
    private MaterialEvents() {}

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        ItemStack held = e.getItemStack();
        if (!held.is(ModGround.BREATH_MOSS_CARPET.get().asItem())) return;
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        if (!(level.getBlockEntity(pos) instanceof SignBlockEntity sign)) return;
        Player p = e.getEntity();
        if (!p.mayBuild() || sign.isWaxed() || p.isSecondaryUseActive()) return;
        boolean front = sign.isFacingFrontText(p);
        GlowInkSacItem sac = (GlowInkSacItem) Items.GLOW_INK_SAC;
        if (!sac.canApplyToSign(sign.getText(front), p)) return;
        // From here both sides cancel, so the carpet is never placed against the sign (as vanilla's sac path).
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (!level.isClientSide) {
            java.util.UUID editor = sign.getPlayerWhoMayEdit();
            if (editor != null && !editor.equals(p.getUUID())) return;
            if (!sac.tryApplyToSign(level, sign, front, p)) return;
            sign.executeClickCommandsIfPresent(p, level, pos, front);
            p.awardStat(Stats.ITEM_USED.get(held.getItem()));
            level.gameEvent(GameEvent.BLOCK_CHANGE, sign.getBlockPos(), GameEvent.Context.of(p, sign.getBlockState()));
            held.consume(1, p);
        }
    }
}
