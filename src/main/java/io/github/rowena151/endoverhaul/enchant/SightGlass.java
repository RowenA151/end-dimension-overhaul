package io.github.rowena151.endoverhaul.enchant;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.sky.Spyglasses;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * First-sight, the First's gift (docs/20) and the End's only enchantment: a spyglass one of them has touched (given a First
 * Trinket). Looking through it, the sky's lights in view are named, and holding on one reads its distance and lets a Name
 * Tag name it (client side, {@code client/SkyRenderer}; the server takes the scan only from such a glass, {@code sky/SkyLore}).
 * Without it no glass and no eye names a light. There is no book of it.
 */
public final class SightGlass {
    private SightGlass() {}

    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("first_sight"));

    public static boolean on(Player p, ItemStack glass) {
        return !glass.isEmpty() && p.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(KEY)
                .map(e -> EnchantmentHelper.getItemEnchantmentLevel(e, glass) > 0).orElse(false);
    }

    /**
     * Whether {@code p} reads the sky with First-sight: looking through a spyglass (plain or Amethyst) that carries it,
     * raised in a hand or, zoomed with Spyglass Improvements' hotkey, worn in a Curios slot ({@code sky.Spyglasses}).
     */
    public static boolean reads(Player p) {
        return reads(p, false);
    }

    /** As {@link #reads(Player)}; {@code hotkey}: the client says it zooms with Spyglass Improvements' hotkey. */
    public static boolean reads(Player p, boolean hotkey) {
        return Spyglasses.firstSight(p, Spyglasses.zoomed(p, hotkey));
    }
}
