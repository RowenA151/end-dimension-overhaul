package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.pathfinder.Node;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The dragon's flight graph, so a cluster dragon can build it around its own perch instead of (0, 0). */
@Mixin(EnderDragon.class)
public interface EnderDragonAccessor {
    @Accessor("nodes")
    Node[] endoverhaul$nodes();

    @Accessor("nodeAdjacency")
    int[] endoverhaul$nodeAdjacency();
}
