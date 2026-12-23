package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.DragonCollisionConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Puts {@link DragonHull} in the world, server side, from {@link ClusterDragon#move}: the dragon stays {@code noPhysics}
 * (vanilla's flight code assumes it), and every move it makes is first clipped against the blocks round its hull.
 * <ul>
 * <li>A turn that would swing the hull into a block is refused (it keeps its heading this tick).</li>
 * <li>Blocks the hull already overlaps (it was placed or spawned inside them) never hold it: it can always fly out.</li>
 * <li>Outside a charge, its probes pull it up, slow it and turn it before a wall; in a charge they do not (that is the
 * players' chance to bait it into a tower), and a hard enough hit staggers it.</li>
 * <li>Wedged for {@code backOffAfter} it backs off into open air, or, shut in every way, goes back the way it came; for
 * {@code unstickTicks} it climbs out; for twice that it slips through for a moment.</li>
 * </ul>
 * Unloaded chunks hold nothing and are never loaded (as vanilla's own collisions).
 */
public final class DragonCollision {
    private DragonCollision() {}

    /** Blocks a tick across below which it is hovering, not flying, so a wall cannot wedge it. */
    private static final double MIN_WANT = 0.1;
    /** Blocks from where it is flying at which a dragon held still by a wall is wedged, not arrived. */
    private static final double HELD_SHORT = 6.0;
    /** Ticks it slips through blocks once wedged for twice {@code unstickTicks}. */
    private static final int GHOST_TICKS = 40;
    /** Less open air than this (blocks) all round it is no way out. */
    private static final int MIN_BACK_OFF = 3;

    /** Its hull size now, scaled with its model (wild dragons, age). */
    public static DragonHull.Dims dims(ClusterDragon d) {
        return new DragonHull.Dims(DragonCollisionConfig.hullLength(), DragonCollisionConfig.hullNose(), DragonCollisionConfig.hullWidth(),
                DragonCollisionConfig.hullHeight()).scaled(d.renderScale());
    }

    /** Its hull boxes at (x, y, z) facing {@code yaw}. */
    public static List<AABB> hull(ClusterDragon d, double x, double y, double z, float yaw) {
        double[][] raw = DragonHull.boxes(x, y, z, yaw, dims(d));
        List<AABB> out = new ArrayList<>(raw.length);
        for (double[] b : raw) out.add(new AABB(b[0], b[1], b[2], b[3], b[4], b[5]));
        return out;
    }

    /** Its hull boxes where it is now. */
    public static List<AABB> hull(ClusterDragon d) {
        return hull(d, d.getX(), d.getY(), d.getZ(), d.getYRot());
    }

    /**
     * Whether its body is solid this tick. Not while it circles in on its first flight (laid out in open sky), flies home to die or settles onto or lifts off its own perch (LANDING, TAKEOFF: the
     * nest was built round vanilla's ghost of a body, and its way in is laid over the ground and the towers it passes, ClusterDragon.glide), nor dying.
     */
    public static boolean active(ClusterDragon d) {
        if (!DragonCollisionConfig.enabled() || d.level().isClientSide || d.isDeadOrDying() || d.dragonDeathTime > 0 || d.slippingThrough()
                || d.isArriving() || d.takenLastBlow()) return false;
        var phase = d.getPhaseManager().getCurrentPhase().getPhase();
        return phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF;
    }

    /**
     * Whether a block stops the hull: anything with a collision shape, except (with {@code breakBlocks} on) what vanilla's
     * dragon would break, so it ploughs through those as before.
     */
    private static boolean solid(ClusterDragon d, BlockState state, BlockPos pos) {
        if (state.isAir() || state.is(BlockTags.DRAGON_TRANSPARENT)) return false;
        if (DragonCollisionConfig.breakBlocks() && !state.is(BlockTags.DRAGON_IMMUNE)
                && net.neoforged.neoforge.common.CommonHooks.canEntityDestroy(d.level(), pos, d)) return false;
        return true;
    }

    /** The collision shapes of every solid block in {@code area} (in world space), skipping empty sections and unloaded chunks. */
    public static List<VoxelShape> shapes(ClusterDragon d, AABB area) {
        return shapes(d, area, List.of(area));
    }

    /** {@link #shapes(ClusterDragon, AABB)}, only those that may touch one of {@code near} (boxes inside {@code area}). */
    private static List<VoxelShape> shapes(ClusterDragon d, AABB area, List<AABB> near) {
        Level level = d.level();
        List<VoxelShape> out = new ArrayList<>();
        int x0 = net.minecraft.util.Mth.floor(area.minX), x1 = net.minecraft.util.Mth.floor(area.maxX);
        int y0 = Math.max(level.getMinBuildHeight(), net.minecraft.util.Mth.floor(area.minY)),
                y1 = Math.min(level.getMaxBuildHeight() - 1, net.minecraft.util.Mth.floor(area.maxY));
        int z0 = net.minecraft.util.Mth.floor(area.minZ), z1 = net.minecraft.util.Mth.floor(area.maxZ);
        if (y0 > y1) return out;
        CollisionContext ctx = CollisionContext.of(d);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                BlockGetter chunk = level.getChunkForCollisions(cx, cz);
                if (chunk == null) continue;
                int bx0 = Math.max(x0, cx << 4), bx1 = Math.min(x1, (cx << 4) + 15);
                int bz0 = Math.max(z0, cz << 4), bz1 = Math.min(z1, (cz << 4) + 15);
                for (int sy = y0 >> 4; sy <= y1 >> 4; sy++) {
                    if (chunk instanceof LevelChunk lc) {
                        int idx = lc.getSectionIndexFromSectionY(sy);
                        if (idx < 0 || idx >= lc.getSectionsCount()) continue;
                        LevelChunkSection s = lc.getSection(idx);
                        if (s.hasOnlyAir()) continue;
                    }
                    int by0 = Math.max(y0, SectionPos.sectionToBlockCoord(sy)), by1 = Math.min(y1, SectionPos.sectionToBlockCoord(sy) + 15);
                    for (int x = bx0; x <= bx1; x++)
                        for (int y = by0; y <= by1; y++)
                            for (int z = bz0; z <= bz1; z++) {
                                if (!mayTouch(near, x, y, z)) continue;
                                pos.set(x, y, z);
                                BlockState state = chunk.getBlockState(pos);
                                if (!solid(d, state, pos)) continue;
                                VoxelShape shape = state.getCollisionShape(chunk, pos, ctx);
                                if (!shape.isEmpty()) out.add(shape.move(x, y, z));
                            }
                }
            }
        return out;
    }

    /** Whether a block at (x, y, z) could touch one of {@code boxes}: its shape may stand up to a whole block out of its cell (a moving piston's; a fence's half). */
    private static boolean mayTouch(List<AABB> boxes, int x, int y, int z) {
        for (AABB b : boxes)
            if (x - 1 <= b.maxX && x + 2 >= b.minX && y - 1 <= b.maxY && y + 2 >= b.minY && z - 1 <= b.maxZ && z + 2 >= b.minZ) return true;
        return false;
    }

    /** Whether any of {@code boxes} overlaps any of {@code shapes}. */
    public static boolean overlaps(List<AABB> boxes, List<VoxelShape> shapes) {
        for (VoxelShape s : shapes)
            for (AABB b : boxes)
                if (overlaps(b, s)) return true;
        return false;
    }

    private static boolean overlaps(AABB b, VoxelShape s) {
        if (!b.intersects(s.bounds())) return false;
        for (AABB part : s.toAabbs())
            if (b.intersects(part)) return true;
        return false;
    }

    /** Whether its hull overlaps a solid block where it is now (tests). */
    public static boolean embedded(ClusterDragon d) {
        List<AABB> boxes = hull(d);
        AABB area = boxes.get(0);
        for (AABB b : boxes) area = area.minmax(b);
        return overlaps(boxes, shapes(d, area));
    }

    /** Whether its hull, at the heading it stands at, would overlap a solid block {@code by} from where it is. */
    static boolean embeddedAfter(ClusterDragon d, Vec3 by) {
        return embeddedAt(d, d.position().add(by), d.hullYaw());
    }

    /** Whether its hull, at {@code at} and facing {@code yaw}, would overlap a solid block. */
    static boolean embeddedAt(ClusterDragon d, Vec3 at, float yaw) {
        List<AABB> boxes = hull(d, at.x, at.y, at.z, yaw);
        AABB area = boxes.get(0);
        for (AABB b : boxes) area = area.minmax(b);
        return overlaps(boxes, shapes(d, area));
    }

    /**
     * The nearest place, up to {@code reach} blocks off, that it can slide to at its height and heading without touching
     * anything and where its whole body has nothing but sky over it (the first free y of a column by {@code top}); null
     * if there is none.
     */
    @org.jetbrains.annotations.Nullable
    static Vec3 openSkyNear(ClusterDragon d, DragonGlide.Ground top, int reach) {
        int bearings = 16;
        boolean[] blocked = new boolean[bearings];
        for (int s = 1; s <= reach; s++)
            for (int i = 0; i < bearings; i++) {
                if (blocked[i]) continue;
                double a = i * Math.PI * 2 / bearings;
                Vec3 by = new Vec3(Math.cos(a) * s, 0, Math.sin(a) * s);
                if (embeddedAfter(d, by)) blocked[i] = true;
                else if (underSky(hull(d, d.getX() + by.x, d.getY(), d.getZ() + by.z, d.hullYaw()), top)) return d.position().add(by);
            }
        return null;
    }

    private static boolean underSky(List<AABB> boxes, DragonGlide.Ground top) {
        for (AABB b : boxes)
            for (int x = net.minecraft.util.Mth.floor(b.minX); x <= net.minecraft.util.Mth.floor(b.maxX); x++)
                for (int z = net.minecraft.util.Mth.floor(b.minZ); z <= net.minecraft.util.Mth.floor(b.maxZ); z++)
                    if (top.top(x, z) > b.minY) return false;
        return true;
    }

    /**
     * Clips one move of the dragon ({@code want}, this tick's flight) against the blocks round its hull, and steers it
     * off walls ahead first. Returns the move it can make; its velocity loses what a wall stopped.
     */
    public static Vec3 collide(ClusterDragon d, Vec3 want) {
        if (d.retracing()) {
            Vec3 back = d.retraceStep();
            d.setStuckTicks(0);
            if (back != null) return back;
        }
        DragonHull.Dims dims = dims(d);
        Vec3 off = d.backingOff();
        if (off != null) {
            // it keeps its heading and slides out: a turn could swing its body back into what held it
            want = off;
            d.setDeltaMovement(off);
            d.setYRot(d.hullYaw());
            d.yRotA = 0.0F;
        }
        // the look-ahead first: it climbs, slows and turns before the wall (never in a charge: that is the players' bait;
        // nor in front of a tower it means to strike, or it lifts itself off the climber)
        else if (!d.isRamming() && !d.attacks().strikesTower()) want = steer(d, want, dims);
        float yaw = d.getYRot(), was = d.hullYaw();
        double reach = Math.max(dims.nose(), dims.length() - dims.nose()) + dims.width();
        AABB area = new AABB(d.getX() - reach, d.getY(), d.getZ() - reach, d.getX() + reach, d.getY() + dims.height(), d.getZ() + reach)
                .expandTowards(want).inflate(1.0);
        List<AABB> boxes = hull(d, d.getX(), d.getY(), d.getZ(), was), turned = yaw != was ? hull(d, d.getX(), d.getY(), d.getZ(), yaw) : boxes;
        // The body is long and thin, so most of that square is out of its way: only what this move can sweep over counts.
        List<AABB> swept = new ArrayList<>(boxes.size() * 2);
        for (AABB b : boxes) swept.add(b.expandTowards(want).inflate(0.1));
        if (turned != boxes) for (AABB b : turned) swept.add(b.expandTowards(want).inflate(0.1));
        List<VoxelShape> all = shapes(d, area, swept);
        // what it already overlaps never holds it (spawned inside, or the switch flipped on in flight): it can fly out
        List<VoxelShape> hits = new ArrayList<>(all.size());
        boolean caught = false;
        for (VoxelShape s : all) {
            boolean inside = false;
            for (AABB b : boxes)
                if (overlaps(b, s)) {
                    inside = true;
                    break;
                }
            if (inside) caught = true;
            else hits.add(s);
        }
        if (yaw != was) {
            if (overlaps(turned, hits)) {
                // the turn would swing its body into a wall: it keeps its heading this tick
                d.setYRot(was);
                d.yRotA = 0.0F;
            } else boxes = turned;
        }
        double dy = want.y, dx = want.x, dz = want.z;
        boolean hitY = false, hitX = false, hitZ = false;
        if (!hits.isEmpty()) {
            dy = clip(Direction.Axis.Y, boxes, hits, dy);
            hitY = dy != want.y;
            boxes = shift(boxes, 0, dy, 0);
            boolean xFirst = Math.abs(dx) >= Math.abs(dz);
            if (xFirst) {
                dx = clip(Direction.Axis.X, boxes, hits, dx);
                boxes = shift(boxes, dx, 0, 0);
                dz = clip(Direction.Axis.Z, boxes, hits, dz);
            } else {
                dz = clip(Direction.Axis.Z, boxes, hits, dz);
                boxes = shift(boxes, 0, 0, dz);
                dx = clip(Direction.Axis.X, boxes, hits, dx);
            }
            hitX = dx != want.x;
            hitZ = dz != want.z;
        }
        d.setHullYaw(d.getYRot());
        if (caught) d.forgetTrail();
        else if (d.getYRot() != was || dx * dx + dy * dy + dz * dz > 1.0E-4) d.leaves(was);
        Vec3 v = d.getDeltaMovement();
        if (hitX || hitY || hitZ) d.setDeltaMovement(hitX ? 0 : v.x, hitY ? 0 : v.y, hitZ ? 0 : v.z);
        if (off == null && (hitX || hitZ) && DragonHull.staggers(d.isRamming(), want.x, want.z, dx, dz, DragonCollisionConfig.staggerSpeed()))
            d.stagger(new Vec3(want.x, 0, want.z));
        // wedged: it backs off into open air; with none about it goes back the way it came; if that fails it climbs out, then slips through for a moment, so it is never trapped for good
        int stuck = DragonHull.stuckTicks(d.stuckTicks(), Math.hypot(want.x, want.z), Math.hypot(dx, dz), MIN_WANT);
        // A wall takes its speed each tick, so a dragon pressed against one never wants MIN_WANT again: held on the spot while
        // caught in blocks, or well short of where its phase is flying, counts as wedged too.
        if ((hitX || hitY || hitZ) && Math.abs(dx) + Math.abs(dy) + Math.abs(dz) < 0.02) {
            Vec3 to = d.getPhaseManager().getCurrentPhase().getFlyTargetLocation();
            if (caught || to != null && to.distanceToSqr(d.position()) > HELD_SHORT * HELD_SHORT) stuck = d.stuckTicks() + 1;
        }
        int unstick = DragonCollisionConfig.unstickTicks();
        if (stuck >= unstick * 2) {
            d.slipThrough(GHOST_TICKS);
            stuck = 0;
        } else if (off != null) {
            if (dx * dx + dy * dy + dz * dz < off.lengthSqr() / 4) d.backOff(Vec3.ZERO, 0); // something is in the way after all
        } else if (stuck >= DragonCollisionConfig.backOffAfter() && stuck % 10 == 0 && !d.isBound() && !d.isStaggered()
                && d.backOffsLately() < DragonCollisionConfig.backOffTries() && (backOff(d) || DragonCollisionConfig.backOffReach() > 0 && d.retrace(MIN_BACK_OFF))) {
            stuck = 0;
        } else if (stuck >= unstick && stuck % 10 == 0) {
            d.setDeltaMovement(d.getDeltaMovement().add(0, 0.35, 0));
        }
        d.setStuckTicks(stuck);
        return new Vec3(dx, dy, dz);
    }

    /** Sends it off the way with the most open air for its whole body, of those the nearest to where it is flying; false if it is shut in. */
    private static boolean backOff(ClusterDragon d) {
        int reach = DragonCollisionConfig.backOffReach(), best = 0, bearings = 16;
        Vec3 to = d.getPhaseManager().getCurrentPhase().getFlyTargetLocation(), go = null;
        Vec3 aim = to == null ? Vec3.ZERO : to.subtract(d.position()).normalize();
        for (int i = -1; i <= bearings; i++) { // straight up, all round, straight down
            double a = i * Math.PI * 2 / bearings;
            Vec3 way = i < 0 ? new Vec3(0, 1, 0) : i == bearings ? new Vec3(0, -1, 0) : new Vec3(Math.cos(a), 0, Math.sin(a));
            int clear = 0;
            while (clear < reach && !embeddedAfter(d, way.scale(clear + 1))) clear++;
            if (clear > best || clear == best && go != null && way.dot(aim) > go.dot(aim)) {
                best = clear;
                go = way;
            }
        }
        if (go == null || best < Math.min(MIN_BACK_OFF, reach)) return false;
        double speed = DragonCollisionConfig.backOffSpeed();
        d.backOff(go.scale(speed), (int) Math.ceil(best / speed) + 1); // its tick counts one off before the first move
        return true;
    }

    private static double clip(Direction.Axis axis, List<AABB> boxes, List<VoxelShape> shapes, double want) {
        double got = want;
        for (AABB b : boxes) {
            if (Math.abs(got) < 1.0E-7) return 0.0;
            got = Shapes.collide(axis, b, shapes, got);
        }
        return got;
    }

    private static List<AABB> shift(List<AABB> boxes, double x, double y, double z) {
        if (x == 0 && y == 0 && z == 0) return boxes;
        List<AABB> out = new ArrayList<>(boxes.size());
        for (AABB b : boxes) out.add(b.move(x, y, z));
        return out;
    }

    /** Its look-ahead this tick (public for tests): the probes' clear shares, nose / right / left / over. */
    public static double[] probe(ClusterDragon d, DragonHull.Dims dims) {
        double[] clear = {1, 1, 1, 1};
        int rays = DragonCollisionConfig.probeRays();
        if (rays <= 0) return clear;
        double s = d.renderScale();
        double len = DragonCollisionConfig.probeLength() * s;
        Vec3 v = d.getDeltaMovement();
        double[] h = DragonHull.probeHeading(v.x, v.z, d.getYRot(), 0.05);
        double span = (d.isTucked() ? DragonCollisionConfig.wingTuckSpan() : DragonCollisionConfig.wingSpan()) * s;
        double[][] from = DragonHull.probeOrigins(d.getX(), d.getY(), d.getZ(), d.getYRot(), dims, span, 2.0 * s, rays);
        for (int i = 0; i < from.length; i++) clear[i] = ray(d, from[i][0], from[i][1], from[i][2], h, len);
        double climb = DragonCollisionConfig.climbCheck() * s;
        if (clear[0] < 1.0 && climb > 0) clear[3] = ray(d, from[0][0], from[0][1] + climb, from[0][2], h, len);
        return clear;
    }

    /** The share of a probe's length that is clear (1 when it hits nothing, or would reach into chunks not loaded). */
    private static double ray(ClusterDragon d, double x, double y, double z, double[] h, double len) {
        Vec3 from = new Vec3(x, y, z), to = new Vec3(x + h[0] * len, y, z + h[1] * len);
        Level level = d.level();
        if (!level.isLoaded(BlockPos.containing(from)) || !level.isLoaded(BlockPos.containing(to))) return 1.0;
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, d));
        if (hit.getType() != HitResult.Type.BLOCK) return 1.0;
        BlockPos at = hit.getBlockPos();
        if (!solid(d, level.getBlockState(at), at)) return 1.0;
        return Math.min(1.0, hit.getLocation().distanceTo(from) / len);
    }

    private static Vec3 steer(ClusterDragon d, Vec3 want, DragonHull.Dims dims) {
        double[] c = probe(d, dims);
        DragonHull.Steer s = DragonHull.steer(c[0], c[1], c[2], c[3], DragonCollisionConfig.pullUp(), DragonCollisionConfig.brake(),
                DragonCollisionConfig.turnRate());
        d.setTucked(s.tuck());
        if (!s.any()) return want;
        if (s.turn() != 0) d.setYRot(net.minecraft.util.Mth.wrapDegrees(d.getYRot() + (float) s.turn()));
        double keep = 1.0 - s.brake();
        Vec3 v = d.getDeltaMovement();
        d.setDeltaMovement(v.x * keep, v.y + s.lift(), v.z * keep);
        return new Vec3(want.x * keep, want.y + s.lift(), want.z * keep);
    }
}
