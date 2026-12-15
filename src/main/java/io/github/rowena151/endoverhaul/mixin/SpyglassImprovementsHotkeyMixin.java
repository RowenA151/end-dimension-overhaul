package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.compat.SpyglassImprovementsCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Spyglass Improvements (optional) raises "the" spyglass with its hotkey, looking only for vanilla's Items.SPYGLASS.
 * Here its hotkey tick asks for the spyglass the player actually carries, so an Amethyst Spyglass is raised too.
 * Skipped silently when the mod is absent (@Pseudo, require 0).
 */
@Pseudo
@Mixin(targets = "me.juancarloscp52.spyglass_improvements.client.SpyglassImprovementsClient", remap = false)
public abstract class SpyglassImprovementsHotkeyMixin {
    @Redirect(method = "onClientTick", remap = false, require = 0,
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/item/Items;SPYGLASS:Lnet/minecraft/world/item/Item;", opcode = org.objectweb.asm.Opcodes.GETSTATIC, remap = false))
    private Item endoverhaul$spyglass() {
        return SpyglassImprovementsCompat.hotkeySpyglass(Minecraft.getInstance().player);
    }
}
