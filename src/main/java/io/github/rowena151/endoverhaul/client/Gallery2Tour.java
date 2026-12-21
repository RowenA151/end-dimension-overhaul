package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.dungeon.DungeonCaves;
import io.github.rowena151.endoverhaul.dungeon.DungeonThemes;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.PulsePodBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Gallery of 2026-12-21, second round: the features the other tours have no stop for. A Breath Thermal, the dungeon runs
 * by theme (Lantern Crypt, Chime Warren, Hollow Pith with its traps), Pulse Pods and the guide's new pages. Run with
 * {@code scripts/tour.sh g2} (or {@code g2-<part>}). Runs are started by force; every place is a natural one.
 */
final class Gallery2Tour {
    private Gallery2Tour() {}

    private static MinecraftServer server;
    private static ServerLevel end;
    private static ClusterLattice lat;
    /** Server ticks until the tick rate freezes, or -1. */
    private static volatile int freezeIn = -1;
    private static boolean listening;

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        lat = EndLattice.get(srv);
        if (!listening) {
            listening = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post ev) -> {
                if (freezeIn > 0 && --freezeIn == 0) {
                    ev.getServer().tickRateManager().setFrozen(true);
                    freezeIn = -1;
                }
            });
        }
        sink.add("g2-go", List.of("tick unfreeze", "gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s"), 40, () -> {
                    gui(false);
                    Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
                });
        for (String part : List.of("sky", "thermal", "dun", "pod", "guide")) {
            String p = "g2-" + part;
            if (onlys.stream().noneMatch(o -> o.startsWith(p) || p.startsWith(o))) continue;
            switch (part) {
                case "sky" -> {
                    sky(sink);
                    more(sink);
                }
                case "thermal" -> thermal(sink);
                case "dun" -> dungeons(sink, onlys);
                case "pod" -> pods(sink);
                default -> guide(sink);
            }
        }
        sink.add("g2-done", List.of("tick unfreeze", "gamemode spectator @s", "effect clear @s"), 5, null);
    }

    // ---- helpers ----

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = !shown;
            Minecraft.getInstance().gui.getChat().clearMessages(false);
            Minecraft.getInstance().options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            Minecraft.getInstance().getToasts().clear();
        });
    }

    private static void load(double x, double z, int r) {
        for (int cx = ((int) x - r) >> 4; cx <= ((int) x + r) >> 4; cx++)
            for (int cz = ((int) z - r) >> 4; cz <= ((int) z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    private static void eye(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        player().teleportTo(end, from.x, from.y - player().getEyeHeight(), from.z, yaw, pitch);
        EndOverhaul.LOGGER.info("TOUR g2 eye {} looking at {}", from, to);
    }

    private static boolean sees(Vec3 from, Vec3 to) {
        var hit = end.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 1.2;
    }

    /** Stands the eye {@code dist} off and {@code up} over {@code at}, on the bearing that sees the most of a {@code spread}-wide patch round it. */
    private static void best(Vec3 at, double dist, double up, double spread, double startDeg) {
        Vec3 bestEye = null;
        int score = -1;
        for (int k = 0; k < 24; k++) {
            double a = Math.toRadians(startDeg + k * 15);
            Vec3 e = at.add(Math.cos(a) * dist, up, Math.sin(a) * dist);
            if (!end.getBlockState(BlockPos.containing(e)).isAir() || !end.getBlockState(BlockPos.containing(e.add(0, -0.4, 0))).isAir()) continue;
            int n = 0;
            for (double[] o : new double[][] {{0, 0, 0}, {0, 0, 0}, {0, 0, 0}, {spread, 0, 0}, {-spread, 0, 0}, {0, 0, spread}, {0, 0, -spread}, {0, spread * 0.5, 0}})
                if (sees(e, at.add(o[0], o[1], o[2]))) n++;
            // room round the camera, so nothing fills half the frame
            for (int j = 0; j < 8; j++) {
                double b = j * Math.PI / 4;
                if (sees(e, e.add(Math.cos(b) * 1.5, 0, Math.sin(b) * 1.5))) n++;
            }
            if (n > score) {
                score = n;
                bestEye = e;
            }
        }
        if (bestEye == null) bestEye = at.add(dist, up, 0);
        EndOverhaul.LOGGER.info("TOUR g2 best view score {}", score);
        eye(bestEye, at);
    }

    // ---- the sky layer, nearer ----

    private static void sky(VisualPassTour.Sink sink) {
        SkyLayout.Roost r = SkyLayout.roost(lat, SkyConfig.layout(), lat.cluster(0, 0));
        // the whole Roost from over one side of it: every crag round the Elder Perch
        sink.add("g2-sky-roost-all", List.of(), 500, () -> {
            load(r.x(), r.z(), r.radius() + 32);
            double cx = 0, cz = 0;
            for (var c : r.crags()) {
                cx += c.x() / (double) r.crags().size();
                cz += c.z() / (double) r.crags().size();
            }
            var m = r.crags().get(0);
            double a = Math.atan2(m.z() - cz, m.x() - cx) + 0.5;
            eye(new Vec3(m.x() + Math.cos(a) * 60, m.top() + 26, m.z() + Math.sin(a) * 60), new Vec3(cx, m.top() - 12, cz));
        });
        // the tallest Stormglass cluster of any crag, close
        sink.add("g2-sky-glass-close", List.of(), 160, () -> {
            BlockPos bestAt = null;
            int tall = 0;
            for (var c : r.crags())
                for (BlockPos q : BlockPos.betweenClosed(c.x() - c.radius() - 2, c.top() - 4, c.z() - c.radius() - 2, c.x() + c.radius() + 2, c.top() + 4, c.z() + c.radius() + 2)) {
                    if (!end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModSky.STORMGLASS.get())) continue;
                    int n = 0;
                    for (BlockPos w : BlockPos.betweenClosed(q.offset(-3, 0, -3), q.offset(3, 3, 3)))
                        if (end.getBlockState(w).is(io.github.rowena151.endoverhaul.registry.ModSky.STORMGLASS.get())) n++;
                    if (n > tall) {
                        tall = n;
                        bestAt = q.immutable();
                    }
                }
            EndOverhaul.LOGGER.info("TOUR g2 stormglass {} at {}", tall, bestAt);
            if (bestAt != null) best(Vec3.atCenterOf(bestAt).add(0, 0.8, 0), 5.5, 1.6, 1, 0);
        });
        sink.add("g2-sky-eggs", List.of(), 260, () -> {
            var p = SkyConfig.layout();
            for (int ring = 0; ring < 30; ring++)
                for (int i = -ring; i <= ring; i++)
                    for (int j = -ring; j <= ring; j++) {
                        if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                        var k = SkyLayout.cradleRock(lat, p, Math.floorDiv(r.x() + r.radius() + 200, p.cradleCell()) + i, Math.floorDiv(r.z(), p.cradleCell()) + j);
                        if (k == null || k.extra() < 2) continue;
                        load(k.x(), k.z(), 20);
                        for (BlockPos q : BlockPos.betweenClosed(k.x() - k.radius(), k.top() - 6, k.z() - k.radius(), k.x() + k.radius(), k.top() + 6, k.z() + k.radius()))
                            if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get())) {
                                best(Vec3.atCenterOf(q), 6.5, 6.5, 1, 0);
                                return;
                            }
                    }
        });
    }

    /** The Shoals from over one islet, and the Waypost's inside (stair and lantern anchor) as the game lights them. */
    private static void more(VisualPassTour.Sink sink) {
        sink.add("g2-sky-shoals-wide", List.of("effect clear @s"), 500, () -> {
            var p = SkyConfig.layout();
            var c = lat.cluster(0, 0);
            int e = lat.settings().endScale();
            int ci = Math.floorDiv(c.centerX() * e + (int) (c.domainRadius() * e * 1.2), p.shoalCell()), cj = Math.floorDiv(c.centerZ() * e, p.shoalCell());
            SkyLayout.Rock pick = null;
            int most = -1;
            // the islet with the most neighbours in view
            for (int i = ci - 12; i <= ci + 12; i++)
                for (int j = cj - 12; j <= cj + 12; j++) {
                    SkyLayout.Rock k = SkyLayout.shoal(lat, p, i, j);
                    if (k == null) continue;
                    int n = 0;
                    for (int a = -3; a <= 3; a++)
                        for (int b = -3; b <= 3; b++) {
                            SkyLayout.Rock o = SkyLayout.shoal(lat, p, i + a, j + b);
                            if (o != null && Math.hypot(o.x() - k.x(), o.z() - k.z()) < 130) n++;
                        }
                    if (n > most) {
                        most = n;
                        pick = k;
                    }
                }
            if (pick == null) return;
            EndOverhaul.LOGGER.info("TOUR g2 shoals: {} islets within 130 of {} {}", most, pick.x(), pick.z());
            load(pick.x(), pick.z(), 144);
            eye(new Vec3(pick.x() + 70, pick.top() + 24, pick.z() + 60), new Vec3(pick.x(), pick.top() - 8, pick.z()));
        });
        int e = lat.settings().endScale();
        var c = lat.cluster(0, 0);
        var sites = io.github.rowena151.endoverhaul.worldgen.WaypostSites.near(lat, c.centerX() * (double) e, c.centerZ() * (double) e, 24000);
        if (sites.isEmpty()) return;
        var s = sites.get(0);
        var plan = s.layout(io.github.rowena151.endoverhaul.config.WaypostConfig.lanternLift());
        int x = s.x(), y = s.floor(), z = s.z();
        // the stair is one block wide: stand in a corner cell and look along the wall, up it and then down it
        for (boolean up : new boolean[] {true, false}) {
            sink.add("g2-sky-way-stair-" + (up ? "up" : "down"), List.of(), up ? 300 : 60, () -> {
                load(x, z, 48);
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.fov().set(100));
                int k = up ? 5 : 7, to = up ? 7 : 5;
                int[] a = plan.cell(k), b = plan.cell(to);
                eye(new Vec3(x + a[0] + 0.5, y + k + 2.62, z + a[1] + 0.5), new Vec3(x + b[0] + 0.5, y + to + (up ? 1.4 : 0.6), z + b[1] + 0.5));
            });
        }
        sink.add("g2-sky-way-fov", List.of(), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.fov().set(70)));
        sink.add("g2-sky-way-anchor", List.of(), 60, () -> {
            for (BlockPos q : BlockPos.betweenClosed(x - 2, y + plan.lantern - 2, z - 2, x + 2, y + plan.lantern + 4, z + 2)) {
                String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(end.getBlockState(q).getBlock()).getPath();
                if (!id.contains("anchor")) continue;
                EndOverhaul.LOGGER.info("TOUR g2 waypost anchor {} at {}", end.getBlockState(q), q);
                best(Vec3.atCenterOf(q), 4.2, 1.1, 0.4, 0);
                return;
            }
            EndOverhaul.LOGGER.info("TOUR g2 waypost: no anchor in the lantern");
        });
        sink.add("g2-sky-way-far", List.of(), 200, () -> {
            int[] lo = plan.lowerDoor();
            eye(new Vec3(x + lo[0] * 34 + lo[1] * 14 + 0.5, s.upper() + 5, z + lo[1] * 34 - lo[0] * 14 + 0.5), new Vec3(x, y + plan.lantern / 2.0, z));
        });
    }

    // ---- a Breath Thermal ----

    /** A thermal only shows to (and lifts) a player who neither flies nor builds, so the tourist rides it in survival, its sky opened. */
    private static void thermal(VisualPassTour.Sink sink) {
        SkyLayout.Roost r = SkyLayout.roost(lat, SkyConfig.layout(), lat.cluster(0, 0));
        EndOverhaul.LOGGER.info("TOUR g2 roost {} thermals {}", r.crags().size(), r.thermals().stream().map(java.util.Arrays::toString).toList());
        if (r.thermals().isEmpty()) return;
        int[] t = r.thermals().get(0);
        String live = "endoverhaul domain set " + lat.cluster(0, 0).cell().i() + " " + lat.cluster(0, 0).cell().j() + " active";
        sink.add("g2-thermal-go", List.of(live, "advancement grant @s only minecraft:end/kill_dragon"), 300, () -> {
            load(t[0], t[1], 48);
            eye(new Vec3(t[0] + 20, t[2] - 10, t[1] + 14), new Vec3(t[0], t[2] - 10, t[1]));
        });
        for (int k = 0; k < 2; k++) {
            int shot = k;
            sink.add("g2-thermal-ride" + k + "-start", List.of("gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true"), 85, () -> {
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(shot == 0 ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON));
                double a = Math.atan2(r.z() - t[1], r.x() - t[0]) + Math.PI;
                Vec3 at = new Vec3(t[0] + 0.5, t[2] - 44, t[1] + 0.5);
                eye(at, at.add(Math.cos(a + 0.6) * 10, shot == 0 ? 2 : 6, Math.sin(a + 0.6) * 10));
                freezeIn = 70;
            });
            sink.add("g2-thermal-ride" + k, List.of(), 10, () -> EndOverhaul.LOGGER.info("TOUR g2 thermal ride at {} (top {})", player().position(), t[2]));
            sink.add("g2-thermal-ride" + k + "-end", List.of("tick unfreeze", "gamemode spectator @s"), 5, null);
        }
        // from the crag's rim beside it, standing
        sink.add("g2-thermal-rim-start", List.of("gamemode survival @s"), 135, () -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
            Vec3 to = new Vec3(t[0] + 0.5, t[2] - 2, t[1] + 0.5);
            for (int d = 5; d < 14; d++)
                for (int k = 0; k < 16; k++) {
                    int x = (int) Math.floor(t[0] + 0.5 + Math.cos(k * Math.PI / 8) * d), z = (int) Math.floor(t[1] + 0.5 + Math.sin(k * Math.PI / 8) * d);
                    int y = end.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    if (y < t[2] - 8) continue;
                    Vec3 e = new Vec3(x + 0.5, y + 1.62, z + 0.5);
                    if (!sees(e, to)) continue;
                    eye(e, to);
                    freezeIn = 120;
                    return;
                }
        });
        sink.add("g2-thermal-rim", List.of(), 10, null);
        sink.add("g2-thermal-end", List.of("tick unfreeze", "gamemode spectator @s", "effect clear @s"), 5, null);
    }

    // ---- the dungeons by theme ----

    private record Dungeon(BlockPos core, String biome, List<String> caves) {}

    private static final java.util.Map<String, Dungeon> FOUND = new java.util.HashMap<>();

    /** The first dungeon island whose theme list naturally holds {@code want} (a cave biome under it, or its own surface biome). */
    private static Dungeon dungeon(String want, boolean cave) {
        if (FOUND.containsKey(want)) return FOUND.get(want);
        Dungeon out = null;
        int looked = 0;
        search:
        for (int ring = 0; ring <= 16; ring++)
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                    Cluster c = lat.cluster(i, j);
                    if (c == null) continue;
                    for (Satellite s : c.satellites())
                        for (var x : RiftExtraGates.plan(lat, s)) {
                            if (x.kind() != RiftExtras.Kind.DUNGEON) continue;
                            looked++;
                            BlockPos mid = new BlockPos(x.farX(), 64, x.farZ());
                            List<String> caves = cave ? DungeonCaves.near(end, mid) : List.of();
                            String biome = end.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(x.farX() >> 2, 16, x.farZ() >> 2,
                                    end.getChunkSource().randomState().sampler()).unwrapKey().map(k -> k.location().toString()).orElse("?");
                            if (cave ? !caves.contains(want) : !biome.equals(want)) continue;
                            BlockPos core = core(x.farX(), x.farZ());
                            if (core == null) continue;
                            out = new Dungeon(core, biome, caves);
                            break search;
                        }
                }
        EndOverhaul.LOGGER.info("TOUR g2 dungeon for {}: {} ({} looked at)", want, out, looked);
        // none near a Lantern Hollow: the theme is forced on the nearest grove arena (staged)
        if (out == null && cave) out = dungeon("endoverhaul:chorus_grove", false);
        FOUND.put(want, out);
        return out;
    }

    private static BlockPos core(int x, int z) {
        load(x, z, 32);
        int top = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(x - 26, top - 14, z - 26), new BlockPos(x + 26, top + 10, z + 26)))
            if (end.getBlockState(q).is(ModDungeons.TRIAL_CORE.get())) return q.immutable();
        return null;
    }

    private static void dungeons(VisualPassTour.Sink sink, List<String> onlys) {
        Object[][] runs = {{"lantern", "endoverhaul:lantern_hollow", true, "lantern_crypt_alive"}, {"lanternq", "endoverhaul:lantern_hollow", true, "lantern_crypt_quiet"},
                {"chime", "endoverhaul:crystal_hollow", true, "chime_warren"}, {"pith", "endoverhaul:chorus_grove", false, "hollow_pith_quiet"}};
        for (Object[] r : runs) {
            String n = "g2-dun-" + r[0], want = (String) r[1], theme = "endoverhaul:" + r[3];
            boolean cave = (Boolean) r[2];
            if (onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            sink.add(n + "-find", List.of("tick unfreeze", "gamemode spectator @s"), 320, () -> {
                Dungeon d = dungeon(want, cave);
                if (d == null) return;
                best(Vec3.atCenterOf(d.core()), 40, 16, 8, 30);
            });
            sink.add(n + "-island", List.of(), 60, null);
            sink.add(n + "-island-low", List.of(), 80, () -> {
                Dungeon d = dungeon(want, cave);
                if (d != null) best(Vec3.atCenterOf(d.core()).add(0, 1, 0), 24, 6, 8, 200);
            });
            for (int shot = 0; shot < 3; shot++) {
                int k = shot;
                sink.add(n + "-run" + k + "-start", List.of("tick unfreeze", "gamemode creative @s"), 45 + k * 15, () -> {
                    Dungeon d = dungeon(want, cave);
                    if (d == null || !(end.getBlockEntity(d.core()) instanceof TrialCoreBlockEntity be)) return;
                    var p = player();
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    best(Vec3.atCenterOf(d.core()).add(0, 0.6, 0), k == 1 ? 7 : 12, k == 1 ? 2.2 : 5, 4, 45 + k * 100);
                    if (k == 0) {
                        boolean ok;
                        be.run().fail(end.getGameTime(), new io.github.rowena151.endoverhaul.dungeon.TrialRun.Rules(1, 0, 0, 0));
                        be.run().tick(end.getGameTime() + 10_000_000L, null); // over any rest and cooldown an earlier tour left
                        ok = be.tryStart(p, new ItemStack(ModItems.TRIAL_KEY.get()), DungeonThemes.byId(theme).orElse(null));
                        EndOverhaul.LOGGER.info("TOUR g2 run {} started {}, caves under {}, biome {}", theme, ok, d.caves(), d.biome());
                    }
                    freezeIn = 30 + k * 15;
                });
                sink.add(n + "-run" + k, List.of("gamemode spectator @s"), 25, () -> {
                    Dungeon d = dungeon(want, cave);
                    if (d == null || !(end.getBlockEntity(d.core()) instanceof TrialCoreBlockEntity be)) return;
                    var mobs = be.liveMobs();
                    EndOverhaul.LOGGER.info("TOUR g2 run {} creatures {}", theme, mobs.stream().map(m -> m.getType().toShortString() + "@" + m.blockPosition().toShortString()).toList());
                    // the close frame looks at the creature with the most others by it
                    if (k == 1 && !mobs.isEmpty()) {
                        var m = mobs.stream().min(java.util.Comparator.comparingDouble(x -> mobs.stream().mapToDouble(x::distanceToSqr).sum())).get();
                        best(m.position().add(0, m.getBbHeight() * 0.5, 0), 5, 1.6, 2, 0);
                    }
                });
            }
            if (r[0].equals("pith")) traps(sink, n, want);
            sink.add(n + "-end", List.of("tick unfreeze", "kill @e[tag=" + TrialCoreBlockEntity.MOB_TAG + "]"), 10, null);
        }
    }

    /** The quiet Hollow Pith's two traps as a player in the arena sees them: the shimmering blink trap, and a beam's warning and shot. */
    private static void traps(VisualPassTour.Sink sink, String n, String want) {
        sink.add(n + "-blink-start", List.of("tick unfreeze", "gamemode creative @s"), 60, () -> {
            Dungeon d = dungeon(want, false);
            if (d == null || !(end.getBlockEntity(d.core()) instanceof TrialCoreBlockEntity be)) return;
            var traps = be.hazards().traps();
            EndOverhaul.LOGGER.info("TOUR g2 blink traps {}", traps.stream().map(t -> t.at).toList());
            var p = player();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            if (!traps.isEmpty()) best(Vec3.atBottomCenterOf(traps.get(0).at).add(0, 0.3, 0), 4, 2.2, 1, 0);
            // a few ticks after a shimmer (one every 10 ticks), as bright as it gets
            freezeIn = 40 + (int) Math.floorMod(4 - end.getGameTime(), 10L);
        });
        sink.add(n + "-blink", List.of("gamemode spectator @s"), 20, null);
        for (int k = 0; k < 2; k++) {
            boolean fires = k == 1;
            String s = n + (fires ? "-beam-fire" : "-beam-warn");
            sink.add(s + "-start", List.of("tick unfreeze", "gamemode creative @s"), 50, () -> {
                Dungeon d = dungeon(want, false);
                if (d == null || !(end.getBlockEntity(d.core()) instanceof TrialCoreBlockEntity be)) return;
                var p = player();
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                Vec3 c = Vec3.atBottomCenterOf(d.core().above());
                best(c.add(0, 0.6, 0), 13, 5, 5, 45);
                Vec3 look = player().getLookAngle(), side = new Vec3(-look.z, 0, look.x).normalize(), fwd = new Vec3(look.x, 0, look.z).normalize();
                // the line runs across the view, a few blocks in front of the core
                Vec3 m = c.subtract(fwd.scale(4)), along = side.scale(DungeonConfig.arenaRadius());
                be.hazards().aim(end, m.subtract(along), m.add(along), DungeonConfig.beamWarnTicks());
                freezeIn = fires ? DungeonConfig.beamWarnTicks() + 6 : DungeonConfig.beamWarnTicks() - 4;
            });
            sink.add(s, List.of("gamemode spectator @s"), 20, null);
        }
    }

    // ---- Pulse Pods ----

    private static void pods(VisualPassTour.Sink sink) {
        for (int shot = 0; shot < 3; shot++) {
            int k = shot;
            sink.add("g2-pod-" + k, List.of(), k == 0 ? 360 : 100, () -> {
                Cluster c0 = lat.cluster(0, 0);
                int e = lat.settings().endScale();
                for (int reach = 1500; reach <= 24000; reach *= 2)
                    for (var s : HeartHollows.near(lat, c0.centerX() * (double) e, c0.centerZ() * (double) e, reach)) {
                        load(s.x(), s.z(), 32);
                        List<BlockPos> pods = new ArrayList<>();
                        for (BlockPos q : BlockPos.betweenClosed(s.x() - 24, s.floor() - 3, s.z() - 24, s.x() + 24, s.floor() + s.h() + 4, s.z() + 24))
                            if (end.getBlockState(q).is(ModUnder.PULSE_POD.get())) pods.add(q.immutable());
                        EndOverhaul.LOGGER.info("TOUR g2 heart hollow {} pods {}", s, pods.stream().map(q -> q.toShortString() + " age " + end.getBlockState(q).getValue(PulsePodBlock.AGE)).toList());
                        if (pods.isEmpty()) continue;
                        pods.sort(java.util.Comparator.comparingInt((BlockPos q) -> -end.getBlockState(q).getValue(PulsePodBlock.AGE)));
                        BlockPos q = pods.get(Math.min(k == 2 ? 1 : 0, pods.size() - 1));
                        var f = end.getBlockState(q).getValue(PulsePodBlock.FACING).getOpposite();
                        double out = k == 1 ? 7 : 2.6;
                        Vec3 at = Vec3.atCenterOf(q), from = at.add(f.getStepX() * out + f.getStepZ() * out * 0.4, k == 1 ? 1 : 0.4, f.getStepZ() * out + f.getStepX() * out * 0.4);
                        if (sees(from, at)) eye(from, at);
                        else best(at, out, 0.3, 0.6, 0);
                        return;
                    }
            });
        }
    }

    // ---- the guide's new pages ----

    private static void guide(VisualPassTour.Sink sink) {
        sink.add("g2-guide-go", List.of("gamemode creative @s", "clear @s", "effect give @s minecraft:night_vision infinite 0 true"), 60, () -> {
            gui(false);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN));
        });
        Object[][] pages = {{1, null, "list-travel"}, {6, null, "list-nature"}, {1, "trial_core"}, {1, "trial_vault"}, {1, "dungeon_themes"}, {1, "drowned_reliquary"}, {1, "gravity_set"}, {2, "chapter/dragon_fight"},
                {2, "crystal_towers"}, {2, "chain_anchor"}, {6, "elder_pith"}, {6, "rookery_stack"}, {6, "elder_duskcap"}, {6, "waymark_arches"}, {6, "shard_crown"},
                {6, "crystal_cathedral"}, {6, "kelp_bell"}, {6, "waymast"}, {6, "waypost"}, {6, "inverted_shelf"}, {6, "upfall_chandelier"}, {6, "deep_layer"},
                {6, "lantern_hollow"}, {6, "crystal_hollow"}, {6, "deep_breach"}, {6, "heart_hollow"}, {6, "pulse_pod"}, {6, "sky_layer"}, {6, "elder_perch"},
                {6, "stormglass"}, {6, "fixed_star"}};
        for (Object[] p : pages) {
            int cat = (Integer) p[0];
            String key = (String) p[1];
            sink.add("g2-guide-" + (key == null ? p[2] : key.replace("chapter/", "")), List.of(), 12, () -> Minecraft.getInstance().execute(() -> GuideScreen.openAt(cat, key, 0, "")));
        }
        sink.add("g2-guide-done", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)));
    }
}
