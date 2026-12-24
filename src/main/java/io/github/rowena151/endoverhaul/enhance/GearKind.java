package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.neoforge.common.ItemAbilities;

/** The four kinds of gear an enhancement works on, each in its own way. Told by what an item does, so other mods' gear counts. */
public enum GearKind {
    MELEE, RANGED, SHIELD, ARMOR;

    /** Gear that shoots and isn't one of the game's own projectile weapons. */
    public static final TagKey<Item> SHOOTS = TagKey.create(Registries.ITEM, EndOverhaul.id("enhanced_as_ranged"));
    /** Gear with durability that takes no enhancement. */
    public static final TagKey<Item> NEVER = TagKey.create(Registries.ITEM, EndOverhaul.id("never_enhanced"));

    /** What {@code stack} is; null if it takes no enhancement. A trident is a blade that is thrown: melee, and its throw counts as a shot. */
    @Nullable
    public static GearKind of(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || stack.is(NEVER)) return null;
        if (stack.canPerformAction(ItemAbilities.SHIELD_BLOCK)) return SHIELD;
        Equipable worn = Equipable.get(stack);
        if (worn != null && worn.getEquipmentSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) return ARMOR;
        return stack.getItem() instanceof ProjectileWeaponItem || stack.is(SHOOTS) ? RANGED : MELEE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
