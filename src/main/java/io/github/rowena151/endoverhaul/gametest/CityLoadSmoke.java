package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityBeamPiece;
import io.github.rowena151.endoverhaul.city.CityLiftPiece;
import io.github.rowena151.endoverhaul.city.CityRoomPiece;
import io.github.rowena151.endoverhaul.gravity.Shaft;
import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.CityTops;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * End Cities whose chunks are all asked for at once, so that under C2ME ({@code -PwithC2me}) they really are made side by
 * side: the lifts and the altar stand whole, and a player on foot can climb from the ground to the altar. A sum of each
 * city's blocks goes to the log, to hold a run with C2ME against one without. {@code -Dendoverhaul.manyCities=N} looks at
 * N cities of each state instead of one with each kind of lift and one ruin.
 */
public final class CityLoadSmoke {
    private CityLoadSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    static void check(ServerLevel end, ClusterLattice l) {
        int many = Integer.getInteger("endoverhaul.manyCities", 0);
        List<StructureStart> cities = new ArrayList<>();
        List<StructureStart> living = laidOut(end, l, l.cluster(2, 1), 200);
        if (many > 0) {
            // those with lifts first
            living.stream().filter(s -> lifts(s).size() > 0).limit(many).forEach(cities::add);
        } else {
            for (boolean ship : new boolean[] {true, false}) living.stream().filter(s -> lifts(s).stream().anyMatch(p -> p.toShip() == ship)).findFirst().filter(s -> !cities.contains(s)).ifPresent(cities::add);
        }
        var kinds = new java.util.TreeMap<String, Integer>();
        for (StructureStart s : living) for (var p : s.getPieces()) if (p instanceof CityRoomPiece r) kinds.merge(r.room() + " " + r.kind(), 1, Integer::sum);
        EndOverhaul.LOGGER.info("SMOKE own rooms in the {} cities laid out: {}", living.size(), kinds);
        load(end, cities);
        Cluster dead = l.cluster(1, 2);
        var reg = DomainRegistry.get(end.getServer());
        long now = end.getGameTime();
        reg.setState(dead.cell(), DomainState.SLAIN, now - (EndOverhaulConfig.cityDecayDays() + 1) * 24000L);
        List<StructureStart> ruins;
        try {
            ruins = laidOut(end, l, dead, 60).stream().limit(Math.max(1, many)).toList();
            load(end, ruins);
        } finally {
            reg.setState(dead.cell(), DomainState.ACTIVE, now);
        }
        List<String> bad = new ArrayList<>();
        for (List<StructureStart> some : List.of(cities, ruins)) for (StructureStart s : some) look(end, s, bad);
        require(bad.isEmpty(), bad.size() + " faults in " + (cities.size() + ruins.size()) + " cities: " + bad);
        require(!cities.isEmpty() && !ruins.isEmpty(), "found " + cities.size() + " cities with a lift and " + ruins.size() + " ruins");
    }

    private static List<CityLiftPiece> lifts(StructureStart s) {
        return s.getPieces().stream().filter(CityLiftPiece.class::isInstance).map(CityLiftPiece.class::cast).toList();
    }

    /** The cities in the middle of a cluster, laid out from the seed without generating a chunk. */
    public static List<StructureStart> laidOut(ServerLevel end, ClusterLattice l, Cluster c, int regions) {
        var set = end.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(BuiltinStructureSets.END_CITIES);
        var spread = (RandomSpreadStructurePlacement) set.placement();
        var city = set.structures().get(0).structure().value();
        var source = end.getChunkSource();
        var gen = source.getGenerator();
        int e = l.settings().endScale(), side = (int) Math.ceil(Math.sqrt(regions));
        List<StructureStart> out = new ArrayList<>();
        for (int k = 0; k < regions; k++) {
            ChunkPos at = spread.getPotentialStructureChunk(end.getSeed(), (c.centerX() * e >> 4) + (k % side - side / 2) * spread.spacing(), (c.centerZ() * e >> 4) + (k / side - side / 2) * spread.spacing());
            if (!spread.isStructureChunk(source.getGeneratorState(), at.x, at.z)) continue;
            StructureStart s = city.generate(end.registryAccess(), gen, gen.getBiomeSource(), source.randomState(), end.getStructureManager(), end.getSeed(), at, 0, end, h -> city.biomes().contains(h));
            if (s.isValid()) out.add(s);
        }
        return out;
    }

