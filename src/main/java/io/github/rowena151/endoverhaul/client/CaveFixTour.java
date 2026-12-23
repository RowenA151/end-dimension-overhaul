package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.AmethystHush;
import io.github.rowena151.endoverhaul.under.BreachBreath;
import io.github.rowena151.endoverhaul.under.CrystalChoir;
import io.github.rowena151.endoverhaul.under.MothLead;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The hollows and the dungeon arenas as a player sees them, without night vision ({@code scripts/tour.sh cvf}, or
 * {@code cvf-heart}, {@code cvf-lantern}, {@code cvf-crystal}, {@code cvf-grotto}, {@code cvf-dun}, {@code cvf-trap}).
 */
final class CaveFixTour {
    private CaveFixTour() {}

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
        sink.add("cvf-go", List.of("tick unfreeze", "gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set noon",
                "weather clear", "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
                    Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                }));
        for (String part : List.of("heart", "lantern", "crystal", "choir", "grotto", "breach", "dun", "trap", "fight")) {
            String p = "cvf-" + part;
            if (onlys.stream().noneMatch(o -> o.startsWith(p) || p.startsWith(o))) continue;
            switch (part) {
                case "heart" -> cave(sink, UnderBiomes.HEART_HOLLOW, part);
                case "lantern" -> cave(sink, UnderBiomes.LANTERN_HOLLOW, part);
                case "crystal" -> cave(sink, UnderBiomes.CRYSTAL_HOLLOW, part);
                case "choir" -> cave(sink, UnderBiomes.CRYSTAL_HOLLOW, part);
                case "grotto" -> cave(sink, UnderBiomes.WEEPING_GROTTO, part);
                case "breach" -> breach(sink);
                case "dun" -> arenas(sink, onlys);
                case "fight" -> fights(sink);
                default -> traps(sink);
            }
        }
        sink.add("cvf-done", List.of("tick unfreeze"), 5, null);
    }

    // ---- helpers (server thread) ----

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    /** The column of a site's Weep: {x, z, its top, the pool it falls into}, or null. */
    private static int[] weep(String n) {
        CaveSites.Site s = SITES.get(n);
        if (s == null) return null;
        load(s.x(), s.z(), 40);
        Block tears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get();
        for (int x = s.sx() - 3; x <= s.sx() + 3; x++)
            for (int z = s.sz() - 3; z <= s.sz() + 3; z++) {
                int up = s.top() + 2, down = up;
                if (!end.getBlockState(new BlockPos(x, up, z)).is(tears)) continue;
                while (end.getBlockState(new BlockPos(x, up + 1, z)).is(tears)) up++;
                while (end.getBlockState(new BlockPos(x, down - 1, z)).is(tears)) down--;
                return new int[] {x, z, up, down};
            }
        return null;
    }

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void load(double x, double z, int r) {
        for (int cx = ((int) x - r) >> 4; cx <= ((int) x + r) >> 4; cx++)
            for (int cz = ((int) z - r) >> 4; cz <= ((int) z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    /** Puts the camera's eye at (x, y, z), looking at (fx, fy, fz). */
    private static void eye(double x, double y, double z, double fx, double fy, double fz) {
        double dx = fx - x, dy = fy - y, dz = fz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        player().teleportTo(end, x, y - 1.62, z, yaw, pitch);
        EndOverhaul.LOGGER.info("TOUR cvf eye {} {} {} looking at {} {} {}", (int) x, (int) y, (int) z, (int) fx, (int) fy, (int) fz);
    }

    private static boolean air(double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        BlockState s = end.getBlockState(p);
        return s.isAir() || !s.isSolidRender(end, p) && s.getCollisionShape(end, p).isEmpty();
    }

    /** Whether the camera has room at (x, y, z): nothing near it to fill the frame. */
    private static boolean roomy(double x, double y, double z) {
        if (!end.getBlockState(BlockPos.containing(x, y, z)).isAir()) return false;
        for (int k = 0; k < 8; k++) if (!air(x + Math.cos(k * Math.PI / 4) * 1.8, y, z + Math.sin(k * Math.PI / 4) * 1.8)) return false;
        return true;
    }

    /** Solid blocks crossed on the way from (x, y, z) to (fx, fy, fz), ends excluded. */
    private static int blocked(double x, double y, double z, double fx, double fy, double fz) {
        double len = Math.sqrt((fx - x) * (fx - x) + (fy - y) * (fy - y) + (fz - z) * (fz - z));
        int n = (int) Math.ceil(len * 2), hits = 0;
        for (int i = 2; i < n - 2; i++) {
            double t = i / (double) n;
            if (!air(x + (fx - x) * t, y + (fy - y) * t, z + (fz - z) * t)) hits++;
        }
        return hits;
    }

    /** The first open spot at {@code dist} from the target, round the compass (and a little up), with a clear view of it. */
    private static boolean around(double fx, double fy, double fz, double dist, double up, double startDeg) {
        for (double u : new double[] {up, up + 2, up - 1, up + 4})
            for (int a = 0; a < 24; a++) {
                double t = Math.toRadians(startDeg + a * 15);
                double x = fx + Math.cos(t) * dist, z = fz + Math.sin(t) * dist, y = fy + u;
                if (!roomy(x, y, z) || !air(x, y, z) || !air(x, y - 1, z) || !air(x, y + 0.8, z)) continue;
                if (blocked(x, y, z, fx, fy, fz) > 0) continue;
                eye(x, y, z, fx, fy, fz);
                return true;
            }
        return false;
    }

    /** The nearest block matching {@code what} to (x, y, z) within the box, or null. */
    private static BlockPos find(int x, int y, int z, int r, int y0, int y1, Predicate<BlockState> what) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int yy = y0; yy <= y1; yy++) {
                    if (!what.test(end.getBlockState(m.set(x + dx, yy, z + dz)))) continue;
                    double d = dx * dx + dz * dz + (yy - y) * (yy - y);
                    if (d < bd) {
                        bd = d;
                        best = m.immutable();
                    }
                }
        return best;
    }

    /** All blocks matching {@code what} in the box, nearest first. */
    private static List<BlockPos> findAll(int x, int y, int z, int r, int y0, int y1, Predicate<BlockState> what) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int yy = y0; yy <= y1; yy++)
                    if (what.test(end.getBlockState(m.set(x + dx, yy, z + dz)))) out.add(m.immutable());
        out.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(x, y, z)));
        return out;
    }

    /** A close view of the first block in {@code list} that has an open spot {@code dist} away with a clear line to it. */
    private static boolean closeUp(List<BlockPos> list, double dist, double up, String what) {
        int tries = 0;
        for (BlockPos b : list) {
            if (++tries > 60) break;
            if (around(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, dist, up, 30 * tries)) {
                EndOverhaul.LOGGER.info("TOUR cvf {} close-up at {}", what, b);
                return true;
            }
        }
        EndOverhaul.LOGGER.info("TOUR cvf no {} close-up ({} candidates)", what, list.size());
        return false;
    }

    private static CaveSites.Site nearest(String kind, int rings) {
        CaveSites sites = CaveBiomeDensity.sites(lat);
        int k = CaveBiomeDensity.kindIndex(sites, kind);
        if (k < 0) return null;
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < rings; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                        if (s != null) return s;
                    }
        return null;
    }

    /** A wide view across a domed chamber from its wall, low, at the far side's lower half. */
    private static int wideTolerance = 2;

    private static boolean chamberWide(CaveSites.Site s, double frac, double hFrac, double tFrac, int startA) {
        for (double f : new double[] {frac, frac - 0.1, frac - 0.2, frac + 0.08})
            for (int a = 0; a < 16; a++) {
                double t = Math.PI * 2 * ((a + startA) % 16) / 16;
                double x = s.x() + 0.5 + Math.cos(t) * s.rx() * f, z = s.z() + 0.5 + Math.sin(t) * s.rz() * f, y = s.floor() + s.h() * hFrac;
                if (!CaveSites.inChamber(s, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), 0)) continue;
                if (!roomy(x, y, z) || !air(x, y, z) || !air(x, y - 1, z)) continue;
                double fx = s.x() + 0.5 - Math.cos(t) * s.rx() * 0.35, fz = s.z() + 0.5 - Math.sin(t) * s.rz() * 0.35, fy = s.floor() + s.h() * tFrac;
                if (blocked(x, y, z, fx, fy, fz) > wideTolerance) continue;
                eye(x, y, z, fx, fy, fz);
                return true;
            }
        return false;
    }

    private static String summon(String type, double x, double y, double z, String nbt) {
        return "execute in minecraft:the_end run summon " + type + " " + x + " " + y + " " + z + " " + nbt;
    }

    private static void run(String cmd) {
        var src = player().createCommandSourceStack().withPermission(4);
        server.getCommands().performPrefixedCommand(src, cmd);
    }

    /** Logs how many moths fly in the hollow (and rest in its roosts), then looks across it. */
    private static void moths(String n, String when) {
        CaveSites.Site s = SITES.get(n);
        if (s == null) return;
        var room = new net.minecraft.world.phys.AABB(s.x() - s.rx() * 1.2, s.floor() - 2, s.z() - s.rz() * 1.2, s.x() + s.rx() * 1.2, s.top() + 4, s.z() + s.rz() * 1.2);
        var out = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.prey.ChorusMoth.class, room);
        int in = 0;
        var roosts = findAll(s.x(), s.top(), s.z(), 26, s.floor(), s.top() + 3, b -> b.is(block("endoverhaul:moth_roost")));
        for (BlockPos r : roosts) in += end.getBlockState(r).getValue(io.github.rowena151.endoverhaul.under.MothRoostBlock.MOTHS);
        EndOverhaul.LOGGER.info("TOUR cvf moths {}: {} out in the hollow at heights {} of {}, {} in {} roosts, life {}", when, out.size(),
                out.stream().map(m -> (int) m.getY() - s.floor()).toList(), s.h(), in, roosts.size(), io.github.rowena151.endoverhaul.domain.Domains.life(end, s.x(), s.z()));
        if (!chamberWide(s, 0.7, 0.35, 0.4, 3)) around(s.x() + 0.5, s.floor() + s.h() * 0.3, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.7, 3, 0);
    }

    /** Hovers at {@code at}. */
    private static void fly(Vec3 at) {
        player().getAbilities().flying = true;
        player().onUpdateAbilities();
        player().teleportTo(end, at.x, at.y, at.z, player().getYRot(), player().getXRot());
    }

    /** Goes {@code step} blocks on the way the moths lead, if they do, looks that way and logs where they are. */
    private static void led(double step) {
        Vec3 to = MothLead.leadsTo(player()), at = player().position();
        var moths = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.prey.ChorusMoth.class, player().getBoundingBox().inflate(16));
        EndOverhaul.LOGGER.info("TOUR cvf led to {} from {}, {} left, moths at {}", to, at, to == null ? -1 : (int) Math.hypot(to.x - at.x, to.z - at.z), moths.stream().map(m -> (int) m.distanceTo(player())).toList());
        if (to == null) return;
        Vec3 way = to.subtract(at).multiply(1, step > 0 ? 0 : 1, 1).normalize(), on = at.add(way.scale(step));
        if (step > 0) {
            int ground = end.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(on.x), (int) Math.floor(on.z));
            if (ground > end.getMinBuildHeight() + 1) on = new Vec3(on.x, Math.clamp(ground + 0.5, Math.max(at.y - 3, 50), Math.max(at.y, 50) + 8), on.z);
        }
        player().setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        player().setXRot((float) Math.toDegrees(-Math.asin(way.y)));
        fly(on);
    }

    /** Holds or lets go the keys to walk on and to climb. */
    private static void keys(boolean forward, boolean jump) {
        Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.keyUp.setDown(forward);
            Minecraft.getInstance().options.keyJump.setDown(jump);
        });
    }

    /** One look at the climb out of the hollow {@code n}: into the vine at its foot the first time, up it, and at the top along the root. */
    private static void climb(String n) {
        CaveSites.Site s = SITES.get(n);
        if (s == null) return;
        Vec3 at = player().position();
        EndOverhaul.LOGGER.info("TOUR cvf climb at {}", at);
        if (at.y < s.floor() - 4 || Math.hypot(at.x - s.sx() - 0.5, at.z - s.sz() - 0.5) > 1 && at.y < s.top()) {
            player().teleportTo(end, s.sx() + 0.5, s.floor() + 3, s.sz() + 0.5, player().getYRot(), -20);
            keys(false, true);
            return;
        }
        if (Math.hypot(at.x - s.sx() - 0.5, at.z - s.sz() - 0.5) > 1) { // ashore
            keys(false, false);
            return;
        }
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) { // the root: chorus wood under the step beside the vine, open over it
            BlockPos step = player().blockPosition().relative(d);
            if (!end.getBlockState(step).isAir() || !end.getBlockState(step.below()).isSolidRender(end, step.below()) || !end.getBlockState(step.relative(d)).isAir() || at.y < s.top() + 10) continue;
            player().teleportTo(end, at.x, at.y, at.z, d.toYRot(), 15);
            keys(true, true);
            return;
        }
    }

    // ---- the domed cave biomes ----

    private static final java.util.Map<String, CaveSites.Site> SITES = new java.util.HashMap<>();

    /** Looks at the way in of the nearest {@code kind} from {@code dist} blocks off, {@code up} over it, from the clearest side. */
    private static void mouth(String kind, double dist, double up) {
        mouth(kind, dist, up, 20);
    }

    /** {@code from}: the bearing looked from, where there is room, degrees. */
    private static void mouth(String kind, double dist, double up, int from) {
        CaveSites.Site s = nearest(kind, 64);
        if (s == null) return;
        load(s.x(), s.z(), (int) Math.max(64, dist + 16));
        double[] a = CaveSites.axis(s, s.top() + 20);
        int ground = 0, n = 0;
        for (int k = 0; k < 8; k++) {
            double t = k * Math.PI / 4, d = s.kind().mouthR() * 1.3 + 8;
            int y = end.getHeight(Heightmap.Types.WORLD_SURFACE, (int) (a[0] + Math.cos(t) * d), (int) (a[1] + Math.sin(t) * d));
            if (y > s.top() && y < s.top() + 40) {
                ground += y;
                n++;
            }
        }
        double fy = n == 0 ? s.top() + 16 : ground / (double) n;
        if (!around(a[0], fy + 1.5, a[1], dist, up, from)) eye(a[0] + dist, fy + up + 8, a[1], a[0], fy, a[1]);
    }

    private static void cave(VisualPassTour.Sink sink, String kind, String n) {
        String p = "cvf-" + n;
        sink.add(p + "-wide", List.of(), 360, () -> {
            CaveSites.Site s = nearest(kind, 64);
            EndOverhaul.LOGGER.info("TOUR cvf {} site {}", n, s);
            if (s == null) return;
            SITES.put(n, s);
            wideTolerance = n.equals("heart") ? 0 : 2;
            load(s.x(), s.z(), 40);
            if (!chamberWide(s, 0.8, 0.35, 0.25, 0)
                    && !around(s.x() + 0.5, s.floor() + s.h() * 0.3, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.8, 3, 0)
                    && !around(s.x() + 0.5, s.floor() + s.h() * 0.3, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.6, 2, 0))
                EndOverhaul.LOGGER.info("TOUR cvf no wide view in {}", n);
        });
        sink.add(p + "-wide2", List.of(), 140, () -> {
            CaveSites.Site s = SITES.get(n);
            if (s == null) return;
            if (!chamberWide(s, 0.7, 0.6, 0.2, 7)) around(s.x() + 0.5, s.floor() + s.h() * 0.25, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.75, 6, 160);
        });
        // the way in as a player comes on it: from the ground beside it, and from a glide over it
        sink.add(p + "-mouth", List.of(), 360, () -> mouth(kind, 22, 5));
        sink.add(p + "-mouthside", List.of(), 200, () -> mouth(kind, 30, 6, 110));
        sink.add(p + "-mouthfar", List.of(), 200, () -> mouth(kind, 44, 12));
        sink.add(p + "-mouthaway", List.of(), 300, () -> mouth(kind, 96, 14));
        switch (n) {
            case "grotto" -> {
                sink.add(p + "-weep", List.of(), 140, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // the Weep: Weeping Stone round the shaft's foot, seen from the pools
                    var w = findAll(s.sx(), s.top(), s.sz(), 26, s.floor(), s.top() + 4, b -> b.is(block("endoverhaul:weeping_stone")));
                    closeUp(w, 8, -3, "weeping stone");
                });
                sink.add(p + "-pools", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    var pools = findAll(s.x(), s.floor(), s.z(), 26, s.floor() - 2, s.top(), b -> b.is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get()));
                    if (pools.isEmpty()) return;
                    BlockPos q = pools.get(pools.size() / 3);
                    if (!around(q.getX() + 0.5, q.getY() + 1, q.getZ() + 0.5, 3.2, 0.9, 0)) closeUp(pools, 6, 2, "grotto pool");
                });
                // the Weep from the ground and from the pools, a survival player riding it, and what lives here after some minutes
                sink.add(p + "-fall", List.of(), 160, () -> {
                    int[] w = weep(n);
                    if (w != null) around(w[0] + 0.5, w[2] - 8, w[1] + 0.5, 15, 3, 0);
                });
                sink.add(p + "-fallin", List.of(), 160, () -> {
                    int[] w = weep(n);
                    if (w != null) around(w[0] + 0.5, w[3] + 3, w[1] + 0.5, 9, 3, 0);
                });
                sink.add(p + "-lift", List.of("gamemode survival @s", "effect clear @s"), 40, () -> {
                    int[] w = weep(n);
                    if (w != null) player().teleportTo(end, w[0] + 0.5, w[3] + 0.2, w[1] + 0.5, 0, -30);
                });
                for (int i = 0; i < 4; i++) sink.add(p + "-lift" + i, List.of(), 50, () -> EndOverhaul.LOGGER.info("TOUR cvf grotto lift: {} at {}, health {}", player().gameMode.getGameModeForPlayer(), player().position(), player().getHealth()));
                sink.add(p + "-life", List.of("gamemode creative @s", "gamerule doMobSpawning true", "difficulty normal"), 40, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s != null) around(s.x() + 0.5, s.floor() + 3, s.z() + 0.5, 11, 4, 0);
                    player().getAbilities().flying = true;
                    player().onUpdateAbilities();
                });
                for (int i = 0; i < 6; i++) sink.add(p + "-life" + i, List.of(), 900, () -> {
                    var box = new net.minecraft.world.phys.AABB(player().blockPosition()).inflate(40);
                    EndOverhaul.LOGGER.info("TOUR cvf grotto life: frogs {}, cubes {}, froglights dropped {}", end.getEntitiesOfClass(io.github.rowena151.endoverhaul.pond.TearFrog.class, box).size(),
                            end.getEntitiesOfClass(io.github.rowena151.endoverhaul.pond.TearCube.class, box).stream().map(c -> c.getSize()).toList(),
                            end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).stream().map(e -> e.getItem().toString()).toList());
                });
                sink.add(p + "-lifeend", List.of("gamemode spectator @s", "gamerule doMobSpawning false"), 10, null);
            }
            case "lantern" -> {
                sink.add(p + "-roost", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    var r = findAll(s.x(), s.top(), s.z(), 26, s.floor(), s.top() + 3, b -> b.is(block("endoverhaul:moth_roost")));
                    if (r.isEmpty()) return;
                    closeUp(r, 4, 0.5, "moth roost");
                });
                // moths round a torch lead to the niche, up the flue and off to another cave
                sink.add(p + "-lead", List.of("gamerule doMobSpawning true", "time set noon", "gamemode creative @s", "item replace entity @s weapon.mainhand with torch"), 200, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    BlockPos niche = MothLead.niche(end, s);
                    double a = niche == null ? 0 : Math.atan2(niche.getZ() - s.z(), niche.getX() - s.x()) + Math.PI;
                    fly(new Vec3(s.x() + 0.5 + Math.cos(a) * 4, s.floor() + 3, s.z() + 0.5 + Math.sin(a) * 4));
                });
                for (int i = 0; i < 4; i++) sink.add(p + "-lead-in" + i, List.of(), 60, () -> led(0));
                sink.add(p + "-lead-open", List.of(), 140, () -> {
                    BlockPos niche = SITES.get(n) == null ? null : MothLead.niche(end, SITES.get(n));
                    if (niche != null) end.removeBlock(niche, false);
                });
                for (int i = 0; i < 9; i++) {
                    int k = i;
                    sink.add(p + "-lead-up" + i, List.of(), 45, () -> {
                        CaveSites.Site s = SITES.get(n);
                        if (s == null) return;
                        int y = s.top() - 3 + 4 * k;
                        double[] a = CaveSites.axis(s, y);
                        fly(new Vec3(a[0], y, a[1]));
                        led(0);
                    });
                }
                for (int i = 0; i < 80; i++) sink.add(p + "-lead-off" + i, List.of(), 14, () -> led(4));
                // up the vine and ashore on real keys: jump held, then forward to the land
                sink.add(p + "-climb", List.of("gamemode survival @s", "effect clear @s", "effect give @s resistance infinite 4 true", "item replace entity @s weapon.mainhand with air"), 40, () -> climb(n));
                for (int i = 0; i < 9; i++) sink.add(p + "-climb" + i, List.of(), 45, () -> climb(n));
                sink.add(p + "-climbend", List.of("gamemode spectator @s"), 40, () -> {
                    keys(false, false);
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    double[] a = CaveSites.axis(s, s.top() + 20);
                    int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, s.sx() + 12, s.sz() + 12) + 9;
                    player().teleportTo(end, a[0] + 11, y, a[1] + 11, 135, 32);
                });
                // a day, a night and the next day in the hollow: each stop logs the moths left by the one before
                sink.add(p + "-moths", List.of("gamerule doMobSpawning true", "time set noon"), 700, () -> moths(n, "arriving"));
                sink.add(p + "-moths-night", List.of("time set midnight"), 1300, () -> moths(n, "by day"));
                sink.add(p + "-moths-later", List.of("time set noon"), 1300, () -> moths(n, "at night"));
                sink.add(p + "-moths-end", List.of("gamerule doMobSpawning false"), 5, () -> moths(n, "the day after"));
            }
            case "crystal" -> {
                sink.add(p + "-tree", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // the Choir Tree's trunk is the chamber's middle column
                    if (!around(s.x() + 0.5, s.floor() + s.h() * 0.45, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.7, -1, 20))
                        around(s.x() + 0.5, s.floor() + 4, s.z() + 0.5, 8, 0, 20);
                });
                sink.add(p + "-crawlers", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // an open bit of floor in the chamber with room round it; crawlers on it, the camera low beside them
                    for (int a = 0; a < 32; a++) {
                        double t = a * Math.PI / 16, f = 0.35 + (a % 4) * 0.12;
                        int fx = (int) Math.floor(s.x() + Math.cos(t) * s.rx() * f), fz = (int) Math.floor(s.z() + Math.sin(t) * s.rz() * f);
                        int fy = s.floor() + 4;
                        while (fy > s.floor() - 3 && air(fx + 0.5, fy - 1, fz + 0.5)) fy--;
                        boolean open = true;
                        for (int i = -2; i <= 2 && open; i++)
                            for (int j = -2; j <= 2 && open; j++) open = air(fx + i + 0.5, fy + 0.5, fz + j + 0.5) && air(fx + i + 0.5, fy + 1.5, fz + j + 0.5);
                        if (!open) continue;
                        double cx = fx + 0.5 + Math.cos(t) * 5, cz = fz + 0.5 + Math.sin(t) * 5;
                        if (!air(cx, fy + 1.6, cz) || blocked(cx, fy + 1.6, cz, fx + 0.5, fy + 0.4, fz + 0.5) > 0) continue;
                        eye(cx, fy + 1.6, cz, fx + 0.5, fy + 0.3, fz + 0.5);
                        break;
                    }
                });
            }
            case "choir" -> {
                // the crystals ringing one after another, then the tree's song, from one spot
                sink.add(p + "-still", List.of(), 100, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s != null && !chamberWide(s, 0.7, 0.6, 0.35, 7)) chamberWide(s, 0.8, 0.35, 0.25, 0);
                });
                for (int i = 0; i < 4; i++) {
                    int k = i;
                    sink.add(p + "-ring" + i, List.of(), 12, () -> {
                        var h = CrystalChoir.at(end, player().blockPosition());
                        for (int v = k; h != null && v < h.size(); v += 4)
                            EndOverhaul.LOGGER.info("TOUR cvf choir voice {} of {}: {}, singing {}", v, h.size(), AmethystHush.ring(end, h.middle(v)), h.singing());
                    });
                }
                for (int i = 0; i < 6; i++) sink.add(p + "-song" + i, List.of(), i < 4 ? 28 : 60, () -> {});
            }
            case "heart" -> {
                sink.add(p + "-cradle", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    BlockPos c = HeartHollows.cradle(s);
                    EndOverhaul.LOGGER.info("TOUR cvf heart cradle {} is {}", c, end.getBlockState(c));
                    if (!around(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 6, 1, 0)) around(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 4, 0, 0);
                });
                sink.add(p + "-tree", List.of(), 140, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // the whole tree from low by the wall: look at the trunk's near face, a few blocks up
                    boolean done = false;
                    for (int a = 0; a < 24 && !done; a++) {
                        double t = a * Math.PI / 12;
                        for (double f : new double[] {0.85, 0.75, 0.65}) {
                            double x = s.x() + 0.5 + Math.cos(t) * s.rx() * f, z = s.z() + 0.5 + Math.sin(t) * s.rz() * f, y = s.floor() + 3.6;
                            double tx = s.x() + 0.5 + Math.cos(t) * 3, tz = s.z() + 0.5 + Math.sin(t) * 3, ty = s.floor() + s.h() * 0.45;
                            if (!air(x, y, z) || !air(x, y - 1, z) || blocked(x, y, z, tx, ty, tz) > 0) continue;
                            eye(x, y, z, tx, ty, tz);
                            done = true;
                            break;
                        }
                    }
                });
                // the same view at three points of the beat: its light running out through the wood
                sink.add(p + "-beat1", List.of(), 130, () -> {});
                sink.add(p + "-beat2", List.of(), 47, () -> {});
                sink.add(p + "-beat3", List.of(), 47, () -> {});
            }
            default -> {}
        }
    }

    /** Sets obsidian on every vent of the toured breach and looks up its shaft. */
    private static void stopVents(String p) {
        CaveSites.Site s = SITES.get("breach");
        var b = s == null ? null : BreachBreath.at(end, new BlockPos(s.sx(), 40, s.sz()), 8);
        if (b == null) return;
        BreachBreath.close(end, b); // the tour world remembers the last tour's blow
        b = BreachBreath.at(end, new BlockPos(s.sx(), 40, s.sz()), 8);
        for (BlockPos v : b.ventSpots()) end.setBlockAndUpdate(v.above(), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState());
        EndOverhaul.LOGGER.info("TOUR {} stopped {} vents, mouth {}", p, b.vents(), b.shape().mouth());
        double[] a = CaveSites.axis(s, s.top() + 8), t = CaveSites.axis(s, 60);
        eye(a[0], s.top() + 8, a[1], t[0], 60, t[1]);
    }

    /** The way down a Deep Breach: its mouth, the shaft from the lip, a rest ledge, the Throat and the landing slab under it. */
    private static void breach(VisualPassTour.Sink sink) {
        String p = "cvf-breach";
        sink.add(p + "-mouth", List.of(), 360, () -> {
            CaveSites.Site s = nearest(UnderBiomes.DEEP_BREACH, 64);
            EndOverhaul.LOGGER.info("TOUR cvf breach site {}", s);
            if (s == null) return;
            SITES.put("breach", s);
            mouth(UnderBiomes.DEEP_BREACH, 26, 8);
        });
        sink.add(p + "-mouthaway", List.of(), 300, () -> mouth(UnderBiomes.DEEP_BREACH, 96, 14));
        sink.add(p + "-down", List.of(), 160, () -> {
            CaveSites.Site s = SITES.get("breach");
            if (s == null) return;
            int y = s.kind().breach().mouthFromY() + 6;
            double[] a = CaveSites.axis(s, y), b = CaveSites.axis(s, s.top() + 4);
            eye(a[0], y, a[1], b[0] + 2, s.top() + 4, b[1]);
        });
        sink.add(p + "-ledge", List.of(), 160, () -> {
            CaveSites.Site s = SITES.get("breach");
            if (s == null) return;
            int step = Math.max(1, s.kind().ledgeStep()), y = s.top() + step * 2;
            double[] a = CaveSites.axis(s, y + 3);
            double t = CaveSites.ledgeAngle(s, y), r = s.kind().shaftR();
            eye(a[0] - Math.cos(t) * r * 0.6, y + 4, a[1] - Math.sin(t) * r * 0.6, a[0] + Math.cos(t) * r, y + 1, a[1] + Math.sin(t) * r);
        });
        // every vent stopped, seen from the ledge as it strains and blows, then a survival player thrown out of it
        sink.add(p + "-blow", List.of(), 60, () -> stopVents(p));
        for (int i = 0; i < 12; i++) sink.add(p + "-blow" + i, List.of(), 18, () -> {
            CaveSites.Site s = SITES.get("breach");
            var b = s == null ? null : BreachBreath.at(end, new BlockPos(s.sx(), 40, s.sz()), 8);
            EndOverhaul.LOGGER.info("TOUR cvf breach {} player {} {}", b == null ? "?" : b.phase(), player().gameMode.getGameModeForPlayer(), player().position());
            if (b != null && b.phase() == BreachBreath.Phase.STRAIN && player().isSpectator()) {
                BlockPos v = null; // standing room on the lowest ledge, by its vent
                for (BlockPos q : BlockPos.withinManhattan(b.ventSpots().get(0).above(), 4, 2, 4))
                    if (end.getBlockState(q).isAir() && end.getBlockState(q.above()).isAir() && end.getBlockState(q.below()).isSolidRender(end, q.below())) {
                        v = q.immutable();
                        break;
                    }
                if (v == null) return;
                double[] a = CaveSites.axis(s, 60);
                player().setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                eye(v.getX() + 0.5, v.getY() + 1.62, v.getZ() + 0.5, a[0], 60, a[1]);
            }
        });
        sink.add(p + "-after", List.of("gamemode spectator"), 40, () -> {});
        // and once more with its breath back, from over the rim
        sink.add(p + "-rim", List.of(), 60, () -> {
            CaveSites.Site s = SITES.get("breach");
            if (s == null) return;
            stopVents(p);
            mouth(UnderBiomes.DEEP_BREACH, 24, 10);
        });
        for (int i = 0; i < 12; i++) sink.add(p + "-rim" + i, List.of(), 18, () -> {});
        sink.add(p + "-slab", List.of(), 160, () -> {
            CaveSites.Site s = SITES.get("breach");
            if (s == null) return;
            double[] c = CaveSites.slabCentre(s);
            double r = CaveSites.slabRadius(s);
            if (!around(c[0], CaveSites.slabTop(s) + 2, c[1], r + 4, 7, 100)) around(c[0], CaveSites.slabTop(s) + 2, c[1], r * 0.8, 5, 100);
        });
        sink.add(p + "-slablow", List.of(), 140, () -> {
            CaveSites.Site s = SITES.get("breach");
            if (s == null) return;
            double[] c = CaveSites.slabCentre(s);
            around(c[0], CaveSites.slabTop(s) + 2, c[1], CaveSites.slabRadius(s) * 0.7, 1, 220);
        });
    }

    // ---- the arenas ----

    private static final java.util.Map<ArenaStyle, BlockPos> CORES = new java.util.EnumMap<>(ArenaStyle.class);

    /** The core of the nearest free-standing arena of a style. */
    private static BlockPos core(ArenaStyle style) {
        if (CORES.containsKey(style)) return CORES.get(style);
        Cluster c0 = lat.cluster(0, 0);
        double e = lat.settings().endScale(), ox = c0.centerX() * e, oz = c0.centerZ() * e;
        BlockPos out = null;
        for (WildDungeonSites.Site s : WildDungeonSites.near(lat, ox, oz, 16_000)) {
            if (s.style() != style) continue;
            load(s.x(), s.z(), 40);
            for (int cx = -1; cx <= 1 && out == null; cx++)
                for (int cz = -1; cz <= 1 && out == null; cz++)
                    for (var be : end.getChunk((s.x() >> 4) + cx, (s.z() >> 4) + cz).getBlockEntities().values())
                        if (be instanceof TrialCoreBlockEntity) out = be.getBlockPos();
            EndOverhaul.LOGGER.info("TOUR cvf {} at {} {} ({} from spawn's cluster), core {}, own ground {}", style, s.x(), s.z(), (int) s.distance(ox, oz), out, s.home());
            if (out != null) break;
        }
        CORES.put(style, out);
        return out;
    }

    /** From {@code dist} away and {@code up} over (x, y, z), the bearing with the clearest view of it. */
    private static void view(Vec3 at, double dist, double up, double spread, double startDeg) {
        Vec3 best = null;
        int least = Integer.MAX_VALUE;
        for (int k = 0; k < 24; k++) {
            double a = Math.toRadians(startDeg + k * 15);
            Vec3 e = at.add(Math.cos(a) * dist, up, Math.sin(a) * dist);
            if (!roomy(e.x, e.y, e.z) || !air(e.x, e.y, e.z) || !air(e.x, e.y - 1, e.z)) continue;
            int n = blocked(e.x, e.y, e.z, at.x, at.y, at.z) * 2;
            for (int s = -1; s <= 1; s += 2) n += blocked(e.x, e.y, e.z, at.x - Math.sin(a) * spread * s, at.y, at.z + Math.cos(a) * spread * s);
            if (n < least) {
                least = n;
                best = e;
            }
        }
        if (best == null) best = at.add(dist, up, 0);
        eye(best.x, best.y, best.z, at.x, at.y, at.z);
    }

    private static void arenas(VisualPassTour.Sink sink, List<String> onlys) {
        for (ArenaStyle style : ArenaStyle.values()) {
            if (style == ArenaStyle.WAYFARER) continue;
            String n = "cvf-dun-" + style.name().toLowerCase(Locale.ROOT).replace("_", "");
            if (onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            sink.add(n, List.of(), 320, () -> {
                BlockPos c = core(style);
                if (c != null) view(Vec3.atCenterOf(c).add(0, 2, 0), 34, 17, 8, 30);
            });
            sink.add(n + "-low", List.of(), 60, () -> {
                BlockPos c = core(style);
                if (c != null) view(Vec3.atCenterOf(c).add(0, 2.5, 0), 11.5, 2.2, 5, 200);
            });
        }
    }

    /** The Hollow Pith's traps as a fighter in its arena sees them. */
    private static void traps(VisualPassTour.Sink sink) {
        // The core first: the client only knows of a block's drawing once it has built its piece of land, which it does on sight.
        sink.add("cvf-trap-core", List.of(), 320, () -> {
            server.tickRateManager().setFrozen(false);
            BlockPos c = core(ArenaStyle.HOLLOW_PITH);
            if (c != null) view(Vec3.atCenterOf(c), 10, 3, 5, 45);
        });
        String[] shots = {"blink", "blink-wind", "beam-warn", "beam-fire"};
        for (int i = 0; i < shots.length; i++) {
            int k = i;
            sink.add("cvf-trap-" + shots[k] + "-start", List.of(), 60, () -> {
                server.tickRateManager().setFrozen(false);
                player().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                BlockPos c = core(ArenaStyle.HOLLOW_PITH);
                if (c == null || !(end.getBlockEntity(c) instanceof TrialCoreBlockEntity be)) return;
                var p = player();
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                if (k == 0 && be.hazards().traps().isEmpty()) {
                    boolean ok = be.tryStart(p, net.minecraft.world.item.ItemStack.EMPTY, io.github.rowena151.endoverhaul.dungeon.DungeonThemes.byId("endoverhaul:hollow_pith_quiet").orElseThrow());
                    be.arriveNow(end);
                    be.liveMobs().forEach(net.minecraft.world.entity.Entity::discard);
                    EndOverhaul.LOGGER.info("TOUR cvf quiet pith started {}, {} traps", ok, be.hazards().traps().size());
                }
                if (k < 2) {
                    var traps = be.hazards().traps();
                    if (traps.isEmpty()) return;
                    Vec3 t = Vec3.atBottomCenterOf(traps.get(0).at);
                    view(t.add(0, 0.3, 0), 5, 2, 1, 0);
                    if (k == 1) {
                        // something steps on it, 30 ticks from now
                        be.hazards().setOff(traps.get(0), end.getGameTime() + 30);
                        freezeIn = 30 + DungeonConfig.blinkWindupTicks() / 2;
                    } else freezeIn = 40;
                    return;
                }
                Vec3 m0 = Vec3.atBottomCenterOf(c.above());
                view(m0.add(0, 0.6, 0), 10, 3, 5, 45);
                Vec3 look = p.getLookAngle(), side = new Vec3(-look.z, 0, look.x).normalize(), fwd = new Vec3(look.x, 0, look.z).normalize();
                Vec3 m = m0.subtract(fwd.scale(3)), along = side.scale(DungeonConfig.arenaRadius());
                be.hazards().aim(end, m.subtract(along), m.add(along), DungeonConfig.beamWarnTicks());
                freezeIn = k == 3 ? DungeonConfig.beamWarnTicks() + 3 : DungeonConfig.beamWarnTicks() * 2 / 3;
            });
            sink.add("cvf-trap-" + shots[k], List.of(), 20, () -> player().setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
        }
    }

    /** The arena fights: squads marked and stepping out, the last wave's leader, and each kind of strike marked and landing. */
    private static void fights(VisualPassTour.Sink sink) {
        record Shot(String name, ArenaStyle style, String theme, int wave, int freeze, io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind kind) {}
        var pulse = io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.PULSE;
        var fall = io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.FALL;
        var lift = io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.LIFT;
        int warn = DungeonConfig.arriveWarnTicks();
        List<Shot> shots = List.of(new Shot("marks", ArenaStyle.CHAIN_FORGE, "chain_forge_alive", 0, warn * 2 / 3, null), new Shot("squad", ArenaStyle.CHAIN_FORGE, "chain_forge_alive", 0, warn + 8, null),
                new Shot("leader-mark", ArenaStyle.CHAIN_FORGE, "chain_forge_alive", 2, 60 + warn * 2 / 3, null), new Shot("leader", ArenaStyle.CHAIN_FORGE, "chain_forge_alive", 2, 60 + warn + 20, null),
                new Shot("pulse-warn", ArenaStyle.CHAIN_FORGE, "chain_forge_alive", 1, 24, pulse), new Shot("pulse", ArenaStyle.CHAIN_FORGE, "chain_forge_alive", 1, DungeonConfig.pulseWarnTicks() + 16, pulse),
                new Shot("fall-mark", ArenaStyle.FALLEN_SPIRE, "fallen_spire_alive", 1, 18, fall), new Shot("fall", ArenaStyle.FALLEN_SPIRE, "fallen_spire_alive", 1, DungeonConfig.fallWarnTicks() - 5, fall),
                new Shot("lift-mark", ArenaStyle.SPOREHALL, "sporehall_alive", 1, 20, lift), new Shot("lift", ArenaStyle.SPOREHALL, "sporehall_alive", 1, DungeonConfig.liftWarnTicks() - 1, lift));
        ArenaStyle before = null;
        for (Shot sh : shots) {
            boolean moved = sh.style() != before;
            before = sh.style();
            sink.add("cvf-fight-" + sh.name() + "-go", List.of(), moved ? 320 : 20, () -> {
                server.tickRateManager().setFrozen(false);
                player().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                player().getAbilities().flying = true;
                player().onUpdateAbilities();
                BlockPos c = core(sh.style());
                if (c != null) view(Vec3.atBottomCenterOf(c).add(0, 1, 0), 10.5, 4, 5, 200);
            });
            sink.add("cvf-fight-" + sh.name() + "-start", List.of(), 130, () -> {
                BlockPos c = core(sh.style());
                if (c == null || !(end.getBlockEntity(c) instanceof TrialCoreBlockEntity be)) return;
                long now = end.getGameTime();
                be.liveMobs().forEach(net.minecraft.world.entity.Entity::discard);
                be.run().restore(io.github.rowena151.endoverhaul.dungeon.TrialRun.Phase.IDLE, 0, 0, 0, 0, false, java.util.Set.of(), java.util.Map.of());
                var t = io.github.rowena151.endoverhaul.dungeon.DungeonThemes.byId("endoverhaul:" + sh.theme()).orElseThrow();
                // a run of only the wave wanted, so that it comes first
                var one = new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Theme(t.id(), t.biomes(), t.life(), t.weight(), List.of(t.waves().get(sh.wave())), t.loot(), t.hazards());
                EndOverhaul.LOGGER.info("TOUR cvf fight {} started {}", sh.name(), be.tryStart(player(), net.minecraft.world.item.ItemStack.EMPTY, one));
                if (sh.kind() == pulse) be.hazards().mark(end, pulse, Vec3.atBottomCenterOf(c), DungeonConfig.pulseWarnTicks());
                else if (sh.kind() != null)
                    for (int i = 0; i < 3; i++)
                        be.hazards().mark(end, sh.kind(), Vec3.atBottomCenterOf(c.offset(i == 0 ? 4 : i == 1 ? -4 : 1, 0, i == 0 ? 2 : i == 1 ? 3 : -5)),
                                (sh.kind() == fall ? DungeonConfig.fallWarnTicks() : DungeonConfig.liftWarnTicks()) + i * 4);
                freezeIn = sh.freeze();
            });
            sink.add("cvf-fight-" + sh.name(), List.of(), 20, () -> player().setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
        }
    }
}
