package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.gear.ShellShieldItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With an axe in the main hand a Shell Shield goes up before the axe strips a log, as a shield does. */
@Mixin(AxeItem.class)
public abstract class AxeShieldMixin {
    @WrapOperation(method = "playerHasShieldUseIntent", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean endoverhaul$shellShieldToo(ItemStack stack, Item item, Operation<Boolean> is) {
        return is.call(stack, item) || item == Items.SHIELD && stack.getItem() instanceof ShellShieldItem;
    }
}
