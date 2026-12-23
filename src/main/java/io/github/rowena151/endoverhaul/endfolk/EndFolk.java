package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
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

    /** One of a Trial's, or what came out of one. */
    static boolean ofATrial(Entity e) {
        return e.getTags().contains(TrialCoreBlockEntity.MOB_TAG) || e.getPersistentData().contains(TrialCoreBlockEntity.WAVE_KEY);
    }

    public static void register(IEventBus modBus) {
        Gestures.register(modBus);
        EndermanArts.register();
        ShulkerKin.register();
    }
}
