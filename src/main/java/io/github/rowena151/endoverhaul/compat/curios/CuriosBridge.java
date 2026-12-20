package io.github.rowena151.endoverhaul.compat.curios;

import io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem;
import io.github.rowena151.endoverhaul.item.DraconicCompassItem;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** Curios API calls; loaded only when Curios is (see {@code Trinkets}). */
public final class CuriosBridge {
    private CuriosBridge() {}

    public static void register() {
        CuriosApi.registerCurio(ModItems.DRACONIC_COMPASS.get(), new ICurioItem() {
            @Override
            public void curioTick(SlotContext ctx, ItemStack stack) {
                DraconicCompassItem.tickWorn(stack, ctx.entity());
            }
        });
    }

    public static ItemStack backDragonwing(LivingEntity e) {
        return CuriosApi.getCuriosInventory(e)
                .flatMap(inv -> inv.findFirstCurio(s -> s.getItem() instanceof DragonwingElytraItem, "back"))
                .map(r -> r.stack()).orElse(ItemStack.EMPTY);
    }

    /** Every stack {@code e} wears in a Curios slot that {@code test} accepts, in slot order. */
    public static java.util.List<ItemStack> worn(LivingEntity e, java.util.function.Predicate<ItemStack> test) {
        return CuriosApi.getCuriosInventory(e).map(inv -> inv.findCurios(test).stream().map(r -> r.stack()).toList()).orElse(java.util.List.of());
    }

    /** Whether some mod gave {@code stack} a curio (Elytra Slot does for the elytras it flies). For game tests. */
    public static boolean isCurio(ItemStack stack) {
        return stack.getCapability(top.theillusivec4.curios.api.CuriosCapability.ITEM) != null;
    }
}
