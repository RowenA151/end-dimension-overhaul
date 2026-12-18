package io.github.rowena151.endoverhaul.lattice;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;

/** Access to the lattice for a world seed. One lattice per seed, shared by every thread. */
public final class EndLattice {
    private static final ConcurrentHashMap<Long, ClusterLattice> BY_SEED = new ConcurrentHashMap<>();

    private EndLattice() {}

    public static ClusterLattice forSeed(long seed) {
        return BY_SEED.computeIfAbsent(seed, s -> new ClusterLattice(s, EndOverhaulConfig.lattice()));
    }

    private static final ConcurrentHashMap<Long, LatticeGates> GATES = new ConcurrentHashMap<>();

    /** The Lattice Gates for a world seed (thread safe; world gen and travel share it). */
    public static LatticeGates gates(long seed) {
        return GATES.computeIfAbsent(seed, s -> new LatticeGates(forSeed(s), EndOverhaulConfig.latticeRegion(),
                EndOverhaulConfig.latticeClearance(), EndOverhaulConfig.latticeJitter(), 29_000_000));
    }

    private static final ConcurrentHashMap<Long, FirstWellSites> WELLS = new ConcurrentHashMap<>();

    /** The First's wells for a world seed (thread safe; world gen, biome rules and the Wayfinder share it). */
    public static FirstWellSites wells(long seed) {
        return WELLS.computeIfAbsent(seed, s -> new FirstWellSites(forSeed(s), gates(s), EndOverhaulConfig.wellRegion(), EndOverhaulConfig.wellMargin(),
                EndOverhaulConfig.wellChance(), EndOverhaulConfig.villageClearance(), EndOverhaulConfig.wellGateClearance(), 29_000_000));
    }

    public static ClusterLattice get(MinecraftServer server) {
        return forSeed(server.getWorldData().worldGenOptions().seed());
    }

    /**
     * The running server's lattice, for world-gen code that is not handed a seed (density functions, the biome
     * source). One volatile reference, so a worker thread reads "running or not" and "which lattice" in one go: under
     * C2ME, chunk tasks can still be running on its workers while the server stops, and a separate flag and seed could
     * be read half before and half after {@link #clearActiveSeed}.
     */
    private static volatile ClusterLattice active;

    public static void setActiveSeed(long seed) {
        active = forSeed(seed);
    }

    public static void clearActiveSeed() {
        active = null;
    }

    /** The running server's lattice; throws when no server is running. Prefer {@link #activeOrNull} on world-gen threads. */
    public static ClusterLattice active() {
        ClusterLattice l = active;
        if (l == null) throw new IllegalStateException("No server running; the lattice seed is unknown");
        return l;
    }

    /** The running server's lattice, or null when none is running: one read, safe on any thread. */
    public static ClusterLattice activeOrNull() {
        return active;
    }

    public static boolean hasActive() {
        return active != null;
    }
}
