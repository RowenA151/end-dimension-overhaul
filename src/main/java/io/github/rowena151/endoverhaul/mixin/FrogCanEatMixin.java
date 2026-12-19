package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Frogs (Tear Frogs included) eat Seam Crawler hatchlings, never grown crawlers, and small Void Drifters no one keeps (ticket D). */
@Mixin(Frog.class)
public abstract class FrogCanEatMixin {
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private static void endoverhaul$crawlerHatchlings(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof SeamCrawler crawler) cir.setReturnValue(crawler.isHatchling());
        else if (entity instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter drifter) cir.setReturnValue(drifter.frogFood());
    }
}
