package io.github.rowena151.endoverhaul.relay;

import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * A Relay pool as a stack: one in, one out, the most recent deposit on top. Works on any container (the player's
 * ender chest for a personal pool, a domain's communal store) up to {@code cap} slots. The deposit order is kept
 * in {@code order} (slot indices, most recent last), so a hand-arranged ender chest still gives back what went in last.
 */
public final class RelayPool {
    private RelayPool() {}

    /** Most order entries kept; older ones fall back to "highest slot". */
    private static final int ORDER_LIMIT = 64;

    /** The highest occupied slot below {@code cap}, or -1. */
    public static int top(Container c, int cap) {
        for (int i = Math.min(cap, c.getContainerSize()) - 1; i >= 0; i--) if (!c.getItem(i).isEmpty()) return i;
        return -1;
    }

    /** The slot of the most recent deposit still there; else the highest occupied slot; -1 if empty. Prunes stale entries. */
    public static int latest(Container c, int cap, List<Integer> order) {
        int size = Math.min(cap, c.getContainerSize());
        while (!order.isEmpty()) {
            int s = order.get(order.size() - 1);
            if (s >= 0 && s < size && !c.getItem(s).isEmpty()) return s;
            order.remove(order.size() - 1);
        }
        return top(c, cap);
    }

    /** Occupied slots below {@code cap}. */
    public static int used(Container c, int cap) {
        int n = 0;
        for (int i = 0; i < Math.min(cap, c.getContainerSize()); i++) if (!c.getItem(i).isEmpty()) n++;
        return n;
    }

    /**
     * Puts {@code stack} on top: onto the latest stack if it is the same item, then into the slot above it, then into
     * any gap. Shrinks {@code stack} by what went in, records the order, and returns how many went in.
     */
    public static int deposit(Container c, ItemStack stack, int cap, List<Integer> order) {
        return deposit(c, stack, cap, order, cap);
    }

    /**
     * As {@link #deposit(Container, ItemStack, int, List)}, but a new slot is only started while fewer than
     * {@code maxUsed} slots are occupied (topping up the latest stack is always allowed).
     */
    public static int deposit(Container c, ItemStack stack, int cap, List<Integer> order, int maxUsed) {
        int size = Math.min(cap, c.getContainerSize()), before = stack.getCount();
        int t = latest(c, size, order), last = -1;
        if (t >= 0) {
            ItemStack on = c.getItem(t);
            if (ItemStack.isSameItemSameComponents(on, stack)) {
                int room = Math.min(on.getMaxStackSize(), c.getMaxStackSize(on)) - on.getCount();
                int moved = Math.max(0, Math.min(room, stack.getCount()));
                on.grow(moved);
                stack.shrink(moved);
                if (moved > 0) last = t;
            }
        }
        if (!stack.isEmpty() && used(c, size) < maxUsed) {
            int slot = t + 1 < size && c.getItem(t + 1).isEmpty() ? t + 1 : -1;
            for (int i = 0; slot < 0 && i < size; i++) if (c.getItem(i).isEmpty()) slot = i;
            if (slot >= 0) {
                c.setItem(slot, stack.split(Math.min(stack.getCount(), c.getMaxStackSize(stack))));
                last = slot;
            }
        }
        int moved = before - stack.getCount();
        if (moved > 0) {
            final int l = last;
            order.removeIf(s -> s == l);
            order.add(l);
            while (order.size() > ORDER_LIMIT) order.remove(0);
            c.setChanged();
        }
        return moved;
    }

    /** Drops an emptied slot from the order, so something later put there by hand is not taken for a deposit. */
    public static void forget(List<Integer> order, int slot) {
        order.removeIf(s -> s == slot);
    }

    /** Removes and returns the latest stack (empty if the pool is). */
    public static ItemStack take(Container c, int cap, List<Integer> order) {
        int t = latest(c, cap, order);
        if (t < 0) return ItemStack.EMPTY;
        ItemStack s = c.removeItemNoUpdate(t);
        forget(order, t);
        c.setChanged();
        return s;
    }
}
