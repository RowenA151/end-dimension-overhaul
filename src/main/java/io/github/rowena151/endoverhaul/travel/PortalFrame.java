package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.compat.EndRemastered;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * One End frame: a square opening of {@code size} (2 = a Threshold frame, 3 = a vanilla End portal frame) whose
 * north-west corner is {@code corner}, ringed by its frame blocks on the four sides (no corner blocks), all at one height.
 * Lighting fills every socket with an Eye and the opening with portal; arrivals stand on top of a frame block.
 */
public record PortalFrame(BlockPos corner, int size) {

    /** The ring: west column, east column, north row, south row, each running south / east. */
    public List<BlockPos> ring() {
        List<BlockPos> out = new ArrayList<>(4 * size);
        for (int i = 0; i < size; i++) out.add(corner.offset(-1, 0, i));
        for (int i = 0; i < size; i++) out.add(corner.offset(size, 0, i));
        for (int i = 0; i < size; i++) out.add(corner.offset(i, 0, -1));
        for (int i = 0; i < size; i++) out.add(corner.offset(i, 0, size));
        return out;
    }

    public List<BlockPos> opening() {
        List<BlockPos> out = new ArrayList<>(size * size);
        for (int dz = 0; dz < size; dz++)
            for (int dx = 0; dx < size; dx++) out.add(corner.offset(dx, 0, dz));
        return out;
    }

    /** Which side of the opening ring block {@code r} stands on (the way out, away from the opening). */
    public Direction side(BlockPos r) {
        if (r.getX() < corner.getX()) return Direction.WEST;
        if (r.getX() >= corner.getX() + size) return Direction.EAST;
        return r.getZ() < corner.getZ() ? Direction.NORTH : Direction.SOUTH;
    }

    private boolean threshold() {
        return size == 2;
    }

    public BlockState portalState() {
        return threshold() ? ModBlocks.THRESHOLD_PORTAL.get().defaultBlockState() : Blocks.END_PORTAL.defaultBlockState();
    }

    private boolean isPortal(BlockState s) {
        return threshold() ? s.is(ModBlocks.THRESHOLD_PORTAL.get()) : s.is(Blocks.END_PORTAL);
    }

    private boolean isFrame(BlockState s) {
        return threshold() ? s.is(ModBlocks.THRESHOLD_FRAME.get()) : vanillaFrame(s);
    }

    /** Vanilla's frame block, or the one End Remastered swaps in when it takes one of that mod's eyes. */
    private static boolean vanillaFrame(BlockState s) {
        return s.is(Blocks.END_PORTAL_FRAME) || EndRemastered.isPortalFrame(s);
    }

