package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.EndCities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every End City piece carries its city's state (docs/10): stamped when the city is laid out, saved with the piece,
 * so a city whose chunks generate days apart is one state throughout. Its chests become vaults; a Decaying piece's
 * markers spawn cracked-shelled or Shellless Shulkers and at best a damaged elytra. A ship's elytra hangs in an open Moth Cocoon.
 */
@Mixin(EndCityPieces.EndCityPiece.class)
public abstract class EndCityPieceMixin implements CityPiece {
    @Unique private CityState endoverhaul$state;
    @Unique private boolean endoverhaul$altar;
    @Unique private boolean endoverhaul$sound;
    @Unique private CityPiece endoverhaul$builtOn;
    @Unique private int endoverhaul$leanCut = CityPiece.NO_CUT;
    @Unique private BlockPos endoverhaul$stairHead;
    @Unique private boolean endoverhaul$yard;

    @Override
    public boolean endoverhaul$yard() {
        return endoverhaul$yard;
    }

    @Override
    public void endoverhaul$setYard() {
        endoverhaul$yard = true;
    }

    @Override
    public BlockPos endoverhaul$stairHead() {
        return endoverhaul$stairHead;
    }

    @Override
    public void endoverhaul$setStairHead(BlockPos head) {
        endoverhaul$stairHead = head;
    }

    @Override
    public int endoverhaul$leanCut() {
        return endoverhaul$leanCut;
    }

    @Override
    public void endoverhaul$setLeanCut(int y) {
        endoverhaul$leanCut = y;
    }

    @Override
    public boolean endoverhaul$holdsAltar() {
        return endoverhaul$altar;
    }

    @Override
    public void endoverhaul$setHoldsAltar() {
        endoverhaul$altar = true;
    }

    @Override
    public CityPiece endoverhaul$builtOn() {
        return endoverhaul$builtOn;
    }

    @Override
    public void endoverhaul$setBuiltOn(CityPiece onto) {
        endoverhaul$builtOn = onto;
    }

    @Override
    public boolean endoverhaul$sound() {
        return endoverhaul$sound;
    }

    @Override
    public void endoverhaul$setSound() {
        endoverhaul$sound = true;
    }

    @Override
    public CityState endoverhaul$cityState() {
        return endoverhaul$state;
    }

    @Override
    public void endoverhaul$setCityState(CityState state) {
        endoverhaul$state = state;
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Ljava/lang/String;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Rotation;Z)V", at = @At("TAIL"))
    private void endoverhaul$stamp(StructureTemplateManager templates, String name, BlockPos start, Rotation rotation, boolean overwrite, CallbackInfo ci) {
        endoverhaul$state = EndCities.LAYING_OUT.get();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void endoverhaul$load(StructureTemplateManager templates, CompoundTag tag, CallbackInfo ci) {
        endoverhaul$state = EndCities.read(tag);
        endoverhaul$altar = tag.getBoolean("endoverhaul_altar");
        endoverhaul$sound = tag.getBoolean("endoverhaul_sound");
        endoverhaul$yard = tag.getBoolean("endoverhaul_yard");
        endoverhaul$stairHead = tag.contains("endoverhaul_stair_head") ? BlockPos.of(tag.getLong("endoverhaul_stair_head")) : null;
        endoverhaul$leanCut = tag.contains("endoverhaul_lean_cut") ? tag.getInt("endoverhaul_lean_cut") : CityPiece.NO_CUT;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void endoverhaul$save(StructurePieceSerializationContext context, CompoundTag tag, CallbackInfo ci) {
        EndCities.write(tag, endoverhaul$state);
        if (endoverhaul$altar) tag.putBoolean("endoverhaul_altar", true);
        if (endoverhaul$stairHead != null) tag.putLong("endoverhaul_stair_head", endoverhaul$stairHead.asLong());
        if (endoverhaul$yard) tag.putBoolean("endoverhaul_yard", true);
        if (endoverhaul$sound) tag.putBoolean("endoverhaul_sound", true);
        if (endoverhaul$leanCut != CityPiece.NO_CUT) tag.putInt("endoverhaul_lean_cut", endoverhaul$leanCut);
    }

    @Inject(method = "handleDataMarker", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$decayingMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box, CallbackInfo ci) {
        CityState city = EndCities.CURRENT.get();
        if (city == null) return;
        if (name.startsWith("Chest")) { // No screens in the End: a city's chests are vaults
            TemplateStructurePiece piece = (TemplateStructurePiece) (Object) this;
            boolean top = EndCities.topVault(((TemplateStructurePieceAccessor) piece).endoverhaul$templateName(), pos, piece.templatePosition(), piece.placeSettings());
            EndCities.vault(level, pos.below(), city, box, top);
            EndCities.roomAltar(level, pos.below(), box, city); // Overcharge's point of interest (T16)
            ci.cancel();
            return;
        }
        // A tower top that leans or fell takes its markers with it (CityLeanPiece places them where they landed).
        if (city == CityState.DECAYING && level instanceof net.minecraft.world.level.WorldGenLevel w
                && io.github.rowena151.endoverhaul.city.CityLeanPiece.above(w.getSeed(), endoverhaul$leanCut, pos.getX(), pos.getY(), pos.getZ())) {
            ci.cancel();
            return;
        }
        if (city == CityState.DOMAIN && name.startsWith("Elytra")) {
            EndCities.wings(pos, level, box, ((TemplateStructurePiece) (Object) this).placeSettings(), false);
            ci.cancel();
            return;
        }
        if (city == CityState.DECAYING && EndCities.decayingMarker(name, pos, level, random, box, ((TemplateStructurePiece) (Object) this).placeSettings())) ci.cancel();
    }
}
