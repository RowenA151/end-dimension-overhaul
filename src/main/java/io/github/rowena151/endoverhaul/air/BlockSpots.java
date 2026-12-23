package io.github.rowena151.endoverhaul.air;

import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Where the blocks of a few kinds lie round a point: how many, and some of them to pick from. It is what lets a place's
 * air come from its blocks and not its biome (docs/THEME.md): {@code client/BlockAir} asks it where the caps, pools and
 * crystals near the camera are. It looks through a box of {@value #SIDE} chunk sections a side, a few sections a tick
 * (new ones first, then round and round), and passes over a section whose palette holds none, so a lone block costs
 * next to nothing and nothing needs a block entity or a tick of its own. One thread only.
 */
public final class BlockSpots {
    public static final int SIDE = 5;
    private static final int CELLS = SIDE * SIDE * SIDE, KEEP = 16;
    /** The box's sections from the middle out, so what is closest is known first. */
    private static final int[][] ORDER = new int[CELLS][];

    static {
        int n = 0, h = SIDE / 2;
        for (int x = -h; x <= h; x++)
            for (int y = -h; y <= h; y++)
                for (int z = -h; z <= h; z++) ORDER[n++] = new int[] {x, y, z};
        Arrays.sort(ORDER, Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1] + o[2] * o[2]));
    }

    /** One section as last looked at: for each kind how many blocks, the middle of them, and up to {@link #KEEP} of them. */
    private static final class Cell {
        long key;
        boolean known, any;
        final int[] count;
        final double[] mid;
        final short[] spots;

        Cell(int kinds) {
            count = new int[kinds];
            mid = new double[kinds * 3];
            spots = new short[kinds * KEEP];
        }
    }

    private final List<Predicate<BlockState>> kinds;
    private final Reference2IntOpenHashMap<BlockState> masks = new Reference2IntOpenHashMap<>();
    private final Cell[] cells = new Cell[CELLS];
    private final RandomSource random = RandomSource.create();
    private int next;

    public BlockSpots(List<Predicate<BlockState>> kinds) {
        if (kinds.size() > 31) throw new IllegalArgumentException("at most 31 kinds");
        this.kinds = List.copyOf(kinds);
        masks.defaultReturnValue(-1);
        for (int i = 0; i < CELLS; i++) cells[i] = new Cell(kinds.size());
    }

    /** Forget everything (another level). */
    public void clear() {
        for (Cell c : cells) c.known = c.any = false;
    }

    private int mask(BlockState s) {
        int m = masks.getInt(s);
        if (m >= 0) return m;
        m = 0;
        for (int k = 0; k < kinds.size(); k++) if (kinds.get(k).test(s)) m |= 1 << k;
        masks.put(s, m);
        return m;
    }

    private Cell cell(int sx, int sy, int sz) {
        return cells[(Math.floorMod(sx, SIDE) * SIDE + Math.floorMod(sy, SIDE)) * SIDE + Math.floorMod(sz, SIDE)];
    }

    /** Looks through up to {@code sections} sections of the box round {@code at}: those not seen yet, else the ones seen longest ago. */
    public void step(Level level, BlockPos at, int sections) {
        int cx = at.getX() >> 4, cy = at.getY() >> 4, cz = at.getZ() >> 4, left = sections;
        for (int i = 0; i < CELLS && left > 0; i++) {
            int[] o = ORDER[i];
            Cell c = cell(cx + o[0], cy + o[1], cz + o[2]);
            long key = SectionPos.asLong(cx + o[0], cy + o[1], cz + o[2]);
            if (c.known && c.key == key) continue;
            look(level, c, key);
            left--;
        }
        for (; left > 0; left--) {
            int[] o = ORDER[next = (next + 1) % CELLS];
            look(level, cell(cx + o[0], cy + o[1], cz + o[2]), SectionPos.asLong(cx + o[0], cy + o[1], cz + o[2]));
        }
    }

    private void look(Level level, Cell c, long key) {
        c.key = key;
        c.known = true;
        c.any = false;
        Arrays.fill(c.count, 0);
        int sx = SectionPos.x(key), sy = SectionPos.y(key), sz = SectionPos.z(key);
        LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
        int at = chunk == null ? -1 : chunk.getSectionIndexFromSectionY(sy);
        if (at < 0 || at >= chunk.getSectionsCount()) return;
        LevelChunkSection section = chunk.getSection(at);
        if (section.hasOnlyAir() || !section.maybeHas(s -> mask(s) != 0)) return;
        Arrays.fill(c.mid, 0);
        for (int y = 0; y < 16; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    int m = mask(section.getBlockState(x, y, z));
                    for (; m != 0; m &= m - 1) {
                        int k = Integer.numberOfTrailingZeros(m), n = c.count[k]++, slot = n < KEEP ? n : random.nextInt(n + 1);
                        if (slot < KEEP) c.spots[k * KEEP + slot] = (short) (y << 8 | z << 4 | x); // each block has an equal chance to be kept
                        c.mid[k * 3] += x;
                        c.mid[k * 3 + 1] += y;
                        c.mid[k * 3 + 2] += z;
                        c.any = true;
                    }
                }
        for (int k = 0; k < c.count.length; k++) {
            if (c.count[k] == 0) continue;
            c.mid[k * 3] = (sx << 4) + 0.5 + c.mid[k * 3] / c.count[k];
            c.mid[k * 3 + 1] = (sy << 4) + 0.5 + c.mid[k * 3 + 1] / c.count[k];
            c.mid[k * 3 + 2] = (sz << 4) + 0.5 + c.mid[k * 3 + 2] / c.count[k];
        }
    }

    private boolean live(Cell c, int cx, int cy, int cz) {
        int h = SIDE / 2;
        return c.known && c.any && Math.abs(SectionPos.x(c.key) - cx) <= h && Math.abs(SectionPos.y(c.key) - cy) <= h && Math.abs(SectionPos.z(c.key) - cz) <= h;
    }

    private static double away(Cell c, int kind, double x, double y, double z) {
        double dx = c.mid[kind * 3] - x, dy = c.mid[kind * 3 + 1] - y, dz = c.mid[kind * 3 + 2] - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** How many blocks of a kind are near (x, y, z), each counting less the further off it is, to nothing at {@code reach}. */
    public double near(int kind, double x, double y, double z, double reach) {
        int cx = (int) Math.floor(x) >> 4, cy = (int) Math.floor(y) >> 4, cz = (int) Math.floor(z) >> 4;
        double sum = 0;
        for (Cell c : cells)
            if (live(c, cx, cy, cz) && c.count[kind] > 0) sum += c.count[kind] * Math.max(0, 1 - away(c, kind, x, y, z) / reach);
        return sum;
    }

    /**
     * Sets {@code out} to one of the blocks of a kind within {@code range} of (x, y, z), each about as likely as the next.
     * False if there is none, or the one picked has just gone: then there is simply nothing this time.
     */
    public boolean pick(int kind, Level level, RandomSource r, double x, double y, double z, double range, BlockPos.MutableBlockPos out) {
        int cx = (int) Math.floor(x) >> 4, cy = (int) Math.floor(y) >> 4, cz = (int) Math.floor(z) >> 4, total = 0;
        for (Cell c : cells) if (live(c, cx, cy, cz) && c.count[kind] > 0 && away(c, kind, x, y, z) <= range + 8) total += c.count[kind];
        if (total == 0) return false;
        int n = r.nextInt(total);
        for (Cell c : cells) {
            if (!live(c, cx, cy, cz) || c.count[kind] == 0 || away(c, kind, x, y, z) > range + 8 || (n -= c.count[kind]) >= 0) continue;
            int s = c.spots[kind * KEEP + r.nextInt(Math.min(KEEP, c.count[kind]))];
            out.set((SectionPos.x(c.key) << 4) + (s & 15), (SectionPos.y(c.key) << 4) + (s >> 8 & 15), (SectionPos.z(c.key) << 4) + (s >> 4 & 15));
            return out.distToCenterSqr(x, y, z) <= range * range && (mask(level.getBlockState(out)) >> kind & 1) != 0;
        }
        return false;
    }
}
