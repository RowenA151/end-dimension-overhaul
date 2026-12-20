package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import java.util.List;

/**
 * The Wellkeeper's daily ask (w6 audit, ticket B; docs/07): each well asks for one of the End's everyday drops a day,
 * picked from {@code firstAsks.table} ({@code id*count=weight}, parsed as {@link TrinketGifts} parses its table). Pure:
 * no Minecraft types, so it unit tests. The ask is the same for everyone, comes from the seed, the Heart's column and
 * the day, and changes at a seeded hour for each well, so neighbouring wells never all turn over at once.
 */
public final class WellAsks {
    private WellAsks() {}

    /** What a well asks today: an item id and how many. */
    public record Ask(String id, int count) {}

    /** How an ask is scaled by the well's age: an old well asks more and rolls its reward more times; a border well asks less. */
    public record Ages(double oldCountFactor, int oldRewardRolls, double borderCountFactor) {}

    private static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return h;
    }

    private static long hash(long seed, int x, int z, long salt) {
        return mix(seed ^ mix(x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L));
    }

    /** The seeded hour (in [0, day)) at which the well at (x, z) turns its ask over. */
    public static long offset(long seed, int x, int z, long day) {
        return day <= 0 ? 0 : Math.floorMod(hash(seed, x, z, 0x5A17L), day);
    }

    /** Which of the well's ask-days {@code now} (game ticks) falls in. A clock set back gives an earlier day. */
    public static long dayIndex(long seed, int x, int z, long now, long day) {
        if (day <= 0) return 0;
        return Math.floorDiv(now + offset(seed, x, z, day), day);
    }

    /** The table entry the well at (x, z) asks for on ask-day {@code dayIndex}; null for an empty table. */
    public static TrinketGifts.Gift pick(long seed, int x, int z, long dayIndex, List<TrinketGifts.Gift> table) {
        int total = TrinketGifts.totalWeight(table);
        if (total <= 0) return null;
        int roll = (int) Math.floorMod(hash(seed, x, z, 0xA5C0L + dayIndex * 31L), (long) total);
        return TrinketGifts.pick(table, roll);
    }

    /** How many of an entry asking {@code base} a well of {@code age} asks for (rounded up, at least 1). */
    public static int count(int base, FirstWellSites.Age age, Ages ages) {
        double f = switch (age) {
            case OLD -> ages.oldCountFactor();
            case BORDER -> ages.borderCountFactor();
            default -> 1.0;
        };
        return Math.max(1, (int) Math.ceil(base * f - 1e-9));
    }

    /** How many times the reward table rolls when an ask is answered at a well of {@code age}. */
    public static int rewardRolls(FirstWellSites.Age age, Ages ages) {
        return age == FirstWellSites.Age.OLD ? Math.max(1, ages.oldRewardRolls()) : 1;
    }

    /** The day's ask at the well at (x, z), scaled by its age; null for an empty table. */
    public static Ask ask(long seed, int x, int z, long dayIndex, List<TrinketGifts.Gift> table, FirstWellSites.Age age, Ages ages) {
        TrinketGifts.Gift g = pick(seed, x, z, dayIndex, table);
        return g == null ? null : new Ask(g.id(), count(g.count(), age, ages));
    }

    /** How many of {@code offered} are taken toward an ask with {@code given} of {@code count} already handed over. */
    public static int taken(int count, int given, int offered) {
        return Math.max(0, Math.min(count - given, offered));
    }
}
