package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.fx.Ray;
import io.github.rowena151.endoverhaul.fx.RayMath;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * Draws every {@link Ray}: an Eye's beam (square, as the Onlooker's), a dragon's breath in one stream or in turning arms, and the
 * arenas' pushing beams and pulses. Drawn for the whole view and not with whoever sent it, so a shooter behind you hides nothing;
 * after a shader pack, as all our see-through effects ({@link PackPass}). Each has a solid part, laid over what is behind, and a
 * glow round it that adds light: on pale End Stone a glow alone would be lost.
 */
public final class RayView {
    private RayView() {}

    private static final int CYAN = 0x3FE6D2, ICE = 0xE4FFFA;
    private static final ResourceLocation FLOW = EndOverhaul.id("textures/effect/breath_flow.png");
    /** Sides of a stream of breath, and the pieces a wave is made of. */
    private static final int SIDES = 10, PIECES = 96;
    /** Blocks one turn of the breath's picture covers. */
    private static final float TILE = 4;

    private static final class Shown {
        final Ray ray;
        int age;
        /** From this age on it thins out, before its time (-1: not yet). */
        int over = -1;
        Vec3 to;
        /** How much of its way it gets before a block stops it. */
        double way = 1;
        /** Who sends it has been here: gone since, it goes too. */
        boolean met;
        /** ARM: the ground under it, along its way, last tick's and this one's; WAVE: under each piece of it. */
        @Nullable double[] was, ground;

        Shown(Ray ray) {
            this.ray = ray;
            to = ray.to();
        }

        double left(double partial) {
            double now = age + partial, left = RayMath.left(now, ray.hold(), ray.fade());
            return over < 0 ? left : Math.min(left, RayMath.left(now - over, 0, Math.max(1, ray.fade())));
        }
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    @Nullable
    private static ClientLevel of;
    /** This frame's: what is laid over the view, breath, and light. */
    private static final ByteBufferBuilder SOLID = new ByteBufferBuilder(1 << 14), STREAM = new ByteBufferBuilder(1 << 16), LIGHT = new ByteBufferBuilder(1 << 14);
    private static BufferBuilder solid, stream, light;
    private static FogReach fog;
    private static float bright;
    private static double time;

    public static void register() {
        Ray.shown = r -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return;
            if (of != level) SHOWN.clear();
            of = level;
            Shown s = new Shown(r);
            settle(s, level);
            s.was = s.ground;
            SHOWN.add(s);
        };
        Ray.over = o -> {
            for (Shown s : SHOWN) if (s.ray.by() == o.by() && s.over < 0) s.over = s.age;
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener(RayView::draw);
        PackPass.replay(RayView::draw);
    }

    private static void clear() {
        SHOWN.clear();
        of = null;
    }

    /** Ticks the newest one on show has been there, -1 with none (the tour). */
    static int age() {
        return SHOWN.isEmpty() ? -1 : SHOWN.getLast().age;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != of) clear(); // first: a world left behind must not stay in memory for a beam long gone
        if (SHOWN.isEmpty()) return;
        if (mc.isPaused() || !mc.level.tickRateManager().runsNormally()) return;
        for (Shown s : SHOWN) {
            s.age++;
            Entity by = s.ray.by() < 0 ? null : mc.level.getEntity(s.ray.by());
            if (s.over < 0 && (by == null ? s.met : by instanceof LivingEntity body && body.isDeadOrDying())) s.over = s.age;
            s.met |= by != null;
            s.was = s.ground;
            settle(s, mc.level);
            if (s.ray.kind() == Ray.Kind.GLARE && s.left(0) >= 1) sparks(s, mc.level);
        }
        SHOWN.removeIf(s -> s.left(0) <= 0);
    }

