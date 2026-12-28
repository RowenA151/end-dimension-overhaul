package io.github.rowena151.endoverhaul.custodian;

import io.github.rowena151.endoverhaul.block.GuardedVaultBlock;
import io.github.rowena151.endoverhaul.block.TopVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A player who tries a Custodian's vault, by hand or with a pickaxe, has it to deal with (docs/19). Nothing else in its tower is its business. */
public final class CustodianEvents {
    private CustodianEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> tried(e, e.getPos()));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> tried(e, e.getPos()));
    }

    private static void tried(PlayerInteractEvent e, BlockPos pos) {
        if (e.getLevel() instanceof ServerLevel sl && !e.getEntity().getAbilities().instabuild && !e.getEntity().isSpectator()) tryVault(sl, e.getEntity(), pos);
    }

    /** {@code p} tries what stands at {@code pos}. Returns whether a Custodian turned on them for it. */
    public static boolean tryVault(ServerLevel level, Player p, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof GuardedVaultBlock) || !(level.getBlockEntity(pos) instanceof TopVaultBlockEntity v) || v.custodian() == null
                || !(level.getEntity(v.custodian()) instanceof Custodian c) || !c.isAlive()) return false;
        c.provoke(p, false);
        return true;
    }
}
