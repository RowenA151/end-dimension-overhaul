package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The way out of a Lantern Hollow on foot (docs/21): a Driftvine down the middle of its flue to the garden. It hangs from
 * the crooked end of a chorus root that lies over the mouth from the lip, level with the land there, so whoever climbs up
 * steps off the vine onto the root and walks ashore. Set whole by the chunk the vine is in. Thread safe.
 */
final class FlueVine {
    private FlueVine() {}

    /** The farthest a root reaches from the lip to the vine, blocks: what the mouth's flare and its raggedness come to, within the next chunk ({@code REACH}). */
    private static final int LONGEST = 12, REACH = 16;

    /** Whether column (x, z) is the vine's or beside it: nothing of the garden grows there. */
    static boolean near(CaveSites.Site s, int x, int z) {
        return Math.abs(x - s.sx()) <= 1 && Math.abs(z - s.sz()) <= 1;
    }

    /** The root's way ashore: from the vine toward {@code dir}, {@code length} blocks to the land, whose top block is at {@code y}. */
    private record Root(Direction dir, int length, int y) {}

    static boolean place(WorldGenLevel level, CaveSites.Site s, RandomSource r) {
        Root root = null;
        // onto ground that leads well away from the mouth; where none does, onto a shelf of its slope
        for (int on = 8; on >= 3 && root == null; on -= 5)
            for (int turn = 0; turn < 4; turn++) {
                Root to = ashore(level, s, Direction.from2DDataValue((int) ((s.seed() >>> 7) + turn & 3)), on);
                if (to != null && (root == null || to.length < root.length)) root = to;
            }
        if (root == null) return false;
        BlockPos vine = new BlockPos(s.sx(), root.y, s.sz());
        int foot = root.y;
        // the floor, not the rim of the dome's roof beside a flue that comes down off its middle
        while (foot > s.floor() - 3 && !(foot <= s.floor() + CaveSites.Form.MAX_RISE + 2 && solid(level, vine.atY(foot)))) foot--;
        if (foot == s.floor() - 3) return false; // no floor under the flue
        Direction side = (s.seed() >>> 9 & 1) == 0 ? root.dir.getClockWise() : root.dir.getCounterClockWise();
        for (int i = 1; i < root.length; i++) {
            BlockPos at = vine.relative(root.dir, i);
            wood(level, at);
            if (i * 2 > root.length) wood(level, at.below()); // thicker toward the shore
            clear(level, at.above(1));
            clear(level, at.above(2));
        }
        // the crook: up beside the vine and over it, high enough to stand under
        wood(level, vine.relative(root.dir).relative(side));
        for (int up = 0; up <= 3; up++) wood(level, vine.relative(side).above(up));
        BlockPos hook = vine.above(3);
        level.setBlock(hook, ModChorusWood.CHORUS_WOOD.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        // through whatever ledge or root of the flue is in its way
        for (int y = hook.getY() - 1; y > foot; y--) level.setBlock(vine.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        Driftvine.hang(level, hook, hook.getY() - foot - 1, r);
        return true;
    }

    /** The land toward {@code dir}: the first ground past the mouth's slope that can be walked on over for {@code on} steps, or null. */
    @Nullable
    private static Root ashore(WorldGenLevel level, CaveSites.Site s, Direction dir, int on) {
        for (int i = 2; i <= LONGEST; i++) {
            int y = top(level, s, dir, i);
            if (y <= s.top() + 4) continue;
            boolean goes = true;
            for (int k = i + 1; k <= Math.min(i + on, REACH) && goes; k++) {
                int rise = top(level, s, dir, k) - top(level, s, dir, k - 1);
                goes = rise <= 1 && rise >= -2;
            }
            if (!goes) continue;
            for (int j = 1; j < i; j++) if (top(level, s, dir, j) > y) return null; // a hump before it
            return new Root(dir, i, y);
        }
        return null;
    }

    /** The ground's top block, under what has grown on it: a neighbour chunk that was dressed, saved and loaded again counts that as ground. */
    private static int top(WorldGenLevel level, CaveSites.Site s, Direction dir, int i) {
        int x = s.sx() + dir.getStepX() * i, z = s.sz() + dir.getStepZ() * i;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
        while (m.getY() > s.top() && (level.isEmptyBlock(m) || grown(level.getBlockState(m)))) m.move(Direction.DOWN);
        return m.getY();
    }

    private static boolean grown(BlockState b) {
        return b.is(Blocks.CHORUS_PLANT) || b.is(Blocks.CHORUS_FLOWER) || b.is(Blocks.VINE) || b.is(ModChorusWood.CHORUS_WOOD.get()) || b.is(ModChorus.DRIFTVINE.get());
    }

    private static boolean solid(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p).isSolidRender(level, p);
    }

    private static void wood(WorldGenLevel level, BlockPos p) {
        if (!solid(level, p)) level.setBlock(p, ModChorusWood.CHORUS_WOOD.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Room to walk: only what grew there goes. */
    private static void clear(WorldGenLevel level, BlockPos p) {
        if (grown(level.getBlockState(p))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
