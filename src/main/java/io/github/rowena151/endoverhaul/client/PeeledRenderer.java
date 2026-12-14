package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.EnderMan;

/**
 * Stand-in art for the Peeled: the Enderman's model, a little shorter, in a washed-out skin; now and then it slips
 * sideways for a moment (a stretch-phase glimpse) where an Enderman would teleport.
 */
public class PeeledRenderer extends EndermanRenderer {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/peeled.png");

    public PeeledRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(EnderMan e) {
        return TEXTURE;
    }

    @Override
    protected void scale(EnderMan e, PoseStack pose, float partial) {
        long h = (e.getId() * 31L + e.tickCount / 3) * 0x9E3779B97F4A7C15L;
        boolean glimpse = ((h >>> 40) & 63) == 0;
        pose.scale(0.92F, glimpse ? 1.05F : 0.92F, glimpse ? 1.4F : 0.92F);
        if (glimpse) pose.translate(0, 0, -0.2F);
    }
}
