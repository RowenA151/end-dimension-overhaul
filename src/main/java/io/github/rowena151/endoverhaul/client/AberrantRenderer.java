package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.EnderMan;

/** An Aberrant Enderman: an Enderman in every way but its skin, seamed with the First's teal, so others can tell the story. */
public class AberrantRenderer extends EndermanRenderer {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/aberrant_enderman.png");

    public AberrantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        // Its own body language (T13a); the layers ask for the model each frame, so they draw over this one.
        this.model = new AberrantModel(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.ENDERMAN));
    }

    @Override
    public ResourceLocation getTextureLocation(EnderMan e) {
        return TEXTURE;
    }
}
