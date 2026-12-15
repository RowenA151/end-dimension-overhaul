package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.overcharge.Overcharge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Overcharge: an Overcharged item spends uses instead of durability. Every path of item damage ends in this
 * {@code hurtAndBreak}; wrapping {@code processDurabilityChange} means Unbreaking has already had its say and creative
 * holders (vanilla's {@code hasInfiniteMaterials} skip) never reach it, and the uses spent are the points it would lose.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackOverchargeMixin {
    @WrapOperation(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processDurabilityChange(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;I)I"))
    private int endoverhaul$overcharge(ServerLevel level, ItemStack stack, int amount, Operation<Integer> original, @Local(argsOnly = true) LivingEntity holder) {
        int points = original.call(level, stack, amount);
        if (points > 0 && Overcharge.spendUses(stack, points, holder)) return 0;
        return points;
    }
}
