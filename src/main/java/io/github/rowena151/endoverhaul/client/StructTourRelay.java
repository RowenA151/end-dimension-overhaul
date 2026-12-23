package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.EnderRelayPiece;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Dev-only stops for the Ender Relay shrines as they lie on their land: one of each form, on ground no smoke check
 * touches, from afar, at eye height before the way in, from the side and from above. Run with
 * {@code scripts/tour.sh st-relay}.
 */
final class StructTourRelay {
    private StructTourRelay() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var relay = server.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("ender_relay")));
        sink.add("st-relay-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        boolean[] seen = new boolean[EnderRelayPiece.FORMS];
        int got = 0;
        for (int k = 0; k < 24 && got < seen.length; k++) {
            // round the third cluster out, a different way each time
            var c = l.cluster(2, 1);
            BlockPos from = new BlockPos((int) (c.centerX() * e + Math.cos(k) * (700 + k * 60)), 64, (int) (c.centerZ() * e + Math.sin(k) * (700 + k * 60)));
            var f = end.getChunkSource().getGenerator().findNearestMapStructure(end, HolderSet.direct(relay), from, 6, false);
            if (f == null) continue;
            BlockPos at = f.getFirst();
            StructureStart st = end.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(relay.value());
            if (st == null || st.getPieces().isEmpty() || !(st.getPieces().get(0) instanceof EnderRelayPiece p) || seen[p.form()]) continue;
            seen[p.form()] = true;
            got++;
            for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) end.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz, ChunkStatus.FULL, true);
            BlockPos o = p.middle();
            int fx = p.facing().getStepX(), fz = p.facing().getStepZ();
            EndOverhaul.LOGGER.info("TOUR relay form {} at {} facing {}", p.form(), o, p.facing());
            String n = "st-relay-" + p.form();
            view(sink, n + "-far", o, fx * 26 - fz * 14, 12, fz * 26 + fx * 14, 3, 260);
            view(sink, n + "-front", o, fx * 11 - fz * 2, 1.6, fz * 11 + fx * 2, 2, 100);
            view(sink, n + "-side", o, -fz * 12 - fx * 5, 5, fx * 12 - fz * 5, 2, 80);
            view(sink, n + "-above", o, fx * 7 + 1, 15, fz * 7 + 1, 0, 80);
        }
        sink.add("st-relay-done", List.of("effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    private static void view(VisualPassTour.Sink sink, String name, BlockPos o, double dx, double dy, double dz, double look, int wait) {
        sink.add(name, List.of(END + "tp @s " + (o.getX() + 0.5 + dx) + " " + (o.getY() + dy) + " " + (o.getZ() + 0.5 + dz)
                + " facing " + (o.getX() + 0.5) + " " + (o.getY() + look) + " " + (o.getZ() + 0.5)), wait, null);
    }
}
