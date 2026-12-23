package io.github.rowena151.endoverhaul.structure;

import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.OX;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.OZ;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.PX;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.PY;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.PZ;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.ROCK;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.U0;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.U1;
import static io.github.rowena151.endoverhaul.structure.SpireCanvas.*;

import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Eyrie Spire's dressing (Round 3): the half-step stair round the lower room, End-native rooms (a breath-vent
 * rosette and a Cracked Vault cache at the foot, the open mid floor with the lift pad, the keeper's eyrie under the horn
 * with its mural of the First, the vault pod), the chorus climbing the wall and bursting from the break, and the
 * Roost's growth on its rock. No chests, barrels, lecterns, bookshelves, carpets, candles, banners or Overworld wood.
 */
final class SpireDressing {
    private SpireDressing() {}

    /** The lower room's outer ring, counter-clockwise from east (22.5 degrees apart, each next to the one before). */
    static final int[][] RING = {{3, 0}, {3, 1}, {2, 2}, {1, 3}, {0, 3}, {-1, 3}, {-2, 2}, {-3, 1}, {-3, 0}, {-3, -1}, {-2, -2}, {-1, -3},
            {0, -3}, {1, -3}, {2, -2}, {3, -1}};
    /** Where the stair starts on the ring, how many half steps it takes from the lower floor (y 4) to the mid floor (y 10). */
    static final int STAIR_START = 7, STAIR_STEPS = 12;

    static int[] step(int i) {
        return RING[(STAIR_START + i) % RING.length];
    }

    /** Chorus up the base and bursting from the break, between the ribs; where differs by variant. */
    static void chorus(SpireCanvas b) {
        double[][] base = {{100, 185, 345}, {95, 190, 0}, {80, 180, 355}}, top = {{110, 300}, {20, 250}, {60, 200}};
        int i = 0;
        for (double a : base[b.variant]) {
            double r = SpireForm.lowerR(4) + 1.3;
            int x = (int) Math.round(Math.cos(Math.toRadians(a)) * r), z = (int) Math.round(Math.sin(Math.toRadians(a)) * r);
            grow(b, x, SpireForm.lowerTopAt(b, x, z) + 1, z, 3 + i++ % 3, toward(Integer.signum(x) * (Math.abs(x) >= Math.abs(z) ? 1 : 0), Integer.signum(z) * (Math.abs(z) > Math.abs(x) ? 1 : 0)));
        }
        for (double a : top[b.variant]) {
            int x = (int) Math.round(Math.cos(Math.toRadians(a)) * 4), z = (int) Math.round(Math.sin(Math.toRadians(a)) * 4);
            int y = SpireForm.lowerTopAt(b, x, z);
            if (y >= 12) grow(b, x, y + 1, z, 2 + i++ % 2, toward(Integer.signum(x) * (Math.abs(x) >= Math.abs(z) ? 1 : 0), Integer.signum(z) * (Math.abs(z) > Math.abs(x) ? 1 : 0)));
        }
    }

    /** A chorus stalk of height h at (x, y, z) branching toward {@code out}, shortened to fit (nothing else is overwritten). */
    private static void grow(SpireCanvas b, int x, int y, int z, int h, Direction out) {
        if (y <= 0) return;
        for (int k = 0; k <= h + 2; k++)
            if (b.has(x, y + k, z) || b.has(x + out.getStepX(), y + k, z + out.getStepZ())) {
                h = k - 3;
                break;
            }
        if (h < 1) return;
        b.stalk(x, y, z, h, out.getStepX(), out.getStepZ());
    }

    /**
     * The stair: Void Slate brick slabs in half steps round the lower room's wall, from beside the door up to the mid
     * floor, the floor cut away over the high steps for headroom. Where the wall turns, two steps touch only at a corner:
     * the lower one reaches round it on the inside, so nobody slips through.
     */
    static void stairs(SpireCanvas b) {
        for (int i = 0; i < STAIR_STEPS; i++) {
            int[] p = step(i);
            tread(b, p[0], p[1], i);
            if (i == STAIR_STEPS - 1) break;
            int[] q = step(i + 1);
            if (p[0] == q[0] || p[1] == q[1]) continue;
            // the last turn comes out on the mid floor itself
            if (i < STAIR_STEPS - 2) tread(b, Math.abs(p[0]) < Math.abs(q[0]) ? p[0] : q[0], Math.abs(p[1]) < Math.abs(q[1]) ? p[1] : q[1], i);
        }
    }

    /** One tread of half step {@code i}, with room over it to stand and to take the next. */
    private static void tread(SpireCanvas b, int x, int z, int i) {
        int y = 4 + i / 2;
        b.put(slateBrickSlab(i % 2 == 1), x, y, z);
        double surface = y + (i % 2 == 1 ? 1 : .5);
        for (int k = y + 1; k <= 9 && k < surface + 2.3; k++) b.del(x, k, z);
    }

    /** A mural of the First's story (top row first): B obsidian, C crying obsidian, T slate tiles, . polished slate. */
    private static final String[][] MURALS = {
            {"C...C", "BB.BB", ".BBB.", "TTCTT"}, // the dragon over the island
            {"..C..", ".BBB.", "B.B.B", "TBTBT"}, // one of the First, arms raised to the breath
            {"B...B", ".B.B.", "..C..", "TTBTT"}, // the horn and the falling star
    };

