package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModShelf;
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
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * An offshoot dungeon's island (change plan, Dec 21): the far end of a satellite's {@link RiftExtras.Kind#DUNGEON} gate.
 * A round arena of radius {@code dungeons.islandRadius} on its own knot of End Stone (founded down to the ground where
 * there is any), a ring of pillars with end rods, the Trial Core on a dais in the middle, the Trial Vault facing it
 * across the floor, and the gate home floating on a plate at the arena's near rim, exactly at the gate's planned far
 * point. Its stone follows the biome it stands in ({@link Palette}); its waves and loot follow the biome and life at run
 * time ({@code dungeon_themes}).
 *
 * <p>Built through the piece's clipped setter, so it is safe in parallel world generation. Origin: the arena floor's middle.
 */
public class DungeonIslandPiece extends BuildPiece {
    /** The stone of an arena, by the biome it stands in. */
    public enum Palette {
        SLATE, OBSIDIAN, PURPUR, FIRST, CHORUS;

        public static Palette of(String biome) {
            return switch (biome) {
                case "endoverhaul:obsidian_wastes" -> OBSIDIAN;
                case "endoverhaul:crystal_shelf", "endoverhaul:inverted_shelf", "endoverhaul:void_kelp_forest" -> PURPUR;
                case "endoverhaul:first_margin", "endoverhaul:ribbons" -> FIRST;
                case "endoverhaul:chorus_grove", "endoverhaul:duskcap_forest", "endoverhaul:breath_fen" -> CHORUS;
                default -> SLATE;
            };
        }
    }

    private final UUID pair;
    private final String ref;
    private final int radius, gateX, gateZ;
    private final boolean floating;
    private final Palette palette;

    /** {@code gateX, gateZ} are the gate's piece-local column (on the near rim). */
    public DungeonIslandPiece(BlockPos origin, long seed, RiftExtras.Extra x, int radius, int gateX, int gateZ, boolean floating, Palette palette) {
        super(ModDungeons.DUNGEON_ISLAND_PIECE.get(), origin, seed, new BoundingBox(origin.getX() - radius - 2, origin.getY() - 26, origin.getZ() - radius - 2,
                origin.getX() + radius + 2, origin.getY() + 10, origin.getZ() + radius + 2));
        this.pair = x.pair(seed);
        this.ref = x.ref();
        this.radius = radius;
        this.gateX = gateX;
        this.gateZ = gateZ;
        this.floating = floating;
        this.palette = palette;
    }

    public DungeonIslandPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDungeons.DUNGEON_ISLAND_PIECE.get(), tag);
        this.pair = tag.getUUID("pair");
        this.ref = tag.getString("ref");
        this.radius = tag.getInt("radius");
        this.gateX = tag.getInt("gx");
        this.gateZ = tag.getInt("gz");
        this.floating = tag.getBoolean("floating");
        Palette p;
        try {
            p = Palette.valueOf(tag.getString("palette"));
        } catch (IllegalArgumentException e) {
            p = Palette.SLATE;
        }
        this.palette = p;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putUUID("pair", pair);
        tag.putString("ref", ref);
        tag.putInt("radius", radius);
        tag.putInt("gx", gateX);
        tag.putInt("gz", gateZ);
        tag.putBoolean("floating", floating);
        tag.putString("palette", palette.name());
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    /** Floor, accent (rings and dais) and pillar stone of the palette. */
    private BlockState[] stones() {
        return switch (palette) {
            case OBSIDIAN -> new BlockState[] {b(Blocks.OBSIDIAN), b(ModGround.POLISHED_VOID_SLATE.get()), b(Blocks.CRYING_OBSIDIAN)};
            case PURPUR -> new BlockState[] {b(Blocks.PURPUR_BLOCK), b(ModGround.VOID_SLATE_TILES.get()), b(Blocks.PURPUR_PILLAR)};
            case FIRST -> new BlockState[] {b(Blocks.END_STONE_BRICKS), b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), b(Blocks.PURPUR_PILLAR)};
            case CHORUS -> new BlockState[] {b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), b(Blocks.END_STONE_BRICKS), b(ModGround.VOID_SLATE_BRICKS.get())};
            default -> new BlockState[] {b(ModGround.VOID_SLATE_TILES.get()), b(ModGround.POLISHED_VOID_SLATE.get()), b(ModGround.VOID_SLATE_BRICKS.get())};
        };
    }

    /** Where the vault stands (piece-local x, z): across the core from the gate. */
    public static int[] vaultSpot(int gateX, int gateZ) {
        double len = Math.max(1, Math.hypot(gateX, gateZ));
        return new int[] {(int) Math.round(-gateX / len * 4), (int) Math.round(-gateZ / len * 4)};
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        BlockState[] s = stones();
        BlockState floor = s[0], accent = s[1], pillar = s[2], air = b(Blocks.AIR), stone = b(Blocks.END_STONE);
        int r = radius;
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                double d = Math.hypot(x, z);
                if (d > r + 0.5) continue;
                // The island's knot under the floor, tapering; founded to the ground below where there is ground.
                int depth = (int) Math.round((1 - d / (r + 1)) * 12) + 2 + (int) (rand(x * 31 + z) * 2);
                for (int y = -1; y >= -depth; y--) set(x, y, z, y < -3 && rand(500 + x * 37 + z * 3 + y) < 0.25 ? b(ModEndStone.END_COBBLESTONE.get()) : stone);
                if (!floating) foundation(x, -depth - 1, z, stone, 16);
                boolean rim = d > r - 1.5;
                boolean ring = Math.abs(d - 7) < 0.5 || Math.abs(d - 3) < 0.5;
                set(x, 0, z, rim ? accent : ring ? accent : floor);
                for (int y = 1; y <= 9; y++) set(x, y, z, air);
            }
        // The ring of pillars round the rim, an end rod on each (the arena's lights).
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = (int) Math.round(Math.cos(a) * (r - 1)), pz = (int) Math.round(Math.sin(a) * (r - 1));
            if (Math.abs(px - gateX) <= 2 && Math.abs(pz - gateZ) <= 2) continue; // leave the way to the gate open
            int h = 3 + (rand(700 + i) < 0.3 ? -1 : 0);
            for (int y = 1; y <= h; y++) set(px, y, pz, pillar);
            set(px, h + 1, pz, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        }
        // The dais and the Trial Core.
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) set(x, 0, z, accent);
        set(0, 1, 0, ModDungeons.TRIAL_CORE.get().defaultBlockState());
        // The vault across the floor from the gate, facing the core.
        int[] v = vaultSpot(gateX, gateZ);
        Direction face = Math.abs(v[0]) >= Math.abs(v[1]) ? (v[0] > 0 ? Direction.WEST : Direction.EAST) : (v[1] > 0 ? Direction.NORTH : Direction.SOUTH);
        set(v[0], 0, v[1], accent);
        set(v[0], 1, v[1], ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, face));
        // The gate home on its plate at the near rim, a shelf bud under it as at every waystone.
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) set(gateX + x, 0, gateZ + z, b(ModGround.POLISHED_VOID_SLATE.get()));
        set(gateX, 1, gateZ, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
        RiftWaystonePiece.gate(this, gateX, RiftWaystonePiece.GATE_DY, gateZ, pair, 1, ref);
        for (int[] c : new int[][] {{-1, -1}, {1, 1}})
                set(gateX + c[0], 1, gateZ + c[1], Blocks.SEA_LANTERN.defaultBlockState());
    }
}
