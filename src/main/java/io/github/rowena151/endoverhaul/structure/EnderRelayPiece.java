package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.config.RelayShrineConfig;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * An Ender Relay's shrine (rebuilt Dec 23: it was a small dark box, the same from every side). The Relay stands on an
 * obsidian heart in the middle of a paved round of pale brick with purpur rays, worn through at its edge, and over it
 * rises one of three shapes the seed picks, each known from afar by its outline: a {@link #CLAW} of curved ribs that
 * close over the Relay, a tall {@link #NEEDLE} with the Relay in its eye and its broken tip hanging above, or a
 * {@link #FALLEN} needle, its stump standing and its shaft in pieces across the ground. Steps lead in on the side the
 * Relay faces. All from the seed and the spot, so every chunk of it agrees.
 */
public class EnderRelayPiece extends BuildPiece {
    public static final int CLAW = 0, NEEDLE = 1, FALLEN = 2, FORMS = 3;
    private static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/ender_relay"));
    /** Farthest the fallen shaft lies from the Relay. */
    private static final int REACH = 15;
    /** Deepest the floor's foot goes to meet the ground. */
    private static final int FOOT = 12;

    /** Where a fallen needle's shaft lies: which side it fell to, and how far over the floor its outer half rests. */
    private int fellTo = 1, bed;

    /** Lays a fallen needle's shaft to the side whose ground is the more level; {@code ground}: the first air over (x, z), or below {@code floor} over the void. */
    public EnderRelayPiece bedded(java.util.function.IntBinaryOperator ground, int floor) {
        int best = Integer.MAX_VALUE;
        for (int way : rand(40) < 0.5 ? new int[] {-1, 1} : new int[] {1, -1}) {
            int x = -facing().getStepZ() * way, z = facing().getStepX() * way;
            int near = ground.applyAsInt(origin.getX() + x * 10, origin.getZ() + z * 10), far = ground.applyAsInt(origin.getX() + x * 14, origin.getZ() + z * 14);
            int off = near <= floor || far <= floor ? 1000 : Math.abs(near - origin.getY()) + Math.abs(far - near);
            if (off >= best) continue;
            best = off;
            fellTo = way;
            bed = Math.max(-6, Math.min(6, near - origin.getY()));
        }
        return this;
    }

    public EnderRelayPiece(BlockPos center, long seed) {
        super(ModRelay.RELAY_PIECE.get(), center, seed, new BoundingBox(center.getX() - REACH, center.getY() - FOOT - 2, center.getZ() - REACH,
                center.getX() + REACH, center.getY() + Math.max(RelayShrineConfig.needleHeight() + 6, RelayShrineConfig.clawHeight() + 3), center.getZ() + REACH));
    }

    public EnderRelayPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModRelay.RELAY_PIECE.get(), tag);
        fellTo = tag.getInt("fellTo");
        bed = tag.getInt("bed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("fellTo", fellTo);
        tag.putInt("bed", bed);
    }

    /** Which of its shapes this shrine has. */
    public int form() {
        return (int) (rand(5) * FORMS);
    }

    /** The way the Relay and the way in face. */
    public Direction facing() {
        return Direction.from2DDataValue((int) (rand(0) * 4));
    }

    /** Where the Relay stands. */
    public BlockPos middle() {
        return origin;
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState slab(Block block, SlabType type) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    /** Wear in patches about three blocks across, in [0, 1): single odd blocks read as noise. */
    private double wear(int x, int y, int z) {
        return rand(1000 + Math.floorDiv(x, 3) * 71 + Math.floorDiv(y, 3) * 1009 + Math.floorDiv(z, 3) * 5003);
    }

    /** The shrine's pale masonry at a block, cracked in patches. */
    private BlockState brick(int x, int y, int z) {
        return wear(x, y, z) < 0.22 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : b(Blocks.END_STONE_BRICKS);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        Direction facing = facing();
        floor(facing);
        switch (form()) {
            case CLAW -> claw(facing);
            case NEEDLE -> needle(facing);
            default -> fallen(facing);
        }
        heart(facing);
    }

    /** The paved round: foundations to the ground, the paving with its rays, air over it, and the steps in at the front. */
    private void floor(Direction facing) {
        int r = RelayShrineConfig.floorRadius(), fx = facing.getStepX(), fz = facing.getStepZ();
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                double d = Math.hypot(x, z);
                // the edge has crumbled in places, but never across the way in
                boolean in = x * fx + z * fz > 0 && Math.abs(x * fz - z * fx) <= 1;
                if (d > r + 0.4 - (!in && wear(x, 0, z) < 0.35 ? 1.1 : 0)) continue;
                for (int y = 0; y <= 5; y++) set(x, y, z, b(Blocks.AIR));
                boolean kerb = d > r - 0.9;
                double turn = (Math.atan2(z, x) / Math.PI * 4 + 8) % 1; // eight rays
                boolean ray = d > 1.9 && d < r - 0.9 && Math.min(turn, 1 - turn) * Math.PI / 4 * d < 0.5;
                BlockState top;
                if (kerb) top = b(Blocks.PURPUR_BLOCK); // what shows its round on End Stone from afar
                else if (ray) top = b(Blocks.PURPUR_BLOCK);
                else if (d < 1.9) top = b(ModEndStone.CHISELED_END_STONE_BRICKS.get());
                else top = wear(x, 9, z) < 0.3 ? b(ModLith.WORN_END_STONE.get()) : brick(x, -1, z);
                set(x, -1, z, top);
                // a wall of brick where the ground falls away, the island's own stone under it
                set(x, -2, z, kerb ? brick(x, -2, z) : b(Blocks.END_STONE));
                if (kerb) foundation(x, -3, z, brick(x, -3, z), 1);
                foundation(x, kerb ? -4 : -3, z, b(Blocks.END_STONE), FOOT - 3);
            }
        // the way in: three wide, a step down at a time until it meets the ground
        for (int k = 1; k <= 3; k++)
            for (int s = -1; s <= 1; s++) {
                int x = fx * (r + k) - fz * s, z = fz * (r + k) + fx * s, y = -k;
                if (!inClip(x, y, z) || solid(x, y, z)) continue;
                set(x, y, z, b(Blocks.END_STONE_BRICK_STAIRS).setValue(StairBlock.FACING, facing.getOpposite()));
                foundation(x, y - 1, z, b(Blocks.END_STONE), FOOT - 4);
            }
    }

    /** The obsidian heart and the Relay on it, two steps' lamps before it and, now and then, an urn someone left. */
    private void heart(Direction facing) {
        set(0, -1, 0, b(Blocks.OBSIDIAN));
        set(0, 0, 0, ModRelay.ENDER_RELAY.get().defaultBlockState().setValue(EnderRelayBlock.FACING, facing));
        int r = RelayShrineConfig.floorRadius(), fx = facing.getStepX(), fz = facing.getStepZ();
        for (int side = -1; side <= 1; side += 2) {
            int x = fx * (r - 1) - fz * side * 2, z = fz * (r - 1) + fx * side * 2;
            set(x, 0, z, b(Blocks.END_STONE_BRICK_WALL));
            set(x, 1, z, b(Blocks.END_ROD));
        }
        if (rand(70) < RelayShrineConfig.urnChance()) {
            int side = rand(71) < 0.5 ? -1 : 1, x = fx * 3 - fz * side * 2, z = fz * 3 + fx * side * 2;
            if (inClip(x, 0, z)) {
                BlockPos at = at(x, 0, z);
                level().getChunk(at).removeBlockEntity(at);
                set(x, 0, z, b(ModEndStone.FIRST_URN.get()));
                RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at.asLong()), at, URN);
            }
        }
    }

    /** A ball of radius {@code r} round a point, purpur or pale brick: one step of a curved rib. */
    private void blob(double cx, double cy, double cz, double r, boolean pale) {
        for (int x = (int) Math.floor(cx - r); x <= Math.ceil(cx + r); x++)
            for (int y = (int) Math.floor(cy - r); y <= Math.ceil(cy + r); y++)
                for (int z = (int) Math.floor(cz - r); z <= Math.ceil(cz + r); z++)
                    if ((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz) <= r * r) set(x, y, z, pale ? brick(x, y, z) : b(Blocks.PURPUR_BLOCK));
    }

    /** Curved ribs standing round the floor's edge, bowed out and closing over the Relay; one has snapped. */
    private void claw(Direction facing) {
        int n = RelayShrineConfig.clawRibs(), h = RelayShrineConfig.clawHeight(), r = RelayShrineConfig.floorRadius();
        int snapped = (int) (rand(30) * n);
        double front = Math.atan2(facing.getStepZ(), facing.getStepX());
        for (int i = 0; i < n; i++) {
            // the way in lies midway between two ribs
            double a = front + (i + 0.5) * 2 * Math.PI / n, ca = Math.cos(a), sa = Math.sin(a);
            double end = i == snapped ? 0.45 + rand(31) * 0.15 : 1;
            for (double t = 0; t <= end; t += 0.02) {
                double out = r - 0.4 + Math.sin(t * Math.PI) * 0.9 - t * t * t * (r - 1.9), y = -1 + t * h;
                blob(ca * out, y, sa * out, 1.2 - 0.6 * t, t < 0.16 || t > 0.48 && t < 0.58);
            }
            if (end < 1) { // its upper half lies at its own foot
                double x = ca * (r - 2.2), z = sa * (r - 2.2);
                for (double k = 0; k <= 2.4; k += 0.4) blob(x - sa * (k - 1.2), 0.1, z + ca * (k - 1.2), 0.95 - k * 0.15, false);
                continue;
            }
            int tx = (int) Math.round(ca * 1.5), tz = (int) Math.round(sa * 1.5);
            set(tx, h, tz, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
            set(tx, h + 1, tz, b(Blocks.END_ROD));
        }
        // a light hung in the claw's grip, over the Relay
        set(0, h - 1, 0, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        for (Direction d : Direction.Plane.HORIZONTAL) set(d.getStepX(), h - 1, d.getStepZ(), slab(Blocks.PURPUR_SLAB, SlabType.TOP));
        set(0, h - 2, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.DOWN));
    }

    /** Half the needle's width {@code y} blocks up. */
    private static double half(double y, int h) {
        return 3.6 * (1 - y / (h + 2)) + 0.3;
    }

    /** Whether (side, y, forward) lies in the standing needle: a tapering blade with an eye through it for the Relay. */
    private static boolean blade(double side, int y, double fwd, int h) {
        double w = half(y, h), thick = 1.45 - 0.6 * y / h;
        if (Math.abs(side) > w || Math.abs(fwd) > thick) return false;
        double ex = side / 1.75, ey = (y - 1.2) / 3.4;
        return ex * ex + ey * ey > 1;
    }

    /** Block (side, y, forward) of a blade: brick, a purpur seam up its middle, carved courses. */
    private BlockState bladeBlock(int side, int y, int fwd, int x, int z) {
        if (y == 6) return b(ModEndStone.CHISELED_END_STONE_BRICKS.get());
        if (side == 0 && fwd != 0 && y > 6) return b(Blocks.PURPUR_PILLAR);
        return brick(x, y, z);
    }

    /** The tall needle, its eye round the Relay; its tip has come off and hangs a little above. */
    private void needle(Direction facing) {
        int h = RelayShrineConfig.needleHeight(), fx = facing.getStepX(), fz = facing.getStepZ();
        for (int y = -1; y <= h; y++)
            for (int s = -4; s <= 4; s++)
                for (int f = -2; f <= 2; f++) {
                    int x = fx * f - fz * s, z = fz * f + fx * s;
                    // the break: ragged, and the tip's own underside with it
                    double gap = h - 4 + rand(300 + s * 7 + f) * 1.6;
                    if (!blade(s, y, f, h) || y > gap) continue;
                    set(x, y, z, bladeBlock(s, y, f, x, z));
                }
        int lean = rand(40) < 0.5 ? -1 : 1;
        for (int k = 0; k <= 4; k++) {
            int half = k < 2 ? 1 : 0;
            for (int s = -half; s <= half; s++) {
                if (k == 0 && s == -lean) continue;
                set(-fz * (s + lean), h + k - 1, fx * (s + lean), k == 2 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : k > 2 ? b(Blocks.PURPUR_PILLAR) : brick(s, k, 0));
            }
        }
        set(-fz * lean, h + 4, fx * lean, b(Blocks.END_ROD));
        // a lamp in the top of the eye, and buttresses at the needle's foot
        set(0, 4, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.DOWN));
        for (int side = -1; side <= 1; side += 2)
            for (int way = -1; way <= 1; way += 2) {
                int x = fx * way * 2 - fz * side * 3, z = fz * way * 2 + fx * side * 3;
                set(x, 0, z, brick(x, 0, z));
                set(x, 1, z, b(Blocks.END_STONE_BRICK_STAIRS).setValue(StairBlock.FACING, way > 0 ? facing.getOpposite() : facing));
            }
    }

    /** The needle come down: its two legs broken off at the eye, its shaft lying off to one side in pieces. */
    private void fallen(Direction facing) {
        int h = RelayShrineConfig.needleHeight(), fx = facing.getStepX(), fz = facing.getStepZ(), way = fellTo;
        for (int y = -1; y <= 9; y++)
            for (int s = -4; s <= 4; s++)
                for (int f = -2; f <= 2; f++) {
                    // the leg away from the fall stands higher
                    double stump = (s * way < 0 ? 7.5 : 2.5) + rand(300 + s * 7 + f) * 1.5 - Math.abs(f) * 0.5;
                    if (!blade(s, y, f, h) || y > stump) continue;
                    int x = fx * f - fz * s, z = fz * f + fx * s;
                    set(x, y, z, bladeBlock(s, y, f, x, z));
                }
        // The shaft: from the legs out over the floor's edge, broken in two, its tip the farthest off. The outer half lies at the ground's height out there.
        int drift = rand(46) < 0.5 ? 1 : -1;
        for (int k = 4; k <= REACH - 1; k++) {
            if (k == 8) continue; // the break
            double up = 5 + (k - 4) * (h - 5) / (double) (REACH - 5); // how high on the needle this slice stood
            int w = (int) Math.round(half(up, h)), low = k > 8 ? bed : 0, slide = k > 8 ? drift : 0, thick = k > 12 ? 1 : 2;
            for (int f = -w; f <= w; f++) {
                int s = k * way, x = fx * (f + slide) - fz * s, z = fz * (f + slide) + fx * s;
                if (!inClip(x, low, z)) continue;
                // buried where the ground rises over it, propped on rubble where it falls away, gone where there is no ground
                int deep = 1;
                while (deep <= 4 && !solid(x, low - deep, z)) deep++;
                if (deep > 4) continue;
                foundation(x, low - 1, z, b(ModEndStone.END_COBBLESTONE.get()), 4);
                for (int y = 0; y < thick; y++) {
                    if (y == 1 && Math.abs(f) == w && w > 1 || solid(x, y + low, z)) continue;
                    set(x, y + low, z, f == 0 && y == thick - 1 || k > 12 ? b(Blocks.PURPUR_PILLAR).setValue(RotatedPillarBlock.AXIS, facing.getClockWise().getAxis())
                            : k == 6 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : brick(x, y, z));
                }
            }
        }
    }
}