    private static BlockState muralBlock(char c) {
        return switch (c) {
            case 'B' -> obsidian();
            case 'C' -> crying();
            case 'T' -> tiles();
            default -> polishedSlate();
        };
    }

    static void rooms(SpireCanvas b) {
        // --- the lower room: the breath vent in the rosette, the cache against the back, coral and shelf crystal
        b.put(cache(Direction.NORTH), SpireBlueprint.CACHE.getX(), SpireBlueprint.CACHE.getY(), SpireBlueprint.CACHE.getZ());
        b.put(crystal(), -1, 4, 2);
        b.put(crystalBud(), 1, 4, 2);
        for (int[] c : new int[][] {{2, -1}, {-2, 1}}) {
            b.put(crusted(), c[0], 3, c[1]);
            b.put(coral(), c[0], 4, c[1]);
        }
        b.put(crusted(), 2, 3, 1);
        b.put(coralFan(), 2, 4, 1);
        for (int[] c : new int[][] {{3, 3}, {-3, 3}, {3, -3}, {-3, -3}}) b.put(froglight(), c[0], 7, c[1]);
        b.put(rod(Direction.DOWN), -1, 8, 1);
        b.put(rod(Direction.DOWN), 1, 8, -1);
        // --- the mid floor, open to the sky at the break: shed scales, breath moss, a fallen chunk, rods round the pad
        b.put(scales(), -1, 10, 1);
        b.put(scales(), 0, 10, -1);
        b.put(rod(Direction.UP), 0, 10, 1);
        b.put(rod(Direction.UP), 0, 10, -2);
        for (int[] c : new int[][] {{-2, 0}, {-2, -1}, {-1, -2}}) b.put(moss(), c[0], 10, c[1]);
        b.put(crusted(), -1, 9, 2);
        b.put(coralFan(), -1, 10, 2);
        b.put(slateBrickSlab(false), -2, 10, 1);
        // --- the keeper's eyrie under the horn: the mural, crystal, coral, a froglight chandelier
        String[] m = MURALS[b.variant];
        int[][] cols = {{OX - 2, 2}, {OX - 1, 3}, {OX, 3}, {OX + 1, 3}, {OX + 2, 2}};
        for (int row = 0; row < 4; row++)
            for (int i = 0; i < 5; i++) b.put(muralBlock(m[row].charAt(i)), cols[i][0], 25 - row, OZ + cols[i][1]);
        b.put(crystal(), OX + 2, U0 + 1, OZ + 1);
        b.put(crystalBud(), OX + 2, U0 + 1, OZ - 1);
        b.put(scales(), OX - 1, U0 + 1, OZ - 1);
        b.put(crusted(), OX, U0, OZ - 2);
        b.put(coral(), OX, U0 + 1, OZ - 2);
        b.put(chain(), OX, U1 - 1, OZ);
        b.put(chain(), OX, U1 - 2, OZ);
        b.put(froglight(), OX, U1 - 3, OZ);
        for (Direction d : Direction.Plane.HORIZONTAL) b.put(rod(d), OX + d.getStepX(), U1 - 3, OZ + d.getStepZ());
        // --- the pod: the vault on its obsidian among crystal, coral and scales
        b.put(rod(Direction.UP), PX - 1, PY, PZ + 1);
        b.put(rod(Direction.UP), PX - 1, PY, PZ - 1);
        b.put(crystal(), PX, PY, PZ + 2);
        b.put(crystalBud(), PX - 2, PY, PZ);
        b.put(scales(), PX + 1, PY, PZ + 1);
        b.put(crusted(), PX - 1, PY - 1, PZ - 2);
        b.put(coral(), PX - 1, PY, PZ - 2);
    }

    /**
     * The Roost's growth on the rock: Breath Moss Carpet in the hollows, Domain Coral and fans on the crusted rim (they
     * root only in End ground), never on the steps' lane.
     */
    static void overgrowth(SpireCanvas b) {
        BlockState moss = ModGround.BREATH_MOSS_CARPET.get().defaultBlockState();
        BlockState coral = ModCoral.DOMAIN_CORAL.get().defaultBlockState(), fan = ModCoral.DOMAIN_CORAL_FAN.get().defaultBlockState();
        for (int x = -ROCK; x <= ROCK; x++)
            for (int z = -ROCK; z <= ROCK; z++) {
                if (Math.abs(x) <= 2 && z < -3) continue;
                for (int y = 5; y >= 0; y--) {
                    BlockState s = b.get(x, y, z);
                    if (s == null) continue;
                    if (b.has(x, y + 1, z)) break;
                    boolean ground = s.is(Blocks.END_STONE) || s.is(ModGround.CRUSTED_END_STONE.get());
                    boolean rock = ground || s.is(ModGround.VOID_SLATE.get()) || s.is(ModGround.COBBLED_VOID_SLATE.get()) || s.is(ModGround.SCORCHED_END_STONE.get());
                    if (!rock) break;
                    double k = b.at(x, y, z, 11), patch = b.at(x >> 2, 0, z >> 2, 12);
                    if (s.is(Blocks.END_STONE) && k < .1) b.put(coral, x, y + 1, z); // coral on End Stone only, as the grove's own
                    else if (ground && k < .18) b.put(fan, x, y + 1, z);
                    else if (patch < .45 && k < .55) b.put(moss, x, y + 1, z);
                    break;
                }
            }
    }
}
