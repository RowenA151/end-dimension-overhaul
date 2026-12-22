package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla fills every open block below y -54 with lava, whatever the noise settings say (it assumes an Overworld
 * floor). The End's void-tear sea lies at y -56 now that the End reaches -64, so without this its lowest blocks would
 * be lava. Settings whose default fluid is the void tears fill with tears all the way down instead,
 * and with real water where the deep layer's Hanging Waters stand (HangingWatersSource). Pure (no level),
 * so it is as thread safe as vanilla's picker.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class TearSeaNoLavaMixin {
    @Inject(method = "createFluidPicker", at = @At("HEAD"), cancellable = true)
    private static void endoverhaul$tearsAllTheWayDown(NoiseGeneratorSettings settings, CallbackInfoReturnable<Aquifer.FluidPicker> cir) {
        if (!settings.defaultFluid().is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get())) return;
        Aquifer.FluidStatus tears = new Aquifer.FluidStatus(settings.seaLevel(), settings.defaultFluid());
        cir.setReturnValue(io.github.rowena151.endoverhaul.worldgen.HangingWatersSource.picker(tears));
    }
}
