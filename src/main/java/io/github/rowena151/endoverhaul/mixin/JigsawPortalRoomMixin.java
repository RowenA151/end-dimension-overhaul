package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.compat.BetterStrongholds;
import io.github.rowena151.endoverhaul.compat.TavernStrongholds;
import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.structure.MainStronghold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The portal room of YUNG's Better Strongholds and of Dungeons and Taverns' holds the main stronghold's Rift Gate chest too (as {@link StrongholdPortalRoomMixin}), and one chest high in the latter's library a Threshold Key (config {@code tavernLibraryKey}, off). */
@Mixin(PoolElementStructurePiece.class)
public abstract class JigsawPortalRoomMixin {
    @Inject(method = "postProcess", at = @At("TAIL"))
    private void endoverhaul$riftGateChest(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pos, CallbackInfo ci) {
        PoolElementStructurePiece self = (PoolElementStructurePiece) (Object) this;
        if (TavernStrongholds.isLibrary(self)) {
            BlockPos key = TavernStrongholds.keyChest(self);
            if (KeeperCombatConfig.tavernLibraryKey() && box.isInside(key) && level.getBlockEntity(key) instanceof RandomizableContainerBlockEntity chest)
                chest.setLootTable(TavernStrongholds.KEY_LOOT, random.nextLong());
            return;
        }
        boolean taverns = TavernStrongholds.isPortalRoom(self);
        if (!taverns && !(BetterStrongholds.loaded() && BetterStrongholds.isPortalRoom(self))) return;
        BlockPos at = (taverns ? TavernStrongholds.CHEST : BetterStrongholds.CHEST).rotate(self.getRotation()).offset(self.getPosition());
        ((StructurePieceInvoker) this).endoverhaul$createChestAt(level, box, random, at, MainStronghold.PORTAL_ROOM_LOOT,
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, self.getRotation().rotate(taverns ? Direction.WEST : Direction.EAST)));
    }
}
