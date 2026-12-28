package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.InvertedShelfFeature;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the big crystals at play distance: an Upfall Chandelier and a patch of Upfall Crystal under the
 * Inverted Shelf, a stand of Shelf Crystal on the Crystal Shelf, and both built by a player in the Overworld by day and by
 * night, with a jump beside them and a fall to them. Run with {@code scripts/tour.sh crystals}.
 */
final class CrystalTour {
    private CrystalTour() {}

    private static final String END = "execute in minecraft:the_end run ", OW = "execute in minecraft:overworld run ";
    private static final int X = 5600, Y = 160, Z = 5600;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        sink.add("crystals-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doDaylightCycle false", "gamemode spectator @s", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int[] hung = chandelier(l);
        if (hung != null) {
            BlockPos tip = lowest(end, hung[0] + 7, hung[1] + 7);
            EndOverhaul.LOGGER.info("TOUR crystals: chandelier {} tip {}", java.util.Arrays.toString(hung), tip);
            if (tip != null) {
                double x = tip.getX() + 0.5, y = tip.getY(), z = tip.getZ() + 0.5;
                sink.add("crystals-upfall-arrive", List.of(END + "tp @s " + x + " " + (y - 6) + " " + (z + 20)), 300, null);
                sink.add("crystals-upfall-far", List.of(tp(x + 22, y + 2, z + 16, x, y + 8, z)), 80, null);
                sink.add("crystals-upfall-near", List.of(tp(x + 7, y + 7, z + 6, x, y + 9, z)), 80, null);
                sink.add("crystals-upfall-under", List.of(tp(x + 6, y - 4, z - 5, x, y + 6, z)), 80, null);
                sink.add("crystals-upfall-close", List.of(tp(x + 2.6, y + 1, z + 3.2, x, y + 2.5, z)), 80, null);
            }
        }
        int[] patch = PatchSearch.nearest(l, 2664, 3095, EndZones.Zone.SHELF, 60000, 40, (x, z) -> tallest(end, x, z).getY() > 40);
        if (patch != null) {
            int x = patch[0], z = patch[1], y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
            BlockPos at = tallest(end, x, z);
            EndOverhaul.LOGGER.info("TOUR crystals: Crystal Shelf {} {} {}, crystal {}", x, y, z, at);
            sink.add("crystals-shelf-arrive", List.of(END + "tp @s " + at.getX() + " " + (at.getY() + 6) + " " + at.getZ()), 300, null);
            sink.add("crystals-shelf-far", List.of(tp(at.getX() + 20.5, at.getY() + 1, at.getZ() + 14.5, at.getX(), at.getY() - 3, at.getZ())), 80, null);
            sink.add("crystals-shelf-near", List.of(tp(at.getX() + 7.5, at.getY() - 5, at.getZ() + 6.5, at.getX(), at.getY() - 4, at.getZ())), 80, null);
        }
        yard(sink);
    }