    /** Finds what it meets this tick: a wall on its way, the ground it runs over. */
    private static void settle(Shown s, ClientLevel level) {
        Ray r = s.ray;
        switch (r.kind()) {
            case GLARE, BREATH -> {
                Entity on = r.on() < 0 ? null : level.getEntity(r.on());
                if (on == null) return; // it stands where it struck
                s.to = on.position().add(0, r.high() * on.getBbHeight(), 0);
                Vec3 from = source(s, 1);
                Vec3 at = null;
                if (r.kind() == Ray.Kind.BREATH) at = Ray.stopped(level, from, s.to, (int) r.turn());
                else {
                    var hit = level.clip(new ClipContext(from, s.to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, on));
                    if (hit.getType() != HitResult.Type.MISS) at = hit.getLocation();
                }
                s.way = at == null ? 1 : from.distanceTo(at) / Math.max(0.01, from.distanceTo(s.to));
            }
            case ARM -> {
                int n = steps(r);
                double[] low = new double[n + 1];
                double a = Math.toRadians(angle(r, s.age)), fx = -Math.sin(a), fz = Math.cos(a);
                for (int i = 0; i <= n; i++) {
                    double d = out(r, i / (double) n), x = r.from().x + fx * d, z = r.from().z + fz * d;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                    low[i] = Math.abs(y - r.from().y) > 4.5 ? r.from().y : y; // over the void and through a tower it goes straight on
                }
                double[] even = low.clone();
                for (int i = 1; i < n; i++) even[i] = (low[i - 1] + 2 * low[i] + low[i + 1]) / 4;
                s.ground = even;
            }
            case WAVE -> {
                double q = front(r, s.age);
                double[] low = new double[PIECES];
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                for (int i = 0; i < PIECES; i++) {
                    double t = (i + 0.5) * Math.PI * 2 / PIECES;
                    low[i] = floor(level, m, r.from().x + Math.cos(t) * q, r.from().y, r.from().z + Math.sin(t) * q);
                }
                s.ground = low;
            }
            default -> {}
        }
    }

    /** As the arena's own (DungeonHazards.ground): the top of the highest block with air over it, from three over {@code y} to four under. */
    private static double floor(ClientLevel level, BlockPos.MutableBlockPos m, double x, double y, double z) {
        int bx = Mth.floor(x), by = Mth.floor(y), bz = Mth.floor(z);
        boolean air = level.getBlockState(m.set(bx, by + 3, bz)).isAir();
        for (int i = 2; i >= -4; i--) {
            boolean free = level.getBlockState(m.set(bx, by + i, bz)).isAir();
            if (air && !free) return by + i + 1;
            air = free;
        }
        return y;
    }

    private static void sparks(Shown s, ClientLevel level) {
        Vec3 from = source(s, 1), at = from.lerp(s.to, s.way), back = from.subtract(at).normalize();
        var rnd = level.random;
        for (int i = 0; i < 3; i++)
            level.addParticle(ModWeather.VOID_SPARK.get(), at.x + back.x * 0.1, at.y + back.y * 0.1, at.z + back.z * 0.1,
                    (back.x + rnd.nextGaussian() * 0.8) * 0.12, (back.y + rnd.nextGaussian() * 0.8) * 0.12, (back.z + rnd.nextGaussian() * 0.8) * 0.12);
    }

    private static Vec3 source(Shown s, float partial) {
        return of != null && s.ray.by() >= 0 && of.getEntity(s.ray.by()) instanceof Ray.Source by ? by.raySource(partial) : s.ray.from();
    }

    private static double angle(Ray r, double age) {
        double first = Math.toDegrees(Math.atan2(-(r.to().x - r.from().x), r.to().z - r.from().z));
        return RayMath.angle(first, r.turn(), Math.min(age, r.hold()));
    }

    private static double front(Ray r, double age) {
        return Math.min(r.to().x - r.from().x, RayMath.front(r.turn(), r.wide(), age));
    }

    private static int steps(Ray r) {
        return Math.max(4, (int) (r.from().distanceTo(r.to()) - r.high()));
    }

    /** ARM: how far from the middle it is at {@code k} (0 to 1) of its way over the ground. */
    private static double out(Ray r, double k) {
        return r.high() + (r.from().distanceTo(r.to()) - r.high()) * k;
    }

