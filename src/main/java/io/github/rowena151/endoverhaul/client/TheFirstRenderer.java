package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The First's final model (GeckoLib): the long reach of each stride, the bowed mourning, the slip out of phase. One
 * body for every role, dressed the way a villager's profession dresses a villager: each role has its own pieces on the
 * model (bones {@code role_<role>_<n>}, made by scripts/models/first_roles.py; only the wearer's are shown), its own
 * markings (a texture each) and its build: the Wellkeeper tallest, the Gatherer stooped, the Wayfinder thin, the Elder
 * long-limbed. The Wellkeeper wears a horned circlet and a vessel of First Liquid, the Mender an arm brace and eye
 * lens, the Gatherer a basket, the Wayfinder a scarf and mote lantern, the Mourner a veil and shroud, the Elder chin
 * tendrils and an outer ring of halo shards.
 */
public class TheFirstRenderer extends GeoEntityRenderer<TheFirst> implements QuickCubes<TheFirst> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[FirstRole.values().length];

    private static final String[][] ROLE_BONES = new String[FirstRole.values().length][FirstRole.MODEL_GROUPS];

    static {
        for (FirstRole r : FirstRole.values()) {
            for (int i = 0; i < FirstRole.MODEL_GROUPS; i++) ROLE_BONES[r.ordinal()][i] = r.modelBone(i);
            TEXTURES[r.ordinal()] = EndOverhaul.id("textures/entity/the_first" + (r == FirstRole.NONE ? "" : "_" + r.id()) + ".png");
        }
    }

    public TheFirstRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("the_first") {
            @Override
            public ResourceLocation getTextureResource(TheFirst first) {
                return TEXTURES[first.role().ordinal()];
            }
        });
        shadowRadius = 0.4F;
        new GroundFollow<TheFirst>(GroundRig.TALL).sized(e -> 1).on((NamedGeoModel<TheFirst>) getGeoModel());
        // What it carries (a Gatherer's block for a cairn, a Mender's chorus): held in its right hand.
        addRenderLayer(new software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer<>(this) {
            @Override
            protected net.minecraft.world.item.ItemStack getStackForBone(software.bernie.geckolib.cache.object.GeoBone bone, TheFirst first) {
                return "hand_right".equals(bone.getName()) && !first.getMainHandItem().isEmpty() ? first.getMainHandItem() : null;
            }

            @Override
            protected net.minecraft.world.item.ItemDisplayContext getTransformTypeForStack(software.bernie.geckolib.cache.object.GeoBone bone,
                    net.minecraft.world.item.ItemStack stack, TheFirst first) {
                return net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack pose, software.bernie.geckolib.cache.object.GeoBone bone, net.minecraft.world.item.ItemStack stack,
                    TheFirst first, MultiBufferSource buffers, float partialTick, int light, int overlay) {
                pose.pushPose();
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
                pose.translate(0, 0.1, -0.15);
                pose.scale(0.8F, 0.8F, 0.8F);
                super.renderStackForBone(pose, bone, stack, first, buffers, partialTick, light, overlay);
                pose.popPose();
            }
        });
    }

    /** Width and height for each role's build. */
    static float[] build(FirstRole role) {
        return switch (role) {
            case WELLKEEPER -> new float[] {1.0F, 1.12F};
            case GATHERER -> new float[] {1.04F, 0.92F};
            case WAYFINDER -> new float[] {0.86F, 1.03F};
            case ELDER -> new float[] {0.95F, 1.08F};
            default -> new float[] {1.0F, 1.0F};
        };
    }

    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack, TheFirst first, BakedGeoModel model, boolean isReRender,
            float partialTick, int packedLight, int packedOverlay) {
        float[] b = build(first.role());
        super.scaleModelForRender(widthScale * b[0], heightScale * b[1], poseStack, first, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    public void preRender(PoseStack pose, TheFirst first, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every First on this model, so each one sets whose pieces show before it draws.
        FirstRole mine = first.role();
        for (FirstRole r : FirstRole.values()) {
            if (r == FirstRole.NONE) continue;
            for (int i = 0; i < FirstRole.MODEL_GROUPS; i++) getGeoModel().getBone(ROLE_BONES[r.ordinal()][i]).ifPresent(b -> b.setHidden(r != mine));
        }
        super.preRender(pose, first, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    /** A visitor to the Overworld is tinted toward sculk (a cold teal cast over the plain First). */
    @Override
    public software.bernie.geckolib.util.Color getRenderColor(TheFirst first, float partialTick, int packedLight) {
        return first.pilgrim() ? PILGRIM_TINT : super.getRenderColor(first, partialTick, packedLight);
    }

    private static final software.bernie.geckolib.util.Color PILGRIM_TINT = software.bernie.geckolib.util.Color.ofRGB(0.62F, 0.86F, 0.90F);

    /** It falls by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(TheFirst first) {
        return 0.0F;
    }
}
