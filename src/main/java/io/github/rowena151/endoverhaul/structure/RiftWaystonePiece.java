package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * An extra Rift Gate's half in the open ({@link RiftExtras}), its lit gate floating over the middle:
 * <ul>
 * <li>a <b>waystone</b> (the near half, side 0) just outside a satellite's arrival room: a 3x3 of void slate on an End
 * Stone footing, a shelf crystal budding under the gate, and a pair of stone claws curving up over it from either side,
 * so the way through them is the way it leads ({@link #claws}); end rods on their tips and on two posts at the back, an
 * arrow of slabs on the ground in front. The <b>Keeper's waystone</b> (a {@link RiftExtras.Kind#TARGET} gate's) is built
 * otherwise, so it reads from afar: banded End Stone Bricks round a chiselled heart with obsidian corners, claws of the
 * same brick and purpur posts carrying soul lanterns (blue, where every other waystone burns white), and in place of the arrow a soul-lit post
 * with the Keeper's broken chain lying at its foot. The <b>Well waystone</b> (a {@link RiftExtras.Kind#WELL} gate's, w5)
 * is the ordinary one ringed with sculk where the First have stood, and in place of the arrow a two-high cairn of the
 * First's own stacking with an End Rod on top pointing out, the way to their well;</li>
 * <li>a <b>shrine</b> (a far half, side 1): the satellite's {@link RiftShrine} (one of its three forms) raised on a
 * stepped 9x9 plinth of End Stone Bricks, an obelisk at each corner (one or two fallen), chorus at the plinth's foot. On
 * ground it is founded down to the island; over the void it hangs on a tapering knot of End Stone. A builders' urn
 * ({@code pots/rift_shrine}) stands on the plinth, and now and then ({@code riftExtras.shrineAltarChance}) a spent Void
 * Altar.</li>
 * </ul>
 * Built through the piece's clipped setter, so it is safe in parallel world generation (no level access but its own
 * chunk). Origin: the floor's middle.
 */
public class RiftWaystonePiece extends BuildPiece {
    /** Height of the gate over the floor. */
    public static final int GATE_DY = 2;
    /** Height of the claws' tips (their lights) over the floor. */
    private static final int CLAW_TOP = 6;

    private final boolean far;
    private final UUID pair;
    private final String ref;
    /** No ground under it: it hangs over the void. */
    private final boolean floating;
    /** The direction it leads (waystones only; radians from +x toward +z). */
    private final float bearing;
    /** Its gate leads to a Keeper's dungeon (a {@link RiftExtras.Kind#TARGET} gate): the Keeper's waystone. */
    private final boolean target;
    /** Its gate leads out to a First well (a {@link RiftExtras.Kind#WELL} gate): the Well waystone. */
    private final boolean well;
    /** Its gate leads to an offshoot dungeon's island (a {@link RiftExtras.Kind#DUNGEON} gate): lit cyan, not white. */
    private final boolean dungeon;
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> SHRINE_URN = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/rift_shrine"));
    /** Where a far shrine's urn and its spent altar stand on the plinth (piece-local, on the floor), off the obelisks' corners so they show. */
    public static final BlockPos URN = new BlockPos(-3, 1, 1), ALTAR = new BlockPos(3, 1, -1);

    public RiftWaystonePiece(BlockPos origin, long seed, RiftExtras.Extra x, boolean far, boolean floating) {
        super(ModStructures.RIFT_WAYSTONE_PIECE.get(), origin, seed, far
                ? new BoundingBox(origin.getX() - 5, origin.getY() - 14, origin.getZ() - 5, origin.getX() + 5, origin.getY() + 8, origin.getZ() + 5)
                : new BoundingBox(origin.getX() - 2, origin.getY() - 12, origin.getZ() - 2, origin.getX() + 2, origin.getY() + CLAW_TOP, origin.getZ() + 2));
        this.far = far;
        this.pair = x.pair(seed);
        this.ref = x.ref();
        this.floating = floating;
        this.bearing = (float) Math.atan2(x.farZ() - x.nearZ(), x.farX() - x.nearX());
        this.target = x.kind() == RiftExtras.Kind.TARGET;
        this.well = x.kind() == RiftExtras.Kind.WELL;
        this.dungeon = x.kind() == RiftExtras.Kind.DUNGEON;
    }

