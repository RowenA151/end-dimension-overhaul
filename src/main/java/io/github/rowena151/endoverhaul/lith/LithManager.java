package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.config.SkySpawnConfig;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Finds Lith lanes between Wastes islands near players and keeps a Lith on each lane a player is near. Lanes are found
 * at runtime from loaded terrain (two islands with a clear gap between their shores), at most a few per region, and
 * kept for good in LithLanes; the entity is put down when a player comes near and taken away when they leave.
 */
public final class LithManager {
    private LithManager() {}

    /** Land is a column whose surface stands this high; the void-tear sea's surface is far below (VoidTearsBlock.SEA_LEVEL). */
    private static final int LAND = 8;

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % 20 != 0) return;
        boolean end = level.dimension() == Level.END;
        // Lanes are found only in the End; elsewhere a lane exists only because a spawn egg or /summon made one, and
        // its Lith is put back the same way when a player comes near again (T22c: an egg Lith outside the End).
        if (!end && !LithLanes.get(level).anyPlaced()) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            if (end && level.random.nextDouble() < EndOverhaulConfig.lithFindChance()) findLane(level, p.blockPosition(), level.random, true);
            if (end && aloft(p)) findWanderers(level, p);
            keepLiths(level, p, !end);
        }
    }

    // ---- the sky's wanderers (docs/22) ----

    /** Whether {@code p} is up over the Starveil, where the wanderers are. */
    private static boolean aloft(ServerPlayer p) {
        return p.getY() >= SkyConfig.veilBottom();
    }

    public static SkyRoutes.Params routeParams(ServerLevel end) {
        return new SkyRoutes.Params(SkyFlyersConfig.lithCell(), SkyFlyersConfig.lithChance(), SkyFlyersConfig.lithRadiusMin(),
                Math.max(SkyFlyersConfig.lithRadiusMin() + 1, SkyFlyersConfig.lithRadiusMax()), SkyFlyersConfig.lithStopsMax(), SkyFlyersConfig.lithClimb(),
                SkyConfig.biomeBottom(), end.getMaxBuildHeight() - 12, SkySpawnConfig.perchClear());
    }

    /** Works out, off the server thread, the loop of the nearest sky square round {@code p} not looked at yet, and gives it its Lith. */
    private static void findWanderers(ServerLevel end, ServerPlayer p) {
        if (SkyFlyersConfig.lithChance() <= 0 || !SkyConfig.islands()) return;
        LithLanes lanes = LithLanes.get(end);
        int cell = SkyFlyersConfig.lithCell(), range = SkyFlyersConfig.lithFindRange() + SkyFlyersConfig.lithRadiusMax();
        for (int i = Mth.floor((p.getX() - range) / cell); i <= Mth.floor((p.getX() + range) / cell); i++)
            for (int j = Mth.floor((p.getZ() - range) / cell); j <= Mth.floor((p.getZ() + range) / cell); j++) {
                long key = LithLanes.cellKey(i, j);
                if (!lanes.looked.add(key) || lanes.wanderer(key) != null) continue;
                var lattice = EndLattice.get(end.getServer());
                var sky = SkyConfig.layout();
                var params = routeParams(end);
                int ci = i, cj = j;
                java.util.concurrent.CompletableFuture.supplyAsync(() -> SkyRoutes.plan(lattice, sky, params, ci, cj), net.minecraft.Util.backgroundExecutor())
                        .whenCompleteAsync((route, error) -> {
                            if (error != null) io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.error("No loop for the sky Lith of square {}, {}", ci, cj, error);
                            else if (route != null) addWanderer(end, key, route);
                        }, end.getServer());
                return; // one square a second per player
            }
    }

    /** Gives sky square {@code key} its wandering Lith, somewhere along {@code route}; null if it has one. Public for tests. */
    @Nullable
    public static LithLanes.Lane addWanderer(ServerLevel end, long key, LithRoute route) {
        LithLanes lanes = LithLanes.get(end);
        if (lanes.wanderer(key) != null) return null;
        RandomSource r = end.random;
        LithVariant[] looks = {LithVariant.BARE, LithVariant.KELP, LithVariant.SHELF, LithVariant.CARVED, LithVariant.RUIN, LithVariant.GROVE};
        LithLanes.Lane lane = lanes.addWanderer(route, key, looks[r.nextInt(looks.length)], (float) EndOverhaulConfig.lithHealth(), end.getGameTime() - Lith.GROW_TICKS);
        lane.held = r.nextInt((int) Math.min(Integer.MAX_VALUE, route.period(SkyFlyersConfig.lithSpeed(), SkyFlyersConfig.lithPause())));
        lanes.changed();
        return lane;
    }

    /** Puts a Lith on every living lane near {@code p} that has none, and grows back lanes whose time has come. */
    public static void keepLiths(ServerLevel end, ServerPlayer p) {
        keepLiths(end, p, false);
    }

    /** As {@link #keepLiths(ServerLevel, ServerPlayer)}; {@code placedOnly} keeps only egg and /summon lanes (outside the End). */
    public static void keepLiths(ServerLevel end, ServerPlayer p, boolean placedOnly) {
        LithLanes lanes = LithLanes.get(end);
        long now = end.getGameTime();
        for (LithLanes.Lane lane : lanes.near(p.getX(), p.getZ(), EndOverhaulConfig.lithViewRange())) {
            if (placedOnly && !lane.placed) continue;
            if (lane.wanders() && !aloft(p)) continue; // out of sight under the veil
            if (!lane.alive()) {
                if (now < lane.regrowAt) continue;
                if (lane.grown && (lane.mooringA == 0 || lane.mooringB == 0)) {
                    lanes.removeLane(lane.id);
                    continue;
                }
                lane.regrowAt = 0;
                lane.bornAt = now; // grows back small
                lane.health = (float) EndOverhaulConfig.lithHealth();
                lanes.changed();
            }
            // A Lith still playing its crumble counts until it is removed, so its lane doesn't spawn a second one meanwhile.
            if (lane.entity != null && end.getEntity(lane.entity) instanceof Lith l && !l.isRemoved()) {
                wake(end, lane, l, now);
                continue;
            }
            spawn(end, lane, now, true);
        }
    }

    /**
     * A Lith whose way led out of the ticking chunks stands frozen in the first one that is only loaded. Once its lane's
     * clock has come round to a ticking place, it is set down there. Public for tests.
     */
    public static void wake(ServerLevel end, LithLanes.Lane lane, Lith l, long now) {
        if (end.isPositionEntityTicking(l.blockPosition()) || lane.dying && !lane.wanders()) return;
        Vec3 at = Lith.where(lane, now);
        if (!end.isPositionEntityTicking(BlockPos.containing(at))) return;
        l.setPos(at);
        for (var e : l.getPassengers()) l.positionRider(e);
    }

    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ashore(p);
    }

    /** A server that stops saves everybody before it sends them away. */
    public static void onStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e) {
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) ashore(p);
    }

    /**
     * Who leaves the game standing on a Lith, or riding one that someone else rides too, is saved without it, in the open
     * air: they wait on the nearer shore instead. (A lone rider is saved with the Lith.) Public for tests.
     */
    public static void ashore(ServerPlayer p) {
        Lith l = p.getVehicle() instanceof Lith under ? under.getPassengers().size() < 2 ? null : under : LithCarry.under(p);
        if (l == null) return;
        LithLanes.Lane lane = LithLanes.get(p.serverLevel()).lane(l.laneId());
        if (lane == null) return;
        Vec3 at = Lith.shoreNearer(lane, l.position(), p.serverLevel().getGameTime());
        p.stopRiding();
        p.setPos(at);
        p.resetFallDistance();
    }

    @Nullable
    public static Lith spawn(ServerLevel end, LithLanes.Lane lane, long now, boolean tickingOnly) {
        Vec3 at = Lith.where(lane, now);
        BlockPos pos = BlockPos.containing(at);
        if (tickingOnly ? !end.isPositionEntityTicking(pos) : !end.hasChunkAt(pos)) return null;
        Lith l = ModLith.LITH.get().create(end);
        if (l == null) return null;
        l.bind(lane, now);
        end.addFreshEntity(l);
        lane.entity = l.getUUID();
        return l;
    }

    /**
     * Tries once to find a new lane from an island near {@code near}: walks out from a random island column in a random
     * direction to its shore, across the gap to the next island, and keeps the lane if the gap is the right width, the
     * way is clear at the Lith's height and the region has room. Returns the lane or null.
     */
    @Nullable
    public static LithLanes.Lane findLane(ServerLevel end, BlockPos near, RandomSource r, boolean tickingOnly) {
        LithLanes lanes = LithLanes.get(end);
        int cell = EndOverhaulConfig.lithRegion();
        long seed = end.getSeed();
        if (lanes.countInCell(near.getX(), near.getZ(), cell) >= regionCap(seed, near.getX(), near.getZ(), cell)) return null;
        var lattice = EndLattice.get(end.getServer());
        int range = 96;
        int x0 = near.getX() + r.nextInt(2 * range + 1) - range, z0 = near.getZ() + r.nextInt(2 * range + 1) - range;
        // Outside the living domains only: the Wastes, the Shelf, the deep Wastes and a domain whose dragon is dead.
        if (io.github.rowena151.endoverhaul.domain.Domains.isActive(end, x0, z0)) return null;
        if (!loaded(end, x0, z0, tickingOnly) || surface(end, x0, z0) < LAND) return null;
        double angle = r.nextDouble() * Math.PI * 2, dx = Math.cos(angle), dz = Math.sin(angle);
        int minGap = LithRegions.minGap(seed, x0, z0, cell, EndOverhaulConfig.lithMinGap(), EndOverhaulConfig.lithRichShare(), EndOverhaulConfig.lithRichMinGap()),
                maxGap = Math.max(minGap, EndOverhaulConfig.lithMaxGap());
        // Out to this island's shore: the first open column.
        int i = 0, shore1 = -1, top1 = 0;
        for (; i < 160; i++) {
            int x = Mth.floor(x0 + dx * i), z = Mth.floor(z0 + dz * i);
            if (!loaded(end, x, z, tickingOnly)) return null;
            int h = surface(end, x, z);
            if (h < LAND) {
                shore1 = i;
                break;
            }
            top1 = h;
        }
        if (shore1 < 0) return null;
        // Across the gap to the next island.
        int shore2 = -1, top2 = 0;
        for (i = shore1; i <= shore1 + maxGap; i++) {
            int x = Mth.floor(x0 + dx * i), z = Mth.floor(z0 + dz * i);
            if (!loaded(end, x, z, tickingOnly)) return null;
            int h = surface(end, x, z);
            if (h >= LAND) {
                shore2 = i;
                top2 = h;
                break;
            }
        }
        if (shore2 < 0 || shore2 - shore1 < minGap) return null;
        // The ends sit 3 blocks off each shore, the Lith's back flush with the ground beside it.
        double height = ModLith.LITH.get().getDimensions().height();
        Vec3 a = new Vec3(x0 + dx * (shore1 + 2.5), top1 - height, z0 + dz * (shore1 + 2.5));
        Vec3 b = new Vec3(x0 + dx * (shore2 - 3.5), top2 - height, z0 + dz * (shore2 - 3.5));
        if (Math.abs(top1 - top2) > EndOverhaulConfig.lithMaxClimb() || a.distanceTo(b) < minGap - 6) return null;
        if (!clear(end, a, b, height, tickingOnly)) return null;
        for (LithLanes.Lane other : lanes.near(a.x, a.z, 32))
            if (other.a.distanceTo(a) < 24 || other.b.distanceTo(a) < 24 || other.a.distanceTo(b) < 24 || other.b.distanceTo(b) < 24) return null;
        Vec3 home = a.add(b).scale(0.5);
        if (lanes.countInCell(home.x, home.z, cell) >= regionCap(seed, home.x, home.z, cell)) return null;
        LithVariant variant = variantFor(end, lattice, a, b, r);
        LithLanes.Lane lane = lanes.add(a, b, variant, (float) EndOverhaulConfig.lithHealth(), end.getGameTime() - Lith.GROW_TICKS);
        lane.held = r.nextInt((int) Math.min(Integer.MAX_VALUE, LithPath.period(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause())));
        return lane;
    }

    /** Most lanes the region holding (x, z) may have: more in a seeded Lith-rich region ({@link LithRegions}). */
    static int regionCap(long seed, double x, double z, int cell) {
        return LithRegions.cap(seed, x, z, cell, EndOverhaulConfig.lithPerRegion(), EndOverhaulConfig.lithRichShare(), EndOverhaulConfig.lithRichPerRegion());
    }

    /** The straight way between the ends is clear of blocks for the Lith's whole body (5 wide, its height tall). */
    static boolean clear(ServerLevel end, Vec3 a, Vec3 b, double height, boolean tickingOnly) {
        return clear(end, a, b, height, tickingOnly, false);
    }

    /** {@code force}: load (or generate) chunks on the way instead of refusing (a player's retarget). */
    static boolean clear(ServerLevel end, Vec3 a, Vec3 b, double height, boolean tickingOnly, boolean force) {
        double len = a.distanceTo(b);
        Vec3 dir = b.subtract(a).normalize(), side = new Vec3(-dir.z, 0, dir.x);
        // The ends themselves sit beside their shores (the body's corners reach over them); the gap between must be open.
        for (double s = 4.5; s <= len - 4.5; s += 1.0) {
            Vec3 p = a.add(dir.scale(s));
            for (int k = -4; k <= 4; k++) {
                int x = Mth.floor(p.x + side.x * k), z = Mth.floor(p.z + side.z * k);
                if (force) end.getChunk(x >> 4, z >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                else if (!loaded(end, x, z, tickingOnly)) return false;
                // The column's top must be under the Lith's belly here (a floating islet overhead also refuses it).
                if (surface(end, x, z) > p.y - 1) return false;
            }
        }
        return true;
    }

    private static LithVariant variantFor(ServerLevel end, io.github.rowena151.endoverhaul.lattice.ClusterLattice lattice, Vec3 a, Vec3 b, RandomSource r) {
        String biomeA = biome(end, a), biomeB = biome(end, b);
        String pick = r.nextBoolean() ? biomeA : biomeB;
        LithVariant v = switch (pick) {
            case "chorus_grove" -> LithVariant.GROVE;
            case "first_margin" -> LithVariant.CARVED;
            case "crystal_shelf" -> LithVariant.SHELF;
            case "void_kelp_forest" -> r.nextBoolean() ? LithVariant.KELP : LithVariant.POOLED;
            default -> null;
        };
        if (v != null) return v;
        Vec3 mid = a.add(b).scale(0.5);
        if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(lattice, mid.x, mid.z) == EndZones.Zone.DEEP && r.nextInt(3) > 0)
            return LithVariant.POCKED;
        return r.nextInt(6) == 0 ? LithVariant.RUIN : LithVariant.BARE;
    }

    private static String biome(ServerLevel end, Vec3 at) {
        return end.getBiome(BlockPos.containing(at.x, at.y + 3, at.z)).unwrapKey().map(k -> k.location().getPath()).orElse("");
    }

    private static boolean loaded(ServerLevel end, int x, int z, boolean tickingOnly) {
        return tickingOnly ? end.isPositionEntityTicking(new BlockPos(x, 64, z)) : end.hasChunk(x >> 4, z >> 4);
    }

    /** Top of the column (void tears count, as the sea's surface). */
    private static int surface(ServerLevel end, int x, int z) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
    }
}
