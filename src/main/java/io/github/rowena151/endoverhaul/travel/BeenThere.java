package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TravelConfig;
import io.github.rowena151.endoverhaul.first.KnownWells;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.firstsight.FirstSightTrip;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.sky.SkyLore;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Notes, once a second, the places a player in the End has got to: First wells and Wayposts (gates and Eyries are noted by
 * {@link SkyLore#visits}, Fixed Stars by being touched), and sets the far halves of the arrival rooms' gates that lead to the
 * well or Keeper's hall they are at, so they can be woken from there (docs/06, "Only where you have been").
 */
public final class BeenThere {
    private BeenThere() {}

    private static final int EVERY = 20;

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer) && (p.tickCount + p.getId()) % EVERY == 0) look(p);
        });
    }

    /** One look at where {@code p} stands (the tick calls it; tests call it directly). */
    public static void look(ServerPlayer p) {
        if (p.level().dimension() != Level.END || p.isSpectator() || !p.isAlive()) return;
        ServerLevel end = p.serverLevel();
        ClusterLattice l = EndLattice.get(p.server);
        int r = TravelConfig.wellRadius(), h = TravelConfig.wellHeight();
        boolean changed = false;
        for (FirstWellSites.Site s : EndLattice.wells(end.getSeed()).near(p.getX(), p.getZ(), Math.max(r, TravelConfig.gateRadius()))) {
            if (!end.isLoaded(new net.minecraft.core.BlockPos(s.x(), 64, s.z())) || !Wells.stands(end, s)) continue;
            RiftExtraGates.setFarHalvesAtWell(end, s);
            if (s.distance(p.getX(), p.getZ()) > r) continue;
            if (Math.abs(p.getY() - SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, s.x(), s.z())) > h) continue;
            KnownWells.learn(p, s.x(), s.z());
            changed |= SkyLore.get(p.server).visit(p.getUUID(), FirstSightTrip.wellId(s.x(), s.z()));
        }
        double v = EndOverhaulConfig.skyVisitRadius();
        if (v > 0) for (WaypostSites.Site w : WaypostSites.near(l, p.getX(), p.getZ(), v)) changed |= SkyLore.get(p.server).visit(p.getUUID(), w.id());
        if (changed) SkyLore.send(p);
        var ids = end.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart st : end.structureManager().startsForStructure(new ChunkPos(p.blockPosition()), s -> target(ids, s)))
            RiftExtraGates.setFarHalvesAtTarget(end, ids.getKey(st.getStructure()).toString(), st.getChunkPos());
    }

    private static boolean target(net.minecraft.core.Registry<Structure> ids, Structure s) {
        return ids.wrapAsHolder(s).is(KeeperDungeonStructure.TARGETS);
    }
}
