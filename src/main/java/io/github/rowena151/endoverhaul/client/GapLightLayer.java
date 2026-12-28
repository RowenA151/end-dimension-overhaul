package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The violet light that pours from a dying Custodian: a few shafts out of every gap a plate has left, longer as it goes on, gone as it breaks apart. */
class GapLightLayer extends GeoRenderLayer<Custodian> {
    /** Shafts out of each gap. */
    private static final int SHAFTS = 3;

    GapLightLayer(GeoRenderer<Custodian> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, Custodian c, BakedGeoModel model, @Nullable RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, float partialTick,
            int light, int overlay) {
        float shine = c.deathLight(partialTick) * (float) (double) LookConfig.GLOW_GAPS.get();
        if (shine <= 0) return;
        VertexConsumer out = buffers.getBuffer(RenderType.dragonRays());
        RandomSource random = RandomSource.create(c.getId() * 31L);
        float t = c.deathTime + partialTick;
        for (int i = 0; i < Custodian.PLATES.length; i++) {
            boolean open = i < c.shed();
            var bone = getGeoModel().getBone(open ? "glow_" + Custodian.PLATES[i].substring("plate_".length()) : "").orElse(null);
            for (int k = 0; k < SHAFTS; k++) {
                // drawn for every plate, gone or not, so that a shaft never jumps when the next plate goes
                Vector3f to = new Vector3f(random.nextFloat() * 2 - 1, random.nextFloat() * 1.4F - 0.5F, random.nextFloat() * 2 - 1).normalize();
                float length = 0.7F + random.nextFloat() * 1.3F, turn = random.nextFloat() * Mth.TWO_PI;
                if (bone == null) continue;
                float beat = 0.8F + 0.2F * Mth.sin(t * 0.35F + turn);
                shaft(pose, out, bone, to.rotateY(0.012F * t), length * beat, shine);
            }
        }
    }

    private static void shaft(PoseStack pose, VertexConsumer out, software.bernie.geckolib.cache.object.GeoBone bone, Vector3f to, float length, float shine) {
        pose.pushPose();
        // where the gap is now, as the clips move it, but the shaft keeps its own direction
        var at = bone.getModelPosition(); // sixteenths, x mirrored
        Matrix4f m = pose.last().pose();
        Vector3f from = new Vector3f((float) at.x / -16F, (float) at.y / 16F, (float) at.z / 16F);
        Vector3f side = new Vector3f(to).cross(0, 1, 0).normalize().mul(0.09F * length), up = new Vector3f(to).cross(side).normalize().mul(0.09F * length);
        Vector3f end = new Vector3f(to).mul(length).add(from);
        int near = (int) (150 * Math.min(1, shine)) << 24 | 0xD9A6FF, far = 0x00B060FF;
        for (int j = 0; j < 3; j++) {
            float a = j * Mth.TWO_PI / 3, b = (j + 1) * Mth.TWO_PI / 3;
            Vector3f p = new Vector3f(side).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a))).add(end), q = new Vector3f(side).mul(Mth.cos(b)).add(new Vector3f(up).mul(Mth.sin(b))).add(end);
            out.addVertex(m, from.x, from.y, from.z).setColor(near);
            out.addVertex(m, p.x, p.y, p.z).setColor(far);
            out.addVertex(m, q.x, q.y, q.z).setColor(far);
        }
        pose.popPose();
    }
}
