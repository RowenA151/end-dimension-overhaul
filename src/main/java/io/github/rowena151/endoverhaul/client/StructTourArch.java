package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops at the three Waymark Arches nearest the origin that carry their lamp: through the span, from the side, at a
 * foot, and over the crown. Run with {@code scripts/tour.sh st-arch}.
 */
final class StructTourArch {
    private StructTourArch() {}

    private static final int MOST = 3;
    private static final List<TallTerrain.Arch> FOUND = new ArrayList<>();
    private static boolean looked;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("st-arch-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "weather clear",
                "gamerule doMobSpawning false", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> gui(false));
        for (int n = 0; n < MOST; n++) {
            int k = n;
            // blocks along the span and across it from its middle, and up from its feet
            sink.add("st-arch-" + k + "-through", List.of(), 400, () -> look(server, k, 6, 32, 10, 0, 0, 8));
            sink.add("st-arch-" + k + "-back", List.of(), 160, () -> look(server, k, -8, -30, 16, 0, 0, 8));
            sink.add("st-arch-" + k + "-foot", List.of(), 160, () -> look(server, k, 3, 5, 6, 10, 0, 1));
            sink.add("st-arch-" + k + "-crown", List.of(), 160, () -> look(server, k, 7, 9, 34, 0, 0, 20));
        }
        sink.add("st-arch-done", List.of("effect clear @s"), 5, () -> gui(true));
    }

    private static void look(MinecraftServer server, int n, double along, double across, double up, double tAlong, double tAcross, double tUp) {
        server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            if (end == null) return;
            if (!looked) locate(end);
            if (n >= FOUND.size()) return;
            TallTerrain.Arch a = FOUND.get(n);
            double c = Math.cos(a.angle()), s = Math.sin(a.angle());
            double x = a.x() + c * along - s * across, z = a.z() + s * along + c * across, y = a.base() + up;
            double lx = a.x() + c * tAlong - s * tAcross - x, lz = a.z() + s * tAlong + c * tAcross - z, ly = a.base() + tUp - y;
            float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y - 1.62, z, yaw, pitch);
        });
    }

    private static void locate(ServerLevel end) {
        looked = true;
        var l = EndLattice.forSeed(end.getSeed());
        Set<TallTerrain.Arch> all = new LinkedHashSet<>();
        int cell = TerrainShapeConfig.features().cell(), reach = 8000 / cell;
        for (int i = -reach; i <= reach; i++)
            for (int j = -reach; j <= reach; j++)
                if (TallTerrainDensity.cell(l, TerrainShapeConfig.tallTerrain(), i, j, cell) instanceof TallTerrain.Arch a && a.waymark()) all.add(a);
        List<TallTerrain.Arch> near = new ArrayList<>(all);
        near.sort(Comparator.comparingDouble(a -> Math.hypot(a.x(), a.z())));
        for (TallTerrain.Arch a : near) {
            if (FOUND.size() >= MOST) break;
            int x = (int) Math.floor(a.x()), z = (int) Math.floor(a.z());
            boolean lit = false;
            for (int y = (int) a.base(); y <= a.maxY() + 2; y++) lit |= end.getBlockState(new BlockPos(x, y, z)).is(ModTearPond.PALE_FROGLIGHT.get());
            if (!lit) {
                EndOverhaul.LOGGER.info("TOUR arch without a lamp: {}", a);
                continue;
            }
            FOUND.add(a);
            EndOverhaul.LOGGER.info("TOUR arch: {}", a);
        }
        EndOverhaul.LOGGER.info("TOUR arches: {} within 8000 blocks", all.size());
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }
}
