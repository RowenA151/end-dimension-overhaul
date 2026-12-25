package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.boss.TrueWyrm;
import io.github.rowena151.endoverhaul.boss.WyrmRules;
import io.github.rowena151.endoverhaul.boss.WyrmTrail;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The True Wyrm (scripts/models/true_wyrm.py). Its links are bones that hang on nothing: each is laid where the body is, along
 * the way the head has come ({@link WyrmTrail}). Its clips move only its head; what its scales and fins do runs down it from
 * here, link after link.
 */
public class TrueWyrmRenderer extends GeoEntityRenderer<TrueWyrm> implements QuickCubes<TrueWyrm> {
    /** How far behind the middle of its skull its head hangs on its neck. */
    private static final double NAPE = 1.7;

    public TrueWyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0;
        addRenderLayer(new GlowLayer<>(this, () -> 1));
    }

    /** Eighty blocks do not go red for one blow: its stars, its voice and what flies off it say that it was felt. */
    @Override
    public int getPackedOverlay(TrueWyrm w, float u, float partialTick) {
        return net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
    }

    private static final class Model extends NamedGeoModel<TrueWyrm> {
        private final WyrmTrail.Spot spot = new WyrmTrail.Spot();
        private final Matrix3f turn = new Matrix3f();
        private final Vector3f angles = new Vector3f();

        Model() {
            super(TrueWyrm.MODEL);
        }

        @Override
        public void setCustomAnimations(TrueWyrm w, long instanceId, AnimationState<TrueWyrm> state) {
            super.setCustomAnimations(w, instanceId, state);
            float partial = state.getPartialTick();
            double ox = Mth.lerp(partial, w.xo, w.getX()), oy = Mth.lerp(partial, w.yo, w.getY()), oz = Mth.lerp(partial, w.zo, w.getZ());
            float time = w.tickCount + partial;
            int act = w.act(), left = w.linksLeft(partial);
            float since = w.actTicks() + partial;
            GeoBone at = getAnimationProcessor().getBone("head_at");
            if (at == null) return;
            w.spot(NAPE, partial, spot);
            frame((float) Math.toRadians(w.rollAt(0, partial)));
            turn.rotateY(-w.lookYaw(partial) * Mth.DEG_TO_RAD).rotateX(w.lookPitch(partial) * Mth.DEG_TO_RAD);
            place(at, ox, oy, oz);
            at.setHidden(w.isDeadOrDying() && w.deathTime >= TrueWyrm.DEATH_TICKS - 2);
            for (int i = 0; i < WyrmRules.LINKS; i++) {
                GeoBone b = getAnimationProcessor().getBone("body_" + i);
                if (b == null) continue;
                boolean gone = i >= left;
                b.setHidden(gone);
                if (gone) continue;
                double behind = WyrmRules.NECK + i * WyrmRules.LINK;
                w.spot(behind, partial, spot);
                double x = spot.x, y = spot.y, z = spot.z;
                double[] up = {spot.ux, spot.uy, spot.uz};
                // from joint to joint, so that no bend opens a gap
                w.spot(behind + WyrmRules.LINK, partial, spot);
                double fx = x - spot.x, fy = y - spot.y, fz = z - spot.z, l = Math.max(1e-4, Math.sqrt(fx * fx + fy * fy + fz * fz));
                spot.fx = fx / l;
                spot.fy = fy / l;
                spot.fz = fz / l;
                double k = up[0] * spot.fx + up[1] * spot.fy + up[2] * spot.fz;
                double ux = up[0] - k * spot.fx, uy = up[1] - k * spot.fy, uz = up[2] - k * spot.fz, n = Math.max(1e-4, Math.sqrt(ux * ux + uy * uy + uz * uz));
                spot.ux = ux / n;
                spot.uy = uy / n;
                spot.uz = uz / n;
                spot.x = x;
                spot.y = y;
                spot.z = z;
                frame((float) Math.toRadians(w.rollAt(behind + WyrmRules.LINK / 2, partial)));
                place(b, ox, oy, oz);
                loose(w, i, time, act, since);
            }
            for (int s = 0; s < WyrmRules.STARS.length; s++) {
                GeoBone b = getAnimationProcessor().getBone("star_" + s);
                if (b == null) continue;
                float lit = w.star(s);
                b.setHidden(lit <= 0 || WyrmRules.STARS[s] >= left);
                float size = (0.72F + 0.28F * lit) * (1 + 0.06F * Mth.sin(time * (0.12F + 0.5F * (1 - lit)) + s * 2));
                b.updateScale(size, size, size);
                b.updateRotation(0, time * 0.03F + s, 0);
            }
        }

        /** {@link #turn}: from the model's own directions to those at {@link #spot}, rolled by {@code roll}. */
        private void frame(float roll) {
            turn.set((float) spot.rx(), (float) spot.ry(), (float) spot.rz(), (float) spot.ux, (float) spot.uy, (float) spot.uz, (float) -spot.fx, (float) -spot.fy, (float) -spot.fz);
            if (roll != 0) turn.rotateZ(-roll);
        }

        private void place(GeoBone b, double ox, double oy, double oz) {
            turn.getEulerAnglesZYX(angles);
            b.updateRotation(angles.x, angles.y, angles.z);
            b.updatePosition((float) (b.getPivotX() - (spot.x - ox) * 16), (float) ((spot.y - oy) * 16 - b.getPivotY()), (float) ((spot.z - oz) * 16 - b.getPivotZ()));
        }

        /** Its back scales, which lift and settle as it breathes and stand up in a wave before it shakes itself, and the fins it sculls with. */
        private void loose(TrueWyrm w, int i, float time, int act, float since) {
            float breath = Mth.sin(time * 0.055F - i * 0.42F), stand = 0;
            if (act == TrueWyrm.SHAKE) {
                float u = Mth.clamp((since - i * 0.55F) / 9, 0, 1), down = Mth.clamp((since - 62 - i * 0.9F) / 14, 0, 1);
                stand = u * u * (3 - 2 * u) * (1 - down) * (1 + 0.16F * Mth.sin(time * 2.6F + i * 1.7F));
            } else if (act == TrueWyrm.ROAR || act == TrueWyrm.INHALE) stand = 0.4F * Mth.clamp((since - i * 0.5F) / 12, 0, 1);
            else if (act == TrueWyrm.RUSH || act == TrueWyrm.DIVE) stand = -0.12F;
            else if (act == TrueWyrm.WRITHE) stand = 0.55F + 0.3F * Mth.sin(time * 1.3F - i * 0.8F);
            GeoBone spine = getAnimationProcessor().getBone("spine_" + i);
            if (spine != null) spine.updateRotation(0.05F * breath + 0.05F + 0.95F * stand, 0, 0);
            float beat = act == TrueWyrm.RUSH || act == TrueWyrm.DIVE || act == TrueWyrm.CLIMB ? 0.34F : 0.12F, wide = act == TrueWyrm.RUSH || act == TrueWyrm.DIVE ? 0.2F : 0.34F;
            float flap = wide * Mth.sin(time * beat - i * 0.5F) + 0.08F;
            float swept = act == TrueWyrm.RUSH || act == TrueWyrm.DIVE ? 0.5F : 0.1F * Mth.sin(time * beat - i * 0.5F - 1.2F);
            GeoBone l = getAnimationProcessor().getBone("fin_left_" + i), r = getAnimationProcessor().getBone("fin_right_" + i);
            if (l != null) l.updateRotation(0, swept, -flap);
            if (r != null) r.updateRotation(0, -swept, flap);
        }
    }

    /** It stands no way of its own: its links are laid out as the world lies. */
    @Override
    protected void applyRotations(TrueWyrm w, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {}

    @Override
    public boolean shouldRender(TrueWyrm w, Frustum frustum, double x, double y, double z) {
        return w.shouldRender(x, y, z) && frustum.isVisible(w.getBoundingBoxForCulling());
    }

    @Override
    protected float getDeathMaxRotation(TrueWyrm w) {
        return 0;
    }
}
