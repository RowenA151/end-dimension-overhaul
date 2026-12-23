package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.StarfallConfig;
import io.github.rowena151.endoverhaul.starfall.FallingStar;
import io.github.rowena151.endoverhaul.starfall.Starfall;
import io.github.rowena151.endoverhaul.starfall.StarfallMath;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What is seen of a {@link Starfall}: streaks far off across the sky, all out of one quarter of it as a real shower's are,
 * stars that fall far off before the clouds and past the islands into the deep,
 * and the light of the stars that come down near by: the head's glow with its four rays, the trail, and the thread of
 * light the trail leaves hanging over the place for a while.
 */
public final class StarfallView {
    private StarfallView() {}

    private static final float[] WHITE = {1.0F, 0.98F, 0.9F}, GOLD = {1.0F, 0.9F, 0.62F}, CYAN = {0.62F, 1.0F, 0.94F};
    /** Ticks a streak far off is seen for, and those from the start of one to the start of the next in its place. */
    private static final double STREAK = 22, EVERY = 44;
    /** Blocks of trail behind a falling star. */
    private static final double TRAIL = 46;

    /** A trail left hanging: from the sky down to where the star landed. */
    private record Wake(Vec3 top, Vec3 foot, long since) {}

    /** A star that falls far off, in front of the clouds and past the islands, only to be seen: from {@code from}, {@code step} a tick. */
    private record Far(Vec3 from, Vec3 step, long since, float size, float[] tint) {}

    /** Ticks a far star falls for, and how long its trail is in ticks of its way. */
    private static final int FAR_LIFE = 90, FAR_TRAIL = 13;

