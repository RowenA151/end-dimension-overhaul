package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.CathedralConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.shelf.CathedralSites;
import io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops at the two Crystal Cathedrals nearest the origin: from the door's side, from the stair's, from behind where
 * the wall has burst, inside from the door, on the roof and from above. Run with {@code scripts/tour.sh st-cathedral}.
 */
final class StructTourCathedral {
    private StructTourCathedral() {}

    /** The hall's floor in the middle and the way its door faces. */
    private record Found(BlockPos at, int dx, int dz) {}

    private static final Found[] FOUND = new Found[2];

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("st-cathedral-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "weather clear",
                "gamerule doMobSpawning false", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> gui(false));
        for (int n = 0; n < FOUND.length; n++) {
            int k = n;
            sink.add("st-cathedral-" + k + "-door", List.of(), 400, () -> look(server, k, 27, 9, 8, 0, 11, 0));
            sink.add("st-cathedral-" + k + "-left", List.of(), 160, () -> look(server, k, 6, 12, 25, 0, 9, 0));
            sink.add("st-cathedral-" + k + "-right", List.of(), 160, () -> look(server, k, 6, 12, -25, 0, 9, 0));
            sink.add("st-cathedral-" + k + "-back", List.of(), 160, () -> look(server, k, -24, 14, 8, 0, 9, 0));
            sink.add("st-cathedral-" + k + "-in", List.of(), 160, () -> look(server, k, 5.4, 2.7, 0, -4, 2.6, 1.5));
            sink.add("st-cathedral-" + k + "-seats", List.of(), 160, () -> look(server, k, 1.5, 4.5, 4.2, -4, 1.5, 0));
            sink.add("st-cathedral-" + k + "-roof", List.of(), 160, () -> look(server, k, 9, 17, 9, 0, 11, 0));
            sink.add("st-cathedral-" + k + "-above", List.of(), 160, () -> look(server, k, 1, 48, 0, 0, 8, 0));
        }
        sink.add("st-cathedral-done", List.of("effect clear @s"), 5, () -> gui(true));
    }

    /** Camera and target in blocks out of the door, up from the floor, and to the door's side. */
    private static void look(MinecraftServer server, int n, double out, double up, double side, double tOut, double tUp, double tSide) {
        server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            if (end == null) return;
            if (FOUND[n] == null) locate(end);
            Found f = FOUND[n];
            if (f == null) return;
            double cx = f.at.getX() + 0.5, cz = f.at.getZ() + 0.5;
            double x = cx + f.dx * out - f.dz * side, z = cz + f.dz * out + f.dx * side, y = f.at.getY() + up;
            double lx = cx + f.dx * tOut - f.dz * tSide - x, lz = cz + f.dz * tOut + f.dx * tSide - z, ly = f.at.getY() + tUp - y;
            float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
            // a spectator's eyes sit 1.62 over its feet
            server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y - 1.62, z, yaw, pitch);
        });
    }

    private static void locate(ServerLevel end) {
        var l = EndLattice.forSeed(end.getSeed());
        int reach = 2400 / CathedralConfig.cell();
        List<int[]> sites = new ArrayList<>();
        for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) CathedralSites.site(l, i, j).ifPresent(sites::add);
        sites.sort(Comparator.comparingDouble(s -> Math.hypot(s[0], s[1])));
        int n = 0;
        for (int[] s : sites) {
            if (n == FOUND.length) break;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) end.getChunk((s[0] >> 4) + dx, (s[1] >> 4) + dz);
            for (BlockPos p : BlockPos.betweenClosed(s[0] - 5, end.getMinBuildHeight(), s[1] - 5, s[0] + 5, end.getMaxBuildHeight() - 1, s[1] + 5)) {
                if (!end.getBlockState(p).is(ModEndStone.FIRST_URN.get())
                        || !(end.getBlockEntity(p) instanceof net.minecraft.world.RandomizableContainer c) || !CrystalCathedralFeature.URN_LOOT.equals(c.getLootTable())) continue;
                int ux = Integer.signum(p.getX() - s[0]), uz = Integer.signum(p.getZ() - s[1]);
                FOUND[n++] = new Found(new BlockPos(s[0], p.getY() - 2, s[1]), -ux, -uz);
                EndOverhaul.LOGGER.info("TOUR cathedral at {}, door {} {}", FOUND[n - 1].at.toShortString(), -ux, -uz);
                break;
            }
        }
        EndOverhaul.LOGGER.info("TOUR cathedrals: {} of {} sites looked at", n, sites.size());
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }
}
