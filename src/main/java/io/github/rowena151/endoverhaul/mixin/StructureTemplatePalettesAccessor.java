package io.github.rowena151.endoverhaul.mixin;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A template's palettes, to read an End City tower's blocks when a Decaying City lays out its leaning and fallen tops. */
@Mixin(StructureTemplate.class)
public interface StructureTemplatePalettesAccessor {
    @Accessor("palettes")
    List<StructureTemplate.Palette> endoverhaul$palettes();
}