    private static final Deque<Wake> WAKES = new ArrayDeque<>();
    private static final Deque<Far> FARS = new ArrayDeque<>();
    private static final Set<Integer> landed = new HashSet<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(StarfallView::sky);
        NeoForge.EVENT_BUS.addListener(StarfallView::stars);
        PackPass.replay(StarfallView::stars);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            Starfall.client = Starfall.Sync.NONE;
            clear();
            FallingStar.SEEN.clear(); // the level is not yet gone here
        });
    }

    private static void clear() {
        WAKES.clear();
        FARS.clear();
        landed.clear();
        FallingStar.SEEN.removeIf(s -> s.isRemoved() || s.level() != Minecraft.getInstance().level);
    }

    private static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.END) {
            if (!WAKES.isEmpty() || !FARS.isEmpty() || !landed.isEmpty() || !FallingStar.SEEN.isEmpty()) clear();
            return;
        }
        long now = level.getGameTime();
        for (FallingStar s : FallingStar.SEEN)
            if (s.landed() && s.lain() < 5 && landed.add(s.getId())) WAKES.add(new Wake(s.from(), s.position(), now));
        while (!WAKES.isEmpty() && now - WAKES.peek().since() > StarfallConfig.trailTicks()) WAKES.poll();
        if (WAKES.isEmpty() && FallingStar.SEEN.isEmpty()) landed.clear();
        while (!FARS.isEmpty() && now - FARS.peek().since() > FAR_LIFE) FARS.poll();
        Starfall.Sync s = Starfall.client;
        Player eye = Minecraft.getInstance().player;
        if (s.until() == 0 || eye == null || Minecraft.getInstance().isPaused()) return;
        float strength = new StarfallMath.Shower(s.start(), s.until()).strength(now, StarfallConfig.fadeTicks());
        RandomSource r = level.random;
        if (r.nextFloat() < strength * StarfallConfig.farStars() / FAR_LIFE) FARS.add(far(r, eye.position(), StarfallMath.unit(s.start(), 0, 7) * Math.PI * 2, now));
    }

    /** A new far star, somewhere round {@code eye}, that slants away from the shower's quarter of the sky. */
    private static Far far(RandomSource r, Vec3 eye, double quarter, long now) {
        double a = r.nextDouble() * Math.PI * 2, d = 110 + r.nextDouble() * 170, speed = 3 + r.nextDouble() * 1.5, slant = 0.35 + r.nextDouble() * 0.25;
        Vec3 step = new Vec3(Math.cos(quarter) * slant, -1, Math.sin(quarter) * slant).normalize().scale(speed);
        Vec3 mid = eye.add(Math.cos(a) * d, 40 + r.nextDouble() * 40, Math.sin(a) * d);
        return new Far(mid.subtract(step.scale(FAR_LIFE * 0.45)), step, now, 0.6F + r.nextFloat() * 0.8F, r.nextInt(5) == 0 ? CYAN : GOLD);
    }

    static void light() {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA); // Fabulous keeps what is there by its alpha
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    static void done() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    // ---- far off ----

    private static void sky(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        Starfall.Sync s = Starfall.client;
        int most = StarfallConfig.streaks();
        if (s.until() == 0 || most <= 0 || mc.level == null || mc.level.dimension() != Level.END) return;
        double now = mc.level.getGameTime() + (double) e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float strength = new StarfallMath.Shower(s.start(), s.until()).strength(now, StarfallConfig.fadeTicks()), bright = StarfallConfig.brightness();
        if (strength <= 0 || bright <= 0) return;
        double t = now - s.start(), quarter = StarfallMath.unit(s.start(), 0, 7) * Math.PI * 2;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int places = (int) Math.ceil(most * EVERY / STREAK);
        for (int i = 0; i < places; i++) {
            double k = t / EVERY + StarfallMath.unit(i, 0, 8);
            long turn = (long) Math.floor(k);
            double u = (k - turn) * EVERY / STREAK;
            if (u >= 1 || StarfallMath.unit(i, turn, 9) >= strength) continue; // few at first, then more
            streak(b, e.getModelViewMatrix(), i, turn, u, quarter, bright);
        }
        var mesh = b.build();
        if (mesh == null) return;
        light();
        BufferUploader.drawWithShader(mesh);
        done();
    }

    /** One streak at {@code u} (0 to 1) of its way: away from the shower's quarter of the sky, and always downward. */
    private static void streak(BufferBuilder b, Matrix4f pose, int i, long turn, double u, double quarter, float bright) {
        double round = quarter + (StarfallMath.unit(i, turn, 10) - 0.5) * Math.PI * 1.8, high = Math.toRadians(28 + 50 * StarfallMath.unit(i, turn, 11));
        double run = Math.toRadians(14 + 22 * StarfallMath.unit(i, turn, 12)), size = 0.5 + StarfallMath.unit(i, turn, 13);
        double lean = Mth.clamp(Math.sin(round - quarter) * 0.9, -0.9, 0.9);
        double head = Math.min(1, u * 1.35), tail = Math.max(0, u * 1.35 - 0.45);
        float a = (float) (Math.min(1, (1 - u) * 2.2) * Math.min(1, u * 8) * bright);
        float[] c = StarfallMath.unit(i, turn, 14) < 0.2 ? CYAN : GOLD;
        Vector3f h = on(round, high, run * head, lean), q = on(round, high, run * tail, lean);
        Vector3f side = new Vector3f(h).sub(q).cross(h).normalize().mul((float) (0.16 * size));
        b.addVertex(pose, h.x - side.x, h.y - side.y, h.z - side.z).setColor(WHITE[0], WHITE[1], WHITE[2], a);
        b.addVertex(pose, h.x + side.x, h.y + side.y, h.z + side.z).setColor(WHITE[0], WHITE[1], WHITE[2], a);
        b.addVertex(pose, q.x, q.y, q.z).setColor(c[0], c[1], c[2], 0);
        SkyDraw.glow(b, pose, h.x, h.y, h.z, (float) (0.9 * size), c, a * 0.5F, 8);
        SkyDraw.glow(b, pose, h.x, h.y, h.z, (float) (0.32 * size), WHITE, a, 8);
    }

    /** The point {@code along} (radians) a streak's way down the sky sphere from (round, high). */
    private static Vector3f on(double round, double high, double along, double lean) {
        double h = high - along * Math.sqrt(1 - lean * lean), r = round + along * lean / Math.max(0.3, Math.cos(high));
        return new Vector3f((float) (Math.cos(r) * Math.cos(h)), (float) Math.sin(h), (float) (Math.sin(r) * Math.cos(h))).mul(SkyDraw.DIST);
    }

    // ---- near by ----

    private static void stars(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        float bright = StarfallConfig.brightness();
        if (FallingStar.SEEN.isEmpty() && WAKES.isEmpty() && FARS.isEmpty() || mc.level == null || bright <= 0) return;
        Vec3 cam = e.getCamera().getPosition();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + (double) partial;
        Vector3f right = new Vector3f(e.getCamera().getLeftVector()).negate(), up = new Vector3f(e.getCamera().getUpVector());
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (Far f : FARS) {
            double age = now - f.since();
            float a = (float) (Math.min(1, age / 15) * Mth.clamp((FAR_LIFE - age) / 25, 0, 1)) * bright;
            if (a <= 0) continue;
            Vec3 at = f.from().add(f.step().scale(age)).subtract(cam), tail = at.subtract(f.step().scale(Math.min(age, FAR_TRAIL)));
            beam(b, at, tail, 1.1 * f.size(), f.tint(), 0.4F * a, 0);
            beam(b, at, tail.add(at).scale(0.5), 0.4 * f.size(), WHITE, 0.9F * a, 0);
            glow(b, at, right, up, 3.2 * f.size(), f.tint(), 0.5F * a);
            glow(b, at, right, up, 1.1 * f.size(), WHITE, 0.9F * a);
        }
        for (Wake w : WAKES) {
            float left = 1 - (float) (now - w.since()) / StarfallConfig.trailTicks();
            if (left > 0) beam(b, w.foot().add(0, 0.3, 0).subtract(cam), w.top().subtract(cam), 0.1 + 0.25 * (1 - left), GOLD, 0.45F * left * left * bright, 0.04F * left * bright);
        }
        for (FallingStar s : FallingStar.SEEN) {
            if (s.level() != mc.level || s.isRemoved()) continue;
            Vec3 at = s.getPosition(partial).add(0, 0.25, 0).subtract(cam);
            float burn = s.burning(partial) * bright;
            if (burn <= 0) continue;
            double far = at.length();
            if (!s.landed()) {
                double trail = Math.min(TRAIL, s.from().distanceTo(s.getPosition(partial)));
                Vec3 tail = at.subtract(s.way().scale(trail));
                beam(b, at, tail, 0.75, GOLD, 0.4F * burn, 0);
                beam(b, at, tail.add(at).scale(0.5), 0.26, WHITE, 0.95F * burn, 0);
            }
            float beat = s.landed() ? 0.8F + 0.2F * Mth.sin((float) (now * 0.13)) : 1;
            at = at.scale(Math.max(0.2, 1 - 0.6 / Math.max(0.6, far))); // before its body, not through it
            double size = (s.landed() ? 1.1 : 2.0) + far * 0.012; // never lost in the distance
            glow(b, at, right, up, size, GOLD, 0.55F * burn * beat);
            glow(b, at, right, up, size * 0.4, WHITE, 0.8F * burn * beat);
            rays(b, at, right, up, size * 1.7 * beat, WHITE, 0.7F * burn);
        }
        var mesh = b.build();
        if (mesh == null) return;
        light();
        RenderSystem.enableDepthTest();
        BufferUploader.drawWithShader(mesh);
        done();
    }

    private static void put(BufferBuilder b, double x, double y, double z, float[] c, float a) {
        b.addVertex((float) x, (float) y, (float) z).setColor(c[0], c[1], c[2], Math.min(1, a));
    }

    /** A strip of light from {@code p} to {@code q} (from the eye), {@code half} wide each way at p, brightest along its middle, its flat side to the eye. */
    private static void beam(BufferBuilder b, Vec3 p, Vec3 q, double half, float[] c, float a, float end) {
        Vec3 side = q.subtract(p).cross(p.add(q).scale(0.5));
        if (side.lengthSqr() < 1.0E-8) return;
        side = side.normalize();
        Vec3 s = side.scale(Math.max(half, p.length() * 0.0016)), t = side.scale(Math.max(half * (end > 0 ? 1 : 0.15), q.length() * 0.0012));
        for (int k = -1; k <= 1; k += 2) {
            put(b, p.x, p.y, p.z, c, a);
            put(b, p.x + s.x * k, p.y + s.y * k, p.z + s.z * k, c, 0);
            put(b, q.x, q.y, q.z, c, end);
            put(b, q.x, q.y, q.z, c, end);
            put(b, p.x + s.x * k, p.y + s.y * k, p.z + s.z * k, c, 0);
            put(b, q.x + t.x * k, q.y + t.y * k, q.z + t.z * k, c, 0);
        }
    }

    /** A round of light turned to the eye: {@code a} strong in its middle, none at its rim. */
    static void glow(BufferBuilder b, Vec3 p, Vector3f u, Vector3f v, double size, float[] c, float a) {
        for (int k = 0; k < 16; k++) {
            put(b, p.x, p.y, p.z, c, a);
            rim(b, p, u, v, size, k * Math.PI / 8, c);
            rim(b, p, u, v, size, (k + 1) * Math.PI / 8, c);
        }
    }

    private static void rim(BufferBuilder b, Vec3 p, Vector3f u, Vector3f v, double r, double t, float[] c) {
        double x = Math.cos(t) * r, y = Math.sin(t) * r;
        put(b, p.x + u.x * x + v.x * y, p.y + u.y * x + v.y * y, p.z + u.z * x + v.z * y, c, 0);
    }

    /** Four thin rays, as a Fixed Star has in the Lattice. */
    private static void rays(BufferBuilder b, Vec3 p, Vector3f u, Vector3f v, double size, float[] c, float a) {
        for (int k = 0; k < 4; k++) {
            double t = k * Math.PI / 2;
            for (int s = -1; s <= 1; s += 2) {
                put(b, p.x, p.y, p.z, c, a);
                rim(b, p, u, v, size * 0.09, t + s * Math.PI / 2, c);
                rim(b, p, u, v, size, t, c);
            }
        }
    }
}
