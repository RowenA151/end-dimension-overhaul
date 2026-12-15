package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** A Shellless Shulker: the bare head, paler than a shelled one's. */
public class ShelllessRenderer extends MobRenderer<ShelllessShulker, ShelllessModel> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/shellless_shulker.png");

    public ShelllessRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ShelllessModel(ctx.bakeLayer(ShelllessModel.LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(ShelllessShulker e) {
        return TEXTURE;
    }
}
