package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/** The Shell Shield: vanilla's shield with a shulker's shell for a face; a banner it was given stays painted on the shell. */
public class ShellShieldRenderer extends BlockEntityWithoutLevelRenderer {
    /** The sprite is in vanilla's shield atlas, which stitches every namespace's {@code textures/entity/shield/}. */
    private static final Material SHELL = new Material(Sheets.SHIELD_SHEET, EndOverhaul.id("entity/shield/shell_shield"));
    private ShieldModel model;

    public ShellShieldRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        model = null; // baked again from the new models when next drawn
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (model == null) model = new ShieldModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.SHIELD));
        pose.pushPose();
        pose.scale(1, -1, -1);
        VertexConsumer c = SHELL.sprite().wrap(ItemRenderer.getFoilBufferDirect(buffers, model.renderType(SHELL.atlasLocation()), true, stack.hasFoil()));
        model.handle().render(pose, c, light, overlay);
        model.plate().render(pose, c, light, overlay);
        DyeColor base = stack.get(DataComponents.BASE_COLOR);
        if (base != null) model.plate().render(pose, Sheets.SHIELD_BASE.buffer(buffers, RenderType::entityNoOutline), light, overlay, base.getTextureDiffuseColor());
        for (var layer : stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers())
            model.plate().render(pose, Sheets.getShieldMaterial(layer.pattern()).buffer(buffers, RenderType::entityNoOutline), light, overlay, layer.color().getTextureDiffuseColor());
        pose.popPose();
    }
}
