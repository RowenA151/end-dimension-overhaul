package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.ReliquaryConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Drowned Reliquary, the deep layer's dungeon at the landing of about every other Deep Breach: where the First who stayed on a sinking
 * island kept those of them that faded. Its history is in docs/23, its numbers in {@link ReliquaryPlan}, its rooms in
 * {@link ReliquaryBuild}. The core's run takes its theme from the biome under it, {@code dungeon_themes/drowned_reliquary}.
 *
 * <p>All of it is pure from the site, laid out once and kept a while; each chunk writes only its own columns, so it is safe
 * on any world-gen thread and never reads a neighbour.
 */
public final class DrownedReliquary {
    private DrownedReliquary() {}

    private static final ResourceKey<LootTable> URNS = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/drowned_reliquary"));
    public static final ResourceKey<LootTable> VAULTS = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/drowned_reliquary"));
    /** Blocks from a breach's middle its reliquary may reach. */
    public static int reach() {
        return 104 + Math.max(0, UnderConfig.breachShape().slabRMax() - 20);
    }

    private static final ConcurrentHashMap<CaveSites.Site, ReliquaryBuild> BUILDS = new ConcurrentHashMap<>();

    /** Whether the breach at {@code s} has a reliquary at its landing. */
    public static boolean at(CaveSites.Site s) {
        double share = ReliquaryConfig.share();
        return share >= 1 || share > 0 && (io.github.rowena151.endoverhaul.ground.GroundMath.hash(s.seed() ^ 0x5BE0CD19137E2179L, s.x(), 0, s.z()) >>> 11) * 0x1.0p-53 < share;
    }

    /** Forgets what is laid out ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        BUILDS.clear();
    }

    public static ReliquaryPlan plan(CaveSites.Site s) {
        return ReliquaryPlan.of(s, ReliquaryConfig.sink(), ReliquaryConfig.baysMin(), ReliquaryConfig.baysMax(), ReliquaryConfig.hallRadius());
    }

    private static ReliquaryBuild layout(CaveSites.Site s, double potential) {
        ReliquaryBuild b = BUILDS.get(s);
        if (b != null) return b;
        if (BUILDS.size() >= 6) BUILDS.clear();
        b = new ReliquaryBuild(s, plan(s), potential); // worked out outside the map's lock: the same whoever is first
        BUILDS.put(s, b);
        return b;
    }

    /** A block of the plan's frame in the world. */
    public static BlockPos at(ReliquaryPlan p, int u, int y, int v) {
        return new BlockPos(p.wx(u, v), p.floor() + y, p.wz(u, v));
    }

    /** The Trial Core's place: in the well, where its heart was. */
    public static BlockPos core(CaveSites.Site s) {
        ReliquaryPlan p = plan(s);
        return at(p, 0, 1, p.hall());
    }

    /** The Trial Vault's place: in the first niche of all, across the well from the gallery. */
    public static BlockPos vault(CaveSites.Site s) {
        ReliquaryPlan p = plan(s);
        return at(p, 0, 2, p.hall() + p.r() + 3);
    }

    /** The two Cracked Vaults: the last ones' and the carvers'. */
    public static BlockPos[] lesserVaults(CaveSites.Site s) {
        ReliquaryPlan p = plan(s);
        return new BlockPos[] {at(p, p.last() - 5, -1, p.hall()), at(p, 9, 2, p.carvers() + 9)};
    }

    /** How near (x, z) comes to the reliquary of {@code s} with the rock it stands on; 0 or less inside it. */
    public static double outside(CaveSites.Site s, double x, double z) {
        if (!at(s)) return Double.MAX_VALUE;
        ReliquaryPlan p = plan(s);
        int u = p.u((int) Math.floor(x), (int) Math.floor(z)), v = p.v((int) Math.floor(x), (int) Math.floor(z)), h = p.hall();
        double gallery = Math.hypot(Math.max(0, Math.abs(u - 3) - 14), Math.max(0, Math.abs(v - h / 2.0) - h / 2.0));
        double hall = Math.hypot(Math.max(0, Math.abs(u) - p.right()), Math.max(0, Math.abs(v - h) - p.r() - 9));
        return Math.min(gallery, hall);
    }

    /** Whether a reliquary comes within {@code wide} blocks of (x, z) across, and lies less than {@code deep} under y. */
    public static boolean near(ClusterLattice l, int x, int y, int z, double wide, double deep) {
        if (ReliquaryConfig.share() <= 0) return false;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        if (k < 0) return false;
        int cell = sites.kinds().get(k).cell(), far = reach() + (int) Math.ceil(wide);
        for (int i = Math.floorDiv(x - far, cell); i <= Math.floorDiv(x + far, cell); i++)
            for (int j = Math.floorDiv(z - far, cell); j <= Math.floorDiv(z + far, cell); j++) {
                CaveSites.Site s = sites.site(k, i, j);
                if (s == null || s.kind().breach() == null || !at(s) || Math.hypot(s.x() - x, s.z() - z) > far) continue;
                int up = y - plan(s).floor();
                if (up < deep && up > ReliquaryPlan.DOWN && outside(s, x, z) < wide) return true;
            }
        return false;
    }

