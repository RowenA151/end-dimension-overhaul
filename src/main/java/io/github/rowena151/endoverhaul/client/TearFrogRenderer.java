package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.client.model.FrogModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** A Tear Frog: the vanilla frog's model and animations, stretched long and narrow, in dark glass of its colour. */
public class TearFrogRenderer extends MobRenderer<TearFrog, FrogModel<TearFrog>> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[TearFrog.Colour.values().length];

    static {
        for (TearFrog.Colour c : TearFrog.Colour.values()) TEXTURES[c.ordinal()] = EndOverhaul.id("textures/entity/tear_frog_" + c.id() + ".png");
    }

    public TearFrogRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new FrogModel<>(ctx.bakeLayer(ModelLayers.FROG)), 0.3F);
    }

    @Override
    protected void scale(TearFrog frog, PoseStack pose, float partialTick) {
        pose.scale(0.85F, 1.1F, 1.2F); // narrow, tall, long: wrong-proportioned
    }

    @Override
    public ResourceLocation getTextureLocation(TearFrog frog) {
        return TEXTURES[frog.colour().ordinal()];
    }
}
