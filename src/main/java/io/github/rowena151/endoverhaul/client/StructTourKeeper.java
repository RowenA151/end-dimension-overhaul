package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.gametest.StrongholdSmoke;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdStructure;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the Threshold Stronghold and the Keeper's dungeon. {@code ENDOVERHAUL_TOUR_ONLY=st-strong}: the
 * nearest stronghold of each kind: its camp from above and on the ground, the stair, the hall and every side room. {@code st-keeper}: the
 * nearest dungeons past the spawn domain: the shaft's mouth on the island, the corridor and spawner alcove, the hall
 * with its Keeper (lit and as it is), the reward room. {@code st-main}: the spawn cluster's main stronghold.
 */
final class StructTourKeeper {
    private StructTourKeeper() {}

    private static final String OW = "execute in minecraft:overworld run ";
    private static final String END = "execute in minecraft:the_end run ";

    /**
     * The nearest stronghold of each kind ({@code st-strong}; {@code st-strong-hold} and so on for one,
     * {@code -PtourJvmArgs=-Dendoverhaul.strongholdsPerKind=2} for more of each): its camp and mouth, the hall, every side room.
     */
    static void strongholdStops(MinecraftServer server, ClusterLattice l, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel ow = server.overworld();
        List<String> base = List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true");
        var structure = ow.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getOrThrow(ThresholdStrongholdStructure.KEY);
        for (var e : StrongholdSmoke.nearest(l, Integer.getInteger("endoverhaul.strongholdsPerKind", 1)).entrySet()) {
            int n = 0;
            for (Satellite s : e.getValue()) {
                String name = "st-strong-" + e.getKey().id() + (n++ == 0 ? "" : "-" + n);
                if (onlys.stream().noneMatch(o -> name.startsWith(o) || o.startsWith(name))) continue;
                var start = ow.getChunk(s.x() >> 4, s.z() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure);
                if (start == null || !(start.getPieces().getFirst() instanceof ThresholdStrongholdPiece main)) continue;
                int ox = s.x() - ThresholdStrongholdPiece.FRAME_X, oy = main.getBoundingBox().minY() + 4, oz = s.z() - ThresholdStrongholdPiece.FRAME_Z;
                BlockPos o = new BlockPos(ox, oy, oz);
                for (int cx = -2; cx <= 2; cx++)
                    for (int cz = -2; cz <= 3; cz++) ow.getChunk(((ox + 11) >> 4) + cx, (oz >> 4) + cz, ChunkStatus.FULL, true);
                EndOverhaul.LOGGER.info("TOUR {}: stronghold origin {}, rooms {}", name, o.toShortString(), main.rooms());
                sink.add(name + "-go", concat(base, look(o, 11.5, 40, -24.5, 11, 14, -6)), 400, null);
                for (var p : start.getPieces()) {
                    if (!(p instanceof io.github.rowena151.endoverhaul.structure.StrongholdCampPiece camp)) continue;
                    // The camp may have moved to dry ground: from its own box.
                    BlockPos c = camp.getBoundingBox().getCenter();
                    ow.getChunk(c.getX() >> 4, c.getZ() >> 4, ChunkStatus.FULL, true);
                    int g = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
                    BlockPos at = new BlockPos(c.getX(), g, c.getZ());
                    sink.add(name + "-camp-high", look(at, 0.5, 13, -15, 0.5, 0, 0), 60, null);
                    sink.add(name + "-camp", look(at, 10.5, 4, -8, 0, 1, 0), 60, null);
                    sink.add(name + "-camp2", look(at, -9.5, 4, 7, 1, 1, 0), 60, null);
                }
                if (main.kind() != io.github.rowena151.endoverhaul.structure.StrongholdKind.SEALED) {
                    ow.getChunk((ox + 11) >> 4, (oz - 6) >> 4, ChunkStatus.FULL, true);
                    int g = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ox + 11, oz - 6);
                    sink.add(name + "-mouth", List.of(OW + "tp @s " + (ox + 11.5) + " " + (g + 3) + " " + (oz - 7.5) + " facing " + (ox + 11.5) + " " + (g - 2) + " " + (oz + 2)), 60, null);
                    sink.add(name + "-stair", look(o, 11.5, 15.6, 2.5, 11.5, 5, 14), 60, null);
                }
                sink.add(name + "-corridor", look(o, 11.5, 2.6, 13.5, 11.5, 2, 21), 60, null);
                sink.add(name + "-library", look(o, 11.5, 2.6, 21.5, 11.5, 2, 30), 60, null);
                sink.add(name + "-library2", look(o, 17.2, 4.4, 29.6, 6, 1, 23), 60, null);
                sink.add(name + "-storeroom", look(o, 11.5, 2.6, 31.5, 11.5, 1.5, 37), 60, null);
                sink.add(name + "-portal", look(o, 11.5, 3.2, 37.5, 12, 1.5, 44), 60, null);
                for (var p : main.rooms()) {
                    double[] v = switch (p.room()) { // from its door's side to the far corner, as drawn: x, y, z, then what is looked at
                        case GUARDROOM -> new double[] {-7.5, 3.6, 17.5, 1, 1, 17};
                        case CISTERN -> new double[] {-2.5, 3.6, 29, -9, 0, 24};
                        case MAP_ROOM -> new double[] {24.8, 3.6, 22.8, 31, 1, 29};
                        case CELLS -> new double[] {22.8, 3, 32.8, 28, 1.2, 39};
                    };
                    sink.add(name + "-" + p.room().name().toLowerCase(java.util.Locale.ROOT).replace("_", ""), look(o, moved(p, v[0], true), v[1], moved(p, v[2], false),
                            moved(p, v[3], true), v[4], moved(p, v[5], false)), 60, null);
                }
                sink.add(name + "-library-dark", concat(List.of("effect clear @s minecraft:night_vision"), look(o, 11.5, 2.6, 21.5, 11.5, 2, 30)), 60, null);
            }
        }
    }

    private static double moved(io.github.rowena151.endoverhaul.structure.StrongholdPlan.Placed p, double v, boolean x) {
        int b = (int) Math.floor(v);
        double f = v - b;
        return x ? p.x(b) + (p.mirrored() ? 1 - f : f) : p.z(b) + (p.turned() ? 1 - f : f);
    }

    /** The command that stands the camera at (x, y, z) from {@code o}, looking at (tx, ty, tz) from it. */
    private static List<String> look(BlockPos o, double x, double y, double z, double tx, double ty, double tz) {
        return List.of(OW + "tp @s " + (o.getX() + x) + " " + (o.getY() + y - 1.62) + " " + (o.getZ() + z) + " facing " + (o.getX() + tx) + " " + (o.getY() + ty) + " " + (o.getZ() + tz));
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    /** {@code st-main}: the main stronghold's portal room (ours, or an overhaul mod's in its place) from its corners, and its Rift Gate chest. */
    static void mainStrongholdStops(MinecraftServer server, Cluster c, VisualPassTour.Sink sink) {
        ServerLevel ow = server.overworld();
        var box = io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, c);
        if (box == null) return;
        for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++)
            for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) ow.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos chest = null, mid = box.getCenter();
        // By chunk: a level gives no block entity off the server thread.
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
            if (ow.getChunk(p).getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity r
                    && io.github.rowena151.endoverhaul.structure.MainStronghold.PORTAL_ROOM_LOOT.equals(r.getLootTable())) chest = p.immutable();
        EndOverhaul.LOGGER.info("TOUR st-main: portal room {}, Rift Gate chest {}", box, chest);
        String at = " facing " + mid.getX() + " " + (box.minY() + 6) + " " + mid.getZ();
        int in = Math.max(2, box.getXSpan() / 3);
        sink.add("st-main-corner", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                OW + "tp @s " + (box.minX() + in) + " " + (box.maxY() - 5) + " " + (box.minZ() + in) + at), 400, null);
        sink.add("st-main-corner2", List.of(OW + "tp @s " + (box.maxX() - in) + " " + (box.maxY() - 5) + " " + (box.maxZ() - in) + at), 60, null);
        if (chest == null) return;
        Direction front = ow.getBlockState(chest).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
        BlockPos eye = chest.relative(front, 5).relative(front.getClockWise(), 2);
        sink.add("st-main-chest", List.of(OW + "tp @s " + (eye.getX() + 0.5) + " " + (chest.getY() + 1) + " " + (eye.getZ() + 0.5)
                + " facing " + chest.getX() + " " + chest.getY() + " " + chest.getZ()), 60, null);
        sink.add("st-main-chest-dark", List.of("effect clear @s minecraft:night_vision"), 60, null);
        var start = io.github.rowena151.endoverhaul.structure.MainStronghold.start(ow, c);
        for (var piece : start.getPieces()) { // Dungeons and Taverns' library, and the chest with the Threshold Key.
            if (!io.github.rowena151.endoverhaul.compat.TavernStrongholds.isLibrary(piece)) continue;
            var lib = piece.getBoundingBox();
            for (int cx = lib.minX() >> 4; cx <= lib.maxX() >> 4; cx++)
                for (int cz = lib.minZ() >> 4; cz <= lib.maxZ() >> 4; cz++) ow.getChunk(cx, cz, ChunkStatus.FULL, true);
            BlockPos key = io.github.rowena151.endoverhaul.compat.TavernStrongholds.keyChest((net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece) piece);
            Direction out = ow.getBlockState(key).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
            BlockPos by = key.relative(out, 3);
            sink.add("st-main-key", List.of("effect give @s minecraft:night_vision infinite 0 true", OW + "tp @s " + (by.getX() + 0.5) + " " + key.getY() + " " + (by.getZ() + 0.5)
                    + " facing " + key.getX() + " " + key.getY() + " " + key.getZ()), 400, null);
            sink.add("st-main-library", List.of(OW + "tp @s " + lib.getCenter().getX() + " " + (key.getY() + 1) + " " + lib.getCenter().getZ()
                    + " facing " + key.getX() + " " + key.getY() + " " + key.getZ()), 60, null);
        }
    }

    /** The nearest dungeons past the spawn domain, {@code prefix}-N-... for each. */
    static void keeperStops(MinecraftServer server, String prefix, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);
        BlockPos from = new BlockPos(spawn.centerX() * e + spawn.domainRadius() * e + EndOverhaulConfig.keeperDungeonDomainDistance(), 64, spawn.centerZ() * e);
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(KeeperDungeonStructure.KEY);
        var hits = LocateStructures.nearest(end, holder, from, prefix.startsWith("st") ? 2 : 1, 24000);
        int n = 0;
        for (var hit : hits) {
            var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
            if (start == null || !start.isValid() || !(start.getPieces().get(0) instanceof KeeperDungeonPiece piece)) continue;
            var box = piece.getBoundingBox();
            for (int cx = (box.minX() >> 4) - 2; cx <= (box.maxX() >> 4) + 2; cx++)
                for (int cz = (box.minZ() >> 4) - 2; cz <= (box.maxZ() >> 4) + 2; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            BlockPos m = piece.mouth(), post = piece.post();
            int ox = box.minX(), oy = post.getY() - 1, oz = box.minZ() + 2;
            String name = prefix + "-" + (++n);
            EndOverhaul.LOGGER.info("TOUR {}: keeper dungeon origin {} {} {}, mouth {}", name, ox, oy, oz, m);
            sink.add(name + "-island", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon",
                    "effect give @s minecraft:night_vision infinite 0 true",
                    END + "tp @s " + (m.getX() + 30.5) + " " + (m.getY() + 22) + " " + (m.getZ() - 30.5) + " facing " + m.getX() + " " + m.getY() + " " + (m.getZ() + 10)), n == 1 ? 300 : 200, null);
            sink.add(name + "-mouth", List.of(END + "tp @s " + (m.getX() + 6.5) + " " + (m.getY() + 4) + " " + (m.getZ() - 6.5) + " facing " + m.getX() + " " + (m.getY() - 1) + " " + m.getZ()), 60, null);
            sink.add(name + "-shaft", List.of(END + "tp @s " + (m.getX() + 0.5) + " " + (m.getY() - 3) + " " + (m.getZ() + 0.5) + " 0 85"), 60, null);
            sink.add(name + "-corridor", List.of(END + "tp @s " + (ox + 11.5) + " " + (oy + 2.2) + " " + (oz + 5.5) + " 0 5"), 60, null);
            sink.add(name + "-alcove", List.of(END + "tp @s " + (ox + 11.5) + " " + (oy + 2.5) + " " + (oz + 9.5) + " facing " + (ox + 15.5) + " " + (oy + 1.5) + " " + (oz + 9.5)), 60, null);
            sink.add(name + "-cell", List.of(END + "tp @s " + (ox + 9.5) + " " + (oy + 2) + " " + (oz + 8.5) + " facing " + (ox + 3) + " " + (oy + 1.8) + " " + (oz + 8.5)), 60, null);
            sink.add(name + "-hall", List.of(END + "tp @s " + (ox + 11.5) + " " + (oy + 4) + " " + (oz + 16.5) + " 0 12"), 80, null);
            sink.add(name + "-hall2", List.of(END + "tp @s " + (ox + 11.5) + " " + (oy + 6) + " " + (oz + 30.2) + " facing " + (ox + 11.5) + " " + (oy + 3) + " " + (oz + 16)), 60, null);
            // Dormant, the Keeper lies sunk in its floor (the first frame of its rising): wake it for the close shot.
            sink.add(name + "-awake", List.of("execute in minecraft:the_end positioned " + (post.getX() + 0.5) + " " + post.getY() + " " + (post.getZ() + 0.5)
                    + " run data merge entity @e[type=endoverhaul:threshold_keeper,limit=1,sort=nearest,distance=..32] {Phase:1}"), 100, null);
            sink.add(name + "-keeper", List.of("execute in minecraft:the_end positioned " + (post.getX() + 0.5) + " " + post.getY() + " " + (post.getZ() + 0.5)
                    + " as @e[type=endoverhaul:threshold_keeper,limit=1,sort=nearest,distance=..32] at @s run tp @p ^ ^2 ^7 facing entity @s eyes"), 80, null);
            sink.add(name + "-hall-dark", List.of("effect clear @s minecraft:night_vision",
                    END + "tp @s " + (ox + 11.5) + " " + (oy + 4) + " " + (oz + 16.5) + " 0 12"), 80, null);
            sink.add(name + "-reward", List.of("effect give @s minecraft:night_vision infinite 0 true",
                    END + "tp @s " + (ox + 11.5) + " " + (oy + 3) + " " + (oz + 32.5) + " 0 20"), 60, null);
            sink.add(name + "-reward-dark", List.of("effect clear @s minecraft:night_vision"), 60, null);
        }
    }
}
