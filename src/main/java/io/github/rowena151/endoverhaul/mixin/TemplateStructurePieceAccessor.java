package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A template piece's short template name (an End City's "ship", say), for decaying a city at runtime. */
@Mixin(TemplateStructurePiece.class)
public interface TemplateStructurePieceAccessor {
    @Accessor("templateName")
    String endoverhaul$templateName();
}
