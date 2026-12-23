package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.EndCityStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Decides a city's state once, as its pieces are laid out (structure starts, a world-gen thread), and keeps cities
 * from starting on an Eyrie or among its satellites.
 */
@Mixin(EndCityStructure.class)
public abstract class EndCityStructureMixin {
    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$offTheEyries(Structure.GenerationContext context, CallbackInfoReturnable<java.util.Optional<Structure.GenerationStub>> cir) {
        if (!(context.chunkGenerator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource)) return;
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        if (!EndCities.allowedAt(context.seed(), x, z))
            cir.setReturnValue(java.util.Optional.empty());
    }

    /** The lowest ground a city may start on: vanilla's 60 lies just over most of our land. */
    @ModifyConstant(method = "findGenerationPoint", constant = @Constant(intValue = 60))
    private int endoverhaul$lowerGround(int vanilla) {
        return Math.min(vanilla, EndOverhaulConfig.cityMinSurface());
    }

    @Inject(method = "generatePieces", at = @At("HEAD"))
    private void endoverhaul$decide(StructurePiecesBuilder builder, BlockPos start, Rotation rotation, Structure.GenerationContext context, CallbackInfo ci) {
        EndCities.LAYING_OUT.set(EndCities.stateAt(context.seed(), start.getX(), start.getZ(), EndCities.gameTime()));
    }

    /**
     * World gen builds a structure in the chunks within eight of its start and no further: a city that reaches past them is
     * cut off there, often through its ship. Such a one is laid out anew.
     */
    @WrapOperation(method = "generatePieces", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/structures/EndCityPieces;startHouseTower(Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Rotation;Ljava/util/List;Lnet/minecraft/util/RandomSource;)V"))
    private void endoverhaul$withinReach(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates, BlockPos start, Rotation rotation,
            java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces, net.minecraft.util.RandomSource random, Operation<Void> original) {
        for (int tries = EndOverhaulConfig.cityLayoutTries(); tries > 0; tries--) {
            pieces.clear();
            original.call(templates, start, rotation, pieces, random);
            if (EndCities.withinReach(new net.minecraft.world.level.ChunkPos(start), pieces)) return;
        }
    }

    @Inject(method = "generatePieces", at = @At("RETURN"))
    private void endoverhaul$done(StructurePiecesBuilder builder, BlockPos start, Rotation rotation, Structure.GenerationContext context, CallbackInfo ci) {
        // A Crystal Shelf has one Cathedral and many places for a city: where the two would meet, no city stands. Nor over a Ragwing's nest.
        var pieces = ((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces();
        if (io.github.rowena151.endoverhaul.shelf.CathedralSites.meets(context.seed(), pieces) || pieces.stream().map(p -> p.getBoundingBox()).anyMatch(
                b -> io.github.rowena151.endoverhaul.worldgen.EyrieGen.onWildNest(context.seed(), b.minX(), b.minZ(), b.maxX(), b.maxZ(), 2))) {
            builder.clear();
            EndCities.LAYING_OUT.remove();
            return;
        }
        // Before the towers break: the altar's keeps its top.
        io.github.rowena151.endoverhaul.city.CityTops.choose(((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces());
        // A Decaying City's broken towers: some tops still lean on their stumps, some lie fallen beside them (placed last).
        if (EndCities.LAYING_OUT.get() == io.github.rowena151.endoverhaul.city.CityState.DECAYING)
            io.github.rowena151.endoverhaul.city.CityLeanPiece.plan(new java.util.ArrayList<>(((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces()), context, builder::addPiece);
        // Some cities have a small dungeon under them: after the city, so its stair is cut through the finished base floor.
        var under = io.github.rowena151.endoverhaul.structure.CityUndercroft.plan(start, rotation, EndCities.LAYING_OUT.get(), context, builder::addPiece);
        if (under != null && pieces.get(0) instanceof io.github.rowena151.endoverhaul.city.CityPiece first) first.endoverhaul$setStairHead(under.head());
        // Last, clear of everything that stands, leans or lies there.
        var state = EndCities.LAYING_OUT.get();
        if (state != null) io.github.rowena151.endoverhaul.city.CityLiftPiece.plan(new java.util.ArrayList<>(((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces()), state, context, builder::addPiece);
        // Nor does one stand where any of it, its fallen tops and undercroft too, would reach onto a rift outpost.
        if (io.github.rowena151.endoverhaul.rift.RiftExtraGates.meets(context.seed(), pieces.stream().map(p -> p.getBoundingBox()).toList())) builder.clear();
        EndCities.LAYING_OUT.remove();
    }
}
