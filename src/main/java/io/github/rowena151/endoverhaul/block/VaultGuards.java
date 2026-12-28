package io.github.rowena151.endoverhaul.block;

/**
 * When a Guarded Vault's chains fall (plan 2026-12-28), as plain numbers: it remembers its guards, and opens once
 * {@code share} of them are gone, or once no more than {@code spare} are left ({@code spareMany} where there were
 * {@code manyFrom} or more). So one that slipped into the next room no longer holds a cleared vault shut. At least one
 * guard must be gone, or a vault with a single guard would never be shut at all.
 */
public record VaultGuards(double share, int spare, int spareMany, int manyFrom) {
    /** How many may be left of {@code most} guards. */
    int spared(int most) {
        return most >= manyFrom ? spareMany : spare;
    }

    /** Whether the chains fall with {@code left} of the {@code most} guards still there. */
    public boolean opens(int most, int left) {
        if (left <= 0) return true;
        int gone = most - left;
        // a hair under, so that 4 of 5 is 80% whatever the doubles say
        return gone > 0 && (gone >= share * most - 1.0e-6 || left <= spared(most));
    }

    /** How many more must fall before the chains do. */
    public int toFall(int most, int left) {
        int n = 0;
        while (!opens(most, left - n)) n++;
        return n;
    }
}
