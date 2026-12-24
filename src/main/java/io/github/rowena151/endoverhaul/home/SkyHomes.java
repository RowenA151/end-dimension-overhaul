package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.dragon.RagwingNest;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.WyrmNests;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where Veilwings and Elder Wyrms live. The sky is cut into stretches ({@code homes.veilwingStretch} blocks across), each
 * one Veilwing's (now and then a pair's), with a nest on one of its islands. The Elder Wyrm of the sky lives in the Elder
 * Perch of the nearest Roost, the one of an old domain in a large chorus tree there. The server lays nests and hearts as
 * their land loads, never world gen.
 */
public final class SkyHomes {
    private SkyHomes() {}

    /** Islands of a stretch, best first, by the world's seed and the stretch; found once per server run. */
    private static final Map<String, List<int[]>> ISLANDS = new ConcurrentHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.END && l.getGameTime() % 20 == 0) tick(l);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> ISLANDS.clear());
    }

    private static void tick(ServerLevel end) {
        int size = HomesConfig.veilwingStretch();
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator() || p.getY() < SkyConfig.biomeBottom() - 64) continue;
            int i = Mth.floor(p.getX() / size), j = Mth.floor(p.getZ() / size);
            for (int a = i - 1; a <= i + 1; a++) for (int b = j - 1; b <= j + 1; b++) if (known(end, a, b)) layVeilwing(end, a, b);
            layPerch(end, p.getX(), p.getZ());
        }
    }

    // ---- Veilwings ----

    /** The home of the Veilwing whose stretch of sky holds (x, z). */
    public static Homes.Home veilwing(ServerLevel level, double x, double z) {
        int size = HomesConfig.veilwingStretch();
        return veilwing(level, Mth.floor(x / size), Mth.floor(z / size));
    }

    private static Homes.Home veilwing(ServerLevel level, int i, int j) {
        // the same stretch is always one dragon's or always a pair's
        double u = SkyLayout.unit(SkyLayout.hash(level.getSeed(), i, j, 0x5E11));
        return Homes.get(level).of("veilwing/" + i + "/" + j, HomeKind.VEILWING, u < SkyLifeConfig.coupleChance() ? 2 : 1);
    }

    /** Whether the stretch of sky round (x, z) turned out to have no island a nest can lie on: no Veilwing lives there. */
    public static boolean bare(ServerLevel end, double x, double z) {
        int size = HomesConfig.veilwingStretch(), i = Mth.floor(x / size), j = Mth.floor(z / size);
        if (!known(end, i, j)) return true; // not yet: it comes at a later try
        Homes.Home h = Homes.get(end).peek("veilwing/" + i + "/" + j);
        return (h == null || h.nest == null) && (h == null ? 0 : h.pick) >= islands(end, i, j).size();
    }

    private static String key(ServerLevel end, int i, int j) {
        return end.getSeed() + "/" + i + "/" + j;
    }

    /** Whether the islands of stretch (i, j) are found; if not, they are looked for beside the server's tick (25 ms, and a player who crosses into new sky needs three). */
    private static boolean known(ServerLevel end, int i, int j) {
        if (ISLANDS.containsKey(key(end, i, j))) return true;
        Util.backgroundExecutor().execute(() -> islands(end, i, j));
        return false;
    }

    /** The islands of stretch (i, j) wide enough for a nest, {x, top, z, radius}, in the order they are tried. */
    public static List<int[]> islands(ServerLevel end, int i, int j) {
        return ISLANDS.computeIfAbsent(key(end, i, j), k -> {
            int size = HomesConfig.veilwingStretch();
            List<int[]> all = SkyLayout.landmarks(EndLattice.get(end.getServer()), SkyConfig.layout(), (i + 0.5) * size, (j + 0.5) * size, (int) (size * 0.71));
            // the Elder Perch and the main crag it stands on are the Elder Wyrm's, and a Halo's middle is open air
            all.removeIf(s -> s[3] < HomesConfig.veilwingIsland() || s[3] >= MAIN || Mth.floor(s[0] / (double) size) != i || Mth.floor(s[2] / (double) size) != j);
            all.removeIf(s -> brood(end, s)); // the Wyrms' eggs lie there
            all.sort(Comparator.comparingLong(s -> SkyLayout.hash(end.getSeed(), s[0], s[2], 0x9E57)));
            return all;
        });
    }

    /** The least radius {@link SkyLayout#landmarks} gives a Roost's main crag (a Halo's is larger yet). */
    private static final int MAIN = 20;

    /** Whether island {@code s} is a brood rock of the Wyrm Cradle. */
    public static boolean brood(ServerLevel end, int[] s) {
        SkyLayout.Params p = SkyConfig.layout();
        SkyLayout.Rock r = SkyLayout.cradleRock(EndLattice.get(end.getServer()), p, Math.floorDiv(s[0], p.cradleCell()), Math.floorDiv(s[2], p.cradleCell()));
        return r != null && r.x() == s[0] && r.z() == s[2];
    }

    /**
     * Where the nest of the home {@code key} (a Veilwing's) lies, or the top of the island it will be laid on once that land
     * loads; null for no such place, or none known yet (its islands are being looked for).
     */
    @Nullable
    public static BlockPos whereabouts(ServerLevel end, String key) {
        String[] k = key.split("/");
        if (k.length != 3 || !k[0].equals("veilwing")) return null;
        Homes.Home h = Homes.get(end).peek(key);
        if (h != null && h.nest != null) return h.nest;
        int i = Integer.parseInt(k[1]), j = Integer.parseInt(k[2]), pick = h == null ? 0 : h.pick;
        if (!known(end, i, j)) return null;
        List<int[]> islands = islands(end, i, j);
        if (pick >= islands.size()) return null;
        int[] s = islands.get(pick);
        return new BlockPos(s[0], s[1], s[2]);
    }

    /** Lays the nest of stretch (i, j) once its island's land is loaded. Returns it where it lies or was just laid. */
    @Nullable
    public static BlockPos layVeilwing(ServerLevel end, int i, int j) {
        Homes homes = Homes.get(end);
        Homes.Home h = homes.peek("veilwing/" + i + "/" + j);
        if (h != null && h.nest != null) return h.nest;
        List<int[]> islands = islands(end, i, j);
        int pick = h == null ? 0 : h.pick;
        if (pick >= islands.size()) return null;
        int[] s = islands.get(pick);
        int radius = HomesConfig.veilwingNest();
        if (!loaded(end, s[0], s[2], radius + RagwingNest.SPREAD)) return null;
        h = veilwing(end, i, j);
        IntBinaryOperator ground = (x, z) -> {
            int top = end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            while (top > SkyConfig.groundCeiling() && chorus(end.getBlockState(new BlockPos(x, top, z)))) top--;
            return WildNest.under(end, x, top, z);
        };
        int y = ground.applyAsInt(s[0], s[2]);
        if (!level(ground, s[0], y, s[2], s[1])) {
            h.pick++; // broken ground: the next island, when that one loads
            homes.setDirty();
            return null;
        }
        long seed = SkyLayout.hash(end.getSeed(), s[0], s[2], 0x7E11);
        RagwingNest.Plan plan = RagwingNest.plan(seed, radius, HomesConfig.veilwingBones(), 2);
        BlockPos nest = new BlockPos(s[0], y, s[2]);
        trample(end, nest, radius, ground);
        WildNest.lay(end, nest, plan, ground, true);
        BlockPos heart = BigHomes.heartIn(end, nest, plan.way(), radius, ground);
        homes.laid(h, nest, BigHomes.place(end, heart, HomeKind.VEILWING));
        return nest;
    }

    private static boolean chorus(BlockState s) {
        return s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER);
    }

    /** What grew where the dragon now lies is trodden down: chorus, and the branches that hung over from beside it. */
    private static void trample(ServerLevel end, BlockPos nest, int radius, IntBinaryOperator ground) {
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                int x = nest.getX() + dx, z = nest.getZ() + dz, floor = ground.applyAsInt(x, z);
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int y = end.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y >= floor; y--) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (chorus(end.getBlockState(at))) end.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
    }

    /** Whether the ground under the nest's middle is all there, near {@code top}, and flat enough for a dragon to lie on. */
    private static boolean level(IntBinaryOperator ground, int x, int y, int z, int top) {
        if (Math.abs(y - top) > 12) return false;
        for (int dx = -3; dx <= 3; dx += 3)
            for (int dz = -3; dz <= 3; dz += 3) if (Math.abs(ground.applyAsInt(x + dx, z + dz) - y) > 2) return false;
        return true;
    }

    /** Whether that land is all there. (hasChunk is also true of a chunk still being made, and reading that one waits for it.) */
    private static boolean loaded(ServerLevel end, int x, int z, int r) {
        for (int cx = x - r >> 4; cx <= x + r >> 4; cx++)
            for (int cz = z - r >> 4; cz <= z + r >> 4; cz++) if (end.getChunkSource().getChunkNow(cx, cz) == null) return false;
        return true;
    }

    // ---- Elder Wyrms ----

    /** The Roost nearest (x, z) with an Elder Perch; its Elder Wyrm is the one met in the sky round here. Null if the nearest cluster has none. */
    @Nullable
    private static Cluster roost(ServerLevel end, double x, double z) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        return l.nearestCluster(x / e, z / e);
    }

    /** The home of the Elder Wyrm of the sky round (x, z). */
    public static Homes.Home elderAbove(ServerLevel end, double x, double z) {
        return Homes.get(end).of("elder_perch/" + roost(end, x, z).cell().key(), HomeKind.ELDER_WYRM, 1);
    }

    /** The Elder Wyrm of the sky round {@code at} comes there, from wherever it is; null if none lives, or it is a player's or lent. */
    @Nullable
    public static ElderWyrm answer(ServerLevel end, Vec3 at) {
        Homes.Home h = elderAbove(end, at.x, at.z);
        if (Homes.get(end).out(end, h, 0) instanceof ElderWyrm w) {
            if (w.level() != end || w.isTame() || w.isVehicle()) return null;
            w.teleportTo(at.x, at.y, at.z);
            return w;
        }
        for (int up = 0; up <= 16; up += 4) { // over the rim, if it has no room in the bowl
            Vec3 there = at.add(0, up, 0);
            for (ElderWyrm w : BigHomes.bring(end, h, ModElderWyrms.ELDER_WYRM.get(), i -> there)) return w;
        }
        return null;
    }

    /** Lays the heart in the nearest Elder Perch's bowl once it is loaded; returns where it lies. */
    @Nullable
    public static BlockPos layPerch(ServerLevel end, double x, double z) {
        Cluster c = roost(end, x, z);
        Homes homes = Homes.get(end);
        Homes.Home h = homes.peek("elder_perch/" + c.cell().key());
        if (h != null && h.nest != null) return h.heart;
        SkyLayout.Roost r = SkyLayout.roost(EndLattice.get(end.getServer()), SkyConfig.layout(), c);
        if (r.crags().isEmpty() || r.nest() == null) return null;
        BlockPos nest = new BlockPos(r.nest()[0], r.nest()[1] + 1, r.nest()[2]);
        if (!loaded(end, nest.getX(), nest.getZ(), 4)) return null;
        BlockPos heart = null;
        double turn = SkyLayout.unit(SkyLayout.hash(end.getSeed(), nest.getX(), nest.getZ(), 0xE1D)) * Math.PI * 2;
        for (int k = 0; k < 16 && heart == null; k++) {
            double a = turn + k * 2.4, d = 2.6 + (k % 3) * 0.5;
            BlockPos at = nest.offset((int) Math.round(Math.cos(a) * d), 0, (int) Math.round(Math.sin(a) * d));
            if (BigHomes.room(end, at)) heart = at;
        }
        if (heart == null) heart = nest;
        homes.laid(elderAbove(end, x, z), nest, BigHomes.place(end, heart, HomeKind.ELDER_WYRM));
        return heart;
    }

    /**
     * The home of domain {@code d}'s Elder Wyrm. Its nest is in the crown of a large chorus tree, found the first time one
     * stands near {@code near}; until then it has none.
     */
    public static Homes.Home elderBelow(ServerLevel level, Domain d, BlockPos near) {
        Homes homes = Homes.get(level);
        Homes.Home h = homes.of("elder_tree/" + d.key(), HomeKind.ELDER_WYRM, 1);
        if (h.nest != null) return h;
        BlockPos top = WyrmNests.crownNear(level, near, HomesConfig.elderTreeRange(), HomesConfig.elderTreeRange());
        if (top == null || !WyrmNests.oldLivingDomain(level, top) || !d.equals(io.github.rowena151.endoverhaul.domain.Domains.livingAt(level, top.getX(), top.getZ()))) return h;
        BlockPos spot = WyrmNests.nestSpot(level, top);
        if (spot != null) homes.laid(h, spot, BigHomes.place(level, spot, HomeKind.ELDER_WYRM));
        return h;
    }

    // ---- called home ----

    /** Brings {@code h}'s living owners that are not about into the air by its heart at {@code at}. */
    static void callHome(ServerLevel level, Homes.Home h, BlockPos at) {
        boolean veil = h.kind == HomeKind.VEILWING;
        java.util.function.IntFunction<Vec3> spots = i -> {
            double w = veil ? 7 : 4, up = veil ? 5 : 3;
            for (int k = 0; k < 24; k++) {
                double a = level.random.nextDouble() * Math.PI * 2, d = (veil ? 30 : 12) + level.random.nextDouble() * 12;
                Vec3 p = new Vec3(at.getX() + 0.5 + Math.cos(a) * d, at.getY() + 8 + level.random.nextInt(12), at.getZ() + 0.5 + Math.sin(a) * d);
                if (p.y + up >= level.getMaxBuildHeight() || !loaded(level, Mth.floor(p.x), Mth.floor(p.z), (int) w)) continue;
                if (!veil && !ElderWyrm.breathHolds(level, p)) continue;
                if (SkySpawner.clear(level, new AABB(p.x - w, p.y - up, p.z - w, p.x + w, p.y + up, p.z + w))) return p;
            }
            return null;
        };
        if (veil) BigHomes.bring(level, h, ModSkyLife.SKY_DRAGON.get(), spots);
        else BigHomes.bring(level, h, ModElderWyrms.ELDER_WYRM.get(), spots);
    }
}
