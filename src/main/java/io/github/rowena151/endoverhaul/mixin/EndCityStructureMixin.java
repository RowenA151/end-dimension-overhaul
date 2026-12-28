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
            java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces, net.minecraft.util.RandomSource random, Operation<Void> original,
            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) Structure.GenerationContext context) {
        if (!(context.chunkGenerator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource)) { // a pack's city somewhere else stays the game's own
            original.call(templates, start, rotation, pieces, random);
            return;
        }
        java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> next = null;
        for (int tries = EndOverhaulConfig.cityLayoutTries(); tries > 0; tries--) {
            pieces.clear();
            original.call(templates, start, rotation, pieces, random);
            // the city's own rooms go in too: one that has no place for its hall is no better than one cut off
            boolean whole = io.github.rowena151.endoverhaul.city.CityLayout.furnish(pieces, templates, context.seed(), EndCities.LAYING_OUT.get());
            if (whole && EndCities.withinReach(new net.minecraft.world.level.ChunkPos(start), pieces)) return;
            if (next == null && EndCities.withinReach(new net.minecraft.world.level.ChunkPos(start), pieces)) next = java.util.List.copyOf(pieces);
        }
        if (next != null) { // none had it all: rather one without its hall than one cut off
            pieces.clear();
            pieces.addAll(next);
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
        boolean ours = context.chunkGenerator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource;
        var state = EndCities.LAYING_OUT.get();
        // The rooms that hang on its towers and lie before its door.
        if (ours && state != null) io.github.rowena151.endoverhaul.city.CityLayout.add(new java.util.ArrayList<>(((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces()), state, context, builder::addPiece);
        // Last, clear of everything that stands, leans or lies there.
        if (state != null) io.github.rowena151.endoverhaul.city.CityLiftPiece.plan(new java.util.ArrayList<>(((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces()), state, context, builder::addPiece);
        // And the beams in its towers' shafts, over everything else that stands in them.
        if (ours && state != null) io.github.rowena151.endoverhaul.city.CityBeamPiece.plan(new java.util.ArrayList<>(((StructurePiecesBuilderAccessor) builder).endoverhaul$pieces()), state, context.seed(), builder::addPiece);
        // Nor does one stand where any of it, its yard, fallen tops and undercroft too, would reach onto a rift outpost or into a Cathedral.
        if (io.github.rowena151.endoverhaul.shelf.CathedralSites.meets(context.seed(), pieces) || io.github.rowena151.endoverhaul.rift.RiftExtraGates.meets(context.seed(), pieces.stream().map(p -> p.getBoundingBox()).toList())) builder.clear();
        EndCities.LAYING_OUT.remove();
    }
}
