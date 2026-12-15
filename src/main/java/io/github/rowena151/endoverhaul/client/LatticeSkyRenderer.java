package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.lattice.LatticeSky;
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
 * (the way home teal, the one looked at brighter), and above the origin the marker (a codename, docs/13). All positions come from the pure
 * {@link LatticeSky}; this class only draws.
 */
public final class LatticeSkyRenderer {
    private LatticeSkyRenderer() {}

    private static final float DIST = 100.0F;
    private static final float[] AMBER = {1.0F, 0.72F, 0.25F}, TEAL = {0.35F, 0.95F, 0.85F}, FIELD = {0.75F, 0.75F, 0.95F}, WHITE = {1.0F, 0.97F, 0.9F};
    private static List<float[]> field;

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
        for (float[] s : field(v.sky().field())) glow(b, pose, s[0], s[1], s[2], s[4], FIELD, s[3], 5);
        List<int[]> gates = new ArrayList<>(v.gates().length / 2);
        for (int i = 0; i + 1 < v.gates().length; i += 2) gates.add(new int[] {v.gates()[i], v.gates()[i + 1]});
        double time = mc.level.getGameTime() + partial;
        for (LatticeSky.Constellation c : LatticeSky.constellations(vx, vz, gates, v.entryX(), v.entryZ(), v.aimX(), v.aimZ(), v.hasAim(), v.sky())) {
            float[] col = c.entry() ? TEAL : AMBER;
            // With a lock, the gate locked on flares and every other recedes, so what you are flying to is never in doubt.
            float boost = c.aimed() ? 1.6F : v.hasAim() ? 0.35F : 0.7F;
            // Every gate wears a ring: a constellation with a ring is a way out, the loose field stars are not.
            float pulse = c.aimed() ? 0.75F + 0.25F * (float) Math.sin(time * 0.35) : 1.0F;
            ring(b, pose, c.centre(), c.radiusDegrees() + (c.aimed() ? 2.5 : 1.2), c.aimed() ? WHITE : col,
                    (c.aimed() ? 0.85F * pulse : 0.28F * boost), c.aimed() ? 0.05F : 0.04F);
            float starSize = (float) Math.max(0.35, Math.min(1.1, c.radiusDegrees() / 10.0));
            LatticeSky.Star prev = null;
            for (LatticeSky.Star s : c.stars()) {
                float tw = 0.85F + 0.15F * (float) Math.sin(time * 0.05 + s.dir().x() * 40);
                glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), starSize * 3.0F, col, 0.5F * boost * s.bright(), 12);
                glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), starSize * 0.7F, col, boost * s.bright() * tw, 8);
                if (c.aimed()) glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), starSize * 0.35F, WHITE, 0.9F * tw, 6); // the one looked at burns white-hot
                if (prev != null) line(b, pose, prev.dir(), s.dir(), starSize * (c.aimed() ? 0.3F : 0.16F), c.aimed() ? WHITE : col, Math.min(1F, 0.45F * boost));
                prev = s;
            }
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        if (v != LatticeView.NONE) { // before the first view only the field shows, not a marker at a guessed place
            // The marker in ordinary blending, so its dark centre covers what is behind it.
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            BufferBuilder mb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            marker(mb, pose, LatticeSky.marker(vx, vz, v.sky()), time);
            var markerMesh = mb.build();
            if (markerMesh != null) BufferUploader.drawWithShader(markerMesh);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** It does not move or react. An almond of dark violet, a pale ring, a black centre that is always toward you. */
    private static void marker(BufferBuilder b, Matrix4f pose, double[] e, double time) {
        Vector3f n = new Vector3f((float) e[0], (float) e[1], (float) e[2]).normalize();
        float r = (float) Math.tan(Math.toRadians(e[3])) * DIST;
        Vector3f centre = new Vector3f(n).mul(DIST);
        Vector3f up = Math.abs(n.y) > 0.99F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(up).cross(n).normalize(), w = new Vector3f(n).cross(u).normalize();
        int seg = 28;
        for (int ring = 0; ring < 3; ring++) {
            float rx = ring == 0 ? r : ring == 1 ? r * 0.42F : r * 0.18F, ry = ring == 0 ? r * 0.42F : rx;
            float[] col = ring == 0 ? new float[] {0.30F, 0.12F, 0.45F} : ring == 1 ? new float[] {0.85F, 0.80F, 0.95F} : new float[] {0.02F, 0.0F, 0.05F};
            float a = ring == 0 ? 0.55F : ring == 1 ? 0.65F : 0.9F;
            for (int k = 0; k < seg; k++) {
                double a0 = k * Math.PI * 2 / seg, a1 = (k + 1) * Math.PI * 2 / seg;
                Vector3f p0 = new Vector3f(centre).add(new Vector3f(u).mul((float) Math.cos(a0) * rx)).add(new Vector3f(w).mul((float) Math.sin(a0) * ry));
                Vector3f p1 = new Vector3f(centre).add(new Vector3f(u).mul((float) Math.cos(a1) * rx)).add(new Vector3f(w).mul((float) Math.sin(a1) * ry));
                b.addVertex(pose, centre.x, centre.y, centre.z).setColor(col[0], col[1], col[2], a);
                b.addVertex(pose, centre.x, centre.y, centre.z).setColor(col[0], col[1], col[2], a);
                b.addVertex(pose, p1.x, p1.y, p1.z).setColor(col[0], col[1], col[2], a * 0.8F);
                b.addVertex(pose, p0.x, p0.y, p0.z).setColor(col[0], col[1], col[2], a * 0.8F);
            }
        }
    }

    /** A soft round light: a fan, full at the centre and clear at the rim. */
    private static void glow(BufferBuilder b, Matrix4f pose, double dx, double dy, double dz, float size, float[] c, float a, int seg) {
        Vector3f n = new Vector3f((float) dx, (float) dy, (float) dz).normalize();
        Vector3f centre = new Vector3f(n).mul(DIST);
        Vector3f up = Math.abs(n.y) > 0.99F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(up).cross(n).normalize().mul(size), v = new Vector3f(n).cross(u).normalize().mul(size);
        for (int k = 0; k < seg; k++) {
            double a0 = k * Math.PI * 2 / seg, a1 = (k + 1) * Math.PI * 2 / seg;
            b.addVertex(pose, centre.x, centre.y, centre.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, centre.x + u.x * (float) Math.cos(a1) + v.x * (float) Math.sin(a1), centre.y + u.y * (float) Math.cos(a1) + v.y * (float) Math.sin(a1),
                    centre.z + u.z * (float) Math.cos(a1) + v.z * (float) Math.sin(a1)).setColor(c[0], c[1], c[2], 0);
            b.addVertex(pose, centre.x + u.x * (float) Math.cos(a0) + v.x * (float) Math.sin(a0), centre.y + u.y * (float) Math.cos(a0) + v.y * (float) Math.sin(a0),
                    centre.z + u.z * (float) Math.cos(a0) + v.z * (float) Math.sin(a0)).setColor(c[0], c[1], c[2], 0);
        }
    }

    /** A thin ring on the sky around {@code centre}, {@code radiusDeg} degrees out; {@code width} as a share of the radius. */
    private static void ring(BufferBuilder b, Matrix4f pose, LatticeSky.Dir centre, double radiusDeg, float[] c, float a, float width) {
        Vector3f n = new Vector3f((float) centre.x(), (float) centre.y(), (float) centre.z()).normalize();
        Vector3f mid = new Vector3f(n).mul(DIST);
        Vector3f up = Math.abs(n.y) > 0.99F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(up).cross(n).normalize(), w = new Vector3f(n).cross(u).normalize();
        float r = (float) Math.tan(Math.toRadians(Math.min(radiusDeg, 60))) * DIST, inner = r * (1 - width), outer = r * (1 + width);
        int seg = 48;
        for (int k = 0; k < seg; k++) {
            double a0 = k * Math.PI * 2 / seg, a1 = (k + 1) * Math.PI * 2 / seg;
            Vector3f i0 = at(mid, u, w, a0, inner), i1 = at(mid, u, w, a1, inner), o0 = at(mid, u, w, a0, outer), o1 = at(mid, u, w, a1, outer);
            b.addVertex(pose, i0.x, i0.y, i0.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, o0.x, o0.y, o0.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, o1.x, o1.y, o1.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, i0.x, i0.y, i0.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, o1.x, o1.y, o1.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, i1.x, i1.y, i1.z).setColor(c[0], c[1], c[2], a);
        }
    }

    private static Vector3f at(Vector3f mid, Vector3f u, Vector3f w, double angle, float r) {
        return new Vector3f(mid).add(new Vector3f(u).mul((float) Math.cos(angle) * r)).add(new Vector3f(w).mul((float) Math.sin(angle) * r));
    }

    /** A faint thread between two stars of one constellation. */
    private static void line(BufferBuilder b, Matrix4f pose, LatticeSky.Dir from, LatticeSky.Dir to, float width, float[] c, float a) {
        Vector3f p = new Vector3f((float) from.x(), (float) from.y(), (float) from.z()).normalize().mul(DIST);
        Vector3f q = new Vector3f((float) to.x(), (float) to.y(), (float) to.z()).normalize().mul(DIST);
        Vector3f along = new Vector3f(q).sub(p);
        if (along.lengthSquared() < 1e-6F) return;
        Vector3f side = new Vector3f(along).cross(new Vector3f(p).normalize()).normalize().mul(width);
        b.addVertex(pose, p.x - side.x, p.y - side.y, p.z - side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, p.x + side.x, p.y + side.y, p.z + side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, q.x + side.x, q.y + side.y, q.z + side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, p.x - side.x, p.y - side.y, p.z - side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, q.x + side.x, q.y + side.y, q.z + side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, q.x - side.x, q.y - side.y, q.z - side.z).setColor(c[0], c[1], c[2], a);
    }
}
