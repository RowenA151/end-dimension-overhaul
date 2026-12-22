package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gear.ChainedArrow;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** The Chained Arrow, its chain streaming behind it in flight and hanging down once it has landed. */
public class ChainedArrowRenderer extends ArrowRenderer<ChainedArrow> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/projectiles/chained_arrow.png");

    public ChainedArrowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ChainedArrow arrow, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(arrow, yaw, partial, pose, buffers, light);
        Vec3 back = Vec3.directionFromRotation(-arrow.getViewXRot(partial), -arrow.getViewYRot(partial)).scale(-1);
        Vec3 tail = back.scale(0.35);
        double still = arrow.getDeltaMovement().length();
        Vec3 end = arrow.landed() || still < 0.1 ? tail.add(0, -0.7, 0)
                : tail.add(back.scale(1.1)).add(0, -0.25 + 0.12 * Math.sin((arrow.tickCount + partial) * 1.7), 0);
        Vec3 mid = tail.add(end).scale(0.5).add(0, arrow.landed() ? 0 : -0.08, 0);
        ChainShotRenderer.links(pose.last(), buffers, List.of(tail, mid, end), GearChainRenderer.THICK, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ChainedArrow arrow) {
        return TEXTURE;
    }
}
