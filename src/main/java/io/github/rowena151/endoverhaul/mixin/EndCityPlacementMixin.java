package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.EndCities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * End City pieces in two states (docs/10): the state stamped on the piece when its city was laid out. A decaying piece
 * is placed with crumbling added (on a copy of the settings, never the shared ones), or left out entirely.
 */
@Mixin(TemplateStructurePiece.class)
public abstract class EndCityPlacementMixin {
    @Shadow @Final protected String templateName;

    @Inject(method = "postProcess", at = @At("HEAD"))
    private void endoverhaul$cityState(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pos, CallbackInfo ci) {
        EndCities.CURRENT.set((Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece piece ? EndCities.placing(piece, level, pos) : null);
        EndCities.BASE_Y.set(pos.getY()); // the start's lowest block: a city's age is measured up from its base
    }

    @Inject(method = "postProcess", at = @At("RETURN"))
    private void endoverhaul$clear(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pos, CallbackInfo ci) {
        EndCities.CURRENT.remove();
        EndCities.BASE_Y.remove();
    }

    @WrapOperation(method = "postProcess", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;placeInWorld(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Lnet/minecraft/util/RandomSource;I)Z"))
    private boolean endoverhaul$decay(StructureTemplate template, ServerLevelAccessor level, BlockPos at, BlockPos pivot,
            StructurePlaceSettings settings, RandomSource random, int flags, Operation<Boolean> original) {
        CityState city = EndCities.CURRENT.get();
        if (city == null || !(level instanceof WorldGenLevel w)) return original.call(template, level, at, pivot, settings, random, flags);
        boolean placed;
        if (city == CityState.DECAYING) {
            boolean sound = (Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece up && up.endoverhaul$sound();
            if (!sound && EndCities.dropsPiece(templateName, w.getSeed(), at)) return false;
            int cut = (Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece piece ? piece.endoverhaul$leanCut() : io.github.rowena151.endoverhaul.city.CityPiece.NO_CUT;
            placed = original.call(template, level, at, pivot, EndCities.decaying(settings, templateName, w.getSeed(),
                    EndCities.BASE_Y.get() != null ? EndCities.BASE_Y.get() : io.github.rowena151.endoverhaul.city.CityRuin.NO_BASE, cut, sound), random, flags);
        } else placed = original.call(template, level, at, pivot, EndCities.intact(settings, w.getSeed()), random, flags);
        if (placed && (Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece piece && piece.endoverhaul$holdsAltar()) io.github.rowena151.endoverhaul.city.CityTops.place(w, templateName, at, settings, city);
        // a broken tower keeps no ladder; the way to the altar always does
        if (placed && (Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece on && (city == CityState.DOMAIN || on.endoverhaul$sound()))
            io.github.rowena151.endoverhaul.city.CityClimb.place(w, template, templateName, at, settings, city);
        if (placed) EndCities.brewers(w, template, at, settings, city);
        if (placed) io.github.rowena151.endoverhaul.city.CityRooms.place(w, templateName, template, at, settings, city,
                (Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece room ? room.endoverhaul$stairHead() : null);
        if (placed) io.github.rowena151.endoverhaul.city.CityFolk.place(w, templateName, template, at, pivot, settings, city,
                (Object) this instanceof io.github.rowena151.endoverhaul.city.CityPiece first && first.endoverhaul$yard());
        return placed;
    }
}
