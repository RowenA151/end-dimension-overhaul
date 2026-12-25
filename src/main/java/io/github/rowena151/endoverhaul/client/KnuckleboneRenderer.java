package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import java.util.Locale;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Knucklebone's model (GeckoLib, scripts/models/knucklebone.py), in the one of its three houses it wears. */
public class KnuckleboneRenderer extends GeoEntityRenderer<Knucklebone> implements QuickCubes<Knucklebone> {
    public KnuckleboneRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, Knucklebone.MODEL);
    }

    /** The Eggshell Knucklebone: the same bones, an egg in the place of the knuckle. */
    public static KnuckleboneRenderer eggshell(EntityRendererProvider.Context ctx) {
        return new KnuckleboneRenderer(ctx, "eggshell_knucklebone");
    }

    private KnuckleboneRenderer(EntityRendererProvider.Context ctx, String model) {
        super(ctx, new NamedGeoModel<>(Knucklebone.MODEL, model, model, false));
        shadowRadius = 0.45F;
        addRenderLayer(new MaskGlowLayer<>(this)); // its eyes
        new GroundFollow<Knucklebone>(GroundRig.KNUCKLEBONE).on((NamedGeoModel<Knucklebone>) getGeoModel());
    }

    @Override
    public void preRender(PoseStack pose, Knucklebone k, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Knucklebone on this model: each shows its own house.
        for (Knucklebone.House h : Knucklebone.House.values())
            getGeoModel().getBone("shell_" + h.name().toLowerCase(Locale.ROOT)).ifPresent(b -> b.setHidden(h != k.house()));
        super.preRender(pose, k, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender) BabyLook.scale(pose, k);
    }

    @Override
    protected float getShadowRadius(Knucklebone k) {
        return 0.45F * BabyLook.size(k);
    }

    /** It goes down by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Knucklebone k) {
        return 0.0F;
    }
}
