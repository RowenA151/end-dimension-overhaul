package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Life that owes nothing to a dragon (2026-12-24): the Void Kelp Forest is alive wherever it grows, and the Crystal Shelf's
 * crystals hold their own ground. Small creatures and Endermen take it for life; what only a dragon's breath feeds does not.
 */
public final class OwnLife {
    private OwnLife() {}

    /** Of the land's own at End block (x, z), 0..1. */
    public static double of(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END || !MobLifeConfig.anyOwnLife()) return 0;
        return of(EndBiomes.zone(EndLattice.get(level.getServer()), x, z));
    }

    /** Of the land's own in {@code zone}, 0..1. */
    public static double of(EndZones.Zone zone) {
        return switch (zone) {
            case DEEP -> MobLifeConfig.kelpLife();
            case SHELF -> MobLifeConfig.shelfLife();
            default -> 0;
        };
    }
}
