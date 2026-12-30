package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyStormConfig;
import io.github.rowena151.endoverhaul.domain.SkyBanks;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyDressing;
import io.github.rowena151.endoverhaul.migration.MigrationMap;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import io.github.rowena151.endoverhaul.skylayer.SkyGreat;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyWays;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.skylayer.SkyObservatory;
import io.github.rowena151.endoverhaul.skylayer.SkyRuins;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes;
import io.github.rowena151.endoverhaul.skylayer.SkyStairs;
import io.github.rowena151.endoverhaul.skylayer.ThermalSync;
import io.github.rowena151.endoverhaul.registry.ModSky;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.SkyHold;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Screenshot stops for the sky layer (docs/22): the High Roost from out in its sky, the Elder Perch and Old Bones,
 * Stormglass on a rim, a Halo and its Fixed Star, a Wyrm Cradle brood rock, a Shoals islet, and the Starveil from below,
 * inside and above. Places come from the layer's own pure maths. Run with {@code scripts/tour.sh skyx} (or
 * {@code skyx-<part>}; setup always runs).
 */
final class SkyLayerTour {
    private SkyLayerTour() {}

    private static MinecraftServer server;
    private static ServerLevel end;
    private static ClusterLattice lat;
    private static SkyLayout.Params p;

    private static void use(MinecraftServer srv) {
        server = srv;
        end = srv.getLevel(Level.END);
        lat = EndLattice.get(srv);
        p = SkyConfig.layout();
    }

