package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The main stronghold's portal room keeps a loose Rift Gate pair in a chest (docs/03): the Eyrie route's way home. */
@Mixin(StrongholdPieces.PortalRoom.class)
public abstract class StrongholdPortalRoomMixin {
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/stronghold_portal_room"));

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void endoverhaul$riftGateChest(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pos, CallbackInfo ci) {
        ((StructurePieceInvoker) this).endoverhaul$createChest(level, box, random, 8, 1, 12, LOOT);
    }
}
