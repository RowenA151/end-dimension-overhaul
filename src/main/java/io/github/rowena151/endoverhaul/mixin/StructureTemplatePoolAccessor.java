package io.github.rowena151.endoverhaul.mixin;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the Ender Relay plot join the village houses pools at server start. */
@Mixin(StructureTemplatePool.class)
public interface StructureTemplatePoolAccessor {
    @Accessor("templates")
    ObjectArrayList<StructurePoolElement> endoverhaul$templates();

    @Accessor("rawTemplates")
    List<Pair<StructurePoolElement, Integer>> endoverhaul$rawTemplates();

    @Mutable
    @Accessor("rawTemplates")
    void endoverhaul$setRawTemplates(List<Pair<StructurePoolElement, Integer>> raw);
}
