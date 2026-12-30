package io.github.rowena151.endoverhaul.first;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * The First wells a player has stood at (the End x, z of each Heart, oldest first), saved with them and kept through death.
 * A well they walk into carries them to one of these, and on a Lattice ride only these can be come out at (docs/07).
 */
public record KnownWells(List<Long> wells) {
    public static final KnownWells NONE = new KnownWells(List.of());
    public static final Codec<KnownWells> CODEC = Codec.LONG.listOf().xmap(KnownWells::new, KnownWells::wells);

    public KnownWells {
        wells = List.copyOf(wells);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    public boolean knows(int x, int z) {
        return wells.contains(key(x, z));
    }

    /** These and the well with its Heart at End (x, z). */
    public KnownWells with(int x, int z) {
        if (knows(x, z)) return this;
        List<Long> out = new ArrayList<>(wells);
        out.add(key(x, z));
        return new KnownWells(out);
    }

    /** Each well's End {x, z}. */
    public List<int[]> places() {
        List<int[]> out = new ArrayList<>(wells.size());
        for (long k : wells) out.add(new int[] {(int) (k >> 32), (int) k});
        return out;
    }

    public static KnownWells of(ServerPlayer p) {
        return p.getData(ModLattice.KNOWN_WELLS);
    }

    /** Remembers the well at (x, z) for {@code p}; true if it is new to them. */
    public static boolean learn(ServerPlayer p, int x, int z) {
        KnownWells was = of(p), now = was.with(x, z);
        if (now == was) return false;
        p.setData(ModLattice.KNOWN_WELLS, now);
        return true;
    }
}
