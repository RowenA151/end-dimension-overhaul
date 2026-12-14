package io.github.rowena151.endoverhaul.enchant;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Void Enchantments (docs/10): an enchantment raised one level above its maximum, straight onto a held item. The book
 * step is gone because vanilla anvils clamp above-max levels. The ceiling is always one above the enchantment's own
 * maximum, so a mod that raises a maximum raises the ceiling with it. Only enchantments in
 * {@code #endoverhaul:void_enchantable} qualify (where +1 means something: never Mending, Silk Touch, Infinity...).
 * One code path for the Void Enchantment item and the one-time altars.
 */
public final class VoidEnchanting {
    private VoidEnchanting() {}

    public static final TagKey<Enchantment> ALLOWED = TagKey.create(Registries.ENCHANTMENT, EndOverhaul.id("void_enchantable"));

    public enum Result {
        APPLIED, NOT_ALLOWED, NO_ITEM, BOOK, UNSUPPORTED, CONFLICT, ALREADY;

        public String key() {
            return "message.endoverhaul.void." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** One above the enchantment's maximum. */
    public static int ceiling(Holder<Enchantment> e) {
        return e.value().getMaxLevel() + 1;
    }

    /** What applying {@code e} to {@code target} would do, without changing it. */
    public static Result check(Holder<Enchantment> e, ItemStack target) {
        if (!e.is(ALLOWED) || ceiling(e) > 255) return Result.NOT_ALLOWED; // 255: the most an item stores
        if (target.isEmpty()) return Result.NO_ITEM;
        if (target.is(Items.BOOK) || target.is(Items.ENCHANTED_BOOK)) return Result.BOOK;
        if (!target.supportsEnchantment(e)) return Result.UNSUPPORTED;
        ItemEnchantments current = target.getEnchantments();
        if (current.getLevel(e) >= ceiling(e)) return Result.ALREADY;
        for (Holder<Enchantment> other : current.keySet())
            if (!other.equals(e) && !Enchantment.areCompatible(e, other)) return Result.CONFLICT;
        return Result.APPLIED;
    }

    /** Raises {@code e} on {@code target} to its ceiling if it may; returns what happened. */
    public static Result apply(Holder<Enchantment> e, ItemStack target) {
        Result r = check(e, target);
        if (r == Result.APPLIED) EnchantmentHelper.updateEnchantments(target, m -> m.set(e, ceiling(e)));
        return r;
    }
}