    /** Where to stand (x, y, z) and look (x, y, z) in one of the sky biomes: "roost", "halo", "cradle", "moult" or "shoal". */
    static double[] spot(MinecraftServer srv, String biome) {
        use(srv);
        return lifeSpot(biome);
    }

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        use(srv);
        sink.add("skyx-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s minecraft:night_vision"), 40,
                () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                }));
        boolean all = onlys.stream().anyMatch(o -> o.equals("skyx"));
        for (String part : List.of("roost", "perch", "glass", "halo", "cradle", "moult", "shoal", "veil", "thermal", "life", "fly", "carry", "migrate", "storms", "dress", "forms", "deeds", "film", "aerie", "ruins", "ship", "observatory", "great", "stair", "survey", "jump")) {
            String n = "skyx-" + part;
            if (!all && onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            switch (part) {
                case "roost" -> roost(sink);
                case "perch" -> perch(sink);
                case "glass" -> glass(sink);
                case "halo" -> halo(sink);
                case "cradle" -> cradle(sink);
                case "moult" -> moult(sink);
                case "shoal" -> shoal(sink);
                case "veil" -> veil(sink);
                case "thermal" -> thermal(sink);
                case "life" -> life(sink);
                case "fly" -> fly(sink);
                case "carry" -> carry(sink);
                case "migrate" -> migrate(sink);
                case "storms" -> storms(sink);
                case "dress" -> dress(sink);
                case "forms" -> forms(sink);
                case "deeds" -> deeds(sink);
                case "film" -> film(sink);
                case "aerie" -> aerie(sink);
                case "ruins" -> ruins(sink);
                case "ship" -> ship(sink);
                case "observatory" -> observatory(sink);
                case "great" -> great(sink);
                case "stair" -> stair(sink);
                case "survey" -> survey(sink);
                case "jump" -> jumps(sink);
                default -> {}
            }
        }
    }

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void load(double x, double z, int r) {
        for (int cx = ((int) x - r) >> 4; cx <= ((int) x + r) >> 4; cx++)
            for (int cz = ((int) z - r) >> 4; cz <= ((int) z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    private static void eye(double x, double y, double z, double fx, double fy, double fz) {
        double dx = fx - x, dy = fy - y, dz = fz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        player().teleportTo(end, x, y - 1.62, z, yaw, pitch);
        EndOverhaul.LOGGER.info("TOUR skyx eye {} {} {} looking at {} {} {}", (int) x, (int) y, (int) z, (int) fx, (int) fy, (int) fz);
    }

    private static SkyLayout.Roost roost() {
        return SkyLayout.roost(lat, p, lat.cluster(0, 0));
    }

    private static SkyLayout.Crag mainCrag() {
        return roost().crags().get(0);
    }

    // ---- stops ----

    /** The Elder Aerie nearest the first Roost in each of its forms: from the main crag's side, from below, over its arena, and from the core and the vault. */
    private static void aerie(VisualPassTour.Sink sink) {
        for (io.github.rowena151.endoverhaul.skylayer.SkyAerie.Form form : io.github.rowena151.endoverhaul.skylayer.SkyAerie.Form.values()) {
            String n = "skyx-aerie-" + form.name().toLowerCase(java.util.Locale.ROOT).replace("_", "-");
            var at = new java.util.concurrent.atomic.AtomicReference<io.github.rowena151.endoverhaul.skylayer.SkyAerie.Aerie>();
            sink.add(n, List.of(), 520, () -> {
                at.set(lat.clustersAround(0, 0, 4).stream().map(c -> SkyLayout.roost(lat, p, c).aerie()).filter(a -> a != null && a.form() == form)
                        .min(java.util.Comparator.comparingDouble(a -> Math.hypot(a.x(), a.z()))).orElseThrow());
                load(at.get().x(), at.get().z(), 100);
                see(at.get(), 58, 10, 26, 0, -14, 0);
            });
            sink.add(n + "-side", List.of(), 160, () -> see(at.get(), 10, -4, 62, 0, -20, 0));
            sink.add(n + "-low", List.of(), 160, () -> see(at.get(), 48, -52, -36, 0, -24, 0));
            sink.add(n + "-top", List.of(), 160, () -> see(at.get(), 34, 30, 20, 0, 0, 0));
            sink.add(n + "-way", List.of(), 160, () -> {
                int[] d = at.get().door();
                double c = Math.cos(at.get().toward()), s = Math.sin(at.get().toward());
                eye(d[0] + 0.5 + c * 14, d[1] + 5, d[2] + 0.5 + s * 14, at.get().x(), d[1] + 1, at.get().z());
            });
            sink.add(n + "-core", List.of(), 160, () -> {
                int[] c = at.get().core(), v = at.get().vault();
                double dx = c[0] - v[0], dz = c[2] - v[2], d = Math.hypot(dx, dz);
                eye(c[0] + 0.5 + dx / d * 8 - dz / d * 3, c[1] + 4, c[2] + 0.5 + dz / d * 8 + dx / d * 3, v[0] + 0.5, v[1] + 1, v[2] + 0.5);
            });
            sink.add(n + "-vault", List.of(), 160, () -> {
                int[] c = at.get().core(), v = at.get().vault();
                double dx = c[0] - v[0], dz = c[2] - v[2], d = Math.hypot(dx, dz);
                eye(c[0] + 0.5 - dz / d * 4, c[1] + 3, c[2] + 0.5 + dx / d * 4, v[0] + 0.5 - dx / d * 2, v[1] + 3, v[2] + 0.5 - dz / d * 2);
            });
            // each smaller nest or den, from over its middle: found by what lies in it
            for (String what : List.of("vault", "eggs", "urns")) sink.add(n + "-nest-" + what, List.of(), 160, () -> {
                net.minecraft.world.level.block.Block b = what.equals("vault") ? io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get()
                        : what.equals("eggs") ? io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get() : io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get();
                var a = at.get();
                int r = 40;
                for (var q : net.minecraft.core.BlockPos.betweenClosed(a.x() - r, a.base() - 60, a.z() - r, a.x() + r, a.base() + 14, a.z() + r))
                    if (end.getBlockState(q).is(b)) {
                        double dx = a.x() - q.getX(), dz = a.z() - q.getZ(), d = Math.max(1, Math.hypot(dx, dz));
                        eye(q.getX() + 0.5 + dx / d * 5, q.getY() + 2.4, q.getZ() + 0.5 + dz / d * 5, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5);
                        return;
                    }
            });
            // the haulers' yard from off its open side
            sink.add(n + "-yard", List.of(), 160, () -> {
                var a = at.get();
                for (var q : net.minecraft.core.BlockPos.betweenClosed(a.x() - 40, a.base() - 60, a.z() - 40, a.x() + 40, a.base() + 14, a.z() + 40))
                    if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) {
                        double dx = a.x() - q.getX(), dz = a.z() - q.getZ(), d = Math.max(1, Math.hypot(dx, dz));
                        eye(q.getX() + 0.5 - dx / d * 14 - dz / d * 4, q.getY() + 7, q.getZ() + 0.5 - dz / d * 14 + dx / d * 4, q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                        return;
                    }
            });
            sink.add(n + "-out", List.of(), 160, () -> {
                int[] c = at.get().core(), v = at.get().vault();
                eye(v[0] + 0.5 + (c[0] - v[0]) * 0.25, v[1] + 4.1, v[2] + 0.5 + (c[2] - v[2]) * 0.25, c[0] + 0.5, c[1] + 2, c[2] + 0.5);
            });
        }
    }

    /** The nearest Starward Observatory: from off its rings, from under, from over the bowl's broken side, down its stair, and from the core and the vault. */
    private static void observatory(VisualPassTour.Sink sink) {
        String n = "skyx-observatory";
        var at = new java.util.concurrent.atomic.AtomicReference<SkyObservatory.Observatory>();
        sink.add(n, List.of(), 520, () -> {
            SkyLayout.Halo best = null;
            for (int i = -6; i <= 6; i++)
                for (int j = -6; j <= 6; j++) {
                    SkyLayout.Halo h = SkyLayout.halo(lat, p, i, j);
                    if (h != null && (best == null || Math.hypot(h.x(), h.z()) < Math.hypot(best.x(), best.z()))) best = h;
                }
            at.set(SkyObservatory.at(p.observatory(), best));
            load(best.x(), best.z(), 90);
            see(at.get(), 0.5, 52, 16, 0, 0, -4);
        });
        sink.add(n + "-side", List.of(), 160, () -> see(at.get(), 1.9, 34, 12, 0, 0, -4));
        sink.add(n + "-low", List.of(), 160, () -> see(at.get(), 3.6, 42, -40, 0, 0, -10));
        sink.add(n + "-over", List.of(), 160, () -> see(at.get(), -0.6, 23, 14, 0, 0, -14));
        sink.add(n + "-stair", List.of(), 160, () -> see(at.get(), at.get().turn() * -0.12, 21, at.get().from() + 5, at.get().turn() * 0.8, 17, -9));
        sink.add(n + "-core", List.of(), 160, () -> {
            int[] v = at.get().vault();
            eye(at.get().x() + 0.5 - (v[0] - at.get().x()) * 1.1, at.get().y() - 13.5, at.get().z() + 0.5 - (v[2] - at.get().z()) * 1.1, v[0] + 0.5, v[1] + 4, v[2] + 0.5);
        });
        sink.add(n + "-vault", List.of(), 160, () -> {
            int[] v = at.get().vault();
            eye(at.get().x() + 0.5 + (v[0] - at.get().x()) * 0.7, v[1] + 1.6, at.get().z() + 0.5 + (v[2] - at.get().z()) * 0.7, at.get().x() + 0.5, at.get().y() - 14, at.get().z() + 0.5);
        });
        sink.add(n + "-floor", List.of(), 160, () -> see(at.get(), 2.4, 13, -4, 0, 0, -19));
        for (int k = 0; k < 3; k++) {
            int room = k;
            // its side rooms, from the floor before the arch and from inside (one it does not have is its bare flank)
            sink.add(n + "-room" + (k + 1), List.of(), 160, () -> see(at.get(), at.get().cell(room) - at.get().spoke() + 0.35, 6, -14.5, at.get().cell(room) - at.get().spoke(), 17, -16.5));
            sink.add(n + "-room" + (k + 1) + "-in", List.of(), 160, () -> see(at.get(), at.get().cell(room) - at.get().spoke() + 0.08, 13.2, -16.2, at.get().cell(room) - at.get().spoke() - 0.04, 19, -17));
        }
        // the count on the chart room's wall
        sink.add(n + "-count", List.of(), 160, () -> see(at.get(), at.get().cell(0) - at.get().spoke() - 0.14, 16.5, -15.6, at.get().cell(0) - at.get().spoke() + 0.24, 18, -17));
        sink.add(n + "-far", List.of(), 160, () -> see(at.get(), 0.9, 105, 24, 0, 0, 0));
        // A storm drifting through its arena, the eye itself clear of it: the fight must still be seen (look.clouds.nearLand).
        sink.add(n + "-storm", List.of("gamerule doDaylightCycle false"), 160, () -> {
            int[] v = at.get().vault();
            double x = at.get().x() + 0.5 - (v[0] - at.get().x()) * 1.1, y = at.get().y() - 13.5, z = at.get().z() + 0.5 - (v[2] - at.get().z()) * 1.1;
            long now = end.getGameTime(), found = now;
            double most = 0;
            for (long t = now; t < now + 200_000; t += 200) {
                double k = storm(at.get().x(), y, at.get().z(), t) * (1 - storm(x, y, z, t));
                if (k > most) {
                    most = k;
                    found = t;
                }
            }
            if (end.getServer().getWorldData().overworldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) data.setGameTime(found);
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR observatory storm {} at {}", most, found);
            eye(x, y, z, v[0] + 0.5, v[1] + 4, v[2] + 0.5);
        });
    }

    /** How thick the storm is at a spot at world time {@code time}. */
    private static double storm(double x, double y, double z, long time) {
        return Math.max(SkyBanks.density(x, y, z, time, SkyStormConfig.params()), SkyBanks.density(x, y, z, time, SkyStormConfig.seaParams()));
    }

    /** Stands the eye {@code d} from an Observatory's middle at bearing {@code b} off its spoke and {@code h} over the platform, looking at the second such spot. */
    private static void see(SkyObservatory.Observatory o, double b, double d, double h, double b2, double d2, double h2) {
        double p1 = o.spoke() + b, p2 = o.spoke() + b2;
        eye(o.x() + 0.5 + Math.cos(p1) * d, o.y() + h, o.z() + 0.5 + Math.sin(p1) * d, o.x() + 0.5 + Math.cos(p2) * d2, o.y() + h2, o.z() + 0.5 + Math.sin(p2) * d2);
    }

    /** The Torn Tower and the Slipped Mooring nearest the first Eyrie: from their islet, from the far side, from over and under, and from where the loot is. */
    private static void ruins(VisualPassTour.Sink sink) {
        for (SkyRuins.Kind kind : SkyRuins.Kind.values()) {
            if (kind == SkyRuins.Kind.STRANDED_SHIP) continue; // stops of its own, below
            boolean tower = kind == SkyRuins.Kind.TORN_TOWER;
            String n = "skyx-ruins-" + (tower ? "tower" : "mooring");
            var at = new java.util.concurrent.atomic.AtomicReference<SkyRuins.Ruin>();
            sink.add(n, List.of(), 520, () -> {
                List<SkyRuins.Ruin> all = new java.util.ArrayList<>();
                for (int i = -24; i <= 24; i++) for (int j = -24; j <= 24; j++) if (SkyRuins.ruin(lat, p, i, j) != null) all.add(SkyRuins.ruin(lat, p, i, j));
                at.set(all.stream().filter(r -> r.kind() == kind).min(java.util.Comparator.comparingDouble(r -> Math.hypot(r.x(), r.z()))).orElseThrow());
                load(at.get().x(), at.get().z(), 90);
                see(at.get(), 26, 8, 10, 0, tower ? 7 : -6, 0);
            });
            sink.add(n + "-side", List.of(), 160, () -> see(at.get(), 4, tower ? 12 : -14, 34, 0, tower ? 7 : -16, 0));
            sink.add(n + "-back", List.of(), 160, () -> see(at.get(), -26, tower ? 14 : -20, -18, 0, tower ? 8 : -18, 0));
            sink.add(n + "-over", List.of(), 160, () -> see(at.get(), 10, tower ? 26 : 13, -9, 0, tower ? 13 : 0, 0));
            sink.add(n + "-in", List.of(), 160, () -> {
                if (tower) see(at.get(), 2, 2.7, 0, -3, 3.5, 1);
                else see(at.get(), 7, 3, 7, 0, -4, 0);
            });
            sink.add(n + "-end", List.of(), 160, () -> {
                if (tower) see(at.get(), -4, 18, 0, 4, 15, 0);
                else see(at.get(), 9, -(at.get().links() - 1) * 8 + 2, 8, 0, -(at.get().links() - 1) * 8 - 4, 0);
            });
            // the claw marks by the tear and the lost bridge, one on either flank, and the middle floor; or the landing stage from over it
            if (tower) for (int side = -1; side <= 1; side += 2) {
                int c = side;
                sink.add(n + "-flank" + (c < 0 ? 1 : 2), List.of(), 160, () -> see(at.get(), 1, 12, 17 * c, 0, 8, 0));
                sink.add(n + "-floor" + (c < 0 ? 1 : 2), List.of(), 160, () -> see(at.get(), 2.6, 10.4, -1.6 * c, -1.5, 8, 2 * c));
            }
            else sink.add(n + "-stage", List.of(), 160, () -> {
                double c = Math.cos(at.get().star()), s = Math.sin(at.get().star());
                eye(at.get().x() + 0.5 + c * 20 - s * 6, at.get().ground() + 6, at.get().z() + 0.5 + s * 20 + c * 6, at.get().x() + 0.5 + c * 9, at.get().ground(), at.get().z() + 0.5 + s * 9);
            });
            sink.add(n + "-far", List.of(), 160, () -> see(at.get(), 60, 10, 50, 0, 0, 0));
        }
    }

    /** The nearest Stranded Ship: from its islet, all round, from under its stern, at the hole, in its hold, up the steps and in its cabin. */
    private static void ship(VisualPassTour.Sink sink) {
        var at = new java.util.concurrent.atomic.AtomicReference<SkyRuins.Ruin>();
        double[][] eyes = {{26, 9, 6, 0, 6, 0}, {10, 10, 30, 0, 6, 0}, {-28, 14, 14, 0, 7, 0}, {-8, -8, -30, 0, 5, 0}, {20, 8, -26, 0, 6, 0}, {12, 26, 6, 0, 4, 0}, {60, 14, 50, 0, 5, 0}};
        String[] names = {"", "-one", "-back", "-other", "-two", "-over", "-far"};
        for (int k = 0; k < eyes.length; k++) {
            double[] e = eyes[k];
            boolean first = k == 0;
            sink.add("skyx-ship" + names[k], List.of(), first ? 520 : 160, () -> {
                if (first) {
                    List<SkyRuins.Ruin> all = new java.util.ArrayList<>();
                    for (int i = -24; i <= 24; i++) for (int j = -24; j <= 24; j++) if (SkyRuins.ruin(lat, p, i, j) != null) all.add(SkyRuins.ruin(lat, p, i, j));
                    at.set(all.stream().filter(r -> r.kind() == SkyRuins.Kind.STRANDED_SHIP).min(java.util.Comparator.comparingDouble(r -> Math.hypot(r.x(), r.z()))).orElseThrow());
                    load(at.get().x(), at.get().z(), 90);
                }
                see(at.get(), e[0], e[1], e[2], e[3], e[4], e[5]);
            });
        }
        // in the ship's own coordinates: across, up, from the bow
        double[][] in = {{9, 4.6, 12, 2, 4, 15}, {1, 4.7, 17, -1, 4, 8}, {0, 4.7, 11, 0, 6, 20}, {-2, 10, 9, 0, 9, 22}, {0, 7.7, 21, 0, 6.5, 25}};
        String[] rooms = {"-hole", "-hold", "-steps", "-deck", "-cabin"};
        for (int k = 0; k < in.length; k++) {
            double[] e = in[k];
            sink.add("skyx-ship" + rooms[k], List.of(), 160, () -> {
                double[] a = io.github.rowena151.endoverhaul.skylayer.SkyShipwreck.at(at.get(), e[0], e[1], e[2]), b = io.github.rowena151.endoverhaul.skylayer.SkyShipwreck.at(at.get(), e[3], e[4], e[5]);
                eye(a[0], a[1], a[2], b[0], b[1], b[2]);
            });
        }
    }

    /** Stands the eye {@code al} toward its islet from a ruin's middle, {@code h} over its ground and {@code ac} across, looking at the second such spot. */
    private static void see(SkyRuins.Ruin r, double al, double h, double ac, double al2, double h2, double ac2) {
        double c = Math.cos(r.toward()), s = Math.sin(r.toward());
        eye(r.x() + 0.5 + al * c - ac * s, r.ground() + h, r.z() + 0.5 + al * s + ac * c, r.x() + 0.5 + al2 * c - ac2 * s, r.ground() + h2, r.z() + 0.5 + al2 * s + ac2 * c);
    }

    /** Stands the eye {@code al} toward the main crag from the Aerie's middle, {@code h} over its base and {@code ac} across, looking at the second such spot. */
    private static void see(io.github.rowena151.endoverhaul.skylayer.SkyAerie.Aerie a, double al, double h, double ac, double al2, double h2, double ac2) {
        double c = Math.cos(a.toward()), s = Math.sin(a.toward());
        eye(a.x() + al * c - ac * s, a.base() + h, a.z() + al * s + ac * c, a.x() + al2 * c - ac2 * s, a.base() + h2, a.z() + al2 * s + ac2 * c);
    }

    private static void roost(VisualPassTour.Sink sink) {
        sink.add("skyx-roost", List.of(), 520, () -> {
            SkyLayout.Roost r = roost();
            load(r.x(), r.z(), r.radius() + 32);
            SkyLayout.Crag m = mainCrag();
            // from out past the main crag, a little above it, looking back across the Roost
            double a = Math.atan2(m.z() - r.z(), m.x() - r.x());
            eye(m.x() + Math.cos(a) * 90, m.top() + 30, m.z() + Math.sin(a) * 90, r.x(), m.top() - 20, r.z());
        });
        // every crag round the Elder Perch, from over the group's outer side
        sink.add("skyx-roost-all", List.of(), 200, () -> {
            SkyLayout.Roost r = roost();
            double cx = 0, cz = 0;
            for (var c : r.crags()) {
                cx += c.x() / (double) r.crags().size();
                cz += c.z() / (double) r.crags().size();
            }
            SkyLayout.Crag m = mainCrag();
            double a = Math.atan2(m.z() - cz, m.x() - cx) + 0.5;
            eye(m.x() + Math.cos(a) * 60, m.top() + 26, m.z() + Math.sin(a) * 60, cx, m.top() - 12, cz);
        });
        sink.add("skyx-roost-low", List.of(), 140, () -> {
            SkyLayout.Roost r = roost();
            SkyLayout.Crag m = mainCrag();
            double a = Math.atan2(m.z() - r.z(), m.x() - r.x()) + 0.9;
            eye(m.x() + Math.cos(a) * 70, m.top() - 30, m.z() + Math.sin(a) * 70, m.x(), m.top() - 10, m.z());
        });
        sink.add("skyx-bones", List.of(), 140, () -> {
            SkyLayout.Crag m = mainCrag();
            int[] n = roost().nest();
            double sx = Math.signum(m.x() - n[0]), sz = Math.signum(m.z() - n[2]);
            double mx = m.x() + sx * m.radius() * 0.38, mz = m.z() + sz * m.radius() * 0.38;
            eye(mx + sx * 20 + sz * 12, m.top() + 9, mz + sz * 20 + sx * 12, mx, m.top() + 5, mz);
        });
    }

    /** Whether the eye at {@code from} sees {@code to}. */
    private static boolean sees(Vec3 from, Vec3 to) {
        var hit = end.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 1.2;
    }

    /** Stands the eye {@code dist} off and {@code up} over {@code at}, on the bearing that sees it best with room round the camera. */
    private static void best(Vec3 at, double dist, double up) {
        Vec3 pick = at.add(dist, up, 0);
        int score = -1;
        for (int k = 0; k < 24; k++) {
            double a = Math.toRadians(k * 15);
            Vec3 e = at.add(Math.cos(a) * dist, up, Math.sin(a) * dist);
            if (!end.getBlockState(BlockPos.containing(e)).isAir()) continue;
            int n = 0;
            for (double[] o : new double[][] {{0, 0, 0}, {0, 0, 0}, {0, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 0.5, 0}}) if (sees(e, at.add(o[0], o[1], o[2]))) n++;
            for (int j = 0; j < 8; j++) if (sees(e, e.add(Math.cos(j * Math.PI / 4) * 1.5, 0, Math.sin(j * Math.PI / 4) * 1.5))) n++;
            if (n > score) {
                score = n;
                pick = e;
            }
        }
        eye(pick.x, pick.y, pick.z, at.x, at.y, at.z);
    }

    /** The thermals of the first Roost, its dragon living: from 100 blocks off over the veil, down among the deck at its foot, close, and in a fight. */
    // ---- the open air's creatures ----

    /** The middle of clear air beside a Shoals islet, well above it, and the islet itself. */
    private static Vec3 openAir, islet;
    private static List<? extends net.minecraft.world.entity.Entity> shown = List.of();

    private static void findAir() {
        for (int ring = 1; openAir == null && ring < 40; ring++)
            for (int i = -ring; openAir == null && i <= ring; i++)
                for (SkyLayout.Rock k : SkyLayout.shoals(lat, p, i, ring)) {
                    if (k.radius() < 7) continue;
                    islet = new Vec3(k.x(), k.top(), k.z());
                    openAir = islet.add(30, 12, 0);
                    break;
                }
        load(openAir.x, openAir.z, 90);
    }

    private static void clearShown() {
        shown.forEach(net.minecraft.world.entity.Entity::discard);
        shown = List.of();
    }

    /** Stands the eye {@code dist} from the middle of what is shown, across its way, with the islet behind if it can. */
    private static void frame(double dist, double up, double turn) {
        Vec3 c = Vec3.ZERO;
        for (var e : shown) c = c.add(e.getBoundingBox().getCenter());
        c = c.scale(1.0 / shown.size());
        Vec3 off = c.subtract(islet).multiply(1, 0, 1).normalize().yRot((float) turn).scale(dist);
        eye(c.x + off.x, c.y + up, c.z + off.z, c.x, c.y, c.z);
        EndOverhaul.LOGGER.info("TOUR skyx {} of {} alive round {}", shown.stream().filter(net.minecraft.world.entity.Entity::isAlive).count(), shown.size(), c);
    }

    private static void group(VisualPassTour.Sink sink, String name, java.util.function.Supplier<List<? extends net.minecraft.world.entity.Entity>> make, double near, double far) {
        sink.add(name + "-go", List.of(), 260, () -> {
            findAir();
            clearShown();
            eye(openAir.x + far, openAir.y + 6, openAir.z, openAir.x, openAir.y, openAir.z);
            shown = make.get();
        });
        sink.add(name, List.of(), 8, () -> frame(far, 4, 0.3));
        sink.add(name + "-near", List.of(), 8, () -> frame(near, 1, -0.8));
        sink.add(name + "-over", List.of(), 8, () -> frame(far * 0.3, far, 0.3));
        sink.add(name + "-under", List.of(), 8, () -> frame(near, -near * 0.8, 1.2));
    }

    private static void fly(VisualPassTour.Sink sink) {
        group(sink, "skyx-fly-rays", () -> io.github.rowena151.endoverhaul.skylife.Skyfish.place(end, io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get(),
                io.github.rowena151.endoverhaul.skylife.Skyfish.Species.SKYRAY, openAir, 15), 9, 22);
        // the pack from straight above, along its round
        for (int i = 1; i <= 6; i++) sink.add("skyx-fly-rays-pack-" + i, List.of(), 25, () -> frame(1, 24, 0));
        group(sink, "skyx-fly-moons", () -> io.github.rowena151.endoverhaul.skylife.Skyfish.place(end, io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get(),
                io.github.rowena151.endoverhaul.skylife.Skyfish.Species.MOONFISH, openAir, 12), 5, 13);
        group(sink, "skyx-fly-lances", () -> Skyfish.place(end, Skyfish.type(Skyfish.Species.SKYLANCE), Skyfish.Species.SKYLANCE, openAir, 10), 5, 13);
        group(sink, "skyx-fly-gloams", () -> Skyfish.place(end, Skyfish.type(Skyfish.Species.GLOAMFISH), Skyfish.Species.GLOAMFISH, openAir, 10), 4, 11);
        group(sink, "skyx-fly-eyes", () -> io.github.rowena151.endoverhaul.skylife.SkyFlyers.flock(end, openAir, 6), 7, 15);
        group(sink, "skyx-fly-wisps", () -> io.github.rowena151.endoverhaul.skylife.SkyFlyers.drift(end, openAir, 10, 2), 16, 32);
        for (String at : List.of("call", "drift", "ride")) {
            sink.add("skyx-fly-lith-" + at + "-go", at.equals("ride") ? List.of("gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true") : List.of(), 160, () -> {
                clearShown();
                lith(at);
            });
            // it drifts on while its chunks reach the client: aim again
            if (!at.equals("ride")) sink.add("skyx-fly-lith-" + at, List.of(), 8, () -> aimAtLith(14));
        }
        sink.add("skyx-fly-end", List.of("gamemode spectator @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON)));
    }

    /** A glider among Skyrays, among Moonfish, and off a giant Puffwisp, seen from behind with the HUD on. */
    private static void carry(VisualPassTour.Sink sink) {
        sink.add("skyx-carry-go", List.of("gamemode survival @s", "item replace entity @s armor.chest with minecraft:elytra", "effect give @s minecraft:resistance infinite 4 true",
                "advancement grant @s only minecraft:end/kill_dragon"), 200, () -> {
            findAir();
            clearShown();
            player().setNoGravity(true);
            eye(openAir.x, openAir.y, openAir.z, openAir.x + 20, openAir.y, openAir.z);
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
                Minecraft.getInstance().options.hideGui = false;
            });
        });
        for (String what : List.of("rays", "moons", "bounce")) {
            sink.add("skyx-carry-" + what + "-wait", List.of("effect clear @s"), 100, () -> {
                clearShown();
                player().setNoGravity(true);
                boolean bounce = what.equals("bounce");
                eye(openAir.x - (bounce ? 24 : 0), openAir.y + (bounce ? 6 : 0), openAir.z, openAir.x + 40, openAir.y, openAir.z);
                shown = switch (what) {
                    case "rays" -> Skyfish.place(end, Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, openAir, 15);
                    case "moons" -> Skyfish.place(end, Skyfish.type(Skyfish.Species.MOONFISH), Skyfish.Species.MOONFISH, openAir, 12);
                    default -> io.github.rowena151.endoverhaul.skylife.SkyFlyers.drift(end, openAir, 9, 1);
                };
            });
            sink.add("skyx-carry-" + what, List.of(), 5, () -> {
                Vec3 at = shown.get(0).position(), way = shown.get(0).getDeltaMovement();
                if (what.equals("bounce")) eye(at.x - 14, shown.get(0).getY(0.8), at.z, at.x + 10, shown.get(0).getY(0.7), at.z);
                else {
                    at = at.subtract(way.normalize().scale(what.equals("rays") ? 7 : 2)).add(0, 0.8, 0);
                    eye(at.x, at.y, at.z, at.x + way.x * 40, at.y + 1, at.z + way.z * 40);
                }
                player().setNoGravity(false);
                player().startFallFlying();
            });
            // the push once the move there has reached the client, which stops it
            sink.add("skyx-carry-" + what + "-off", List.of(), 8, () -> {
                double push = what.equals("bounce") ? 1 : 0.4;
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().player.setDeltaMovement(Minecraft.getInstance().player.getLookAngle().scale(push)));
            });
            for (int i = 1; i <= (what.equals("bounce") ? 7 : 3); i++) sink.add("skyx-carry-" + what + "-" + i, List.of(), 8, () -> EndOverhaul.LOGGER.info("TOUR skyx carry {}: y {} gliding {} speed {} effects {}", what, (int) player().getY(),
                    player().isFallFlying(), player().getKnownMovement(), player().getActiveEffects()));
        }
        sink.add("skyx-carry-end", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> {
            player().setNoGravity(false);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        });
    }

    /** What the camera of {@link #film} turns after, a little late, as a person watching would; null: it stands still. */
    private static volatile Vec3 gaze;
    private static boolean panning;
    /** Whether {@link #gaze} goes along with the skyfish about. */
    private static volatile boolean following;

    private static void pan(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (gaze == null || mc.level == null) return;
        Vec3 c = Vec3.ZERO;
        int n = 0;
        if (following) for (Skyfish f : mc.level.getEntitiesOfClass(Skyfish.class, net.minecraft.world.phys.AABB.ofSize(openAir, 90, 60, 90))) {
            c = c.add(f.getPosition((float) e.getPartialTick()));
            n++;
        }
        if (n > 0) gaze = gaze.lerp(c.scale(1.0 / n), 0.15);
        // From behind a glider it looks past them, wherever they go.
        boolean behind = mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK && mc.player != null;
        Vec3 d = gaze.subtract(behind ? mc.player.getEyePosition((float) e.getPartialTick()) : e.getCamera().getPosition());
        e.setYaw((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        e.setPitch((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    /** One shot of the film: {@code ready} sets it up, {@code go} starts what moves, and the camera rolls for {@code ticks}. */
    private static void shot(VisualPassTour.Sink sink, String name, int settle, int ticks, Runnable ready, Runnable go) {
        String n = "skyx-film-" + name;
        sink.add(n + "-set", List.of("tick rate 20", "effect clear @s"), settle, () -> {
            FilmTour.cut();
            gaze = null;
            following = false;
            clearShown();
            ready.run();
        });
        sink.add(n + "-slow", List.of("tick rate 3"), 4, go);
        sink.add(n, List.of(), ticks, () -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.getChat().clearMessages(false));
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().getToasts().clear());
            FilmTour.roll("sky-" + name);
            later.run();
            later = () -> {};
        });
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void glide(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        player().setNoGravity(!on);
        if (on) player().startFallFlying();
        mc.execute(() -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = false;
        });
    }

    private static void push(double speed) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.player.setDeltaMovement(mc.player.getLookAngle().scale(speed)));
    }

    /** Films the sky's packs, what they do for a glider, a giant's bounce and the storm sea, for ffmpeg to join: run-tour/film/sky-*. */
    private static void film(VisualPassTour.Sink sink) {
        FilmTour.ownCamera();
        if (!panning) {
            panning = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(SkyLayerTour::pan);
        }
        sink.add("skyx-film-go", List.of("advancement grant @s only minecraft:end/kill_dragon"), 200, () -> {
            findAir();
            eye(openAir.x, openAir.y, openAir.z, openAir.x + 20, openAir.y, openAir.z);
        });
        java.util.function.Supplier<List<Skyfish>> rays = () -> Skyfish.place(end, Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, openAir, 15);
        shot(sink, "pack", 260, 150, () -> {
            shown = rays.get();
            eye(openAir.x + 4, openAir.y + 9, openAir.z + 26, openAir.x, openAir.y, openAir.z);
        }, () -> {
            gaze = openAir;
            following = true;
        });
        shot(sink, "above", 260, 130, () -> {
            shown = rays.get();
            eye(openAir.x + 1, openAir.y + 24, openAir.z, openAir.x, openAir.y, openAir.z);
        }, () -> {});
        sink.add("skyx-film-wings", List.of("gamemode survival @s", "item replace entity @s armor.chest with minecraft:elytra", "effect give @s minecraft:resistance infinite 4 true"), 20, () -> {
            player().setNoGravity(true);
            glide(false);
        });
        for (boolean ray : new boolean[] {true, false})
            shot(sink, ray ? "slipstream" : "buoyancy", 100, 120, () -> {
                glide(false);
                shown = ray ? rays.get() : Skyfish.place(end, Skyfish.type(Skyfish.Species.MOONFISH), Skyfish.Species.MOONFISH, openAir, 12);
                eye(openAir.x, openAir.y, openAir.z, openAir.x + 40, openAir.y, openAir.z);
            }, () -> {
                Vec3 at = shown.get(0).position(), way = shown.get(0).getDeltaMovement();
                at = at.subtract(way.normalize().scale(ray ? 14 : 5)).add(0, 0.8, 0);
                eye(at.x, at.y, at.z, at.x + way.x * 40, at.y + 1, at.z + way.z * 40);
                glide(true);
                later = () -> push(0.4);
            });
        shot(sink, "bounce", 100, 110, () -> {
            glide(false);
            eye(openAir.x - 30, openAir.y + 6, openAir.z, openAir.x + 40, openAir.y, openAir.z);
            shown = io.github.rowena151.endoverhaul.skylife.SkyFlyers.drift(end, openAir, 9, 1);
            ((net.minecraft.world.entity.Mob) shown.get(0)).setNoAi(true);
        }, () -> {
            var giant = shown.get(0);
            eye(giant.getX() - 26, giant.getY(1), giant.getZ() + 2.5, giant.getX(), giant.getY(0.8), giant.getZ() + 2.5);
            gaze = giant.position().add(0, giant.getBbHeight() * 0.6, 0);
            glide(true);
            later = () -> push(1);
        });
        shot(sink, "storm", 60, 170, () -> {
            glide(false);
            eye(openAir.x, openAir.y + 45, openAir.z, openAir.x + 40, openAir.y + 30, openAir.z + 30);
        }, () -> {
            glide(true);
            later = () -> push(1.1);
        });
        sink.add("skyx-film-end", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> {
            gaze = null;
            clearShown();
            player().setNoGravity(false);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        });
    }

    /** Run as the camera starts to roll: a push given with a move is lost when the move reaches the client. */
    private static Runnable later = () -> {};

    // ---- migration ----

    private static MigrationRoute road;
    private static double roadAt;

    /** A route of kind {@code k} near the middle of the map, and the place on it with the most islets round it. */
    private static void findRoad(MigrationMap.Kind k) {
        MigrationMap map = Migrations.map(end);
        road = null;
        for (int i = 0; road == null && i < 40; i++)
            road = map.plan(k == MigrationMap.Kind.FLYWAY ? new MigrationMap.Key(k, 0, 1, i) : k == MigrationMap.Kind.CLIMB ? new MigrationMap.Key(k, 0, 1, i) : new MigrationMap.Key(k, 0, 4 + i, 3));
        int best = -1;
        for (int n = 10; n < 90; n++) {
            double[] at = road.point(n / 100.0);
            // over a shoal, for an undertow: where it runs highest
            int here = k.deep() ? (int) at[1] + 100 : SkyLayout.landmarks(lat, p, at[0], at[2], 90).size();
            if (here <= best) continue;
            best = here;
            roadAt = n / 100.0;
        }
        Vec3 at = Migrations.vec(road.point(roadAt));
        load(at.x, at.z, 110);
        int blocked = 0;
        for (double d = 0; d < road.length(); d += 2) {
            Vec3 q = Migrations.vec(road.point(d / road.length()));
            if (q.distanceTo(at) < 110 && !end.getBlockState(BlockPos.containing(q)).getCollisionShape(end, BlockPos.containing(q)).isEmpty()) blocked++;
        }
        EndOverhaul.LOGGER.info("TOUR skyx {} runs through {} solid blocks near its place", k, blocked);
        EndOverhaul.LOGGER.info("TOUR skyx {} {} blocks long, at {} with {} islands by", k, (int) road.length(), at, best);
    }

    /** The eye {@code back} blocks down the route from its place, {@code side} off it and {@code up} over it, looking {@code ahead} blocks on along it. */
    private static void byRoad(double back, double side, double up, double ahead) {
        Vec3 at = Migrations.vec(road.point(roadAt - back / road.length())), to = Migrations.vec(road.point(roadAt + ahead / road.length()));
        double[] h = road.heading(roadAt - back / road.length());
        Vec3 e = at.add(-h[2] * side, up, h[0] * side);
        eye(e.x, e.y, e.z, to.x, to.y, to.z);
    }

    private static void herd(MigrationMap.Kind k) {
        clearShown();
        Skyfish.Species s = Migrations.species(k);
        MigrationRoute r = road;
        double pace = io.github.rowena151.endoverhaul.config.MigrationConfig.lane(k).pace();
        shown = Skyfish.migrate(end, s, leg -> r, roadAt - 8 / r.length(), pace, k == MigrationMap.Kind.FLYWAY ? 24 : 12);
    }

    private static void use(boolean down) {
        Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), down));
    }

    private static void migrate(VisualPassTour.Sink sink) {
        for (MigrationMap.Kind k : MigrationMap.Kind.values()) {
            String n = "skyx-migrate-" + k.name().toLowerCase(java.util.Locale.ROOT);
            sink.add(n + "-go", List.of(), 300, () -> {
                MigrationView.sightForTour = true;
                findRoad(k);
                byRoad(10, 46, -16, 14);
            });
            sink.add(n + "-eye", List.of(), 30, () -> {
                MigrationView.sightForTour = false;
                byRoad(6, 5, 2, 14);
            });
            sink.add(n + "-eye-far", List.of(), 30, () -> byRoad(10, 46, 6, 14));
            // the same through a First-sight spyglass, raised as a player raises it
            sink.add(n + "-glass", List.of("gamemode creative @s", "item replace entity @s weapon.mainhand with minecraft:spyglass[minecraft:enchantments={levels:{\"endoverhaul:first_sight\":1}}]"), 40, () -> {
                byRoad(10, 46, 6, 14);
                player().getAbilities().flying = true;
                player().onUpdateAbilities();
                use(true);
            });
            sink.add(n + "-glass-end", List.of("gamemode spectator @s", "item replace entity @s weapon.mainhand with minecraft:air"), 5, () -> use(false));
            sink.add(n + "-herd", List.of(), 40, () -> {
                MigrationView.sightForTour = true;
                herd(k);
            });
            sink.add(n + "-side", List.of(), 30, () -> byRoad(-8, 22, 3, 14));
            sink.add(n + "-along", List.of(), 30, () -> byRoad(22, 2, 3, 40));
            sink.add(n + "-far", List.of(), 60, () -> byRoad(30, 95, 10, 20));
        }
        sink.add("skyx-migrate-ride-go", List.of("gamemode survival @s", "item replace entity @s armor.chest with minecraft:elytra", "effect give @s minecraft:resistance infinite 4 true",
                "advancement grant @s only minecraft:end/kill_dragon"), 200, () -> {
            clearShown();
            findRoad(MigrationMap.Kind.FLYWAY);
            roadAt = 0.3;
            byRoad(0, 0, 0, 20);
            player().setNoGravity(true);
            MigrationView.sightForTour = false; // as a player rides, by eye
        });
        sink.add("skyx-migrate-ride", List.of(), 40, () -> {
            byRoad(0, 0, 0, 20);
            player().setNoGravity(false);
            player().startFallFlying();
            herd(MigrationMap.Kind.FLYWAY);
        });
        for (int i = 1; i <= 4; i++) {
            String n = "skyx-migrate-ride-" + i;
            sink.add(n, List.of(), 60, () -> {
                MigrationRoute.Near at = road.near(player().getX(), player().getY(), player().getZ());
                double[] h = road.heading(at.along());
                EndOverhaul.LOGGER.info("TOUR skyx ride: {} blocks along, {} off the middle, gliding {}, speed {}, rays within 12: {}", (int) ((at.along() - 0.3) * road.length()),
                        Math.round(at.distance() * 10) / 10.0, player().isFallFlying(), Math.round(player().getKnownMovement().length() * 100) / 100.0,
                        end.getEntitiesOfClass(Skyfish.class, player().getBoundingBox().inflate(12)).size());
                // steer as a player would: look down the route
                Minecraft.getInstance().execute(() -> {
                    var me = Minecraft.getInstance().player;
                    me.setYRot((float) Math.toDegrees(Math.atan2(-h[0], h[2])));
                    me.setXRot(0);
                });
            });
        }
        // Down: let go from high over an undertow with no Elytra, caught, carried, and let down.
        sink.add("skyx-migrate-fall-go", List.of("gamemode survival @s", "item replace entity @s armor.chest with minecraft:air", "effect clear @s", "advancement grant @s only minecraft:end/kill_dragon",
                "difficulty peaceful"), 200, () -> {
            clearShown();
            findRoad(MigrationMap.Kind.UNDERTOW);
            roadAt = 0.85; // a little before its shoal
            byRoad(0, 0, 40, 20);
            player().setNoGravity(true);
        });
        sink.add("skyx-migrate-fall", List.of(), 40, () -> {
            byRoad(0, 0, 40, 20);
            player().setNoGravity(false);
            MigrationView.sightForTour = false;
            herd(MigrationMap.Kind.UNDERTOW);
        });
        for (int i = 1; i <= 7; i++) {
            boolean last = i == 7, jump = i == 5 || i == 6; // on the shoal: jumping must not sweep them off
            sink.add("skyx-migrate-fall-" + i, List.of(), 60, () -> {
                MigrationRoute.Near at = road.near(player().getX(), player().getY(), player().getZ());
                double[] h = road.heading(at.along());
                EndOverhaul.LOGGER.info("TOUR skyx fall: at {}, {} along, {} off the middle, moving {}, health {}, ground {}, fish within 12: {}", player().position(), Math.round(at.along() * 100) / 100.0,
                        Math.round(at.distance() * 10) / 10.0, player().getKnownMovement(), player().getHealth(), player().onGround(), end.getEntitiesOfClass(Skyfish.class, player().getBoundingBox().inflate(12)).size());
                Minecraft.getInstance().execute(() -> {
                    var me = Minecraft.getInstance().player;
                    me.setYRot((float) Math.toDegrees(Math.atan2(-h[0], h[2])));
                    me.setXRot(5);
                    Minecraft.getInstance().options.keyJump.setDown(jump);
                    Minecraft.getInstance().options.keyShift.setDown(!last && !jump && (at.along() > 0.96 || at.along() < 0.2));
                });
            });
        }
        sink.add("skyx-migrate-end", List.of("gamemode spectator @s", "difficulty normal"), 5, SkyLayerTour::clearShown);
    }

    private static io.github.rowena151.endoverhaul.lith.LithLanes.Lane wanderer;

    private static void lith(String how) {
        var params = io.github.rowena151.endoverhaul.lith.LithManager.routeParams(end);
        for (int i = 0; wanderer == null && i < 12; i++) {
            var route = io.github.rowena151.endoverhaul.lith.SkyRoutes.plan(lat, p, params, 3 + i, 2);
            if (route != null) wanderer = io.github.rowena151.endoverhaul.lith.LithManager.addWanderer(end, io.github.rowena151.endoverhaul.lith.LithLanes.cellKey(3 + i, 2), route);
        }
        var route = wanderer.route;
        double speed = io.github.rowena151.endoverhaul.config.SkyFlyersConfig.lithSpeed();
        long pause = io.github.rowena151.endoverhaul.config.SkyFlyersConfig.lithPause(), cross = io.github.rowena151.endoverhaul.lith.LithPath.crossTicks(route.length(), speed);
        // The clock: at its first call, or some way past it.
        double share = route.stops().get(0).at() / (double) route.points().length;
        long clock = Math.round(share * cross) + (how.equals("call") ? 5 : pause + (how.equals("drift") ? 100 : 60));
        wanderer.held = end.getGameTime() - clock;
        Vec3 at = io.github.rowena151.endoverhaul.lith.Lith.where(wanderer, end.getGameTime());
        load(at.x, at.z, 64);
        var s = route.stops().get(0);
        Vec3 land = new Vec3(s.x(), s.y(), s.z());
        EndOverhaul.LOGGER.info("TOUR skyx Lith loop {} blocks round, {} stops; at {}, landing {}", (int) route.length(), route.stops().size(), at, land);
        aimAtLith(14);
        if (wanderer.entity == null || end.getEntity(wanderer.entity) == null) io.github.rowena151.endoverhaul.lith.LithManager.spawn(end, wanderer, end.getGameTime(), false);
        if (how.equals("ride")) {
            var l = wanderer.entity == null ? null : end.getEntity(wanderer.entity);
            if (l != null) {
                player().teleportTo(end, at.x, at.y + 2, at.z, 0, 20);
                player().startRiding(l, true);
            }
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
        }
    }

    /** Stands the eye off the wanderer's side, on the side away from the island it called at. */
    private static void aimAtLith(double dist) {
        Vec3 at = io.github.rowena151.endoverhaul.lith.Lith.where(wanderer, end.getGameTime());
        var s = wanderer.route.stops().get(0);
        Vec3 out = at.subtract(s.x(), s.y(), s.z()).multiply(1, 0, 1).normalize();
        Vec3 cam = at.add(out.yRot(0.9F).scale(dist)).add(0, 6, 0);
        eye(cam.x, cam.y, cam.z, at.x, at.y + 1, at.z);
        EndOverhaul.LOGGER.info("TOUR skyx Lith {} at {}", wanderer.entity == null ? null : end.getEntity(wanderer.entity), at);
    }

    private static void logRide(String when) {
        var q = player();
        EndOverhaul.LOGGER.info("TOUR thermal {} y={} ground={} health={} effects={}", when, q.getY(), q.onGround(), q.getHealth(), q.getActiveEffects());
    }

    private static void thermal(VisualPassTour.Sink sink) {
        SkyLayout.Roost r = roost();
        if (r.thermals().isEmpty()) return;
        int[] t = r.thermals().get(0);
        var cell = lat.cluster(0, 0).cell();
        double a = Math.atan2(r.z() - t[1], r.x() - t[0]); // toward the Eyrie: open sky
        sink.add("skyx-thermal-far", List.of("endoverhaul domain set " + cell.i() + " " + cell.j() + " active"), 400, () -> {
            load(t[0], t[1], 100);
            eye(t[0] + Math.cos(a) * 100, t[2] - 20, t[1] + Math.sin(a) * 100, t[0], t[2] - 34, t[1]);
        });
        sink.add("skyx-thermal-foot", List.of(), 140, () -> eye(t[0] + Math.cos(a) * 34, SkyConfig.thermalBottom() + 16, t[1] + Math.sin(a) * 34, t[0], SkyConfig.thermalBottom() + 8, t[1]));
        sink.add("skyx-thermal-ground", List.of(), 140, () -> eye(t[0] + Math.cos(a) * 70, 110, t[1] + Math.sin(a) * 70, t[0], SkyConfig.thermalBottom() + 10, t[1]));
        sink.add("skyx-thermal-near", List.of(), 140, () -> eye(t[0] + Math.cos(a) * 14, t[2] - 12, t[1] + Math.sin(a) * 14, t[0], t[2] - 8, t[1]));
        sink.add("skyx-thermal-inside", List.of(), 100, () -> eye(t[0] + 0.5, t[2] - 40, t[1] + 0.5, t[0] + 0.5 + Math.cos(a) * 10, t[2] - 36, t[1] + 0.5 + Math.sin(a) * 10));
        // as it looks while the dragon fights (told to the client by hand: no fight is staged)
        sink.add("skyx-thermal-fight", List.of(), 60, () -> {
            var v = ThermalSync.client;
            ThermalSync.client = new ThermalSync.View(v.columns(), true);
            eye(t[0] + Math.cos(a) * 40, t[2] - 30, t[1] + Math.sin(a) * 40, t[0], t[2] - 30, t[1]);
        });
        // riding one, as the gallery's shot: a player in survival whose sky is open
        sink.add("skyx-thermal-ride", List.of("gamemode survival @s", "advancement grant @s only minecraft:end/kill_dragon", "effect give @s minecraft:resistance infinite 4 true"), 72, () -> {
            ThermalSync.client = new ThermalSync.View(ThermalSync.client.columns(), false);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
            double b = a + Math.PI + 0.6;
            eye(t[0] + 0.5, t[2] - 44, t[1] + 0.5, t[0] + 0.5 + Math.cos(b) * 10, t[2] - 42, t[1] + 0.5 + Math.sin(b) * 10);
        });
        sink.add("skyx-thermal-ride-top", List.of("attribute @s minecraft:generic.max_health base set 20"), 60, () -> logRide("up"));
        // the dragon hurt: its thermals let go, and Slow Falling brings the rider down all the way
        sink.add("skyx-thermal-down", List.of("effect clear @s minecraft:resistance"), 120, () -> {
            var d = io.github.rowena151.endoverhaul.dragon.ClusterFights.find(end, cell);
            EndOverhaul.LOGGER.info("TOUR skyx thermal dragon {}", d);
            if (d != null) d.setLastHurtByMob(player());
            double b = a + Math.PI + 0.6;
            eye(t[0] + 0.5, t[2] - 30, t[1] + 0.5, t[0] + 0.5 + Math.cos(b) * 10, t[2] - 32, t[1] + 0.5 + Math.sin(b) * 10);
        });
        for (int i = 1; i <= 4; i++) {
            String n = String.valueOf(i);
            sink.add("skyx-thermal-down-" + n, List.of(), 160, () -> logRide("down " + n));
        }
        sink.add("skyx-thermal-end", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> Minecraft.getInstance().execute(() ->
                Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON)));
    }

    // ---- the dragons' sky ----

    /**
     * Who lives in each sky biome, as a player finds it: they stand there a while with natural spawning on, then look at
     * the nearest dragon from where they are, at it from close by, and at the nearest Wyrm. Last, one on the Elder Perch.
     */
    private static void life(VisualPassTour.Sink sink) {
        sink.add("skyx-life-go", List.of("gamemode creative @s", "gamerule doMobSpawning true"), 20, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        for (String biome : List.of("roost", "halo", "cradle", "moult", "shoal")) {
            String n = "skyx-life-" + biome;
            sink.add(n, List.of(), 900, () -> {
                double[] at = lifeSpot(biome);
                load(at[0], at[2], 160);
                player().getAbilities().flying = true;
                player().onUpdateAbilities();
                eye(at[0], at[1], at[2], at[3], at[4], at[5]);
            });
            sink.add(n + "-view", List.of(), 10, () -> {
                tally(biome);
                var d = nearest(ModSkyLife.SKY_DRAGON.get());
                Vec3 e = player().getEyePosition();
                if (d != null) eye(e.x, e.y, e.z, d.getX(), d.getY() + 1, d.getZ());
            });
            sink.add(n + "-dragon", List.of(), 10, () -> beside(nearest(ModSkyLife.SKY_DRAGON.get()), 22, 4));
            sink.add(n + "-wyrm", List.of(), 10, () -> beside(nearest(ModWyrms.WYRM.get()), 7, 2));
            sink.add(n + "-crab", List.of(), 40, () -> beside(nearest(io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get()), 4.5, 4));
        }
        sink.add("skyx-life-perch", List.of(), 700, () -> {
            int[] n = roost().nest();
            load(n[0], n[2], 160);
            eye(n[0] + 30, n[1] + 9, n[2] + 24, n[0], n[1] + 2, n[2]);
            SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(end);
            d.moveTo(n[0] + 40, n[1] + 20, n[2] - 30, 0, 0);
            d.keepTo(new BlockPos(n[0], n[1], n[2]), SkyLayout.NEST);
            end.addFreshEntity(d);
            d.comeDown(end);
        });
        sink.add("skyx-life-perch-close", List.of(), 60, () -> {
            int[] n = roost().nest();
            eye(n[0] + 13, n[1] + 6, n[2] + 11, n[0], n[1] + 3, n[2]);
        });
        sink.add("skyx-life-end", List.of("gamemode spectator @s", "gamerule doMobSpawning false"), 5, () -> {});
    }

    /** Where a player stands in a sky biome (x, y, z) and what they look at. */
    private static double[] lifeSpot(String biome) {
        switch (biome) {
            case "roost" -> {
                SkyLayout.Roost r = roost();
                SkyLayout.Crag m = mainCrag();
                double a = Math.atan2(m.z() - r.z(), m.x() - r.x());
                return new double[] {m.x() + Math.cos(a) * 60, m.top() + 14, m.z() + Math.sin(a) * 60, r.x(), m.top() + 6, r.z()};
            }
            case "halo" -> {
                SkyLayout.Halo h = nearHalo();
                return new double[] {h.x() + 54, h.y() + 14, h.z() + 36, h.x(), h.y() + 6, h.z()};
            }
            case "moult" -> {
                SkyMoult.Moult m = nearMoult();
                int[] s = m.seats().get(0), j = m.jaws();
                return new double[] {s[0], s[1] + 6, s[2], j[0], j[1], j[2]};
            }
            default -> {
                SkyLayout.Rock k = find(biome.equals("cradle"));
                return new double[] {k.x() + k.radius() + 16, k.top() + 6, k.z() + k.radius() + 10, k.x(), k.top() + 4, k.z()};
            }
        }
    }

    private static <T extends Entity> T nearest(EntityType<T> type) {
        T best = null;
        for (T e : end.getEntities(type, e -> SkyHold.inSky(end, e.position()))) if (best == null || e.distanceToSqr(player()) < best.distanceToSqr(player())) best = e;
        return best;
    }

    private static void tally(String biome) {
        for (var lane : io.github.rowena151.endoverhaul.lith.LithLanes.get(end).near(player().getX(), player().getZ(), 200))
            if (lane.wanders()) EndOverhaul.LOGGER.info("TOUR skyx life {} loop: its Lith {} off, its nearest point {} off", biome, (int) io.github.rowena151.endoverhaul.lith.Lith.where(lane, end.getGameTime()).distanceTo(player().position()),
                    (int) java.util.Arrays.stream(lane.route.points()).mapToDouble(q -> new Vec3(q[0], q[1], q[2]).distanceTo(player().position())).min().orElse(-1));
        for (EntityType<?> t : List.of(ModSkyLife.SKY_DRAGON.get(), ModWyrms.WYRM.get(), io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get(),
                io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get(), io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get(), io.github.rowena151.endoverhaul.registry.ModOnlookers.ONLOOKER.get(),
                io.github.rowena151.endoverhaul.registry.ModPuffwisps.PUFFWISP.get(), io.github.rowena151.endoverhaul.registry.ModLith.LITH.get(), io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get()))
            EndOverhaul.LOGGER.info("TOUR skyx life {} {}: {}", biome, EntityType.getKey(t), end.getEntities(t, e -> SkyHold.inSky(end, e.position())).stream()
                    .map(e -> (int) e.distanceTo(player()) + " off at y " + (int) e.getY() + (e instanceof SkyDragon d ? " mode " + d.mode() : "") + " v " + String.format("%.2f", e.getDeltaMovement().length())).toList());
    }

    /** Stands the eye off {@code e}'s forward quarter, a little ahead of where it is going. */
    private static void beside(Entity e, double off, double up) {
        if (e == null) return;
        Vec3 at = e.position().add(e.getDeltaMovement().scale(9)).add(0, e.getBbHeight() * 0.5, 0);
        double a = Math.toRadians(e.getYRot() + 90 + 50);
        eye(at.x + Math.cos(a) * off, at.y + up, at.z + Math.sin(a) * off, at.x, at.y, at.z);
    }

    private static void perch(VisualPassTour.Sink sink) {
        sink.add("skyx-perch", List.of(), 260, () -> {
            SkyLayout.Crag m = mainCrag();
            int[] n = roost().nest();
            load(m.x(), m.z(), 48);
            eye(m.x() + m.radius() * 1.3, m.top() + 12, m.z() - m.radius() * 1.1, n[0], m.top() + 12, n[2]);
        });
        sink.add("skyx-nest", List.of(), 120, () -> {
            int[] n = roost().nest();
            eye(n[0] + 9, n[1] + 7, n[2] + 6, n[0], n[1], n[2]);
        });
    }

    private static void glass(VisualPassTour.Sink sink) {
        sink.add("skyx-glass", List.of(), 220, () -> {
            SkyLayout.Roost r = roost();
            SkyLayout.Crag g = r.crags().size() > 1 ? r.crags().get(1) : mainCrag();
            load(g.x(), g.z(), 32);
            // the windward rim, from just over the crag's middle
            double wx = g.x() + Math.cos(r.wind()) * g.radius() * 0.8, wz = g.z() + Math.sin(r.wind()) * g.radius() * 0.8;
            eye(g.x() - Math.cos(r.wind()) * 4, g.top() + 9, g.z() - Math.sin(r.wind()) * 4, wx, g.top() + 1, wz);
        });
        sink.add("skyx-glass-close", List.of(), 260, () -> {
            load(roost().x(), roost().z(), roost().radius() + 16);
            glassClose();
        });
    }

    /** The thickest Stormglass cluster of any crag, close. */
    private static void glassClose() {
        BlockPos at = null;
        int most = 0;
        for (var c : roost().crags())
            for (BlockPos q : BlockPos.betweenClosed(c.x() - c.radius() - 4, c.top() - 4, c.z() - c.radius() - 4, c.x() + c.radius() + 4, c.top() + 4, c.z() + c.radius() + 4)) {
                if (!end.getBlockState(q).is(ModSky.STORMGLASS.get())) continue;
                int n = 0;
                for (BlockPos w : BlockPos.betweenClosed(q.offset(-3, 0, -3), q.offset(3, 3, 3))) if (end.getBlockState(w).is(ModSky.STORMGLASS.get())) n++;
                if (n > most) {
                    most = n;
                    at = q.immutable();
                }
            }
        if (at != null) best(Vec3.atCenterOf(at).add(0, 0.8, 0), 5.5, 1.6);
    }

    private static SkyLayout.Halo nearHalo() {
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale();
        int ci = Math.floorDiv(c.centerX() * e, p.haloCell()), cj = Math.floorDiv(c.centerZ() * e, p.haloCell());
        for (int r = 1; r <= 10; r++)
            for (int i = ci - r; i <= ci + r; i++)
                for (int j = cj - r; j <= cj + r; j++) {
                    SkyLayout.Halo h = SkyLayout.halo(lat, p, i, j);
                    if (h != null) return h;
                }
        return null;
    }

    private static void halo(VisualPassTour.Sink sink) {
        sink.add("skyx-halo", List.of(), 360, () -> {
            SkyLayout.Halo h = nearHalo();
            if (h == null) return;
            load(h.x(), h.z(), 64);
            eye(h.x() + 58, h.y() + 22, h.z() + 40, h.x(), h.y(), h.z());
        });
        sink.add("skyx-star", List.of(), 120, () -> {
            SkyLayout.Halo h = nearHalo();
            if (h == null) return;
            int[] s = SkyShapes.fixedStar(h);
            int[] land = SkyLayout.haloLanding(h);
            eye(land[0] + (h.x() - land[0]) * 0.55, land[1] + 3.5, land[2] + (h.z() - land[2]) * 0.55, s[0], s[1], s[2]);
        });
    }

    private static SkyMoult.Moult nearMoult() {
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale();
        return SkyMoult.around(lat, p, c.centerX() * e, c.centerZ() * e, 6).get(0);
    }

    /** The Moult: whole from two sides and from below, a swag underfoot, in the Great Skin, its jaws, a Veilwing on a seat, a Second Skin left standing. */
    private static void moult(VisualPassTour.Sink sink) {
        sink.add("skyx-moult", List.of(), 500, () -> {
            SkyMoult.Moult m = nearMoult();
            load(m.x(), m.z(), 110);
            int[] j = m.jaws();
            double a = Math.atan2(j[2] - m.z(), j[0] - m.x());
            eye(m.x() + Math.cos(a) * 74, j[1] + 6, m.z() + Math.sin(a) * 74, m.x(), j[1] - 14, m.z());
        });
        sink.add("skyx-moult-far", List.of(), 160, () -> {
            SkyMoult.Moult m = nearMoult();
            eye(m.x() - 96, m.jaws()[1] - 6, m.z() + 84, m.x(), m.jaws()[1] - 22, m.z());
        });
        sink.add("skyx-moult-under", List.of(), 120, () -> {
            SkyMoult.Moult m = nearMoult();
            int[] s = m.seats().get(0);
            eye(s[0] + 22, s[1] - 26, s[2] + 14, m.x(), s[1] + 6, m.z());
        });
        sink.add("skyx-moult-walk", List.of(), 120, () -> {
            SkyMoult.Moult m = nearMoult();
            int[] s = m.seats().get(0);
            eye(s[0], s[1] + 3.6, s[2], m.x(), m.needles().get(0).collar() + 4, m.z());
        });
        sink.add("skyx-moult-tail", List.of(), 120, () -> {
            SkyMoult.Moult m = nearMoult();
            int[] t = m.tail();
            double dx = t[0] - m.x(), dz = t[2] - m.z(), d = Math.hypot(dx, dz);
            eye(t[0] + dx / d * 6 + dz / d * 7, t[1] + 4, t[2] + dz / d * 6 - dx / d * 7, t[0], t[1] + 2, t[2]);
        });
        sink.add("skyx-moult-inside", List.of(), 120, () -> {
            int[] j = nearMoult().jaws(), u = nearMoult().urns().get(nearMoult().urns().size() - 1);
            double dx = u[0] - j[0], dz = u[2] - j[2], d = Math.hypot(dx, dz);
            eye(j[0] + dx * 0.35, j[1] + 2.8, j[2] + dz * 0.35, u[0] + dx / d * 3, u[1] + 0.8, u[2] + dz / d * 3);
        });
        sink.add("skyx-moult-jaws", List.of(), 120, () -> {
            int[] j = nearMoult().jaws(), u = nearMoult().urns().get(0);
            double dx = j[0] - u[0], dz = j[2] - u[2], d = Math.hypot(dx, dz);
            eye(j[0] + dx / d * 25 - dz / d * 9, j[1] + 3, j[2] + dz / d * 25 + dx / d * 9, j[0] - dx / d * 3, j[1] + 3, j[2] - dz / d * 3);
        });
        sink.add("skyx-moult-dragon", List.of(), 700, () -> {
            int[] s = nearMoult().seats().get(0);
            SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(end);
            d.moveTo(s[0] + 30, s[1] + 24, s[2] - 30, 0, 0);
            d.keepTo(new BlockPos(s[0], s[1], s[2]), 12);
            end.addFreshEntity(d);
            d.comeDown(end);
            eye(s[0] + 17, s[1] + 7, s[2] + 13, s[0], s[1] + 3, s[2]);
        });
        sink.add("skyx-moult-rasps", List.of(), 110, () -> { // two glide in and set to work on it
            Vec3 seat = Vec3.atCenterOf(new BlockPos(nearMoult().seats().get(0)[0], nearMoult().seats().get(0)[1], nearMoult().seats().get(0)[2]));
            SkyDragon d = java.util.Collections.min(end.getEntities(ModSkyLife.SKY_DRAGON.get(), e -> true), java.util.Comparator.comparingDouble(e -> e.distanceToSqr(seat)));
            for (int i = 0; i < 2; i++) {
                Rasp r = rasp(d.position().add(9 - 18 * i, 9, 5), new Vec3(0, 0, 0));
                EndOverhaul.LOGGER.info("TOUR rasp {} goes to the dragon: {}, perched {}", i, r.toDragon(end), d.isPerched());
            }
            double a = Math.toRadians(d.yBodyRot + 40);
            eye(d.getX() - Math.sin(a) * 7, d.getY() + 7, d.getZ() + Math.cos(a) * 7, d.getX(), d.getY() + 3.5, d.getZ());
        });
        for (String clip : new String[] {"cling_bob", "cling_fan", "scuttle"})
            sink.add("skyx-moult-rasp-" + clip.replace('_', '-'), List.of(), 50, () -> {
                clearRasps();
                SkyMoult.Needle n = nearMoult().needles().get(1);
                Rasp r = rasp(new Vec3(n.x() + 16, n.collar() - 9, n.z() + 0.5), new Vec3(-24, 0, 0));
                r.setNoAi(true);
                r.setCustomName(net.minecraft.network.chat.Component.literal("anim:" + clip));
                eye(r.getX() + 2.2, r.getY() + 0.9, r.getZ() + 1.9, r.getX(), r.getY() + 0.25, r.getZ());
            });
        sink.add("skyx-moult-rasp-glide", List.of(), 50, () -> {
            clearRasps();
            int[] s = nearMoult().seats().get(1);
            Rasp r = rasp(new Vec3(s[0] + 9, s[1] + 6, s[2] + 9), new Vec3(0, 0, 0));
            r.setNoAi(true);
            r.setCustomName(net.minecraft.network.chat.Component.literal("anim:glide"));
            eye(r.getX() + 2, r.getY() + 1.2, r.getZ() + 2.4, r.getX(), r.getY() + 0.2, r.getZ());
        });
        sink.add("skyx-moult-rasp-back", List.of("gamemode creative @s"), 60, () -> {
            int[] s = nearMoult().seats().get(1);
            clearRasps();
            player().teleportTo(end, s[0] + 0.5, s[1] + 1, s[2] + 0.5, 30, 14);
            player().setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
            rasp(player().position().add(0, 1, 0), Vec3.ZERO).board(player());
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
                Minecraft.getInstance().getToasts().clear();
            });
        });
        sink.add("skyx-moult-rasp-up", List.of(), 10, () -> {
            player().setNoGravity(true);
            eye(nearMoult().x() - 60, nearMoult().jaws()[1] + 20, nearMoult().z() + 60, nearMoult().x(), nearMoult().jaws()[1] - 4, nearMoult().z());
        });
        sink.add("skyx-moult-rasp-fly", List.of(), 34, () -> { // creative: the Starveil's chain would hold anyone else
            player().getAbilities().flying = false;
            player().onUpdateAbilities();
            player().setNoGravity(false);
            player().startFallFlying();
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().player.setDeltaMovement(Minecraft.getInstance().player.getLookAngle().scale(0.7)));
        });
        sink.add("skyx-moult-rasp-fly-2", List.of(), 12, () -> EndOverhaul.LOGGER.info("TOUR rasp on the back: gliding {} at {}, rasps {}", player().isFallFlying(), player().position(),
                end.getEntities(ModMoult.RASP.get(), e -> true).stream().map(r -> r.mode() + " " + r.position()).toList()));
        sink.add("skyx-moult-rasp-off", List.of("gamemode spectator @s", "item replace entity @s armor.chest with air"), 5, () -> {
            clearRasps();
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        });
        sink.add("skyx-moult-skin", List.of(), 60, () -> {
            int[] s = nearMoult().seats().get(1);
            for (SkyDragon d : end.getEntities(ModSkyLife.SKY_DRAGON.get(), e -> true)) d.discard();
            player().teleportTo(end, s[0] + 0.5, s[1] + 1, s[2] + 0.5, 0, 0);
            var skin = io.github.rowena151.endoverhaul.skylayer.SecondSkinItem.slip(end, player());
            if (skin != null) eye(skin.getX() + 1.4, skin.getY() + 1.9, skin.getZ() + 3.2, skin.getX(), skin.getY() + 1, skin.getZ());
        });
    }

    private static void clearRasps() {
        List.copyOf(end.getEntities(ModMoult.RASP.get(), e -> true)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** A Rasp at {@code at}, on the first face met along {@code way} if there is one. */
    private static Rasp rasp(net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 way) {
        Rasp r = ModMoult.RASP.get().create(end);
        r.setPos(at.x, at.y, at.z);
        r.cling(at, way);
        end.addFreshEntity(r);
        return r;
    }

    /** What lies and grows on the islands (docs/22, "On the islands"): over and under a Roost crag, a Halo's gap, a Cradle's cots, each kind of islet. */
    private static void dress(VisualPassTour.Sink sink) {
        // the largest crag past the main one
        java.util.function.Supplier<SkyLayout.Crag> crag = () -> roost().crags().stream().filter(c -> !c.main()).max(java.util.Comparator.comparingInt(SkyLayout.Crag::radius)).orElseThrow();
        sink.add("skyx-dress-crag", List.of(), 400, () -> {
            SkyLayout.Crag c = crag.get();
            load(c.x(), c.z(), 64);
            eye(c.x() + c.radius() + 6, c.top() + 14, c.z() + c.radius() * 0.6, c.x(), c.top(), c.z());
        });
        sink.add("skyx-dress-keel", List.of("effect give @s minecraft:night_vision infinite 0 true"), 160, () -> {
            SkyLayout.Crag c = crag.get();
            eye(c.x() + c.radius() + 8, c.top() - c.depth() * 0.9, c.z() + c.radius(), c.x(), c.top() - c.depth() * 0.35, c.z());
        });
        for (int k = 0; k < 2; k++) {
            boolean near = k == 0;
            sink.add(near ? "skyx-dress-halo" : "skyx-dress-halo-under", List.of("effect clear @s minecraft:night_vision"), near ? 360 : 140, () -> {
                SkyLayout.Halo h = nearHalo();
                if (h == null) return;
                load(h.x(), h.z(), 64);
                List<int[]> at = SkyDressing.brinks(p.dressing(), h, 0, SkyShapes.innerRing(h));
                if (at.isEmpty()) return;
                int[] b = at.get(0);
                double dx = (b[0] - h.x()) / SkyShapes.innerRing(h), dz = (b[2] - h.z()) / SkyShapes.innerRing(h);
                eye(b[0] - dx * 12 + dz * 6, b[1] + (near ? 5 : -9), b[2] - dz * 12 - dx * 6, b[0], b[1] - 1, b[2]);
            });
        }
        sink.add("skyx-dress-cots", List.of(), 300, () -> {
            SkyLayout.Rock k = find(true);
            if (k == null) return;
            load(k.x(), k.z(), 48);
            int[] c = SkyDressing.cots(p.dressing(), k).get(0);
            double dx = (c[0] - k.x()) / 12.0, dz = (c[2] - k.z()) / 12.0;
            eye(c[0] + dx * 9 + dz * 5, c[1] + 7, c[2] + dz * 9 - dx * 5, c[0] - dx * 4, c[1], c[2] - dz * 4);
        });
        for (SkyDressing.Growth g : List.of(SkyDressing.Growth.CHORUS, SkyDressing.Growth.POOL, SkyDressing.Growth.SPORE_PUFF))
            sink.add("skyx-dress-" + g.name().toLowerCase(java.util.Locale.ROOT), List.of(), 340, () -> {
                SkyLayout.Rock k = grown(g);
                if (k == null) return;
                load(k.x(), k.z(), 80);
                eye(k.x() + k.radius() + 8, k.top() + 7, k.z() + k.radius() * 0.6, k.x(), k.top(), k.z());
            });
    }

    /** The Great Shoals nearest the start, from outside, under, on and in: the first is seen whole, two more only from afar. */
    private static void great(VisualPassTour.Sink sink) {
        great(sink, "off", 0, 500, g -> spot(g, 0.5, g.width() + 62, g.base() + 20, 0, 0, g.base() + 2));
        great(sink, "nose", 0, 60, g -> spot(g, g.length() + 24, 7, g.base() - 6, g.length() * 0.5, 0, g.base() - 4));
        great(sink, "mouth", 0, 60, g -> spot(g, g.length() * 0.86, 0, g.floor() + 2.62, 0, 0, g.floor() + 4));
        great(sink, "cave", 0, 60, g -> spot(g, g.length() * SkyGreat.VENT - 7, 3, g.floor() + 2.62, g.length(), -3, g.floor() + 3));
        great(sink, "vent", 0, 60, g -> spot(g, g.length() * SkyGreat.VENT + 11, 5, g.vent()[1] + 8, g.length() * SkyGreat.VENT - 8, 0, g.base()));
        great(sink, "back", 0, 60, g -> spot(g, g.length() * SkyGreat.FLAT, 0, g.flat()[1] + 2.62, g.length(), 0, g.base() + 10));
        great(sink, "under", 0, 60, g -> spot(g, -10, -g.width() - 30, g.base() - 34, 8, 0, g.base() - 6));
        great(sink, "second", 1, 420, g -> spot(g, -20, -g.width() - 66, g.base() + 16, 0, 0, g.base()));
        great(sink, "third", 2, 420, g -> spot(g, g.length() + 50, 40, g.base() + 12, 0, 0, g.base()));
    }

    private static void great(VisualPassTour.Sink sink, String name, int which, int wait, java.util.function.Function<SkyGreat.Great, double[]> view) {
        sink.add("skyx-great-" + name, List.of(), wait, () -> {
            List<SkyGreat.Great> all = new java.util.ArrayList<>();
            for (int i = -5; i <= 5; i++)
                for (int j = -5; j <= 5; j++) {
                    SkyGreat.Great g = SkyGreat.great(lat, p, i, j);
                    if (g != null) all.add(g);
                }
            all.sort(java.util.Comparator.comparingDouble(g -> Math.hypot(g.x(), g.z())));
            SkyGreat.Great g = all.get(which);
            if (wait > 60) load(g.x(), g.z(), 128);
            double[] v = view.apply(g);
            EndOverhaul.LOGGER.info("TOUR great shoal {} {} {}", g.x(), g.base(), g.z());
            eye(v[0], v[1], v[2], v[3], v[4], v[5]);
        });
    }

    /** An eye and what it looks at, each so far along and across a Great Shoal at a height. */
    private static double[] spot(SkyGreat.Great g, double u, double v, double y, double tu, double tv, double ty) {
        int[] a = g.column(u, v), b = g.column(tu, tv);
        return new double[] {a[0] + 0.5, y, a[1] + 0.5, b[0] + 0.5, ty, b[1] + 0.5};
    }

    /** The coil of stones up to a nest nearest the first domain's middle: whole, from its foot, on it half way and from the nest. */
    private static void stair(VisualPassTour.Sink sink) {
        stair(sink, "whole", 420, s -> new double[] {s.nest().x() + 74, s.nest().top() + 6, s.nest().z() + 40, s.nest().x(), s.nest().top() - 24, s.nest().z()});
        stair(sink, "foot", 60, s -> {
            var a = s.stones().get(0);
            var b = s.stones().get(8);
            double dx = a.x() - s.foot().x(), dz = a.z() - s.foot().z(), d = Math.hypot(dx, dz);
            return new double[] {a.x() - dx / d * 5, a.y() + 4.5, a.z() - dz / d * 5, b.x(), b.y() + 4, b.z()};
        });
        stair(sink, "half", 60, s -> {
            var a = s.stones().get(s.stones().size() / 2);
            var b = s.stones().get(s.stones().size() / 2 + 9);
            return new double[] {a.x(), a.y() + 2.62, a.z(), b.x(), b.y() + 3, b.z()};
        });
        stair(sink, "top", 60, s -> {
            var b = s.stones().get(s.stones().size() - 9);
            return new double[] {s.nest().x(), s.nest().top() + 14, s.nest().z(), b.x(), b.y(), b.z()};
        });
    }

    private static void stair(VisualPassTour.Sink sink, String name, int wait, java.util.function.Function<SkyStairs.Stair, double[]> view) {
        sink.add("skyx-stair-" + name, List.of(), wait, () -> {
            Cluster c = lat.cluster(0, 0);
            int e = lat.settings().endScale(), ci = Math.floorDiv(c.centerX() * e, p.cradleCell()), cj = Math.floorDiv(c.centerZ() * e, p.cradleCell());
            for (int r = 0; r < 14; r++)
                for (int i = ci - r; i <= ci + r; i++)
                    for (int j = cj - r; j <= cj + r; j++) {
                        SkyStairs.Stair s = Math.max(Math.abs(i - ci), Math.abs(j - cj)) != r ? null : SkyStairs.stair(lat, p, i, j);
                        if (s == null) continue;
                        if (wait > 60) load(s.nest().x(), s.nest().z(), 96);
                        double[] v = view.apply(s);
                        EndOverhaul.LOGGER.info("TOUR stair {} {} {}, {} stones", s.nest().x(), s.nest().top(), s.nest().z(), s.stones().size());
                        eye(v[0], v[1], v[2], v[3], v[4], v[5]);
                        return;
                    }
        });
    }

    /** The sky as it comes, not as a stop picks it: {@code SURVEY} chance places, each from standing height on the island nearest it, one way and then the other. */
    private static void survey(VisualPassTour.Sink sink) {
        for (int k = 0; k < SURVEY; k++) {
            long h = SkyLayout.hash(lat.seed(), k, 0, 0x50F7);
            double x = (SkyLayout.unit(h) - 0.5) * 9000, z = (SkyLayout.unit(SkyLayout.hash(h, 1, 0, 0)) - 0.5) * 9000;
            for (int turn = 0; turn < 2; turn++) {
                int way = turn;
                sink.add("skyx-survey-" + k + (turn == 0 ? "a" : "b"), List.of(), turn == 0 ? 420 : 60, () -> {
                    int[] at = SkyLayout.landmarks(lat, p, x, z, 600).stream().filter(l -> l[3] != SkyLayout.NEST && l[3] != 48)
                            .min(java.util.Comparator.comparingDouble(l -> Math.hypot(l[0] - x, l[2] - z))).orElseThrow();
                    load(at[0], at[2], 128);
                    int y = at[1] + 12;
                    while (y > at[1] - 8 && end.getBlockState(new BlockPos(at[0], y, at[2])).isAir()) y--;
                    double a = SkyLayout.unit(SkyLayout.hash(h, 2, 0, 0)) * Math.PI * 2 + way * Math.PI;
                    EndOverhaul.LOGGER.info("TOUR survey {}: {}", at, SkyLayout.biomeAt(lat, p, at[0], y, at[2]));
                    eye(at[0] + 0.5, y + 2.62, at[2] + 0.5, at[0] + Math.cos(a) * 20, y + 0.6, at[2] + Math.sin(a) * 20);
                });
            }
        }
    }

    private static final int SURVEY = 8;

    /** The shapes of the Shoals' large islets, each from beside it. */
    private static void forms(VisualPassTour.Sink sink) {
        for (SkyDressing.Form f : List.of(SkyDressing.Form.ARCH, SkyDressing.Form.NEEDLES, SkyDressing.Form.CLEFT)) {
            String n = "skyx-forms-" + f.name().toLowerCase(java.util.Locale.ROOT);
            sink.add(n, List.of(), 340, () -> {
                SkyLayout.Rock k = islet(r -> SkyDressing.form(p.dressing(), r) == f);
                if (k == null) return;
                load(k.x(), k.z(), 80);
                eye(k.x() + k.radius() * 1.6 + 8, k.top() + 9, k.z() + k.radius() + 6, k.x(), k.top() + 2, k.z());
            });
            sink.add(n + "-far", List.of(), 100, () -> {
                SkyLayout.Rock k = islet(r -> SkyDressing.form(p.dressing(), r) == f);
                if (k != null) eye(k.x() - 44, k.top() + 12, k.z() + 34, k.x(), k.top(), k.z());
            });
        }
    }

    private static SkyDragon star, second;

    private static SkyDragon dragonAt(double x, double y, double z) {
        SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(end);
        d.moveTo(x, y, z, 0, 0);
        d.keepTo(new BlockPos((int) x, (int) y, (int) z), SkyLayout.NEST);
        end.addFreshEntity(d);
        return d;
    }

    /** What the Sky Dragons do: one takes a skyfish and carries it off, two fly together, one sleeps in the nest. */
    private static void deeds(VisualPassTour.Sink sink) {
        sink.add("skyx-deeds-go", List.of("gamerule doMobSpawning false"), 200, () -> {
            SkyLayout.Crag m = mainCrag();
            load(m.x(), m.z(), 160);
            eye(m.x() + 80, m.top() + 60, m.z() + 60, m.x(), m.top() + 50, m.z());
        });
        sink.add("skyx-deeds-stoop", List.of(), 24, () -> {
            SkyLayout.Crag m = mainCrag();
            double x = m.x() + 90, y = m.top() + 75, z = m.z() + 90;
            star = dragonAt(x, y, z);
            var fish = io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get().create(end);
            fish.moveTo(x + 40, y - 18, z, 0, 0);
            fish.setNoAi(true);
            end.addFreshEntity(fish);
            star.goFeed(end);
            eye(x + 34, y - 12, z + 30, x + 24, y - 10, z);
        });
        sink.add("skyx-deeds-catch", List.of(), 50, () -> {});
        for (int k = 0; k < 2; k++) {
            double off = k == 0 ? 13 : 7;
            sink.add("skyx-deeds-carry" + (k == 0 ? "" : "-close"), List.of(), 9, () -> {
                EndOverhaul.LOGGER.info("TOUR skyx deeds: mode {} carrying {}", star.mode(), star.getPassengers());
                beside(star, off, 1);
            });
        }
        sink.add("skyx-deeds-pair", List.of(), 260, () -> {
            star.discard();
            SkyLayout.Crag m = mainCrag();
            star = dragonAt(m.x() + 60, m.top() + 50, m.z() + 60);
            star.soar();
            second = dragonAt(m.x() + 84, m.top() + 54, m.z() + 60);
            second.pairUp(end);
            eye(m.x() + 80, m.top() + 60, m.z() + 60, m.x(), m.top() + 50, m.z());
        });
        for (String at : List.of("one", "two", "three")) sink.add("skyx-deeds-pair-" + at, List.of(), at.equals("one") ? 10 : 40, () -> {
            EndOverhaul.LOGGER.info("TOUR skyx deeds: {} apart, mode {}", star.distanceTo(second), second.mode());
            beside(star, 34, 8);
        });
        sink.add("skyx-deeds-asleep", List.of(), 200, () -> {
            star.discard();
            second.discard();
            int[] n = roost().nest();
            star = dragonAt(n[0] + 0.5, n[1] + 1, n[2] + 0.5);
            star.curlUp();
            eye(n[0] + 15, n[1] + 9, n[2] + 13, n[0], n[1] + 1, n[2]);
        });
        sink.add("skyx-deeds-end", List.of(), 5, () -> star.discard());
    }

    /** An islet near the first domain that carries {@code g}. */
    private static SkyLayout.Rock grown(SkyDressing.Growth g) {
        return islet(k -> SkyDressing.growth(p.dressing(), k) == g);
    }

    private static SkyLayout.Rock islet(java.util.function.Predicate<SkyLayout.Rock> want) {
        SkyLayout.Rock from = find(false);
        int ci = Math.floorDiv(from.x(), p.shoalCell()), cj = Math.floorDiv(from.z(), p.shoalCell());
        for (int r = 0; r < 12; r++)
            for (int i = ci - r; i <= ci + r; i++)
                for (int j = cj - r; j <= cj + r; j++)
                    for (SkyLayout.Rock k : SkyLayout.shoals(lat, p, i, j)) if (want.test(k)) return k;
        return null;
    }

    private static SkyLayout.Rock find(boolean cradle) {
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale();
        int x0 = c.centerX() * e + SkyLayout.roostRadius(lat, p, c) + (cradle ? 300 : 900), z0 = c.centerZ() * e;
        if (!cradle) {
            // out past the domain for the Shoals' islets with a crystal
            x0 = c.centerX() * e + (int) (c.domainRadius() * e * 1.2);
        }
        int cell = cradle ? p.cradleCell() : p.shoalCell();
        int ci = Math.floorDiv(x0, cell), cj = Math.floorDiv(z0, cell);
        for (int r = 0; r < 40; r++)
            for (int i = ci - r; i <= ci + r; i++)
                for (int j = cj - r; j <= cj + r; j++) {
                    if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) != r) continue;
                    if (cradle) {
                        SkyLayout.Rock k = SkyLayout.cradleRock(lat, p, i, j);
                        if (k != null && k.extra() >= 2) return k;
                    } else for (SkyLayout.Rock k : SkyLayout.shoals(lat, p, i, j)) if (k.extra() > 0 && k.radius() >= 5) return k;
                }
        return null;
    }

    private static void cradle(VisualPassTour.Sink sink) {
        sink.add("skyx-cradle", List.of(), 220, () -> {
            SkyLayout.Rock k = find(true);
            if (k == null) return;
            load(k.x(), k.z(), 32);
            eye(k.x() + k.radius() + 8, k.top() + 5, k.z() + k.radius() + 5, k.x(), k.top() - 2, k.z());
        });
        sink.add("skyx-cradle-eggs", List.of(), 160, () -> {
            SkyLayout.Rock k = find(true);
            if (k != null) best(new Vec3(k.x() + 0.5, k.top() - 1.5, k.z() + 0.5), 6.5, 6.5);
        });
        // the way from a nest to its neighbour: whole from beside it, from the nest's lip, and along its back
        sink.add("skyx-cradle-way", List.of(), 420, () -> {
            SkyWays.Way w = way();
            if (w == null) return;
            load(w.cot()[0], w.cot()[2], 96);
            double a = Math.atan2(w.b().z() - w.a().z(), w.b().x() - w.a().x()) + Math.PI / 2;
            eye(w.cot()[0] + Math.cos(a) * 62, w.cot()[1] + 26, w.cot()[2] + Math.sin(a) * 62, w.cot()[0], w.cot()[1] - 4, w.cot()[2]);
        });
        sink.add("skyx-cradle-way-lip", List.of(), 160, () -> way(w -> w.path().get(0), 4, 30));
        sink.add("skyx-cradle-way-back", List.of(), 160, () -> way(w -> w.path().get(w.path().size() / 4), 2, 30));
    }

    /** The longest way from a brood rock near the one {@link #find} shows. */
    private static SkyWays.Way way() {
        SkyLayout.Rock k = find(true);
        SkyWays.Way best = null;
        if (k != null)
            for (int i = -3; i <= 3; i++)
                for (int j = -3; j <= 3; j++)
                    for (SkyWays.Way w : SkyWays.from(lat, p, Math.floorDiv(k.x(), p.cradleCell()) + i, Math.floorDiv(k.z(), p.cradleCell()) + j))
                        if (best == null || w.path().size() > best.path().size()) best = w;
        return best;
    }

    /** Stands {@code up} blocks over a spot of {@link #way}, looking {@code on} blocks along it. */
    private static void way(java.util.function.Function<SkyWays.Way, SkyWays.Spot> at, double up, int on) {
        SkyWays.Way w = way();
        if (w == null) return;
        SkyWays.Spot s = at.apply(w), to = w.path().get(Math.min(w.path().size() - 1, w.path().indexOf(s) + on));
        eye(s.x() + 0.5, s.y() + 1 + up, s.z() + 0.5, to.x() + 0.5, to.y() + 1, to.z() + 0.5);
    }

    private static void shoal(VisualPassTour.Sink sink) {
        sink.add("skyx-shoal", List.of(), 220, () -> {
            SkyLayout.Rock k = find(false);
            if (k == null) return;
            load(k.x(), k.z(), 32);
            eye(k.x() + k.radius() + 10, k.top() + 3, k.z() + k.radius() + 6, k.x(), k.top() - 3, k.z());
        });
        sink.add("skyx-shoal-wide", List.of(), 420, () -> {
            SkyLayout.Rock k = find(false);
            if (k == null) return;
            load(k.x(), k.z(), 144);
            eye(k.x() + 70, k.top() + 24, k.z() + 60, k.x(), k.top() - 8, k.z());
        });
    }

    /** The drifting storm banks: wide over the Roost, the same view 30 s on, one from beside, over, under and inside, and gone from under the veil. */
    private static void storms(VisualPassTour.Sink sink) {
        sink.add("skyx-storms-wide", List.of(), 420, () -> {
            SkyLayout.Crag m = mainCrag();
            load(m.x(), m.z(), 96);
            eye(m.x() + 150, m.top() + 40, m.z() + 110, m.x(), m.top() - 10, m.z());
        });
        sink.add("skyx-storms-later", List.of(), 600, () -> {});
        sink.add("skyx-storms-round", List.of(), 100, () -> {
            SkyLayout.Crag m = mainCrag();
            eye(m.x() + 150, m.top() + 40, m.z() + 110, m.x() + 400, m.top() + 20, m.z() + 300);
        });
        bank(sink, "side", 190, 10);
        bank(sink, "over", 120, 100);
        bank(sink, "under", 80, -40);
        bank(sink, "inside", 0, 8);
        sink.add("skyx-storms-below", List.of(), 160, () -> {
            SkyLayout.Crag m = mainCrag();
            eye(m.x() + 60, 130, m.z() + 40, m.x() - 60, 300, m.z());
        });
    }

    /** The fullest storm bank high up near crag {@code m}, or null. */
    private static SkyBanks.Bank fullest(SkyLayout.Crag m) {
        SkyBanks.Bank most = null;
        for (SkyBanks.Bank b : SkyBanks.near(m.x(), m.z(), 900, end.getGameTime(), SkyStormConfig.params()))
            if (b.y() > 345 && (most == null || b.weight() * b.lobes() > most.weight() * most.lobes())) most = b;
        return most;
    }

    /** The fullest storm bank near the Roost, from {@code out} blocks beside it and {@code up} over its foot. */
    private static void bank(VisualPassTour.Sink sink, String name, double out, double up) {
        sink.add("skyx-storms-" + name, List.of(), 100, () -> {
            SkyLayout.Crag m = mainCrag();
            SkyBanks.Bank most = fullest(m);
            if (most == null) return;
            double a = most.bearing() + 1.2;
            EndOverhaul.LOGGER.info("TOUR skyx bank {}", most);
            eye(most.x() + Math.cos(a) * out, most.y() + up, most.z() + Math.sin(a) * out, most.x() + (out == 0 ? 20 : 0), most.y() + 8, most.z());
        });
    }

    /** Flights on which every frame is compared with the one before ({@link FrameJumps}): through the veil both ways, the storm, a bank, a domain's rim, over each biome and down from it. */
    private static void jumps(VisualPassTour.Sink sink) {
        for (String n : List.of("veil-down", "veil-up", "deck", "bank", "roost", "rim", "skyrim", "halo", "cradle", "moult", "shoal", "halo-down", "shoal-down", "moult-down"))
            sink.add("skyx-jump-" + n, List.of(), FrameJumps.REST + FrameJumps.FLIGHT + 40, () -> {
                FrameJumps.View[] way = flight(n);
                if (way == null) return;
                load(way[0].x(), way[0].z(), 160);
                FrameJumps.fly(n, way[0], way[1]);
            });
    }

    /** The two ends of flight {@code n}; null if there is nothing to fly to. */
    private static FrameJumps.View[] flight(String n) {
        SkyLayout.Crag m = mainCrag();
        switch (n) {
            case "veil-down" -> { return along(m.x() + 45, 330, m.z() + 30, 0, -100, 0, 120, 25); }
            case "veil-up" -> { return along(m.x() + 45, 235, m.z() + 30, 0, 100, 0, 120, -35); }
            case "deck" -> { return along(m.x() + 45, 240, m.z() + 30, 0, -110, 0, 120, 15); }
            case "roost" -> { return along(m.x() + 130, m.top() + 20, m.z() + 60, -190, 0, -90, 115, 10); }
            case "bank" -> {
                SkyBanks.Bank b = fullest(m);
                return b == null ? null : along(b.x() - 110, b.y() + 10, b.z(), 220, 0, 0, -90, 0);
            }
            case "rim", "skyrim" -> {
                var c = lat.cluster(0, 0);
                int e = lat.settings().endScale();
                boolean sky = n.equals("skyrim");
                return along((c.centerX() + c.domainRadius()) * e + 90, sky ? 340 : 200, c.centerZ() * e, -180, 0, 0, 90, sky ? 20 : 0);
            }
            default -> {
                boolean down = n.endsWith("-down");
                double[] s = lifeSpot(down ? n.substring(0, n.length() - 5) : n);
                double dx = s[3] - s[0], dz = s[5] - s[2], far = Math.max(1, Math.hypot(dx, dz)), yaw = Math.toDegrees(Math.atan2(-dx, dz));
                if (down) return along(s[0], s[1] + 10, s[2], 0, -140, 0, yaw, 25);
                return along(s[0] - dx / far * 70, s[1] + 12, s[2] - dz / far * 70, dx / far * 150, 0, dz / far * 150, yaw, 8);
            }
        }
    }

    private static FrameJumps.View[] along(double x, double y, double z, double dx, double dy, double dz, double yaw, double pitch) {
        return new FrameJumps.View[] {new FrameJumps.View(x, y, z, yaw, pitch), new FrameJumps.View(x + dx, y + dy, z + dz, yaw, pitch)};
    }

    private static void veil(VisualPassTour.Sink sink) {
        sink.add("skyx-veil-below", List.of(), 260, () -> {
            SkyLayout.Roost r = roost();
            SkyLayout.Crag m = mainCrag();
            load(m.x(), m.z(), 96);
            // from a satellite island's height under the main crag, looking up at where it hangs: the veil hides it
            eye(m.x() + 60, 120, m.z() + 40, m.x(), m.top(), m.z());
        });
        for (double y : new double[] {303.6, 297, 268}) sink.add("skyx-veil-dive-" + (int) y, List.of(), 60, () -> {
            SkyLayout.Crag m = mainCrag();
            load(m.x(), m.z(), 96);
            eye(m.x() + 45, y, m.z() + 30, m.x() + 5, y - 28, m.z() + 5);
        });
        for (double y : new double[] {258, 275, 299}) sink.add("skyx-veil-rise-" + (int) y, List.of(), 160, () -> {
            SkyLayout.Crag m = mainCrag();
            load(m.x(), m.z(), 96);
            eye(m.x() + 45, y, m.z() + 30, m.x(), m.top(), m.z());
        });
        sink.add("skyx-veil-band", List.of(), 120, () -> {
            SkyLayout.Crag m = mainCrag();
            eye(m.x() + 50, SkyConfig.veilY(), m.z() + 30, m.x(), SkyConfig.veilY() + 10, m.z());
        });
        sink.add("skyx-veil-above", List.of(), 160, () -> {
            SkyLayout.Crag m = mainCrag();
            eye(m.x() + 80, m.top() - 6, m.z() + 50, m.x() - 40, 100, m.z() - 30);
        });
    }
}
