package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The per-cluster fight controller that replaces vanilla's singleton. For every cluster with a player near its perch it
 * keeps the arena loaded and makes sure the cluster's dragon exists while the domain is active; it shows a boss bar to
 * players inside that domain only; and when the dragon dies it marks the domain slain and snaps the chains on every
 * Eyrie link of the cluster, one after another.
 */
public final class ClusterFights {
    private ClusterFights() {}

    /** Loads the chunk a missing dragon was last seen in, for a few seconds, so it comes back to its fight. */
    private static final TicketType<ChunkPos> SEEK = TicketType.create("endoverhaul_dragon_seek", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    private static final class Fight {
        final ServerBossEvent bar;
        final ChunkPos perchChunk;
        boolean ticket;
        int missingTicks;
        final Roost.Timers roost = new Roost.Timers();

        Fight(ChunkPos perchChunk) {
            this.perchChunk = perchChunk;
            this.bar = new ServerBossEvent(ModDragon.CLUSTER_DRAGON.get().getDescription(), BossEvent.BossBarColor.PINK,
                    BossEvent.BossBarOverlay.PROGRESS);
            bar.setPlayBossMusic(true);
            bar.setCreateWorldFog(true);
        }
    }

    private record Snap(UUID pair, int side) {}

    private static final Map<Long, Fight> FIGHTS = new HashMap<>();
    private static final Deque<Snap> SNAPS = new ArrayDeque<>();
    private static int snapCooldown;

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END && e.getChunk() instanceof LevelChunk chunk) onChunkLoad(level, chunk);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            FIGHTS.clear();
            SNAPS.clear();
        });
    }

    private static void tick(ServerLevel end) {
        tickSnaps(end);
        if (end.getGameTime() % 20 != 0) return;
        MinecraftServer server = end.getServer();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        DomainRegistry domains = DomainRegistry.get(server);
        Map<Long, List<ServerPlayer>> inDomain = new HashMap<>();
        Set<Long> nearPerch = new HashSet<>();
        Set<Long> inRoost = new HashSet<>();
        Map<Long, Cluster> clusters = new HashMap<>();
        int arena = EndOverhaulConfig.arenaRadius();
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator()) continue;
            Cluster c = l.nearestCluster(p.getX() / e, p.getZ() / e);
            long key = c.cell().key();
            clusters.put(key, c);
            if (c.inDomain(p.getX() / e, p.getZ() / e)) inDomain.computeIfAbsent(key, k -> new ArrayList<>()).add(p);
            int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
            double dx = p.getX() - perch[0], dz = p.getZ() - perch[1];
            if (dx * dx + dz * dz <= (double) arena * arena) nearPerch.add(key);
            if (DragonArena.inRoost(p.getX(), p.getZ(), perch[0], perch[1], EndOverhaulConfig.roostRadius())) inRoost.add(key);
        }
        for (Long key : clusters.keySet()) FIGHTS.computeIfAbsent(key, k -> new Fight(perchChunk(clusters.get(k), e)));

        for (Map.Entry<Long, Fight> entry : FIGHTS.entrySet()) {
            long key = entry.getKey();
            Fight f = entry.getValue();
            CellPos cell = CellPos.fromKey(key);
            boolean active = domains.touch(cell, end.getGameTime()).state() == DomainState.ACTIVE;
            if (nearPerch.contains(key)) {
                end.getChunkSource().addRegionTicket(TicketType.DRAGON, f.perchChunk, 9, Unit.INSTANCE);
                f.ticket = true;
                if (active && arenaLoaded(end, f.perchChunk)) {
                    // Spawns only when the cluster has no recorded dragon; a recorded one that is merely unloaded
                    // is fetched by loading the chunk it was last seen in, never replaced.
                    ClusterDragon d = ensureDragon(end, l.cluster(cell), false);
                    DragonData data = DragonData.get(server);
                    if (d != null) {
                        f.missingTicks = 0;
                        data.setLastSeen(cell, d.chunkPosition().toLong());
                    } else if ((f.missingTicks += 20) >= EndOverhaulConfig.dragonSeekSeconds() * 20 && data.lastSeen(cell) != null) {
                        ChunkPos seen = new ChunkPos(data.lastSeen(cell));
                        end.getChunkSource().addRegionTicket(SEEK, seen, 2, seen);
                        f.missingTicks = 0;
                    }
                }
            } else if (f.ticket) {
                end.getChunkSource().removeRegionTicket(TicketType.DRAGON, f.perchChunk, 9, Unit.INSTANCE);
                f.ticket = false;
            }
            ClusterDragon d = active ? find(end, cell) : null;
            if (d != null && d.dragonDeathTime == 0 && inRoost.contains(key) && arenaLoaded(end, f.perchChunk)) {
                Roost.tick(end, cell, DragonArena.perch(l.cluster(cell), e, EndOverhaulConfig.perchOffset()), d, f.roost, 20);
            }
            f.bar.setVisible(d != null);
            if (d != null) f.bar.setProgress(d.getHealth() / d.getMaxHealth());
            Set<ServerPlayer> want = new HashSet<>(d == null ? List.of() : inDomain.getOrDefault(key, List.of()));
            for (ServerPlayer p : new ArrayList<>(f.bar.getPlayers())) if (!want.contains(p)) f.bar.removePlayer(p);
            for (ServerPlayer p : want) f.bar.addPlayer(p);
        }
    }

    private static ChunkPos perchChunk(Cluster c, int e) {
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        return new ChunkPos(perch[0] >> 4, perch[1] >> 4);
    }

    private static boolean arenaLoaded(ServerLevel end, ChunkPos chunk) {
        return end.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, false) instanceof LevelChunk lc
                && lc.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && end.areEntitiesLoaded(chunk.toLong());
    }

    /** The cluster's living dragon if it is loaded, or null. */
    public static ClusterDragon find(ServerLevel end, CellPos cell) {
        UUID id = DragonData.get(end.getServer()).dragon(cell);
        if (id == null) return null;
        Entity found = end.getEntity(id);
        return found instanceof ClusterDragon d && !d.isRemoved() ? d : null;
    }

    /** Whether this dragon is its cluster's recorded dragon in a domain that still has one. */
    static boolean isCurrent(ServerLevel end, ClusterDragon dragon) {
        UUID id = DragonData.get(end.getServer()).dragon(dragon.cell());
        if (id == null) return DomainRegistry.get(end.getServer()).touch(dragon.cell(), end.getGameTime()).state() == DomainState.ACTIVE;
        return id.equals(dragon.getUUID());
    }

    /** A dragon discarded by a command or as a duplicate: if it was the recorded one, the cluster may raise another. */
    static void onDiscarded(ServerLevel end, ClusterDragon dragon) {
        DragonData data = DragonData.get(end.getServer());
        if (dragon.getUUID().equals(data.dragon(dragon.cell()))) data.setDragon(dragon.cell(), null);
    }

    /**
     * The cluster's dragon: the recorded one, any dragon of this cell near its perch (adopted), or, when {@code spawn}
     * is set or no dragon was ever recorded, a new one above the perch. Null if the domain is not active, or if there is
     * none and not spawning.
     */
    public static ClusterDragon ensureDragon(ServerLevel end, Cluster c, boolean spawn) {
        DragonData data = DragonData.get(end.getServer());
        if (DomainRegistry.get(end.getServer()).touch(c.cell(), end.getGameTime()).state() != DomainState.ACTIVE) return null;
        ClusterDragon d = find(end, c.cell());
        if (d != null) return d;
        int e = EndLattice.get(end.getServer()).settings().endScale();
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        List<ClusterDragon> near = end.getEntitiesOfClass(ClusterDragon.class,
                new AABB(perch[0], end.getMinBuildHeight(), perch[1], perch[0], end.getMaxBuildHeight(), perch[1]).inflate(192, 0, 192),
                x -> !x.isRemoved() && x.cell().equals(c.cell()));
        if (!near.isEmpty()) {
            data.setDragon(c.cell(), near.get(0).getUUID());
            return near.get(0);
        }
        if (!spawn && data.dragon(c.cell()) != null) return null;
        return spawn(end, c, perch);
    }

    private static ClusterDragon spawn(ServerLevel end, Cluster c, int[] perch) {
        end.getChunk(perch[0] >> 4, perch[1] >> 4, ChunkStatus.FULL, true);
        int y = end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, perch[0], perch[1]);
        if (y <= end.getMinBuildHeight() + 10) {
            EndOverhaul.LOGGER.warn("Cluster {} has no perch at {} {} (void); no dragon", c.cell(), perch[0], perch[1]);
            return null;
        }
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(end);
        if (d == null) return null;
        d.setCell(c.cell());
        d.setFightOrigin(new BlockPos(perch[0], y, perch[1]));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.moveTo(perch[0] + 0.5, y + EndOverhaulConfig.dragonSpawnHeight(), perch[1] + 0.5, end.random.nextFloat() * 360.0F, 0.0F);
        end.addFreshEntity(d);
        DragonData.get(end.getServer()).setDragon(c.cell(), d.getUUID());
        EndOverhaul.LOGGER.info("Dragon of cluster {} rises over its perch at {} {} {}", c.cell(), perch[0], y, perch[1]);
        return d;
    }

    /** The dragon died: the domain is slain, the bar goes, and every Eyrie link of the cluster snaps its chains. */
    static void onKilled(ServerLevel end, ClusterDragon dragon) {
        MinecraftServer server = end.getServer();
        CellPos cell = dragon.cell();
        if (!dragon.getUUID().equals(DragonData.get(server).dragon(cell))) {
            EndOverhaul.LOGGER.info("A stray dragon of cluster {} died; the cluster's fight is unchanged", cell);
            return;
        }
        boolean firstKill = !DragonData.get(server).killedBefore(cell);
        long age = end.getGameTime() - DomainRegistry.get(server).touch(cell, end.getGameTime()).stateSince();
        DragonData.get(server).markKilled(cell);
        DomainRegistry.get(server).setState(cell, DomainState.SLAIN, end.getGameTime());
        BlockPos origin = dragon.getFightOrigin();
        EyrieRewards.drop(end, EyrieRewards.floor(end, origin.getX(), origin.getZ()), firstKill, age, true);
        Fight f = FIGHTS.get(cell.key());
        if (f != null) {
            f.bar.removeAllPlayers();
            f.bar.setVisible(false);
        }
        EndOverhaul.LOGGER.info("Dragon of cluster {} slain; lighting its Eyrie links", cell);
        lightAllLinks(server, EndLattice.get(server).cluster(cell));
    }

    /** Unchains every lattice pair of the cluster now; the blocks follow one by one. */
    public static int lightAllLinks(MinecraftServer server, Cluster c) {
        long seed = server.overworld().getSeed();
        int lit = 0;
        for (Satellite s : c.satellites()) {
            UUID id = RiftLattice.pairId(seed, s);
            boolean changed = RiftRegistry.edit(server, n -> {
                n.ensureLattice(id, RiftLattice.ref(s));
                return n.unchain(id);
            });
            if (changed) {
                lit++;
                SNAPS.add(new Snap(id, 1));
                SNAPS.add(new Snap(id, 0));
            }
        }
        return lit;
    }

    private static void tickSnaps(ServerLevel end) {
        if (SNAPS.isEmpty() || --snapCooldown > 0) return;
        snapCooldown = Math.max(1, EndOverhaulConfig.dragonLinkDelay());
        Snap s = SNAPS.poll();
        MinecraftServer server = end.getServer();
        RiftNetwork.Pair pair = RiftRegistry.network(server).pair(s.pair()).orElse(null);
        if (pair == null) return;
        // Only halves in loaded chunks snap now, so a kill never loads or generates chunks far out at the satellites;
        // the rest drop their chains when their chunk next loads (see onChunkLoad).
        if (pair.half(s.side()).placed() == null) {
            if (pair.lattice() == null) return;
            ClusterLattice l = EndLattice.get(server);
            Satellite sat = RiftLattice.fromRef(l, pair.lattice());
            int e = l.settings().endScale();
            int[] xz = s.side() == 0 ? RiftLattice.satelliteHalf(sat, e) : RiftLattice.eyrieHalf(l.cluster(sat.cell()), sat, e);
            if (!end.hasChunk(xz[0] >> 4, xz[1] >> 4)) return;
        }
        ServerLevel[] out = new ServerLevel[1];
        RiftGates.halfPos(server, pair, s.side(), out).filter(pos -> out[0].isLoaded(pos)).ifPresent(pos -> {
            BlockState st = out[0].getBlockState(pos);
            if (st.is(ModRift.RIFT_GATE.get()) && st.getValue(RiftGateBlock.CHAINED)) {
                out[0].setBlock(pos, st.setValue(RiftGateBlock.CHAINED, false), Block.UPDATE_ALL);
                RiftGates.dropChains(out[0], pos);
                out[0].playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.0F, 0.7F);
            }
        });
    }

    /** A still-chained lattice half loading after its link was lit by a kill drops its chains on the next tick. */
    private static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        // The event can come from a chunk worker thread: look at the chunk on the server thread.
        level.getServer().execute(() -> {
            List<BlockPos> chained = new ArrayList<>();
            for (var be : chunk.getBlockEntities().values()) {
                if (be instanceof RiftGateBlockEntity gate && gate.lattice() != null && be.getBlockState().is(ModRift.RIFT_GATE.get())
                        && be.getBlockState().getValue(RiftGateBlock.CHAINED)) chained.add(be.getBlockPos());
            }
            for (BlockPos pos : chained) if (level.isLoaded(pos)) RiftGates.resolve(level, pos);
        });
    }

    /** Runs every queued chain snap now (tests and admin commands). */
    public static void flushSnaps(ServerLevel end) {
        while (!SNAPS.isEmpty()) {
            snapCooldown = 0;
            tickSnaps(end);
        }
    }
}
