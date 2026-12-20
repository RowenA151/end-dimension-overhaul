package io.github.rowena151.endoverhaul.mixin;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The pieces laid out so far, so a Decaying City can add its leaning and fallen tower tops after them. */
@Mixin(StructurePiecesBuilder.class)
public interface StructurePiecesBuilderAccessor {
    @Accessor("pieces")
    List<StructurePiece> endoverhaul$pieces();
}
