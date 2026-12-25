package io.github.rowena151.endoverhaul.alive.antic;

/** What Scutters, Shardmoles and Chorus Moths, with their kin of the sky and the deep do with themselves ({@link Pastimes}). */
final class SmallPastimes {
    private SmallPastimes() {}

    static void fill(Antics.Table t) {
        t.pastimes(io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get(),
                new Pastime("clamp_peek", 72, Spot.edge(6, 2, 0.35)),
                new Pastime("lean_rub", 80, Spot.wall(7, 0.6)),
                new Pastime("crumb_pick", 60, Spot.beside(s -> s.is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT), 7, 2, 1)),
                new Pastime("look_shake", 60, Spot.high(7)),
                new Pastime("rear_notice", 54, Spot.here()));
    }
}
