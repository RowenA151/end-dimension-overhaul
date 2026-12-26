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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Travel that keeps your place: arriving in another dimension at your coordinates scaled by the hierarchy
 * (Overworld to End is ×8, End to Overworld ÷8). Used by End frames, void tears and the Phase potion.
 */
public final class PositionalTravel {
    private PositionalTravel() {}

    /**
     * What every arrival here does: the portal sound, a chunk ticket, and the end of any fall. Changing dimension keeps
     * the distance fallen, and an arrival stands on the ground: without this it would die there of the fall it left behind.
     */
    public static final DimensionTransition.PostDimensionTransition ARRIVE =
            DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET).then(Entity::resetFallDistance);

    /** Out of the saddle before a trip, whatever holds them: a Great Crab's claw refuses only who sneaks off. */
    public static void dismount(Entity e) {
        if (!e.isPassenger()) return;
        e.setShiftKeyDown(false);
        e.stopRiding();
    }

    private static long sq(long v) {
        return v * v;
    }

    public static ResourceKey<Level> frameTarget(ServerLevel from) {
        return from.dimension() == Level.END ? Level.OVERWORLD : Level.END;
    }

    /**
     * The transition for an End frame (vanilla stronghold portal or a Threshold frame) at {@code pos}. A player goes to
     * the frame's pair on the other side (a Threshold Ruin's frame and its satellite's arrival frame; a stronghold's
     * portal and its cluster's Eyrie portal), lights it whatever Eyes it holds, and stands on one of its frame blocks.
     */
    public static DimensionTransition frame(ServerLevel from, Entity entity, BlockPos pos) {
        ServerLevel to = from.getServer().getLevel(frameTarget(from));
        if (to == null) return null;
        boolean pair = entity instanceof ServerPlayer && EndOverhaulConfig.lightPairs();
        if (from.dimension() == Level.OVERWORLD && to.dimension() == Level.END) {
            // A frame always belongs to one lattice point: a Threshold frame to its satellite, a stronghold's portal to
            // its cluster's Eyrie. Land there, however far the portal room sits from the stronghold's center.
            ClusterLattice l = EndLattice.get(to.getServer());
            int e = l.settings().endScale();
            boolean threshold = from.getBlockState(pos).getBlock() instanceof io.github.rowena151.endoverhaul.block.ThresholdPortalBlock;
            int x, z, fx, fz;
            if (threshold) {
                Satellite s = l.nearestSatellite(pos.getX(), pos.getZ());
                x = fx = s.x() * e;
                z = fz = s.z() * e;
            } else {
                Cluster c = l.nearestCluster(pos.getX(), pos.getZ());
                x = c.centerX() * e;
                z = c.centerZ() * e;
                int[] corner = io.github.rowena151.endoverhaul.structure.EyriePortal.corner(c, e);
                fx = corner[0];
                fz = corner[1];
            }
            if (pair) {
                DimensionTransition onFrame = arriveOnPair(to, PortalFrame.find(to, fx, fz, EndOverhaulConfig.pairSearch(), null), new BlockPos(x, 0, z), entity);
                if (onFrame != null) return onFrame;
            }
            BlockPos land = landing(to, x, z);
            return new DimensionTransition(to, Vec3.atBottomCenterOf(land), Vec3.ZERO, Direction.WEST.toYRot(), entity.getXRot(),
                    ARRIVE);
        }
        DimensionTransition t = to(from, to, entity, entity.position(), 1.0, true).orElse(null);
        if (t != null && entity instanceof ServerPlayer && from.dimension() == Level.END && to.dimension() == Level.OVERWORLD) {
            // Back through a frame: come out on the Overworld frame it pairs with (a Threshold Ruin's, deep underground;
            // the stronghold's portal room), not on the surface above it. Players only: the search loads chunks, and
            // items or mobs dropping through would repeat it every time.
            BlockPos at = BlockPos.containing(t.pos());
            if (pair) {
                DimensionTransition onFrame = arriveOnPair(to, overworldPair(from, to, pos, at), at, entity);
                if (onFrame != null) return onFrame;
            }
            BlockPos beside = besideFrame(to, at.getX(), at.getZ(), EndOverhaulConfig.frameReturnSearch());
            if (beside != null)
                return new DimensionTransition(to, Vec3.atBottomCenterOf(beside), Vec3.ZERO, t.yRot(), t.xRot(),
                        ARRIVE);
        }
        return t;
    }

    /** Lights {@code f} and stands the traveller on one of its frame blocks (nearest {@code prefer}); null if it can't. */
    private static DimensionTransition arriveOnPair(ServerLevel to, PortalFrame f, BlockPos prefer, Entity entity) {
        if (f == null) return null;
        BlockPos on = f.standOn(to, prefer);
        if (on == null) return null;
        f.light(to);
        return new DimensionTransition(to, PortalFrame.feet(on), Vec3.ZERO, f.side(on).toYRot(), entity.getXRot(),
                ARRIVE);
    }

    /**
     * The Overworld frame paired with the End frame at {@code pos}: a satellite's arrival frame pairs with its Threshold
     * Ruin's frame (on the satellite point), an Eyrie portal with its stronghold's portal room; any other frame with the
     * frame nearest its mapped point {@code mapped}. Null if there is none to find.
     */
    public static PortalFrame overworldPair(ServerLevel end, ServerLevel ow, BlockPos pos, BlockPos mapped) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(pos.getX() / (double) e, pos.getZ() / (double) e);
        Satellite s = l.nearestSatellite(pos.getX() / (double) e, pos.getZ() / (double) e);
        int[] eyrie = io.github.rowena151.endoverhaul.structure.EyriePortal.corner(c, e);
        long reach = (long) EndOverhaulConfig.pairReach() * EndOverhaulConfig.pairReach();
        long dE = sq(eyrie[0] - pos.getX()) + sq(eyrie[1] - pos.getZ()), dS = sq(s.x() * e - pos.getX()) + sq(s.z() * e - pos.getZ());
        int search = EndOverhaulConfig.frameReturnSearch();
        if (dS <= reach && dS <= dE) {
            PortalFrame f = PortalFrame.find(ow, s.x(), s.z(), search, null);
            if (f != null) return f;
        } else if (dE <= reach) {
            BoundingBox room = io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, c);
            if (room != null) {
                var mid = room.getCenter();
                int r = Math.max(room.getXSpan(), room.getZSpan()) / 2 + 1;
                PortalFrame f = PortalFrame.find(ow, mid.getX(), mid.getZ(), r, room);
                if (f != null) return f;
            }
        }
        return search > 0 ? PortalFrame.find(ow, mapped.getX(), mapped.getZ(), search, null) : null;
    }

    /**
     * A place to stand beside the lit End frame (vanilla or Threshold) nearest (x, z) within {@code radius} blocks,
     * at any height; null if there is none. Stands two blocks out from the opening, on the frame's own floor.
     */
    public static BlockPos besideFrame(ServerLevel level, int x, int z, int radius) {
        if (radius <= 0) return null;
        BlockPos best = null;
        long bestD = Long.MAX_VALUE;
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++)
            for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
                ChunkAccess c = level.getChunk(cx, cz, ChunkStatus.FULL, true);
                net.minecraft.world.level.chunk.LevelChunkSection[] sections = c.getSections();
                for (int i = 0; i < sections.length; i++) {
                    var sec = sections[i];
                    if (sec.hasOnlyAir() || !sec.maybeHas(st -> st.getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock)) continue;
                    int baseY = c.getSectionYFromSectionIndex(i) << 4;
                    for (int ly = 0; ly < 16; ly++)
                        for (int lx = 0; lx < 16; lx++)
                            for (int lz = 0; lz < 16; lz++) {
                                if (!(sec.getBlockState(lx, ly, lz).getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock)) continue;
                                int px = (cx << 4) + lx, pz = (cz << 4) + lz;
                                long d = sq(px - x) + sq(pz - z);
                                if (d <= (long) radius * radius && d < bestD) {
                                    bestD = d;
                                    best = new BlockPos(px, baseY + ly, pz);
                                }
                            }
                }
            }
        if (best == null) return null;
        // Two or three blocks out on each side of the opening, at the portal's height or a step either way.
        for (int dy : new int[] {0, 1, -1, 2})
            for (int out = 2; out <= 3; out++)
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos p = walkOut(level, best, dir, out).above(dy);
                    if (canStand(level, p)) return p;
                }
        return null;
    }

    /** From a portal block, past the rest of the opening in {@code dir}, then {@code out} more blocks. */
    private static BlockPos walkOut(ServerLevel level, BlockPos portal, Direction dir, int out) {
        BlockPos p = portal;
        while (level.getBlockState(p.relative(dir)).getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock) p = p.relative(dir);
        return p.relative(dir, out);
    }

    private static boolean canStand(ServerLevel level, BlockPos p) {
        BlockState below = level.getBlockState(p.below());
        return below.isSolid() && below.getFluidState().isEmpty() && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                && level.getBlockState(p).getFluidState().isEmpty() && !(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock);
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
                ARRIVE));
    }

    private static double clamp(double v, double border) {
        return Math.max(-border, Math.min(border, v));
    }

    /** Where to stand near (x, z) in {@code level}: a safe surface, building a platform if there is none. */
    public static BlockPos landing(ServerLevel level, int x, int z) {
        if (level.dimension() == Level.END) return endLanding(level, x, z);
        if (level.dimensionType().hasCeiling()) return ceilingLanding(level, x, z);
        BlockPos here = surface(level, x, z);
        if (!burns(level, here)) return here;
        // A lava lake or a cactus right there: the nearest column that doesn't hurt.
        for (int r = 1; r <= AWAY_FROM_LAVA; r++)
            for (int t = -r; t < r; t++)
                for (int[] d : new int[][] {{t, -r}, {r, t}, {-t, r}, {-r, -t}}) {
                    BlockPos p = surface(level, x + d[0], z + d[1]);
                    if (!burns(level, p)) return p;
                }
        return here;
    }

    /** How far an arrival is moved, at most, to come down beside lava instead of in it. */
    private static final int AWAY_FROM_LAVA = 16;

    /** The top of column (x, z): on the canopy, never inside a tree. */
    private static BlockPos surface(ServerLevel level, int x, int z) {
        int y = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
        return new BlockPos(x, Math.max(y, level.getMinBuildHeight() + 1), z);
    }

    /** Whether standing at {@code p} hurts: on lava, cactus, magma or a campfire, in fire or in powder snow. */
    private static boolean burns(ServerLevel level, BlockPos p) {
        BlockState under = level.getBlockState(p.below());
        return under.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) || under.is(Blocks.CACTUS) || under.is(Blocks.MAGMA_BLOCK)
                || under.is(net.minecraft.tags.BlockTags.CAMPFIRES) || level.getBlockState(p).is(net.minecraft.tags.BlockTags.FIRE)
                || level.getBlockState(p).is(Blocks.POWDER_SNOW); // the heightmap looks through it: the lowest of it is where one would stand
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
        platform(level, platform);
        return platform.above();
    }

    private static BlockPos standable(ServerLevel level, int x, int z) {
        ChunkAccess c = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        int top = c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        // Over a sky island the ground below the veil, unless this is a Halo, where a trip to its Fixed Star comes out on the ring (docs/22).
        if (top > io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() && !io.github.rowena151.endoverhaul.skylayer.SkyGround.haloLanding(level, x, z))
            top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(c, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        // Ground must be land, well above the void-tears ocean (VoidTearsBlock.SEA_LEVEL, far below y 0). Not
        // getSeaLevel(): it reports 63 here, which rejected every low island and sent arrivals off the arrival rooms.
        if (top <= Math.max(level.getMinBuildHeight(), 0)) return null;
        BlockState ground = c.getBlockState(new BlockPos(x, top, z));
        if (!ground.isSolid() || !ground.getFluidState().isEmpty()) return null;
        // Never into a lit portal: the arrival would bounce straight back out.
        if (c.getBlockState(new BlockPos(x, top + 1, z)).getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock) return null;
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
        platform(level, pocket.below());
        return pocket;
    }

    /**
     * The 5x5 obsidian platform an arrival without ground stands on, one below {@code at}, with three blocks of air over it.
     * Our own: vanilla's EndPlatformFeature is built at the End's vanilla spawn point, wherever it is asked for, with End's Phantasm.
     */
    public static void platform(ServerLevel level, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 2, 2))) {
            Block block = p.getY() < at.getY() ? Blocks.OBSIDIAN : Blocks.AIR;
            if (level.getBlockState(p).is(block)) continue;
            level.destroyBlock(p, true, null);
            level.setBlock(p, block.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Marks the player as having seen the credits, so End frames never play them (the vanilla dragon is cut). */
    public static void suppressCredits(Entity entity) {
        if (entity instanceof ServerPlayer p) p.seenCredits = true;
    }
}
