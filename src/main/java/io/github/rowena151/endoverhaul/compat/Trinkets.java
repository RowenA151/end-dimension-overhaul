package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.compat.accessories.AccessoriesBridge;
import io.github.rowena151.endoverhaul.compat.curios.CuriosBridge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * Optional Curios and Accessories slots. Tags put the Draconic Compass and the Amethyst Spyglass in either mod's charm
 * slot, and the Dragonwing Elytra in Curios' back slot through Elytra Slot (which flies an elytra from there). This class
 * only asks ModList; the bridges that touch either API load only when their mod does.
 */
public final class Trinkets {
    private Trinkets() {}

    public static final String CURIOS = "curios";
    public static final String ACCESSORIES = "accessories";

    /** Mod constructor: Elytra Slot's providers are read when capabilities register, before common setup. */
    public static void construct() {
        OptionalMod.run("elytraslot", "the Dragonwing in its back slot", () -> io.github.rowena151.endoverhaul.compat.curios.ElytraSlotBridge.register());
    }

    /** Common setup: worn items that should keep ticking (the Draconic Compass keeps finding its dragon). */
    public static void register() {
        OptionalMod.run(CURIOS, "a worn Draconic Compass", () -> CuriosBridge.register());
        OptionalMod.run(ACCESSORIES, "a worn Draconic Compass", () -> AccessoriesBridge.register());
    }

    private static final boolean ELYTRA_SLOT = ModList.get().isLoaded("elytraslot");

    /**
     * Every stack {@code e} wears in a Curios slot that {@code test} accepts (empty without Curios). Spyglass
     * Improvements zooms from a spyglass worn there (its hotkey, Z), so the sky asks this for the glass looked through.
     */
    public static java.util.List<ItemStack> worn(LivingEntity e, java.util.function.Predicate<ItemStack> test) {
        return OptionalMod.get(CURIOS, "finding what is worn", () -> CuriosBridge.worn(e), java.util.List.<ItemStack>of()).stream().filter(test).toList();
    }

    /** The Dragonwing Elytra {@code e} wears in a Curios back slot (only Elytra Slot flies one from there), or empty. */
    public static ItemStack backDragonwing(LivingEntity e) {
        return ELYTRA_SLOT ? OptionalMod.get(CURIOS, "a Dragonwing in the back slot", () -> CuriosBridge.backDragonwing(e), ItemStack.EMPTY) : ItemStack.EMPTY;
    }
}
