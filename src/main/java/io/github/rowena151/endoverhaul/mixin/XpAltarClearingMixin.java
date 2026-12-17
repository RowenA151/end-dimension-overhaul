package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.structure.XpAltarStructure;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An XP Altar stands in a clearing: no tree generates within its reach, so none leans its canopy over the shrine. */
@Mixin(TreeFeature.class)
public abstract class XpAltarClearingMixin {
    @Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$clearing(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        // Only as the world generates: a sapling a player plants by the shrine still grows.
        if (context.level() instanceof net.minecraft.server.level.WorldGenRegion && XpAltarStructure.inClearing(context.level(), context.origin()))
            cir.setReturnValue(false);
    }
}
