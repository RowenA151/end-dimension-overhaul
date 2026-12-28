package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The Starveil (docs/22): what hides the sky layer from the islands. Keyed only to the camera's height; it reads no
 * world data.
 * <ul>
 *   <li>From under the veil the sky's chunk sections are not drawn at all ({@code mixin/LevelRendererSkyCullMixin}), and a
 *       faint sheet at {@code veilY} tints the sky. Both last until the band's fog has closed ({@link #closed}): they went
 *       at its foot, and every sky island stood there at once.</li>
 *   <li>Inside the band ({@code veilBottom}..{@code veilTop}), the fog closes to {@code bandFogEnd} in navy #0E2A3A,
 *       thickest at the sheet, and the sky with it ({@link AbyssSky}), so nothing stands before it as a flat shape.</li>
 *   <li>Over it, the sheet is a sea of pale cloud ({@code veilOpacityAbove}, in low swells) the islands and the storm
 *       below show dimly through; it runs out to {@code veilReach} and rises to the horizon, where the air takes its haze
 *       colour ({@code veilAirHaze}), so it ends in no rim.</li>
 * </ul>
 */
public final class Starveil {
    private Starveil() {}

    private static final float NR = 0x0E / 255F, NG = 0x2A / 255F, NB = 0x3A / 255F;
    /** The cloud sea seen from above: its hollows navy-cyan, its crests a pale abyss cyan. */
    private static final float[] HOLLOW = {0.16F, 0.36F, 0.43F}, CREST = {0.66F, 0.89F, 0.90F};
    /** The haze the far cloud sea and the horizon melt into. */
    private static final float[] HAZE = {0.17F, 0.38F, 0.44F};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Starveil::render);
        PackPass.replay(Starveil::render);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
            fallbackFog(e);
            float k = band(e.getCamera());
            besideVeil = k > 0 ? e.getFarPlaneDistance() : Float.NaN;
            if (k <= 0) return;
            float far = Mth.lerp(k, e.getFarPlaneDistance(), Math.min(e.getFarPlaneDistance(), SkyConfig.bandFogEnd()));
            e.setFarPlaneDistance(far);
            e.setNearPlaneDistance(Mth.lerp(k, e.getNearPlaneDistance(), Math.min(e.getNearPlaneDistance(), far * 0.2F)));
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (ViewportEvent.ComputeFogColor e) -> {
            if (inEnd() && e.getCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE) {
                float o = over(e.getCamera().getPosition().y) * (float) SkyConfig.veilAirHaze() * (1 - StormFog.drawn()); // in a storm bank the air is violet
                if (o > 0) {
                    e.setRed(Mth.lerp(o, e.getRed(), HAZE[0]));
                    e.setGreen(Mth.lerp(o, e.getGreen(), HAZE[1]));
                    e.setBlue(Mth.lerp(o, e.getBlue(), HAZE[2]));
                }
            }
            float k = band(e.getCamera());
            if (k <= 0) return;
            e.setRed(Mth.lerp(k, e.getRed(), NR));
            e.setGreen(Mth.lerp(k, e.getGreen(), NG));
            e.setBlue(Mth.lerp(k, e.getBlue(), NB));
        });
    }

    /** The sheet as seen from over it goes on after the storm deck, which lies under it (from below the storm is in front). */
    public static void registerOver() {
        NeoForge.EVENT_BUS.addListener(Starveil::renderOver);
        PackPass.replay(Starveil::renderOver);
    }

    /** How far an eye at {@code y} is over the veil: 0 under its band, 1 over it. */
    static float over(double y) {
        if (!inEnd()) return 0;
        int lo = SkyConfig.veilY();
        return smooth((float) Mth.clamp((y - lo) / Math.max(1, SkyConfig.veilTop() - lo), 0, 1));
    }

    private static boolean inEnd() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END && SkyConfig.veil();
    }

    /** How deep in the veil band the camera is: 0 outside it, 1 at the sheet. */
    static float band(Camera camera) {
        if (!inEnd() || camera.getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return 0;
        double y = camera.getPosition().y;
        int lo = SkyConfig.veilBottom(), hi = SkyConfig.veilTop(), mid = SkyConfig.veilY();
        if (y <= lo || y >= hi) return 0;
        double t = y < mid ? (y - lo) / Math.max(1, mid - lo) : (hi - y) / Math.max(1, hi - mid);
        return (float) Mth.clamp(t * CLOSING, 0, 1);
    }

    /** Where the fog would end this frame without the band's own; NaN outside it. */
    private static float besideVeil = Float.NaN;

    /** Where this frame's fog ends without the veil's own, for the storm: that goes behind the veil as a whole ({@link BreathSky}). */
    static float fogWithout() {
        return Float.isNaN(besideVeil) ? RenderSystem.getShaderFogEnd() : besideVeil;
    }

    /** How much sooner than at the sheet the band's fog is at its thickest. */
    private static final double CLOSING = 1.5;

    /** The height at which the band's fog has closed on the way up: from here it hides the sky, below it the cull must (but never from an eye in the sky itself). */
    private static double closed() {
        int lo = SkyConfig.veilBottom();
        return Math.min(SkyConfig.biomeBottom(), lo + (SkyConfig.veilY() - lo) / CLOSING);
    }

    /** Sections whose origin y is at or above the returned y are not drawn; MAX_VALUE: draw all. */
    public static int cullFrom(Camera camera) {
        if (!SkyConfig.veilCull() || !inEnd() || camera.getPosition().y >= closed()) return Integer.MAX_VALUE;
        lastCull = System.nanoTime();
        return (SkyConfig.biomeBottom() >> 4) << 4;
    }

    /** When the vanilla renderer last ran the sky cull (the mixin calls {@link #cullFrom}). */
    private static volatile long lastCull;
    /** Sodium's own culling asks {@link #sodiumHides}: it then hides the sky too (it asks only when the view changes). */
    private static volatile boolean sodiumCulls;
    private static Boolean sodium;

    /** Sodium's culling ({@code mixin/SodiumSkyCullMixin}): whether the section whose floor is at {@code y} is of the hidden sky. */
    public static boolean sodiumHides(int y) {
        sodiumCulls = true;
        var renderer = Minecraft.getInstance().gameRenderer;
        return y >= SkyConfig.biomeBottom() >> 4 << 4 && y >= cullFrom(renderer.getMainCamera());
    }

    /** Whether the sky sections are really being culled now: the vanilla renderer is drawing and the cull ran this second. */
    static boolean culling() {
        if (sodium == null) {
            var mods = net.neoforged.fml.ModList.get();
            sodium = mods != null && (mods.isLoaded("sodium") || mods.isLoaded("embeddium") || mods.isLoaded("rubidium"));
        }
        return SkyConfig.veilCull() && (sodium ? sodiumCulls : System.nanoTime() - lastCull < 1_000_000_000L);
    }

    /**
     * Where the cull can't hide the sky (a Sodium whose culling we don't know; or veilCull off), from under the veil the
     * terrain fog turns round (spherical) and ends short of biomeBottom overhead, so the islands fade into the fog colour
     * and Sodium's fog occlusion drops their sections. Sideways sight is cut only when the islands are near overhead.
     */
    private static void fallbackFog(ViewportEvent.RenderFog e) {
        if (!inEnd() || culling()) return;
        double y = e.getCamera().getPosition().y;
        if (y >= closed()) return;
        float gap = (float) (SkyConfig.biomeBottom() - y) - 8;
        float far = Math.min(e.getFarPlaneDistance(), Math.max(SkyConfig.veilFallbackFogMin(), gap));
        e.setFogShape(com.mojang.blaze3d.shaders.FogShape.SPHERE);
        e.setFarPlaneDistance(far);
        e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * 0.75F));
        e.setCanceled(true);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred() || !inEnd()) return;
        Minecraft mc = Minecraft.getInstance();
        var cam = e.getCamera().getPosition();
        int veil = SkyConfig.veilY();
        // inside the band the fog takes over from it; over it, renderOver draws the cloud sea
        float alpha = (float) SkyConfig.veilOpacityBelow() * (1 - band(e.getCamera()));
        if (alpha <= 0.001 || cam.y >= closed()) return;
        FogReach planes = FogReach.now();
        float fogStart = planes.start(), fogEnd = planes.end();
        float[] fog = RenderSystem.getShaderFogColor();
        float reach = Math.max(fogEnd * 1.15F, 64);
        float y = (float) (veil - cam.y);
        // a grid fixed in the world (so the cloud patches don't swim as you move), drawn round the camera
        int cell = CELL * Math.max(1, Mth.ceil(reach / 400)), n = (int) Math.ceil(reach / cell) + 1;
        int gx = Mth.floor(cam.x / cell), gz = Mth.floor(cam.z / cell);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        Sheet sh = new Sheet(b, view(), cam.x, cam.z, y, alpha, fog, fogStart, fogEnd, reach);
        Corners here = new Corners(2 * n + 1), next = new Corners(2 * n + 1);
        sh.row(here, (gx - n) * cell, (gz - n) * cell, cell);
        for (int i = -n; i < n; i++) {
            sh.row(next, (gx + i + 1) * cell, (gz - n) * cell, cell);
            sh.strip(here, next);
            Corners t = here;
            here = next;
            next = t;
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** The sheet's grid cell, blocks. */
    private static final int CELL = 12;

    /** A row of the sheet's corners: how far from the eye, the colour, and which edges of the screen each lies past. */
    private static final class Corners {
        float x;
        final float[] z;
        final int[] colour, past;

        Corners(int many) {
            z = new float[many];
            colour = new int[many];
            past = new int[many];
        }
    }

    /** One frame's sheet: colours each world-grid corner, and draws the cells that show. */
    private record Sheet(BufferBuilder b, Matrix4f view, double cx, double cz, float y, float alpha, float[] fog, float fogStart, float fogEnd, float reach) {
        void row(Corners r, int wx, int wz, int cell) {
            r.x = (float) (wx - cx);
            for (int k = 0; k < r.z.length; k++) {
                float x = r.x, z = r.z[k] = (float) (wz + k * cell - cz);
                float d = (float) Math.sqrt(x * x + z * z);
                float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0, 1);
                // the sheet's edge melts away, so no rim stands against the sky
                float edge = 1 - smooth(Mth.clamp((d / reach - 0.72F) / 0.28F, 0, 1));
                // a faint tint that fades out with distance
                float a = alpha * (1 - f * f) * edge;
                r.colour[k] = FastColor.ARGB32.color((int) (a * 255), (int) (Mth.lerp(f, NR, fog[0]) * 255) & 255, (int) (Mth.lerp(f, NG, fog[1]) * 255) & 255,
                        (int) (Mth.lerp(f, NB, fog[2]) * 255) & 255);
                r.past[k] = past(view, x, y, z);
            }
        }

        /** The cells between two rows, without those that are clear at every corner or off the screen. */
        void strip(Corners p, Corners q) {
            boolean on = false;
            for (int k = 0; k + 1 < p.z.length; k++) {
                boolean shows = ((p.colour[k] | p.colour[k + 1] | q.colour[k] | q.colour[k + 1]) >>> 24) != 0
                        && (p.past[k] & p.past[k + 1] & q.past[k] & q.past[k + 1]) == 0;
                if (shows && !on) { // a corner said twice, here and at the end, lifts the strip to its next piece
                    put(q, k);
                    put(q, k);
                    put(p, k);
                }
                if (shows) {
                    put(q, k + 1);
                    put(p, k + 1);
                } else if (on) put(p, k);
                on = shows;
            }
            if (on) put(p, p.z.length - 1);
        }

        private void put(Corners c, int k) {
            b.addVertex(c.x, y, c.z[k]).setColor(c.colour[k]);
        }
    }

    /** From places beside the eye to the screen, for what is drawn now. */
    private static Matrix4f view() {
        return new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
    }

    /** Which edges of the screen a place lies past, a bit for each. What lies past one edge with every corner can't be seen. */
    private static int past(Matrix4f view, float x, float y, float z) {
        float cx = view.m00() * x + view.m10() * y + view.m20() * z + view.m30(), cy = view.m01() * x + view.m11() * y + view.m21() * z + view.m31(),
                cz = view.m02() * x + view.m12() * y + view.m22() * z + view.m32(), cw = view.m03() * x + view.m13() * y + view.m23() * z + view.m33();
        return (cx < -cw ? 1 : 0) | (cx > cw ? 2 : 0) | (cy < -cw ? 4 : 0) | (cy > cw ? 8 : 0) | (cz < -cw ? 16 : 0);
    }

    /** The cloud sea's mesh: rings of corners round the eye, each {@link #GROW} times wider than the last, shared so it has no seams. */
    private static final int AROUND = 96;
    private static final float GROW = 1.11F, FIRST = 6;
    private static final float[] COS = new float[AROUND], SIN = new float[AROUND];
    /** Two rings' corners: x, y, z, r, g, b, a. */
    private static float[] inner = new float[AROUND * 7], outer = new float[AROUND * 7];
    /** Whether the slice between a spoke and the next can be in view, and whether a spoke bounds such a slice. */
    private static final boolean[] SLICE = new boolean[AROUND], SPOKE = new boolean[AROUND];
    private static final PatchGrid BROAD = new PatchGrid(), BODY = new PatchGrid(), FINE = new PatchGrid();

    static {
        for (int i = 0; i < AROUND; i++) {
            COS[i] = (float) Math.cos(i * Math.PI * 2 / AROUND);
            SIN[i] = (float) Math.sin(i * Math.PI * 2 / AROUND);
        }
    }

    private static void renderOver(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred() || !inEnd()) return;
        Minecraft mc = Minecraft.getInstance();
        var cam = e.getCamera().getPosition();
        float alpha = (float) SkyConfig.veilOpacityAbove(), up = (float) (cam.y - SkyConfig.veilY());
        // it gathers as the eye climbs out of the band's fog
        float show = Mth.clamp((up - 4) / Math.max(1, SkyConfig.veilTop() - SkyConfig.veilY()), 0, 1);
        if (alpha <= 0.001F || show <= 0) return;
        float[] fog = RenderSystem.getShaderFogColor();
        float reach = Math.min(SkyConfig.veilReach(), mc.gameRenderer.getDepthFar() * 0.94F), swell = (float) SkyConfig.veilSwell() * Mth.clamp(up / 40, 0.2F, 1);
        if (!look(up, reach, swell)) return;
        double time = (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20.0;
        BROAD.over(cam.x / 210 + time * 0.006, cam.z / 210 - 3.7, reach / 210);
        BODY.over(cam.x / 52 + time * 0.018, cam.z / 52, FINE_TO / 52 + 0.35);
        FINE.over(cam.x / 21 - time * 0.03, cam.z / 21 + 7.3, FINE_TO / 21);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < AROUND; i++) if (SPOKE[i]) sea(inner, i, 0, cam.x, cam.z, up, reach, swell, alpha, show, fog, time);
        for (float d = FIRST; ; d *= GROW) {
            float at = Math.min(d, reach);
            for (int i = 0; i < AROUND; i++) if (SPOKE[i]) sea(outer, i, at, cam.x, cam.z, up, reach, swell, alpha, show, fog, time);
            band(b);
            if (at >= reach) break;
        }
        // the haze over the horizon: the far sheet's own colour, thinning upward into the sky (a shader pack's sky keeps its own)
        for (int k = 1; k <= SKIRT && !PackPass.afterPack(); k++) {
            float t = k / (float) SKIRT;
            for (int i = 0; i < AROUND; i++) {
                int o = i * 7;
                System.arraycopy(inner, o, outer, o, 7);
                outer[o + 1] = reach * (0.24F * t * t + 0.04F * t) - up * 0.01F;
                outer[o + 6] = show * (1 - smooth(t));
            }
            band(b);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    private static final int SKIRT = 6;

    /** Marks the slices of the sea that can be in view; false: none. */
    private static boolean look(float up, float reach, float swell) {
        Matrix4f view = view();
        // under the eye the sea is flat but for its swells; it climbs to its end, never over the straight line to the skirt's top
        float low = -up - swell, near = -up + swell, high = Math.max(near, reach * 0.28F);
        java.util.Arrays.fill(SPOKE, false);
        boolean any = false;
        for (int i = 0; i < AROUND; i++) {
            int j = (i + 1) % AROUND;
            if (!(SLICE[i] = inView(view, low, near, high, COS[i] * reach, SIN[i] * reach, COS[j] * reach, SIN[j] * reach))) continue;
            SPOKE[i] = SPOKE[j] = any = true;
        }
        return any;
    }

    /** Whether any of the wedge can be on the screen that goes from under the eye ({@code low} to {@code near}) out to two corners
     *  ({@code low} to {@code high}): false only when all of it lies past one edge. */
    static boolean inView(Matrix4f view, float low, float near, float high, float x0, float z0, float x1, float z1) {
        int past = 0b11111;
        for (int k = 0; k < 6 && past != 0; k++) {
            float x = k < 2 ? 0 : k < 4 ? x0 : x1, y = (k & 1) == 0 ? low : k < 2 ? near : high, z = k < 2 ? 0 : k < 4 ? z0 : z1;
            past &= past(view, x, y, z);
        }
        return past == 0;
    }

    /** Draws the band between the two rings where it is in view; the outer one is then the next band's inner. */
    private static void band(BufferBuilder b) {
        for (int i = 0; i < AROUND; i++) {
            if (!SLICE[i]) continue;
            int j = (i + 1) % AROUND;
            if (i == 0 || !SLICE[i - 1]) { // a corner said twice, here and at the end, lifts the strip to its next piece
                put(b, outer, i);
                put(b, outer, i);
                put(b, inner, i);
            }
            put(b, outer, j);
            put(b, inner, j);
            if (j == 0 || !SLICE[j]) put(b, inner, j);
        }
        float[] t = inner;
        inner = outer;
        outer = t;
    }

    private static void put(BufferBuilder b, float[] v, int k) {
        int o = k * 7;
        b.addVertex(v[o], v[o + 1], v[o + 2]).setColor(v[o + 3], v[o + 4], v[o + 5], v[o + 6]);
    }

    /** The fine clouds have faded into the broad ones by here (the mesh is too wide out there to hold them). */
    private static final float FINE_TO = 190;

    /** One corner of the cloud sea, {@code d} out on spoke {@code i}: swells near by, one smooth haze far off that rises to the horizon. */
    private static void sea(float[] v, int i, float d, double cx, double cz, float up, float reach, float swell, float alpha, float show, float[] fog, double time) {
        int o = i * 7;
        float x = COS[i] * d, z = SIN[i] * d;
        double wx = x + cx, wz = z + cz;
        float broad = BROAD.at(wx / 210 + time * 0.006, wz / 210 - 3.7), near = 1 - smooth(Mth.clamp((d - 60) / (FINE_TO - 60), 0, 1));
        float cloud = broad, lit = 0;
        if (near > 0) {
            double px = wx / 52 + time * 0.018, pz = wz / 52;
            float body = BODY.at(px, pz), fine = FINE.at(wx / 21 - time * 0.03, wz / 21 + 7.3);
            cloud = Mth.lerp(near, broad, 0.3F * broad + 0.48F * body + 0.22F * fine);
            lit = near * (body - BODY.at(px + 0.35, pz + 0.25)); // the side toward the light
        }
        float t = smooth(Mth.clamp((cloud - 0.22F) / 0.56F, 0, 1)), far = smooth(Mth.clamp((d - 90) / (reach * 0.8F - 90), 0, 1));
        // nor may a bright bank stand edge-on at the horizon, where a hundred blocks fold into a line: by how flat the eye looks, too
        far = Math.max(far, smooth(Mth.clamp((0.5F - up / Math.max(1, d)) / 0.3F, 0, 1)));
        // out past the last islands the sheet climbs, until it meets the eye's own level at its end
        float climb = Mth.clamp((d - 200) / Math.max(1, reach - 200), 0, 1);
        v[o] = x;
        v[o + 1] = Mth.lerp(climb * climb * (2 - climb), -up + swell * (2 * t - 1) * near, -up * 0.01F);
        v[o + 2] = z;
        float bright = Mth.clamp(1 + 0.9F * lit, 0.7F, 1.35F);
        for (int c = 0; c < 3; c++) v[o + 3 + c] = Mth.lerp(far, Math.min(1, Mth.lerp(t, HOLLOW[c], CREST[c]) * bright), fog[c]);
        // thin in the hollows, thicker where the eye looks along it
        float grazing = Mth.clamp(d / Math.max(1, up * 3.2F), 0, 1);
        float k = alpha * (0.82F + 0.4F * t);
        v[o + 6] = Mth.clamp(k + (1 - k) * Math.max(grazing * 0.85F, far), 0, 1) * show;
        // a shader pack paints its own sky and fog: there the far sheet thins into them instead of ending in our haze
        if (PackPass.afterPack()) v[o + 6] *= 1 - far;
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    /** Smooth value noise in [0, 1] on a unit grid: the haze's patches. */
    static double patch(double x, double z) {
        int ix = Mth.floor(x), iz = Mth.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = rnd(ix, iz), b = rnd(ix + 1, iz), c = rnd(ix, iz + 1), d = rnd(ix + 1, iz + 1);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    static double rnd(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
