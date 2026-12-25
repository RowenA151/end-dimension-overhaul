package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.grip.Sag;
import javax.annotation.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearCube;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A Tear Cube's final model (GeckoLib): a translucent cube of dark violet tears round a slowly turning black core,
 * dripping. Scaled by its size and stretched as it hops, the way the slime renderer squishes a slime.
 */
public class TearCubeRenderer extends GeoEntityRenderer<TearCube> implements QuickCubes<TearCube> {
    /** Half its width, how deep it slumps over an edge, and how high it is, in blocks at size 1. */
    private static final double HALF = 4.3 / 16, DEEP = 4.6 / 16, HIGH = 8.0 / 16;
    /** How many strips a side of its shell is cut into as it slumps. */
    private static final int STRIPS = 6;
    private static final String[] DRIPS = {"drip_1", "drip_2", "drip_3"};

    private final GroundFollow<TearCube> ground = new GroundFollow<TearCube>(GroundRig.TEAR_CUBE).soft(HALF).sized(c -> c.shownSize(1));
    /** How the one being drawn slumps, or null. */
    @Nullable private Sag sag;

    /** Half water or more: its shell turns abyss cyan (scripts/models/tear_cube_water.py). */
    private static final ResourceLocation WATERY = EndOverhaul.id("textures/entity/tear_cube_water.png");

    public TearCubeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<TearCube>("tear_cube", "tear_cube", true) {
            @Override
            public ResourceLocation getTextureResource(TearCube cube) {
                return cube.looksWatery() ? WATERY : super.getTextureResource(cube);
            }
        });
        addRenderLayer(new MaskGlowLayer<>(this)); // the core's faint seams
        shadowRadius = 0.25F;
        NamedGeoModel<TearCube> model = (NamedGeoModel<TearCube>) getGeoModel();
        model.ground((cube, id, partial) -> {
            ground.pose(model, cube, id, partial);
            sag = ground.sag(cube, id);
            if (sag == null) return;
            for (String d : DRIPS) model.getBone(d).ifPresent(b -> lower(b, sag.at(b.getPivotX() / 16, b.getPivotZ() / 16)));
            model.getBone("inner").ifPresent(b -> lower(b, 0.45 * sag.at(0, 0)));
        });
    }

    private static void lower(GeoBone bone, double by) {
        bone.setPosY((float) (bone.getPosY() - 16 * DEEP * by));
        bone.resetStateChanges();
    }

    /** Its shell, slumped: each side in strips, lower where nothing holds it, the underside more than the top. */
    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, int colour) {
        if (sag == null || !bone.getName().equals("shell")) {
            QuickCubes.super.renderCubesOfBone(pose, bone, buffer, light, overlay, colour);
            return;
        }
        PoseStack.Pose last = pose.last();
        for (GeoCube cube : bone.getCubes()) for (GeoQuad quad : cube.quads()) {
            if (quad == null) continue;
            GeoVertex[] v = quad.vertices();
            last.normal().transform(quad.normal(), normal);
            int n = cube.size().x > 5 || cube.size().z > 5 ? STRIPS : 1;
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                corner(last, buffer, v, (float) i / n, (float) j / n, light, overlay, colour);
                corner(last, buffer, v, (i + 1F) / n, (float) j / n, light, overlay, colour);
                corner(last, buffer, v, (i + 1F) / n, (j + 1F) / n, light, overlay, colour);
                corner(last, buffer, v, (float) i / n, (j + 1F) / n, light, overlay, colour);
            }
        }
    }

    private final Vector3f normal = new Vector3f(), at = new Vector3f();

    /** A spot of a side, {@code s} of the way from its first corner to its second and {@code t} on to the other two. */
    private void corner(PoseStack.Pose pose, VertexConsumer buffer, GeoVertex[] v, float s, float t, int light, int overlay, int colour) {
        float a = (1 - s) * (1 - t), b = s * (1 - t), c = s * t, d = (1 - s) * t;
        at.set(v[0].position()).mul(a).add(v[1].position().x() * b, v[1].position().y() * b, v[1].position().z() * b)
                .add(v[2].position().x() * c, v[2].position().y() * c, v[2].position().z() * c).add(v[3].position().x() * d, v[3].position().y() * d, v[3].position().z() * d);
        double low = sag.at(at.x, at.z);
        at.y -= (float) (DEEP * low * (1 - 0.55 * at.y / HIGH));
        at.x *= (float) (1 - 0.1 * low * at.y / HIGH);
        at.z *= (float) (1 - 0.1 * low * at.y / HIGH);
        pose.pose().transformPosition(at);
        buffer.addVertex(at.x, at.y, at.z, colour, v[0].texU() * a + v[1].texU() * b + v[2].texU() * c + v[3].texU() * d,
                v[0].texV() * a + v[1].texV() * b + v[2].texV() * c + v[3].texV() * d, overlay, light, normal.x, normal.y, normal.z);
    }

    @Override
    public void preRender(PoseStack pose, TearCube cube, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, cube, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (isReRender) return;
        float size = cube.shownSize(partialTick);
        float squish = Mth.lerp(partialTick, cube.oSquish, cube.squish) / (size * 0.5F + 1.0F);
        float k = 1.0F / (squish + 1.0F);
        pose.scale(k * size, 1.0F / k * size, k * size);
    }

    /** It lights up inside as it gathers for a slam. */
    @Override
    public void render(TearCube e, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, LitWithin.light(e, "slam_windup", partial, light));
    }

    @Override
    protected float getShadowRadius(TearCube cube) {
        return 0.25F * cube.shownSize(1.0F);
    }

    @Override
    protected float getDeathMaxRotation(TearCube cube) {
        return 0.0F; // it slumps flat by its own death animation
    }
}
