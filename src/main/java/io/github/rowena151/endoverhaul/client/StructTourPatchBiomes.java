package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the Obsidian Wastes and the Duskcap Forest (V1-I): a patch of each deep in a living main domain,
 * seen alive, then the same spots quiet after the domain is abandoned (its life drops to 0; random ticks are sped up
 * a moment so the caps go dim). Run with {@code scripts/tour.sh v1i}.
 */
final class StructTourPatchBiomes {
    private StructTourPatchBiomes() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var c0 = l.cluster(0, 0);
        double sx = c0.centerX() * e, sz = c0.centerZ() * e;
        // Alive spots: in a main domain where the seeded life is high (the dragon there lives in a fresh world).
        java.util.function.BiPredicate<Integer, Integer> alive = (x, z) -> {
            Domain d = EndBiomes.domainNear(l, x, z);
            return !d.isWild() && EndBiomes.potential(l, x, z) > 0.6;
        };
        int[] obs = PatchSearch.nearest(l, sx, sz, EndZones.Zone.OBSIDIAN, 40000, 40, alive);
        int[] mush = PatchSearch.nearest(l, sx, sz, EndZones.Zone.MUSHROOM, 60000, 40, alive);
        sink.add("v1i-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        List<String> quiet = new java.util.ArrayList<>(), back = new java.util.ArrayList<>();
        if (obs != null) {
            var d = EndBiomes.domainNear(l, obs[0], obs[1]);
            quiet.add("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned");
            back.add("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active");
        }
        if (mush != null) {
            var d = EndBiomes.domainNear(l, mush[0], mush[1]);
            quiet.add("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned");
            back.add("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active");
        }
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR V1-I Obsidian at {}, Duskcap at {}", java.util.Arrays.toString(obs), java.util.Arrays.toString(mush));
        if (obs != null) edge(sink, end, l, obs, EndZones.Zone.OBSIDIAN, "obsidian");
        if (mush != null) edge(sink, end, l, mush, EndZones.Zone.MUSHROOM, "duskcap");
        if (obs != null) obsidian(sink, end, obs, "alive");
        if (mush != null) mushroom(sink, end, mush, "alive");
        // Random ticks only run near a player who is not a spectator: stand on the Duskcap island a moment.
        quiet.add("gamerule randomTickSpeed 4096");
        quiet.add("gamemode creative @s");
        if (mush != null) quiet.add(END + "tp @s " + mush[0] + " " + (ground(end, mush[0], mush[1]) + 1) + " " + mush[1]);
        sink.add("v1i-quieting", quiet, 160, null);
        sink.add("v1i-quieted", List.of("gamerule randomTickSpeed 3", "gamemode spectator @s"), 20, null);
        if (obs != null) obsidian(sink, end, obs, "quiet");
        if (mush != null) mushroom(sink, end, mush, "quiet");
        sink.add("v1i-restore", back, 10, null);
    }

