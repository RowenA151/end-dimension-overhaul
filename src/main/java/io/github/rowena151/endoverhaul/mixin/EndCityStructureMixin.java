package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.city.EndCities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.EndCityStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Decides a city's state once, as its pieces are laid out (structure starts, a world-gen thread). */
@Mixin(EndCityStructure.class)
public abstract class EndCityStructureMixin {
    @Inject(method = "generatePieces", at = @At("HEAD"))
    private void endoverhaul$decide(StructurePiecesBuilder builder, BlockPos start, Rotation rotation, Structure.GenerationContext context, CallbackInfo ci) {
        EndCities.LAYING_OUT.set(EndCities.stateAt(context.seed(), start.getX(), start.getZ(), EndCities.gameTime()));
        EndCities.ALTAR_UNCLAIMED.set(Boolean.TRUE);
    }

    @Inject(method = "generatePieces", at = @At("RETURN"))
    private void endoverhaul$done(StructurePiecesBuilder builder, BlockPos start, Rotation rotation, Structure.GenerationContext context, CallbackInfo ci) {
        EndCities.LAYING_OUT.remove();
        EndCities.ALTAR_UNCLAIMED.remove();
    }
}
