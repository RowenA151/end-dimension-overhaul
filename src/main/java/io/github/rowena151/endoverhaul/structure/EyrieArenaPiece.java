package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The perch (an end-stone dais with a bedrock post the dragon lands on, ringed by an exit portal that lights when it dies) and the ring of obsidian pillars, each topped
 * with bedrock and an End Crystal; the two shortest are caged. Origin is the perch floor.
 */
public class EyrieArenaPiece extends BuildPiece {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /**
     * The exit portal around the post, about vanilla's size (24 cells to its 20) (Rowen: "the eyrie arena needs a full sized end portal"): a
     * bedrock bowl of this squared radius (the loops reach 3 blocks, so keep it at most 18), rimmed in bedrock out to radius 4, empty until the dragon dies. The post's foot
     * stays obsidian, so the perch floor is still found under the post.
     */
    public static final int PORTAL_R2 = 8;
    private final CellPos cell;
    /** Each pillar's base, relative to the perch floor (computed from the noise surface at placement). */
    private final int[] bases;
    /** How far the perch floor stands above the ground it was raised from: the hill's height. */
    private final int rise;

    public EyrieArenaPiece(BlockPos origin, long seed, CellPos cell, int[] bases, int rise) {
        super(ModDragon.EYRIE_ARENA_PIECE.get(), origin, seed, box(origin, bases.length, rise));
        this.cell = cell;
        this.bases = bases;
        this.rise = rise;
    }

