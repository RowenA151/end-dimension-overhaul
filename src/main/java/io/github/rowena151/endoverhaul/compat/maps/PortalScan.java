package io.github.rowena151.endoverhaul.compat.maps;

import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.block.ThresholdPortalBlock;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One look round a player for portals. Reads loaded chunks only, and skips any section whose palette holds no portal
 * block, so a look at ordinary ground costs a few palette checks.
 *
 * @param portals every portal standing in {@code box}, by its marked position (the middle of its opening)
 * @param seen    the positions of those the player sees (or stands beside)
 * @param box     the blocks fully looked at: a mark inside it with no portal in {@code portals} is out of date
 */
public record PortalScan(Map<BlockPos, Portal> portals, Set<BlockPos> seen, BoundingBox box) {
    public record Portal(PortalKind kind, BlockPos pos, Component name) {}

    /** No opening is wider: a stronghold's is 3x3, a cold doorway a few blocks. */
    private static final int MAX_CELLS = 64, EDGE = 4;

    public static PortalScan around(ServerPlayer player, int sight, int close) {
        ServerLevel level = player.serverLevel();
        BlockPos at = player.blockPosition();
        int reach = sight + EDGE;
        Map<BlockPos, Portal> portals = new HashMap<>();
        Set<BlockPos> seen = new HashSet<>(), visited = new HashSet<>();
        BoundingBox box = new BoundingBox(at).inflatedBy(sight);
        // The Lattice and its cold pockets are passages, not places on a map.
        if (level.dimension() == ModLattice.LATTICE || level.dimension() == ModDeadLattice.DEAD_LATTICE)
            return new PortalScan(portals, seen, box);
        for (int cx = at.getX() - reach >> 4; cx <= at.getX() + reach >> 4; cx++)
            for (int cz = at.getZ() - reach >> 4; cz <= at.getZ() + reach >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    // Unloaded ground says nothing about the marks on it.
                    box = null;
                    continue;
                }
                for (int sy = Math.max(level.getMinSection(), at.getY() - reach >> 4); sy <= Math.min(level.getMaxSection() - 1, at.getY() + reach >> 4); sy++) {
                    LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir() || !section.maybeHas(PortalScan::marked)) continue;
                    BlockPos corner = SectionPos.of(cx, sy, cz).origin();
                    for (int i = 0; i < 4096; i++) {
                        int x = i & 15, y = i >> 8, z = i >> 4 & 15;
                        if (!marked(section.getBlockState(x, y, z))) continue;
                        BlockPos cell = corner.offset(x, y, z);
                        if (visited.contains(cell)) continue;
                        Portal p = portal(level, cell, visited);
                        if (p == null) continue;
                        portals.put(p.pos(), p);
                        if (sees(level, player, p.pos(), sight, close)) seen.add(p.pos());
                    }
                }
            }
        return new PortalScan(portals, seen, box);
    }

    /** Whether a mark at {@code pos} was looked at, so its absence from {@link #portals} means the portal is gone. */
    public boolean covers(BlockPos pos) {
        return box != null && box.isInside(pos);
    }

    private static boolean marked(BlockState s) {
        return s.is(ModRift.RIFT_GATE.get()) || s.getBlock() instanceof EndPortalBlock || s.is(ModDeadLattice.DEAD_PORTAL.get())
                || s.is(io.github.rowena151.endoverhaul.registry.ModStray.STRAY_DOOR.get())
                || s.is(ModFirst.WELL_HEART.get());
    }

    /** The portal whose opening holds {@code cell}, or null when part of it is not loaded. Its cells join {@code visited}. */
    @Nullable
    private static Portal portal(ServerLevel level, BlockPos cell, Set<BlockPos> visited) {
        BlockState state = level.getBlockState(cell);
        Block block = state.getBlock();
        if (state.is(ModRift.RIFT_GATE.get())) return gate(level, cell, state);
        if (state.is(ModFirst.WELL_HEART.get())) return new Portal(PortalKind.VOID_WELL, cell, name("void_well"));
        BlockPos min = cell, max = cell;
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(cell);
        visited.add(cell);
        boolean whole = true;
        for (int n = 0; !open.isEmpty() && n < MAX_CELLS; n++) {
            BlockPos p = open.poll();
            min = BlockPos.min(min, p);
            max = BlockPos.max(max, p);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (visited.contains(q)) continue;
                if (!ready(level, q)) whole = false;
                else if (level.getBlockState(q).is(block)) {
                    visited.add(q);
                    open.add(q);
                }
            }
        }
        if (!whole) return null;
        BlockPos middle = new BlockPos(Math.floorDiv(min.getX() + max.getX(), 2), min.getY(), Math.floorDiv(min.getZ() + max.getZ(), 2));
        PortalKind kind = block instanceof ThresholdPortalBlock ? PortalKind.THRESHOLD_PORTAL
                : block instanceof EndPortalBlock ? PortalKind.EYRIE_PORTAL
                : block instanceof io.github.rowena151.endoverhaul.stray.StrayDoorBlock ? PortalKind.STRAY_DOORWAY : PortalKind.COLD_DOORWAY;
        return new Portal(kind, middle, name(kind.id()));
    }

    private static Portal gate(ServerLevel level, BlockPos pos, BlockState state) {
        boolean chained = state.getValue(RiftGateBlock.CHAINED);
        String to = "rift_gate";
        boolean dragon = false;
        if (level.getBlockEntity(pos) instanceof RiftGateBlockEntity be && be.pair() != null) {
            if (be.lattice() != null) {
                dragon = be.side() == RiftNetwork.SATELLITE_SIDE;
                to = dragon ? "gate.dragon" : "gate.back";
            } else if (be.extra() != null) {
                // A pair no one has touched yet is not in the registry; its ref still says where world gen led it.
                boolean known = RiftRegistry.network(level.getServer()).pair(be.pair()).isPresent();
                String leads = known ? RiftGates.leads(level.getServer(), new RiftGates.Ref(be.pair(), be.side()))
                        : RiftGates.leads(level.getServer(), be.extra(), be.side());
                if (leads != null) to = "gate." + (leads.endsWith("back") ? "back" : leads);
            }
        }
        return new Portal(chained ? PortalKind.CHAINED_RIFT_GATE : dragon ? PortalKind.DRAGON_GATE : PortalKind.RIFT_GATE, pos, name(to));
    }

    private static Component name(String key) {
        return Component.translatable("map.endoverhaul." + key);
    }

    /** Whether a block can be read at once. {@code isLoaded} also says yes to a chunk that is still generating. */
    private static boolean ready(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    private static boolean sees(ServerLevel level, ServerPlayer player, BlockPos pos, int sight, int close) {
        Vec3 eye = player.getEyePosition(), to = new Vec3(pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5);
        double d = eye.distanceToSqr(to);
        if (d <= (double) close * close) return true;
        if (d > (double) sight * sight) return false;
        // The ray crosses no chunk outside this rectangle; one still generating would be waited for.
        BlockPos from = BlockPos.containing(eye);
        for (int cx = Math.min(from.getX(), pos.getX()) >> 4; cx <= Math.max(from.getX(), pos.getX()) >> 4; cx++)
            for (int cz = Math.min(from.getZ(), pos.getZ()) >> 4; cz <= Math.max(from.getZ(), pos.getZ()) >> 4; cz++)
                if (level.getChunkSource().getChunkNow(cx, cz) == null) return false;
        BlockHitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }
}
