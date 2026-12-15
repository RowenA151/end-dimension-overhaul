package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The First's final model (GeckoLib): the long reach of each stride, the bowed mourning, the slip out of phase. One
 * model for every role; the role shows in its markings (a texture each) and its build: the Wellkeeper tallest, the
 * Gatherer stooped, the Wayfinder thin, the Elder long-limbed.
 */
public class TheFirstRenderer extends GeoEntityRenderer<TheFirst> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[FirstRole.values().length];

    static {
        for (FirstRole r : FirstRole.values())
            TEXTURES[r.ordinal()] = EndOverhaul.id("textures/entity/the_first" + (r == FirstRole.NONE ? "" : "_" + r.id()) + ".png");
    }

    public TheFirstRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("the_first") {
            @Override
            public ResourceLocation getTextureResource(TheFirst first) {
                return TEXTURES[first.role().ordinal()];
            }
        });
        shadowRadius = 0.4F;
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

    /** It falls by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(TheFirst first) {
        return 0.0F;
    }
}
