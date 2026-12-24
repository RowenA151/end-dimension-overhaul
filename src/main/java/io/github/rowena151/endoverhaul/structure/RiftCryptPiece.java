package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * An extra Rift Gate's crypt ({@link RiftExtras}): a short dungeon cut into an island, the gate's far half floating in
 * its first room, so a hop through the gate lands you inside. Layout (x across, z south, y up from the floor):
 * <ul>
 * <li>the gate chamber (9x9 inside): the lit half over a slate dais with shelf crystals budding toward it, an obsidian
 * and void slate ring in the floor under a void slate keystone (no crying obsidian near a gate: it read as "crying
 * obsidian opens it"), soul lanterns, two murals either side of the way out;</li>
 * <li>a stair north from it up to the island's top, ending in a little arch;</li>
 * <li>the west gallery: the First's own niches down its walls, shulkers in some of them now ({@code riftExtras.cryptShulkers});</li>
 * <li>the east reliquary: a dais under a mural, a Cracked Vault ({@code vault/rift_crypt}, once per player) between two
 * urns (decorated pots with a little loot);</li>
 * <li>the south ossuary: two biers, the heads toward the gate, endermites in it ({@code riftExtras.cryptEndermites}), an urn on a crying-obsidian altar, part of its
 * ceiling fallen in.</li>
 * </ul>
 * End Stone Bricks worn and mossy in patches, purpur crumbling, no furniture. Origin: the gate chamber's floor middle.
 */
public class RiftCryptPiece extends RuinBuild {
    public static final ResourceKey<LootTable> POT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/rift_crypt"));
    /** The reliquary's Cracked Vault ({@code structureLoot.cryptVault}): opened by hand once per player. */
    public static final ResourceKey<LootTable> VAULT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/rift_crypt"));
    /** The gate chamber's ceiling over its floor (cover above it is checked by the structure). */
    public static final int CEILING = 6;
    /** How far the piece reaches from its origin across (x) and south (z). */
    public static final int REACH = 13;

    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
    private static final BlockState SOUL_LANTERN = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    private final UUID pair;
    private final String ref;
    /** The island's top over the floor at the stair's mouth: the stair climbs this far. */
    private final int top;

    public RiftCryptPiece(BlockPos origin, long seed, RiftExtras.Extra x, int top) {
        super(ModStructures.RIFT_CRYPT_PIECE.get(), origin, seed, new BoundingBox(origin.getX() - REACH, origin.getY() - 2, origin.getZ() - 8 - top,
                origin.getX() + REACH, origin.getY() + top + 9, origin.getZ() + REACH));
        this.pair = x.pair(seed);
        this.ref = x.ref();
        this.top = top;
    }

    public RiftCryptPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.RIFT_CRYPT_PIECE.get(), tag);
        this.pair = tag.getUUID("pair");
        this.ref = tag.getString("ref");
        this.top = tag.getInt("top");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putUUID("pair", pair);
        tag.putString("ref", ref);
        tag.putInt("top", top);
    }

    @Override
    protected List<BoundingBox> interiors() {
        List<BoundingBox> in = new ArrayList<>();
        in.add(new BoundingBox(-4, 1, -4, 4, CEILING - 1, 4)); // the gate chamber
        in.add(new BoundingBox(-11, 1, -3, -7, 4, 3)); // the gallery
        in.add(new BoundingBox(7, 1, -3, 11, 4, 3)); // the reliquary
        in.add(new BoundingBox(-3, 1, 7, 3, 4, 11)); // the ossuary
        in.add(new BoundingBox(-6, 1, -1, -5, 3, 1));
        in.add(new BoundingBox(5, 1, -1, 6, 3, 1));
        in.add(new BoundingBox(-1, 1, 5, 1, 3, 6));
        in.add(new BoundingBox(-1, 1, -5, 1, 4, -5));
        in.add(new BoundingBox(-1, 2, -7 - top, 1, top + 7, -6)); // the stair and the air over it
        return in;
    }

    // ---- the End palette (as the Keeper's dungeon) ----

    @Override
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 23);
        // Rooms sit on a dark footing of void slate (not the stair, which climbs to the daylight).
        if (y == 1 && z > -6 && r > 0.3) return ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        if (r < 0.1) return ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState();
        if (r < 0.18) return ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState();
        if (r < 0.24) return ModLith.WORN_END_STONE.get().defaultBlockState();
        return BRICKS;
    }

    @Override
    protected BlockState rock(int x, int y, int z) {
        return END_STONE;
    }

    @Override
    protected BlockState loose() {
        return ModEndStone.END_COBBLESTONE.get().defaultBlockState();
    }

    @Override
    protected BlockState debris(int x, int y, int z) {
        double r = roll(x, y, z, 41);
        if (r < 0.4) return loose();
        if (r < 0.6) return ModEndStone.MOSSY_END_COBBLESTONE.get().defaultBlockState();
        return wall(x, y, z);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        encase(-5, 0, -5, 5, CEILING, 5);
        encase(-12, 0, -4, -6, 5, 4);
        encase(6, 0, -4, 12, 5, 4);
        encase(-4, 0, 6, 4, 5, 12);
        chamber();
        gallery();
        reliquary();
        ossuary();
        doors();
        stair();
    }

    private void doors() {
        fill(-6, 1, -1, -5, 3, 1, AIR);
        fill(5, 1, -1, 6, 3, 1, AIR);
        fill(-1, 1, 5, 1, 3, 6, AIR);
        fill(-1, 1, -5, 1, 4, -5, AIR);
        // Purpur jambs and a chiselled keystone over each side door, seen from the chamber.
        for (int s = -1; s <= 1; s += 2) {
            set(5 * s, 3, -1, stair(Blocks.PURPUR_STAIRS, Direction.SOUTH, true));
            set(5 * s, 3, 1, stair(Blocks.PURPUR_STAIRS, Direction.NORTH, true));
            set(5 * s, 4, 0, io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        }
        set(-1, 3, 5, stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
        set(1, 3, 5, stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
        set(0, 4, 5, io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
    }

    private void chamber() {
        shell(-5, 0, -5, 5, CEILING, 5);
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.hypot(x, z);
                BlockState s = d < 1.6 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                        : d < 2.6 ? ModGround.VOID_SLATE_TILES.get().defaultBlockState()
                        : d < 3.6 ? ((x + z) % 2 == 0 ? OBSIDIAN : ModGround.VOID_SLATE_BRICKS.get().defaultBlockState())
                        : purpur(x, 0, z);
                set(x, 0, z, s);
            }
        // Crystals budding toward the floating gate, as on the satellites' shrines.
        for (Direction d : Direction.Plane.HORIZONTAL)
            set(d.getStepX(), 1, d.getStepZ(), (d.get2DDataValue() % 2 == 0 ? ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get() : ModShelf.SMALL_SHELF_CRYSTAL_BUD.get())
                    .defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
        RiftWaystonePiece.gate(this, 0, RiftWaystonePiece.GATE_DY, 0, pair, 1, ref);
        // Pilasters in the corners, corbels round the ceiling, lanterns on chains between.
        for (int[] c : new int[][] {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}})
            for (int y = 1; y < CEILING; y++) set(c[0], y, c[1], y == 3 ? OBSIDIAN : pillar(c[0], y, c[1]));
        corbels(-4, -4, 4, 4, CEILING - 1);
        for (int[] c : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            set(c[0], CEILING - 1, c[1], CHAIN);
            set(c[0], CEILING - 2, c[1], SOUL_LANTERN);
        }
        set(0, CEILING, 0, ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
        // Designs 0 to 2 only: the later ones show the Overworld builders' work, long after this grave was closed.
        mural(-4, 4, -5, Direction.NORTH, (int) (rand(1) * 3), 2, 3);
        mural(3, 4, -5, Direction.NORTH, (int) (rand(2) * 3), 2, 3);
        sconce(-5 + 1, 2, 3, Direction.EAST);
        sconce(5 - 1, 2, -3, Direction.WEST);
    }

    /** The gallery's niches, two over two, in the order Shulkers take them. */
    private static final int[][] NICHES = {{-12, 1, -2}, {-12, 3, 2}, {-10, 1, 4}, {-8, 3, -4}, {-12, 3, -2}, {-12, 1, 2}, {-10, 3, -4}, {-8, 1, 4},
            {-10, 1, -4}, {-8, 1, -4}, {-10, 3, 4}, {-8, 3, 4}};

    private void gallery() {
        shell(-12, 0, -4, -6, 5, 4);
        for (int x = -11; x <= -7; x++)
            for (int z = -3; z <= 3; z++) set(x, 0, z, z == 0 ? OBSIDIAN : purpur(x, 0, z));
        for (int z = -3; z <= 3; z += 6) {
            pilaster(-9, z, 0, 4, z < 0 ? Direction.SOUTH : Direction.NORTH);
        }
        sconce(-11, 3, 0, Direction.EAST);
        // niches the First cut for their own, two over two: the Shulkers took the ones nobody was laid in
        int n = Math.min(NICHES.length, EndOverhaulConfig.riftExtraShulkers());
        for (int i = 0; i < NICHES.length; i++) niche(NICHES[i][0], NICHES[i][1], NICHES[i][2], i < n);
        for (int i = 0; i < n; i++) spawn(EntityType.SHULKER, NICHES[i][0], NICHES[i][1], NICHES[i][2]);
    }

    /** A niche in a wall of the gallery, its back a block further on: a Shulker's, empty, or closed on whoever lies there. */
    private void niche(int x, int y, int z, boolean taken) {
        set(x - (x == -12 ? 1 : 0), y, z + (x == -12 ? 0 : Integer.signum(z)), ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
        set(x, y + 1, z, PURPUR);
        double r = roll(x, y, z, 95);
        set(x, y, z, taken || r < 0.45 ? AIR : ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        if (!taken && r < 0.2) candles(x, y, z, 96);
    }

    private void reliquary() {
        shell(6, 0, -4, 12, 5, 4);
        for (int x = 7; x <= 11; x++)
            for (int z = -3; z <= 3; z++) set(x, 0, z, x >= 10 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState() : wall(x, 0, z));
        // The dais: a step of slate stairs before three urns.
        for (int z = -3; z <= 3; z++) set(10, 1, z, stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), Direction.EAST, false));
        boolean vault = io.github.rowena151.endoverhaul.config.StructureLootConfig.cryptVault();
        for (int z = -2; z <= 2; z += 2) {
            set(11, 1, z, ModGround.POLISHED_VOID_SLATE.get().defaultBlockState());
            if (!inClip(11, 2, z)) continue;
            BlockPos p = at(11, 2, z);
            if (z == 0 && vault) {
                // The reliquary's prize, worth the shulker gallery: a Cracked Vault that opens once for each player.
                level().getChunk(p).removeBlockEntity(p);
                set(11, 2, z, io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                        .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, Direction.WEST));
                if (level().getBlockEntity(p) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity v) v.setLoot(VAULT_LOOT);
                continue;
            }
            urn(11, 2, z);
        }
        candles(11, 2, -1, 80);
        candles(11, 2, 1, 81);
        mural(12, 4, -1, Direction.EAST, (int) (rand(3) * 3), 3, 2);
        // Hung high and to one side, clear of the line from the door to the vault.
        set(8, 4, -2, SOUL_LANTERN);
        set(8, 4, 2, SOUL_LANTERN);
    }

    private void urn(int x, int y, int z) {
        if (!inClip(x, y, z)) return;
        BlockPos p = at(x, y, z);
        set(x, y, z, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ p.asLong()), p, POT_LOOT);
    }

    private void ossuary() {
        shell(-4, 0, 6, 4, 5, 12);
        for (int x = -3; x <= 3; x++)
            for (int z = 7; z <= 11; z++) set(x, 0, z, roll(x, 0, z, 90) < 0.3 ? loose() : wall(x, 0, z));
        set(0, 1, 11, CRYING);
        set(-1, 1, 11, stair(Blocks.PURPUR_STAIRS, Direction.EAST, false));
        set(1, 1, 11, stair(Blocks.PURPUR_STAIRS, Direction.WEST, false));
        urn(0, 2, 11); // an offering left on the altar, for whoever clears the endermites
        sconce(0, 4, 11, Direction.DOWN);
        candles(-2, 1, 10, 91);
        candles(2, 1, 8, 92);
        caveIn(rand(93) < 0.5 ? -2 : 2, 9, 0, 5, 1);
        // laid with their heads toward the gate, a light at each head
        for (int s = -1; s <= 1; s += 2) {
            set(3 * s, 1, 7, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            candles(3 * s, 2, 7, 94 + s);
            for (int z = 8; z <= 9; z++) {
                set(3 * s, 1, z, BRICKS);
                set(3 * s, 2, z, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
            }
        }
        int n = Math.min(4, EndOverhaulConfig.riftExtraEndermites());
        int[][] spots = {{0, 8}, {-2, 9}, {2, 10}, {1, 9}};
        for (int i = 0; i < n; i++) spawn(EntityType.ENDERMITE, spots[i][0], 1, spots[i][1]);
    }

    /** The stair north to the island's top, a little arch at its mouth. */
    private void stair() {
        BlockState step = stair(Blocks.END_STONE_BRICK_STAIRS, Direction.NORTH, false);
        for (int k = 0; k <= top; k++) {
            int z = -6 - k, f = k + 1;
            for (int x = -2; x <= 2; x++) {
                boolean side = Math.abs(x) == 2;
                for (int y = 0; y < f; y++) set(x, y, z, wall(x, y, z));
                if (side) {
                    // Walls while underground; above the island they stop.
                    for (int y = f; y <= f + 4 && y <= top; y++) set(x, y, z, wall(x, y, z));
                    continue;
                }
                set(x, f, z, k == top ? wall(x, f, z) : step);
                for (int y = f + 1; y <= f + 4; y++) set(x, y, z, AIR);
                if (f + 5 <= top) set(x, f + 5, z, x == 0 ? wall(x, f + 5, z) : stair(Blocks.END_STONE_BRICK_STAIRS, x < 0 ? Direction.WEST : Direction.EAST, true));
            }
            if (k % 4 == 2 && f + 3 <= top) sconce(0, f + 4, z, Direction.DOWN);
        }
        // The mouth: purpur posts and a slab lintel where the stair breaks out.
        int z = -6 - top, f = top + 1;
        for (int s = -2; s <= 2; s += 4) {
            for (int y = f + 1; y <= f + 3; y++) set(s, y, z, pillar(s, y, z));
            set(s, f + 4, z, PURPUR);
        }
        for (int x = -1; x <= 1; x++) set(x, f + 4, z, slab(Blocks.PURPUR_SLAB, false));
        set(0, f + 4, z, CRYING);
    }

    private void spawn(EntityType<? extends Mob> type, int x, int y, int z) {
        if (!inClip(x, y, z)) return;
        Mob m = type.create(level().getLevel());
        if (m == null) return;
        BlockPos p = at(x, y, z);
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, (float) (rand(x * 31 + z) * 360), 0);
        m.setPersistenceRequired();
        m.finalizeSpawn(level(), level().getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
        level().addFreshEntityWithPassengers(m);
    }
}
