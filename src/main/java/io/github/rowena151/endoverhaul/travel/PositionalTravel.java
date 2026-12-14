package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Travel that keeps your place: arriving in another dimension at your coordinates scaled by the hierarchy
 * (Overworld to End is ×8, End to Overworld ÷8). Used by End frames, void tears and the Phase potion.
 */
public final class PositionalTravel {
    private PositionalTravel() {}

    private static long sq(long v) {
        return v * v;
    }

    public static ResourceKey<Level> frameTarget(ServerLevel from) {
        return from.dimension() == Level.END ? Level.OVERWORLD : Level.END;
    }

    /** The transition for an End frame (vanilla stronghold portal or a Threshold frame) at {@code pos}. */
    public static DimensionTransition frame(ServerLevel from, Entity entity, BlockPos pos) {
        ServerLevel to = from.getServer().getLevel(frameTarget(from));
        if (to == null) return null;
        if (from.dimension() == Level.OVERWORLD && to.dimension() == Level.END) {
            // A frame always belongs to one lattice point: a Threshold frame to its satellite, a stronghold's portal to
            // its cluster's Eyrie. Land there, however far the portal room sits from the stronghold's center.
            ClusterLattice l = EndLattice.get(to.getServer());
            int e = l.settings().endScale();
            boolean threshold = from.getBlockState(pos).getBlock() instanceof io.github.rowena151.endoverhaul.block.ThresholdPortalBlock;
            int x, z;
            if (threshold) {
                Satellite s = l.nearestSatellite(pos.getX(), pos.getZ());
                x = s.x() * e;
                z = s.z() * e;
            } else {
                Cluster c = l.nearestCluster(pos.getX(), pos.getZ());
                x = c.centerX() * e;
                z = c.centerZ() * e;
            }
            BlockPos land = landing(to, x, z);
            return new DimensionTransition(to, Vec3.atBottomCenterOf(land), Vec3.ZERO, Direction.WEST.toYRot(), entity.getXRot(),
                    DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        }
        return to(from, to, entity, entity.position(), 1.0, true).orElse(null);
    }

    /**
     * Transition from {@code from} to {@code to} for an entity at {@code at}, with an extra charge multiplier on the
     * scale step (1 for none). Empty if either dimension is not in the hierarchy.
     */
    public static Optional<DimensionTransition> to(ServerLevel from, ServerLevel to, Entity entity, Vec3 at, double charge) {
        return to(from, to, entity, at, charge, false);
    }

    /**
     * As {@link #to(ServerLevel, ServerLevel, Entity, Vec3, double)}; with {@code snapToLattice}, an End arrival within
     * frameSnapDistance (config) blocks of an Eyrie or satellite point lands exactly on it (in the Eyrie's middle or the
     * satellite's arrival room). Frames use it: every frame was placed by the lattice for that island.
     */
    public static Optional<DimensionTransition> to(ServerLevel from, ServerLevel to, Entity entity, Vec3 at, double charge, boolean snapToLattice) {
        String a = from.dimension().location().toString(), b = to.dimension().location().toString();
        Optional<Double> f = EndOverhaulConfig.scale().factor(a, b, charge);
        if (f.isEmpty()) return Optional.empty();
        // An exact 1 (Spatial Anchoring) must stay exact: 1 - 1e-16 would floor a whole coordinate one block short.
        if (Math.abs(f.get() - 1) < 1e-9) f = Optional.of(1.0);
        double border = to.getWorldBorder().getSize() / 2 - 16;
        int tx = (int) Math.floor(clamp(at.x * f.get(), border)), tz = (int) Math.floor(clamp(at.z * f.get(), border));
        if (snapToLattice && to.dimension() == Level.END) {
            ClusterLattice l = EndLattice.get(to.getServer());
            int e = l.settings().endScale();
            Cluster c = l.nearestCluster(tx / (double) e, tz / (double) e);
            Satellite s = l.nearestSatellite(tx / (double) e, tz / (double) e);
            long dC = sq(c.centerX() * e - tx) + sq(c.centerZ() * e - tz), dS = sq(s.x() * e - tx) + sq(s.z() * e - tz);
            if (Math.min(dC, dS) <= (long) EndOverhaulConfig.frameSnapDistance() * EndOverhaulConfig.frameSnapDistance()) {
                tx = dS <= dC ? s.x() * e : c.centerX() * e;
                tz = dS <= dC ? s.z() * e : c.centerZ() * e;
            }
        }
        BlockPos land = landing(to, tx, tz);
        float yRot = entity.getYRot();
        if (to.dimension() == Level.END) yRot = Direction.WEST.toYRot();
        return Optional.of(new DimensionTransition(to, Vec3.atBottomCenterOf(land), Vec3.ZERO, yRot, entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET)));
    }

