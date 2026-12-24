package io.github.rowena151.endfilm;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.skylayer.SkyDressing;
import io.github.rowena151.endoverhaul.skylayer.SkyGreat;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes;
import io.github.rowena151.endoverhaul.skylayer.SkyStairs;
import io.github.rowena151.endoverhaul.skylayer.SkyWays;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.city.CityLiftPiece;
import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.CityTops;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import io.github.rowena151.endoverhaul.command.LocateUndercrofts;
import io.github.rowena151.endoverhaul.config.CathedralConfig;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.DungeonHazards;
import io.github.rowena151.endoverhaul.dungeon.ThemeTable;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlock;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.CathedralSites;
import io.github.rowena151.endoverhaul.structure.CityUndercroft;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/** The dungeons' blocks made ready for a shot, and where their rooms are, for stage.py ask: {@code halls <look>}, {@code undercrofts <x> <z> <cities>}, {@code cities <x> <z> <cities>}, {@code ribbons <x> <z> <r>}, {@code sky <x> <z> <r>} and {@code pieces <x> <z>}. */
final class Rooms {
    private Rooms() {}

    /** Makes a dungeon's block new for {@code by}, so that a shot can be filmed again: a Trial Core at rest, a Trial Vault that owes them its prize, a Cracked Vault they never opened. Server thread. */
    static void ready(ServerLevel level, BlockPos pos, ServerPlayer by) {
        BlockEntity b = level.getBlockEntity(pos);
        if (b instanceof TrialCoreBlockEntity core) {
            core.liveMobs().forEach(Entity::discard);
            CompoundTag tag = core.saveWithoutMetadata(level.registryAccess());
            for (String gone : List.of("phase", "fighters", "cooldowns", "mobs", "arrivals", "lead", "cleared", "nextWaveAt")) tag.remove(gone);
            core.hazards().clear();
            core.loadWithComponents(tag, level.registryAccess());
            level.setBlock(pos, core.getBlockState().setValue(TrialCoreBlock.STATE, TrialCoreBlock.CoreState.IDLE), 3);
        } else if (b instanceof TrialVaultBlockEntity vault) {
            String theme = BlockPos.findClosestMatch(pos, 24, 8, p -> level.getBlockEntity(p) instanceof TrialCoreBlockEntity)
                    .map(p -> (TrialCoreBlockEntity) level.getBlockEntity(p)).map(TrialCoreBlockEntity::theme).orElse("");
            List<UUID> all = Stream.concat(Stream.of(by), level.players().stream()).map(Entity::getUUID).distinct().toList(); // the camera too: who isn't owed sees it shut
            vault.owe(all, theme, false, false, false);
        } else if (b instanceof CrackedVaultBlockEntity cracked) {
            CompoundTag tag = cracked.saveWithoutMetadata(level.registryAccess());
            tag.remove("opened");
            cracked.loadWithComponents(tag, level.registryAccess());
        }
    }

    /** A pushing beam of the core at {@code pos} from {@code from} to {@code to} (feet height, in the world's coordinates), its gust {@code warn} ticks from now. False without a core there. */
    static boolean gust(ServerLevel level, BlockPos pos, Vec3 from, Vec3 to, int warn) {
        if (!(level.getBlockEntity(pos) instanceof TrialCoreBlockEntity core)) return false;
        core.hazards().aim(level, from, to, warn);
        return true;
    }

    /** The one blink trap of the core at {@code pos}, whose trial must be under way, on the floor block's top at {@code at}: whoever stands there is blinked away as by the trial's own. False without a core there. */
    static boolean hole(ServerLevel level, BlockPos pos, BlockPos at) {
        if (!(level.getBlockEntity(pos) instanceof TrialCoreBlockEntity core)) return false;
        core.hazards().lay(level, pos, new ThemeTable.Hazards(1, 0), () -> at);
        return true;
    }

    /** What a right-click by {@code by} on the block at {@code pos} does where the block itself asks for a real player. True if it did it. */
    static boolean opened(ServerLevel level, BlockPos pos, ServerPlayer by) {
        if (!(level.getBlockEntity(pos) instanceof CrackedVaultBlockEntity cracked)) return false;
        cracked.open(level, by, cracked.getBlockState().getValue(CrackedVaultBlock.FACING));
        return true;
    }

