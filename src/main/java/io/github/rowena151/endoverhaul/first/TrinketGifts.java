package io.github.rowena151.endoverhaul.first;

import java.util.ArrayList;
import java.util.List;

/**
 * The gift table for a First Trinket handed to one of the First ({@code first.trinketGifts}): entries
 * {@code id*count=weight}, count optional. Pure: no Minecraft types, so it unit tests.
 */
public final class TrinketGifts {
    private TrinketGifts() {}

    /** One possible gift: an item id, how many, and its weight. */
    public record Gift(String id, int count, int weight) {}

    /** Parses {@code id*count=weight} lines; malformed ones, and weights or counts under 1, are skipped. */
    public static List<Gift> parse(List<? extends String> raw) {
        List<Gift> out = new ArrayList<>();
        for (String line : raw) {
            int eq = line.lastIndexOf('=');
            if (eq <= 0) continue;
            String left = line.substring(0, eq).trim();
            int count = 1;
            int star = left.indexOf('*');
            try {
                int weight = Integer.parseInt(line.substring(eq + 1).trim());
                if (star >= 0) {
                    count = Integer.parseInt(left.substring(star + 1).trim());
                    left = left.substring(0, star).trim();
                }
                if (weight > 0 && count > 0 && !left.isEmpty()) out.add(new Gift(left, count, weight));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static int totalWeight(List<Gift> gifts) {
        int t = 0;
        for (Gift g : gifts) t += g.weight();
        return t;
    }

    /** The gift a roll in [0, totalWeight) lands on; null for an empty table. Rolls out of range are clamped. */
    public static Gift pick(List<Gift> gifts, int roll) {
        if (gifts.isEmpty()) return null;
        int r = Math.max(0, Math.min(roll, totalWeight(gifts) - 1));
        for (Gift g : gifts) {
            if (r < g.weight()) return g;
            r -= g.weight();
        }
        return gifts.get(gifts.size() - 1);
    }
}
