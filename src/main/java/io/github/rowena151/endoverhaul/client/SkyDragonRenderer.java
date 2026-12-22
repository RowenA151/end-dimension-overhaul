package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A sky dragon (docs/22): the wild dragon's model and clips at {@code skyLife.dragonScale}, in its own storm-dark hide.
 * It rolls into its turns and tips with its climb, and its eyes, heart plates and wing fingers glow as the other dragons' do.
 */
public class SkyDragonRenderer extends GeoEntityRenderer<SkyDragon> {
    public SkyDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>(SkyDragon.MODEL, SkyDragon.MODEL, "sky_dragon", false));
        shadowRadius = 0.0F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.DRAGON_GLOW::get, true));
        addRenderLayer(new CatchLayer(this));
    }

    @Override
    protected void applyRotations(SkyDragon dragon, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(dragon, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        float mid = dragon.getBbHeight() * 0.5F;
        pose.translate(0, mid, 0); // it turns about its body, not its feet
        pose.mulPose(Axis.ZP.rotationDegrees(dragon.renderRoll(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(dragon.renderClimb(partialTick)));
        pose.translate(0, -mid, 0);
        float s = dragon.renderScale();
        pose.scale(s, s, s);
        pose.translate(0.0F, -dragon.renderDrop(partialTick), 0.0F);
    }

    @Override
    protected float getDeathMaxRotation(SkyDragon dragon) {
        return 0.0F; // its death clip lays it down
    }
}