    public EyrieArenaPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_ARENA_PIECE.get(), tag);
        this.cell = CellPos.fromKey(tag.getLong("cell"));
        this.bases = tag.getIntArray("bases");
        this.rise = tag.getInt("rise");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putLong("cell", cell.key());
        tag.putIntArray("bases", bases);
        tag.putInt("rise", rise);
    }

    private static BoundingBox box(BlockPos o, int count, int rise) {
        int r = Math.max(EndOverhaulConfig.pillarRing() + 6, HILL_TOP + rise + 5), top = 22 + 3 * Math.max(0, count - 1) + 5;
        return new BoundingBox(o.getX() - r, o.getY() - 31 - rise, o.getZ() - r, o.getX() + r, o.getY() + top, o.getZ() + r);
    }

    private List<DragonArena.Pillar> pillars() {
        return DragonArena.pillars(seed, cell, bases.length, EndOverhaulConfig.pillarRing());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        hill();
        // The perch: a dais of end stone bricks ringed in purpur, an obsidian collar and a bedrock post.
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                int d2 = x * x + z * z;
                if (d2 > 36) continue;
                fill(x, -3, z, x, -1, z, Blocks.END_STONE.defaultBlockState());
                set(x, 0, z, d2 > 25 ? Blocks.PURPUR_BLOCK.defaultBlockState() : d2 > 16 ? Blocks.END_STONE_BRICKS.defaultBlockState()
                        : d2 > PORTAL_R2 ? Blocks.BEDROCK.defaultBlockState() : d2 == 0 ? Blocks.OBSIDIAN.defaultBlockState() : AIR);
                fill(x, 1, z, x, 8, z, AIR);
            }
        fill(0, 1, 0, 0, 3, 0, Blocks.BEDROCK.defaultBlockState());
        scorchRings();
        vault();
        // The exit portal's bowl, after the vault (whose stone fills under the dais).
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++)
                if (x * x + z * z > 0 && x * x + z * z <= PORTAL_R2) set(x, -1, z, Blocks.BEDROCK.defaultBlockState());

        List<DragonArena.Pillar> pillars = pillars();
        for (int i = 0; i < pillars.size(); i++) {
            DragonArena.Pillar p = pillars.get(i);
            int r = p.radius();
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++)
                    if (x * x + z * z <= r * r + 1) fill(p.dx() + x, bases[i], p.dz() + z, p.dx() + x, p.height() - 1, p.dz() + z,
                            Blocks.OBSIDIAN.defaultBlockState());
            set(p.dx(), p.height(), p.dz(), Blocks.BEDROCK.defaultBlockState());
            set(p.dx(), p.height() + 1, p.dz(), Blocks.FIRE.defaultBlockState());
            if (p.caged()) cage(p);
            if (inClip(p.dx(), p.height() + 1, p.dz())) {
                EndCrystal crystal = EntityType.END_CRYSTAL.create(level.getLevel());
                if (crystal != null) {
                    BlockPos at = at(p.dx(), p.height() + 1, p.dz());
                    crystal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
                    crystal.setShowBottom(true);
                    level.addFreshEntity(crystal);
                }
            }
        }
    }

    /**
     * Rings of Scorched End Stone round the perch, where the dragon's fire has fallen for ages: the open End Stone
     * ground within {@code ground.scorchedRadius} of the perch, in rings ({@link io.github.rowena151.endoverhaul.ground.GroundMath#scorched}).
     * Only End Stone under open air turns, so the dais and anything built stay as they are.
     */
    /** How far above the dais and how far down the scorched-ring scan looks for ground. */
    private static final int SCORCH_SCAN_UP = 4, SCORCH_SCAN_DOWN = 64;

    private void scorchRings() {
        int radius = Math.min(EndOverhaulConfig.scorchedRadius(), EndOverhaulConfig.pillarRing() + 6);
        BlockState scorched = io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get().defaultBlockState();
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 6 || !io.github.rowena151.endoverhaul.ground.GroundMath.scorched(d, radius, EndOverhaulConfig.scorchedRingPeriod(),
                        EndOverhaulConfig.scorchedRingShare(), io.github.rowena151.endoverhaul.ground.GroundMath.unit(seed, x, 3, z))) continue;
                if (!inClip(x, 0, z)) continue;
                // Scan down for the ground: the _WG heightmaps do not see the hill this piece has just raised.
                BlockPos.MutableBlockPos p = at(x, SCORCH_SCAN_UP, z).mutable();
                for (int k = 0; k < SCORCH_SCAN_DOWN && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
                if (level().getBlockState(p).is(Blocks.END_STONE) && level().getBlockState(p.above()).isAir()) level().setBlock(p, scorched, 2);
            }
    }

    /** The hill's flat top (the dais and a ledge round it), and how far out its foot reaches. */
    public static final int HILL_TOP = 9;

    /**
     * The hill the perch stands on: a rough cone of end stone from the dais down to the ground, stepping out about a
     * block for each block down, its edge broken by a per-column wobble. A column is only filled where there is ground
     * under it within the piece, so the hill never hangs over the void.
     */
    private void hill() {
        if (rise <= 0) return;
        // Never out to the arrival room at the Eyrie centre (perchOffset away), whatever the config.
        int foot = Math.min(HILL_TOP + rise + 2, EndOverhaulConfig.perchOffset() - 14);
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        for (int x = -foot; x <= foot; x++)
            for (int z = -foot; z <= foot; z++) {
                double d = Math.sqrt(x * x + z * z);
                int wobble = (int) (Math.floorMod(net.minecraft.util.Mth.getSeed(x, (int) cell.key(), z) ^ seed, 5L)) - 2;
                int top = d <= HILL_TOP ? 0 : (int) Math.round(-(d - HILL_TOP) * 0.95) + (d > HILL_TOP + 2 ? wobble : 0);
                if (top < -rise - 1 || d > foot) continue;
                if (!inClip(x, top, z)) continue;
                int bottom = Integer.MIN_VALUE;
                for (int y = top - 1; y >= -31 - rise; y--) {
                    BlockState under = level().getBlockState(at(x, y, z));
                    if (!under.isAir() && under.getFluidState().isEmpty()) {
                        bottom = y + 1;
                        break;
                    }
                }
                if (bottom == Integer.MIN_VALUE || bottom > top) continue;
                fill(x, bottom, z, x, top - 1, z, stone);
                if (d > 6) set(x, top, z, stone);
            }
    }

    /**
     * The Eyrie Vault: the dragon sits on its hoard. A chamber under the dais, reached by a ladder shaft from its south
     * rim, with a vault keyed to a Dragon Scale. It stays sealed while the cluster's dragon lives.
     */
    private void vault() {
        BlockState stone = Blocks.END_STONE.defaultBlockState(), bricks = Blocks.END_STONE_BRICKS.defaultBlockState();
        fill(-4, -8, -4, 4, -1, 7, stone);
        fill(-3, -7, -3, 3, -7, 5, bricks);
        fill(-3, -6, -3, 3, -4, 5, AIR);
        fill(-3, -3, -3, 3, -3, 5, bricks);
        // The shaft: a ladder against its south wall from the dais rim down to the chamber.
        fill(0, -6, 6, 0, 0, 6, AIR);
        fill(0, -6, 7, 0, 0, 7, bricks);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH);
        fill(0, -6, 6, 0, 0, 6, ladder);
        set(-2, -4, -3, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.SOUTH));
        set(2, -4, -3, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.SOUTH));
        fill(-1, -6, -3, 1, -5, -3, Blocks.PURPUR_PILLAR.defaultBlockState());
        set(0, -6, -2, Blocks.OBSIDIAN.defaultBlockState());
        if (inClip(0, -5, -2)) {
            BlockPos v = at(0, -5, -2);
            level().setBlock(v, io.github.rowena151.endoverhaul.registry.ModEnchanting.EYRIE_VAULT.get().defaultBlockState().setValue(net.minecraft.world.level.block.VaultBlock.FACING, Direction.SOUTH), 2);
            if (level().getBlockEntity(v) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity vault) {
                vault.setConfig(new net.minecraft.world.level.block.entity.vault.VaultConfig(io.github.rowena151.endoverhaul.dragon.EyrieRewards.VAULT_LOOT,
                        4.0, 4.5, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()),
                        java.util.Optional.empty()));
            }
        }
    }

    private void cage(DragonArena.Pillar p) {
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean side = Math.abs(x) == 2 || Math.abs(z) == 2;
                    if (y == 3 || side) {
                        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                                .setValue(IronBarsBlock.NORTH, z != -2 || y == 3).setValue(IronBarsBlock.SOUTH, z != 2 || y == 3)
                                .setValue(IronBarsBlock.WEST, x != -2 || y == 3).setValue(IronBarsBlock.EAST, x != 2 || y == 3);
                        set(p.dx() + x, p.height() + y, p.dz() + z, bars);
                    }
                }
    }
}
