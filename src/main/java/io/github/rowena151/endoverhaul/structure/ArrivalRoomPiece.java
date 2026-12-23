package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The arrival room on a satellite island: an open ruined room (no roof, so you arrive inside it) with the lit return
 * frame, a broken frame as a hint that frames are just objects, and the island's Rift Gate half, open out to the
 * Eyrie and chained only on the Eyrie's side. Origin is the floor block at the island's center.
 */
public class ArrivalRoomPiece extends BuildPiece {
    private static final int R = 6;
    private static final BlockState BRICKS = Blocks.END_STONE_BRICKS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** The Eyrie's room: its 3x3 portal ({@link EyriePortal}) and the ring of chained halves, no broken frame. */
    private final boolean eyrie;
    /** A satellite's room saved before {@link ArrivalRoomRuin}: its chunks still to generate finish the first room. */
    private final boolean legacy;
    /**
     * A satellite's ruin with its seeded plan ({@link ArrivalRoomRuin.Plan}); a ruin saved before the plans keeps the
     * plain 13x13 square, so its chunks still to generate finish the room they began.
     */
    final boolean planned;

    public ArrivalRoomPiece(BlockPos center, long seed, boolean eyrie) {
        super(ModStructures.ARRIVAL_ROOM_PIECE.get(), center, seed,
                eyrie ? EyrieLanding.box(center) : box(center, ArrivalRoomRuin.REACH));
        this.eyrie = eyrie;
        this.legacy = false;
        this.planned = !eyrie;
    }

