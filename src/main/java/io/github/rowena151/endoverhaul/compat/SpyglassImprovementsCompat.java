package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.AmethystSpyglassItem;
import java.lang.reflect.Field;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Optional compat with Spyglass Improvements (juancarloscp52): its zoom levels only scale the field of view, which the
 * sky lights already follow, and its hotkey raises a spyglass from anywhere in the inventory. The hotkey looks only for
 * vanilla's spyglass, so a mixin points it at the one the player carries ({@link #hotkeySpyglass}), and this class puts
 * an Amethyst Spyglass back where it came from afterwards (the mod only puts back vanilla's).
 */
public final class SpyglassImprovementsCompat {
    private SpyglassImprovementsCompat() {}

    public static final String MODID = "spyglass_improvements";
    private static Field keyField;

    /**
     * The spyglass the hotkey should raise: one already in a hand, else an Amethyst Spyglass anywhere in the inventory,
     * else vanilla's. Every check in the hotkey tick asks this, so they all agree on one item.
     */
    public static Item hotkeySpyglass(@Nullable Player p) {
        // Sneaking, an Amethyst Spyglass's use cycles its filter instead of raising it; the hotkey would cycle it every tick.
        if (p == null || p.isSecondaryUseActive()) return Items.SPYGLASS;
        for (ItemStack held : new ItemStack[] {p.getOffhandItem(), p.getMainHandItem()})
            if (held.is(Items.SPYGLASS) || held.getItem() instanceof AmethystSpyglassItem) return held.getItem();
        int slot = amethystSlot(p);
        return slot >= 0 ? p.getInventory().items.get(slot).getItem() : Items.SPYGLASS;
    }

    private static int amethystSlot(Player p) {
        for (int i = 0; i < p.getInventory().items.size(); i++)
            if (p.getInventory().items.get(i).getItem() instanceof AmethystSpyglassItem) return i;
        return -1;
    }

    /** The hotbar slot the hotkey took the player from, to go back to on release; -1 if none. {@link #slotSeen}: the slot just before the mod's tick. */
    private static int ownSlot = -1, slotSeen = -1;

    private static boolean glass(ItemStack stack) {
        return stack.is(Items.SPYGLASS) || stack.getItem() instanceof AmethystSpyglassItem;
    }

    /** Just before the mod's tick (it ticks at the end of the client's, at normal priority). */
    private static void seeSlot() {
        var p = Minecraft.getInstance().player;
        slotSeen = p == null ? -1 : p.getInventory().selected;
        if (p == null) ownSlot = -1;
    }

    /**
     * Just after it: a slot that changed in between was the hotkey's doing, not the player's. Once the key is let go, back to
     * their own. The mod does this itself only when it heard the key pressed, and one held as a ride through the Lattice begins
     * or ends is down without a press.
     */
    private static void backToSlot() {
        var p = Minecraft.getInstance().player;
        KeyMapping key = key();
        if (p == null || key == null || slotSeen < 0) return;
        int now = p.getInventory().selected;
        if (now != slotSeen && key.isDown() && glass(p.getMainHandItem())) ownSlot = slotSeen;
        if (ownSlot < 0 || key.isDown() && glass(p.getMainHandItem()) || p.isUsingItem() || Minecraft.getInstance().screen != null) return;
        if (glass(p.getMainHandItem())) p.getInventory().selected = ownSlot;
        ownSlot = -1;
    }

    /** The main-inventory slot (9 and up) the hotkey took an Amethyst Spyglass from this tick, seen before its tick. */
    private static int candidate = -1;
    /** The slot an Amethyst Spyglass we saw swapped into the off hand came from, to go back to on release; -1 if none. */
    private static int swappedFrom = -1;
    private static boolean broken;

    private static final boolean LOADED = ModList.get().isLoaded(MODID);

    /** Whether Spyglass Improvements is loaded (its hotkey zooms from a worn spyglass). */
    public static boolean loaded() {
        return LOADED;
    }

    /**
     * Whether {@code p} wears a spyglass Spyglass Improvements' Curios check misses (it looks only for vanilla's): an
     * Amethyst Spyglass in a charm or belt slot. Its hotkey then zooms from it too ({@code SpyglassImprovementsCuriosMixin}).
     */
    public static boolean wearsOtherGlass(@Nullable Player p) {
        return p != null && io.github.rowena151.endoverhaul.compat.Trinkets.worn(p, s -> s.getItem() instanceof AmethystSpyglassItem).size() > 0;
    }

    public static void register() {
        if (!ModList.get().isLoaded(MODID)) return;
        try {
            Class<?> c = Class.forName("me.juancarloscp52.spyglass_improvements.client.SpyglassImprovementsClient");
            keyField = c.getField("useSpyglass");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            EndOverhaul.LOGGER.warn("Spyglass Improvements found but not its hotkey: an Amethyst Spyglass raised from the inventory may stay in the off hand", e);
            return;
        }
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> before());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ClientTickEvent.Post e) -> seeSlot());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ClientTickEvent.Post e) -> backToSlot());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> after());
    }

    @Nullable
    private static KeyMapping key() {
        if (broken) return null;
        try {
            return (KeyMapping) keyField.get(null);
        } catch (ReflectiveOperationException | ClassCastException e) {
            broken = true;
            return null;
        }
    }

    /** Before the hotkey's tick: would it now swap an Amethyst Spyglass from the main inventory into the off hand? */
    private static void before() {
        candidate = -1;
        Minecraft mc = Minecraft.getInstance();
        KeyMapping key = key();
        if (mc.player == null || key == null || !key.isDown() || swappedFrom >= 0 || mc.player.isUsingItem() || mc.player.isCreative()) return;
        if (!(hotkeySpyglass(mc.player) instanceof AmethystSpyglassItem)) return;
        int slot = amethystSlot(mc.player);
        if (slot >= 9 && !(mc.player.getOffhandItem().getItem() instanceof AmethystSpyglassItem) && !(mc.player.getMainHandItem().getItem() instanceof AmethystSpyglassItem))
            candidate = slot;
    }

    /** After it: note a swap we saw happen, and undo it once the hotkey is let go and the glass lowered. */
    private static void after() {
        Minecraft mc = Minecraft.getInstance();
        KeyMapping key = key();
        if (mc.player == null || mc.gameMode == null || key == null) {
            swappedFrom = -1;
            return;
        }
        if (candidate >= 0 && mc.player.getOffhandItem().getItem() instanceof AmethystSpyglassItem
                && !(mc.player.getInventory().items.get(candidate).getItem() instanceof AmethystSpyglassItem)) swappedFrom = candidate;
        candidate = -1;
        if (swappedFrom < 0 || mc.screen != null || key.isDown() || mc.player.isUsingItem()) return;
        if (mc.player.getOffhandItem().getItem() instanceof AmethystSpyglassItem)
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, swappedFrom, 40, ClickType.SWAP, mc.player);
        swappedFrom = -1;
    }
}
