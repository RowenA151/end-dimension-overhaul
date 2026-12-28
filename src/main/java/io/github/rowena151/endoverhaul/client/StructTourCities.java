package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Dev-only stops for the End Cities: a Domain City, and three Decaying ones near domains marked long dead (clusters no smoke
 * check touches, so their chunks generate fresh with the current code), each from a wide angle, the far side, the
 * ground looking up, the base floor's interior and down onto the highest piece. Run with
 * {@code ENDOVERHAUL_TOUR_ONLY=st-cities} (see scripts/tour.sh). {@code st-cityrooms}: only the rooms, of three Domain
 * Cities and one Decaying one. {@code st-ship}: End Ships. {@code st-roof}: roofs and bridges.
 */
final class StructTourCities {
    private StructTourCities() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, ClusterLattice l, Cluster spawn, boolean onlyRooms, VisualPassTour.Sink sink) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale();
        var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        int[][] cells = onlyRooms ? new int[][]{{3, 0, 1}, {4, 1, 1}, {-4, 1, 1}, {0, 3, 0}} : new int[][]{{3, 0, 1}, {0, 3, 0}, {-3, -1, 0}, {2, -3, 0}};
        Set<BlockPos> seen = new HashSet<>();
        List<String> base = List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon",
                "effect give @s minecraft:night_vision infinite 0 true");
        int n = 0;
        for (int[] d : cells) {
            Cluster dead = l.cluster(spawn.cell().i() + d[0], spawn.cell().j() + d[1]);
            if (d[2] == 0) server.submit(() -> io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).setState(dead.cell(),
                    io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    the.getGameTime() - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(dead.centerX() * e, 64, dead.centerZ() * e), 64, false);
            if (found == null || !seen.add(found.getFirst())) continue;
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) continue;
            BoundingBox box = start.getBoundingBox();
            BlockPos mid = box.getCenter();
            int r = Math.max(box.getXSpan(), box.getZSpan());
            String name = "st-cities-" + (++n);
            EndOverhaul.LOGGER.info("TOUR {}: city at {} box {}", name, found.getFirst(), box);
            if (onlyRooms) {
                List<String> there = new ArrayList<>(base);
                there.add(END + "tp @s " + mid.getX() + " " + box.maxY() + " " + mid.getZ());
                sink.add("st-cityrooms-" + n, there, 450, null);
                rooms(start, "st-cityrooms-" + n, 3, sink);
                continue;
            }
            String look = " facing " + mid.getX() + " " + (box.minY() + box.getYSpan() / 3) + " " + mid.getZ();
            List<String> go = new ArrayList<>(base);
            go.add(END + "tp @s " + (mid.getX() - r * 0.5) + " " + (box.maxY() + 4) + " " + (mid.getZ() - r * 0.5) + look);
            sink.add(name + "-wide", go, n == 1 ? 600 : 450, null);
            sink.add(name + "-far", List.of(END + "tp @s " + (mid.getX() + r * 0.8) + " " + (box.minY() + box.getYSpan() * 0.6) + " " + (mid.getZ() + r * 0.6) + look), 200, null);
            sink.add(name + "-low", List.of(END + "tp @s " + (mid.getX() + r * 0.55) + " " + (box.minY() + 3) + " " + (mid.getZ() - r * 0.5)
                    + " facing " + mid.getX() + " " + (box.minY() + box.getYSpan() * 0.45) + " " + mid.getZ()), 160, null);
            // Inside the base floor (the start's first piece), looking along its length.
            BoundingBox b0 = start.getPieces().get(0).getBoundingBox();
            BlockPos c0 = b0.getCenter();
            sink.add(name + "-inside", List.of(END + "tp @s " + (b0.minX() + 1.5) + " " + (b0.minY() + 2.2) + " " + (b0.minZ() + 1.5)
                    + " facing " + (b0.maxX() - 1) + " " + (b0.minY() + 1.5) + " " + (b0.maxZ() - 1)), 120, null);
            sink.add(name + "-inside2", List.of(END + "tp @s " + (c0.getX() + 0.5) + " " + (b0.minY() + 2.2) + " " + (c0.getZ() + 0.5) + " 135 10"), 80, null);
            // Close on the heart of the city (the base floor and what rises from it), from two sides.
            String heart = " facing " + c0.getX() + " " + (b0.minY() + 14) + " " + c0.getZ();
            sink.add(name + "-mid", List.of(END + "tp @s " + (c0.getX() - 22.5) + " " + (b0.minY() + 16) + " " + (c0.getZ() - 18.5) + heart), 120, null);
            sink.add(name + "-mid2", List.of(END + "tp @s " + (c0.getX() + 20.5) + " " + (b0.minY() + 26) + " " + (c0.getZ() + 22.5) + heart), 100, null);
            // Down onto the highest piece: a tower's broken top.
            var top = start.getPieces().stream().max(java.util.Comparator.comparingInt(p -> p.getBoundingBox().maxY())).orElseThrow().getBoundingBox();
            BlockPos ct = top.getCenter();
            sink.add(name + "-top", List.of(END + "tp @s " + (ct.getX() - 10.5) + " " + (top.maxY() + 6) + " " + (ct.getZ() - 10.5)
                    + " facing " + ct.getX() + " " + (top.minY() - 6) + " " + ct.getZ()), 120, () -> census(the, box, name));
            // The altar on its tallest tower: from beside it, from the air, and from the room under it, up the ladder.
            var spot = io.github.rowena151.endoverhaul.city.CityTops.find(start.getPieces());
            if (spot != null) {
                BlockPos a = spot.altar(), foot = spot.ladder().get(0);
                String at = " facing " + (a.getX() + 0.5) + " " + (a.getY() + 0.5) + " " + (a.getZ() + 0.5);
                sink.add(name + "-altar", List.of(END + "tp @s " + (a.getX() - 6.5) + " " + (a.getY() + 4) + " " + (a.getZ() - 7.5) + at), 120, null);
                sink.add(name + "-altarfar", List.of(END + "tp @s " + (a.getX() + 26.5) + " " + (a.getY() - 6) + " " + (a.getZ() + 22.5) + at), 160, null);
                sink.add(name + "-altarladder", List.of(END + "tp @s " + (a.getX() + 0.5) + " " + (foot.getY()) + " " + (a.getZ() + 0.5)
                        + " facing " + (foot.getX() + 0.5) + " " + (foot.getY() + 3) + " " + (foot.getZ() + 0.5)), 100, null);
            }
            rooms(start, name, 1, sink);
            // Down onto the base floor's roof and in through its breaches: heaps and overgrowth.
            sink.add(name + "-roof", List.of(END + "tp @s " + (c0.getX() - 7.5) + " " + (b0.maxY() + 9) + " " + (c0.getZ() - 7.5)
                    + " facing " + c0.getX() + " " + b0.maxY() + " " + c0.getZ()), 80, null);
            if (n >= 3) break;
        }
    }

    /** From where each of the city's own rooms is looked at, in its own coordinates: eye x, y, z and the spot looked at. */
    private static double[][] views(io.github.rowena151.endoverhaul.city.CityRoomPiece.Room room) {
        return switch (room) {
            case HALL -> new double[][]{{10.5, 2.62, 11, 10.5, 3.5, 25}, {4.5, 2.62, 15.5, 14, 3, 24}, {12, 4.6, 24.5, 9, 3, 12}, {6, 2.62, 11, 12, 3, 5}, {-14, 24, 44, 10, 6, 16}, {34, -8, 34, 10, 2, 16}};
            case WORKSHOP, GALLERY -> new double[][]{{4.5, 2.12, 4.5, 9, 3, 11}, {10.5, 2.62, 10, 3, 3, 3}, {2.5, 2.62, 10, 11, 4, 5}, {8.5, 2.62, 2.5, 5, 4, 11}, {-9, 9, 22, 7, 2, 7}, {24, 1, -8, 7, 2, 7}};
            case LAMP -> new double[][]{{2.5, 2.62, 4.5, 8, 2.5, 2.5}, {3.5, 2.62, 9.5, 9, 2.5, 10}, {10, 2.62, 9, 9, 2.5, 3}, {-9, 7, 17, 6, 2, 6}, {18, -8, 16, 6, 1, 6}, {25, 1, -14, 6, 2, 6}};
            case YARD -> new double[][]{{8, 2.62, 0.5, 8, 2, 14}, {8, 2.62, 13.5, 11, 2, 4}, {4.5, 2.62, 8, 12, 3, 8}, {12.5, 4.62, 5.5, 4, 1, 11}, {-9, 6, 30, 8, 2, 7}, {20, 1, 31, 8, 3, 8}};
        };
    }

    /** The game's own pieces a room stands among in a city, so that it is seen as it is there. */
    private static void around(ServerLevel the, io.github.rowena151.endoverhaul.city.CityRoomPiece piece) {
        Object[][] of = switch (piece.room()) {
            case HALL -> new Object[0][];
            case WORKSHOP, GALLERY -> new Object[][]{{"third_roof", -1, 8, -1}};
            case LAMP -> new Object[][]{{"tower_piece", 3, -4, 3}, {"tower_piece", 3, 4, 3}};
            case YARD -> new Object[][]{{"base_floor", 3, 0, -10}, {"second_floor_1", 2, 0, -11}, {"base_roof", 2, 4, -11}};
        };
        for (Object[] o : of) {
            var t = the.getStructureManager().getOrCreate(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end_city/" + o[0]));
            BlockPos at = piece.at(new BlockPos((int) o[1], (int) o[2], (int) o[3]));
            var s = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor.STRUCTURE_AND_AIR);
            t.placeInWorld(the, at, at, s, the.getRandom(), 2);
        }
    }

    /**
     * {@code st-ownrooms} (or {@code st-ownrooms-hall}): every one of the city's own rooms ({@code city/CityRoomPiece}), each way it is
     * built, living and in ruins, hung in the sky by itself and looked at from a player's eyes and from outside.
     */
    static void ownRooms(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel the = server.getLevel(Level.END);
        int n = 0;
        for (var room : io.github.rowena151.endoverhaul.city.CityRoomPiece.Room.values())
            for (int kind = 0; kind < room.kinds(); kind++)
                for (var state : io.github.rowena151.endoverhaul.city.CityState.values()) {
                    String name = "st-ownrooms-" + room.name().toLowerCase(java.util.Locale.ROOT) + "-" + kind + (state == io.github.rowena151.endoverhaul.city.CityState.DOMAIN ? "-living" : "-ruin");
                    BlockPos corner = new BlockPos(3000 + 80 * n++, 200, 3000);
                    if (onlys.stream().noneMatch(o -> name.startsWith(o))) continue;
                    var piece = io.github.rowena151.endoverhaul.city.CityRoomPiece.alone(room, kind, corner, net.minecraft.world.level.block.Rotation.NONE, state);
                    piece.endoverhaul$setSound();
                    if (room == io.github.rowena151.endoverhaul.city.CityRoomPiece.Room.HALL) piece.endoverhaul$setHoldsAltar();
                    server.submit(() -> {
                        BoundingBox b = piece.getBoundingBox();
                        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                                the.setChunkForced(cx, cz, true);
                                the.getChunk(cx, cz);
                            }
                        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++)
                                piece.build(the, new BoundingBox(cx << 4, the.getMinBuildHeight(), cz << 4, (cx << 4) + 15, the.getMaxBuildHeight() - 1, (cz << 4) + 15), corner.below(60));
                        around(the, piece);
                    }).join();
                    double[][] views = views(room);
                    for (int v = 0; v < views.length; v++) {
                        double[] w = views[v];
                        double x = corner.getX(), y = corner.getY() - 1.62, z = corner.getZ();
                        sink.add(name + "-" + (char) ('a' + v), List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", END + "tp @s " + (x + w[0]) + " " + (y + w[1]) + " " + (z + w[2])
                                + " facing " + (x + w[3]) + " " + (corner.getY() + w[4]) + " " + (z + w[5])), v == 0 ? 160 : 50, null);
                    }
                }
    }

    /** Inside up to {@code most} rooms of each kind, from two corners, eyes at a player's height ({@code city/CityRooms}). */
    private static void rooms(net.minecraft.world.level.levelgen.structure.StructureStart start, String name, int most, VisualPassTour.Sink sink) {
        java.util.Map<String, Integer> shown = new java.util.HashMap<>();
        for (var p : start.getPieces()) {
            if (!(p instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t)) continue;
            String room = ((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName();
            if (room.equals("ship") || !io.github.rowena151.endoverhaul.city.CityRooms.ROOMS.contains(room) || shown.merge(room, 1, Integer::sum) > most) continue;
            int floor = room.equals("base_floor") || room.equals("fat_tower_top") ? 1 : 5;
            // where one stands and what one looks at
            int[][] views = switch (room) {
                case "base_floor" -> new int[][]{{6, 5, 2, 5}, {4, 4, 7, 7}};
                case "second_floor_1" -> new int[][]{{7, 7, 2, 4}, {4, 8, 7, 2}};
                case "third_floor_1" -> new int[][]{{5, 9, 2, 5}, {8, 9, 11, 5}};
                default -> new int[][]{{9, 6, 13, 9}, {8, 9, 10, 13}};
            };
            for (int v = 0; v < 2; v++) {
                BlockPos eye = local(t, new BlockPos(views[v][0], floor, views[v][1])), at = local(t, new BlockPos(views[v][2], floor, views[v][3]));
                sink.add(name + "-room-" + room + shown.get(room) + (v == 0 ? "a" : "b"), List.of(END + "tp @s " + (eye.getX() + 0.5) + " " + (eye.getY() + 0.2) + " " + (eye.getZ() + 0.5)
                        + " facing " + (at.getX() + 0.5) + " " + (at.getY() + 0.8) + " " + (at.getZ() + 0.5)), 60, null);
            }
        }
    }

    /** {@code st-ship}: a living city's End Ship of each kind of hold ({@code city/CityShip}) and two dead ones, none made before. */
    static void ships(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale(), dead = 0;
        Set<Integer> living = new HashSet<>();
        var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        Set<BlockPos> seen = new HashSet<>();
        for (int k = 0; k < 90 && (living.size() < 3 || dead < 2); k++) {
            Cluster c = l.cluster(spawn.cell().i() + 3 + k % 6, spawn.cell().j() - 4 + k / 6);
            boolean slain = dead < 2 && k % 2 == 1;
            if (slain) server.submit(() -> io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).setState(c.cell(),
                    io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    the.getGameTime() - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
            else if (living.size() >= 3) continue;
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(c.centerX() * e, 64, c.centerZ() * e), 32, false);
            if (found == null || !seen.add(found.getFirst())) continue;
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) continue;
            for (var p : start.getPieces()) {
                if (!(p instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t)
                        || !((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName().equals("ship")) continue;
                boolean domain = ((io.github.rowena151.endoverhaul.city.CityPiece) p).endoverhaul$cityState() != io.github.rowena151.endoverhaul.city.CityState.DECAYING;
                int cargo = io.github.rowena151.endoverhaul.city.CityShip.cargo(the.getSeed(), t.templatePosition());
                EndOverhaul.LOGGER.info("TOUR a ship with cargo {} (living city: {}) at {}", cargo, domain, t.templatePosition());
                if (domain ? !living.add(cargo) : dead >= 2) continue;
                String name = "st-ship-" + (domain ? "living" + cargo : "dead" + ++dead);
                BlockPos mid = p.getBoundingBox().getCenter();
                EndOverhaul.LOGGER.info("TOUR {}: ship at {}", name, mid);
                sink.add(name + "-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon",
                        "effect give @s minecraft:night_vision infinite 0 true", END + "tp @s " + mid.getX() + " " + (mid.getY() + 20) + " " + mid.getZ()), 300, null);
                ship(t, name, sink);
            }
        }
    }

    /** One of each thing that can stand on a house's roof or a bridge ({@code city/CityTerraces}), in living cities and dead ones. */
    static void roofs(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale();
        var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        Set<BlockPos> seen = new HashSet<>();
        Set<String> shown = new HashSet<>();
        for (int k = 0; k < 24; k++) {
            Cluster c = l.cluster(spawn.cell().i() + 3 + k % 6, spawn.cell().j() - 4 + k / 6);
            if (k % 3 == 2) server.submit(() -> io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).setState(c.cell(),
                    io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    the.getGameTime() - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(c.centerX() * e, 64, c.centerZ() * e), 32, false);
            if (found == null || !seen.add(found.getFirst())) continue;
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) continue;
            boolean there = false;
            for (var p : start.getPieces()) {
                if (!(p instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t)) continue;
                String template = ((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName();
                int kind = io.github.rowena151.endoverhaul.city.CityTerraces.kind(the.getSeed(), template, t.templatePosition());
                boolean living = ((io.github.rowena151.endoverhaul.city.CityPiece) p).endoverhaul$cityState() != io.github.rowena151.endoverhaul.city.CityState.DECAYING;
                String name = "st-roof-" + (living ? "" : "dead-") + template + "-" + kind;
                if (kind < 0 || !shown.add(name)) continue;
                boolean bridge = template.equals("bridge_piece");
                int n = p.getBoundingBox().getXSpan(), m = bridge ? 2 : n / 2;
                BlockPos eye = local(t, bridge ? new BlockPos(9, 6, -5) : new BlockPos(n + 5, 9, n + 7)), at = local(t, new BlockPos(m, 3, m));
                List<String> go = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true"));
                go.add(END + "tp @s " + (eye.getX() + 0.5) + " " + eye.getY() + " " + (eye.getZ() + 0.5) + " facing " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5));
                sink.add(name, go, there ? 160 : 400, null);
                there = true;
            }
        }
    }

    /** An End Ship from both sides and astern, then its deck, cabin and hold ({@code city/CityShip}). */
    private static void ship(net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t, String name, VisualPassTour.Sink sink) {
        Object[][] views = {{"side", -14, 12, 4, 6, 10, 14}, {"bow", 16, 16, -8, 6, 10, 14}, {"astern", 14, 18, 36, 6, 12, 14}, {"deck", 6, 9, 9, 6, 11, 16},
                {"cabin", 7, 7, 21, 3, 7, 24}, {"hold", 6, 4, 19, 6, 5, 7}, {"holdside", 6, 4, 10, 8, 4, 20}};
        for (Object[] v : views) {
            BlockPos eye = local(t, new BlockPos((int) v[1], (int) v[2], (int) v[3])), at = local(t, new BlockPos((int) v[4], (int) v[5], (int) v[6]));
            sink.add(name + "-" + v[0], List.of(END + "tp @s " + (eye.getX() + 0.5) + " " + (eye.getY() - 0.8) + " " + (eye.getZ() + 0.5)
                    + " facing " + (at.getX() + 0.5) + " " + (at.getY() + 0.5) + " " + (at.getZ() + 0.5)), 80, null);
        }
    }

    private static BlockPos local(net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t, BlockPos in) {
        return t.templatePosition().offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.calculateRelativePosition(t.placeSettings(), in));
    }

    /** Logs what the city is made of now (its loaded chunks): how worn, how fallen, how overgrown. */
    private static void census(ServerLevel the, BoundingBox box, String name) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!the.hasChunk(q.getX() >> 4, q.getZ() >> 4)) continue;
            var s = the.getBlockState(q);
            if (s.isAir() || s.is(net.minecraft.world.level.block.Blocks.END_STONE)) continue;
            n.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1, Integer::sum);
        }
        EndOverhaul.LOGGER.info("TOUR {} census: {}", name, n);
    }
}
