package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.registry.ModEnhance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

/** A material a creature has charged: the same item, glinting, and good for one enhancement. It isn't set down or strewn by mistake; a recipe takes it for what it was. */
public final class Charged {
    private Charged() {}

    public static boolean is(ItemStack stack) {
        return stack.has(ModEnhance.CHARGED.get());
    }

    public static ItemStack of(Enhancement e) {
        return charge(new ItemStack(e.material()));
    }

    /** One of {@code material}, charged. */
    public static ItemStack charge(ItemStack material) {
        ItemStack out = material.copyWithCount(1);
        out.set(ModEnhance.CHARGED.get(), Unit.INSTANCE);
        out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        out.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.charged", material.getItem().getName(material)));
        return out;
    }
}
