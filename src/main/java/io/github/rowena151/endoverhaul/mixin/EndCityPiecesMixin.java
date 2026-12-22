package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.city.CityPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Each End City piece remembers the one it was built onto, so the way to a tower can be followed back ({@code city/CityTops}). */
@Mixin(EndCityPieces.class)
public abstract class EndCityPiecesMixin {
    @Inject(method = "addPiece", at = @At("RETURN"))
    private static void endoverhaul$builtOn(StructureTemplateManager templates, EndCityPieces.EndCityPiece onto, BlockPos offset, String name, Rotation rotation,
            boolean overwrite, CallbackInfoReturnable<EndCityPieces.EndCityPiece> cir) {
        ((CityPiece) cir.getReturnValue()).endoverhaul$setBuiltOn((CityPiece) onto);
    }
}