    /**
     * A patch's edge onto the End Wastes (w4 audit B1): the nearest column within 400 blocks of {@code at} where the zone
     * turns from the patch to End Wastes over 8 blocks with island ground on both sides, looked at from the side and from above.
     */
    private static void edge(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int[] at, EndZones.Zone zone, String name) {
        List<int[]> found = new java.util.ArrayList<>();
        int[][] dirs = {{8, 0}, {-8, 0}, {0, 8}, {0, -8}};
        for (int dx = -400; dx <= 400; dx += 8)
            for (int dz = -400; dz <= 400; dz += 8) {
                int x = at[0] + dx, z = at[1] + dz;
                if (EndBiomes.zone(l, x, z) != EndZones.Zone.WASTES) continue;
                for (int[] d : dirs)
                    if (EndBiomes.zone(l, x + d[0], z + d[1]) == zone) {
                        found.add(new int[] {x, z, d[0], d[1], dx * dx + dz * dz});
                        break;
                    }
            }
        found.sort(java.util.Comparator.comparingInt(f -> f[4]));
        int tries = 0;
        for (int[] f : found) {
            int x = f[0], z = f[1];
            double ux = -f[2] / 8.0, uz = -f[3] / 8.0; // from the patch out to the Wastes
            boolean land = true;
            for (int k = -12; k <= 12; k += 4)
                land &= io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x + (int) (ux * k), z + (int) (uz * k)) > 20;
            if (!land) continue;
            if (++tries > 16) break;
            int y = islandTop(end, x, z), yin = islandTop(end, x - (int) (ux * 12), z - (int) (uz * 12)), yout = islandTop(end, x + (int) (ux * 12), z + (int) (uz * 12));
            int min = 20;
            if (y < min || yin < min || yout < min || Math.abs(yin - yout) > 12) continue;
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR V1-I {} edge onto the Wastes at {} {} {} (patch toward {}, {})", name, x, y, z, -ux, -uz);
            String p = "v1i-edge-" + name + "-";
            // across the edge from the side (patch on one hand, Wastes on the other), then from above
            sink.add(p + "side", List.of(tp(x - uz * 34.5, y + 12, z + ux * 34.5, x, y - 2, z)), 200, null);
            sink.add(p + "high", List.of(tp(x - uz * 8.5, y + 44, z + ux * 8.5, x, y, z)), 120, null);
            return;
        }
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR V1-I no {} edge onto Wastes land found near {}", name, java.util.Arrays.toString(at));
    }

    private static void obsidian(VisualPassTour.Sink sink, ServerLevel end, int[] at, String look) {
        int x = at[0], z = at[1];
        int y = ground(end, x, z);
        String p = "v1i-obsidian-" + look + "-";
        if (look.equals("alive")) sink.add(p + "arrive", List.of(END + "tp @s " + x + " " + (y + 60) + " " + z), 300, null);
        // the thing worth looking at: the tallest obsidian near the spot
        BlockPos best = tallest(end, x, z, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN);
        int fx = best == null ? x : best.getX(), fy = best == null ? y : best.getY(), fz = best == null ? z : best.getZ();
        sink.add(p + "wide", List.of(tp(fx - 22.5, fy + 9, fz - 22.5, fx, fy - 2, fz)), 140, null);
        sink.add(p + "close", List.of(tp(fx - 7.5, fy + 1.5, fz - 6.5, fx, fy - 1, fz)), 100, null);
        sink.add(p + "high", List.of(tp(fx - 50.5, fy + 40, fz + 0.5, fx, fy - 5, fz)), 120, null);
    }

    private static void mushroom(VisualPassTour.Sink sink, ServerLevel end, int[] at, String look) {
        int x = at[0], z = at[1];
        int y = ground(end, x, z);
        String p = "v1i-mushroom-" + look + "-";
        if (look.equals("alive")) sink.add(p + "arrive", List.of(END + "tp @s " + x + " " + (y + 60) + " " + z), 300, null);
        BlockPos stem = tallest(end, x, z, ModPatchBiomes.DUSKCAP_STEM.get());
        int fx = stem == null ? x : stem.getX(), fy = stem == null ? y + 10 : stem.getY(), fz = stem == null ? z : stem.getZ();
        int base = fy;
        while (base > end.getMinBuildHeight() && end.getBlockState(new BlockPos(fx, base - 1, fz)).is(ModPatchBiomes.DUSKCAP_STEM.get())) base--;
        sink.add(p + "wide", List.of(tp(fx - 26.5, base + 6, fz - 20.5, fx, (base + fy) / 2.0, fz)), 160, null);
        sink.add(p + "under", List.of(tp(fx - 5.5, base + 2.5, fz - 4.5, fx, fy, fz)), 100, null);
        sink.add(p + "ground", List.of(tp(fx + 14.5, base + 2, fz + 9.5, fx, base + 6, fz)), 100, null);
        sink.add(p + "high", List.of(tp(fx - 45.5, fy + 25, fz + 30.5, fx, base, fz)), 120, null);
    }

    /** The top of the floating island at (x, z) (End Stone or a patch's cover, above y 20; not the deep floor), or -1000. */
    private static int islandTop(ServerLevel end, int x, int z) {
        ground(end, x, z);
        for (int y = 160; y > 20; y--) {
            var st = end.getBlockState(new BlockPos(x, y, z));
            if (st.is(Blocks.END_STONE) || st.is(Blocks.MYCELIUM) || st.is(Blocks.OBSIDIAN) || st.is(Blocks.CRYING_OBSIDIAN)) return y;
        }
        return -1000;
    }

    /** The ground's top at (x, z), the chunks round it generated first. */
    private static int ground(ServerLevel end, int x, int z) {
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    /** The highest block of one of {@code blocks} within 40 blocks of (x, z) on the generated chunks, or null. */
    private static BlockPos tallest(ServerLevel end, int x, int z, net.minecraft.world.level.block.Block... blocks) {
        BlockPos best = null;
        for (int bx = x - 40; bx <= x + 40; bx++)
            for (int bz = z - 40; bz <= z + 40; bz++) {
                var ch = end.getChunk(bx >> 4, bz >> 4);
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, Heightmap.Types.WORLD_SURFACE, bx & 15, bz & 15);
                for (int y = top; y > top - 40 && y > end.getMinBuildHeight(); y--) {
                    var st = ch.getBlockState(new BlockPos(bx, y, bz));
                    boolean hit = false;
                    for (var b : blocks) hit |= st.is(b);
                    if (hit) {
                        if (best == null || y > best.getY() || (y == best.getY() && Math.abs(bx - x) + Math.abs(bz - z) < Math.abs(best.getX() - x) + Math.abs(best.getZ() - z)))
                            best = new BlockPos(bx, y, bz);
                        break;
                    }
                }
            }
        return best;
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
