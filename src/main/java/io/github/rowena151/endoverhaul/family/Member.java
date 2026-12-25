package io.github.rowena151.endoverhaul.family;

import net.minecraft.world.entity.Mob;

/** A creature that has young ones though it is no vanilla animal ({@link Family}). */
public interface Member {
    Family family();

    /** Whether it can take food and court just now (not dug in, shut in its house or on somebody's back). */
    default boolean courts() {
        return true;
    }

    /** Why it can't just now: a line of {@code message.endoverhaul.family.*}. */
    default String unwilling() {
        return "busy";
    }

    /** Offered food it does not take, it shows so in its own way. */
    default void declines() {}

    /** Whether a young one keeps after a grown one by itself; not one that swims in a school anyway. */
    default boolean follows() {
        return true;
    }

    /** It has just been fed by a hand and is somebody's from now on ({@code first}: it was wild until then). */
    default void fed(boolean first) {}

    /** It has just been born to {@code one} and {@code other}, beside the first, and is not in the world yet. */
    default void born(Mob one, Mob other) {}
}
