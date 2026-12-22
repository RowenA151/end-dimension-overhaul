package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.skylayer.EmptySkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The skin left by a Second Skin (docs/22): a player's shape in shed scale, hanging a little limp, that folds in on itself at the end. */
public class EmptySkinRenderer extends MobRenderer<EmptySkin, PlayerModel<EmptySkin>> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/empty_skin.png");

    public EmptySkinRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Limp(ctx), 0.35F);
    }

    @Override
    public void render(EmptySkin e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model.crouching = e.crouched();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(EmptySkin e, PoseStack pose, float partial) {
        float s = e.sagged(partial), fall = s * s;
        float breath = 0.012F * Mth.sin((e.tickCount + partial) * 0.09F); // the wind in it
        pose.scale(0.96F * (1 + 0.35F * fall + breath), 0.96F * (1 - 0.86F * fall), 0.96F * (1 + 0.35F * fall + breath));
    }

    @Override
    protected RenderType getRenderType(EmptySkin e, boolean visible, boolean ghost, boolean glowing) {
        return visible ? RenderType.entityTranslucent(TEXTURE) : super.getRenderType(e, false, ghost, glowing);
    }

    @Override
    protected boolean shouldShowName(EmptySkin e) {
        return Minecraft.renderNames() && e.hasCustomName() && super.shouldShowName(e);
    }

    @Override
    public ResourceLocation getTextureLocation(EmptySkin e) {
        return TEXTURE;
    }

    /** Head bowed, arms hanging: nobody is in it. */
    private static final class Limp extends PlayerModel<EmptySkin> {
        Limp(EntityRendererProvider.Context ctx) {
            super(ctx.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void setupAnim(EmptySkin e, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(e, 0, 0, age, yaw, pitch);
            float sway = Mth.sin(age * 0.07F);
            head.xRot = 0.42F + 0.04F * sway;
            head.zRot = 0.1F;
            hat.copyFrom(head);
            rightArm.zRot = 0.06F + 0.03F * sway;
            leftArm.zRot = -0.06F + 0.03F * sway;
            rightArm.xRot = -0.12F;
            leftArm.xRot = 0.08F + 0.03F * sway;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
    }
}
