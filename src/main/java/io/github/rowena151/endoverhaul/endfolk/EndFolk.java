package io.github.rowena151.endoverhaul.endfolk;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;

/** Listeners of this package. */
public final class EndFolk {
    private EndFolk() {}

    /** Entity tag for tests, which have no End to run in: this one is as if it were there. */
    public static final String AS_IN_END = "endoverhaul.as_in_end";

    static boolean inEnd(Entity e) {
        return e.level().dimension() == Level.END || e.getTags().contains(AS_IN_END);
    }

    public static void register(IEventBus modBus) {
        Gestures.register(modBus);
        EndermanArts.register();
        ShulkerKin.register();
    }
}
