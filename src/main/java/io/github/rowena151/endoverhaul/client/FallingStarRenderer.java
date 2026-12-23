package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.registry.ModSky;
import io.github.rowena151.endoverhaul.starfall.FallingStar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The body of a star of a Starfall: a small one of the Halo's Fixed Stars, tumbling as it falls. Its light is {@link StarfallView}'s. */
public class FallingStarRenderer extends EntityRenderer<FallingStar> {
    public FallingStarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(FallingStar s, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = s.landed() ? 0 : (s.tickCount + partial) * 17, size = 0.5F * (0.6F + 0.4F * s.burning(partial));
        pose.pushPose();
        pose.translate(0, s.landed() ? 0.14 : 0.25, 0); // it lies sunk in the ground
        pose.mulPose(Axis.YP.rotationDegrees(age + s.getId() * 37 % 360));
        pose.mulPose(Axis.XP.rotationDegrees(35 + age * 0.7F));
        pose.scale(size, size, size);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(ModSky.FIXED_STAR.get().defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(s, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FallingStar s) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
