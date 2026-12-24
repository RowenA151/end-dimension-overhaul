package io.github.rowena151.endfilm.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endfilm.Acting;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What an actor holds follows its bent elbow. */
@Mixin(PlayerModel.class)
public class HandMixin {
    @Inject(method = "translateToHand", at = @At("TAIL"))
    private void endfilm$elbow(HumanoidArm side, PoseStack pose, CallbackInfo ci) {
        Acting.hand(side, pose);
    }
}
