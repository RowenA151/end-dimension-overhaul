package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.gear.ChainCrossbowItem;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In first person a Chain Crossbow takes both hands to load and hold, as a crossbow does (vanilla asks for its own item). */
@Mixin(ItemInHandRenderer.class)
public abstract class ChainCrossbowHandsMixin {
    @WrapOperation(method = {"evaluateWhichHandsToRender", "selectionUsingItemWhileHoldingBowLike", "isChargedCrossbow"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean endoverhaul$chainCrossbowToo(ItemStack stack, Item item, Operation<Boolean> is) {
        return is.call(stack, item) || item == Items.CROSSBOW && stack.getItem() instanceof ChainCrossbowItem;
    }
}
