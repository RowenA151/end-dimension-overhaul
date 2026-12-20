package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryPiece;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure;
import io.github.rowena151.endoverhaul.structure.QuarryLayout;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the First's quarries (w4 ticket C): the nearest quarry to the spawn Eyrie, from high over the rim,
 * from the top of the haul stair, and from the floor at the vault. Run with {@code scripts/tour.sh quarry}.
 */
final class StructTourQuarry {
    private StructTourQuarry() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);
        BlockPos from = new BlockPos(spawn.centerX() * e, 64, spawn.centerZ() * e);
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ObsidianQuarryStructure.KEY);
        var hits = LocateStructures.nearest(end, holder, from, 1, 12000);
        if (hits.isEmpty()) return;
        var chunk = end.getChunk(hits.get(0).pos().getX() >> 4, hits.get(0).pos().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
        var start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
        if (start == null || !start.isValid() || !(start.getPieces().get(0) instanceof ObsidianQuarryPiece piece)) return;
        var box = piece.getBoundingBox();
        for (int cx = (box.minX() >> 4) - 2; cx <= (box.maxX() >> 4) + 2; cx++)
            for (int cz = (box.minZ() >> 4) - 2; cz <= (box.maxZ() >> 4) + 2; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos m = piece.origin();
        QuarryLayout plan = piece.layout();
        int[] o = QuarryLayout.DIRS[plan.dir];
        int r = plan.radius;
        EndOverhaul.LOGGER.info("TOUR quarry at {} (stair toward {},{}; {} terraces)", m, o[0], o[1], plan.tiers);
        int floor = m.getY() - plan.maxDepth;
        sink.add("quarry-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        // high over the rim, behind the stair, looking down across the pit to the vault's face
        sink.add("quarry-high", List.of(END + "tp @s " + (m.getX() + o[0] * (r + 12) + o[1] * 6 + 0.5) + " " + (m.getY() + 16) + " " + (m.getZ() + o[1] * (r + 12) - o[0] * 6 + 0.5)
                + " facing " + (m.getX() - o[0] * 3) + " " + floor + " " + (m.getZ() - o[1] * 3)), 300, null);
        // across the pit from the far side, the stair and lift frame in view
        sink.add("quarry-across", List.of(END + "tp @s " + (m.getX() - o[0] * (r + 4) - o[1] * 5 + 0.5) + " " + (m.getY() + 6) + " " + (m.getZ() - o[1] * (r + 4) + o[0] * 5 + 0.5)
                + " facing " + (m.getX() + o[0] * 4) + " " + (floor + 2) + " " + (m.getZ() + o[1] * 4)), 120, null);
        var post = plan.liftPost();
        int px = m.getX() + post.x(), pz = m.getZ() + post.z();
        int py = end.getMaxBuildHeight() - 1;
        while (py > end.getMinBuildHeight() && end.getBlockState(new BlockPos(px, py, pz)).isAir()) py--;
        EndOverhaul.LOGGER.info("TOUR quarry lift post at {} {} {}: {}", px, py, pz, end.getBlockState(new BlockPos(px, py, pz)));
        int sx = Integer.signum(post.x()), sz = Integer.signum(post.z());
        // the lift frame from beside the stair's top: the standing post, its arm and chains over the pit
        sink.add("quarry-lift", List.of(END + "tp @s " + (px + sx * 6 + o[0] * 7 + 0.5) + " " + (py + 3) + " " + (pz + sz * 6 + o[1] * 7 + 0.5)
                + " facing " + (px - sx * 2) + " " + (py - 3) + " " + (pz - sz * 2)), 80, null);
        BlockPos v = piece.vaultPos();
        sink.add("quarry-vault", List.of(END + "tp @s " + (v.getX() + o[0] * 5 + 0.5) + " " + (v.getY() + 2.2) + " " + (v.getZ() + o[1] * 5 + 0.5)
                + " facing " + v.getX() + " " + v.getY() + " " + v.getZ()), 100, null);
        sink.add("quarry-done", List.of("effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }
}
