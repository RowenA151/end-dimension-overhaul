package io.github.rowena151.endoverhaul.relay;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.component.DataComponents;
import org.slf4j.Logger;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * A Relay's own storage (Rowen, 2026-12-15: "Instead of the relay being stacks its just items and its own storage"):
 * a list of item kinds, each with a count, no slots and no stack sizes. Capped by the total number of items. The
 * most recently deposited kind is last, so a Relay's right-click still takes back what went in last.
 */
public final class RelayStore {
    /** One kind: the item as a count-1 prototype (components included) and how many are stored. */
    public record Entry(ItemStack item, int count) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(Entry::item),
                Codec.INT.fieldOf("count").forGetter(Entry::count)).apply(i, Entry::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Entry::item, ByteBufCodecs.VAR_INT, Entry::count, Entry::new);
    }

    /** At most this many kinds, which keeps a store's sync packet and save small. */
    public static final int MAX_KINDS = 256;

    /**
     * The store as a list of entries. Read one entry at a time: one that no longer reads (an item from a removed mod)
     * is logged and skipped, so it can't empty the whole store.
     */
    public static final Codec<RelayStore> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<RelayStore, T>> decode(DynamicOps<T> ops, T input) {
            return ops.getStream(input).map(stream -> {
                List<Entry> out = new ArrayList<>();
                stream.forEach(el -> Entry.CODEC.parse(ops, el).resultOrPartial(err -> LOG.warn("Relay store: dropped an entry that no longer reads: {}", err))
                        .ifPresent(out::add));
                return Pair.of(new RelayStore(out), ops.empty());
            });
        }

        @Override
        public <T> DataResult<T> encode(RelayStore store, DynamicOps<T> ops, T prefix) {
            return Entry.CODEC.listOf().encode(List.copyOf(store.entries), ops, prefix);
        }
    };
    private static final Logger LOG = LogUtils.getLogger();

    /** Whether a store takes this kind at all: not a box or bundle with things inside it. */
    public static boolean accepts(ItemStack stack) {
        var box = stack.get(DataComponents.CONTAINER);
        if (box != null && box.nonEmptyStream().findAny().isPresent()) return false;
        var bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle == null || bundle.isEmpty();
    }

    private final List<Entry> entries;

    public RelayStore() {
        this(List.of());
    }

    public RelayStore(List<Entry> from) {
        entries = new ArrayList<>();
        for (Entry e : from) if (!e.item().isEmpty() && e.count() > 0) entries.add(new Entry(e.item().copyWithCount(1), e.count()));
    }

    public List<Entry> entries() {
        return List.copyOf(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Items stored, all kinds together. */
    public long total() {
        long n = 0;
        for (Entry e : entries) n += e.count();
        return n;
    }

    /**
     * Stores what {@code stack} holds, up to {@code cap} items in all: onto its kind (moved to the top), or as a new
     * kind on top. Shrinks {@code stack} by what went in; returns how many.
     */
    public int deposit(ItemStack stack, long cap) {
        if (stack.isEmpty() || !accepts(stack)) return 0;
        int at0 = indexOf(stack);
        if (at0 < 0 && entries.size() >= MAX_KINDS) return 0;
        int moved = (int) Math.max(0, Math.min(stack.getCount(), cap - total()));
        if (moved <= 0) return 0;
        int at = at0;
        int had = at < 0 ? 0 : entries.remove(at).count();
        entries.add(new Entry(stack.copyWithCount(1), had + moved));
        stack.shrink(moved);
        return moved;
    }

    /** The index of {@code stack}'s kind, or -1. */
    public int indexOf(ItemStack stack) {
        for (int i = 0; i < entries.size(); i++) if (ItemStack.isSameItemSameComponents(entries.get(i).item(), stack)) return i;
        return -1;
    }

    /** Takes up to one full stack of the kind at {@code index} (empty if there is none). */
    public ItemStack take(int index) {
        if (index < 0 || index >= entries.size()) return ItemStack.EMPTY;
        Entry e = entries.get(index);
        int n = Math.min(e.count(), e.item().getMaxStackSize());
        if (n >= e.count()) entries.remove(index);
        else entries.set(index, new Entry(e.item(), e.count() - n));
        return e.item().copyWithCount(n);
    }

    /** Takes up to a stack of the most recently deposited kind. */
    public ItemStack takeLatest() {
        return take(entries.size() - 1);
    }

    /** Puts back what a take handed out but could not be given (onto its kind, without moving it or counting the cap). */
    public void giveBack(ItemStack stack) {
        if (stack.isEmpty()) return;
        int at = indexOf(stack);
        if (at < 0) entries.add(new Entry(stack.copyWithCount(1), stack.getCount()));
        else entries.set(at, new Entry(entries.get(at).item(), entries.get(at).count() + stack.getCount()));
    }

    public void clear() {
        entries.clear();
    }
}
