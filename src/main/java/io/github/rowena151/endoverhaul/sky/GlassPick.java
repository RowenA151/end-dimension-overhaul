package io.github.rowena151.endoverhaul.sky;

import java.util.List;

/**
 * Which spyglass a player looks through when no glass is raised in a hand: Spyglass Improvements' hotkey (Z) zooms
 * from a spyglass worn in a Curios slot without raising it (and, in creative, with none at all). Pure, so it unit
 * tests: the caller describes each candidate glass, and this picks the one that counts, the same on client and server.
 * <p>
 * A glass carrying First-sight wins (it is the one that names lights), then an Amethyst Spyglass (it reaches further),
 * then the first in slot order.
 */
public final class GlassPick {
    private GlassPick() {}

    /** One candidate glass: whether it is an Amethyst Spyglass, and whether it carries First-sight. */
    public record Glass(boolean amethyst, boolean firstSight) {}

    /** The index of the glass that counts among {@code worn} (slot order), or -1 if there is none. */
    public static int pick(List<Glass> worn) {
        int best = -1, bestScore = -1;
        for (int i = 0; i < worn.size(); i++) {
            Glass g = worn.get(i);
            int score = (g.firstSight() ? 2 : 0) + (g.amethyst() ? 1 : 0);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /**
     * Where the glass the player looks through comes from. {@code raised}: a spyglass is raised in a hand (vanilla's
     * use, or the hotkey raising one from the inventory into the off hand): that one. Otherwise, while the view is
     * scoped (the hotkey's zoom), a worn glass, else in creative one from the inventory, else none (a bare zoom).
     */
    public enum Source { RAISED, WORN, INVENTORY, BARE, NONE }

    public static Source source(boolean raised, boolean scoped, boolean anyWorn, boolean creative, boolean anyCarried) {
        if (raised) return Source.RAISED;
        if (!scoped) return Source.NONE;
        if (anyWorn) return Source.WORN;
        if (creative && anyCarried) return Source.INVENTORY;
        return Source.BARE;
    }
}