    private static double clamp(double v, double border) {
        return Math.max(-border, Math.min(border, v));
    }

    /** Where to stand near (x, z) in {@code level}: a safe surface, building a platform if there is none. */
    public static BlockPos landing(ServerLevel level, int x, int z) {
        if (level.dimension() == Level.END) return endLanding(level, x, z);
        if (level.dimensionType().hasCeiling()) return ceilingLanding(level, x, z);
        ChunkAccess c = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        int y = c.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1; // on the canopy, never inside a tree
        return new BlockPos(x, Math.max(y, level.getMinBuildHeight() + 1), z);
    }

    /** Nearest island surface within endLandingSearchRadius (config), else an obsidian platform at endPlatformY. */
    public static BlockPos endLanding(ServerLevel level, int x, int z) {
        for (int r = 0; r <= EndOverhaulConfig.endLandingSearchRadius(); r += 4) {
            int steps = Math.max(1, r * 2);
            for (int k = 0; k < (r == 0 ? 1 : steps * 4); k++) {
                int dx, dz;
                if (r == 0) {
                    dx = 0;
                    dz = 0;
                } else {
                    int side = k / steps, t = k % steps - r;
                    dx = switch (side) { case 0 -> t; case 1 -> r; case 2 -> -t; default -> -r; };
                    dz = switch (side) { case 0 -> -r; case 1 -> t; case 2 -> r; default -> -t; };
                }
                BlockPos p = standable(level, x + dx, z + dz);
                if (p != null) return p;
            }
        }
        BlockPos platform = new BlockPos(x, EndOverhaulConfig.endPlatformY(), z);
        EndPlatformFeature.createEndPlatform(level, platform, true);
        return platform.above();
    }

    private static BlockPos standable(ServerLevel level, int x, int z) {
        ChunkAccess c = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        int top = c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        // Ground must be above the void-tears ocean (y 0). Not getSeaLevel(): it reports 63 here, which rejected every
        // low island and sent arrivals off the arrival rooms.
        if (top <= Math.max(level.getMinBuildHeight(), 0)) return null;
        BlockState ground = c.getBlockState(new BlockPos(x, top, z));
        if (!ground.isSolid() || !ground.getFluidState().isEmpty()) return null;
        return new BlockPos(x, top + 1, z);
    }

    /** Nether-style: scan down from netherScanTop (config) for two air blocks over a solid floor; else carve a pocket. */
    private static BlockPos ceilingLanding(ServerLevel level, int x, int z) {
        ChunkAccess c = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Math.min(EndOverhaulConfig.netherScanTop(), level.getMaxBuildHeight() - 3), z);
        for (; p.getY() > level.getMinBuildHeight() + 1; p.move(0, -1, 0)) {
            if (c.getBlockState(p).isAir() && c.getBlockState(p.above()).isAir()) {
                BlockState below = c.getBlockState(p.below());
                if (below.isSolid() && below.getFluidState().isEmpty()) return p.immutable();
            }
        }
        BlockPos pocket = new BlockPos(x, 70, z);
        EndPlatformFeature.createEndPlatform(level, pocket.below(), true);
        return pocket;
    }

    /** Marks the player as having seen the credits, so End frames never play them (the vanilla dragon is cut). */
    public static void suppressCredits(Entity entity) {
        if (entity instanceof ServerPlayer p) p.seenCredits = true;
    }
}
