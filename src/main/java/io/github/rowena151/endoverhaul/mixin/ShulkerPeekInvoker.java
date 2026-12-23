package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Opens a shulker's shell so far (0 shut, 100 wide open), with its sound. */
@Mixin(Shulker.class)
public interface ShulkerPeekInvoker {
    @Invoker("setRawPeekAmount")
    void endoverhaul$peek(int amount);
}