    public RiftWaystonePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.RIFT_WAYSTONE_PIECE.get(), tag);
        this.far = tag.getBoolean("far");
        this.pair = tag.getUUID("pair");
        this.ref = tag.getString("ref");
        this.floating = tag.getBoolean("floating");
        this.bearing = tag.getFloat("bearing");
        this.target = tag.getBoolean("target");
        this.well = tag.getBoolean("well");
        this.dungeon = tag.getBoolean("dungeon");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("far", far);
        tag.putUUID("pair", pair);
        tag.putString("ref", ref);
        tag.putBoolean("floating", floating);
        tag.putFloat("bearing", bearing);
        tag.putBoolean("target", target);
        tag.putBoolean("well", well);
        tag.putBoolean("dungeon", dungeon);
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState stairs(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    /** The lit half, side 0 on a waystone and 1 at a shrine, with its pair and ref. */
    static void gate(BuildPiece piece, int x, int y, int z, UUID pair, int side, String ref) {
        if (!piece.inClip(x, y, z)) return;
        BlockPos p = piece.at(x, y, z);
        piece.level().setBlock(p, ModRift.RIFT_GATE.get().defaultBlockState().setValue(RiftGateBlock.CHAINED, false), 2);
        if (piece.level().getBlockEntity(p) instanceof RiftGateBlockEntity be) {
            be.set(pair, side, null);
            be.setExtra(ref);
        }
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        if (far) shrine();
        else if (target) keeperWaystone();
        else if (well) wellWaystone();
        else if (dungeon) dungeonWaystone();
        else waystone();
    }

    /**
     * The Well waystone: the ordinary waystone, ringed with sculk where the First have stood, and where the slab arrow
     * would lie a two-high cairn of the First's stacking with an End Rod on top lying the way it leads.
     */
    private void wellWaystone() {
        waystone();
        int dx = (int) Math.round(Math.cos(bearing) * 2), dz = (int) Math.round(Math.sin(bearing) * 2);
        int ex = Math.max(-2, Math.min(2, dx)), ez = Math.max(-2, Math.min(2, dz));
        if (Math.abs(ex) < 2 && Math.abs(ez) < 2) { // a diagonal: the cairn stands off the corner
            ex = dx >= 0 ? 2 : -2;
            ez = dz >= 0 ? 2 : -2;
        }
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != 2) continue;
                foundation(x, -1, z, Blocks.END_STONE.defaultBlockState(), 4);
                set(x, 0, z, x == ex && z == ez ? Blocks.END_STONE.defaultBlockState() : Blocks.SCULK.defaultBlockState());
                set(x, 1, z, Blocks.AIR.defaultBlockState());
            }
        plainClaws(); // again: the sculk ring was laid over their feet
        BlockPos base = at(ex, 1, ez);
        // Stacked as the lower two of a three-high cairn: a two-high one's top may be a dead chorus flower, and the rod
        // stands on stone.
        for (int i = 0; i < 2; i++) set(ex, 1 + i, ez, io.github.rowena151.endoverhaul.first.Cairns.blockFor(
                io.github.rowena151.endoverhaul.lattice.FirstWellSites.CAIRN, i, 3, base.getX(), base.getZ()));
        Direction out = Direction.fromYRot(Math.toDegrees(bearing) - 90);
        set(ex, 3, ez, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, out));
    }

    /**
     * The dungeon waystone (change plan, Dec 21: the arrival room must show which gate goes to the dragon and which to the
     * offshoots): the ordinary waystone, but Teal Void Froglights are set in its claws, two beside each side of the gate
     * (abyss cyan, where an ordinary waystone burns white end rods), and a void slate post with another stands where the arrow lies, so the dungeon gates read
     * apart from the satellite's own way to the Eyrie.
     */
    private void dungeonWaystone() {
        platform(b(ModGround.VOID_SLATE_BRICKS.get()), b(ModGround.POLISHED_VOID_SLATE.get()), b(ModGround.VOID_SLATE_TILES.get()));
        claws(b(ModGround.VOID_SLATE_BRICKS.get()), ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState(), ModGround.VOID_SLATE_BRICK_STAIRS.get(),
                b(ModGround.VOID_SLATE_BRICK_WALL.get()), null);
        gate(this, 0, GATE_DY, 0, pair, 0, ref);
        int dx = (int) Math.round(Math.cos(bearing) * 2), dz = (int) Math.round(Math.sin(bearing) * 2);
        int ex = Math.max(-2, Math.min(2, dx)), ez = Math.max(-2, Math.min(2, dz));
        if (Math.abs(ex) < 2 && Math.abs(ez) < 2) {
            ex = dx >= 0 ? 2 : -2;
            ez = dz >= 0 ? 2 : -2;
        }
        foundation(ex, -1, ez, Blocks.END_STONE.defaultBlockState(), 6);
        set(ex, 0, ez, b(ModGround.POLISHED_VOID_SLATE.get()));
        set(ex, 1, ez, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
        set(ex, 2, ez, ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState());
        set(ex, 3, ez, Blocks.AIR.defaultBlockState());
    }

    /** The 3x3 floor on its footing, the room over it cleared, a shelf crystal budding where the gate will float. */
    private void platform(BlockState corner, BlockState middle, BlockState edge) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) {
                foundation(x, -1, z, Blocks.END_STONE.defaultBlockState(), 12);
                set(x, 0, z, x != 0 && z != 0 ? corner : x == 0 && z == 0 ? middle : edge);
                for (int y = 1; y <= CLAW_TOP; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
            }
        set(0, 1, 0, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
    }

    /** The cardinal nearest the way the gate leads. */
    private Direction ahead() {
        return Direction.fromYRot(Math.toDegrees(bearing) - 90);
    }

    /**
     * A pair of stone claws standing either side of the gate, across the way it leads: each rises two blocks out from
     * the middle past the gate and curves in over it, never meeting its fellow. {@code beside} is set in the two courses
     * beside the gate, {@code tip} is the claw's point and {@code light} stands on it (null for none).
     */
    private void claws(BlockState stone, BlockState beside, Block stairs, BlockState tip, @javax.annotation.Nullable BlockState light) {
        Direction out = ahead().getClockWise();
        for (int s = 0; s < 2; s++, out = out.getOpposite()) {
            int dx = out.getStepX(), dz = out.getStepZ();
            foundation(dx * 2, -1, dz * 2, Blocks.END_STONE.defaultBlockState(), 12);
            for (int y = 0; y <= 4; y++) set(dx * 2, y, dz * 2, y == 2 || y == 3 ? beside : stone);
            set(dx * 2, 5, dz * 2, stairs(stairs, out.getOpposite(), false));
            set(dx, 4, dz, stairs(stairs, out, true));
            set(dx, 5, dz, tip);
            if (light != null) set(dx, CLAW_TOP, dz, light);
        }
    }

    private void plainClaws() {
        claws(b(ModGround.VOID_SLATE_BRICKS.get()), b(ModGround.POLISHED_VOID_SLATE.get()), ModGround.VOID_SLATE_BRICK_STAIRS.get(),
                b(ModGround.VOID_SLATE_BRICK_WALL.get()), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
    }

    /** The two posts at the back corners, where a traveller walks up: {@code post} with {@code light} on it. */
    private void backPosts(BlockState post, BlockState light) {
        Direction back = ahead().getOpposite(), side = back.getClockWise();
        for (int s = -1; s <= 1; s += 2) {
            int x = back.getStepX() + side.getStepX() * s, z = back.getStepZ() + side.getStepZ() * s;
            set(x, 1, z, post);
            set(x, 2, z, light);
        }
    }

    private void waystone() {
        platform(b(ModGround.VOID_SLATE_BRICKS.get()), b(ModGround.POLISHED_VOID_SLATE.get()), b(ModGround.VOID_SLATE_TILES.get()));
        plainClaws();
        backPosts(b(ModGround.VOID_SLATE_BRICK_WALL.get()), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        gate(this, 0, GATE_DY, 0, pair, 0, ref);
        // Two slabs on the ground beyond the platform, on the side it leads, as an arrow.
        int dx = (int) Math.round(Math.cos(bearing) * 2), dz = (int) Math.round(Math.sin(bearing) * 2);
        if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
            int ex = Math.max(-2, Math.min(2, dx)), ez = Math.max(-2, Math.min(2, dz));
            set(ex, 0, ez, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
            foundation(ex, -1, ez, Blocks.END_STONE.defaultBlockState(), 4);
        }
    }

    /**
     * The Keeper's waystone: the same 3x3 and floating gate, but in the Keeper's dungeon's stone (End Stone Bricks banded
     * round a chiselled heart, obsidian corners), purpur posts with soul lanterns, and where the slab arrow would lie a
     * soul-lit post with a broken chain at its foot. Nothing about it is chained: the gate is lit.
     */
    private void keeperWaystone() {
        BlockState bricks = b(Blocks.END_STONE_BRICKS), chiselled = b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), obsidian = b(Blocks.OBSIDIAN);
        BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState();
        platform(obsidian, chiselled, bricks);
        claws(bricks, chiselled, Blocks.END_STONE_BRICK_STAIRS, b(Blocks.END_STONE_BRICK_WALL), null);
        // A soul lantern hangs from each claw, over the gate's shoulders, and one stands on each post at the back.
        Direction across = ahead().getClockWise();
        for (int s = -1; s <= 1; s += 2) {
            set(across.getStepX() * s, 4, across.getStepZ() * s, bricks); // a whole block: a lantern won't hang from a stair
            set(across.getStepX() * s, 3, across.getStepZ() * s, lantern.setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        backPosts(b(Blocks.PURPUR_PILLAR), lantern);
        gate(this, 0, GATE_DY, 0, pair, 0, ref);
        // The way it leads: a soul-lit post of End Stone Brick wall, the Keeper's chain lying broken at its foot.
        int dx = (int) Math.round(Math.cos(bearing) * 2), dz = (int) Math.round(Math.sin(bearing) * 2);
        int ex = Math.max(-2, Math.min(2, dx)), ez = Math.max(-2, Math.min(2, dz));
        if (Math.abs(ex) < 2 && Math.abs(ez) < 2) { // a diagonal: the post stands off the corner
            ex = dx >= 0 ? 2 : -2;
            ez = dz >= 0 ? 2 : -2;
        }
        foundation(ex, -1, ez, Blocks.END_STONE.defaultBlockState(), 6);
        set(ex, 0, ez, chiselled);
        set(ex, 1, ez, b(Blocks.END_STONE_BRICK_WALL));
        set(ex, 2, ez, lantern);
        set(ex, 3, ez, Blocks.AIR.defaultBlockState());
        // The chain lies on the ground beside the post, across the way.
        boolean alongZ = Math.abs(ex) == 2;
        int cx = alongZ ? ex : (ex == 0 ? 1 : 0), cz = alongZ ? (ez == 0 ? 1 : ez - Integer.signum(ez)) : ez;
        foundation(cx, -1, cz, Blocks.END_STONE.defaultBlockState(), 4);
        if (Math.abs(cx) == 2 || Math.abs(cz) == 2) set(cx, 0, cz, bricks);
        set(cx, 1, cz, Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS, alongZ ? Direction.Axis.Z : Direction.Axis.X));
    }

    private void shrine() {
        BlockState brick = b(Blocks.END_STONE_BRICKS), air = b(Blocks.AIR);
        if (floating) {
            // A knot of End Stone tapering down under the plinth.
            for (int d = 1; d <= 6; d++) {
                double r = 4.6 - d * 0.75;
                for (int x = -4; x <= 4; x++)
                    for (int z = -4; z <= 4; z++)
                        if (Math.hypot(x, z) <= r + rand(300 + x * 9 + z) * 0.6) set(x, -d, z, d > 3 && rand(330 + x * 9 + z) < 0.3
                                ? ModEndStone.END_COBBLESTONE.get().defaultBlockState() : Blocks.END_STONE.defaultBlockState());
            }
        }
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                if (!floating) foundation(x, -2, z, Blocks.END_STONE.defaultBlockState(), 14);
                for (int y = ring == 4 ? 0 : 1; y <= 7; y++) set(x, y, z, air);
                if (ring == 4) {
                    // The plinth's step: stairs leading up, bricks at the corners.
                    boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
                    Direction out = Math.abs(x) == 4 ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH);
                    set(x, -1, z, brick);
                    set(x, 0, z, corner ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : stairs(Blocks.END_STONE_BRICK_STAIRS, out.getOpposite(), false));
                } else {
                    double r = rand(10 + x * 17 + z);
                    set(x, -1, z, brick);
                    set(x, 0, z, r < 0.1 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : r < 0.16 ? b(ModEndStone.MOSSY_END_STONE_BRICKS.get()) : brick);
                }
            }
        // The obelisks: purpur pillars on chiselled bases, an end rod on each; by the seed one or two have fallen.
        int fallen = (int) (rand(50) * 4), fallen2 = rand(51) < 0.35 ? (fallen + 2) % 4 : -1;
        int[][] corners = {{-4, -4}, {4, -4}, {4, 4}, {-4, 4}};
        for (int i = 0; i < 4; i++) {
            int x = corners[i][0], z = corners[i][1];
            boolean down = i == fallen || i == fallen2;
            int h = down ? 1 + (int) (rand(60 + i) * 2) : 3;
            for (int y = 1; y <= h; y++) set(x, y, z, y == h && down ? b(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_PILLAR.get())
                    : b(Blocks.PURPUR_PILLAR));
            if (!down) {
                set(x, 4, z, b(Blocks.PURPUR_BLOCK));
                set(x, 5, z, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
            } else {
                // Its top lies in the grass of chorus beside it.
                set(x, 1, z + (z > 0 ? -1 : 1), slab(Blocks.PURPUR_SLAB, false));
            }
        }
        // Chorus at the plinth's foot on two sides.
        for (int i = 0; i < 2; i++) {
            int side = (int) (rand(70 + i) * 4);
            int x = side == 0 ? -5 : side == 1 ? 5 : (int) (rand(72 + i) * 5) - 2;
            int z = side == 2 ? -5 : side == 3 ? 5 : (int) (rand(74 + i) * 5) - 2;
            if (floating) continue;
            set(x, 0, z, Blocks.END_STONE.defaultBlockState());
            set(x, 1, z, Blocks.CHORUS_PLANT.defaultBlockState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true));
            set(x, 2, z, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE));
        }
        RiftShrine.build(this::set, 0, 0, 0, seed ^ pair.getLeastSignificantBits());
        gate(this, 0, RiftShrine.GATE_DY, 0, pair, 1, ref);
        // The builders' urn on the plinth, and now and then a spent Void Altar opposite it: an Overcharge stop.
        if (inClip(URN.getX(), URN.getY(), URN.getZ())) {
            BlockPos at = at(URN.getX(), URN.getY(), URN.getZ());
            level().getChunk(at).removeBlockEntity(at);
            set(URN.getX(), URN.getY(), URN.getZ(), io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at.asLong()), at, SHRINE_URN);
        }
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()) && rand(90) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraShrineAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level(), at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
        // The canopy's chain column stays bare: the far gate was never chained.
        for (int y = RiftShrine.GATE_DY + 1; y <= RiftShrine.GATE_DY + 3; y++) set(0, y, 0, Blocks.AIR.defaultBlockState());
    }
}
