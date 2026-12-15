package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/**
 * A Void Mote's final model (GeckoLib): a pale core inside two turning lattice frames, three sparks circling it and a
 * short trail. Full-bright and translucent; it fades in over its first second in view.
 */
public class VoidMoteRenderer extends GeoEntityRenderer<VoidMote> {
    /** The model is a few pixels across; drawn at the size the old sprite had. */
    private static final float SCALE = 2.4F;

    public VoidMoteRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("void_mote") {
            @Override
            public RenderType getRenderType(VoidMote mote, ResourceLocation texture) {
                return RenderType.entityTranslucentEmissive(texture);
            }
        });
        shadowRadius = 0;
    }

    @Override
    protected int getBlockLightLevel(VoidMote mote, BlockPos pos) {
        return 15;
    }

    @Override
    public Color getRenderColor(VoidMote mote, float partialTick, int packedLight) {
        return Color.ofRGBA(1.0F, 1.0F, 1.0F, mote.fade(partialTick));
    }

    @Override
    public void preRender(PoseStack pose, VoidMote mote, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, mote, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender) pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected float getDeathMaxRotation(VoidMote mote) {
        return 0.0F;
    }
}