    /** What a player builds of them, in the Overworld. */
    private static void yard(VisualPassTour.Sink sink) {
        List<String> build = new ArrayList<>(List.of(OW + "fill " + (X - 14) + " " + Y + " " + (Z - 10) + " " + (X + 14) + " " + Y + " " + (Z + 10) + " minecraft:grass_block"));
        String[] kinds = {"upfall_crystal", "shelf_crystal"};
        for (int k = 0; k < 2; k++) {
            int z = Z - 5 + k * 8;
            String b = " endoverhaul:" + kinds[k];
            build.add(set(X - 10, Y + 1, z, b)); // one alone
            for (int y = 1; y <= 2; y++) build.add(set(X - 7, Y + y, z, b));
            for (int y = 1; y <= 5; y++) build.add(set(X - 4, Y + y, z, b));
            for (int y = 1; y <= 3; y++) build.add(set(X - 3, Y + y, z, b)); // two of unlike height side by side
            for (int y = 3; y <= 6; y++) build.add(set(X, Y + y, z, b)); // hanging from a block
            build.add(set(X, Y + 7, z, " minecraft:end_stone"));
            for (int dx = 3; dx <= 6; dx++) for (int dz = -1; dz <= 1; dz++) build.add(set(X + dx, Y + 1, z + dz, b)); // a floor
            for (int dx = 4; dx <= 5; dx++) for (int dz = -1; dz <= 0; dz++) for (int y = 2; y <= 6 - dx + 4 + dz; y++) build.add(set(X + dx, Y + y, z + dz, b));
        }
        build.add(set(X + 9, Y + 1, Z - 5, " endoverhaul:upfall_cluster[facing=up]"));
        build.add(set(X + 11, Y + 1, Z - 5, " endoverhaul:upfall_cluster[facing=up,ripe=true]"));
        build.add(set(X + 9, Y + 1, Z + 3, " endoverhaul:shelf_crystal_cluster"));
        build.add(set(X + 11, Y + 1, Z + 3, " endoverhaul:drift_crystal"));
        sink.add("crystals-yard-arrive", List.of("weather clear", "time set 3000", OW + "tp @s " + X + " " + (Y + 4) + " " + (Z + 16) + " 180 10"), 140, null);
        sink.add("crystals-yard-build", build, 60, null);
        sink.add("crystals-yard-upfall", List.of(OW + "tp @s " + (X - 1.5) + " " + (Y + 1.6) + " " + (Z + 1.5) + " 180 2"), 80, null);
        sink.add("crystals-yard-upfall-close", List.of(OW + "tp @s " + (X - 2.5) + " " + (Y + 1.6) + " " + (Z - 1.5) + " 170 -5"), 60, null);
        sink.add("crystals-yard-shelf", List.of(OW + "tp @s " + (X - 1.5) + " " + (Y + 1.6) + " " + (Z + 9.5) + " 180 2"), 80, null);
        sink.add("crystals-yard-night", List.of("time set 18000", OW + "tp @s " + (X - 1.5) + " " + (Y + 1.6) + " " + (Z + 1.5) + " 180 2"), 80, null);
        leaps(sink);
        sink.add("crystals-hand", List.of("time set 3000", "gamemode creative @s", OW + "tp @s " + (X - 1.5) + " " + (Y + 1) + " " + (Z + 7.5) + " 0 0",
                "item replace entity @s hotbar.0 with endoverhaul:upfall_crystal", "item replace entity @s hotbar.1 with endoverhaul:shelf_crystal", "item replace entity @s hotbar.2 with endoverhaul:upfall_cluster",
                "item replace entity @s hotbar.3 with endoverhaul:upfall_shard", "item replace entity @s hotbar.4 with endoverhaul:gravity_crystal"), 60,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    /** A survival player on real keys: a jump on plain ground and one by the crystals, then a fall of 40 blocks to them. A TOUR CRYSTALS line each. */
    private static void leaps(VisualPassTour.Sink sink) {
        double by = X - 7.8, far = X + 40.5, z = Z - 3.5;
        sink.add("crystals-leap-ground", List.of("gamemode survival @s", "effect clear @s", "time set 3000", OW + "fill " + (X + 38) + " " + Y + " " + (Z - 6) + " " + (X + 43) + " " + Y + " " + (Z - 1) + " minecraft:grass_block",
                OW + "tp @s " + far + " " + (Y + 1) + " " + z + " 90 0"), 40, null);
        sink.add("crystals-leap-plain", List.of(), 30, watch("a jump on plain ground", true));
        sink.add("crystals-leap-light-go", List.of(OW + "tp @s " + by + " " + (Y + 1) + " " + z + " 180 0"), 40, null);
        sink.add("crystals-leap-light", List.of(), 60, watch("a jump by two crystals", true));
        sink.add("crystals-leap-fall", List.of(OW + "tp @s " + by + " " + (Y + 41) + " " + z + " 180 40"), 160, watch("a fall of 40 blocks to them", false));
        sink.add("crystals-leap-end", List.of(), 2, watch("", false));
    }

    private static String watched = "";
    private static double from, top, fastest;
    private static int ticks;
    private static boolean leap, listening;

    private static Runnable watch(String what, boolean jump) {
        return () -> Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (!watched.isEmpty())
                EndOverhaul.LOGGER.info("TOUR CRYSTALS {}: {} blocks up, fastest {} down, health {}, on the ground {}", watched,
                        String.format("%.2f", top - from), String.format("%.2f", -fastest), mc.player.getHealth(), mc.player.onGround());
            watched = what;
            leap = jump;
            from = top = mc.player.getY();
            fastest = ticks = 0;
            if (listening) return;
            listening = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> {
                if (mc.player == null || watched.isEmpty()) return;
                mc.options.keyJump.setDown(leap && ++ticks < 4);
                top = Math.max(top, mc.player.getY());
                fastest = Math.min(fastest, mc.player.getDeltaMovement().y);
            });
        });
    }

    private static String set(int x, int y, int z, String block) {
        return OW + "setblock " + x + " " + y + " " + z + block;
    }

    /** The chandelier nearest the smoke seed's best shelf. */
    private static int[] chandelier(ClusterLattice l) {
        int cell = InvertedShelfConfig.chandelierCell(), i0 = Math.floorDiv(2664, cell), j0 = Math.floorDiv(3095, cell);
        for (int r = 0; r < 40; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    int[] p = InvertedShelfFeature.chandelierChunk(l, i0 + i, j0 + j);
                    if (p != null) return p;
                }
        return null;
    }

    private static BlockPos lowest(ServerLevel end, int x, int z) {
        for (int y = end.getMinBuildHeight(); y < 100; y++) if (end.getBlockState(new BlockPos(x, y, z)).is(ModGravity.UPFALL_CRYSTAL.get())) return new BlockPos(x, y, z);
        return null;
    }

    /** The highest point within 24 blocks of (x, z). */
    private static BlockPos tallest(ServerLevel end, int x, int z) {
        BlockPos best = new BlockPos(x, 0, z);
        for (int dx = -24; dx <= 24; dx++)
            for (int dz = -24; dz <= 24; dz++) {
                end.getChunk((x + dx) >> 4, (z + dz) >> 4);
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz) - 1;
                if (y > best.getY() && end.getBlockState(new BlockPos(x + dx, y, z + dz)).is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL.get())) best = new BlockPos(x + dx, y, z + dz);
            }
        return best;
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
