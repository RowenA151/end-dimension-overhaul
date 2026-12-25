package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

/**
 * Films a scripted scene inside the running game, one exact picture at a time.
 *
 * <p>Start the game with {@code -Dendfilm.scene=film/scene.json} (or have {@code film/GO} beside it) and open a world. The
 * scene file names a place, actors on timed curves, and shots. The game's own clock is then held: each picture is drawn
 * as often as wanted (motion blur, and shaders that settle over several frames), the clock moves by one step, and server
 * and client tick when it says so. So the film is smooth and the same every time, however slow a frame is to draw.
 * Pictures land in {@code film/out/}.
 */
public final class Director {
    static final Logger LOG = LogUtils.getLogger();
    private static final Minecraft MC = Minecraft.getInstance();

    static Vec3 origin = Vec3.ZERO;
    static final Map<String, Actor> cast = new LinkedHashMap<>();

    private enum Step { IDLE, SETTLE, PREROLL, ROLL, DONE }

    private static Step step = Step.IDLE;
    private static JsonObject scene;
    private static JsonArray shots, events;
    private static int shot, frame, sub, subs, wait, fps, width, height, nextEvent;
    private static volatile double sceneTime;
    private static double shutter, shotStart, shotEnd, preroll;
    private static volatile boolean held;
    private static volatile long clock;
    private static long heldFrom;
    private static int serverBase;
    private static int[] sum;
    private static ByteBuffer pixels;
    private static ThreadPoolExecutor writer;
    private static File out;
    private static Vec3 eye = Vec3.ZERO, at = Vec3.ZERO;
    private static double fov = 70, roll, aperture, sharp;
    private static Lens lens;
    private static final java.util.List<String> marks = new java.util.ArrayList<>();

