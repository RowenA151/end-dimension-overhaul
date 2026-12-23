package io.github.rowena151.endoverhaul.onlooker;

/** How an Onlooker's beam follows whoever it is after. Pure: no Minecraft types. */
public final class BeamMath {
    private BeamMath() {}

    /**
     * Where the beam points a tick later: from {@code aim} straight toward {@code target}, at most {@code step} blocks,
     * so a runner stays a step ahead of it and whoever stands still is caught. Each point is {x, y, z}.
     */
    public static double[] follow(double[] aim, double[] target, double step) {
        double dx = target[0] - aim[0], dy = target[1] - aim[1], dz = target[2] - aim[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d <= step || d < 1e-9) return target.clone();
        double k = step / d;
        return new double[] {aim[0] + dx * k, aim[1] + dy * k, aim[2] + dz * k};
    }

    /** What an Onlooker's attack is doing at {@code beat} ticks into its round. */
    public enum Beat { AIM, FIRE, REST, OVER }

    public static Beat at(int beat, int aim, int fire, int rest) {
        return beat < aim ? Beat.AIM : beat < aim + fire ? Beat.FIRE : beat < aim + fire + rest ? Beat.REST : Beat.OVER;
    }
}
