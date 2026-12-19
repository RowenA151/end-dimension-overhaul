package io.github.rowena151.endoverhaul.sky;

import io.github.rowena151.endoverhaul.compat.Trinkets;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.item.AmethystSpyglassItem;
import io.github.rowena151.endoverhaul.overcharge.EndEnchants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The spyglass a player looks through, wherever it is: raised in a hand (vanilla, or Spyglass Improvements' hotkey
 * swapping one from the inventory into the off hand), or worn in a Curios slot while that mod's hotkey (Z) zooms
 * without raising anything. Spyglass Improvements' zoom only forces {@code isScoping()} (client side; in single
 * player the integrated server's players see it too) and leaves the use item empty, so the glass is worked out from
 * the worn slots ({@link GlassPick}). A dedicated server cannot see that zoom: the client says so with its scan
 * ({@code SkyLore.Scan#hotkey}), and the server then takes only a glass the player really wears.
 */
public final class Spyglasses {
    private Spyglasses() {}

    /** A zoom with no glass behind it (Spyglass Improvements in creative): a plain glass, nothing on it. */
    private static final ItemStack BARE = new ItemStack(Items.SPYGLASS);

    public static boolean isGlass(ItemStack s) {
        return s.is(Items.SPYGLASS) || s.getItem() instanceof AmethystSpyglassItem;
    }

    /** Spyglasses {@code p} wears in Curios slots, in slot order (none without Curios). */
    public static List<ItemStack> worn(Player p) {
        return Trinkets.worn(p, Spyglasses::isGlass);
    }

    /** The glass {@code p} looks through, as the player's own side sees it; empty if none (the naked eye). */
    public static ItemStack zoomed(Player p) {
        return zoomed(p, false);
    }

    /**
     * The glass {@code p} looks through; empty if none. {@code hotkey}: the client says it zooms with Spyglass
     * Improvements' hotkey without raising an item (the dedicated server's only way to know).
     */
    public static ItemStack zoomed(Player p, boolean hotkey) {
        boolean raised = p.isUsingItem() && p.isScoping() && isGlass(p.getUseItem());
        boolean scoped = !p.isUsingItem() && (hotkey || p.isScoping());
        List<ItemStack> worn = raised || !scoped ? List.of() : worn(p);
        List<ItemStack> carried = new ArrayList<>();
        boolean creative = p.getAbilities().instabuild;
        if (!raised && scoped && worn.isEmpty() && creative)
            for (ItemStack s : p.getInventory().items) if (isGlass(s)) carried.add(s);
        return switch (GlassPick.source(raised, scoped, !worn.isEmpty(), creative, !carried.isEmpty())) {
            case RAISED -> p.getUseItem();
            case WORN -> best(p, worn);
            case INVENTORY -> best(p, carried);
            // A dedicated server told of a zoom it cannot check takes no glass at all: nothing to read with.
            case BARE -> hotkey && !p.isScoping() && !creative ? ItemStack.EMPTY : BARE;
            case NONE -> ItemStack.EMPTY;
        };
    }

    private static ItemStack best(Player p, List<ItemStack> glasses) {
        List<GlassPick.Glass> g = new ArrayList<>(glasses.size());
        for (ItemStack s : glasses) g.add(new GlassPick.Glass(s.getItem() instanceof AmethystSpyglassItem, firstSight(p, s)));
        int i = GlassPick.pick(g);
        return i < 0 ? ItemStack.EMPTY : glasses.get(i);
    }

    /** Whether {@code glass} carries First-sight. */
    public static boolean firstSight(Player p, ItemStack glass) {
        return !glass.isEmpty() && EndEnchants.level(p.level(), RareVoidEnchants.FIRST_SIGHT, glass) > 0;
    }

    /**
     * A worn glass counts as held for the sky's range (the lights a held glass reads stay put when it is raised), but
     * only with Spyglass Improvements, the mod whose hotkey raises it from there. The best worn glass, or empty.
     */
    public static ItemStack wornForRange(Player p) {
        if (!io.github.rowena151.endoverhaul.compat.SpyglassImprovementsCompat.loaded()) return ItemStack.EMPTY;
        return best(p, worn(p));
    }
}
