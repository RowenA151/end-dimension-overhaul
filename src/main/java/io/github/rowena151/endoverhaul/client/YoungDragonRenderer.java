package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A young dragon (docs/20): the wild dragon's model and clips, drawn small ({@code youngDragons.renderScale}) with a
 * juvenile's proportions (a bigger head, shorter wings, a shorter tail) in its own palest hide. In flight the model is
 * lowered as the Eyrie dragon's is, so its body sits on its box.
 */
public class YoungDragonRenderer extends GeoEntityRenderer<YoungDragon> {
    /** Juvenile proportions, on the wild dragon's bones. */
    private static final float HEAD = 1.4F, WINGS = 0.78F, TAIL = 0.85F;

    public YoungDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>(YoungDragon.MODEL, YoungDragon.MODEL, "young_dragon", false) {
            @Override
            protected void beforeLife(YoungDragon dragon, AnimationState<YoungDragon> state) {
                var bones = getAnimationProcessor();
                scale(bones.getBone("head"), HEAD);
                scale(bones.getBone("wing_arm_left"), WINGS);
                scale(bones.getBone("wing_arm_right"), WINGS);
                scale(bones.getBone("tail_1"), TAIL);
            }
        });
        shadowRadius = 0.0F;
    }

    private static void scale(software.bernie.geckolib.cache.object.GeoBone bone, float s) {
        if (bone == null) return;
        bone.setScaleX(s);
        bone.setScaleY(s);
        bone.setScaleZ(s);
    }

    @Override
    protected void applyRotations(YoungDragon dragon, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(dragon, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        float s = dragon.renderScale();
        pose.scale(s, s, s);
        pose.translate(0.0F, -dragon.renderDrop(partialTick), 0.0F);
    }

    @Override
    protected float getDeathMaxRotation(YoungDragon dragon) {
        return 0.0F; // its death clip lays it down
    }
}
