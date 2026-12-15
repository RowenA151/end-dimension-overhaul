package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Slime;

/** A Tear Cube: the slime's model (translucent shell round a solid core), in dark violet tears round a black core. */
public class TearCubeRenderer extends SlimeRenderer {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/tear_cube.png");

    public TearCubeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(Slime cube) {
        return TEXTURE;
    }
}
