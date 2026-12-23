package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModRift;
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
 * <li>a <b>waystone</b> (the near half, side 0) just outside a satellite's arrival room, built by whoever needed the way ({@link Waystones}):
 * the builders' way out to the trial grounds (a tall arch hung with teal lamps; pale ones where the gate leads to a shrine or
 * crypt), the stand a <b>Keeper</b> was chained in (a {@link RiftExtras.Kind#TARGET} gate's, lit soul blue), or the First's own ring
 * (a {@link RiftExtras.Kind#WELL} gate's), so the three read apart from afar;</li>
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
                : new BoundingBox(origin.getX() - Waystones.REACH, origin.getY() - Waystones.FOOTING, origin.getZ() - Waystones.REACH,
                        origin.getX() + Waystones.REACH, origin.getY() + Waystones.TOP, origin.getZ() + Waystones.REACH));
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
        else near();
    }

    /** The cardinal nearest the way the gate leads. */
    private Direction ahead() {
        return Direction.fromYRot(Math.toDegrees(bearing) - 90);
    }

    /** A near half: the gate, and what its makers raised round it ({@link Waystones}). */
    private void near() {
        Waystones w = new Waystones(this, ahead());
        if (target) w.keeperStand();
        else if (well) w.firstRing();
        else w.wayOut(dungeon ? ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState() : ModTearPond.PALE_FROGLIGHT.get().defaultBlockState());
        gate(this, 0, GATE_DY, 0, pair, 0, ref);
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