    /** One pulse of the Trial Core at {@code pos}, as its waves with that hazard send them. Nothing comes of it at rest or in a trial without hazards. */
    static void heave(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TrialCoreBlockEntity core)
            core.hazards().mark(level, DungeonHazards.Kind.PULSE, Vec3.atBottomCenterOf(pos), DungeonConfig.pulseWarnTicks());
    }

    /** One lift of the Trial Core at {@code core}, on the floor at {@code at}: grit floats up there, then it throws whoever stands on it. As {@link #heave}, only while a trial is on. */
    static void lift(ServerLevel level, BlockPos core, Vec3 at) {
        if (level.getBlockEntity(core) instanceof TrialCoreBlockEntity c) c.hazards().mark(level, DungeonHazards.Kind.LIFT, at, DungeonConfig.liftWarnTicks());
    }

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
            rooms.forEach(p -> room(out, p));
            if (++found == MOST) break;
        }
        return out.append(open).toString();
    }

    /** The undercrofts under the {@code cities} End Cities nearest (x, z), room by room. */
    static String undercrofts(ServerLevel end, int x, int z, int cities) {
        StringBuilder out = new StringBuilder();
        for (CityUndercroft u : LocateUndercrofts.near(end, new BlockPos(x, 64, z), cities)) {
            out.append(u.state().name().toLowerCase(Locale.ROOT)).append(" city, foot of the stair ").append(at(u.foot())).append('\n');
            u.rooms().forEach(p -> room(out, p));
        }
        return out.toString();
    }

    /** The {@code cities} End Cities nearest (x, z): each one's altar and the ladder to it, its gravity lifts (where a rider steps up, the way it carries, where a ship's lets go) and its ships. */
    static String cities(ServerLevel end, int x, int z, int cities) {
        var city = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        StringBuilder out = new StringBuilder();
        for (var hit : LocateStructures.nearest(end, city, new BlockPos(x, 64, z), cities, 10_000)) {
            var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            StructureStart start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), city.value(), chunk);
            if (start == null || !start.isValid()) continue;
            CityState state = null;
            StringBuilder parts = new StringBuilder();
            for (var p : start.getPieces()) {
                if (state == null && p instanceof CityPiece c) state = c.endoverhaul$cityState();
                if (p instanceof CityLiftPiece l)
                    parts.append(l.toShip() ? "  SHIP LIFT " : "  tower lift ").append(at(l.foot())).append(" towards ").append(l.way()).append(l.toShip() ? ", lets go at " + at(l.end()) : "").append('\n');
                else if (p instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t && ((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName().equals("ship"))
                    parts.append("  ship: foot ").append(at(floor(p.getBoundingBox()))).append(size(p.getBoundingBox())).append(", its corner ").append(at(t.templatePosition())).append(", turned ").append(t.placeSettings().getRotation()).append('\n');
            }
            var top = CityTops.find(start.getPieces());
            out.append(state).append(" city, first room ").append(at(floor(start.getPieces().get(0).getBoundingBox()))).append(", altar ").append(top == null ? "none" : at(top.altar())).append(", ").append(start.getPieces().size()).append(" pieces\n").append(parts);
        }
        return out.toString();
    }

    private static void room(StringBuilder out, TrialHallsPiece p) {
        out.append("  ").append(p.chamber() == null ? p.kind().name().toLowerCase(Locale.ROOT) : "CHAMBER " + p.chamber().name().toLowerCase(Locale.ROOT));
        out.append(": middle ").append(at(floor(p.inside()))).append(size(p.inside())).append(", in by ").append(at(p.doorway()));
        if (p.core() != null) out.append(", core ").append(at(p.core())).append(", vault ").append(at(p.vault()));
        if (p.lesserVault() != null) out.append(", cracked vault ").append(at(p.lesserVault()));
        out.append('\n');
    }

    /** The Crystal Cathedrals standing nearest (x, z): the hall's floor in its middle, the way its door faces, its urn and the crown's crystal. */
    static String cathedrals(ServerLevel end, int x, int z) {
        ClusterLattice l = EndLattice.forSeed(end.getSeed());
        int cell = CathedralConfig.cell(), ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell), reach = 6;
        List<int[]> sites = new java.util.ArrayList<>();
        for (int i = ci - reach; i <= ci + reach; i++) for (int j = cj - reach; j <= cj + reach; j++) CathedralSites.site(l, i, j).ifPresent(sites::add);
        sites.sort(java.util.Comparator.comparingDouble(s -> Math.hypot(s[0] - x, s[1] - z)));
        StringBuilder out = new StringBuilder();
        for (int[] s : sites.subList(0, Math.min(MOST, sites.size()))) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) end.getChunk((s[0] >> 4) + dx, (s[1] >> 4) + dz);
            BlockPos urn = null, crown = null;
            for (BlockPos p : BlockPos.betweenClosed(s[0] - 6, end.getMinBuildHeight(), s[1] - 6, s[0] + 6, end.getMaxBuildHeight() - 1, s[1] + 6)) {
                if (end.getBlockState(p).is(ModEndStone.FIRST_URN.get())) urn = p.immutable();
                if (end.getBlockState(p).is(ModShelf.DRIFT_CRYSTAL.get())) crown = p.immutable(); // from below upward: the last is the highest
            }
            if (urn == null) continue;
            out.append("cathedral at ").append(at(new BlockPos(s[0], urn.getY() - 2, s[1]))).append(", door to x ").append(-Integer.signum(urn.getX() - s[0])).append(" z ").append(-Integer.signum(urn.getZ() - s[1]))
                    .append(", urn ").append(at(urn)).append(", crown ").append(crown == null ? "none" : at(crown)).append('\n');
        }
        return out.toString();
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

    /** The Kelp Bells in the {@code cells} squares round (x, z), the biggest first: each one's middle and radius. */
    static String bells(net.minecraft.server.MinecraftServer s, int x, int z, int cells) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(s);
        int cell = io.github.rowena151.endoverhaul.config.KelpBellConfig.cell(), ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell);
        var all = new java.util.ArrayList<io.github.rowena151.endoverhaul.worldgen.KelpBells.Bell>();
        for (int i = -cells; i <= cells; i++) for (int j = -cells; j <= cells; j++) io.github.rowena151.endoverhaul.worldgen.KelpBells.bell(l, ci + i, cj + j).ifPresent(all::add);
        all.sort(java.util.Comparator.comparingDouble(b -> -b.radius()));
        return all.isEmpty() ? "no Kelp Bell there" : all.stream().map(b -> String.format("Kelp Bell: middle %.0f %.0f, radius %.0f", b.x(), b.z(), b.radius())).collect(Collectors.joining("\n"));
    }

    /** What stands on the Ribbons within {@code r} blocks: Wayposts (door 0..3: north, east, south, west) and wind fins, nearest first. From the seed alone, no land is made. */
    static String ribbons(ServerLevel end, int x, int z, int r) {
        ClusterLattice l = EndLattice.get(end.getServer());
        StringBuilder s = new StringBuilder();
        for (var w : io.github.rowena151.endoverhaul.worldgen.WaypostSites.near(l, x, z, r))
            s.append("waypost ").append(w.x()).append(' ').append(w.floor()).append(' ').append(w.z()).append(", upper walk ").append(w.upper()).append(", door ").append(w.door())
                    .append(", upper landing ").append(w.landX()).append(' ').append(w.landZ()).append('\n');
        for (var f : io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature.fins(l, x, z, r >> 4))
            s.append("fin ").append(f.x()).append(' ').append(f.y()).append(' ').append(f.z()).append(", ").append(f.shape().height).append(" high").append(f.shape().eye ? ", with an eye" : "").append('\n');
        return s.isEmpty() ? "none" : s.toString();
    }

    /** What hangs in the sky within {@code r} blocks: a Roost's crags and Elder Perch, Halos, Moults, brood rocks with the ways between them, and the larger Shoals islets. From the seed alone, no land is made. */
    static String sky(ServerLevel end, int x, int z, int r) {
        ClusterLattice l = EndLattice.get(end.getServer());
        SkyLayout.Params p = SkyConfig.layout();
        double e = l.settings().endScale();
        StringBuilder s = new StringBuilder();
        SkyLayout.Roost roost = SkyLayout.roost(l, p, l.nearestCluster(x / e, z / e));
        if (Math.hypot(roost.x() - x, roost.z() - z) < r) {
            s.append("roost ").append(spot(roost.x(), 0, roost.z())).append(", Elder Perch nest ").append(spot(roost.nest())).append('\n');
            for (var c : roost.crags()) s.append("  crag ").append(spot(c.x(), c.top(), c.z())).append(", radius ").append(c.radius()).append(c.main() ? ", the main one" : "").append('\n');
        }
        int c = p.haloCell();
        for (int i = Math.floorDiv(x - r, c); i <= Math.floorDiv(x + r, c); i++) for (int j = Math.floorDiv(z - r, c); j <= Math.floorDiv(z + r, c); j++) {
            SkyLayout.Halo h = SkyLayout.halo(l, p, i, j);
            if (h != null) s.append("halo ").append(spot(h.x(), h.y(), h.z())).append(", star ").append(spot(SkyShapes.fixedStar(h))).append(", landing ").append(spot(SkyLayout.haloLanding(h))).append('\n');
        }
        c = p.moult().cell();
        for (int i = Math.floorDiv(x - r, c); i <= Math.floorDiv(x + r, c); i++) for (int j = Math.floorDiv(z - r, c); j <= Math.floorDiv(z + r, c); j++) {
            SkyMoult.Moult m = SkyMoult.moult(l, p, i, j);
            if (m == null) continue;
            s.append("moult ").append(spot(m.x(), m.needles().get(0).collar(), m.z())).append(", tail ").append(spot(m.tail())).append(", jaws ").append(spot(m.jaws())).append("\n  seats");
            for (int[] q : m.seats()) s.append(' ').append(spot(q));
            s.append("\n  urns");
            for (int[] q : m.urns()) s.append(' ').append(spot(q));
            s.append('\n');
        }
        c = p.great().cell();
        for (int i = Math.floorDiv(x - r, c); i <= Math.floorDiv(x + r, c); i++) for (int j = Math.floorDiv(z - r, c); j <= Math.floorDiv(z + r, c); j++) {
            SkyGreat.Great g = SkyGreat.great(l, p, i, j);
            if (g != null) s.append("great shoal ").append(spot(g.x(), g.base(), g.z())).append(", noses along ").append(Math.round(Math.toDegrees(g.head()))).append(" degrees from east to south, mouth ").append(spot(g.mouth())).append(", cave ").append(spot(g.cave()))
                    .append(", vent ").append(spot(g.vent())).append(", flat ").append(spot(g.flat())).append('\n');
        }
        c = p.cradleCell();
        for (int i = Math.floorDiv(x - r, c); i <= Math.floorDiv(x + r, c); i++) for (int j = Math.floorDiv(z - r, c); j <= Math.floorDiv(z + r, c); j++) {
            SkyLayout.Rock k = SkyLayout.cradleRock(l, p, i, j);
            if (k != null) s.append("brood rock ").append(spot(k.x(), k.top(), k.z())).append(", radius ").append(k.radius()).append('\n');
            var up = SkyStairs.stair(l, p, i, j);
            if (up != null) s.append("  stair to it from ").append(spot(up.foot().x(), up.foot().top(), up.foot().z())).append(", ").append(up.stones().size()).append(" stones, every fifth, then the last dozen: ").append(java.util.stream.IntStream.range(0, up.stones().size()).filter(q -> q % 5 == 0 || q > up.stones().size() - 12).mapToObj(up.stones()::get).map(q -> spot((int) Math.floor(q.x()), q.y(), (int) Math.floor(q.z()))).collect(Collectors.joining(" "))).append('\n');
            for (var w : SkyWays.from(l, p, i, j)) s.append("  way ").append(spot(w.a().x(), w.a().top(), w.a().z())).append(" to ").append(spot(w.b().x(), w.b().top(), w.b().z())).append(" by ").append(spot(w.cot())).append('\n');
        }
        c = p.shoalCell();
        for (int i = Math.floorDiv(x - r, c); i <= Math.floorDiv(x + r, c); i++) for (int j = Math.floorDiv(z - r, c); j <= Math.floorDiv(z + r, c); j++) {
            var chain = SkyLayout.shoals(l, p, i, j);
            if (!chain.isEmpty()) s.append("shoal");
            for (var k : chain) s.append(' ').append(spot(k.x(), k.top(), k.z())).append(" r").append(k.radius()).append(k.radius() >= 6 ? " " + SkyDressing.form(p.dressing(), k) : "");
            if (!chain.isEmpty()) s.append('\n');
        }
        return s.isEmpty() ? "none" : s.toString();
    }

    private static String spot(int... p) {
        return java.util.Arrays.toString(p);
    }
}
