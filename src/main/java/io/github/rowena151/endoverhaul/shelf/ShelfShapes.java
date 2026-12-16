package io.github.rowena151.endoverhaul.shelf;

/** The Crystal Shelf's world-gen maths. Pure (no Minecraft types), so it unit tests. */
public final class ShelfShapes {
    private ShelfShapes() {}

    /**
     * Share of an island's top that is crusted, by how many of the chunk's 256 columns are land: {@code small} for an
     * islet of up to {@code smallColumns} columns, easing to {@code large} for a chunk that is all land.
     */
    public static double crustShare(int landColumns, int smallColumns, double small, double large) {
        if (landColumns <= 0) return 0;
        if (landColumns <= smallColumns) return small;
        double t = Math.min(1.0, (landColumns - smallColumns) / (double) Math.max(1, 256 - smallColumns));
        return small + (large - small) * t;
    }
}
