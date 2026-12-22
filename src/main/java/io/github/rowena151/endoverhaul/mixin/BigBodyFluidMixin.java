package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An entity looks for water and lava in every block of its hit box, every tick, on both sides: over two thousand blocks
 * for a Veilwing on the wing. A big one asks the few chunk sections it is in first, and looks no further where none holds
 * any fluid (what vanilla would have found there is nothing, and it changes nothing then).
 */
@Mixin(Entity.class)
public abstract class BigBodyFluidMixin {
    /** Below this many blocks, looking at each is as quick. */
    @Unique private static final double ENDOVERHAUL$BIG = 200;

    @Inject(method = "updateFluidHeightAndDoFluidPushing()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void endoverhaul$dry(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        AABB box = self.getBoundingBox();
        if (box.getXsize() * box.getYsize() * box.getZsize() >= ENDOVERHAUL$BIG && endoverhaul$noFluidNear(self.level(), box)) ci.cancel();
    }

    @Unique
    private static boolean endoverhaul$noFluidNear(Level level, AABB box) {
        int y0 = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(Mth.floor(box.minY))),
                y1 = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(Mth.ceil(box.maxY)));
        for (int x = SectionPos.blockToSectionCoord(Mth.floor(box.minX)); x <= SectionPos.blockToSectionCoord(Mth.ceil(box.maxX)); x++)
            for (int z = SectionPos.blockToSectionCoord(Mth.floor(box.minZ)); z <= SectionPos.blockToSectionCoord(Mth.ceil(box.maxZ)); z++) {
                ChunkAccess chunk = level.getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) return false;
                for (int y = y0; y <= y1; y++) {
                    LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(y));
                    if (!section.hasOnlyAir() && section.maybeHas(s -> !s.getFluidState().isEmpty())) return false;
                }
            }
        return true;
    }
}
