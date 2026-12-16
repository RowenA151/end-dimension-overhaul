package io.github.rowena151.endoverhaul.structure;

import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.CHEST;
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
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Eyrie Spire's dressing: the stairs inside, the furnished rooms (a breath-bottler's store at the foot, a fallen
 * mid floor, a keeper's study at the top, the vault pod), the chorus climbing it and the Roost's growth on its rock.
 */
final class SpireDressing {
    private SpireDressing() {}

    /** Chorus stems up the walls and bursting from the break: where differs by variant. */
    static void chorus(SpireCanvas b) {
        switch (b.variant) {
            case 1 -> {
                b.stalk(-5, 3, 2, 5, -1, 0);
                b.stalk(5, 3, -2, 3, 1, 0);
                b.stalk(-3, 16, -2, 2, -1, 0);
                b.stalk(2, 16, 3, 3, 0, 1);
                b.stalk(-1, 30, -2, 1, 0, -1);
            }
            case 2 -> {
                b.stalk(-5, 3, -2, 4, -1, 0);
                b.stalk(2, 3, 5, 4, 1, 0);
                b.stalk(3, 16, 2, 2, 1, 0);
                b.stalk(-3, 16, -1, 3, -1, 0);
            }
            default -> {
                b.stalk(5, 3, 2, 5, 1, 0);
                b.stalk(-5, 3, -2, 4, -1, 0);
                b.stalk(3, 16, -3, 2, 0, -1);
                b.stalk(-2, 16, 3, 3, 0, 1);
                b.stalk(2, 30, 3, 1, 0, 1);
            }
        }
    }

    /** The spiral stairs: round the lower room up to the mid floor, and on round the broken mid floor. */
    static void stairs(SpireCanvas b) {
        for (int base : new int[] {4, 10})
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * .5 + i * Math.PI / 6;
                b.put(slab(true), (int) Math.round(Math.cos(a) * 2.6), base + i / 2, (int) Math.round(Math.sin(a) * 2.6));
            }
    }

    private static BlockState banner() {
        return Blocks.MAGENTA_WALL_BANNER.defaultBlockState();
    }

    private static BlockState banner(SpireCanvas b, Direction facing) {
        BlockState s = switch (b.variant) {
            case 1 -> Blocks.PURPLE_WALL_BANNER.defaultBlockState();
            case 2 -> Blocks.BLACK_WALL_BANNER.defaultBlockState();
            default -> banner();
        };
        return s.setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, facing);
    }

    static void rooms(SpireCanvas b) {
        // --- the lower room: the breath-bottler's store at the foot of the stair
        for (int[] c : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) b.put(carpet(), c[0], 4, c[1]);
        b.put(Blocks.MAGENTA_CARPET.defaultBlockState(), 0, 4, 0);
        b.put(Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH), CHEST.getX(), CHEST.getY(), CHEST.getZ());
        b.put(banner(b, Direction.NORTH), 0, 7, 3);
        b.put(store(), 2, 4, 2);
        b.put(candle(3), 2, 5, 2);
        b.put(Blocks.BREWING_STAND.defaultBlockState(), -2, 4, 0);
        b.put(Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.EAST), -2, 4, -2);
        b.put(rod(Direction.DOWN), -1, 8, 1);
        b.put(rod(Direction.DOWN), 1, 8, -1);
        // --- the mid floor, open to the sky at the break: fallen purpur, a shed scale or two, moss creeping in
        b.put(crumbledSlab(false), -2, 10, -1);
        b.put(crumbledSlab(false), -1, 10, -2);
        b.put(crumbledStairs(Direction.EAST, false), 2, 10, 1);
        b.put(ModDragon.SCALE_PILE.get().defaultBlockState(), -1, 10, 0);
        b.put(ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(), 0, 10, -1);
        b.put(ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(), -1, 10, -1);
        b.put(store(), 4, 11, -3);
        b.put(store(), -4, 11, 2);
        b.put(candle(2), -4, 12, 2);
        // --- the upper room: the keeper's study round the lift
        for (int[] c : new int[][] {{-1, -1}, {1, 1}, {-1, 1}, {1, -1}}) b.put(carpet(), OX + c[0], U0 + 1, OZ + c[1]);
        b.put(store(), OX + 2, U0 + 1, OZ + 1);
        b.put(store(), OX - 2, U0 + 1, OZ + 1);
        b.put(candle(3), OX - 1, U0 + 1, OZ);
        b.put(Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.SOUTH), OX, U0 + 1, OZ - 2);
        b.put(banner(b, Direction.NORTH), OX, U0 + 7, OZ + 2);
        b.put(banner(b, Direction.WEST), OX + 2, U0 + 7, OZ);
        // a chandelier on a chain from the crown
        b.put(chain(), OX, U1, OZ);
        b.put(chain(), OX, U1 - 1, OZ);
        b.put(rod(Direction.DOWN), OX, U1 - 2, OZ);
        for (Direction d : Direction.Plane.HORIZONTAL) b.put(rod(d), OX + d.getStepX(), U1 - 2, OZ + d.getStepZ());
        // --- the pod: the vault on its obsidian, a store, candles
        b.put(store(), PX + 1, PY, PZ + 2);
        b.put(candle(3), PX + 1, PY + 1, PZ + 2);
        b.put(carpet(), PX + 1, PY, PZ - 1);
        b.put(carpet(), PX, PY, PZ - 1);
        b.put(Blocks.MAGENTA_CARPET.defaultBlockState(), PX + 1, PY, PZ);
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