    /** A vanilla frame block for ring position {@code r}, its Eye in and facing the opening (vanilla's pattern needs that). */
    public BlockState litFrameState(BlockPos r) {
        if (threshold())
            return ModBlocks.THRESHOLD_FRAME.get().defaultBlockState().setValue(ThresholdFrameBlock.SOCKET, true).setValue(ThresholdFrameBlock.EYE, true);
        return Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, side(r).getOpposite())
                .setValue(EndPortalFrameBlock.HAS_EYE, true);
    }

    /** Whether every ring block is this frame's kind. */
    public boolean complete(Level level) {
        for (BlockPos r : ring()) if (!isFrame(level.getBlockState(r))) return false;
        return true;
    }

    public boolean lit(Level level) {
        for (BlockPos o : opening()) if (!isPortal(level.getBlockState(o))) return false;
        return true;
    }

    /**
     * Lights the frame, Eyes or not: every socket gets its Eye and the whole opening fills with portal. An opening holding
     * anything but air or other replaceable blocks is not lit. Returns whether anything changed.
     */
    public boolean light(Level level) {
        // An opening someone has filled (a chest, a wall) is left alone: the frame stays dark rather than eat it.
        for (BlockPos o : opening()) {
            BlockState s = level.getBlockState(o);
            if (!isPortal(s) && !s.canBeReplaced()) return false;
        }
        boolean changed = false;
        // With End Remastered an empty socket of ours fills with one of its eyes, never an Eye of Ender.
        List<net.minecraft.world.item.Item> others = new ArrayList<>();
        if (threshold() && EndRemastered.active()) {
            var held = ThresholdFrameBlock.otherEyes(level, ring());
            others.addAll(EndRemastered.pick(EndRemastered.kinds(), corner.asLong()));
            others.removeIf(i -> held.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i)));
        }
        int next = 0;
        for (BlockPos r : ring()) {
            BlockState s = level.getBlockState(r);
            if (threshold()) {
                if (!s.getValue(ThresholdFrameBlock.SOCKET) || s.getValue(ThresholdFrameBlock.EYE)) continue;
                ThresholdFrameBlock.putEye(level, r, s, next < others.size() ? others.get(next++) : null, Block.UPDATE_CLIENTS);
                changed = true;
                continue;
            }
            BlockState eyed = s.setValue(EndPortalFrameBlock.HAS_EYE, true);
            if (eyed != s) {
                level.setBlock(r, eyed, Block.UPDATE_CLIENTS);
                changed = true;
            }
        }
        for (BlockPos o : opening())
            if (!isPortal(level.getBlockState(o))) {
                level.setBlock(o, portalState(), Block.UPDATE_CLIENTS);
                changed = true;
            }
        if (changed) level.playSound(null, corner, ModSounds.THRESHOLD_FRAME_LIGHT.get(), SoundSource.BLOCKS, 1.0F, threshold() ? 1.2F : 1.0F);
        return changed;
    }

    /**
     * Where to stand on top of a frame block, with two clear blocks over it: the ring block nearest {@code prefer},
     * never in the opening or a wall. Null if every ring block is covered.
     */
    @Nullable
    public BlockPos standOn(Level level, BlockPos prefer) {
        List<BlockPos> ring = new ArrayList<>(ring());
        ring.sort(Comparator.comparingDouble(r -> sq(r.getX() - prefer.getX()) + sq(r.getZ() - prefer.getZ())));
        for (BlockPos r : ring) {
            if (!isFrame(level.getBlockState(r))) continue;
            if (clear(level, r.above()) && clear(level, r.above(2))) return r;
        }
        return null;
    }

    /** The feet position for standing on frame block {@code r}: on its top (an Eye's top included), facing away. */
    public static Vec3 feet(BlockPos r) {
        return new Vec3(r.getX() + 0.5, r.getY() + 1.0, r.getZ() + 0.5);
    }

    private static boolean clear(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty()
                && !(s.getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock);
    }

    private static double sq(double v) {
        return v * v;
    }

    /** The frame that block {@code p} (a frame block or a portal block in an opening) belongs to, or null. */
    @Nullable
    public static PortalFrame at(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        int size;
        if (s.is(ModBlocks.THRESHOLD_FRAME.get()) || s.is(ModBlocks.THRESHOLD_PORTAL.get())) size = 2;
        else if (vanillaFrame(s) || s.is(Blocks.END_PORTAL)) size = 3;
        else return null;
        if (s.getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock) {
            BlockPos.MutableBlockPos c = p.mutable();
            for (int i = 0; i < size && level.getBlockState(c.west()).is(s.getBlock()); i++) c.move(Direction.WEST);
            for (int i = 0; i < size && level.getBlockState(c.north()).is(s.getBlock()); i++) c.move(Direction.NORTH);
            PortalFrame f = new PortalFrame(c.immutable(), size);
            return f.complete(level) ? f : null;
        }
        for (int dx = -size; dx <= 1; dx++)
            for (int dz = -size; dz <= 1; dz++) {
                PortalFrame f = new PortalFrame(p.offset(dx, 0, dz), size);
                if (f.ring().contains(p) && f.complete(level)) return f;
            }
        return null;
    }

    /**
     * The complete frame (either size, lit or not) nearest (x, z) within {@code radius} blocks, at any height inside
     * {@code yRange} (null: any). Loads the chunks it looks through.
     */
    @Nullable
    public static PortalFrame find(ServerLevel level, int x, int z, int radius, @Nullable BoundingBox yRange) {
        if (radius < 0) return null;
        List<BlockPos> hits = new ArrayList<>();
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++)
            for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
                ChunkAccess c = level.getChunk(cx, cz, ChunkStatus.FULL, true);
                LevelChunkSection[] sections = c.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection sec = sections[i];
                    if (sec.hasOnlyAir() || !sec.maybeHas(PortalFrame::frameBlock)) continue;
                    int baseY = c.getSectionYFromSectionIndex(i) << 4;
                    for (int ly = 0; ly < 16; ly++) {
                        int y = baseY + ly;
                        if (yRange != null && (y < yRange.minY() || y > yRange.maxY())) continue;
                        for (int lx = 0; lx < 16; lx++)
                            for (int lz = 0; lz < 16; lz++) {
                                if (!frameBlock(sec.getBlockState(lx, ly, lz))) continue;
                                int px = (cx << 4) + lx, pz = (cz << 4) + lz;
                                if (sq(px - x) + sq(pz - z) <= (double) radius * radius) hits.add(new BlockPos(px, y, pz));
                            }
                    }
                }
            }
        hits.sort(Comparator.comparingDouble(h -> sq(h.getX() - x) + sq(h.getZ() - z)));
        int tried = 0;
        for (BlockPos h : hits) {
            PortalFrame f = at(level, h);
            if (f != null) return f;
            if (++tried > 64) break; // a heap of loose frame blocks: give up rather than test them all
        }
        return null;
    }

    public static boolean frameBlock(BlockState s) {
        return s.is(ModBlocks.THRESHOLD_FRAME.get()) || vanillaFrame(s);
    }
}
