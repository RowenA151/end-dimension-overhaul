package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.dungeon.HallsPurpose;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a trial dungeon's use left in the walls of its passages (docs/23), so that a crypt's reads as a crypt before its first room:
 * places let into both walls, two blocks long, between one lamp and the next.
 */
final class HallsPassage {
    /** How high a crypt's places and a warren's are cut. */
    private static final int PLACE = 3, SCALE = 4;

    private final TrialHallsPiece p;
    /** The wall it is cut in, and the first of its two cells along the way. */
    private final int s, v, f;

    private HallsPassage(TrialHallsPiece p, int s, int v) {
        this.p = p;
        this.s = s;
        this.v = v;
        this.f = p.floor(0, v);
    }

    /** Both walls of a level passage. */
    static void line(TrialHallsPiece p) {
        int high = p.purpose == HallsPurpose.BIERS ? PLACE : p.purpose == HallsPurpose.TUNING ? SCALE : 0;
        if (high == 0) return;
        for (int v = 1; v + 1 < p.room.len(); v += 3) for (int s = -1; s <= 1; s += 2) {
            HallsPassage at = new HallsPassage(p, s, v);
            if (!at.clear(high)) continue;
            if (high == PLACE) at.place();
            else at.scale();
        }
    }

    /** Whether nothing open lies in or close behind this stretch of wall. */
    private boolean clear(int high) {
        for (int i = -1; i <= 2; i++) for (int y = 0; y <= high + 1; y++) for (int o = 0; o <= 2; o++)
            if (p.inside((2 + o) * s, f + y, v + i)) return false;
        return true;
    }

    private void set(int i, int y, BlockState b) {
        p.set(2 * s, f + y, v + i, b);
    }

    /** Opens the wall here, with a back to it. */
    private void cut(int high) {
        for (int i = 0; i <= 1; i++) for (int y = 1; y <= high; y++) {
            set(i, y, RuinBuild.AIR);
            p.set(3 * s, f + y, v + i, y <= 2 ? p.look.dado() : p.wall(3 * s, f + y, v + i));
        }
    }

    /** A place for one of those who had set: laid under a dark lid with the head toward the way in, walled up, or never needed. */
    private void place() {
        double what = p.roll(2 * s, f, v, 140);
        if (what < 0.2) { // walled up, with pale stone where the head is
            for (int i = 0; i <= 1; i++) for (int y = 1; y <= PLACE; y++) set(i, y, p.roll(2 * s, f + y, v + i, 141) < 0.4 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState());
            set(0, 2, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            return;
        }
        cut(PLACE);
        for (int i = 0; i <= 1; i++) set(i, PLACE, RuinBuild.stair(p.look.stairs(), i == 0 ? Direction.NORTH : Direction.SOUTH, true));
        if (what > 0.72) {
            for (int i = 0; i <= 1; i++) set(i, 1, RuinBuild.slab(Blocks.END_STONE_BRICK_SLAB, false));
            return;
        }
        for (int i = 0; i <= 1; i++) {
            set(i, 1, i == 0 ? ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState());
            set(i, 2, RuinBuild.slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        }
    }

    /** Two bars of a scale that climbs along the way, the same on both walls, crystal grown on their ends; a cracked one was cut down and left to grow again. */
    private void scale() {
        cut(SCALE);
        for (int i = 0; i <= 1; i++) {
            int n = Math.min(SCALE - 1, (v / 3) * 2 + i + 1);
            boolean cracked = p.roll(2 * s, f, v + i, 142) < 0.15;
            for (int y = 1; y <= (cracked ? 1 : n); y++) set(i, y, Blocks.AMETHYST_BLOCK.defaultBlockState());
            set(i, (cracked ? 1 : n) + 1, (cracked ? Blocks.MEDIUM_AMETHYST_BUD : Blocks.AMETHYST_CLUSTER).defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
        }
    }
}
