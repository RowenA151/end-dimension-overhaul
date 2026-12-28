package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.pathfinder.Node;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The dragon's flight graph, so a cluster dragon can build it around its own perch instead of (0, 0), and its parts, so it can add its legs to them. */
@Mixin(EnderDragon.class)
public interface EnderDragonAccessor {
    @Accessor("nodes")
    Node[] endoverhaul$nodes();

    @Mutable
    @Accessor("subEntities")
    void endoverhaul$setSubEntities(EnderDragonPart[] parts);

    /** What it has been hurt for since it last sat down: past a quarter of its health vanilla makes it take off. */
    @Accessor("sittingDamageReceived")
    void endoverhaul$setSittingDamage(float damage);

    @Accessor("nodeAdjacency")
    int[] endoverhaul$nodeAdjacency();
}
