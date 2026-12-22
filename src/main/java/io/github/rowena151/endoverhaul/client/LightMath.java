package io.github.rowena151.endoverhaul.client;

/** The arithmetic of {@link EndLight}, free of Minecraft types so it unit tests. */
final class LightMath {
    private LightMath() {}

    /**
     * One lightmap channel with the open End's light laid in: at no block light {@code from} (vanilla's) becomes
     * {@code want}, and the change fades to nothing at a full lamp, so lit places keep their own light.
     * @param block how much of the colour is a lamp's, 0..1
     * @param open how open the land is, 0..1
     */
    static float ambient(float colour, float from, float want, float block, float open) {
        return Math.clamp(colour + (want - from) * open * (1 - Math.clamp(block, 0F, 1F)), 0F, 1F);
    }

    /** The shade of a face that looks along (x, y, z), from the six faces' own: each axis counts by its square, as in vanilla. */
    static float shade(float x, float y, float z, float up, float down, float north, float south, float west, float east) {
        return Math.min(1, x * x * (x > 0 ? east : west) + y * y * (y > 0 ? up : down) + z * z * (z > 0 ? south : north));
    }

    /**
     * How open a spot is: the share of columns round it whose ground is not far over the eye. A column counts whole up to
     * {@code free} blocks of ground over the eye, and not at all from twice that.
     */
    static float open(double eye, int[] ground, double free) {
        double sum = 0;
        for (int g : ground) sum += Math.clamp(2 - (g - eye) / Math.max(1, free), 0.0, 1.0);
        return ground.length == 0 ? 1 : (float) (sum / ground.length);
    }
}
