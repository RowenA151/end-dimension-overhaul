package io.github.rowena151.endoverhaul.custodian;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A player who opens anything in a Custodian's tower (a vault, a door, anything with a block entity) angers it (docs/19). */
public final class CustodianEvents {
    private CustodianEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CustodianEvents::onUse);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || e.getEntity().getAbilities().instabuild || e.getEntity().isSpectator()) return;
        BlockState s = sl.getBlockState(e.getPos());
        if (!opens(sl, e.getPos(), s)) return;
        angerAt(sl, e.getEntity(), Vec3.atCenterOf(e.getPos()));
    }

    /** Whether using this block is opening something: anything that keeps a block entity, a door, a trapdoor, a gate. */
    public static boolean opens(ServerLevel level, net.minecraft.core.BlockPos pos, BlockState s) {
        return level.getBlockEntity(pos) != null || s.getBlock() instanceof DoorBlock || s.getBlock() instanceof TrapDoorBlock
                || s.getBlock() instanceof FenceGateBlock;
    }

    /** Every Custodian whose tower {@code at} is in turns on {@code p}. Returns how many. */
    public static int angerAt(ServerLevel level, Player p, Vec3 at) {
        double r = EndOverhaulConfig.custodianHomeRadius() + EndOverhaulConfig.custodianLeashMargin() + 2, depth = EndOverhaulConfig.custodianTowerDepth() + 2;
        int n = 0;
        for (Custodian c : level.getEntitiesOfClass(Custodian.class, new AABB(at, at).inflate(r, depth, r), Custodian::isAlive)) {
            if (!c.inTower(at)) continue;
            c.provoke(p, true);
            n++;
        }
        return n;
    }
}