    private Director() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> {
            scope();
            if (step == Step.PREROLL || step == Step.ROLL) Pilot.tick();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e) -> Understudy.tickAll());
        NeoForge.EVENT_BUS.addListener(Director::heard);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<?, ?> e) -> Acting.begin(e));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLivingEvent.Post<?, ?> e) -> Acting.end(e));
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre e) -> {
            if (cast.isEmpty() || !e.getEntity().level().isClientSide) return;
            for (Actor a : cast.values()) if (a.entity == e.getEntity()) a.beforeTick(sceneTime);
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> before(e.getPartialTick().getGameTimeDeltaPartialTick(true)));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> after());
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            if (step == Step.IDLE || step == Step.DONE || Pilot.on()) return;
            Vec3 d = at.subtract(eye);
            e.setYaw((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
            e.setPitch((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
            e.setRoll((float) roll);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (step != Step.IDLE && step != Step.DONE) e.setFOV(Pilot.on() ? fov * e.getFOV() / MC.options.fov().get() : fov); // whoever flies sees wider the faster it goes
        });
    }

    public static boolean clockHeld() {
        return held;
    }

    public static long nanos() {
        return clock;
    }

    /** The packed light on an entity, raised to its actor's own {@code light}. */
    public static int lit(Entity entity, int packed) {
        if (Pilot.on() && entity == MC.player) return LightTexture.pack(Math.max(LightTexture.block(packed), Pilot.light()), LightTexture.sky(packed));
        for (Actor a : cast.values()) if (a.entity == entity) return LightTexture.pack(Math.max(LightTexture.block(packed), a.light), LightTexture.sky(packed));
        return packed;
    }

    /** Turns an actor about its middle as the scene says. */
    public static void turn(Entity e, PoseStack pose) {
        if (cast.isEmpty()) return;
        for (Actor a : cast.values())
            if (a.entity == e) {
                Quaternionf q = a.spin(sceneTime);
                float h = e.getBbHeight() * 0.5F;
                pose.translate(0, h, 0);
                pose.mulPose(q);
                pose.translate(0, -h, 0);
                float[] tall = a.rig == null ? null : a.rig.at("stretch", sceneTime); // squashed and drawn out, its bulk kept
                if (tall != null) pose.scale(1 / Mth.sqrt(tall[0]), tall[0], 1 / Mth.sqrt(tall[0]));
            }
    }

    // ---- setting up ----

    private static int inWorld;

    private static void tick() {
        if (MC.level == null || MC.player == null || MC.getSingleplayerServer() == null) return;
        // an open stage (endfilm.stay) takes one scene after another: whatever is put at film/next.json
        boolean stay = Boolean.getBoolean("endfilm.stay");
        File next = new File(MC.gameDirectory, "film/next.json");
        if (stay && ++inWorld == 60) {
            LOG.info("FILM stage open");
            try {
                Files.writeString(new File(MC.gameDirectory, "film/game.pid").toPath(), Long.toString(ProcessHandle.current().pid()));
            } catch (java.io.IOException x) {
                LOG.warn("FILM could not write its process number", x);
            }
        }
        if (stay && inWorld >= 60) beat();
        if (stay && inWorld % 20 == 0 && (step == Step.IDLE || step == Step.DONE)) ask();
        // between takes it only waits: no need to draw as fast as it can
        if (stay && inWorld >= 60 && (step == Step.IDLE || step == Step.DONE) && MC.options.framerateLimit().get() != 10) MC.options.framerateLimit().set(10);
        if (stay ? inWorld >= 60 && inWorld % 5 == 0 && (step == Step.IDLE || step == Step.DONE) && next.exists() : step == Step.IDLE && ++inWorld == 60) {
            String name = stay ? "film/scene.json" : System.getProperty("endfilm.scene", new File(MC.gameDirectory, "film/GO").exists() ? "film/scene.json" : null);
            if (name != null) try {
                if (stay) Files.move(next.toPath(), new File(MC.gameDirectory, name).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                start(new File(MC.gameDirectory, name));
            } catch (Exception e) {
                failed(e);
            }
        }
        if (step == Step.SETTLE && wait > 0) wait--;
        if (held) {
            // the server keeps step with the picture: at most two ticks behind the held clock (not behind the client's
            // count of ticks, which starts with the ones it owed from before)
            MinecraftServer s = MC.getSingleplayerServer();
            int due = (int) ((clock - heldFrom) / 50_000_000L) - 2;
            long until = System.nanoTime() + 2_000_000_000L;
            while (s.getTickCount() - serverBase < due && System.nanoTime() < until) Thread.onSpinWait();
            if (s.getTickCount() - serverBase < due) LOG.warn("FILM the server fell behind: tick {} of {}", s.getTickCount() - serverBase, due);
        }
    }

    private static long beaten;

    /** Every few seconds, also while a slow picture is made: says that the game is still here, and goes if it is asked to. */
    private static void beat() {
        if (System.nanoTime() - beaten < 3_000_000_000L) return;
        beaten = System.nanoTime();
        File close = new File(MC.gameDirectory, "film/close"), pid = new File(MC.gameDirectory, "film/game.pid");
        if (close.delete()) {
            pid.delete();
            MC.stop();
        } else pid.setLastModified(System.currentTimeMillis());
    }

    /** Every floor of a column with room to stand on it, from the top down. */
    private static java.util.List<Integer> floors(net.minecraft.server.level.ServerLevel end, int x, int z) {
        var at = new net.minecraft.core.BlockPos.MutableBlockPos(x, 0, z);
        end.getChunk(at);
        java.util.List<Integer> all = new java.util.ArrayList<>();
        int air = 9;
        for (int y = end.getMaxBuildHeight() - 1; y >= end.getMinBuildHeight(); y--) {
            boolean open = end.getBlockState(at.setY(y)).getCollisionShape(end, at).isEmpty();
            if (!open && air >= 3) all.add(y + 1);
            air = open ? air + 1 : 0;
        }
        return all;
    }

    /** The nearest open ground in the biome that is at {@code from}: a biome's own spot often hangs over the void. */
    private static String stand(net.minecraft.server.level.ServerLevel end, net.minecraft.core.BlockPos from) {
        var biome = end.getBiome(from);
        for (int r = 0; r <= 72; r += 12) for (int i = -r; i <= r; i += 12) for (int j = -r; j <= r; j += 12) {
            if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
            int x = from.getX() + i, z = from.getZ() + j;
            for (int y : floors(end, x, z)) {
                if (Math.abs(y - from.getY()) > 40 || !end.getBiome(new net.minecraft.core.BlockPos(x, y + 1, z)).equals(biome)) continue;
                boolean flat = true;
                for (int[] d : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) flat &= floors(end, x + d[0], z + d[1]).stream().anyMatch(q -> Math.abs(q - y) <= 3);
                if (flat) return x + " " + y + " " + z;
            }
        }
        return "";
    }

    /** Level places {@code wide} blocks out to each side, within {@code r} sideways and 40 up or down, the nearest first. */
    private static String flat(net.minecraft.server.level.ServerLevel end, int x0, int y0, int z0, int r, int wide) {
        java.util.List<int[]> all = new java.util.ArrayList<>();
        for (int x = x0 - r; x <= x0 + r; x += 4) for (int z = z0 - r; z <= z0 + r; z += 4) for (int y : floors(end, x, z)) {
            if (Math.abs(y - y0) > 40) continue;
            boolean level = true;
            for (int i = -1; i <= 1 && level; i++) for (int j = -1; j <= 1 && level; j++) level = floors(end, x + i * wide, z + j * wide).stream().anyMatch(q -> Math.abs(q - y) <= 1);
            if (level) all.add(new int[] {x, y, z});
        }
        all.sort(java.util.Comparator.comparingInt(p -> (p[0] - x0) * (p[0] - x0) + (p[2] - z0) * (p[2] - z0)));
        StringBuilder s = new StringBuilder();
        for (int[] p : all.subList(0, Math.min(30, all.size()))) s.append(p[0]).append(' ').append(p[1]).append(' ').append(p[2]).append('\n');
        return s.toString();
    }

    /** A command put at film/ask.txt is run in the End, and what the game says goes to film/answer.txt (stage.py ask, find). */
    private static void ask() {
        File file = new File(MC.gameDirectory, "film/ask.txt"), answer = new File(MC.gameDirectory, "film/answer.txt");
        if (!file.exists()) return;
        MinecraftServer s = MC.getSingleplayerServer();
        try {
            String[] asked = Files.readString(file.toPath()).strip().split("\n", 2); // the question's number, the command
            file.delete();
            if (asked.length < 2) return;
            // "in endfilm:old_end heights 0 64 0 9 1": asked in another dimension
            String[] words = asked[1].split(" +", 3);
            String[] elsewhere = words.length == 3 && words[0].equals("in") ? words : null;
            String c = elsewhere == null ? asked[1] : elsewhere[2];
            s.execute(() -> {
                StringBuilder said = new StringBuilder();
                var listener = new net.minecraft.commands.CommandSource() {
                    @Override
                    public void sendSystemMessage(net.minecraft.network.chat.Component m) {
                        said.append(m.getString()).append('\n');
                    }

                    @Override
                    public boolean acceptsSuccess() {
                        return true;
                    }

                    @Override
                    public boolean acceptsFailure() {
                        return true;
                    }

                    @Override
                    public boolean shouldInformAdmins() {
                        return false;
                    }
                };
                var end = elsewhere == null ? s.getLevel(net.minecraft.world.level.Level.END)
                        : s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(elsewhere[1])));
                try {
                    if (c.startsWith("ground ")) {
                        String[] w = c.split(" +");
                        int x = Integer.parseInt(w[1]), z = Integer.parseInt(w[w.length - 1]);
                        if (w.length == 3) for (int y : floors(end, x, z)) said.append(y).append(' ');
                        else said.append(stand(end, new net.minecraft.core.BlockPos(x, Integer.parseInt(w[2]), z)));
                    } else if (c.startsWith("flat ")) {
                        String[] w = c.split(" +");
                        said.append(flat(end, Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4]), w.length > 5 ? Integer.parseInt(w[5]) : 4));
                    } else if (c.startsWith("halls ")) said.append(Rooms.halls(s, end, c.substring(6).strip()));
                    else if (c.startsWith("cities ")) said.append(Rooms.cities(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3])));
                    else if (c.startsWith("undercrofts ")) said.append(Rooms.undercrofts(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3])));
                    else if (c.startsWith("bells ")) said.append(Rooms.bells(s, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3])));
                    else if (c.startsWith("ribbons ")) said.append(Rooms.ribbons(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3])));
                    else if (c.equals("deep")) said.append(Deeps.places(s));
                    else if (c.startsWith("open water ")) said.append(Deeps.water(end, Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3]), Integer.parseInt(c.split(" +")[4])));
                    else if (c.startsWith("heights ")) said.append(Deeps.heights(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3]), Integer.parseInt(c.split(" +")[4]), Integer.parseInt(c.split(" +")[5])));
                    else if (c.startsWith("wells ")) said.append(WellActs.near(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3])));
                    else if (c.startsWith("sky ")) said.append(Rooms.sky(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2]), Integer.parseInt(c.split(" +")[3])));
                    else if (c.startsWith("pieces ")) said.append(Rooms.pieces(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2])));
                    else if (c.startsWith("cathedrals ")) said.append(Rooms.cathedrals(end, Integer.parseInt(c.split(" +")[1]), Integer.parseInt(c.split(" +")[2])));
                    else if (c.startsWith("caves ")) {
                        String[] w = c.split(" +");
                        said.append(Caves.sites(s, end, w[1], w.length > 2 ? Integer.parseInt(w[2]) : 1));
                    } else if (c.startsWith("plan ")) {
                        String[] w = c.split(" +");
                        said.append(Caves.plan(end, Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4])));
                    } else if (c.startsWith("blocks ")) {
                        String[] w = c.split(" +");
                        said.append(Caves.blocks(end, Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4]), w[5]));
                    }
                    else if (c.startsWith("ragnests ")) said.append(Nests.list(end, Integer.parseInt(c.split(" +")[1])));
                    else if (c.equals("stray") || c.startsWith("stray ")) said.append(Strays.halls(s, end, c.substring(5).strip()));
                    else if (c.startsWith("nest ")) said.append(Nests.lay(end, c.substring(5).trim()));
                    else s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSource(listener).withLevel(end).withPosition(new Vec3(MC.player.getX(), 64, MC.player.getZ())), c);
                } catch (RuntimeException x) {
                    said.append("not understood: ").append(x);
                }
                try {
                    File part = new File(answer.getPath() + ".part");
                    Files.writeString(part.toPath(), asked[0] + "\n" + (said.isEmpty() ? "(the game said nothing)" : said));
                    Files.move(part.toPath(), answer.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (java.io.IOException x) {
                    LOG.error("FILM", x);
                }
            });
        } catch (java.io.IOException x) {
            LOG.error("FILM", x);
        }
    }

    private static void start(File file) throws Exception {
        scene = JsonParser.parseString(Files.readString(file.toPath())).getAsJsonObject();
        JsonArray o = scene.getAsJsonArray("origin");
        origin = new Vec3(o.get(0).getAsDouble(), o.get(1).getAsDouble(), o.get(2).getAsDouble());
        shots = scene.getAsJsonArray("shots");
        events = scene.has("events") ? scene.getAsJsonArray("events") : new JsonArray();
        fps = (int) num(scene, "fps", 24);
        subs = (int) num(scene, "samples", 8);
        shutter = num(scene, "shutter", 0.5);
        preroll = num(scene, "preroll", 1.0);
        width = (int) num(scene, "width", 1920);
        height = (int) num(scene, "height", 1080);
        out = new File(MC.gameDirectory, scene.has("out") ? scene.get("out").getAsString() : "film/out");
        out.mkdirs();
        if (pixels != null) MemoryUtil.memFree(pixels);
        pixels = null;
        sounds.clear();
        marks.clear();
        if (scene.has("pack")) Packs.use(scene.get("pack").getAsString());
        writer = new ThreadPoolExecutor(3, 3, 1, TimeUnit.MINUTES, new ArrayBlockingQueue<>(12), new ThreadPoolExecutor.CallerRunsPolicy());
        MC.options.hideGui = true;
        MC.options.pauseOnLostFocus = false;
        MC.options.bobView().set(false);
        MC.options.enableVsync().set(false);
        MC.options.gamma().set(num(scene, "gamma", 0.5));
        MC.options.framerateLimit().set(260);
        MC.options.setCameraType(CameraType.FIRST_PERSON);
        if (MC.screen != null) MC.setScreen(null);
        for (String c : new String[] {"gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamemode spectator @a"}) command(c);
        dressed = !scene.has("setup");
        shot = (int) num(scene, "firstShot", 0);
        began = System.nanoTime();
        settle();
        LOG.info("FILM {} shots, {}x{} at {} fps, {} pictures each", shots.size(), width, height, fps, subs);
    }

    private static long began;

    /** The dimension the shot is filmed in: its own {@code dim}, or the End. */
    static volatile net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> stage = net.minecraft.world.level.Level.END;

    /** Says so where whoever runs the stage looks, and is ready for the next scene. */
    private static void failed(Exception e) {
        LOG.error("FILM failed", e);
        java.io.StringWriter w = new java.io.StringWriter();
        e.printStackTrace(new java.io.PrintWriter(w));
        step = Step.DONE;
        release();
        leave();
        if (writer != null) writer.shutdownNow();
        try {
            if (out != null) Files.writeString(new File(out, "FAILED.txt").toPath(), w.toString());
        } catch (java.io.IOException x) {
            LOG.error("FILM", x);
        }
        if (!Boolean.getBoolean("endfilm.stay") && (scene == null || num(scene, "quit", 1) > 0)) MC.stop();
    }

    /** Everybody off the stage, so that the next film finds it empty. */
    private static void leave() {
        Pilot.ready(null);
        for (Actor a : cast.values()) a.entity.discard();
        cast.clear();
        Acting.HELD.clear();
        MinecraftServer s = MC.getSingleplayerServer();
        if (s == null) return;
        boolean clean = scene != null && scene.has("clean");
        reset();
        s.execute(() -> {
            Understudy.keep(java.util.Set.of());
            if (clean) clear(s);
        });
    }

    /** The place on the ground under (or just above) a point, where that is asked for. */
    static Vec3 floored(Vec3 p, boolean ask) {
        if (!ask || MC.level == null) return p;
        double top = -1.0E9;
        for (double[] d : new double[][] {{0, 0}, {.12, .12}, {-.12, .12}, {.12, -.12}, {-.12, -.12}}) { // the game lets a player stand by the last bit of a corner, which looks like standing on air
            Vec3 a = p.add(d[0], 2.2, d[1]);
            var hit = MC.level.clip(new net.minecraft.world.level.ClipContext(a, a.add(0, -8, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, MC.player));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) top = Math.max(top, hit.getLocation().y);
        }
        return top < -1.0E8 ? p : new Vec3(p.x, top, p.z);
    }

    private static double num(JsonObject o, String key, double other) {
        return o.has(key) ? o.get(key).getAsDouble() : other;
    }

    static void command(String c) {
        MinecraftServer s = MC.getSingleplayerServer();
        s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c));
    }

    /** A command, or something for an actor's {@link Understudy} to do. */
    private static void event(com.google.gson.JsonElement e) {
        if (e.isJsonPrimitive()) {
            command(e.getAsString());
            return;
        }
        MinecraftServer s = MC.getSingleplayerServer();
        JsonObject o = e.getAsJsonObject();
        String does = o.get("do").getAsString();
        if (does.equals("clear")) {
            s.execute(() -> clear(s));
            return;
        }
        if (does.equals("keep")) { // {"do": "keep", "at": [x, y, z], "wide", "down", "high"}: the land round there is as it was again when the shot is over
            JsonArray a = o.getAsJsonArray("at");
            net.minecraft.core.BlockPos m = net.minecraft.core.BlockPos.containing(origin.add(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()));
            int r = (int) num(o, "wide", 12), down = (int) num(o, "down", 5), high = (int) num(o, "high", 12);
            s.execute(() -> {
                var end = s.getLevel(stage);
                for (var b : net.minecraft.core.BlockPos.betweenClosed(m.offset(-r, -down, -r), m.offset(r, high, r))) KEPT.putIfAbsent(b.immutable(), end.getBlockState(b));
            });
            return;
        }
        if (does.equals("land")) {
            JsonArray a = o.getAsJsonArray("nest");
            net.minecraft.core.BlockPos nest = new net.minecraft.core.BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
            s.execute(() -> Nests.land(s.getLevel(net.minecraft.world.level.Level.END), o.get("at").getAsString(), nest));
            return;
        }
        if (does.equals("setting")) { // {"do": "setting", "name": the mod's config key ("feud.everyTicks" where two share one), "value"}: for this shot (and those after it with "after") only, for what happens too seldom to wait for
            s.execute(() -> setting(o.get("name").getAsString(), o.get("value").getAsDouble()));
            return;
        }
        if (does.equals("age")) { // {"do": "age", "ticks": 77, "every": 400}: on to the next world age that is 77 past a multiple of 400, for what comes round by it (a First well's beat). Never back: creatures time their blows by it
            s.execute(() -> {
                var world = s.getWorldData().overworldData();
                world.setGameTime(world.getGameTime() + Math.floorMod(o.get("ticks").getAsLong() - world.getGameTime(), o.get("every").getAsLong()));
            });
            return;
        }
        if (does.equals("home")) { // a Ragwing's nest as nobody has touched it (Nests.home)
            s.execute(() -> Nests.home(s.getLevel(stage), o));
            return;
        }
        if (does.equals("wind")) {
            Blows.wind(o);
            return;
        }
        if (does.equals("summon")) { // {"do": "summon", "type", "tag", "at": [x, y, z], "yaw", "nbt", "rise"}: on the ground there, or that far above it
            JsonArray a = o.getAsJsonArray("at");
            Vec3 p = floored(origin.add(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()), !o.has("air")).add(0, num(o, "rise", 0), 0);
            String more = o.has("nbt") ? "," + o.get("nbt").getAsString() : "";
            command(String.format(java.util.Locale.ROOT, "execute in " + stage.location() + " run summon %s %.3f %.3f %.3f {Tags:[\"film\",\"%s\"],PersistenceRequired:1b,Rotation:[%.1ff,0f]%s}",
                    o.get("type").getAsString(), p.x, p.y, p.z, o.has("tag") ? o.get("tag").getAsString() : "extra", num(o, "yaw", 0), more));
            return;
        }
        if (does.equals("call") || does.equals("go") || does.equals("swim") || does.equals("blink") || does.equals("arrow") || does.equals("assault")) {
            s.execute(() -> {
                try {
                    creature(s.getLevel(stage), o);
                } catch (ReflectiveOperationException | RuntimeException x) {
                    LOG.error("FILM could not do {}", e, x);
                }
            });
            return;
        }
        s.execute(() -> {
            try {
                Understudy.act(s.getLevel(stage), e.getAsJsonObject());
            } catch (RuntimeException x) {
                LOG.error("FILM could not do {}", e, x);
            }
        });
    }

    /**
     * Has a creature do now what it does by itself sooner or later. {"do": "call", "tag", "what": "goFeed", "with"}: a public method of its own that
     * takes the level, another creature (the one tagged {@code with}), or nothing; "company.visit" is one of what its {@code company()} gives. {"do": "go", "tag", "with", "speed"}: it swims or walks to where that one is.
     * {"do": "swim", "tag", "pos"}: one of the water kin sets out for that place. {"do": "blink", "tag", "pos"}: it is there at once, as an Enderman goes, which others may notice.
     * {"do": "arrow", "tag", "with"}: an arrow flies at it from that one's eyes, led as an archer leads it.
     * {"do": "assault", "tag", "what": "STARFALL_DIVE", "with"}: a Sovereign begins that attack of its fight (DragonFightPlan.Attack) on that player, as it would by itself.
     * A call with "args" is of a method that takes just those: words, whole numbers, and places as [x, y, z] in the world.
     */
    private static void creature(net.minecraft.server.level.ServerLevel level, JsonObject o) throws ReflectiveOperationException {
        Entity who = tagged(level, o.get("tag").getAsString()), with = o.has("with") ? tagged(level, o.get("with").getAsString()) : null;
        if (o.get("do").getAsString().equals("go")) {
            ((net.minecraft.world.entity.Mob) who).getNavigation().moveTo(with.getX(), with.getY(), with.getZ(), num(o, "speed", 1));
            return;
        }
        if (o.get("do").getAsString().equals("swim")) {
            var to = o.getAsJsonArray("pos");
            var goal = io.github.rowena151.endoverhaul.waterkin.WaterKin.class.getDeclaredMethod("setGoal", Vec3.class, int.class);
            goal.setAccessible(true);
            goal.invoke(who, new Vec3(to.get(0).getAsDouble(), to.get(1).getAsDouble(), to.get(2).getAsDouble()), 200);
            return;
        }
        if (o.get("do").getAsString().equals("blink")) {
            var to = o.getAsJsonArray("pos");
            double x = to.get(0).getAsDouble(), y = to.get(1).getAsDouble(), z = to.get(2).getAsDouble();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity((net.minecraft.world.entity.LivingEntity) who, x, y, z));
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, who.getX(), who.getY() + 1.5, who.getZ(), 60, 0.4, 1, 0.4, 0.3);
            who.teleportTo(x, y, z);
            level.playSound(null, x, y, z, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, who.getSoundSource(), 1, 1);
            return;
        }
        if (o.get("do").getAsString().equals("arrow")) {
            Vec3 mid = who.getBoundingBox().getCenter(), at = with.getEyePosition();
            var arrow = new net.minecraft.world.entity.projectile.Arrow(level, at.x, at.y, at.z, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
            Vec3 way = mid.add(who.getDeltaMovement().scale(at.distanceTo(mid) / 3)).subtract(at);
            arrow.shoot(way.x, way.y, way.z, 3, 0);
            arrow.addTag("film");
            level.addFreshEntity(arrow);
            level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, net.minecraft.sounds.SoundSource.PLAYERS, 2, 1);
            return;
        }
        if (o.get("do").getAsString().equals("assault")) {
            var attack = io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack.valueOf(o.get("what").getAsString());
            var dragon = (io.github.rowena151.endoverhaul.dragon.ClusterDragon) who;
            // its domain's own from now on: one that is not leaves after five seconds
            io.github.rowena151.endoverhaul.dragon.DragonData.get(level.getServer()).setDragon(dragon.domainKey(), dragon.getUUID());
            if (!dragon.attacks().startForTests(level, attack, (net.minecraft.server.level.ServerPlayer) with)) LOG.warn("FILM {} would not {}", o.get("tag"), attack);
            return;
        }
        String[] path = o.get("what").getAsString().split("\\.");
        String what = path[path.length - 1];
        Object whose = who;
        for (int i = 0; i < path.length - 1; i++) whose = whose.getClass().getMethod(path[i]).invoke(whose);
        if (o.has("args")) {
            JsonArray given = o.getAsJsonArray("args");
            for (var m : whose.getClass().getMethods()) {
                if (!m.getName().equals(what) || m.getParameterCount() != given.size()) continue;
                Object[] in = new Object[given.size()];
                for (int i = 0; i < in.length; i++) {
                    var g = given.get(i);
                    in[i] = g.isJsonArray() ? net.minecraft.core.BlockPos.containing(g.getAsJsonArray().get(0).getAsDouble(), g.getAsJsonArray().get(1).getAsDouble(), g.getAsJsonArray().get(2).getAsDouble())
                            : m.getParameterTypes()[i] == int.class ? (Object) g.getAsInt() : g.getAsString();
                }
                if (Boolean.FALSE.equals(m.invoke(whose, in))) LOG.warn("FILM {} would not {}", o.get("tag"), what);
                return;
            }
            throw new NoSuchMethodException(whose.getClass().getSimpleName() + "." + what + given);
        }
        for (var m : whose.getClass().getMethods()) {
            if (!m.getName().equals(what) || m.getParameterCount() > 1) continue;
            Object[] in = new Object[m.getParameterCount()];
            if (in.length == 1) {
                in[0] = m.getParameterTypes()[0].isInstance(level) ? level : with;
                if (!m.getParameterTypes()[0].isInstance(in[0])) continue;
            }
            if (Boolean.FALSE.equals(m.invoke(whose, in))) LOG.warn("FILM {} would not {}", o.get("tag"), what);
            return;
        }
        throw new NoSuchMethodException(whose.getClass().getSimpleName() + "." + what);
    }

    private static Entity tagged(net.minecraft.server.level.ServerLevel level, String tag) {
        for (Entity e : level.getAllEntities()) if (e.getTags().contains(tag)) return e;
        if (Understudy.ALL.containsKey(tag)) return Understudy.ALL.get(tag); // a creature may do it with an actor
        throw new IllegalStateException("nobody called " + tag);
    }

    /** Whether a shot begins on an empty stage; not where it goes on from the one before ({@code "after"}: a trial that was woken there). */
    private static boolean cleaned(JsonObject s) {
        return scene.has("clean") && !s.has("after");
    }

    /** The mod's settings a film has changed, as they were. Server thread. */
    private static final Map<net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<Object>, Object> settings = new LinkedHashMap<>();

    /** The settings that a shot has changed go back to what they were. */
    private static void reset() {
        MC.getSingleplayerServer().execute(() -> {
            settings.forEach((v, was) -> v.set(was));
            settings.clear();
        });
    }

    private static void setting(String name, double value) {
        for (var c : net.neoforged.fml.config.ModConfigs.getModConfigs("endoverhaul")) {
            if (!(c.getSpec() instanceof net.neoforged.neoforge.common.ModConfigSpec spec) || !spec.isLoaded()) continue;
            var v = find(spec.getValues(), "", name);
            if (v == null) continue;
            settings.putIfAbsent(v, v.get());
            Object now = v.get();
            if (now instanceof Integer) v.set((int) value);
            else if (now instanceof Long) v.set((long) value);
            else if (now instanceof Boolean) v.set(value != 0);
            else v.set(value);
            return;
        }
        LOG.error("FILM no setting called {}", name);
    }

    @SuppressWarnings("unchecked")
    private static net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<Object> find(com.electronwill.nightconfig.core.UnmodifiableConfig in, String under, String name) {
        for (var e : in.valueMap().entrySet()) {
            if (e.getValue() instanceof net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<?> v && (under + "." + e.getKey()).endsWith("." + name)) return (net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<Object>) v;
            if (e.getValue() instanceof com.electronwill.nightconfig.core.UnmodifiableConfig c) {
                var v = find(c, under + "." + e.getKey(), name);
                if (v != null) return v;
            }
        }
        return null;
    }

    private static void clear() {
        MinecraftServer s = MC.getSingleplayerServer();
        s.submit(() -> clear(s)).join();
    }

    /** The land as it was before a shot that builds something. Server thread. */
    private static final java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> KEPT = new java.util.LinkedHashMap<>();

    /** Takes away, without a trace, all that a shot has left behind, also one filmed far from here: the next shot may use the same tags. Server thread. */
    private static void clear(MinecraftServer s) {
        var land = s.getLevel(stage);
        KEPT.forEach((at, was) -> { if (land.getBlockState(at) != was) land.setBlock(at, was, 2 | 16); });
        KEPT.clear();
        java.util.List<Entity> all = new java.util.ArrayList<>();
        s.getLevel(stage).getAllEntities().forEach(all::add);
        for (Entity e : all) if (!(e instanceof net.minecraft.world.entity.player.Player) && (e.getTags().contains("film") || e.position().distanceTo(eye) < 128)) e.discard();
    }

    static double now() {
        return sceneTime;
    }

    /** What the game plays while a picture is taken, for the sound track: when, which file, how loud, where, and where the camera is. */
    private static void heard(net.neoforged.neoforge.client.event.sound.PlaySoundEvent e) {
        var s = e.getSound();
        if (step != Step.ROLL && step != Step.PREROLL || s == null || s.isLooping()) return;
        try {
            s.resolve(MC.getSoundManager());
            if (s.getSound() == null) return;
            sounds.add(String.format(java.util.Locale.ROOT, "%d\t%.3f\t%s\t%.3f\t%.3f\t%b\t%d\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.3f\t%.3f\t%s", number(), sceneTime, s.getSound().getPath(), s.getVolume(), s.getPitch(), s.isRelative() || s.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
                    s.getSound().getAttenuationDistance(), s.getX(), s.getY(), s.getZ(), eye.x, eye.y, eye.z, at.x - eye.x, at.z - eye.z, s.getLocation()));
        } catch (RuntimeException x) {
            LOG.warn("FILM a sound was missed", x);
        }
    }

    private static final java.util.List<String> sounds = new java.util.ArrayList<>();

    /** Moves the camera to the next shot and lets the land there load, on the real clock. */
    private static void settle() {
        JsonObject s = shots.get(shot).getAsJsonObject();
        shotStart = s.get("t").getAsJsonArray().get(0).getAsDouble();
        shotEnd = s.get("t").getAsJsonArray().get(1).getAsDouble();
        if (cleaned(s)) clear(); // where the last shot was; and again below, where this one is
        if (!s.has("after")) reset();
        var there = s.has("dim") ? net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(s.get("dim").getAsString())) : net.minecraft.world.level.Level.END;
        if (MC.getSingleplayerServer().getLevel(there) == null) throw new IllegalArgumentException("no dimension " + there.location());
        stage = there;
        call();
        // a shot may ask for more time before it begins, for something that takes long to come about (a trial's falling crystal)
        sceneTime = shotStart - num(s, "preroll", preroll);
        lens = null;
        // before the land is there nobody can say what is in the way: only roughly where to go
        if (s.has("see")) eye = origin.add(s.has("near") ? new Vec3(s.getAsJsonArray("near").get(0).getAsDouble(), s.getAsJsonArray("near").get(1).getAsDouble(), s.getAsJsonArray("near").get(2).getAsDouble()) : Vec3.ZERO).add(0, 3, 0);
        else camera(shotStart);
        Pilot.ready(s.has("pilot") ? s.getAsJsonObject("pilot") : null);
        if (Pilot.on()) eye = Pilot.start().add(0, 1.62, 0);
        if (cleaned(s)) clear();
        if (usual == 0) usual = MC.options.renderDistance().get();
        far = (int) num(s, "far", 0);
        MC.options.renderDistance().set(far > 0 ? far : usual);
        if (s.has("trip")) trip(s); // a place in the Lattice is only for whoever is on a trip there
        command(String.format(java.util.Locale.ROOT, "execute in " + stage.location() + " run tp @a %.3f %.3f %.3f", eye.x, eye.y - 1.62, eye.z));
        if (scene.has("gametime")) { // the sky's clouds drift by the world's age: the same for every take
            MinecraftServer server = MC.getSingleplayerServer();
            long age = scene.get("gametime").getAsLong();
            server.execute(() -> server.getWorldData().overworldData().setGameTime(age));
        }
        if (s.has("setup")) s.getAsJsonArray("setup").forEach(c -> command(c.getAsString()));
        release();
        wait = (int) num(scene, shot == (int) num(scene, "firstShot", 0) ? "firstWait" : "wait", 60);
        settled = 0;
        patience = System.nanoTime() + 120_000_000_000L;
        step = Step.SETTLE;
    }

    /** {"trip": [x, z, to x, to z, ticks flown]}: the camera's player flies through the Lattice from End (x, z) to there; its flight begins (again) with the shot. */
    private static void trip(JsonObject s) {
        JsonArray a = s.getAsJsonArray("trip");
        int x = a.get(0).getAsInt(), z = a.get(1).getAsInt(), tx = a.get(2).getAsInt(), tz = a.get(3).getAsInt(), flown = a.size() > 4 ? a.get(4).getAsInt() : 0;
        var start = new io.github.rowena151.endoverhaul.lattice.LatticeNav.State(x + 0.5, z + 0.5, 0, 0, 0, false, x, z);
        var t = io.github.rowena151.endoverhaul.travel.LatticeTrip.guided(start, 0, tx, tz);
        MinecraftServer server = MC.getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().forEach(p -> p.setData(io.github.rowena151.endoverhaul.registry.ModLattice.TRIP, t.next(start, flown, t.total()))));
    }

    /** {"scope": 1}: the camera looks through a spyglass with First-sight, so the sky shows what it shows only there. */
    private static void scope() {
        var p = MC.player;
        if (p == null || shots == null || shot >= shots.size() || step == Step.IDLE || step == Step.DONE) return;
        boolean on = num(shots.get(shot).getAsJsonObject(), "scope", 0) > 0;
        if (on && !p.isScoping()) {
            var glass = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SPYGLASS);
            p.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolder(io.github.rowena151.endoverhaul.enchant.SightGlass.KEY).ifPresent(e -> glass.enchant(e, 1));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, glass);
            p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
            scoped = true;
        } else if (!on && scoped) {
            MC.options.keyUse.setDown(false);
            p.stopUsingItem();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            scoped = false;
        }
        if (!on) return;
        MC.options.keyUse.setDown(true); // or the game takes the glass from the eye again
        Vec3 d = at.subtract(eye);
        p.setYRot((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
        p.setXRot((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
        p.yRotO = p.yHeadRotO = p.yHeadRot = p.getYRot();
        p.xRotO = p.getXRot();
    }

    private static boolean scoped;

    /** The chunks one sees by default, and those this shot asks for ({@code far}, 0: the default): from up in the sky the land is far below. */
    private static int usual, far;
    private static int settled;
    private static long patience;

    /** Whether every chunk round the camera has come, out to {@code land} chunks (the render distance by default, 8 at most). */
    private static boolean landed() {
        int r = (int) num(scene, "land", far > 0 ? far - 1 : Math.min(8, MC.options.getEffectiveRenderDistance() - 1)), x = Mth.floor(eye.x) >> 4, z = Mth.floor(eye.z) >> 4;
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (i * i + j * j <= r * r && !MC.level.getChunkSource().hasChunk(x + i, z + j)) {
            // the outermost chunks of a far shot may never come
            if (System.nanoTime() > (far > 0 && i * i + j * j > 64 ? patience - 100_000_000_000L : patience)) continue;
            return false;
        }
        return true;
    }

    /** Whether the scene's own {@code setup} has run: only once its land is loaded, or a command there finds nothing. */
    private static boolean dressed;

    /** The server's side of every player actor with {@code "acts": true}, before the actors: they share its id. */
    private static void understudies() {
        MinecraftServer s = MC.getSingleplayerServer();
        boolean fresh = shot == (int) num(scene, "firstShot", 0) || scene.has("clean");
        s.submit(() -> {
            Understudy.keep(scene.getAsJsonObject("actors").keySet());
            for (var e : scene.getAsJsonObject("actors").entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                if (o.has("acts")) {
                    boolean known = Understudy.ALL.containsKey(e.getKey());
                    Understudy u = Understudy.of(s.getLevel(stage), e.getKey(), origin);
                    if (known && !fresh) continue;
                    if (known) u.bare();
                    if (o.has("wear")) for (var w : o.getAsJsonObject("wear").entrySet())
                        u.setItemSlot(net.minecraft.world.entity.EquipmentSlot.byName(w.getKey()), Understudy.item(s.registryAccess(), w.getValue().getAsString()));
                }
            }
        }).join();
    }

    /** The actors, made new: for each shot (cameras hang on them), and again if the first one took us to another dimension. */
    private static void call() {
        for (Actor a : cast.values()) a.entity.discard();
        cast.clear();
        Acting.HELD.clear();
        understudies();
        int id = -7001;
        try {
            for (var e : scene.getAsJsonObject("actors").entrySet()) cast.put(e.getKey(), new Actor(MC.level, e.getKey(), e.getValue().getAsJsonObject(), id--));
        } catch (Exception e) {
            throw new IllegalStateException("bad actor", e);
        }
    }

    /** The game's own clock (the window's, on a client), and how far the film has moved it. */
    private static TimeSource.NanoTimeSource real;
    private static volatile long offset;

    private static void release() {
        if (real == null) real = Util.timeSource;
        // the clock goes on from where the film left it: a step back would leave the server waiting for its next tick
        if (held) offset = clock - real.getAsLong();
        held = false;
        Util.timeSource = () -> real.getAsLong() + offset;
    }

    private static void hold() {
        clock = heldFrom = Util.getNanos();
        held = true;
        Util.timeSource = () -> clock;
        serverBase = MC.getSingleplayerServer().getTickCount();
    }

    // ---- the camera ----

    private static void camera(double t) {
        JsonObject s = shots.get(shot).getAsJsonObject();
        fov = s.get("fov").isJsonArray() ? new Curve(s.getAsJsonArray("fov")).at(t - shotStart)[0] : s.get("fov").getAsDouble();
        if (s.has("see")) {
            if (lens == null) {
                lens = new Lens(s, shotStart, shotEnd, fov, width / (double) height);
                lens.find();
                lens.log();
            }
            Vec3[] w = lens.at(t);
            eye = w[0];
            at = w[1];
        } else {
            eye = spot(s, "eye", t);
            at = spot(s, "at", t);
        }
        aperture = num(s, "aperture", num(scene, "aperture", 0));
        sharp = at.distanceTo(eye);
        roll = num(s, "soar", 0) > 0 ? lean(t, num(s, "soar", 0)) : s.has("roll") ? new Curve(s.getAsJsonArray("roll")).at(t - shotStart)[0] : 0;
        if (s.has("shake")) {
            double k = new Curve(s.getAsJsonArray("shake")).at(t - shotStart)[0];
            at = at.add(k * Math.sin(t * 31) * 0.6 + k * Math.sin(t * 17.3), k * Math.sin(t * 27.1 + 1) * 0.6 + k * Math.sin(t * 13.7 + 2), k * Math.sin(t * 23.9 + 4));
        }
    }

    /** Keys in seconds from the shot's start; on their own from the origin, or from an actor ({@code eyeOf}, {@code atOf}). */
    private static Vec3 spot(JsonObject s, String key, double t) {
        double[] p = new Curve(s.getAsJsonArray(key)).at(t - shotStart);
        Vec3 v = new Vec3(p[0], p[1], p[2]);
        if (!s.has(key + "Of")) return origin.add(v);
        Actor a = cast.get(s.get(key + "Of").getAsString());
        // "lag": the camera follows a little late, as a hand would
        double lag = num(s, key + "Lag", 0);
        Vec3 base = lag <= 0 ? a.pos(t, cast) : a.pos(t, cast).add(a.pos(t - lag, cast)).add(a.pos(t - lag * 0.5, cast)).scale(1 / 3.0);
        // "eyeLocal" / "atLocal": keys in the actor's own frame (x to its left, z ahead), turning as it turns
        if (s.has(key + "Local")) v = v.yRot(-a.angles(t - lag)[0] * Mth.DEG_TO_RAD);
        return base.add(0, a.entity.getBbHeight() * 0.5, 0).add(v);
    }

    // ---- each picture ----

    private static void before(float partial) {
        if (step == Step.IDLE || step == Step.DONE || MC.player == null) return;
        if (MC.getWindow().getWidth() != width || MC.getWindow().getHeight() != height) {
            MC.getWindow().setWidth(width);
            MC.getWindow().setHeight(height);
            MC.resizeDisplay();
        }
        MC.getToasts().clear();
        MC.gui.getChat().clearMessages(false);
        if (MC.screen != null) MC.setScreen(null);
        OnBack.set(shots.get(shot).getAsJsonObject(), sceneTime, shotStart, partial);
        for (Actor a : cast.values()) {
            if (a.entity.isRemoved()) { // the server takes a player's understudy, and with it its actor, off this client when a shot is far from the last
                a.entity.revive();
                MC.level.addEntity(a.entity);
            }
            a.place(sceneTime, partial);
            a.entity.setInvisible(!a.shown(sceneTime));
        }
        if (Pilot.on()) { // the game's own camera, wherever that is
            if (step == Step.SETTLE) Pilot.hold();
            fov = shots.get(shot).getAsJsonObject().get("fov").getAsDouble();
            var c = MC.gameRenderer.getMainCamera();
            eye = step == Step.SETTLE ? Pilot.start().add(0, 1.62, 0) : c.getPosition();
            at = eye.add(new Vec3(c.getLookVector()));
            if (step == Step.ROLL && sub == 0 && frame % Math.max(1, fps / 4) == 0) mark();
            Stagelight.take(step == Step.ROLL ? sub + frame % 7 * subs : 0, eye, Math.max(sceneTime, shotStart) - shotStart);
            return;
        }
        // a held shot (preroll) looks from where it will begin
        if (step == Step.SETTLE && lens == null && shots.get(shot).getAsJsonObject().has("see")) {
            at = eye.add(1, -0.5, 1); // waiting for the land
        } else camera(shots.get(shot).getAsJsonObject().has("soar") ? sceneTime : Math.max(sceneTime, shotStart)); // one that leans needs its run-up
        if (step == Step.ROLL && subs > 1) {
            if (sub == 0 && (frame % Math.max(1, fps / 4) == 0)) mark();
            // each sample from its own point of the lens, and a fraction of a pixel aside: soft edges, and depth of field if asked for
            double a = sub * 2.399963, q = Math.sqrt((sub + 0.5) / subs) * aperture;
            Vec3 look = at.subtract(eye).normalize(), side = new Vec3(-look.z, 0, look.x).normalize(), up = side.cross(look);
            double pixel = 2 * Math.tan(fov * Mth.DEG_TO_RAD / 2) * sharp / height;
            Vec3 aim = at.add(side.scale(pixel * (halton(sub, 2) - 0.5))).add(up.scale(pixel * (halton(sub, 3) - 0.5)));
            eye = eye.add(side.scale(Math.cos(a) * q)).add(up.scale(Math.sin(a) * q));
            at = aim;
        } else if (step == Step.ROLL && frame % Math.max(1, fps / 4) == 0) mark();
        Stagelight.take(step == Step.ROLL ? sub + frame % 7 * subs : 0, eye, Math.max(sceneTime, shotStart) - shotStart);
        var p = MC.player;
        double y = eye.y - p.getEyeHeight();
        p.setPos(eye.x, y, eye.z);
        p.xo = p.xOld = eye.x;
        p.yo = p.yOld = y;
        p.zo = p.zOld = eye.z;
        p.setDeltaMovement(Vec3.ZERO);
        p.getAbilities().flying = true;
    }

    private static double leanAt, leanYaw, leanMean, leanWas, leanSpeed;
    private static Vec3 leanEye;

    /**
     * {"soar": 1}: the picture leans into its turns as Aileron leans that of whoever flies with it: 0.225 degrees for each degree the turn is ahead of its own mean
     * (a tenth of the way nearer each tick) and each block flown a tick, times {@code soar}. By our own hand, because its own lean sits in the game's hand sway, which a film has switched off.
     */
    private static double lean(double t, double much) {
        Vec3 d = at.subtract(eye);
        double yaw = Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG;
        if (leanEye == null || t < leanAt || t - leanAt > 0.5) {
            leanMean = leanWas = leanYaw = yaw;
            leanEye = eye;
            leanAt = t;
            leanSpeed = 0;
            return 0;
        }
        yaw = leanYaw + Mth.wrapDegrees(yaw - leanYaw); // on from where it was, not from 180 to -180
        leanYaw = yaw;
        for (; t - leanAt >= 0.05; leanAt += 0.05) {
            leanWas = leanMean;
            leanMean += 0.1 * (yaw - leanMean);
            double part = 0.05 / Math.max(0.05, t - leanAt);
            leanSpeed += 0.3 * (eye.distanceTo(leanEye) * part - leanSpeed);
            leanEye = leanEye.lerp(eye, part);
        }
        return Mth.clamp((yaw - Mth.lerp((t - leanAt) / 0.05, leanWas, leanMean)) * 0.225 * leanSpeed * much, -35, 35);
    }

    private static double halton(int i, int base) {
        double f = 1, r = 0;
        for (i++; i > 0; i /= base) r += (f /= base) * (i % base);
        return r;
    }

    private static void mark() {
        if (lens != null) lens.mark(number(), frame, sceneTime, eye, at, fov, marks);
        else Lens.markAll(number(), frame, sceneTime, eye, at, fov, width / (double) height, marks);
    }

    /** The shot's number in its pictures' names: its own {@code n}, or its place in the file. */
    private static int number() {
        return (int) num(shots.get(shot).getAsJsonObject(), "n", shot);
    }

    private static void after() {
        if (step != Step.IDLE && step != Step.DONE && Boolean.getBoolean("endfilm.stay")) beat();
        try {
            picture();
        } catch (RuntimeException e) {
            failed(e);
        }
    }

    private static void picture() {
        switch (step) {
            case SETTLE -> {
                if (MC.level.dimension() != stage) return;
                settled = MC.levelRenderer.hasRenderedAllSections() ? settled + 1 : 0;
                if (wait > 0 || settled < 20 || !landed()) return;
                if (!dressed) {
                    dressed = true;
                    wait = 40;
                    scene.getAsJsonArray("setup").forEach(c -> command(c.getAsString()));
                    return;
                }
                // after a long way the server takes the understudy off this client, and with it the actor of the same number
                if (cast.values().stream().anyMatch(a -> a.entity.level() != MC.level || MC.level.getEntity(a.entity.getId()) != a.entity)) call();
                if (cleaned(shots.get(shot).getAsJsonObject())) clear(); // what was saved with this land came only now
                Packs.check(); // some faults of a pack show only once this dimension is drawn
                if (shots.get(shot).getAsJsonObject().has("trip")) trip(shots.get(shot).getAsJsonObject());
                hold();
                if (Pilot.on()) Pilot.go(sceneTime - shotStart);
                frame = sub = 0;
                nextEvent = 0;
                while (nextEvent < events.size() && events.get(nextEvent).getAsJsonArray().get(0).getAsDouble() < sceneTime) nextEvent++;
                step = Step.PREROLL;
                camera(shotStart);
                Stagelight.set(scene.getAsJsonObject("light"), shots.get(shot).getAsJsonObject().getAsJsonObject("light"), eye, at, shotStart);
                LOG.info("FILM shot {} from {} to {} ({} s since the start)", shot, shotStart, shotEnd, (System.nanoTime() - began) / 1_000_000_000L);
            }
            case PREROLL -> {
                advance(Math.min(0.05, Math.max(1.0 / fps / Math.min(subs, 4), shotStart - sceneTime - 0.2))); // a tick a drawing, then finer
                if (sceneTime >= shotStart) {
                    sceneTime = shotStart;
                    if (lens != null) lens.begin();
                    step = Step.ROLL;
                }
            }
            case ROLL -> roll();
            default -> {}
        }
    }

    private static void advance(double dt) {
        sceneTime += dt;
        clock += (long) (dt * 1.0E9);
        while (nextEvent < events.size() && events.get(nextEvent).getAsJsonArray().get(0).getAsDouble() <= sceneTime)
            event(events.get(nextEvent++).getAsJsonArray().get(1));
    }

    private static void roll() {
        int n = width * height * 3;
        if (pixels == null) {
            pixels = MemoryUtil.memAlloc(n);
            sum = new int[n];
        }
        MC.getMainRenderTarget().bindRead();
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL12.GL_BGR, GL11.GL_UNSIGNED_BYTE, pixels);
        MC.getMainRenderTarget().unbindRead();
        int[] s = sum;
        java.util.stream.IntStream.range(0, height).parallel().forEach(y -> {
            byte[] row = new byte[width * 3];
            pixels.get(y * width * 3, row);
            int o = y * width * 3;
            for (int i = 0; i < row.length; i++) s[o + i] += row[i] & 255;
        });
        double gap = 1.0 / fps;
        if (++sub < subs) {
            advance(gap * shutter / subs);
            return;
        }
        byte[] px = new byte[n];
        for (int y = 0; y < height; y++) {
            int a = (height - 1 - y) * width * 3, b = y * width * 3;
            for (int i = 0; i < width * 3; i++) {
                px[a + i] = (byte) ((s[b + i] + subs / 2) / subs);
                s[b + i] = 0;
            }
        }
        File f = new File(out, String.format("s%02d_%05d.jpg", number(), frame));
        writer.execute(() -> write(px, f));
        frame++;
        sub = 0;
        advance(shotStart + frame * gap - sceneTime);
        if (sceneTime < shotEnd - 1.0E-6) return;
        LOG.info("FILM shot {} done, {} pictures", shot, frame);
        if (lens != null) marks.add(number() + "\tcamera\t" + lens.told);
        if (++shot < Math.min(shots.size(), (int) num(scene, "lastShot", 999) + 1)) settle();
        else done();
    }

    private static void write(byte[] px, File f) {
        try {
            BufferedImage im = new BufferedImage(width, height, BufferedImage.TYPE_3BYTE_BGR);
            System.arraycopy(px, 0, ((DataBufferByte) im.getRaster().getDataBuffer()).getData(), 0, px.length);
            var w = ImageIO.getImageWritersByFormatName("jpg").next();
            var p = w.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(0.96F);
            f.delete();
            try (var os = ImageIO.createImageOutputStream(f)) {
                w.setOutput(os);
                w.write(null, new IIOImage(im, null, null), p);
            }
            w.dispose();
        } catch (Exception e) {
            LOG.error("FILM picture lost", e);
        }
    }

    private static void done() {
        step = Step.DONE;
        release();
        leave();
        writer.shutdown();
        try {
            writer.awaitTermination(2, TimeUnit.MINUTES);
            Files.write(new File(out, "sounds.tsv").toPath(), sounds);
            Files.write(new File(out, "marks.tsv").toPath(), marks);
            Files.writeString(new File(out, "DONE.txt").toPath(), "ok\n");
        } catch (Exception e) {
            LOG.error("FILM end", e);
        }
        LOG.info("FILM done in {} s", (System.nanoTime() - began) / 1_000_000_000L);
        if (num(scene, "quit", 1) > 0) MC.stop();
    }
}