    /** Cities laid out on many threads at once are the ones laid out one after another: the same pieces, the same ships. */
    static void sideBySide(ServerLevel end, ClusterLattice l) {
        // a cluster with cities of both sorts: in some every city has its ship (seed 123456789, 9 of 9)
        Cluster mixed = null;
        List<String> alone = List.of();
        long ships = 0;
        for (int i = 0; i < 6 && mixed == null; i++) {
            Cluster some = l.cluster(2 + i % 3, 1 + i / 3);
            alone = laidOut(end, l, some, 100).stream().map(CityLoadSmoke::plan).toList();
            ships = alone.stream().filter(p -> p.contains("ship")).count();
            if (ships > 0 && ships < alone.size()) mixed = some;
        }
        require(mixed != null, "no cluster of six has cities both with and without a ship; the last had " + ships + " ships in " + alone.size() + " cities");
        Cluster c = mixed;
        var together = java.util.stream.IntStream.range(0, 24).parallel().mapToObj(i -> laidOut(end, l, c, 100).stream().map(CityLoadSmoke::plan).toList()).toList();
        int wrong = 0;
        for (List<String> some : together) {
            require(some.size() == alone.size(), some.size() + " cities laid out at once, " + alone.size() + " one by one");
            for (int i = 0; i < some.size(); i++) if (!some.get(i).equals(alone.get(i))) wrong++;
        }
        EndOverhaul.LOGGER.info("SMOKE cities: {} laid out side by side, {} unlike themselves alone, {} of {} with a ship", alone.size() * together.size(), wrong, ships, alone.size());
        require(wrong == 0, wrong + " of " + alone.size() * together.size() + " cities laid out side by side differ from the same city laid out alone");
    }

