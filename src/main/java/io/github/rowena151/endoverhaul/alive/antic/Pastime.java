package io.github.rowena151.endoverhaul.alive.antic;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Mob;

/**
 * One thing a creature does with itself when nobody asks anything of it: it goes to a place that suits it ({@link Spot}),
 * turns to what is there, and plays a clip. For show only: nothing is gained, broken or lost by it.
 *
 * @param clip   the clip it plays ({@code animation.<model>.<clip>}, on {@code Anims.MOOD})
 * @param ticks  how long it takes, the clip and what comes after it
 * @param weight how likely it is beside the creature's others (1: as likely as most)
 * @param spot   where it does it
 * @param moves  whether the clip goes on while the creature walks or leaps (it steers itself: see {@code act})
 * @param when   whether it would do it now, beyond having nothing better to do
 * @param act    what it does besides the clip, asked every tick; null: it stands and faces its {@link Spot.Place#look}
 */
public record Pastime(String clip, int ticks, double weight, Spot spot, boolean moves, Predicate<Mob> when, @Nullable Act act) {
    /** What goes with the clip; {@code t} counts ticks from its start. */
    public interface Act {
        void tick(Mob me, Spot.Place at, int t);
    }

    public Pastime(String clip, int ticks, Spot spot) {
        this(clip, ticks, 1, spot, false, m -> true, null);
    }

    public Pastime weight(double w) {
        return new Pastime(clip, ticks, w, spot, moves, when, act);
    }

    public Pastime when(Predicate<Mob> ok) {
        return new Pastime(clip, ticks, weight, spot, moves, ok, act);
    }

    public Pastime act(Act does) {
        return new Pastime(clip, ticks, weight, spot, moves, when, does);
    }

    /** As {@link #act}, for one that walks, circles or leaps meanwhile. */
    public Pastime moving(Act does) {
        return new Pastime(clip, ticks, weight, spot, true, when, does);
    }
}
