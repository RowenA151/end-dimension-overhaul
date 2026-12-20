package io.github.rowena151.endoverhaul.mote;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Void Motes gather around Void Wells and Dimensional Tears near players in the End, up to a few at each. */
public final class MoteSpawner {
    private MoteSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % Math.max(1, EndOverhaulConfig.moteInterval()) != 0 || EndOverhaulConfig.moteCap() <= 0) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && trySpawn(level, p.blockPosition(), true).isEmpty()) trySpawnAtFroglight(level, p.blockPosition(), true);
    }

    /**
     * Ticket D: Void Motes also gather by a Void Froglight (fewer, {@code smallLife.froglightMoteCap}), so a froglight pond at
     * a base is a mote lure. Tries one spawn by the nearest froglight to {@code near}; returns the motes spawned. Public for tests.
     */
    public static List<VoidMote> trySpawnAtFroglight(ServerLevel level, BlockPos near, boolean tickingOnly) {
        int cap = io.github.rowena151.endoverhaul.config.SmallLifeConfig.froglightMoteCap();
        if (cap <= 0) return new ArrayList<>();
        var light = BottledVoidMoteItem.nearest(level, near, EndOverhaulConfig.moteRange(), h -> h.is(ModMotes.VOID_FROGLIGHT_POI));
        if (light.isEmpty()) return new ArrayList<>();
        return spawnAt(level, light.get(), cap, Math.max(2, io.github.rowena151.endoverhaul.config.SmallLifeConfig.froglightLureRange()), tickingOnly);
    }

    /** Tries one spawn by the nearest Void Well to {@code near}; returns the motes spawned. Public for tests. */
    public static List<VoidMote> trySpawn(ServerLevel level, BlockPos near, boolean tickingOnly) {
        List<VoidMote> out = new ArrayList<>();
        // Motes gather by Void Wells and Dimensional Tears.
        var well = BottledVoidMoteItem.nearest(level, near, EndOverhaulConfig.moteRange(),
                h -> h.is(ModMotes.VOID_WELL_POI) || h.is(io.github.rowena151.endoverhaul.registry.ModTear.TEAR_POI));
        if (well.isEmpty()) return out;
        return spawnAt(level, well.get(), EndOverhaulConfig.moteCap(), EndOverhaulConfig.moteCapRadius(), tickingOnly);
    }

    /** One mote by {@code w}, unless {@code cap} are already within {@code capRadius} of it. */
    private static List<VoidMote> spawnAt(ServerLevel level, BlockPos w, int cap, double capRadius, boolean tickingOnly) {
        List<VoidMote> out = new ArrayList<>();
        if (tickingOnly ? !level.isPositionEntityTicking(w) : !level.isLoaded(w)) return out;
        int here = level.getEntitiesOfClass(VoidMote.class, new AABB(w).inflate(capRadius)).size();
        if (here >= cap) return out;
        var r = level.random;
        double roam = EndOverhaulConfig.moteRoam();
        VoidMote m = ModMotes.VOID_MOTE.get().create(level);
        if (m == null) return out;
        m.moveTo(w.getX() + 0.5 + (r.nextDouble() * 2 - 1) * roam, w.getY() + 1.5 + r.nextDouble() * 3, w.getZ() + 0.5 + (r.nextDouble() * 2 - 1) * roam, 0, 0);
        m.setHome(m.blockPosition());
        if (!VoidMote.openAt(level, m.blockPosition())) return out; // never inside terrain or a standing stone
        if (VoidMote.inCave(level, m.blockPosition())) return out; // motes avoid the End caves
        if (!net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(m, level, MobSpawnType.NATURAL)) return out;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.NATURAL, null);
        if (m.isSpawnCancelled()) return out;
        if (level.addFreshEntity(m)) out.add(m);
        return out;
    }
}
