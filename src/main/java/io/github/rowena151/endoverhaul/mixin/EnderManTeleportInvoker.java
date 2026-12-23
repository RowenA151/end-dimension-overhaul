package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** An Enderman's own teleport to a place: down to the ground there, with its event, sound and sparks. */
@Mixin(EnderMan.class)
public interface EnderManTeleportInvoker {
    @Invoker("teleport")
    boolean endoverhaul$teleport(double x, double y, double z);
}
