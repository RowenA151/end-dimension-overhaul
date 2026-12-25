package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.boss.HeartKeep;
import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Dying with a charged End Respawn Anchor as your spawn (docs/08): everything you carried is returned to the anchor,
 * and one of its charges is spent ({@code anchor.chargesPerDeath}). The items wait there without despawning.
 */
public final class AnchorDeaths {
    private AnchorDeaths() {}

    /** Runs early (HIGH), before the grave mods: Quark's Totem of Holding, which listens at NORMAL, would else take it all from a charged anchor. */
    public static void onDrops(LivingDropsEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer sp)) return;
        if (sp.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        if (HeartKeep.keeps(sp)) return; // it all goes to their Gathered Heart, which asks nothing for it
        returnToAnchor(sp, e.getDrops());
    }

    /** Moves the drops to the player's charged anchor. Returns the items now waiting there, or null if none protected them. */
    public static List<ItemEntity> returnToAnchor(ServerPlayer sp, java.util.Collection<ItemEntity> drops) {
        BlockPos pos = sp.getRespawnPosition();
        if (pos == null) return null;
        ServerLevel level = sp.server.getLevel(sp.getRespawnDimension());
        if (level == null) return null;
        BlockState state = level.getBlockState(pos);
        if (!EndRespawnAnchorBlock.isCharged(state)) return null;
        if (drops.stream().allMatch(d -> d.getItem().isEmpty())) return null; // nothing to bring back, so nothing to pay for
        EndRespawnAnchorBlock.spend(level, pos, state);
        List<ItemEntity> moved = new ArrayList<>();
        double x = pos.getX() + 0.5, y = pos.getY() + 1.05, z = pos.getZ() + 0.5;
        for (var it = drops.iterator(); it.hasNext(); ) {
            ItemEntity d = it.next();
            if (d.getItem().isEmpty()) continue;
            ItemEntity n = new ItemEntity(level, x, y, z, d.getItem().copy(), 0, 0.05, 0);
            n.setUnlimitedLifetime();
            n.setPickUpDelay(10);
            if (level.addFreshEntity(n)) { // a refused spawn leaves the drop where the player fell rather than lose it
                moved.add(n);
                it.remove();
            }
        }
        return moved;
    }
}
