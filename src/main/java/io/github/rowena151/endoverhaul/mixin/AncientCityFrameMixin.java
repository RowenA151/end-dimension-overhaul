package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.deadlattice.CityFrames;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After an Ancient City's centre is placed, the First's small frame goes into the lower hall behind vanilla's (docs/07). */
@Mixin(PoolElementStructurePiece.class)
public abstract class AncientCityFrameMixin {
    @Shadow @Final protected StructurePoolElement element;
    @Shadow protected BlockPos position;
    @Shadow @Final protected Rotation rotation;

    @Inject(method = "place", at = @At("TAIL"))
    private void endoverhaul$firstFrame(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, BlockPos pos, boolean keepJigsaws, CallbackInfo ci) {
        if (!(element instanceof SinglePoolElement single)) return;
        ((SinglePoolElementAccessor) single).endoverhaul$template().left().ifPresent(id -> {
            if (CityFrames.isCityCentre(id)) CityFrames.place(level, box, position, rotation);
        });
    }
}
