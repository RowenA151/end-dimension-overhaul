package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import io.github.rowena151.endoverhaul.sky.ConstellationShape;
import net.minecraft.network.chat.Component;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.travel.LatticeView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Lattice's sky (docs/07): a faint field of distant stars all round, each visible gate as an amber constellation
 * (the way home teal; the one locked on glows softly and is named), and above the origin the marker (a codename, docs/13). All positions come from the pure
 * {@link LatticeSky}; this class only draws.
 */
public final class LatticeSkyRenderer {
    private LatticeSkyRenderer() {}

    private static final float DIST = 100.0F;
    private static final float[] AMBER = {1.0F, 0.72F, 0.25F}, TEAL = {0.35F, 0.95F, 0.85F}, FIELD = {0.75F, 0.75F, 0.95F}, WHITE = {1.0F, 0.97F, 0.9F};
    private static final float[] WARM = {1.0F, 0.88F, 0.62F};
    private static List<float[]> field;
    private static int namedX = Integer.MIN_VALUE, namedZ = Integer.MIN_VALUE;
    private static double namedSince;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LatticeSkyRenderer::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> LatticeView.clear());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.Clone e) -> {
            if (e.getNewPlayer().level().dimension() != ModLattice.LATTICE) LatticeView.clear();
        });
    }

    /** A fixed field of faint stars: the Lattice's geometry, far beyond any gate. */
    private static List<float[]> field(int count) {
        if (field != null && field.size() == count) return field;
        java.util.Random r = new java.util.Random(0x1A77_1CE5L);
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double y = r.nextDouble() * 2 - 1, a = r.nextDouble() * Math.PI * 2, c = Math.sqrt(1 - y * y);
            out.add(new float[] {(float) (Math.cos(a) * c), (float) y, (float) (Math.sin(a) * c), 0.12F + r.nextFloat() * 0.25F, 0.12F + r.nextFloat() * 0.18F});
        }
        return field = out;
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != ModLattice.LATTICE) return;
        LatticeView v = LatticeView.client, was = LatticeView.previous;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        // Glide from the previous view to this one over the tick after it came, so constellations don't step at 20 Hz.
        double f = Math.max(0, Math.min(1, mc.level.getGameTime() + partial - LatticeView.receivedAt));
        double vx = was.x() + (v.x() - was.x()) * f, vz = was.z() + (v.z() - was.z()) * f;
        Matrix4f pose = e.getModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull(); // threads and fans are seen from inside the sky sphere, whatever their winding
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (float[] s : field(v.sky().field())) SkyDraw.glow(b, pose, s[0], s[1], s[2], s[4], FIELD, s[3], 5);
        List<int[]> gates = new ArrayList<>(v.gates().length / 2);
        for (int i = 0; i + 1 < v.gates().length; i += 2) gates.add(new int[] {v.gates()[i], v.gates()[i + 1]});
        double time = mc.level.getGameTime() + partial;
        LatticeSky.Constellation named = null;
        for (LatticeSky.Constellation c : LatticeSky.constellations(vx, vz, gates, v.entryX(), v.entryZ(), v.aimX(), v.aimZ(), v.hasAim(), v.sky())) {
            float[] col = c.entry() ? TEAL : AMBER;
            // With a lock the gate locked on glows and every other recedes a little, so what you are flying to is never in
            // doubt; no rings (Rowen: a circle looked unnatural), just stars and their threads.
            float boost = c.aimed() ? 1.35F : v.hasAim() ? 0.45F : 0.65F;
            float starSize = (float) Math.max(0.35, Math.min(1.1, c.radiusDegrees() / 10.0));
            List<LatticeSky.Star> stars = c.stars();
            if (c.aimed()) {
                named = c;
                // A faint radial glow behind the figure, breathing slowly, and a thin broken arc for gaze travel.
                float breath = 0.75F + 0.25F * (float) Math.sin(time * 0.08);
                float r = (float) Math.tan(Math.toRadians(Math.min(c.radiusDegrees() * 1.5, 60))) * DIST;
                SkyDraw.glow(b, pose, c.centre().x(), c.centre().y(), c.centre().z(), r, col, 0.10F * breath, 32);
                SkyDraw.glow(b, pose, c.centre().x(), c.centre().y(), c.centre().z(), r * 0.55F, WHITE, 0.05F * breath, 24);
                SkyDraw.arcs(b, pose, c.centre().x(), c.centre().y(), c.centre().z(), c.radiusDegrees() * 1.2 + 1.0, r * 0.006F + 0.03F, 7, 0.38F,
                        time * 0.004, WHITE, 0.30F * breath);
            }
            double[] x = new double[stars.size()], y = new double[stars.size()], z = new double[stars.size()];
            for (int i = 0; i < stars.size(); i++) {
                x[i] = stars.get(i).dir().x();
                y[i] = stars.get(i).dir().y();
                z[i] = stars.get(i).dir().z();
            }
            int[] link = ConstellationShape.tree(x, y, z);
            for (int i = 0; i < stars.size(); i++) {
                LatticeSky.Star s = stars.get(i);
                // Twinkling: the aimed figure's stars more and faster, each on its own phase.
                float tw = c.aimed() ? 0.7F + 0.3F * (float) Math.sin(time * 0.21 + i * 1.7 + s.dir().x() * 40)
                        : 0.85F + 0.15F * (float) Math.sin(time * 0.05 + s.dir().x() * 40);
                SkyDraw.glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), starSize * 3.0F, col, 0.45F * boost * s.bright(), 12);
                SkyDraw.glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), starSize * 0.7F, col, Math.min(1F, boost * s.bright() * tw), 8);
                if (c.aimed()) SkyDraw.glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), starSize * 0.32F, WHITE, 0.8F * tw, 6);
                if (link[i] >= 0) {
                    LatticeSky.Dir t = stars.get(link[i]).dir();
                    SkyDraw.line(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), t.x(), t.y(), t.z(), starSize * (c.aimed() ? 0.16F : 0.11F),
                            c.aimed() ? WARM : col, Math.min(1F, (c.aimed() ? 0.55F : 0.35F) * boost));
                }
            }
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        if (named != null) {
            // The gate locked on is named under its figure, fading in over a second or so after the lock.
            if (named.gateX() != namedX || named.gateZ() != namedZ) {
                namedX = named.gateX();
                namedZ = named.gateZ();
                namedSince = time;
            }
            float in = (float) Math.max(0, Math.min(1, (time - namedSince) / 25.0));
            var buffers = mc.renderBuffers().bufferSource();
            float h = (float) Math.max(0.6, Math.tan(Math.toRadians(named.radiusDegrees())) * DIST * 0.12);
            SkyDraw.name(pose, e.getCamera(), buffers, named.centre().x(), named.centre().y(), named.centre().z(), named.radiusDegrees() * 1.35 + 3,
                    gateLabel(named), h, named.entry() ? 0x9FF5E6 : 0xFFE2A8,
                    0.85F * in);
            buffers.endBatch();
            RenderSystem.enableBlend();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
        } else namedX = namedZ = Integer.MIN_VALUE;
        if (v != LatticeView.NONE) { // before the first view only the field shows, not a marker at a guessed place
            // The marker in ordinary blending, so its dark centre covers what is behind it.
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            BufferBuilder mb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            marker(mb, pose, LatticeSky.marker(vx, vz, v.sky()), time);
            var markerMesh = mb.build();
            if (markerMesh != null) BufferUploader.drawWithShader(markerMesh);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * The Eye. It does not follow you or react: an almond of dark violet under a faint corona, an Ender-eye iris of
     * teal glowing toward a pale rim, and a black slit pupil always toward you. Now and then it blinks, slowly, and its
     * pupil wanders a hair; nothing else about it ever changes.
     */
    private static void marker(BufferBuilder b, Matrix4f pose, double[] e, double time) {
        Vector3f n = new Vector3f((float) e[0], (float) e[1], (float) e[2]).normalize();
        float r = (float) Math.tan(Math.toRadians(e[3])) * DIST;
        Vector3f centre = new Vector3f(n).mul(DIST);
        Vector3f[] f = SkyDraw.frame(n);
        Vector3f u = f[0], w = f[1];
        // A slow blink about every 40 seconds (closing over half a second), and a pupil that drifts a little.
        double cycle = time % 800.0;
        float open = cycle < 14 ? (float) (0.08 + 0.92 * Math.abs(Math.cos(cycle / 14.0 * Math.PI))) : 1.0F;
        float drift = (float) (Math.sin(time * 0.011) * 0.05 + Math.sin(time * 0.0037) * 0.04);
        float h = r * 0.46F * open;
        // The corona: a wide soft haze, then the almond's own faint halo.
        fan(b, pose, centre, u, w, 0, 0, r * 1.9F, r * 1.25F, 48, 0.42F, 0.20F, 0.62F, 0.16F, 0.42F, 0.20F, 0.62F, 0.0F, false);
        fan(b, pose, centre, u, w, 0, 0, r * 1.25F, r * 0.75F * Math.max(0.5F, open), 40, 0.62F, 0.36F, 0.86F, 0.22F, 0.62F, 0.36F, 0.86F, 0.0F, true);
        // The almond: dark violet, a little lighter at its rim.
        fan(b, pose, centre, u, w, 0, 0, r, h, 48, 0.07F, 0.02F, 0.12F, 0.96F, 0.30F, 0.13F, 0.42F, 0.92F, true);
        if (open < 0.2F) return;
        // The iris, clipped to the lids as they close: deep teal at the pupil, glowing pale at its rim, faint gold ring.
        float ir = r * 0.40F, ih = Math.min(ir, h * 0.92F);
        fan(b, pose, centre, u, w, drift * r, 0, ir * 1.06F, ih * 1.06F, 40, 0.85F, 0.70F, 0.35F, 0.55F, 0.85F, 0.70F, 0.35F, 0.0F, false);
        fan(b, pose, centre, u, w, drift * r, 0, ir, ih, 40, 0.10F, 0.42F, 0.36F, 1.0F, 0.55F, 0.95F, 0.78F, 1.0F, false);
        // The slit pupil, upright (the lens is laid along w), a lens of black.
        fan(b, pose, centre, w, u, 0, drift * r, Math.min(r * 0.34F, ih * 0.9F), r * 0.075F, 24, 0.0F, 0.0F, 0.02F, 1.0F, 0.02F, 0.03F, 0.05F, 1.0F, true);
        // A glint.
        fan(b, pose, centre, u, w, drift * r - r * 0.13F, r * 0.12F * open, r * 0.05F, r * 0.05F * open, 12, 1.0F, 1.0F, 1.0F, 0.85F, 1.0F, 1.0F, 1.0F, 0.0F, false);
    }

    /**
     * A filled shape round a centre offset (ou, ow) on the sky: an ellipse, or with {@code almond} a lens with pointed
     * ends (its half-height falls off as the square of the way along). Colour and alpha run from the centre to the rim.
     */
    private static void fan(BufferBuilder b, Matrix4f pose, Vector3f centre, Vector3f u, Vector3f w, float ou, float ow, float rx, float ry, int seg,
            float r0, float g0, float b0, float a0, float r1, float g1, float b1, float a1, boolean almond) {
        Vector3f c = new Vector3f(centre).add(new Vector3f(u).mul(ou)).add(new Vector3f(w).mul(ow));
        for (int k = 0; k < seg; k++) {
            Vector3f p0 = rim(c, u, w, rx, ry, k * Math.PI * 2 / seg, almond), p1 = rim(c, u, w, rx, ry, (k + 1) * Math.PI * 2 / seg, almond);
            b.addVertex(pose, c.x, c.y, c.z).setColor(r0, g0, b0, a0);
            b.addVertex(pose, p0.x, p0.y, p0.z).setColor(r1, g1, b1, a1);
            b.addVertex(pose, p1.x, p1.y, p1.z).setColor(r1, g1, b1, a1);
        }
    }

    private static Vector3f rim(Vector3f c, Vector3f u, Vector3f w, float rx, float ry, double t, boolean almond) {
        double s = Math.sin(t), y = almond ? s * Math.abs(s) : s;
        return new Vector3f(c).add(new Vector3f(u).mul((float) Math.cos(t) * rx)).add(new Vector3f(w).mul((float) y * ry));
    }

    /** A gate's label under its figure (T22c): its sky name (given or seeded), as the other skies call it. */
    private static Component gateLabel(LatticeSky.Constellation c) {
        var g = io.github.rowena151.endoverhaul.sky.SkySync.clientGraph;
        if (g == io.github.rowena151.endoverhaul.sky.SkySync.Graph.EMPTY)
            return Component.translatable(c.entry() ? "sky.endoverhaul.lattice.home" : "sky.endoverhaul.lattice");
        String name = io.github.rowena151.endoverhaul.sky.SkyGraph.latticeGateName(c.gateX(), c.gateZ(), g.nameSeed(),
                io.github.rowena151.endoverhaul.sky.SkySync.clientKnown.names());
        return c.entry() ? Component.translatable("sky.endoverhaul.lattice.home.named", name) : Component.literal(name);
    }
}
