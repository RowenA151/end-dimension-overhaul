package io.github.rowena151.endoverhaul.combat;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;

/**
 * One way a creature strikes: its numbers, its clips and its sounds. The strike clip starts {@code lead} ticks before the
 * blow lands, and from then on the creature no longer turns: that is the moment to step aside.
 *
 * @param windupClip held while it warns (null: none); it must last at least as long as the wind-up
 * @param lead       ticks from the start of the strike clip to the blow in it
 * @param then       the attack that follows at once if this one lands (its place in the goal's list), or -1
 * @param followUp   only ever comes after another, never first
 * @param line       lands along a line only, and shows its wind-up ({@link SwingGoal#mark}): for blows that reach further than its body suggests
 */
public record Swing(Supplier<Blow> blow, @Nullable String windupClip, String strikeClip, @Nullable String missClip, int lead,
                    @Nullable Supplier<SoundEvent> windupSound, @Nullable Supplier<SoundEvent> strikeSound, int then, boolean followUp, boolean line) {
    /** A plain attack: wind-up, strike, and a stumble on a miss. */
    public static Swing of(Supplier<Blow> blow, String windupClip, String strikeClip, String missClip, int lead,
                           Supplier<SoundEvent> windupSound, Supplier<SoundEvent> strikeSound) {
        return new Swing(blow, windupClip, strikeClip, missClip, lead, windupSound, strikeSound, -1, false, false);
    }

    /** This one, leading into attack {@code next} when it lands. */
    public Swing then(int next) {
        return new Swing(blow, windupClip, strikeClip, missClip, lead, windupSound, strikeSound, next, followUp, line);
    }

    /** This one, only as another's follow-up. */
    public Swing asFollowUp() {
        return new Swing(blow, windupClip, strikeClip, missClip, lead, windupSound, strikeSound, then, true, line);
    }

    /** This one, landing along a line and showing its wind-up. */
    public Swing marked() {
        return new Swing(blow, windupClip, strikeClip, missClip, lead, windupSound, strikeSound, then, followUp, true);
    }
}
