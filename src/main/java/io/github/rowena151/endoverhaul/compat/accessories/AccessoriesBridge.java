package io.github.rowena151.endoverhaul.compat.accessories;

import io.github.rowena151.endoverhaul.item.DraconicCompassItem;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.world.item.ItemStack;

/** Accessories API calls; loaded only when Accessories is (see {@code Trinkets}). */
public final class AccessoriesBridge {
    private AccessoriesBridge() {}

    public static void register() {
        AccessoriesAPI.registerAccessory(ModItems.DRACONIC_COMPASS.get(), new Accessory() {
            @Override
            public void tick(ItemStack stack, SlotReference ref) {
                DraconicCompassItem.tickWorn(stack, ref.entity());
            }
        });
    }
}