    // ---- drawing ----

    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || SHOWN.isEmpty() || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != of) return;
        Vec3 cam = e.getCamera().getPosition();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        time = mc.level.getGameTime() % 100_000L + (double) partial;
        fog = FogReach.now();
        bright = LookConfig.RAY_BRIGHT.f();
        solid = new BufferBuilder(SOLID, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        stream = new BufferBuilder(STREAM, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        light = new BufferBuilder(LIGHT, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vector3f r = new Vector3f(e.getCamera().getLeftVector()).negate(), u = new Vector3f(e.getCamera().getUpVector());
        Vec3 right = new Vec3(r.x, r.y, r.z), up = new Vec3(u.x, u.y, u.z);
        for (Shown s : SHOWN) {
            float left = (float) s.left(partial);
            if (left <= 0) continue;
            switch (s.ray.kind()) {
                case GLARE -> glare(s, left, partial, cam, right, up);
                case BREATH -> breath(s, left, partial, cam, right, up);
                case ARM -> arm(s, left, partial, cam);
                case GUST -> gust(s, left, cam, right, up);
                case WAVE -> wave(s, left, partial, cam);
            }
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        MeshData mesh = stream.build();
        if (mesh != null) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, FLOW);
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        mesh = solid.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        mesh = light.build();
        if (mesh != null) {
            StarfallView.light();
            BufferUploader.drawWithShader(mesh);
        }
        StarfallView.done();
    }

    /** Where it ends this frame, from the eye. */
    private static Vec3 end(Shown s, Vec3 from, float partial, Vec3 cam) {
        Entity on = s.ray.on() < 0 ? null : of.getEntity(s.ray.on());
        Vec3 to = (on == null ? s.to : on.getPosition(partial).add(0, s.ray.high() * on.getBbHeight(), 0)).subtract(cam);
        return s.way >= 1 ? to : from.lerp(to, s.way);
    }

    private static void glare(Shown s, float left, float partial, Vec3 cam, Vec3 right, Vec3 up) {
        Vec3 from = source(s, partial).subtract(cam), to = end(s, from, partial, cam), way = to.subtract(from);
        double len = way.length();
        if (len < 0.1) return;
        Vec3 dir = way.scale(1 / len);
        float r = s.ray.wide() * left * (1 + 0.1F * Mth.sin((float) time * 2.3F) + 0.05F * Mth.sin((float) time * 5.1F));
        boolean faced = to.length() < 1.5; // into the watcher's own body: it narrows before them, or it would fill the screen
        Vec3 tip = faced ? from.add(dir.scale(Math.max(len * 0.5, len - 0.5))) : to;
        double[] turn = {Math.cos(time * 0.105), Math.sin(time * 0.105)};
        Vec3 a = across(dir), b = dir.cross(a), x = a.scale(turn[0]).add(b.scale(turn[1])), y = b.scale(turn[0]).subtract(a.scale(turn[1]));
        float thin = faced ? 0.35F : 0.85F;
        box(solid, from, tip, x, y, r, r, thin, ICE, 1);
        box(solid, from, tip, x, y, r * 2, r * 2, thin, CYAN, 0.42F);
        box(light, from, tip, x, y, r * 3.2F, r * 3.2F, thin, CYAN, 0.3F * bright);
        box(light, from, tip, x, y, r * 5.2F, r * 5.2F, thin, CYAN, 0.13F * bright);
        glow(from.add(dir.scale(0.1)), right, up, r * 9, CYAN, 0.6F * left * bright);
        glow(from.add(dir.scale(0.1)), right, up, r * 4, ICE, 0.8F * left * bright);
        if (faced) return;
        Vec3 at = to.subtract(dir.scale(0.15)); // before what it strikes, not in it
        float beat = 0.85F + 0.15F * Mth.sin((float) time * 1.7F);
        glow(at, right, up, r * 13 * beat, CYAN, 0.7F * left * bright);
        glow(at, right, up, r * 6, ICE, left);
        star(at, right, up, r * 17 * beat, r * 0.9, (float) time * 0.09F, ICE, 0.8F * left);
    }

    private static void breath(Shown s, float left, float partial, Vec3 cam, Vec3 right, Vec3 up) {
        Vec3 from = source(s, partial).subtract(cam), to = end(s, from, partial, cam);
        double len = from.distanceTo(to);
        if (len < 0.5) return;
        int n = Math.clamp((int) (len / 1.2), 4, 60);
        Vec3[] at = new Vec3[n + 1];
        double[] wide = new double[n + 1], tall = new double[n + 1];
        float[] thick = new float[n + 1];
        double r = s.ray.wide() * (0.45 + 0.55 * left);
        for (int i = 0; i <= n; i++) {
            double k = i / (double) n;
            at[i] = from.lerp(to, k);
            wide[i] = tall[i] = r * (0.35 + 0.65 * RayMath.ease(0, 0.3, k)); // out of its jaws, then as wide as it gets
            thick[i] = left;
        }
        boolean faced = to.length() < 2.5; // it comes down on the watcher: they look up into it, its walls rushing past them
        stream(at, wide, tall, thick, 1.6, faced);
        glow(from, right, up, r * 2.4, CYAN, 0.7F * left * bright);
        if (faced) {
            Vec3 in = from.lerp(to, 0.75); // light filling the throat of it, or its far end would be a hole
            glow(in, right, up, r * 2, CYAN, 0.55F * left * bright);
            glow(in, right, up, r, ICE, 0.6F * left * bright);
            return;
        }
        if (s.ray.on() < 0 || s.way < 1) to = to.subtract(to.subtract(from).scale(Math.min(1, 1.6 / len))); // before the cover that stops it, not in it
        glow(to, right, up, r * 2.6, CYAN, 0.7F * left * bright); // it breaks on them, or on their cover
        glow(to, right, up, r * 1.3, ICE, 0.7F * left * bright);
    }

    private static void arm(Shown s, float left, float partial, Vec3 cam) {
        Ray r = s.ray;
        int n = steps(r), fall = 9;
        double a = Math.toRadians(angle(r, s.age + partial)), fx = -Math.sin(a), fz = Math.cos(a), w = r.wide();
        Vec3[] at = new Vec3[fall + n + 1];
        double[] wide = new double[at.length], tall = new double[at.length];
        float[] thick = new float[at.length];
        for (int i = 0; i <= n; i++) {
            double k = i / (double) n, d = out(r, k), low = s.was != null && s.ground != null ? Mth.lerp(partial, s.was[i], s.ground[i]) : r.from().y;
            int j = fall + i;
            wide[j] = w / 2;
            tall[j] = w * 0.42;
            at[j] = new Vec3(r.from().x + fx * d, low + tall[j] * 0.6, r.from().z + fz * d).subtract(cam);
            thick[j] = left * (float) (1 - RayMath.ease(1 - 1.5 / n, 1, k)); // it ends where it stops burning
        }
        // out of its jaws, in under its belly and down
        Vec3 mouth = source(s, partial).subtract(cam), foot = at[fall], bend = new Vec3(r.from().x - cam.x, foot.y + (mouth.y - foot.y) * 0.3, r.from().z - cam.z);
        for (int i = 0; i < fall; i++) {
            double k = i / (double) fall;
            at[i] = mouth.scale((1 - k) * (1 - k)).add(bend.scale(2 * k * (1 - k))).add(foot.scale(k * k));
            wide[i] = tall[i] = w * (0.16 + 0.26 * k);
            thick[i] = left;
        }
        stream(at, wide, tall, thick, 1.0, false);
    }

    /**
     * One unbroken stream of breath through {@code at} (from the eye), {@code wide} and {@code tall} each way: heaps that run along it at
     * {@code flow} blocks a tick, thinning toward its outline, with a pale heart that glows. {@code inside}: seen from within, its far walls too.
     */
    private static void stream(Vec3[] at, double[] wide, double[] tall, float[] thick, double flow, boolean inside) {
        int n = at.length;
        float[][][] ring = new float[2][SIDES + 1][8];
        for (int layer = 0; layer < 2; layer++) {
            boolean heart = layer == 1;
            double run = 0;
            Vec3 side = null;
            for (int i = 0; i < n; i++) {
                Vec3 dir = at[Math.min(n - 1, i + 1)].subtract(at[Math.max(0, i - 1)]).normalize();
                Vec3 flat = Math.hypot(dir.x, dir.z) > 0.15 ? new Vec3(-dir.z, 0, dir.x).normalize() : side != null ? side : across(dir);
                if (side != null && flat.dot(side) < 0) flat = flat.scale(-1);
                side = flat;
                Vec3 top = side.cross(dir).normalize();
                if (i > 0) run += at[i].distanceTo(at[i - 1]);
                for (int j = 0; j <= SIDES; j++) {
                    double t = j % SIDES * Math.PI * 2 / SIDES, c = Math.cos(t), sn = Math.sin(t);
                    double heap = 1 + 0.11 * Math.sin(run * 1.1 - time * flow * 1.1 + j % SIDES * 2.1) + 0.09 * Math.sin(run * 0.47 - time * flow * 0.47 + j % SIDES * 3.7);
                    double k = heart ? 0.42 : heap;
                    Vec3 out = side.scale(c).add(top.scale(sn)), p = at[i].add(side.scale(c * wide[i] * k)).add(top.scale(sn * tall[i] * k));
                    double far = Math.max(0.01, p.length());
                    double faces = -out.dot(p) / far;
                    faces = inside ? Math.abs(faces) * 0.8 : Math.max(0, faces); // thick through its middle, thin at its outline
                    float alpha = (float) (thick[i] * RayMath.ease(0, heart ? 0.9 : 0.45, faces) * RayMath.ease(0.3, 2.2, far)) * clear(far);
                    float shade = (float) (0.84 + 0.16 * out.y);
                    float[] v = ring[i & 1][j];
                    v[0] = (float) p.x;
                    v[1] = (float) p.y;
                    v[2] = (float) p.z;
                    v[3] = j * 2F / SIDES;
                    v[4] = (float) ((run - time * flow) / TILE % 64);
                    v[5] = alpha;
                    v[6] = shade;
                }
                if (i == 0) continue;
                float[][] p = ring[(i - 1) & 1], q = ring[i & 1];
                float wrap = p[0][4] - q[0][4] > 32 ? 64 : 0; // the picture's own count started over between the two
                for (int j = 0; j < SIDES; j++) {
                    if (p[j][5] + p[j + 1][5] + q[j][5] + q[j + 1][5] <= 0.004F) continue;
                    if (heart) {
                        for (float[] v : new float[][] {p[j], p[j + 1], q[j + 1], q[j]}) light.addVertex(v[0], v[1], v[2]).setColor(colour(ICE, v[5] * 0.55F * bright));
                        continue;
                    }
                    puff(p[j], 0);
                    puff(p[j + 1], 0);
                    puff(q[j + 1], wrap);
                    puff(q[j], wrap);
                }
            }
        }
    }

    private static void puff(float[] v, float wrap) {
        int g = Math.clamp((int) (255 * v[6]), 0, 255);
        stream.addVertex(v[0], v[1], v[2]).setUv(v[3], v[4] + wrap).setColor(g, g, g, Math.clamp((int) (255 * v[5]), 0, 255));
    }

    /** A pushing beam: as wide and as tall as what it sweeps along. */
    private static void gust(Shown s, float left, Vec3 cam, Vec3 right, Vec3 up) {
        Ray r = s.ray;
        double h = r.high();
        Vec3 from = r.from().add(0, h / 2 + 0.02, 0).subtract(cam), to = r.to().add(0, h / 2 + 0.02, 0).subtract(cam), dir = to.subtract(from).normalize(), x = across(dir), y = new Vec3(0, 1, 0);
        double w = r.wide() / 2, thin = 0.3 + 0.7 * left;
        double near = RayMath.off(new double[3], new double[] {from.x, from.y, from.z}, new double[] {to.x, to.y, to.z});
        float open = (float) RayMath.ease(w * 0.7, w * 1.5, near); // whoever is swept along in it still sees where they go
        box(solid, from, to, x, y, w * 0.24 * thin, h * 0.12 * thin, 1, ICE, left * open);
        box(solid, from, to, x, y, w * 0.55 * thin, h * 0.28 * thin, 1, CYAN, 0.55F * left * open);
        flow(from, to, x, y, w * thin, h / 2 * thin, 0.5F * left, near < w * 1.3);
        box(light, from, to, x, y, w * 0.8 * thin, h * 0.4 * thin, 1, CYAN, 0.28F * left * bright);
        box(light, from, to, x, y, w * 1.15 * thin, h * 0.56 * thin, 1, CYAN, 0.12F * left * bright);
        glow(from, right, up, h * 0.9, CYAN, 0.7F * left * bright);
        glow(to, right, up, h * 0.9, CYAN, 0.7F * left * bright);
    }

    /** The four sides of a pushing beam, breath racing along them. */
    private static void flow(Vec3 from, Vec3 to, Vec3 x, Vec3 y, double w, double h, float a, boolean inside) {
        double len = from.distanceTo(to);
        int n = Math.max(1, (int) (len / 3));
        for (int f = 0; f < 4; f++) {
            Vec3 out = f % 2 == 0 ? x.scale(f == 0 ? 1 : -1) : y.scale(f == 1 ? 1 : -1), edge = f % 2 == 0 ? y : x;
            double reach = f % 2 == 0 ? w : h, half = f % 2 == 0 ? h : w;
            for (int i = 0; i < n; i++) {
                Vec3 p = from.lerp(to, i / (double) n).add(out.scale(reach)), q = from.lerp(to, (i + 1) / (double) n).add(out.scale(reach));
                if (!inside && out.dot(p) >= 0) continue;
                float v0 = (float) ((len * i / n - time * 2.4) / TILE % 64), v1 = v0 + (float) (len / n / TILE), u = (float) (half * 2 / TILE);
                corner(p.subtract(edge.scale(half)), 0, v0, a);
                corner(p.add(edge.scale(half)), u, v0, a);
                corner(q.add(edge.scale(half)), u, v1, a);
                corner(q.subtract(edge.scale(half)), 0, v1, a);
            }
        }
    }

    private static void corner(Vec3 p, float u, float v, float a) {
        double far = p.length();
        stream.addVertex((float) p.x, (float) p.y, (float) p.z).setUv(u, v).setColor(255, 255, 255, (int) (255 * a * clear(far) * (float) RayMath.ease(0.2, 1.5, far)));
    }

    /** A pulse: the low wall that hurts whoever has their feet in it, as high as it catches, and light trailing behind it on the floor. */
    private static void wave(Shown s, float left, float partial, Vec3 cam) {
        if (s.ground == null) return;
        double q = front(s.ray, s.age + partial), h = s.ray.high(), back = Math.max(0, q - 0.4), trail = Math.max(0, q - 1.8);
        for (int i = 0; i < PIECES; i++) {
            double t0 = i * Math.PI * 2 / PIECES, t1 = (i + 1) * Math.PI * 2 / PIECES, y = s.ground[i] + 0.02 - cam.y;
            double c0 = Math.cos(t0), s0 = Math.sin(t0), c1 = Math.cos(t1), s1 = Math.sin(t1), ox = s.ray.from().x - cam.x, oz = s.ray.from().z - cam.z;
            Vec3 a = new Vec3(ox + c0 * q, y, oz + s0 * q), b = new Vec3(ox + c1 * q, y, oz + s1 * q), c = new Vec3(ox + c1 * back, y, oz + s1 * back), d = new Vec3(ox + c0 * back, y, oz + s0 * back);
            Vec3 tall = new Vec3(0, h, 0), out = new Vec3(c0 + c1, 0, s0 + s1);
            // the side turned to the eye, then its top
            boolean outside = out.dot(a) < 0;
            Vec3 p = outside ? a : d, r = outside ? b : c;
            quad(solid, p, r, r.add(tall), p.add(tall), CYAN, 0.82F * left, ICE, 0.95F * left);
            quad(solid, a.add(tall), b.add(tall), c.add(tall), d.add(tall), ICE, left, CYAN, 0.8F * left);
            quad(light, p.add(tall), r.add(tall), r.add(tall.scale(2.1)), p.add(tall.scale(2.1)), CYAN, 0.55F * left * bright, CYAN, 0);
            quad(light, d, c, new Vec3(ox + c1 * trail, y, oz + s1 * trail), new Vec3(ox + c0 * trail, y, oz + s0 * trail), CYAN, 0.6F * left * bright, CYAN, 0);
        }
    }

    // ---- shapes, all from the eye ----

    /** A way across {@code dir}, level where there is one. */
    private static Vec3 across(Vec3 dir) {
        return dir.cross(Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
    }

    /** A square beam from {@code from} to {@code to}, {@code w} and {@code h} each way along {@code x} and {@code y}, {@code thin} of that at its end; only the sides turned to the eye. */
    private static void box(BufferBuilder out, Vec3 from, Vec3 to, Vec3 x, Vec3 y, double w, double h, float thin, int rgb, float a) {
        double[][] c = {{-w, -h}, {w, -h}, {w, h}, {-w, h}};
        for (int i = 0; i < 4; i++) {
            double[] p = c[i], q = c[(i + 1) % 4];
            Vec3 p0 = from.add(x.scale(p[0])).add(y.scale(p[1])), q0 = from.add(x.scale(q[0])).add(y.scale(q[1]));
            if (x.scale(p[0] + q[0]).add(y.scale(p[1] + q[1])).dot(p0) >= 0) continue;
            quad(out, p0, q0, to.add(x.scale(q[0] * thin)).add(y.scale(q[1] * thin)), to.add(x.scale(p[0] * thin)).add(y.scale(p[1] * thin)), rgb, a, rgb, a);
        }
    }

    /** The first two corners in one colour, the others in another. */
    private static void quad(BufferBuilder out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int first, float a0, int then, float a1) {
        put(out, a, first, a0);
        put(out, b, first, a0);
        put(out, c, then, a1);
        put(out, d, then, a1);
    }

    private static void put(BufferBuilder out, Vec3 p, int rgb, float a) {
        out.addVertex((float) p.x, (float) p.y, (float) p.z).setColor(colour(rgb, a * clear(p.length())));
    }

    private static int colour(int rgb, float a) {
        return Math.clamp((int) (255 * a), 0, 255) << 24 | rgb;
    }

    /** What the fog leaves of light {@code far} off. */
    private static float clear(double far) {
        return 1 - (float) RayMath.ease(fog.start(), fog.end(), far);
    }

    /** A round of light turned to the eye, none at its rim; not in the face of who stands in it. */
    private static void glow(Vec3 p, Vec3 right, Vec3 up, double size, int rgb, float a) {
        a *= (float) RayMath.ease(0.5, 3, p.length());
        if (a <= 0) return;
        for (int k = 0; k < 8; k++) {
            put(light, p, rgb, a);
            for (int i = 0; i <= 2; i++) {
                double t = (k + i / 2.0) * Math.PI / 4;
                put(light, p.add(right.scale(Math.cos(t) * size)).add(up.scale(Math.sin(t) * size)), rgb, 0);
            }
        }
    }

    /** Eight thin rays that thin out to nothing: where a beam strikes. */
    private static void star(Vec3 p, Vec3 right, Vec3 up, double size, double wide, float turn, int rgb, float a) {
        a *= (float) RayMath.ease(0.5, 3, p.length());
        for (int k = 0; k < 8; k++) {
            double t = turn + k * Math.PI / 4, reach = size * (k % 2 == 0 ? 1 : 0.6);
            Vec3 way = right.scale(Math.cos(t)).add(up.scale(Math.sin(t))), side = right.scale(-Math.sin(t) * wide).add(up.scale(Math.cos(t) * wide)), tip = p.add(way.scale(reach));
            quad(light, p.subtract(side), p.add(side), tip, tip, rgb, a, rgb, 0);
        }
    }
}
