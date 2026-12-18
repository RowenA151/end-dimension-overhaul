package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The vanilla Elytra also mends in an anvil with anything in {@code endoverhaul:elytra_repair} (Wing Membrane, Wyrm
 * Scale), besides Phantom Membrane. The Dragonwing Elytra overrides the method and keeps its own rule.
 */
@Mixin(ElytraItem.class)
public abstract class ElytraRepairMixin {
    @Unique
    private static final TagKey<Item> ENDOVERHAUL$ELYTRA_REPAIR =
            TagKey.create(Registries.ITEM, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("endoverhaul", "elytra_repair"));

    @Inject(method = "isValidRepairItem", at = @At("RETURN"), cancellable = true)
    private void endoverhaul$endRepair(ItemStack toRepair, ItemStack repair, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && repair.is(ENDOVERHAUL$ELYTRA_REPAIR)) cir.setReturnValue(true);
    }
}
