package io.github.rowena151.endoverhaul.alive.antic;

import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * One thing a creature does because of a player, for show only: nothing is gained or lost by it.
 *
 * @param clip  the clip it plays ({@code animation.<model>.<clip>}, on {@code Anims.MOOD})
 * @param cue   what the player did
 * @param range blocks from which it minds
 * @param ticks how long it takes, the clip and what comes after it
 * @param moves whether it goes on while the creature walks or leaps (it steers itself: see {@code act})
 * @param when  whether it would do it now, beyond having nothing better to do
 * @param act   what it does besides the clip, asked every tick; null: it stands and faces the player
 */
public record Antic(String clip, Cue cue, double range, int ticks, boolean moves, BiPredicate<Mob, Player> when, @Nullable Act act) {
    /** What a player does that a creature may answer. */
    public enum Cue {
        /** Comes into sight, the first time in a while. */
        SEEN,
        /** Walks right up to it. */
        NEAR,
        /** Crouches and stands up again, twice: the player's own bow. */
        BOW,
        /** Keeps looking straight at it. */
        STARED,
        /** Holds out something it likes ({@link Antic#when} says what). */
        TREAT,
        /** Jumps about beside it. */
        JUMP,
        /** Stands still beside it for a while. */
        STILL,
        /** Goes away again after having stood with it. */
        LEFT,
        /** Glides past. */
        FLYBY
    }

    /** What goes with the clip; {@code t} counts ticks from its start. */
    public interface Act {
        void tick(Mob me, Player p, int t);
    }

    public Antic(String clip, Cue cue, double range, int ticks) {
        this(clip, cue, range, ticks, false, (m, p) -> true, null);
    }

    public Antic when(BiPredicate<Mob, Player> ok) {
        return new Antic(clip, cue, range, ticks, moves, ok, act);
    }

    public Antic act(Act does) {
        return new Antic(clip, cue, range, ticks, moves, when, does);
    }

    /** As {@link #act}, for one that walks, circles or leaps meanwhile. */
    public Antic moving(Act does) {
        return new Antic(clip, cue, range, ticks, true, when, does);
    }
}
