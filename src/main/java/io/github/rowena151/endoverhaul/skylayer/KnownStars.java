package io.github.rowena151.endoverhaul.skylayer;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Fixed Stars a player has touched (End x, z of each, oldest first), saved with them and kept through death. A
 * touched star shows in the Lattice however far off it is, and can be come out at even while the sky is shut; it never
 * sends anyone anywhere by itself (Rowen, 2026-12-22: it "FORCES you to go to them", so it no longer sets a travel target).
 */
public record KnownStars(List<Long> stars) {
    public static final KnownStars NONE = new KnownStars(List.of());
    public static final Codec<KnownStars> CODEC = Codec.LONG.listOf().xmap(KnownStars::new, KnownStars::stars);

    public KnownStars {
        stars = List.copyOf(stars);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    public boolean knows(int x, int z) {
        return stars.contains(key(x, z));
    }

    /** These and the star at End (x, z). */
    public KnownStars with(int x, int z) {
        if (knows(x, z)) return this;
        List<Long> out = new ArrayList<>(stars);
        out.add(key(x, z));
        return new KnownStars(out);
    }

    /** Each star's End {x, z}. */
    public List<int[]> places() {
        List<int[]> out = new ArrayList<>(stars.size());
        for (long k : stars) out.add(new int[] {(int) (k >> 32), (int) k});
        return out;
    }

    public static KnownStars of(ServerPlayer p) {
        return p.getData(ModLattice.KNOWN_STARS);
    }

    /** The Halo whose Fixed Star a trip bound for End (x, z) is bound for (that column is its landing), or null. */
    @org.jetbrains.annotations.Nullable
    public static SkyLayout.Halo landingOf(MinecraftServer server, int x, int z) {
        var h = SkyLayout.haloAt(EndLattice.get(server), SkyConfig.layout(), x, z, 0);
        if (h == null) return null;
        int[] l = SkyLayout.haloLanding(h);
        return l[0] == x && l[2] == z ? h : null;
    }

    /** Where a trip to the star at End (x, z) comes out: the Halo's ring landing if it is a generated star, else beside it. */
    public static int[] landing(MinecraftServer server, int x, int z) {
        var h = SkyLayout.haloAt(EndLattice.get(server), SkyConfig.layout(), x, z, 0);
        if (h != null && h.x() == x && h.z() == z) {
            int[] l = SkyLayout.haloLanding(h);
            return new int[] {l[0], l[2]};
        }
        return new int[] {x + 2, z};
    }
}
