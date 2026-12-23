package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the thin biomes' finds and threats (docs/11, w3-biomes): in each changed biome a wayfarer's urn
 * (a natural one when one is near, else one set down by the feature) with its biome's new mob standing by it, still
 * (NoAI) so the shot holds. Run with {@code scripts/tour.sh bl}.
 */
final class BiomeLifeTour {
    private BiomeLifeTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    private record Added(String name, List<String> commands, int waitTicks, Runnable action) {}

    /** Works out the stops on the server thread (chunk reads from the render thread are not reliable), then hands them on. */
    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        List<Added> out = new java.util.ArrayList<>();
        server.submit(() -> { build(server, (n, c, w, a) -> out.add(new Added(n, c, w, a))); }).join();
        for (Added a : out) sink.add(a.name(), a.commands(), a.waitTicks(), a.action());
    }

    private static void build(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        sink.add("bl-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "difficulty normal", "gamerule doMobSpawning false",
                "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        Object[][] biomes = {{"ribbons", EndZones.Zone.RIBBON, 0, "endoverhaul:peeled"}, {"first_margin", EndZones.Zone.MARGIN, 30, "endoverhaul:aberrant_enderman"},
                {"crystal_shelf", EndZones.Zone.SHELF, 30, "endoverhaul:shellless_shulker"}, {"void_kelp_forest", EndZones.Zone.DEEP, 30, "endoverhaul:tear_cube"},
                {"duskcap_forest", EndZones.Zone.MUSHROOM, 30, null}};
        for (Object[] b : biomes) {
            String name = (String) b[0];
            int[] at = spot(end, l, (EndZones.Zone) b[1], name, (Integer) b[2]);
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR bl {} at {}", name, at == null ? "none" : at[0] + "," + at[1]);
            if (at == null) continue;
            BlockPos urn = name.equals("crystal_shelf") ? null : urn(end, at, name);
            ground(end, at[0], at[1]); // chunks read from this thread are not held: load them again before reading
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR bl {} spot ws {} mb {} urn {}", name, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, at[0], at[1]),
                    io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at[0], at[1]), urn);
            int x = urn == null ? at[0] : urn.getX(), z = urn == null ? at[1] : urn.getZ();
            int y = urn == null ? io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : urn.getY();
            List<String> cmds = new java.util.ArrayList<>();
            if (b[3] != null) {
                ground(end, x, z);
                BlockPos m = stand(end, x, z, y);
                cmds.add(END + "summon " + b[3] + " " + (m.getX() + 0.5) + " " + m.getY() + " " + (m.getZ() + 0.5) + " {NoAI:1b,PersistenceRequired:1b}");
            }
            cmds.add(tp(x - 5.5, y + 3, z - 4.5, x + 0.5, y, z + 0.5));
            sink.add("bl-" + name + "-close", cmds, 200, null);
            sink.add("bl-" + name + "-wide", List.of(tp(x - 24.5, y + 12, z - 20.5, x, y, z)), 120, null);
        }
        // Seam Crawlers under a dim Duskcap: the crawler in the shade, seen from beside the stalk.
        var c0 = l.cluster(0, 0);
        int es = l.settings().endScale();
        int[] mush = PatchSearch.nearest(l, c0.centerX() * es, c0.centerZ() * es, EndZones.Zone.MUSHROOM, 24000, 20);
        BlockPos shade = mush == null ? null : shade(end, mush);
        if (shade != null) {
            // A forest under a living dragon glows and keeps crawlers off: abandon its domain a moment so the caps go dim (as the v1i stops do).
            var d = EndBiomes.domainNear(l, mush[0], mush[1]);
            String cell = d.cell().i() + " " + d.cell().j();
            sink.add("bl-duskcap-dimming", List.of("endoverhaul domain set " + cell + " abandoned", "gamerule randomTickSpeed 4096", "gamemode creative @s",
                    END + "tp @s " + shade.getX() + " " + shade.getY() + " " + shade.getZ()), 200, null);
            sink.add("bl-duskcap-crawler", List.of("gamerule randomTickSpeed 3", "gamemode spectator @s",
                    END + "summon endoverhaul:seam_crawler " + (shade.getX() + 2.5) + " " + shade.getY() + " " + (shade.getZ() + 1.5) + " {NoAI:1b,PersistenceRequired:1b}",
                    tp(shade.getX() - 5.5, shade.getY() + 2, shade.getZ() - 4.5, shade.getX() + 2, shade.getY() + 0.5, shade.getZ() + 1)), 200, null);
            sink.add("bl-duskcap-restore", List.of("endoverhaul domain set " + cell + " active"), 10, null);
        }
        // A Tear Cube on an alive Breath Fen's pool.
        int[] fen = io.github.rowena151.endoverhaul.gametest.FenSmoke.spot(l, 80000, true);
        BlockPos pool = fen == null ? null : pool(end, fen);
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR bl fen {} pool {}", fen == null ? "none" : fen[0] + "," + fen[1], pool);
        if (pool != null) {
            sink.add("bl-fen-cube", List.of(END + "summon endoverhaul:tear_cube " + (pool.getX() + 0.5) + " " + (pool.getY() + 1) + " " + (pool.getZ() + 0.5)
                    + " {NoAI:1b,PersistenceRequired:1b,Size:1}", tp(pool.getX() - 6.5, pool.getY() + 3, pool.getZ() - 5.5, pool.getX(), pool.getY() + 1, pool.getZ())), 200, null);
        }
        sink.add("bl-done", List.of("gamerule doMobSpawning true"), 10, null);
    }

    private static int[] spot(ServerLevel end, ClusterLattice l, EndZones.Zone zone, String biome, int minIsland) {
        var c0 = l.cluster(0, 0);
        int es = l.settings().endScale();
        int[] p = PatchSearch.nearest(l, c0.centerX() * es, c0.centerZ() * es, zone, 120000, minIsland);
        if (p == null) return null;
        ground(end, p[0], p[1]);
        // the zone maths can sit over open sea where the terrain cut the island: take the nearest real End Stone top in the biome
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (int x = p[0] - 32; x <= p[0] + 32; x += 2)
            for (int z = p[1] - 32; z <= p[1] + 32; z += 2) {
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
                if (y < 40 || !end.getBlockState(new BlockPos(x, y - 1, z)).is(net.minecraft.world.level.block.Blocks.END_STONE)) continue;
                if (!end.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.location().getPath().equals(biome)).orElse(false)) continue;
                double d = Math.hypot(x - p[0], z - p[1]);
                if (d < bd) {
                    bd = d;
                    best = new int[] {x, z};
                }
            }
        return best;
    }

    /** A natural urn within the 11x11 chunks round {@code at}, else one set down near it; null if none would stand. */
    private static BlockPos urn(ServerLevel end, int[] at, String biome) {
        for (int cx = -5; cx <= 5; cx++)
            for (int cz = -5; cz <= 5; cz++)
                for (var be : end.getChunk((at[0] >> 4) + cx, (at[1] >> 4) + cz).getBlockEntities().values())
                    if (be instanceof net.minecraft.world.level.block.entity.DecoratedPotBlockEntity pot && pot.getLootTable() != null
                            && pot.getLootTable().location().getPath().startsWith("pots/wayfarer_") && level(end, be.getBlockPos().getX(), be.getBlockPos().getZ())) {
                        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR bl natural urn in {} at {}", biome, be.getBlockPos());
                        return be.getBlockPos();
                    }
        var r = net.minecraft.util.RandomSource.create(5);
        ground(end, at[0], at[1]);
        for (int dx = -32; dx <= 32; dx += 2)
            for (int dz = -32; dz <= 32; dz += 2) {
                int x = at[0] + dx, z = at[1] + dz;
                if (!level(end, x, z)) continue;
                BlockPos p = WayfarerUrnFeature.placeAt(end, x, z, Heightmap.Types.WORLD_SURFACE, r, "endoverhaul:" + biome);
                if (p != null) return p;
            }
        return null;
    }

    /** Whether the ground three blocks round (x, z) is level, so what lies beside an urn has room. */
    private static boolean level(ServerLevel end, int x, int z) {
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x + 3, z + 3);
        for (int[] o : new int[][] {{-3, -3}, {-3, 3}, {3, -3}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}})
            if (io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x + o[0], z + o[1]) != y) return false;
        return true;
    }

    /** Open ground three or so blocks from the urn for the biome's mob. */
    private static BlockPos stand(ServerLevel end, int x, int z, int y) {
        for (int[] o : new int[][] {{3, 2}, {2, 3}, {-3, 2}, {3, -2}, {4, 0}, {0, 4}}) {
            int h = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + o[0], z + o[1]);
            if (Math.abs(h - y) <= 2) return new BlockPos(x + o[0], h, z + o[1]);
        }
        return new BlockPos(x + 2, y, z + 2);
    }

    /** Open ground at least 8 blocks under a Duskcap cap (lit or not) near {@code at}, with a clear 3x3 floor; null if none. */
    private static BlockPos shade(ServerLevel end, int[] at) {
        for (int bx = at[0] - 40; bx <= at[0] + 40; bx++)
            for (int bz = at[1] - 40; bz <= at[1] + 40; bz++) {
                end.getChunk(bx >> 4, bz >> 4);
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                if (!(end.getBlockState(new BlockPos(bx, top - 1, bz)).getBlock() instanceof DuskcapBlock)) continue;
                int y = top - 2;
                while (y > top - 34 && end.getBlockState(new BlockPos(bx, y, bz)).isAir()) y--;
                var g = end.getBlockState(new BlockPos(bx, y, bz));
                if (top - y < 10 || !(g.is(net.minecraft.world.level.block.Blocks.END_STONE) || g.is(net.minecraft.world.level.block.Blocks.MYCELIUM))) continue;
                return new BlockPos(bx, y + 1, bz);
            }
        return null;
    }

    private static BlockPos pool(ServerLevel end, int[] at) {
        ground(end, at[0], at[1]);
        for (int bx = at[0] - 32; bx <= at[0] + 32; bx++)
            for (int bz = at[1] - 32; bz <= at[1] + 32; bz++) {
                BlockPos p = io.github.rowena151.endoverhaul.pond.TearPondSpawner.poolSurface(end, bx, bz);
                if (p != null && p.getY() > 40 && end.getBiome(p).is(io.github.rowena151.endoverhaul.registry.ModFen.BREATH_FEN)) return p;
            }
        return null;
    }

    private static void ground(ServerLevel end, int x, int z) {
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
