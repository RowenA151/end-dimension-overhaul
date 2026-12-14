package io.github.rowena151.endoverhaul.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The mod replaces the End through data-pack registries (dimension, dimension type, noise settings), which
 * vanilla marks as experimental. Without this every new world asks "Worlds using Experimental Settings are
 * not supported". The End overhaul is the point of the mod, so treat world creation as stable.
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {
    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
    private static Lifecycle endoverhaul$stableCreation(Lifecycle lifecycle) {
        return Lifecycle.stable();
    }
}
