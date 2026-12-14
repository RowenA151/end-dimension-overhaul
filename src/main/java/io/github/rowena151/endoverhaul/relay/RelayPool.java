package io.github.rowena151.endoverhaul.relay;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * A Relay pool as a stack of slots: one in, one out, the most recent deposit on top. Works on any container (the
 * player's ender chest for a personal pool, a domain's communal store) up to {@code cap} slots.
 */
public final class RelayPool {
    private RelayPool() {}

    /** The highest occupied slot below {@code cap}, or -1. */
    public static int top(Container c, int cap) {
        for (int i = Math.min(cap, c.getContainerSize()) - 1; i >= 0; i--) if (!c.getItem(i).isEmpty()) return i;
        return -1;
    }

    /** Occupied slots below {@code cap}. */
    public static int used(Container c, int cap) {
        int n = 0;
        for (int i = 0; i < Math.min(cap, c.getContainerSize()); i++) if (!c.getItem(i).isEmpty()) n++;
        return n;
    }

    /**
     * Puts {@code stack} on top: onto the top stack if it is the same item, then into the slot above it, then into any
     * gap. Shrinks {@code stack} by what went in and returns how many went in.
     */
    public static int deposit(Container c, ItemStack stack, int cap) {
        int size = Math.min(cap, c.getContainerSize()), before = stack.getCount();
        int t = top(c, size);
        if (t >= 0) {
            ItemStack on = c.getItem(t);
            if (ItemStack.isSameItemSameComponents(on, stack)) {
                int room = Math.min(on.getMaxStackSize(), c.getMaxStackSize(on)) - on.getCount();
                int moved = Math.max(0, Math.min(room, stack.getCount()));
                on.grow(moved);
                stack.shrink(moved);
            }
        }
        if (!stack.isEmpty()) {
            int slot = t + 1 < size && c.getItem(t + 1).isEmpty() ? t + 1 : -1;
            for (int i = 0; slot < 0 && i < size; i++) if (c.getItem(i).isEmpty()) slot = i;
            if (slot >= 0) c.setItem(slot, stack.split(Math.min(stack.getCount(), c.getMaxStackSize(stack))));
        }
        int moved = before - stack.getCount();
        if (moved > 0) c.setChanged();
        return moved;
    }

    /** Removes and returns the top stack (empty if the pool is). */
    public static ItemStack take(Container c, int cap) {
        int t = top(c, cap);
        if (t < 0) return ItemStack.EMPTY;
        ItemStack s = c.removeItemNoUpdate(t);
        c.setChanged();
        return s;
    }
}