    /** Circles {x, z, radius} that hold it and its rock, for what must keep off it. */
    public static double[][] circles(CaveSites.Site s) {
        if (!at(s)) return new double[0][];
        ReliquaryPlan p = plan(s);
        int h = p.hall(), m = h / 3;
        return new double[][] {{p.wx(3, m) + 0.5, p.wz(3, m) + 0.5, m + 8}, {p.wx(0, h) + 0.5, p.wz(0, h) + 0.5, p.right() + 1}};
    }

    /** Whether a thing on the landing slab at (x, z), {@code wide} round its middle, would crowd its way in or its walls. */
    static boolean crowds(CaveSites.Site s, int x, int z, double wide) {
        if (!at(s)) return false;
        ReliquaryPlan p = plan(s);
        int u = Math.abs(p.u(x, z)), v = p.v(x, z);
        return v > -wide && u < 7 + wide || v > ReliquaryPlan.BACK - 4 && u < 2.5 + wide;
    }

    /** This chunk's share of every reliquary that reaches into it (x0, z0 its corner), whichever cell its breach lies in. */
    static boolean place(WorldGenLevel level, ClusterLattice l, int x0, int z0) {
        if (ReliquaryConfig.share() <= 0) return false;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        if (k < 0) return false;
        int cell = sites.kinds().get(k).cell();
        boolean any = false;
        for (int i = Math.floorDiv(x0 - reach(), cell); i <= Math.floorDiv(x0 + 15 + reach(), cell); i++)
            for (int j = Math.floorDiv(z0 - reach(), cell); j <= Math.floorDiv(z0 + 15 + reach(), cell); j++) {
                CaveSites.Site s = sites.site(k, i, j);
                if (s == null || s.kind().breach() == null || !at(s) || Math.hypot(s.x() - x0 - 8, s.z() - z0 - 8) > reach() + 12) continue;
                any |= build(level, s, x0, z0, EndBiomes.potential(l, s.x(), s.z()));
            }
        return any;
    }

    private static boolean build(WorldGenLevel level, CaveSites.Site s, int x0, int z0, double potential) {
        ReliquaryPlan p = plan(s);
        int u0 = Math.min(p.u(x0, z0), p.u(x0 + 15, z0 + 15)), v0 = Math.min(p.v(x0, z0), p.v(x0 + 15, z0 + 15));
        if (u0 > p.right() || u0 + 15 < -p.left() || v0 > p.front() || v0 + 15 < ReliquaryPlan.BACK) return false;
        ReliquaryBuild b = layout(s, potential);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int u = u0; u < u0 + 16; u++)
            for (int v = v0; v < v0 + 16; v++)
                for (int y = ReliquaryPlan.DOWN; y <= ReliquaryPlan.UP; y++) {
                    BlockState st = b.get(u, y, v);
                    if (st == null) continue;
                    m.set(p.wx(u, v), p.floor() + y, p.wz(u, v));
                    BlockState there = level.getBlockState(m);
                    if (b.rock(u, y, v) ? !there.isAir() && !there.is(Blocks.END_STONE) && !there.is(Blocks.WATER) : st == there) continue;
                    write(level, m.immutable(), st, s.seed());
                    any = true;
                }
        BlockPos core = core(s);
        if (core.getX() >> 4 == x0 >> 4 && core.getZ() >> 4 == z0 >> 4) {
            DeepBreachFeature.RELIQUARIES.addFirst(core);
            while (DeepBreachFeature.RELIQUARIES.size() > 16) DeepBreachFeature.RELIQUARIES.pollLast();
        }
        return any;
    }

    private static void write(WorldGenLevel level, BlockPos at, BlockState st, long seed) {
        boolean holds = st.hasBlockEntity();
        if (holds) level.getChunk(at).removeBlockEntity(at); // a ProtoChunk keeps stale block entities
        level.setBlock(at, st, Block.UPDATE_CLIENTS);
        if (!holds) return;
        if (st.is(ModEndStone.FIRST_URN.get())) RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ at.asLong()), at, URNS);
        else if (st.is(ModEnchanting.CRACKED_VAULT.get()) && level.getBlockEntity(at) instanceof CrackedVaultBlockEntity v) v.setLoot(VAULTS);
    }
}
