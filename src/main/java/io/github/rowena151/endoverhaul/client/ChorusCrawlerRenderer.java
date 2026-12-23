package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/**
 * A Chorus Crawler (GeckoLib; the Stalk-twiner, 2026-12-22, scripts/models/chorus_crawler.py): a chorus-husk centipede
 * with a row of spots down each side. Full, its hind segments swell and the spots shine. A nymph is half size and pale.
 */
public class ChorusCrawlerRenderer extends GeoEntityRenderer<ChorusCrawler> implements QuickCubes<ChorusCrawler> {
    private static final ResourceLocation NYMPH = EndOverhaul.id("textures/entity/chorus_crawler_nymph.png");
    private static final ResourceLocation FULL = EndOverhaul.id("textures/entity/chorus_crawler_full.png");
    /** The hind segments' own scale bones, front to back, and how much each swells when full. */
    private static final String[] SWELL = {"swell_tail_1", "swell_tail_2", "swell_tail_3", "swell_tail_4"};
    private static final float[] SWELL_BY = {0.12F, 0.28F, 0.34F, 0.22F};

    /** Drawn size of a nymph. */
    private static final float NYMPH_SIZE = 0.55F;
    private final CrawlerGrip<ChorusCrawler> grip = new CrawlerGrip<>(CrawlerGrip.TWINER, c -> c.clinging() || c.onClimbable(), ChorusCrawler::headDown);

    public ChorusCrawlerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("chorus_crawler") {
            @Override
            public ResourceLocation getTextureResource(ChorusCrawler c) {
                return c.isBaby() ? NYMPH : c.isFull() ? FULL : super.getTextureResource(c);
            }

            @Override
            public void setCustomAnimations(ChorusCrawler c, long instanceId, AnimationState<ChorusCrawler> state) {
                super.setCustomAnimations(c, instanceId, state);
                // Set every frame: the bones are shared by every Crawler, and no animation moves them.
                for (int i = 0; i < SWELL.length; i++) {
                    float k = c.isFull() ? 1 + SWELL_BY[i] : 1;
                    getBone(SWELL[i]).ifPresent(b -> b.updateScale(k, k, 1));
                }
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        addRenderLayer(new BlockAndItemGeoLayer<>(this, (bone, c) -> bone.getName().equals("head") && !c.cut().isEmpty() ? c.cut() : null, (bone, c) -> null) {
            @Override
            protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, ChorusCrawler c, MultiBufferSource buffers, float partialTick, int light, int overlay) {
                pose.pushPose();
                pose.translate(0, 0, -0.24); // crosswise in its jaws
                pose.mulPose(Axis.ZP.rotationDegrees(90));
                pose.scale(0.6F, 0.6F, 0.6F);
                Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, c.level(), c.getId());
                pose.popPose();
            }
        });
        NamedGeoModel<ChorusCrawler> model = (NamedGeoModel<ChorusCrawler>) getGeoModel();
        model.grip((e, id) -> grip.pose(model, e, id));
        shadowRadius = 0.3F;
    }

    @Override
    protected float getShadowRadius(ChorusCrawler c) {
        return c.isBaby() ? 0.15F : 0.3F;
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack pose, ChorusCrawler c, software.bernie.geckolib.cache.object.BakedGeoModel model,
            net.minecraft.client.renderer.MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender && c.isBaby()) pose.scale(NYMPH_SIZE, NYMPH_SIZE, NYMPH_SIZE);
    }

    @Override
    protected void applyRotations(ChorusCrawler c, com.mojang.blaze3d.vertex.PoseStack pose, float age, float yaw, float partial, float scale) {
        grip.lean(c, getInstanceId(c), pose, age, yaw, partial, scale * (c.isBaby() ? NYMPH_SIZE : 1));
        super.applyRotations(c, pose, age, yaw, partial, scale);
    }

    @Override
    protected float getDeathMaxRotation(ChorusCrawler c) {
        return 0.0F; // it curls over by its own death animation
    }
}
