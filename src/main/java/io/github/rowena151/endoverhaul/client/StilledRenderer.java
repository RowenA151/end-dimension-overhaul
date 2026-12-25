package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.stilled.CastOff;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/** The Stilled's model (GeckoLib, scripts/models/stilled.py). A freed one wears none of its irons once they have fallen ({@link CastOff}); the block shows only while it carries one. */
public class StilledRenderer extends GeoEntityRenderer<Stilled> implements QuickCubes<Stilled> {
    /** Size of a block in its hands: ten of the model's sixteenths, as the purpur. */
    private static final float LOAD = 0.625F;

    public StilledRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("stilled"));
        shadowRadius = 0.45F;
        new GroundFollow<Stilled>(GroundRig.STILLED).sized(e -> 1).on((NamedGeoModel<Stilled>) getGeoModel());
        addRenderLayer(new MaskGlowLayer<>(this)); // its eyes
        addRenderLayer(new GlowLayer<>(this, LookConfig.CITY_GLOW::get));
        addRenderLayer(new BlockAndItemGeoLayer<>(this, (bone, s) -> null, (bone, s) -> bone.getName().equals("load") ? s.load() : null) {
            @Override
            protected void renderBlockForBone(PoseStack pose, GeoBone bone, BlockState state, Stilled s, MultiBufferSource buffers, float partialTick, int light, int overlay) {
                pose.pushPose();
                pose.translate(0, 0, -0.05); // its middle, off the bone's own point: the purpur's place
                pose.scale(LOAD, LOAD, LOAD);
                pose.translate(-0.5, -0.5, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        });
    }

    @Override
    public void preRender(PoseStack pose, Stilled s, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Stilled on this model: each sets what it wears and holds.
        for (CastOff.Part p : CastOff.Part.values()) if (p != CastOff.Part.LOAD) hide(p.bone(), !s.wears(p));
        hide("load", !s.isCarrying() || s.load() != null); // another block than purpur is drawn by the layer
        super.preRender(pose, s, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    private void hide(String bone, boolean gone) {
        getGeoModel().getBone(bone).ifPresent(b -> b.setHidden(gone));
    }

    /** It sinks down by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Stilled s) {
        return 0.0F;
    }
}
