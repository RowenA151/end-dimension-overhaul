package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.DungeonThemes;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import io.github.rowena151.endoverhaul.structure.WildDungeonStructure;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** The smoke test's free-standing arenas (gallery findings 5 and 6, Dec 21): every theme is near enough, and the nearest ones stand, whole, on their own ground's theme. */
public final class WildDungeonSmoke {
    private WildDungeonSmoke() {}

    private static final int LOOKED_AT = 4;

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** No dungeon is built onto an arrival room, its court or its waystones, and no quarry into a dungeon or a rift outpost (Dec 24): the pieces the game itself starts, round every site within 60,000 blocks where they could meet. */
    public static void apart(ServerLevel end, ClusterLattice l) {
        if (!DungeonConfig.wildEnabled()) return;
        Cluster c0 = l.cluster(0, 0);
        double e = l.settings().endScale();
        var structures = end.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var quarry = structures.getOrThrow(ObsidianQuarryStructure.KEY);
        var wild = structures.getOrThrow(WildDungeonStructure.KEY);
        var placed = end.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, EndOverhaul.id("obsidian_quarry"))).placement();
        int sites = 0, rooms = 0, near = 0, pits = 0;
        for (WildDungeonSites.Site s : WildDungeonSites.near(l, c0.centerX() * e, c0.centerZ() * e, 60_000)) {
            sites++;
            var sat = l.nearestSatellite(s.x() / e, s.z() / e);
            boolean room = sat != null && Math.hypot(sat.x() * e - s.x(), sat.z() * e - s.z()) < FAR;
            boolean pit = ObsidianQuarryStructure.mayStandNear(l, s.x(), s.z(), FAR);
            if (!room && !pit) continue;
            String at = "the dungeon at " + s.x() + ", " + s.z();
            var dungeon = end.getChunk(s.chunkX(), s.chunkZ(), ChunkStatus.STRUCTURE_STARTS).getAllStarts().get(wild);
            require(dungeon != null && dungeon.isValid(), at + " has no start");
            if (room) {
                rooms++;
                for (var other : end.getChunk((int) (sat.x() * e) >> 4, (int) (sat.z() * e) >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values())
                    for (var p : other.getPieces())
                        require(dungeon.getPieces().stream().noneMatch(d -> d.getBoundingBox().intersects(p.getBoundingBox())), at + " is built onto " + p.getClass().getSimpleName() + " " + p.getBoundingBox());
            }
            if (!pit || !(placed instanceof RandomSpreadStructurePlacement spread)) continue;
            near++;
            int chunks = (FAR >> 4) + QuarryConfig.searchChunks() + 1;
            for (int cx = s.chunkX() - chunks; cx <= s.chunkX() + chunks; cx++)
                for (int cz = s.chunkZ() - chunks; cz <= s.chunkZ() + chunks; cz++) {
                    if (!spread.getPotentialStructureChunk(l.seed(), cx, cz).equals(new ChunkPos(cx, cz))) continue;
                    var start = end.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS).getAllStarts().get(quarry);
                    if (start == null || !start.isValid()) continue;
                    pits++;
                    var box = start.getBoundingBox();
                    require(dungeon.getPieces().stream().noneMatch(d -> d.getBoundingBox().intersects(box)), "the quarry at " + box.getCenter() + " cuts " + at);
                    require(!RiftExtraGates.meets(l.seed(), List.of(box)), "the quarry at " + box.getCenter() + " cuts a rift outpost");
                }
        }
        EndOverhaul.LOGGER.info("SMOKE dungeons kept apart: of {}, {} lie by an arrival room and {} where a quarry could be, with {} quarries", sites, rooms, near, pits);
    }

    /** Blocks from a dungeon's site its farthest room may lie, about. */
    private static final int FAR = 144;

    public static void check(ServerLevel end, ClusterLattice l) {
        if (!DungeonConfig.wildEnabled()) return;
        Cluster c0 = l.cluster(0, 0);
        double e = l.settings().endScale(), ox = c0.centerX() * e, oz = c0.centerZ() * e;
        EnumSet<ArenaStyle> seen = EnumSet.noneOf(ArenaStyle.class);
        double furthest = 0;
        int built = 0;
        for (WildDungeonSites.Site s : WildDungeonSites.near(l, ox, oz, 15_000)) {
            if (seen.add(s.style())) furthest = s.distance(ox, oz);
            if (built >= LOOKED_AT || !TrialHallsPiece.in(end, s.chunkX(), s.chunkZ()).isEmpty()) continue; // halls: TrialHallsSmoke
            built++;
            // by its block, in the arena's middle column: a chunk saved half made and read back holds its block entities
            // back until something asks for them by place, so a walk over getBlockEntities() can miss a core that stands
            for (int cx = -2; cx <= 2; cx++)
                for (int cz = -2; cz <= 2; cz++) end.getChunk(s.chunkX() + cx, s.chunkZ() + cz, ChunkStatus.FULL, true);
            TrialCoreBlockEntity core = null;
            BlockPos.MutableBlockPos col = new BlockPos.MutableBlockPos();
            for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight() && core == null; y++)
                if (end.getBlockState(col.set(s.x(), y, s.z())).is(ModDungeons.TRIAL_CORE.get()) && end.getBlockEntity(col.immutable()) instanceof TrialCoreBlockEntity t) core = t;
            String at = s.style() + " at " + s.x() + ", " + s.z();
            require(core != null, "no Trial Core in the free-standing arena " + at + ": its chunk's starts "
                    + end.getChunk(s.chunkX(), s.chunkZ()).getAllStarts().entrySet().stream().map(x -> end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                            .getKey(x.getKey()) + (x.getValue().isValid() ? " " + x.getValue().getBoundingBox() : " invalid")).toList());
            require(core.ground().equals(s.style().ground()), "the arena " + at + " has the ground " + core.ground());
            require(!core.paysKeys(), "the free-standing arena " + at + " pays Threshold Keys");
            require(core.nearestVault(end) != null, "no Trial Vault by the core of " + at);
            for (double u = 0.05; u < 1; u += 0.1) {
                var t = core.pickTheme(end, u);
                require(t != null && DungeonThemes.byId(t.id()).isPresent(), "the arena " + at + " picks no theme");
            }
            // the fight ring is open: its waves stand there
            BlockPos c = core.getBlockPos();
            int r = (int) DungeonConfig.spawnRadiusMax(), open = 0, all = 0;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > r || d < 3) continue;
                    all++;
                    if (DungeonGameTests.floorAt(end, c.below(), dx, dz) != Integer.MIN_VALUE) open++;
                }
            require(open >= all * 0.8, "only " + open + " of " + all + " columns of the fight ring are open in " + at);
            EndOverhaul.LOGGER.info("SMOKE wild dungeon {} ({} blocks out, own ground {}): ring {} of {} open", at, (int) s.distance(ox, oz), s.home(), open, all);
        }
        require(seen.size() == ArenaStyle.values().length, "within 15000 blocks of the spawn Eyrie only " + seen + " stand");
        EndOverhaul.LOGGER.info("SMOKE every arena look within {} blocks of the spawn Eyrie", (int) furthest);
    }
}
