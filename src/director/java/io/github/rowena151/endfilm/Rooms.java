package io.github.rowena151.endfilm;

import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Where the rooms of a dungeon are, for stage.py ask: {@code halls <look>} and {@code pieces <x> <z>}. */
final class Rooms {
    private Rooms() {}

    private static final int REACH = 40_000, MOST = 3;

    /** The nearest trial dungeons of one look ({@code wayfarer}, {@code chain_forge} ...) with halls, room by room; or the nearest open arena if none has any. */
    static String halls(MinecraftServer server, ServerLevel end, String look) {
        ArenaStyle style = ArenaStyle.valueOf(look.toUpperCase(Locale.ROOT));
        ClusterLattice lat = EndLattice.get(server);
        Cluster c = lat.cluster(0, 0);
        double e = lat.settings().endScale();
        StringBuilder out = new StringBuilder();
        int found = 0;
        String open = "";
        for (var site : WildDungeonSites.near(lat, c.centerX() * e, c.centerZ() * e, REACH)) {
            if (site.style() != style) continue;
            List<TrialHallsPiece> rooms = TrialHallsPiece.in(end, site.chunkX(), site.chunkZ());
            if (rooms.isEmpty()) {
                if (open.isEmpty() && end.getChunk(site.chunkX(), site.chunkZ(), ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream().anyMatch(StructureStart::isValid)) open = "open arena at x " + site.x() + " z " + site.z() + "\n";
                continue;
            }
            out.append("dungeon at x ").append(site.x()).append(" z ").append(site.z()).append(", court ").append(at(rooms.get(0).court())).append('\n');
            for (TrialHallsPiece p : rooms) {
                out.append("  ").append(p.chamber() == null ? p.kind().name().toLowerCase(Locale.ROOT) : "CHAMBER " + p.chamber().name().toLowerCase(Locale.ROOT));
                out.append(": middle ").append(at(floor(p.inside()))).append(size(p.inside())).append(", in by ").append(at(p.doorway()));
                if (p.core() != null) out.append(", core ").append(at(p.core())).append(", vault ").append(at(p.vault()));
                if (p.lesserVault() != null) out.append(", cracked vault ").append(at(p.lesserVault()));
                out.append('\n');
            }
            if (++found == MOST) break;
        }
        return out.append(open).toString();
    }

    /** Every piece of the structures that reach into the chunk of (x, z). */
    static String pieces(ServerLevel end, int x, int z) {
        var chunk = end.getChunk(x >> 4, z >> 4, ChunkStatus.STRUCTURE_REFERENCES);
        return chunk.getAllReferences().entrySet().stream().flatMap(r -> LongStream.of(r.getValue().toLongArray()).mapToObj(l -> {
            StructureStart start = end.structureManager().getStartForStructure(SectionPos.of(new net.minecraft.world.level.ChunkPos(l), 0), r.getKey(), end.getChunk(net.minecraft.world.level.ChunkPos.getX(l), net.minecraft.world.level.ChunkPos.getZ(l), ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) return "";
            return end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(r.getKey()) + "\n"
                    + start.getPieces().stream().map(p -> "  " + p.getClass().getSimpleName() + ": middle " + at(floor(p.getBoundingBox())) + size(p.getBoundingBox()) + "\n").collect(Collectors.joining());
        })).collect(Collectors.joining());
    }

    private static BlockPos floor(BoundingBox b) {
        return new BlockPos(b.getCenter().getX(), b.minY(), b.getCenter().getZ());
    }

    private static String size(BoundingBox b) {
        return ", " + b.getXSpan() + " by " + b.getZSpan() + ", " + b.getYSpan() + " high";
    }

    private static String at(BlockPos p) {
        return "[" + p.getX() + ", " + p.getY() + ", " + p.getZ() + "]";
    }
}
