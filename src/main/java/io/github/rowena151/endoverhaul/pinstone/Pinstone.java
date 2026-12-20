package io.github.rowena151.endoverhaul.pinstone;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Pinstone's field (docs/19): nothing teleports within {@code pinstone.radius} blocks of a Pinstone block whose field is
 * on, in or out. It is the Pinned effect of the Pinning enchantment as a field round a block, and it is checked the
 * same way: on NeoForge's teleport event (Endermen, Aberrants and Shulkers through their own teleport, ender pearls,
 * and every chorus fruit, vanilla or the mod's). The /tp and /spreadplayers commands are not teleports in this sense,
 * nor are portals, Rift Gates (a pearl on a gate frame is the door and never reaches this event), void tears or the
 * dimension potions: they do not fire it.
 * <p>
 * The lookup is the chunk's own block palette: a section whose palette holds no Pinstone with its field on is skipped
 * without a look at its blocks, so a check costs a few palette scans unless Pinstone is really near. This is the
 * per-chunk index the design asks for, kept by the game itself (it also sees Pinstone placed by world gen, moved by
 * pistons or blown up, which a separate saved index would have to track). Loaded chunks only: nothing loads a chunk.
 */
public final class Pinstone {
    private Pinstone() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Pinstone::teleport);
        NeoForge.EVENT_BUS.addListener(Pinstone::knockBack);
    }

    /** The nearest Pinstone block with its field on within the field radius of (x, y, z), or null. */
    @Nullable
    public static BlockPos nearest(Level level, double x, double y, double z) {
        return find(level, x, y, z, false);
    }

    /** As {@link #nearest}; with {@code any} true it stops at the first block in range, not the nearest. */
    @Nullable
    private static BlockPos find(Level level, double x, double y, double z, boolean any) {
        int r = EndOverhaulConfig.pinstoneRadius();
        if (r <= 0) return null;
        double rr = (double) r * r;
        int x0 = (int) Math.floor(x - r), x1 = (int) Math.floor(x + r);
        int y0 = Math.max(level.getMinBuildHeight(), (int) Math.floor(y - r)), y1 = Math.min(level.getMaxBuildHeight() - 1, (int) Math.floor(y + r));
        int z0 = (int) Math.floor(z - r), z1 = (int) Math.floor(z + r);
        if (y0 > y1) return null;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int sy = y0 >> 4; sy <= y1 >> 4; sy++) {
                    int idx = chunk.getSectionIndexFromSectionY(sy);
                    if (idx < 0 || idx >= chunk.getSectionsCount()) continue;
                    LevelChunkSection sec = chunk.getSection(idx);
                    if (sec.hasOnlyAir() || !sec.maybeHas(PinstoneBlock::active)) continue;
                    int bx0 = Math.max(x0, cx << 4), bx1 = Math.min(x1, (cx << 4) + 15);
                    int by0 = Math.max(y0, sy << 4), by1 = Math.min(y1, (sy << 4) + 15);
                    int bz0 = Math.max(z0, cz << 4), bz1 = Math.min(z1, (cz << 4) + 15);
                    for (int bx = bx0; bx <= bx1; bx++)
                        for (int by = by0; by <= by1; by++)
                            for (int bz = bz0; bz <= bz1; bz++) {
                                if (!PinstoneBlock.active(sec.getBlockState(bx & 15, by & 15, bz & 15))) continue;
                                double d = PinstoneMath.distSqrToBlock(x, y, z, bx, by, bz);
                                if (d <= rr && d < bestD) {
                                    bestD = d;
                                    best = new BlockPos(bx, by, bz);
                                    if (any) return best;
                                }
                            }
                }
            }
        return best;
    }

    /** Whether (x, y, z) lies in a Pinstone field. */
    public static boolean pinned(Level level, double x, double y, double z) {
        return find(level, x, y, z, true) != null;
    }

    public static boolean pinned(Level level, Vec3 at) {
        return pinned(level, at.x, at.y, at.z);
    }

    /** Whether {@code e} stands in a Pinstone field (measured at the middle of its body). */
    public static boolean pinned(Entity e) {
        double x = e.getX(), y = e.getY() + e.getBbHeight() * 0.5, z = e.getZ();
        Level level = e.level();
        // An Enderman hit by an arrow tries its teleport up to 64 times in one tick, each a teleport event: the last
        // hit is kept and, while the same entity is still at the same spot, checked again with one block read (the
        // block it found must still be an active Pinstone; its distance is unchanged). Server thread only; a miss is
        // never kept, so a block placed or switched on is seen at once.
        boolean cache = level instanceof net.minecraft.server.level.ServerLevel sl && sl.getServer().isSameThread();
        if (cache && lastHit != null && lastLevel.get() == level && lastEntity == e.getId() && lastX == x && lastY == y && lastZ == z && lastR == EndOverhaulConfig.pinstoneRadius()
                && activeAt(level, lastHit))
            return true;
        BlockPos hit = find(level, x, y, z, true);
        if (cache) {
            lastLevel = new java.lang.ref.WeakReference<>(hit == null ? null : level);
            lastHit = hit;
            lastEntity = e.getId();
            lastX = x;
            lastY = y;
            lastZ = z;
            lastR = EndOverhaulConfig.pinstoneRadius();
        }
        return hit != null;
    }

    /** Whether the block at {@code pos} is an active Pinstone, without loading its chunk. */
    private static boolean activeAt(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && PinstoneBlock.active(chunk.getBlockState(pos));
    }

    /** The last {@link #pinned(Entity)} hit (server thread only). */
    private static java.lang.ref.WeakReference<Level> lastLevel = new java.lang.ref.WeakReference<>(null);
    @Nullable private static BlockPos lastHit;
    private static int lastEntity, lastR;
    private static double lastX, lastY, lastZ;

    private static void teleport(EntityTeleportEvent e) {
        if (e.isCanceled() || e instanceof EntityTeleportEvent.TeleportCommand || e instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        Entity who = e.getEntity();
        // Out of a field, or into one from outside: a thrown pearl lands and its thrower stays.
        if (pinned(who) || pinned(who.level(), e.getTargetX(), e.getTargetY() + who.getBbHeight() * 0.5, e.getTargetZ())) e.setCanceled(true);
    }

    /** A Tear Cube's shove does nothing to someone standing in a field (a safe floor at an edge). */
    private static void knockBack(LivingKnockBackEvent e) {
        LivingEntity target = e.getEntity();
        if (!(target.getLastHurtByMob() instanceof io.github.rowena151.endoverhaul.pond.TearCube)) return;
        if (target.getLastHurtByMobTimestamp() != target.tickCount) return;
        if (pinned(target)) e.setCanceled(true);
    }
}
