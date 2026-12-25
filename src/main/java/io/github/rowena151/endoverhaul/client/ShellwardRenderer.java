package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.Shellward;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * The Shellward (scripts/models/shellward.py): a box of the Keeper's stone on four jointed legs, a Shellless inside.
 * Its Eye glows (the glowmask); its violet seams glow from their own layer, as bright as {@link Shellward#seamGlow}
 * says: a faint slow pulse while it stands dormant, brighter awake and open, a flicker at full as it charges a Glare.
 */
public class ShellwardRenderer extends GeoEntityRenderer<Shellward> implements QuickCubes<Shellward> {
    private static final ResourceLocation SEAMS = EndOverhaul.id("textures/entity/shellward_seams.png");

    public ShellwardRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("shellward"));
        addRenderLayer(new MaskGlowLayer<>(this));
        addRenderLayer(new SeamLayer(this));
        shadowRadius = 0.5F;
        new GroundFollow<Shellward>(GroundRig.SHELLWARD).sized(e -> 1).on((NamedGeoModel<Shellward>) getGeoModel());
    }

    @Override
    protected float getDeathMaxRotation(Shellward ward) {
        return 0.0F; // it breaks by its own death animation
    }

    private static final class SeamLayer extends GeoRenderLayer<Shellward> {
        SeamLayer(GeoRenderer<Shellward> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, Shellward ward, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
                float partialTick, int light, int overlay) {
            if (ward.isInvisible()) return;
            int v = Math.round(255 * PackGlow.fade(Math.max(0, Math.min(1, ward.seamGlow(partialTick)))));
            if (v <= 0) return;
            RenderType glow = GlowTypes.added(SEAMS);
            getRenderer().reRender(model, pose, buffers, ward, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, v, v, v));
        }
    }
}
