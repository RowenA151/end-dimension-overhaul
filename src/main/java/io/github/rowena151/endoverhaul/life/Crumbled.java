package io.github.rowena151.endoverhaul.life;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.registry.ModLife;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Where a chunk's moss has crumbled to bare End Stone, saved with the chunk (attachment {@code endoverhaul:crumbled}).
 * A dead fen loses a share of its moss for good to look at; without this the land that came back was thinner than the
 * land that died (2026-12-22, finding 21), because End Stone does not remember it was moss. When life returns the spots
 * here turn back to Breath Moss ({@link LifeRules#regrow}) and leave the list. World gen writes it for a fen generated
 * dead, in the chunk being decorated or, under an islet, one beside it.
 */
public final class Crumbled {
    // Never changed once made: each change puts a new one on the chunk, so a chunk saved on another thread (C2ME) is whole.
    /** Room for any build height: y is kept from this far below 0. */
    private static final int LOW = 2048;

    public static final Codec<Crumbled> CODEC = Codec.INT.listOf().xmap(Crumbled::new, c -> List.copyOf(c.spots));

    private final IntLinkedOpenHashSet spots;

    public Crumbled() {
        spots = new IntLinkedOpenHashSet();
    }

    private Crumbled(java.util.Collection<Integer> l) {
        spots = new IntLinkedOpenHashSet(l);
    }

    private static int pack(BlockPos p) {
        return p.getY() + LOW << 8 | (p.getX() & 15) << 4 | p.getZ() & 15;
    }

    /** Remembers that the moss at {@code pos} crumbled. */
    public static void add(LevelAccessor level, BlockPos pos) {
        ChunkAccess c = level.getChunk(pos);
        if (has(c, pos)) return;
        Crumbled next = new Crumbled(c.getData(ModLife.CRUMBLED.get()).spots);
        next.spots.add(pack(pos));
        c.setData(ModLife.CRUMBLED.get(), next);
        c.setUnsaved(true);
    }

    /** Whether the chunk remembers any crumbled moss. */
    public static boolean any(ChunkAccess c) {
        Crumbled d = c.getExistingDataOrNull(ModLife.CRUMBLED.get());
        return d != null && !d.spots.isEmpty();
    }

    /** Whether the moss at {@code pos} crumbled and has not come back. */
    public static boolean has(ChunkAccess c, BlockPos pos) {
        Crumbled d = c.getExistingDataOrNull(ModLife.CRUMBLED.get());
        return d != null && d.spots.contains(pack(pos));
    }

    /** The crumbled spots of one column (local x, z). */
    public static List<BlockPos> column(ChunkAccess c, int lx, int lz) {
        Crumbled d = c.getExistingDataOrNull(ModLife.CRUMBLED.get());
        if (d == null || d.spots.isEmpty()) return List.of();
        List<BlockPos> out = new java.util.ArrayList<>(2);
        int col = lx << 4 | lz;
        for (int s : d.spots) if ((s & 255) == col) out.add(new BlockPos(c.getPos().getMinBlockX() + lx, (s >> 8) - LOW, c.getPos().getMinBlockZ() + lz));
        return out;
    }

    /** Forgets a spot: it came back, or something else stands there now. */
    static void forget(ChunkAccess c, BlockPos pos) {
        if (!has(c, pos)) return;
        Crumbled next = new Crumbled(c.getData(ModLife.CRUMBLED.get()).spots);
        next.spots.remove(pack(pos));
        if (next.spots.isEmpty()) c.removeData(ModLife.CRUMBLED.get());
        else c.setData(ModLife.CRUMBLED.get(), next);
        c.setUnsaved(true);
    }
}
