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
import io.github.rowena151.endoverhaul.registry.ModDomain;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * keeps the arena loaded and makes sure the cluster's dragon exists while the domain is active; it shows a boss bar only to
 * players who have attacked the dragon and stay near it; and when the dragon dies it marks the domain slain and snaps the chains on every
 * Eyrie link of the cluster, one after another.
 */
public final class ClusterFights {
    private ClusterFights() {}

    /** Loads the chunk a missing dragon was last seen in, for a few seconds, so it comes back to its fight. */
    private static final TicketType<ChunkPos> SEEK = TicketType.create("endoverhaul_dragon_seek", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    private static final class Fight {
        final ServerBossEvent bar;
        final ChunkPos perchChunk;
        /** The arena ticket's radius, kept so the ticket taken is the one let go if the config changes between. */
        final int ticketRadius = ticketRadius();
        boolean ticket;
        int missingTicks;
        final Roost.Timers roost = new Roost.Timers();

        Fight(ChunkPos perchChunk) {
            this.perchChunk = perchChunk;
            this.bar = new ServerBossEvent(ModDragon.CLUSTER_DRAGON.get().getDescription(), BossEvent.BossBarColor.PINK,
                    BossEvent.BossBarOverlay.PROGRESS);
            bar.setPlayBossMusic(true);
            // no setCreateWorldFog: vanilla's fight fog pulls visibility in to a few dozen blocks, and at Eyrie scale
            // the dragon, its pillars and the breath clouds vanish in it
        }
    }

    /** One half's chains to snap, or (for a resummon) to hang again. */
    private record Snap(UUID pair, int side, boolean chain) {}

    private static final Map<Long, Fight> FIGHTS = new HashMap<>();

    /** A wild nest with a player near it: its chunk kept loaded, its dragon fetched or raised. No boss bar: not the portal fight. */
    private static final class WildFight {
        final io.github.rowena151.endoverhaul.lattice.Domain domain;
        final ChunkPos nestChunk;
        final Roost.Timers scales = new Roost.Timers();
        boolean ticket;
        int missingTicks;

        WildFight(io.github.rowena151.endoverhaul.lattice.Domain domain, int e) {
            this.domain = domain;
            this.nestChunk = new ChunkPos((domain.centerX() * e) >> 4, (domain.centerZ() * e) >> 4);
        }
    }

    private static final Map<Long, WildFight> WILD = new HashMap<>();
    /** The ticket that keeps a wild nest's chunks loaded while a player is near it: enough that its dragon's circle (60 out) ticks. */
    private static final int WILD_TICKET = 6;
    private static final Deque<Snap> SNAPS = new ArrayDeque<>();
    private static int snapCooldown;

    public static void register() {
        // On patrol (and its flight home) it flies over its domain's land, not through it: it breaks no blocks.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityMobGriefingEvent e) -> {
            if (e.getEntity() instanceof ClusterDragon d && (d.isPatrolling() || d.isArriving())) e.setCanGrief(false);
        });
        // The dragon is the Eyrie's own: its breath and fireballs hurt the End's mobs, but none of them turns on it.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent e) -> {
            if (!(e.getEntity() instanceof net.minecraft.world.entity.player.Player) && isDragon(e.getNewAboutToBeSetTarget())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END && e.getChunk() instanceof LevelChunk chunk) onChunkLoad(level, chunk);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            FIGHTS.clear();
            WILD.clear();
            SNAPS.clear();
        });
    }

    private static void tick(ServerLevel end) {
        tickSnaps(end);
        if (end.getGameTime() % EndOverhaulConfig.wildReturnCheckTicks() == 0) tickReturns(end);
        if (end.getGameTime() % 20 != 0) return;
        MinecraftServer server = end.getServer();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        DomainRegistry domains = DomainRegistry.get(server);
        Set<Long> nearPerch = new HashSet<>();
        Set<Long> inRoost = new HashSet<>();
        Map<Long, Cluster> clusters = new HashMap<>();
        int arena = EndOverhaulConfig.arenaRadius();
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator()) continue;
            Cluster c = l.nearestCluster(p.getX() / e, p.getZ() / e);
            long key = c.cell().key();
            clusters.put(key, c);
            int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
            double dx = p.getX() - perch[0], dz = p.getZ() - perch[1];
            if (dx * dx + dz * dz <= (double) arena * arena) nearPerch.add(key);
            if (DragonArena.inRoost(p.getX(), p.getZ(), perch[0], perch[1], EndOverhaulConfig.roostRadius())) inRoost.add(key);
        }
        for (Long key : clusters.keySet()) FIGHTS.computeIfAbsent(key, k -> new Fight(perchChunk(clusters.get(k), e)));
        tickWild(end, l, e, domains);

        for (Map.Entry<Long, Fight> entry : FIGHTS.entrySet()) {
            long key = entry.getKey();
            Fight f = entry.getValue();
            CellPos cell = CellPos.fromKey(key);
            boolean active = domains.touch(cell, end.getGameTime()).state() == DomainState.ACTIVE;
            if (nearPerch.contains(key)) {
                end.getChunkSource().addRegionTicket(TicketType.DRAGON, f.perchChunk, f.ticketRadius, Unit.INSTANCE);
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
                end.getChunkSource().removeRegionTicket(TicketType.DRAGON, f.perchChunk, f.ticketRadius, Unit.INSTANCE);
                f.ticket = false;
            }
            if (!active && nearPerch.contains(key) && arenaLoaded(end, f.perchChunk)) {
                active = tryResummon(end, l.cluster(cell));
            }
            ClusterDragon d = active ? find(end, cell) : null;
            if (d != null && d.dragonDeathTime == 0 && inRoost.contains(key) && arenaLoaded(end, f.perchChunk)) {
                Roost.tick(end, cell, DragonArena.perch(l.cluster(cell), e, EndOverhaulConfig.perchOffset()), d, f.roost, 20);
            }
            // The bar (and with it the fight music, which the client plays while a boss bar asks for it) shows only
            // to players who have attacked this dragon: one flying by is scenery, not a fight. Dying or going
            // dragon.barRange blocks away ends a player's fight.
            Set<ServerPlayer> want = new HashSet<>();
            if (d != null) {
                d.fighters().prune(d, end.players(), EndOverhaulConfig.dragonBarRange());
                for (ServerPlayer p : end.players()) if (d.fighters().has(p.getUUID())) want.add(p);
                f.bar.setProgress(d.getHealth() / d.getMaxHealth());
            }
            f.bar.setVisible(!want.isEmpty());
            for (ServerPlayer p : new ArrayList<>(f.bar.getPlayers())) if (!want.contains(p)) f.bar.removePlayer(p);
            for (ServerPlayer p : want) f.bar.addPlayer(p);
        }
    }

    /**
     * The wild nests (V1-A): each one a player comes within {@code wildDragons.wakeDistance} of keeps its chunks loaded
     * and, while its domain is active, has its dragon: the recorded one fetched (its last chunk loaded), or a new one
     * raised over the nest, the first time, as the Eyrie's dragon is.
     */
    private static void tickWild(ServerLevel end, ClusterLattice l, int e, DomainRegistry domains) {
        MinecraftServer server = end.getServer();
        Set<Long> near = new HashSet<>();
        double wake = EndOverhaulConfig.wildWakeDistance();
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator()) continue;
            for (io.github.rowena151.endoverhaul.lattice.Domain w : l.domainsAround(p.getX() / e, p.getZ() / e)) {
                if (!w.isWild()) continue;
                if (Math.hypot(p.getX() - w.centerX() * e, p.getZ() - w.centerZ() * e) > wake) continue;
                near.add(w.key());
                WILD.computeIfAbsent(w.key(), k -> new WildFight(w, e));
            }
        }
        for (var it = WILD.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            long key = entry.getKey();
            WildFight f = entry.getValue();
            if (!near.contains(key)) {
                if (f.ticket) end.getChunkSource().removeRegionTicket(TicketType.DRAGON, f.nestChunk, WILD_TICKET, Unit.INSTANCE);
                it.remove();
                continue;
            }
            if (!f.ticket) {
                end.getChunkSource().addRegionTicket(TicketType.DRAGON, f.nestChunk, WILD_TICKET, Unit.INSTANCE);
                f.ticket = true;
            }
            boolean active = domains.touch(key, end.getGameTime()).state() == DomainState.ACTIVE;
            if (!active || !arenaLoaded(end, f.nestChunk)) continue;
            ClusterDragon d = ensureWild(end, f.domain, false);
            DragonData data = DragonData.get(server);
            if (d != null) {
                f.missingTicks = 0;
                data.setLastSeen(key, d.chunkPosition().toLong());
                int[] nest = {f.domain.centerX() * e, f.domain.centerZ() * e};
                int r = EndOverhaulConfig.roostRadius();
                // as at the Eyrie: only for someone who has come in to its nest, and only while it is there itself
                if (d.isAlive() && DragonArena.inRoost(d.getX(), d.getZ(), nest[0], nest[1], r)
                        && end.players().stream().anyMatch(p -> !p.isSpectator() && DragonArena.inRoost(p.getX(), p.getZ(), nest[0], nest[1], r)))
                    Roost.shedOverTime(end, nest, d, f.scales, 20);
            } else if ((f.missingTicks += 20) >= EndOverhaulConfig.dragonSeekSeconds() * 20 && data.lastSeen(key) != null) {
                ChunkPos seen = new ChunkPos(data.lastSeen(key));
                end.getChunkSource().addRegionTicket(SEEK, seen, 2, seen);
                f.missingTicks = 0;
            }
        }
    }

    /**
     * A wild nest's dragon: the recorded one, a dragon of this nest near it (adopted), or, when {@code spawn} is set or
     * none was ever recorded, a new one over the nest (its nest laid first). Null if the domain is not active, or if
     * there is none and not spawning.
     */
    public static ClusterDragon ensureWild(ServerLevel end, io.github.rowena151.endoverhaul.lattice.Domain w, boolean spawn) {
        DragonData data = DragonData.get(end.getServer());
        if (DomainRegistry.get(end.getServer()).touch(w, end.getGameTime()).state() != DomainState.ACTIVE) return null;
        ClusterDragon d = find(end, w.key());
        if (d != null) return d;
        int e = EndLattice.get(end.getServer()).settings().endScale();
        int x = w.centerX() * e, z = w.centerZ() * e;
        List<ClusterDragon> near = end.getEntitiesOfClass(ClusterDragon.class,
                new AABB(x, end.getMinBuildHeight(), z, x, end.getMaxBuildHeight(), z).inflate(192, 0, 192),
                o -> !o.isRemoved() && o.domainKey() == w.key());
        if (!near.isEmpty()) {
            data.setDragon(w.key(), near.get(0).getUUID());
            return near.get(0);
        }
        if (!spawn && data.dragon(w.key()) != null) return null;
        // its nest's Brood Heart is gone: no other comes (home.BigHomes)
        if (!spawn && io.github.rowena151.endoverhaul.home.Homes.get(end).ragwingEnded(w.key())) return null;
        if (!landReady(end, x, z, spawn)) return null; // its sky is planned over land not loaded yet: next second
        BlockPos nest = WildNest.lay(end, x, z);
        if (nest == null) {
            EndOverhaul.LOGGER.warn("Wild nest {} has no ground at {} {} (void); no dragon", w, x, z);
            return null;
        }
        io.github.rowena151.endoverhaul.home.BigHomes.ragwing(end, w.key(), nest);
        d = ModDragon.CLUSTER_DRAGON.get().create(end);
        if (d == null) return null;
        d.setCell(w.cell());
        d.setWild(w.wild());
        d.setFightOrigin(nest);
        d.arrive(end.getNearestPlayer(x, nest.getY(), z, -1, false));
        end.addFreshEntity(d);
        data.setDragon(w.key(), d.getUUID());
        EndOverhaul.LOGGER.info("Wild dragon {} flies in over its nest at {} {} {}", w, x, nest.getY(), z);
        return d;
    }

    /**
     * Chunks round the perch an occupied arena keeps loaded: vanilla's 9, or enough to hold every pillar's crystal (they
     * scatter up to {@code pillarRingMax} out), so the dragon heals from them and a resummon can count them.
     */
    public static int ticketRadius() {
        return Math.max(9, Math.min(32, (EndOverhaulConfig.pillarRingMax() + 8) / 16 + 2));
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
        return find(end, cell.key());
    }

    /** The living dragon of domain {@code key} (a cluster's own or a wild one) if it is loaded, or null. */
    public static ClusterDragon find(ServerLevel end, long key) {
        UUID id = DragonData.get(end.getServer()).dragon(key);
        if (id == null) return null;
        Entity found = end.getEntity(id);
        return found instanceof ClusterDragon d && !d.isRemoved() ? d : null;
    }

    /** Whether this dragon is its cluster's recorded dragon in a domain that still has one. */
    static boolean isCurrent(ServerLevel end, ClusterDragon dragon) {
        UUID id = DragonData.get(end.getServer()).dragon(dragon.domainKey());
        if (id == null) return DomainRegistry.get(end.getServer()).touch(dragon.domainKey(), end.getGameTime()).state() == DomainState.ACTIVE;
        return id.equals(dragon.getUUID());
    }

    /** A dragon discarded by a command or as a duplicate: if it was the recorded one, the cluster may raise another. */
    static void onDiscarded(ServerLevel end, ClusterDragon dragon) {
        DragonData data = DragonData.get(end.getServer());
        if (dragon.getUUID().equals(data.dragon(dragon.domainKey()))) data.setDragon(dragon.domainKey(), null);
    }

    /**
     * The cluster's dragon: the recorded one, any dragon of this cell near its perch (adopted), or, when {@code spawn}
     * is set or no dragon was ever recorded, a new one high in the sky over the perch, once the land round it has loaded. Null if the domain is not active, or if there is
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
                x -> !x.isRemoved() && x.cell().equals(c.cell()) && !x.isWild());
        if (!near.isEmpty()) {
            data.setDragon(c.cell(), near.get(0).getUUID());
            return near.get(0);
        }
        if (!spawn && data.dragon(c.cell()) != null) return null;
        if (!landReady(end, perch[0], perch[1], spawn)) return null; // its sky is planned over land not loaded yet: next second
        return spawn(end, c, perch);
    }

    /**
     * Whether the land a new dragon circles over is loaded, all of it: its height over towers and hills is read from it.
     * With {@code load} it is loaded now.
     */
    private static boolean landReady(ServerLevel end, int x, int z, boolean load) {
        int r = ClusterDragon.arrivalReach();
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++)
            for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++)
                if (load) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                else if (end.getChunkSource().getChunkNow(cx, cz) == null) return false; // hasChunk is true of one still being made too
        return true;
    }

    private static ClusterDragon spawn(ServerLevel end, Cluster c, int[] perch) {
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, perch[0], perch[1]);
        // The dragon lies on the socket in its nest's hollow, never on a Heart standing on it.
        BlockPos floor = EyrieRewards.floor(end, perch[0], perch[1]);
        if (end.getBlockState(floor.above()).is(Blocks.BEDROCK)) y = EyrieRewards.pedestal(end, floor).getY();
        if (y <= end.getMinBuildHeight() + 10) {
            EndOverhaul.LOGGER.warn("Cluster {} has no perch at {} {} (void); no dragon", c.cell(), perch[0], perch[1]);
            return null;
        }
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(end);
        if (d == null) return null;
        d.setCell(c.cell());
        d.setFightOrigin(new BlockPos(perch[0], y, perch[1]));
        d.arrive(end.getNearestPlayer(perch[0], y, perch[1], -1, false));
        end.addFreshEntity(d);
        DragonData.get(end.getServer()).setDragon(c.cell(), d.getUUID());
        EndOverhaul.LOGGER.info("Dragon of cluster {} flies in over its perch at {} {} {}", c.cell(), perch[0], y, perch[1]);
        return d;
    }

    /** The dragon died: the domain is slain, the bar goes, and every Eyrie link of the cluster snaps its chains. */
    static void onKilled(ServerLevel end, ClusterDragon dragon) {
        MinecraftServer server = end.getServer();
        if (dragon.wild() != 0) {
            onWildKilled(end, dragon);
            return;
        }
        CellPos cell = dragon.cell();
        if (!dragon.getUUID().equals(DragonData.get(server).dragon(cell))) {
            EndOverhaul.LOGGER.info("A stray dragon of cluster {} died; the cluster's fight is unchanged", cell);
            return;
        }
        boolean firstKill = !DragonData.get(server).killedBefore(cell);
        long age = end.getGameTime() - DomainRegistry.get(server).touch(cell, end.getGameTime()).stateSince();
        DragonData.get(server).markKilled(cell);
        DragonData.get(server).setKiller(cell, dragon.slayer());
        DomainRegistry.get(server).setState(cell, DomainState.SLAIN, end.getGameTime());
        BlockPos origin = dragon.getFightOrigin();
        BlockPos floor = EyrieRewards.floor(end, origin.getX(), origin.getZ());
        EyrieRewards.drop(end, floor, firstKill, age, true, dragon.rewardFighters());
        // No exit portal opens (Rowen, 2026-12-16): the Eyrie's arrival portal is the way home, and the nest is not a portal.
        Fight f = FIGHTS.get(cell.key());
        if (f != null) {
            f.bar.removeAllPlayers();
            f.bar.setVisible(false);
        }
        EndOverhaul.LOGGER.info("Dragon of cluster {} slain; lighting its Eyrie links", cell);
        lightAllLinks(server, EndLattice.get(server).cluster(cell));
    }

    /**
     * A wild dragon died: its domain is slain (its life fades from now, over {@code life.fadeDays}) and its lesser
     * drops lie on its nest. No links snap and no Heart drops: it was never the portal's dragon.
     */
    private static void onWildKilled(ServerLevel end, ClusterDragon dragon) {
        MinecraftServer server = end.getServer();
        long key = dragon.domainKey();
        if (!dragon.getUUID().equals(DragonData.get(server).dragon(key))) {
            EndOverhaul.LOGGER.info("A stray wild dragon of {} died; nothing changes", key);
            return;
        }
        DragonData.get(server).markKilled(key);
        DragonData.get(server).setKiller(key, dragon.slayer());
        DomainRegistry.get(server).setState(key, DomainState.SLAIN, end.getGameTime());
        var w = EndLattice.get(server).cluster(dragon.cell()).domain(dragon.wild());
        if (w != null) DomainRegistry.get(server).noteWild(w); // so a dragon can find its way back (wildDragons.returns)
        io.github.rowena151.endoverhaul.young.YoungDragons.onParentDied(end, key, dragon.position()); // docs/20: its young scatter, their domains fade
        BlockPos o = dragon.getFightOrigin();
        EyrieRewards.dropWild(end, io.github.rowena151.endoverhaul.skylayer.SkyGround.heightmapPos(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o), dragon.rewardFighters());
        EndOverhaul.LOGGER.info("Wild dragon {}/wild{} slain", dragon.cell(), dragon.wild());
    }

    /**
     * Slain wild domains recover while their nest's Brood Heart is whole (docs/04, wildDragons.returns): {@code wildDragons.returnDays} after its kill, with no
     * player within {@code wildDragons.wakeDistance} of its nest, a wild domain lives again. Its life comes back full
     * from now, its posts hold and are replanted, its coral and creatures recover as in any living domain, and a new
     * wild dragon rises over the nest the next time a player comes near (as the first one did). A First colony that
     * moved in stays as neighbours. Returns how many domains came back.
     */
    public static int tickReturns(ServerLevel end) {
        if (!EndOverhaulConfig.wildReturns()) return 0;
        MinecraftServer server = end.getServer();
        DomainRegistry domains = DomainRegistry.get(server);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        long now = end.getGameTime();
        int back = 0;
        for (var ref : domains.wilds().entrySet()) {
            DomainRegistry.Entry entry = domains.peek(ref.getKey());
            if (entry == null || entry.state() == DomainState.ACTIVE) continue;
            long waited = io.github.rowena151.endoverhaul.home.Homes.get(end).ragwingWaited(ref.getKey(), entry.stateSince(), now);
            if (waited < 0) continue; // its Brood Heart is gone
            var w = l.cluster(CellPos.fromKey(ref.getValue().cell())).domain(ref.getValue().wild());
            if (w == null || w.key() != ref.getKey()) continue;
            boolean watched = false;
            double wake = EndOverhaulConfig.wildWakeDistance();
            for (ServerPlayer p : end.players())
                if (!p.isSpectator() && Math.hypot(p.getX() - w.centerX() * e, p.getZ() - w.centerZ() * e) <= wake) watched = true;
            if (!io.github.rowena151.endoverhaul.lattice.DomainLife.wildReturnDue(true, waited, EndOverhaulConfig.wildReturnTicks(), watched)) continue;
            returnWild(end, w);
            back++;
        }
        return back;
    }

    /** A new wild dragon takes slain wild domain {@code w}'s nest: the domain is ACTIVE from now (fresh life, no seeding). */
    public static void returnWild(ServerLevel end, io.github.rowena151.endoverhaul.lattice.Domain w) {
        MinecraftServer server = end.getServer();
        DomainRegistry.get(server).setState(w, DomainState.ACTIVE, end.getGameTime());
        // the old dragon is gone for good: the nest raises a new one when a player next comes near
        DragonData.get(server).setDragon(w.key(), null);
        EndOverhaul.LOGGER.info("A new wild dragon returns to the nest of {}; its domain lives again", w);
    }

    /**
     * The resummon (docs/05): a slain cluster whose perch carries a Dragon Heart on its pedestal and at least
     * {@code resummonCrystals} End Crystals on its pillar tops is reborn. The crystals placed are consumed and every
     * pillar is crowned afresh; the domain is active again (its creatures recover, its posts hold, its storm returns);
     * its links re-chain unless travelled both ways or taken up; and a new dragon rises. The Heart stays on the
     * pedestal. Returns whether it happened. Only call it with the perch's chunk loaded.
     */
    public static boolean tryResummon(ServerLevel end, Cluster c) {
        MinecraftServer server = end.getServer();
        DomainRegistry domains = DomainRegistry.get(server);
        if (domains.touch(c.cell(), end.getGameTime()).state() == DomainState.ACTIVE) return false;
        int e = EndLattice.get(server).settings().endScale();
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        if (!end.hasChunk(perch[0] >> 4, perch[1] >> 4)) return false;
        BlockPos floor = EyrieRewards.floor(end, perch[0], perch[1]);
        if (!end.getBlockState(floor.above()).is(Blocks.BEDROCK)) return false;
        BlockPos pedestal = EyrieRewards.pedestal(end, floor);
        if (!end.getBlockState(pedestal).is(ModDomain.DRAGON_HEART.get())) return false;
        List<DragonArena.Pillar> pillars = io.github.rowena151.endoverhaul.worldgen.EyriePillars.forFight(end, c, floor);
        List<EndCrystal> placed = new ArrayList<>();
        List<BlockPos> tops = new ArrayList<>();
        int crowned = 0;
        for (DragonArena.Pillar p : pillars) {
            int px = perch[0] + p.dx(), pz = perch[1] + p.dz();
            // A pillar whose entities are not loaded yet can neither be counted nor crowned (it might already be).
            if (!end.hasChunk(px >> 4, pz >> 4) || !end.areEntitiesLoaded(ChunkPos.asLong(px >> 4, pz >> 4))) {
                EndOverhaul.LOGGER.debug("Pillar at {} {} of cluster {} not loaded; skipped", px, pz, c.cell());
                continue;
            }
            BlockPos top = pillarTop(end, px, pz, floor.getY() + p.height());
            if (top == null) continue;
            tops.add(top);
            // Only crystals a player set (vanilla's item hides the base); the fight's own, still standing, never pay.
            List<EndCrystal> here = end.getEntitiesOfClass(EndCrystal.class, new AABB(top.above()).inflate(2.5, 1.0, 2.5),
                    x -> !x.isRemoved() && !x.showsBottom());
            if (!here.isEmpty()) crowned++;
            placed.addAll(here);
        }
        // One crystal on each of that many pillars: four crowded onto one pillar's top are not the price.
        if (crowned < EndOverhaulConfig.resummonCrystals()) return false;

        DomainRegistry.Entry before = domains.touch(c.cell(), end.getGameTime());
        domains.setState(c.cell(), DomainState.ACTIVE, end.getGameTime());
        ClusterDragon d = ensureDragon(end, c, true);
        if (d != null && d.tickCount == 0) d.markReborn(); // only a dragon that rises now, not a stray already flying
        if (d == null) {
            // Nowhere for a dragon to rise: nothing is spent and the domain stays as it was.
            domains.restore(c.cell().key(), before);
            return false;
        }
        for (EndCrystal x : placed) x.discard();
        io.github.rowena151.endoverhaul.domain.BreathStormMist.end(end, floor); // the risen dragon draws its storm back in
        for (BlockPos top : tops) {
            BlockPos at = top.above();
            if (!end.getBlockState(at).isAir() && !end.getBlockState(at).is(Blocks.FIRE)) continue;
            if (!end.getEntitiesOfClass(EndCrystal.class, new AABB(at).inflate(0.5), x -> !x.isRemoved()).isEmpty()) continue; // still crowned
            // no fire under it (Rowen: never red/orange; climbers stand beside it): a crystal needs no seat but the bedrock
            if (end.getBlockState(at).is(Blocks.FIRE)) end.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            EndCrystal crystal = net.minecraft.world.entity.EntityType.END_CRYSTAL.create(end);
            if (crystal == null) continue;
            crystal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
            crystal.setShowBottom(true);
            end.addFreshEntity(crystal);
            end.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 12, 0.3, 0.6, 0.3, 0.05);
        }
        int chained = rechainLinks(server, c);
        // The resummoned domain's posts hold again: every loaded chunk that should have one gets it back.
        int posts = io.github.rowena151.endoverhaul.domain.PostReplant.burst(end, c, pedestal);
        end.playSound(null, pedestal, io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get(), SoundSource.HOSTILE, 8.0F, 1.0F);
        // Any First that colonised the dead domain is closed over (docs/07): each becomes an Aberrant Enderman.
        int aberrant = 0;
        for (var f : end.getEntities(io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(),
                f -> f.isAlive() && c.equals(io.github.rowena151.endoverhaul.domain.Domains.livingClusterAt(end, f.getX(), f.getZ()))))
            if (io.github.rowena151.endoverhaul.aberrant.Aberrant.convert(end, f) != null) aberrant++;
        if (aberrant > 0) EndOverhaul.LOGGER.info("{} First in cluster {} became Aberrant Endermen", aberrant, c.cell());
        EndOverhaul.LOGGER.info("Dragon of cluster {} resummoned ({} crystals on {} pillars, {} links re-chained, {} posts replanted)", c.cell(),
                placed.size(), crowned, chained, posts);
        return true;
    }

    /** The bedrock cap of a pillar whose top should be at {@code y}, looked for a few blocks either side; null if gone. */
    private static BlockPos pillarTop(ServerLevel end, int x, int z, int y) {
        for (int dy = 0; dy <= 2; dy++) {
            for (int s : dy == 0 ? new int[] {y} : new int[] {y + dy, y - dy}) {
                BlockPos p = new BlockPos(x, s, z);
                if (end.getBlockState(p).is(Blocks.BEDROCK)) return p;
            }
        }
        return null;
    }

    /** Re-chains every lattice link of the cluster that the permanence rule allows; the blocks follow one by one. */
    public static int rechainLinks(MinecraftServer server, Cluster c) {
        long seed = server.overworld().getSeed();
        int chained = 0;
        for (Satellite s : c.satellites()) {
            UUID id = RiftLattice.pairId(seed, s);
            boolean changed = RiftRegistry.edit(server, n -> {
                n.ensureLattice(id, RiftLattice.ref(s));
                return n.chain(id);
            });
            if (changed) {
                chained++;
                SNAPS.add(new Snap(id, 1, true));
                SNAPS.add(new Snap(id, 0, true));
            }
        }
        return chained;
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
                SNAPS.add(new Snap(id, 1, false));
                SNAPS.add(new Snap(id, 0, false));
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
        if (pair == null || pair.chained() != s.chain()) return; // a later kill or resummon overtook this one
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
            if (RiftGates.syncChains(out[0], pos, s.pair())) out[0].playSound(null, pos, s.chain() ? io.github.rowena151.endoverhaul.registry.ModSounds.CHAIN_RATTLE.get() : io.github.rowena151.endoverhaul.registry.ModSounds.CHAIN_SNAP.get(),
                    SoundSource.BLOCKS, 2.0F, 0.7F);
        });
    }

    /**
     * A lattice half loading after its link was lit by a kill (or re-chained by a resummon) while it was away shows
     * its pair's state on the next tick.
     */
    private static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        // Between ticks, never inside the event: execute() runs at once on the server thread, while the chunk is still being
        // promoted, and a chain block's neighbour updates then wait for ever on the chunk next door (the server froze when a
        // slain domain's gate loaded: smoke seed 77, Dec 21).
        var server = level.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> syncLoadedGates(level, chunk)));
    }

    /** Drops or shows chains on every lattice half, and wakes every extra half, in a loaded chunk whose block disagrees with its pair (what a chunk load queues). */
    public static void syncLoadedGates(ServerLevel level, LevelChunk chunk) {
        RiftNetwork net = RiftRegistry.network(level.getServer());
        List<BlockPos> stale = new ArrayList<>();
        for (var be : chunk.getBlockEntities().values()) {
            if (!(be instanceof RiftGateBlockEntity gate) || gate.lattice() == null && gate.extra() == null || gate.pair() == null
                    || !be.getBlockState().is(ModRift.RIFT_GATE.get())) continue;
            // A pair never touched yet is chained (or asleep), as generated; only a recorded pair can disagree with its block.
            if (net.pair(gate.pair()).map(p -> !RiftGates.showsChains(be.getBlockState(), p, gate.side())).orElse(false)) stale.add(be.getBlockPos());
        }
        for (BlockPos pos : stale) if (level.isLoaded(pos)) RiftGates.resolve(level, pos);
    }

    /** Runs every queued chain snap now (tests and admin commands). */
    public static void flushSnaps(ServerLevel end) {
        while (!SNAPS.isEmpty()) {
            snapCooldown = 0;
            tickSnaps(end);
        }
    }

    /** Whether {@code e} is a Cluster Dragon or one of its parts. */
    public static boolean isDragon(@javax.annotation.Nullable net.minecraft.world.entity.Entity e) {
        return e instanceof ClusterDragon || e instanceof net.minecraft.world.entity.boss.EnderDragonPart part && part.parentMob instanceof ClusterDragon;
    }
}
