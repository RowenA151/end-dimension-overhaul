package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The keys of the repeatable dungeons (change plan, Dec 21). The Threshold Key ({@code endoverhaul:trial_key}, renamed
 * from the Trial Key; the id is kept so worlds, advancements and loot tables still name it) starts a keyed dungeon run,
 * and, as a member of {@link #DRAGON_PORTAL_KEYS}, is what the arrival room's dragon portal asks for: an offshoot
 * dungeon's vault gives one to each player the first time they clear a dungeon.
 */
public final class DungeonKeys {
    private DungeonKeys() {}

    /** Items that open the arrival room's locked dragon portal ({@code #endoverhaul:dragon_portal_keys}). */
    public static final TagKey<Item> DRAGON_PORTAL_KEYS = TagKey.create(Registries.ITEM, EndOverhaul.id("dragon_portal_keys"));

    /** Whether {@code stack} opens the arrival room's dragon portal. */
    public static boolean opensDragonPortal(ItemStack stack) {
        return !stack.isEmpty() && stack.is(DRAGON_PORTAL_KEYS);
    }
}
