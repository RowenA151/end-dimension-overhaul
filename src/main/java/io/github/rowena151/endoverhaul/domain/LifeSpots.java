package io.github.rowena151.endoverhaul.domain;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;

/**
 * Life sources apart from the dragons (change plan Dec 20: "sites that keep part of a domain alive on their own"): each
 * provider gives the life it holds at End (x, z), 0..1, and {@link Domains#life} takes the most of the dragons' sum and
 * every provider's. Wyrm Clutches register one ({@link io.github.rowena151.endoverhaul.chorus.WyrmClutches}); a cradled
 * Dragon Heart (Heart Hollow, underground track) can register its own the same way. Server thread only.
 */
public final class LifeSpots {
    private LifeSpots() {}

    /** One kind of life source: the life it holds at End (x, z) now, 0 where it holds none. */
    @FunctionalInterface
    public interface Provider {
        double life(ServerLevel level, double x, double z);
    }

    private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();

    public static void register(Provider p) {
        PROVIDERS.add(p);
    }

    /** The most life any provider holds at End (x, z), 0..1. */
    public static double life(ServerLevel level, double x, double z) {
        double best = 0;
        for (Provider p : PROVIDERS) {
            best = Math.max(best, p.life(level, x, z));
            if (best >= 1) return 1;
        }
        return Math.max(0, Math.min(1, best));
    }
}