    public ArrivalRoomPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.ARRIVAL_ROOM_PIECE.get(), tag);
        this.eyrie = tag.getBoolean("eyrie");
        this.legacy = !eyrie && !tag.contains("ruin");
        this.planned = !eyrie && tag.getBoolean("plan");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("eyrie", eyrie);
        if (!eyrie && !legacy) tag.putBoolean("ruin", true);
        if (planned) tag.putBoolean("plan", true);
    }

    /** What the room shows of the builders ({@link ArrivalStory}). */
    public int story() {
        return ArrivalStory.of(this);
    }

    /** An urn at (x, y, z) that holds what the arrival court's does. */
    void urn(int x, int y, int z) {
        if (!inClip(x, y, z)) return;
        BlockPos at = at(x, y, z);
        level().getChunk(at).removeBlockEntity(at);
        set(x, y, z, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at.asLong()), at, ArrivalCourtPiece.POT_LOOT);
    }

    private static BoundingBox box(BlockPos c, int r) {
        return new BoundingBox(c.getX() - r, c.getY() - 4 - ArrivalRoomRuin.FOUNDATION, c.getZ() - r, c.getX() + r, c.getY() + 8, c.getZ() + r);
    }

    private void latticeHalf(int x, int y, int z, Satellite s, int side) {
        if (!inClip(x, y, z)) return;
        BlockPos p = at(x, y, z);
        // Chained only on the dragon's side (w3-portals): the Eyrie half shows chains and will not send; the satellite
        // half is lit and open out to the Eyrie, only bound in place (mined, it drops nothing) while its link is chained.
        level().setBlock(p, ModRift.RIFT_GATE.get().defaultBlockState()
                .setValue(RiftGateBlock.CHAINED, side == io.github.rowena151.endoverhaul.rift.RiftNetwork.EYRIE_SIDE
                        || io.github.rowena151.endoverhaul.config.DragonPortalConfig.lock()) // the arrival room's seal (dragonPortal.lock)
                .setValue(RiftGateBlock.BOUND, true), 2);
        if (level().getBlockEntity(p) instanceof RiftGateBlockEntity be) be.set(RiftLattice.pairId(seed, s), side, RiftLattice.ref(s));
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        // With the Eyrie Spire the Eyrie has no room: its portal stands in the Spire's forecourt, and only the ring of
        // chained halves is left here.
        if (eyrie && io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spire()) {
            halves();
            return;
        }
        boolean ruin = !eyrie && !legacy;
        if (ruin) ArrivalRoomRuin.room(this); // a satellite's: the ruined hall
        else {
            fill(-R, -3, -R, R, -1, R, Blocks.END_STONE.defaultBlockState()); // foundation, in case the island is thin here
            fill(-R, 0, -R, R, 0, R, BRICKS);
            fill(-R, 1, -R, R, 6, R, AIR);
            // Ruined walls, 1–3 high with gaps.
            for (int i = -R; i <= R; i++) {
                for (int[] w : new int[][] {{i, -R}, {i, R}, {-R, i}, {R, i}}) {
                    int h = (int) (rand(w[0] * 31 + w[1] * 7) * 4);
                    if (h > 0) fill(w[0], 1, w[1], w[0], h, w[1], (w[0] + w[1]) % 3 == 0 ? Blocks.PURPUR_PILLAR.defaultBlockState() : BRICKS);
                }
            }
        }
        BlockState frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        if (eyrie) {
            // The Eyrie's portal: a 3x3 End frame, always lit (where it stands is EyriePortal's to say).
            EyriePortal.build(this::set, EyriePortal.CORNER_DX, 1, EyriePortal.CORNER_DZ);
        } else {
            // Return frame, lit: opening corner two blocks east of the arrival point.
            BlockPos corner = new BlockPos(2, 1, -1);
            List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
            List<net.minecraft.world.item.Item> eyes = io.github.rowena151.endoverhaul.compat.EndRemastered.pick(ring.size() / 2, seed ^ origin.asLong());
            for (int i = 0; i < ring.size(); i++) {
                BlockPos r = ring.get(i);
                boolean socket = i % 2 == 0;
                if (socket) frameEye(r.getX(), r.getY(), r.getZ(), frame.setValue(ThresholdFrameBlock.SOCKET, true), i / 2 < eyes.size() ? eyes.get(i / 2) : null);
                else set(r.getX(), r.getY(), r.getZ(), frame);
            }
            for (BlockPos o : ThresholdFrameBlock.opening(corner)) set(o.getX(), o.getY(), o.getZ(), ModBlocks.THRESHOLD_PORTAL.get().defaultBlockState());
        }
        if (!ruin) {
            set(-R, 3, -R, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
            set(R, 3, R, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        }
        if (eyrie) {
            halves();
            return;
        }
        if (ruin) ArrivalRoomRuin.dress(this);
        // Broken frame in the south-west corner.
        set(-4, 1, 3, frame);
        set(-3, 1, 4, frame.setValue(ThresholdFrameBlock.SOCKET, true));
        set(-5, 1, 4, Blocks.END_STONE_BRICK_SLAB.defaultBlockState());
        // The island's own Rift Gate half, pre-paired with a half on the Eyrie: open from here out to the Eyrie without a
        // key; the way back from the Eyrie is chained until a Trial Key or the dragon's death frees it.
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Satellite s = l.nearestSatellite(origin.getX() / (double) e, origin.getZ() / (double) e);
        shrineHalf(RiftLattice.SAT_DX, RiftLattice.SAT_DZ, s, 0);
    }

    /**
     * The shrine at (dx, dz) on the room's floor, the half floating over its centre. No chain column: a satellite's half
     * is open out to the Eyrie (only the Eyrie's halves hang chains), and nothing over it catches a pearl.
     */
    private void shrineHalf(int dx, int dz, Satellite s, int side) {
        RiftShrine.build(this::set, dx, 0, dz, seed ^ ((long) s.index() * 31 + side));
        latticeHalf(dx, RiftShrine.GATE_DY, dz, s, side);
    }

    /**
     * One chained half per satellite, in a ring facing it ({@link EyrieLanding}): every satellite's link arrives here
     * without a key, and each half sends back once a Trial Key or the dragon's death frees its chains.
     */
    private void halves() {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(origin.getX() / (double) e, origin.getZ() / (double) e);
        // The paving only round the Spire's forecourt: without the Spire the old room stands here.
        if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spire()) EyrieLanding.ring(this::set, this::surface, seed, c, e, origin.getX(), origin.getZ());
        List<Satellite> sats = c.satellites();
        int[] rel = new int[sats.size() * 2];
        for (int i = 0; i < sats.size(); i++) {
            int[] xz = RiftLattice.eyrieHalf(c, sats.get(i), e);
            rel[2 * i] = xz[0] - origin.getX();
            rel[2 * i + 1] = xz[1] - origin.getZ();
        }
        boolean[] grand = EyrieLanding.grand(rel);
        for (int i = 0; i < sats.size(); i++) {
            Satellite s = sats.get(i);
            int dx = rel[2 * i], dz = rel[2 * i + 1];
            Direction out = EyrieLanding.outward(dx, dz);
            // The shrine on an End Stone plinth founded on the ground, the half floating under its keystone (T8).
            int r = EyrieShrine.R;
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) {
                    if (!EyrieShrine.footprint(x, z, out, grand[i])) continue;
                    fill(dx + x, -3, dz + z, dx + x, -1, dz + z, Blocks.END_STONE.defaultBlockState());
                    foundation(dx + x, -4, dz + z, Blocks.END_STONE.defaultBlockState(), EyrieLanding.FOUNDATION);
                }
            EyrieShrine.build(this::set, dx, 0, dz, out, seed ^ ((long) s.index() * 31 + 1), grand[i]);
            latticeHalf(dx, EyrieShrine.GATE_DY, dz, s, 1);
            fill(dx, EyrieShrine.GATE_DY + 1, dz, dx, EyrieShrine.GATE_DY + io.github.rowena151.endoverhaul.rift.RiftGates.CHAIN_COLUMN, dz, EyrieShrine.chain());
        }
    }

    /** The top solid block of relative column (x, z) within the piece's height, as a relative y; null over the void. */
    private Integer surface(int x, int z) {
        if (!inClip(x, 0, z)) return null;
        for (int y = 6; y >= -EyrieLanding.FOUNDATION; y--) {
            BlockState b = level().getBlockState(at(x, y, z));
            if (!b.isAir() && b.getFluidState().isEmpty() && b.isSolid()) return y;
        }
        return null;
    }
}
