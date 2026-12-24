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
    private static final Logger LOG = LogUtils.getLogger();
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
    private static double fov = 70, roll;

    private Director() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e) -> Understudy.tickAll());
        NeoForge.EVENT_BUS.addListener(Director::heard);
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre e) -> {
            if (cast.isEmpty() || !e.getEntity().level().isClientSide) return;
            for (Actor a : cast.values()) if (a.entity == e.getEntity()) a.beforeTick(sceneTime);
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> before(e.getPartialTick().getGameTimeDeltaPartialTick(true)));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> after());
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            if (step == Step.IDLE || step == Step.DONE) return;
            Vec3 d = at.subtract(eye);
            e.setYaw((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
            e.setPitch((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
            e.setRoll((float) roll);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (step != Step.IDLE && step != Step.DONE) e.setFOV(fov);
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
            }
    }

    // ---- setting up ----

    private static int inWorld;

    private static void tick() {
        if (MC.level == null || MC.player == null || MC.getSingleplayerServer() == null) return;
        if (step == Step.IDLE && ++inWorld == 60) {
            String name = System.getProperty("endfilm.scene", new File(MC.gameDirectory, "film/GO").exists() ? "film/scene.json" : null);
            if (name != null) try {
                start(new File(MC.gameDirectory, name));
            } catch (Exception e) {
                LOG.error("FILM could not start", e);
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
        out = new File(MC.gameDirectory, "film/out");
        out.mkdirs();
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
        settle();
        LOG.info("FILM {} shots, {}x{} at {} fps, {} pictures each", shots.size(), width, height, fps, subs);
    }

    private static double num(JsonObject o, String key, double other) {
        return o.has(key) ? o.get(key).getAsDouble() : other;
    }

    private static void command(String c) {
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
        s.execute(() -> {
            try {
                Understudy.act(s.getLevel(net.minecraft.world.level.Level.END), e.getAsJsonObject());
            } catch (RuntimeException x) {
                LOG.error("FILM could not do {}", e, x);
            }
        });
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
            sounds.add(String.format(java.util.Locale.ROOT, "%d\t%.3f\t%s\t%.3f\t%.3f\t%b\t%d\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.3f\t%.3f\t%s", shot, sceneTime, s.getSound().getPath(), s.getVolume(), s.getPitch(), s.isRelative() || s.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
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
        call();
        sceneTime = shotStart - preroll;
        camera(shotStart);
        command(String.format(java.util.Locale.ROOT, "execute in minecraft:the_end run tp @a %.3f %.3f %.3f", eye.x, eye.y - 1.62, eye.z));
        if (s.has("setup")) s.getAsJsonArray("setup").forEach(c -> command(c.getAsString()));
        release();
        wait = (int) num(scene, shot == (int) num(scene, "firstShot", 0) ? "firstWait" : "wait", 60);
        settled = 0;
        step = Step.SETTLE;
    }

    private static int settled;
    /** Whether the scene's own {@code setup} has run: only once its land is loaded, or a command there finds nothing. */
    private static boolean dressed;

    /** The server's side of every player actor with {@code "acts": true}, before the actors: they share its id. */
    private static void understudies() {
        MinecraftServer s = MC.getSingleplayerServer();
        s.submit(() -> {
            for (var e : scene.getAsJsonObject("actors").entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                if (o.has("acts") && !Understudy.ALL.containsKey(e.getKey())) {
                    Understudy u = Understudy.of(s.getLevel(net.minecraft.world.level.Level.END), e.getKey(), origin);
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
        eye = spot(s, "eye", t);
        at = spot(s, "at", t);
        fov = new Curve(s.getAsJsonArray("fov")).at(t - shotStart)[0];
        roll = s.has("roll") ? new Curve(s.getAsJsonArray("roll")).at(t - shotStart)[0] : 0;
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
        for (Actor a : cast.values()) {
            a.place(sceneTime, partial);
            a.entity.setInvisible(!a.shown(sceneTime));
        }
        // a held shot (preroll) looks from where it will begin
        camera(Math.max(sceneTime, shotStart));
        var p = MC.player;
        double y = eye.y - p.getEyeHeight();
        p.setPos(eye.x, y, eye.z);
        p.xo = p.xOld = eye.x;
        p.yo = p.yOld = y;
        p.zo = p.zOld = eye.z;
        p.setDeltaMovement(Vec3.ZERO);
        p.getAbilities().flying = true;
    }

    private static void after() {
        switch (step) {
            case SETTLE -> {
                if (MC.level.dimension() != net.minecraft.world.level.Level.END) return;
                settled = MC.levelRenderer.hasRenderedAllSections() ? settled + 1 : 0;
                if (wait > 0 || settled < 20) return;
                if (!dressed) {
                    dressed = true;
                    wait = 40;
                    scene.getAsJsonArray("setup").forEach(c -> command(c.getAsString()));
                    return;
                }
                if (cast.values().stream().anyMatch(a -> a.entity.level() != MC.level)) call();
                hold();
                frame = sub = 0;
                nextEvent = 0;
                while (nextEvent < events.size() && events.get(nextEvent).getAsJsonArray().get(0).getAsDouble() < sceneTime) nextEvent++;
                step = Step.PREROLL;
                LOG.info("FILM shot {} from {} to {}", shot, shotStart, shotEnd);
            }
            case PREROLL -> {
                advance(1.0 / fps / Math.min(subs, 4));
                if (sceneTime >= shotStart) {
                    sceneTime = shotStart;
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
        File f = new File(out, String.format("s%02d_%05d.jpg", shot, frame));
        writer.execute(() -> write(px, f));
        frame++;
        sub = 0;
        advance(shotStart + frame * gap - sceneTime);
        if (sceneTime < shotEnd - 1.0E-6) return;
        LOG.info("FILM shot {} done, {} pictures", shot, frame);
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
        for (Actor a : cast.values()) a.entity.discard();
        cast.clear();
        writer.shutdown();
        try {
            writer.awaitTermination(2, TimeUnit.MINUTES);
            Files.write(new File(out, "sounds.tsv").toPath(), sounds);
            Files.writeString(new File(out, "DONE.txt").toPath(), "ok\n");
        } catch (Exception e) {
            LOG.error("FILM end", e);
        }
        LOG.info("FILM done");
        if (num(scene, "quit", 1) > 0) MC.stop();
    }
}
