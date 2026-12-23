package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.neoforged.fml.ModList;

/**
 * What the End mod does for another mod must never keep the game from starting (Rowen's own modpack, 2026-12-23): whatever
 * version of it is there, its support either runs or is switched off with a line in the log. So {@code neoforge.mods.toml}
 * sets no lowest version for an optional mod, and every first touch of one's classes goes through here.
 */
public final class OptionalMod {
    private OptionalMod() {}

    /** Mods whose support failed: off until the game restarts. */
    private static final Set<String> OFF = ConcurrentHashMap.newKeySet();

    /** Whether {@code mod} is there and its support still runs. */
    public static boolean on(String mod) {
        return ModList.get() != null && ModList.get().isLoaded(mod) && !OFF.contains(mod);
    }

    /** Runs {@code support} if {@code mod} is there; {@code what} says in the log what is missing if it can't. */
    public static void run(String mod, String what, Runnable support) {
        get(mod, what, () -> {
            support.run();
            return null;
        }, null);
    }

    /** What {@code support} gives, or {@code without} if {@code mod} isn't there or isn't a version we can work with. */
    public static <T> T get(String mod, String what, Supplier<T> support, T without) {
        if (!on(mod)) return without;
        try {
            return support.get();
        } catch (RuntimeException | LinkageError e) {
            if (OFF.add(mod)) EndOverhaul.LOGGER.warn("The End mod's support for {} {} is off ({}): it can't work with this version", mod, version(mod), what, e);
            return without;
        }
    }

    private static String version(String mod) {
        return ModList.get().getModContainerById(mod).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
    }
}