    private static String plan(StructureStart s) {
        StringBuilder b = new StringBuilder();
        for (var p : s.getPieces()) {
            if (p instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t) b.append(((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName());
            b.append(p.getBoundingBox()).append(';');
        }
        return b.toString();
    }

    private static void load(ServerLevel end, List<StructureStart> cities) {
        Set<ChunkPos> all = new LinkedHashSet<>();
        for (StructureStart s : cities) {
            BoundingBox b = s.getBoundingBox();
            for (int x = (b.minX() >> 4) - 1; x <= (b.maxX() >> 4) + 1; x++) for (int z = (b.minZ() >> 4) - 1; z <= (b.maxZ() >> 4) + 1; z++) all.add(new ChunkPos(x, z));
        }
        load(end, all, cities.size() + " cities");
    }

    /** Has these chunks made all at once, so that C2ME makes them side by side. */
    static void load(ServerLevel end, Set<ChunkPos> all, String what) {
        long t = System.nanoTime();
        for (ChunkPos p : all) end.getChunkSource().addRegionTicket(TicketType.FORCED, p, 0, p);
        for (ChunkPos p : all) end.getChunk(p.x, p.z);
        for (ChunkPos p : all) end.getChunkSource().removeRegionTicket(TicketType.FORCED, p, 0, p);
        EndOverhaul.LOGGER.info("SMOKE load: {} chunks of {} at once in {} ms", all.size(), what, (System.nanoTime() - t) / 1_000_000);
    }

    private static void look(ServerLevel end, StructureStart s, List<String> bad) {
        List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces = s.getPieces();
        BlockPos at = pieces.get(0).getBoundingBox().getCenter();
        CityState state = ((CityPiece) pieces.get(0)).endoverhaul$cityState();
        long sum = 0;
        int blocks = 0;
        for (var p : pieces) {
            BoundingBox b = p.getBoundingBox();
            for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
                BlockState b1 = end.getBlockState(q);
                if (b1.isAir()) continue;
                if (b1.is(Blocks.LADDER)) bad.add("an Overworld ladder at " + q.toShortString());
                blocks++;
                sum += (q.asLong() * 31 + BuiltInRegistries.BLOCK.getKey(b1.getBlock()).hashCode()) * 0x9E3779B97F4A7C15L;
            }
        }
        for (CityLiftPiece lift : lifts(s)) {
            crystal(end, lift.foot(), Direction.UP, bad);
            open(end, s, lift, bad);
            if (lift.toShip()) {
                // the mast's, at the start of the beam that ends over the stern
                BlockPos q = lift.end();
                int n = 0;
                while (n++ < 80 && !end.getBlockState(q).is(ModGravity.UPFALL_CLUSTER.get())) q = q.relative(lift.way().getOpposite());
                crystal(end, q, lift.way(), bad);
            }
        }
        String rides = beams(end, pieces, bad) + "; " + ownRooms(end, pieces, bad);
        var spot = CityTops.find(pieces);
        String climb = "no altar";
        if (spot == null) bad.add("no altar in the city at " + at.toShortString());
        else {
            if (!end.getBlockState(spot.altar()).is(ModEnchanting.VOID_ALTAR.get())) bad.add("no altar at " + spot.altar().toShortString() + ": " + end.getBlockState(spot.altar()));
            climb = climb(end, pieces, spot.altar(), bad);
        }
        EndOverhaul.LOGGER.info("SMOKE city load {} at {}: {} pieces, {} lifts, {} blocks, sum {}; {}; {}", state, at.toShortString(), pieces.size(), lifts(s).size(), blocks, Long.toHexString(sum), rides, climb);
    }

    /** Nothing solid stands within a block of the middle of a lift's long beam, where the rider goes: no tree's crown, no crystal, no post. */
    private static void open(ServerLevel end, StructureStart city, CityLiftPiece lift, List<String> bad) {
        BoundingBox beam = lift.beam();
        BlockPos mid = beam.getCenter();
        Direction.Axis along = lift.toShip() ? lift.way().getAxis() : Direction.Axis.Y;
        for (BlockPos q : BlockPos.betweenClosed(beam.minX(), beam.minY(), beam.minZ(), beam.maxX(), beam.maxY(), beam.maxZ())) {
            boolean middle = lift.toShip() ? !lift.getBoundingBox().isInside(q) && ahead(lift, q) : q.getY() > lift.foot().getY(); // past its own mast, over the ground under its crystal
            for (Direction.Axis a : Direction.Axis.VALUES) middle &= a == along || Math.abs(q.get(a) - mid.get(a)) <= 1;
            BlockState b = end.getBlockState(q);
            if (!middle || b.getCollisionShape(end, q).isEmpty() || b.is(ModGravity.UPFALL_CLUSTER.get()) || b.is(ModGravity.UPFALL_CRYSTAL.get()) || b.is(Blocks.END_ROD)) continue; // a ship's own light stands beside where it sets riders down
            bad.add("in the beam of the lift at " + lift.foot().toShortString() + ": " + b + " at " + q.toShortString() + ", in "
                    + city.getPieces().stream().filter(p -> p.getBoundingBox().isInside(q)).map(p -> p instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t ? ((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName() + t.getBoundingBox() : p.getClass().getSimpleName()).toList() + ", beam " + beam);
        }
    }

    /** Whether {@code q} lies out from the jetty's crystal, toward the ship. */
    private static boolean ahead(CityLiftPiece lift, BlockPos q) {
        BlockPos d = q.subtract(lift.foot());
        return d.getX() * lift.way().getStepX() + d.getZ() * lift.way().getStepZ() > 0;
    }

    private static void crystal(ServerLevel end, BlockPos q, Direction way, List<String> bad) {
        BlockState b = end.getBlockState(q);
        if (!b.is(ModGravity.UPFALL_CLUSTER.get()) || b.getValue(UpfallClusterBlock.FACING) != way || !b.canSurvive(end, q)) bad.add("a lift's crystal at " + q.toShortString() + " is " + b);
    }

    /**
     * Every beam in a tower's shaft is whole: it can be walked to from the ground floor, runs on to its tower's top room (or the roof) and sets riders
     * down at every bridge's door on the way. A living city has one in every tower.
     */
    private static String beams(ServerLevel end, List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces, List<String> bad) {
        int towers = 0, floors = 0;
        for (var p : pieces) if (CityTops.name(p).equals("tower_base")) towers++;
        List<BlockPos> all = CityBeamPiece.crystals(pieces);
        FootPath feet = new FootPath(end, all);
        FootPath.Spot from = feet.standing(floor(pieces), 4);
        int beams = 0;
        for (var p : pieces) {
            if (!(p instanceof CityBeamPiece beam)) continue;
            beams++;
            BlockPos foot = beam.foot();
            crystal(end, foot, Direction.UP, bad);
            double[] stops = Shaft.stops(end, foot, beam.reach());
            floors += stops.length - 1;
            int top = Integer.MIN_VALUE;
            Set<Integer> doors = new java.util.TreeSet<>();
            for (var q : pieces) {
                BoundingBox b = q.getBoundingBox();
                String name = CityTops.name(q);
                boolean here = stands(q, foot);
                // a hall's box reaches down round its keel; its floor is its corner's height
                if (here && (name.equals("tower_top") || name.equals("fat_tower_top") || name.equals("hall"))) top = Math.max(top, (q instanceof CityRoomPiece r ? r.corner().getY() : b.minY()) + 1);
                if (name.equals("bridge_end") && q instanceof CityPiece c && c.endoverhaul$builtOn() instanceof net.minecraft.world.level.levelgen.structure.StructurePiece on
                        && stands(on, foot)) doors.add(on.getBoundingBox().minY() + 1);
                if (q instanceof CityRoomPiece r && r.room() == CityRoomPiece.Room.LAMP && r.endoverhaul$builtOn() instanceof net.minecraft.world.level.levelgen.structure.StructurePiece on && stands(on, foot)) doors.add(on.getBoundingBox().minY() + 1);
            }
            if (top == Integer.MIN_VALUE || stops[stops.length - 1] != top) bad.add("the beam at " + foot.toShortString() + " runs to " + java.util.Arrays.toString(stops) + ", its tower's top room is at " + top);
            for (int y : doors) if (java.util.Arrays.stream(stops).noneMatch(s -> s == y)) bad.add("the beam at " + foot.toShortString() + " passes the bridge's door at " + y + ": " + java.util.Arrays.toString(stops));
            if (beam.altarFoot() != null) {
                crystal(end, beam.altarFoot(), Direction.UP, bad);
                double[] out = Shaft.stops(end, beam.altarFoot(), 16);
                BlockPos altar = CityTops.find(pieces).altar();
                if (out.length != 2 || out[1] != altar.getY()) bad.add("the beam to the altar at " + altar.toShortString() + " runs to " + java.util.Arrays.toString(out));
            }
            for (BlockPos q : beam.altarFoot() == null ? List.of(foot) : List.of(foot, beam.altarFoot())) {
                var way = from == null ? null : feet.find(from, q, f -> Math.abs(f.y() - q.getY()) < 1.1 && q.closerThan(f.block(), 1.5), 200_000);
                if (way == null || way.path() == null) bad.add("no way to the beam at " + q.toShortString() + (way == null ? "" : ", got to " + way.best()));
            }
        }
        if (beams < towers && ((CityPiece) pieces.get(0)).endoverhaul$cityState() == CityState.DOMAIN) bad.add("only " + beams + " of " + towers + " towers have a beam");
        return beams + " beams in " + towers + " towers, " + floors + " floors";
    }

    /** One can walk, or ride, to and through every room of the city's own. */
    private static String ownRooms(ServerLevel end, List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces, List<String> bad) {
        FootPath feet = new FootPath(end, CityBeamPiece.crystals(pieces));
        FootPath.Spot from = feet.standing(floor(pieces), 4);
        List<String> out = new ArrayList<>();
        for (var p : pieces) {
            if (!(p instanceof CityRoomPiece r)) continue;
            boolean must = r.endoverhaul$sound() || r.endoverhaul$cityState() == CityState.DOMAIN;
            int reached = 0;
            for (BlockPos q : r.walk()) {
                var way = from == null ? null : feet.find(from, q, f -> Math.abs(f.y() - q.getY()) < 1.6 && q.closerThan(f.block(), 2.3), 200_000);
                if (way != null && way.path() != null) reached++;
                else if (must) bad.add("no way to " + q.toShortString() + " in the " + r.room() + " " + r.kind() + " at " + r.corner().toShortString() + " " + r.turn() + (way == null ? "" : ", got to " + way.best()));
            }
            out.add(r.room() + " " + r.kind() + " at " + r.corner().toShortString() + (reached < r.walk().size() ? " (" + reached + " of " + r.walk().size() + " reached)" : ""));
        }
        return "own rooms " + out;
    }

    /** Whether a piece is of the tower whose shaft has the crystal {@code foot} at its bottom. */
    private static boolean stands(net.minecraft.world.level.levelgen.structure.StructurePiece piece, BlockPos foot) {
        for (CityPiece c = piece instanceof CityPiece p ? p : null; c instanceof net.minecraft.world.level.levelgen.structure.StructurePiece q; c = c.endoverhaul$builtOn()) {
            String name = CityTops.name(q);
            if (name.equals("tower_base")) {
                // over one of the city's high rooms the crystal stands on that room's floor
                int over = q.getBoundingBox().minY() - foot.getY();
                return q.getBoundingBox().isInside(foot.above(over)) && (over == 0 || over == 4);
            }
            if (!name.contains("tower_") && !name.equals("hall")) return false;
        }
        return false;
    }

    /** The middle of the ground floor. */
    private static BlockPos floor(List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces) {
        BoundingBox base = pieces.get(0).getBoundingBox();
        return new BlockPos(base.getCenter().getX(), base.minY() + 1, base.getCenter().getZ());
    }

    /** On foot and by beam from the ground floor's middle to beside the altar. */
    static String climb(ServerLevel end, List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces, BlockPos altar, List<String> bad) {
        FootPath feet = new FootPath(end, CityBeamPiece.crystals(pieces));
        BlockPos door = floor(pieces);
        FootPath.Spot from = feet.standing(door, 4);
        if (from == null) {
            bad.add("nowhere to stand on the ground floor at " + door.toShortString());
            return "no footing";
        }
        var way = feet.find(from, altar, f -> Math.abs(f.y() - altar.getY()) < 1.1 && altar.closerThan(f.block(), 2.5), 200_000);
        if (way.path() != null) {
            var back = feet.find(way.path().get(way.path().size() - 1), door, f -> Math.abs(f.y() - door.getY()) < 1.1 && door.closerThan(f.block(), 4), 200_000);
            // a ruin's old ladders and steps may end in a drop deeper than a careful step
            if (back.path() == null && ((CityPiece) pieces.get(0)).endoverhaul$cityState() == CityState.DOMAIN) bad.add("no way back down from the altar at " + altar.toShortString() + ": got to " + back.best());
            return "climbed in " + way.path().size() + " moves" + (back.path() == null ? ", no careful way down" : ", down again in " + back.path().size());
        }
        bad.add("no way on foot to the altar at " + altar.toShortString() + " from " + from + ": got to " + way.best() + " (" + way.seen().size() + " spots)");
        // the pieces of the way (each built onto the next) from the top down to the first one reached
        StringBuilder on = new StringBuilder();
        for (CityPiece p = (CityPiece) pieces.stream().filter(q -> q instanceof CityPiece c && c.endoverhaul$holdsAltar()).findFirst().orElseThrow(); p != null; p = p.endoverhaul$builtOn()) {
            var piece = (net.minecraft.world.level.levelgen.structure.StructurePiece) p;
            String name = CityTops.name(piece);
            BoundingBox b = piece.getBoundingBox();
            boolean reached = way.seen().stream().anyMatch(f -> b.isInside(f.block()));
            on.append(' ').append(name).append(reached ? "+" : "-").append(b);
            if (reached && on.toString().split("\\+").length > 3) break;
        }
        EndOverhaul.LOGGER.info("SMOKE city load way down from the altar:{}", on);
        return "stuck at " + way.best();
    }
}
