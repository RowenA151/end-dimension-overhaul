package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * An Ender Relay shrine: an octagonal platform (void slate rim, end stone brick ring, purpur inlay) set into the
 * ground, the Relay on an obsidian heart in a slab dais at its middle, and four columns round it in one of three
 * forms by the seed: a pergola whose beams join the columns, four tapering obelisks with end rods, or a ruin whose
 * columns have fallen across the floor. Two lamps flank the way in, on the side the Relay faces.
 */
public class EnderRelayPiece extends BuildPiece {
    private static final int R = 4;
    static final int PERGOLA = 0, OBELISKS = 1, RUIN = 2;

    public EnderRelayPiece(BlockPos center, long seed) {
        super(ModRelay.RELAY_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R - 1, center.getY() - 10, center.getZ() - R - 1, center.getX() + R + 1, center.getY() + 7, center.getZ() + R + 1));
    }

    public EnderRelayPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModRelay.RELAY_PIECE.get(), tag);
    }

    private static BlockState b(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState();
    }

    private static BlockState slab(net.minecraft.world.level.block.Block block, SlabType type) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    /** Whether relative (x, z) is on the platform: a 9×9 with its corners cut. */
    private static boolean on(int x, int z) {
        return Math.abs(x) <= R && Math.abs(z) <= R && Math.abs(x) + Math.abs(z) <= R + 2;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        Direction facing = Direction.from2DDataValue((int) (rand(0) * 4));
        int form = (int) (rand(5) * 3);
        // The platform: foundations to the ground, then the floor's rings, and air over it.
        for (int x = -R; x <= R; x++)
            for (int z = -R; z <= R; z++) {
                if (!on(x, z)) continue;
                int ring = Math.max(Math.abs(x), Math.abs(z)), edge = Math.abs(x) + Math.abs(z);
                double r = rand(100 + x * 17 + z * 5);
                foundation(x, -2, z, r < 0.6 ? b(Blocks.END_STONE) : b(ModGround.COBBLED_VOID_SLATE.get()), 9);
                set(x, -2, z, b(Blocks.END_STONE));
                BlockState floor;
                if (ring == R || edge == R + 2) floor = r < 0.7 ? b(ModGround.VOID_SLATE_BRICKS.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
                else if (ring == 3) floor = r < 0.75 ? b(Blocks.END_STONE_BRICKS) : b(ModLith.WORN_END_STONE.get());
                else if (ring == 2) floor = (x + z & 1) == 0 ? b(Blocks.PURPUR_BLOCK) : b(Blocks.END_STONE_BRICKS);
                else floor = b(ModLith.WORN_END_STONE.get());
                set(x, -1, z, floor);
                fill(x, 0, z, x, 6, z, b(Blocks.AIR));
            }
        // The heart and the Relay, in a slab dais (purpur at the corners).
        set(0, -1, 0, b(Blocks.OBSIDIAN));
        set(0, 0, 0, ModRelay.ENDER_RELAY.get().defaultBlockState().setValue(EnderRelayBlock.FACING, facing));
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0 || x == facing.getStepX() && z == facing.getStepZ()) continue; // the front stays open
                set(x, 0, z, x != 0 && z != 0 ? slab(Blocks.PURPUR_SLAB, SlabType.BOTTOM) : slab(Blocks.END_STONE_BRICK_SLAB, SlabType.BOTTOM));
            }
        // The way in: lamps either side of the front edge.
        int fx = facing.getStepX(), fz = facing.getStepZ();
        for (int side = -1; side <= 1; side += 2) {
            int lx = fx * R - fz * side * 2, lz = fz * R + fx * side * 2;
            set(lx, 0, lz, b(Blocks.END_STONE_BRICK_WALL));
            set(lx, 1, lz, b(Blocks.END_STONE_BRICK_WALL));
            set(lx, 2, lz, b(Blocks.END_ROD));
        }
        int[][] cols = {{3, 3}, {-3, 3}, {-3, -3}, {3, -3}};
        switch (form) {
            case PERGOLA -> {
                for (int[] c : cols) column(c[0], c[1], 3);
                // Beams joining the columns' capitals, an end rod hung at each one's middle.
                for (int i = -2; i <= 2; i++)
                    for (int s = -3; s <= 3; s += 6) {
                        set(i, 4, s, i == 0 ? b(Blocks.PURPUR_BLOCK) : slab(Blocks.END_STONE_BRICK_SLAB, SlabType.TOP));
                        set(s, 4, i, i == 0 ? b(Blocks.PURPUR_BLOCK) : slab(Blocks.END_STONE_BRICK_SLAB, SlabType.TOP));
                    }
                for (int s = -3; s <= 3; s += 6) {
                    set(0, 3, s, b(Blocks.END_ROD).setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN));
                    set(s, 3, 0, b(Blocks.END_ROD).setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN));
                }
            }
            case OBELISKS -> {
                for (int[] c : cols) column(c[0], c[1], 3 + (int) (rand(20 + c[0] * 3 + c[1]) * 2));
            }
            default -> {
                // A ruin: two columns stand (one broken short), two lie fallen across the floor, rubble about.
                int fallen = (int) (rand(30) * 4);
                for (int i = 0; i < 4; i++) {
                    int[] c = cols[i];
                    if (i == fallen || i == (fallen + 2) % 4) {
                        set(c[0], 0, c[1], b(ModGround.POLISHED_VOID_SLATE.get()));
                        set(c[0], 1, c[1], b(ModCities.CRUMBLED_PURPUR_PILLAR.get()));
                        // Fallen along the platform's edge, toward the next corner.
                        int[] n = cols[(i + 1) % 4];
                        int dx = Integer.signum(n[0] - c[0]), dz = Integer.signum(n[1] - c[1]);
                        Direction.Axis axis = dx != 0 ? Direction.Axis.X : Direction.Axis.Z;
                        for (int k = 2; k <= 3; k++)
                            set(c[0] + dx * k, 0, c[1] + dz * k, (k == 3 ? ModCities.CRUMBLED_PURPUR_PILLAR.get() : Blocks.PURPUR_PILLAR)
                                    .defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
                    } else column(c[0], c[1], i == (fallen + 1) % 4 ? 3 : 2);
                }
                for (int i = 0; i < 6; i++) {
                    int x = (int) (rand(40 + i) * 9) - 4, z = (int) (rand(50 + i) * 9) - 4;
                    if (!on(x, z) || Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                    if (level.getBlockState(at(x, 0, z)).isAir())
                        set(x, 0, z, rand(60 + i) < 0.5 ? slab(ModCities.CRUMBLED_PURPUR_SLAB.get(), SlabType.BOTTOM) : b(ModCities.CRUMBLED_PURPUR.get()));
                }
            }
        }
    }

    /** A column {@code h} high at (x, z): polished void slate base, purpur pillar (a wall at its neck if tall), an end stone brick capital, an end rod. */
    private void column(int x, int z, int h) {
        set(x, 0, z, b(ModGround.POLISHED_VOID_SLATE.get()));
        for (int y = 1; y < h; y++) set(x, y, z, b(Blocks.PURPUR_PILLAR));
        set(x, h, z, b(Blocks.END_STONE_BRICKS));
        set(x, h + 1, z, b(Blocks.END_ROD));
        if (h >= 4) set(x, h - 1, z, b(Blocks.END_STONE_BRICK_WALL));
    }
}
