package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Keeper's dungeon, built in code inside an End island (see {@link KeeperDungeonStructure}). Layout (x across, z
 * inward from the shaft, y up from the floor): the entry shaft from the island's top (z 0–4), a broken arch over its
 * mouth; a corridor (z 4–14) with the cocoon's alcove off its east side and the binders' cell, two urns in it, across
 * from that; the Keeper's hall (z 15–31), the Eye over its far door, chains slung between its columns; and the reward
 * room with its vault (z 31–39). End stone bricks cracked and mossy in patches over two courses of void slate, purpur crumbling, obsidian and crying obsidian set in floors and walls,
 * end rods and soul lanterns; no furniture.
 */
public class KeeperDungeonPiece extends RuinBuild {
    /** The hall's ceiling height over the floor. */
    public static final int CEILING = 10;
    /** The Keeper's post (piece-local). */
    public static final BlockPos POST = new BlockPos(11, 1, 23);
    /** The vault (piece-local), the Bound Cocoon hanging in the alcove, and the spawner a config may put there instead. */
    public static final BlockPos VAULT = new BlockPos(11, 1, 38), COCOON = new BlockPos(14, 2, 9), SPAWNER = COCOON.below();
    /** The Shellwards' posts (piece-local), in the order they are filled: either side of the way in, then either side of the
     *  reward room's door. A post by the hall's fallen corner is skipped (its rubble is there), so at most three are used. */
    public static final BlockPos[] WARD_POSTS = {new BlockPos(8, 1, 17), new BlockPos(14, 1, 17), new BlockPos(8, 1, 29), new BlockPos(14, 1, 29)};
    public static final ResourceKey<LootTable> VAULT_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/keeper_dungeon"));
    /** One stack in each of the builders' urns round the vault (decorated pots: no Overworld furniture in the End). */
    public static final ResourceKey<LootTable> POT_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/keeper_dungeon"));

    /** How far the arch over the shaft's mouth stands over the parapet. */
    private static final int ARCH = 6;
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
    private static final BlockState SOUL_LANTERN = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    private static final List<BoundingBox> INTERIORS = List.of(
            new BoundingBox(10, 1, 1, 12, 400, 3), // the shaft
            new BoundingBox(10, 1, 4, 12, 4, 14), // the corridor and its door from the shaft
            new BoundingBox(13, 1, 8, 15, 3, 10), // the cocoon's alcove
            new BoundingBox(3, 1, 6, 9, 4, 10), // the binders' cell and its door
            new BoundingBox(2, 1, 15, 20, 9, 30), // the hall and its door
            new BoundingBox(10, 1, 31, 12, 3, 31), // the reward room's door
            new BoundingBox(7, 1, 32, 15, 6, 38)); // the reward room

    /** The shaft's top over the floor: the first air over the island at the shaft. */
    private final int top;
    private final int murals;

    public KeeperDungeonPiece(BlockPos origin, long seed, int top, int murals) {
        super(ModStructures.KEEPER_DUNGEON_PIECE.get(), origin, seed,
                new BoundingBox(origin.getX(), origin.getY() - 2, origin.getZ() - 2, origin.getX() + 22, origin.getY() + Math.max(CEILING + 1, Math.max(top, 6) + ARCH + 2), origin.getZ() + 40));
        this.top = top;
        this.murals = murals;
    }

    public KeeperDungeonPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.KEEPER_DUNGEON_PIECE.get(), tag);
        this.top = tag.getInt("top");
        this.murals = tag.getInt("murals");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("top", top);
        tag.putInt("murals", murals);
    }

    @Override
    protected List<BoundingBox> interiors() {
        return INTERIORS;
    }

    /** Where someone sent here stands: the corridor's floor at the shaft's foot (world position). */
    public BlockPos arrival() {
        return at(11, 1, 6);
    }

    /** The Keeper's post, world position. */
    public BlockPos post() {
        return at(POST.getX(), POST.getY(), POST.getZ());
    }

    /** The shaft's mouth on the island's top, world position (the first open block over the parapet). */
    public BlockPos mouth() {
        return at(11, top + 1, 2);
    }

    // ---- the End palette ----

    @Override
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 11);
        // The lowest courses are the island's dark footing: rooms sit on a void slate base, broken in patches.
        if ((y == 1 || y == 2) && r > 0.3) return ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        if (r < 0.09) return ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState();
        if (r < 0.17) return ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState();
        if (r < 0.23) return ModLith.WORN_END_STONE.get().defaultBlockState();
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
        double r = roll(x, y, z, 39);
        if (r < 0.4) return loose();
        if (r < 0.6) return ModEndStone.MOSSY_END_COBBLESTONE.get().defaultBlockState();
        return wall(x, y, z);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        encase(9, 0, 0, 13, Math.max(top - 1, 5), 4);
        encase(9, 0, 4, 13, 5, 14);
        encase(13, 0, 7, 16, 4, 11);
        encase(2, 0, 5, 9, 5, 11);
        encase(1, 0, 15, 21, CEILING, 31);
        encase(6, 0, 31, 16, 7, 39);
        shaft();
        cell();
        corridor();
        alcove();
        hall();
        rewardRoom();
    }

    // ---- the way down ----

    private void shaft() {
        int h = Math.max(top, 6);
        for (int y = 0; y < h; y++)
            for (int x = 9; x <= 13; x++)
                for (int z = 0; z <= 4; z++) {
                    boolean edge = x == 9 || x == 13 || z == 0 || z == 4 || y == 0;
                    if (!edge) {
                        set(x, y, z, AIR);
                        continue;
                    }
                    boolean corner = (x == 9 || x == 13) && (z == 0 || z == 4);
                    BlockState s = corner ? (y % 4 == 0 ? Blocks.OBSIDIAN.defaultBlockState() : pillar(x, y, z)) : wall(x, y, z);
                    // A light set into the side walls every six blocks.
                    if (!corner && y > 1 && y % 6 == 3 && (x == 13 || x == 9) && z == 2) s = CRYING;
                    set(x, y, z, s);
                }
        // The mouth: a parapet of bricks one block over the island, broken pillar stubs at its corners, the shaft open above.
        for (int x = 9; x <= 13; x++)
            for (int z = 0; z <= 4; z++) {
                boolean ring = x == 9 || x == 13 || z == 0 || z == 4;
                if (!ring) {
                    fill(x, h, z, x, h + 3, z, AIR);
                    continue;
                }
                boolean corner = (x == 9 || x == 13) && (z == 0 || z == 4);
                foundation(x, h - 1, z, BRICKS, 8);
                set(x, h, z, corner ? ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState()
                        : wall(x, h, z));
                if (corner) {
                    int stub = 1 + (int) (rand(700 + x * 5 + z) * 3);
                    for (int y = h + 1; y < h + stub; y++) set(x, y, z, pillar(x, y, z));
                    set(x, h + stub, z, rand(710 + x + z) < 0.5 ? slab(ModCities.CRUMBLED_PURPUR_SLAB.get(), false)
                            : ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState());
                } else if (x == 11 && z != 0) set(x, h + 1, z, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
                else if (z != 0 && roll(x, h, z, 701) < 0.5) set(x, h + 1, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
            }
        arch(h);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = 1; y <= h; y++) set(11, y, 1, ladder);
        // A chain down the middle, a soul lantern at its foot, so the shaft is lit from the top.
        for (int y = 3; y < h; y++) set(12, y, 3, CHAIN);
        set(12, 2, 3, SOUL_LANTERN);
    }

    /** A broken arch over the mouth's far side, a lantern hung in it, and a step up to the parapet: the way down shows from across the island. */
    private void arch(int h) {
        int left = ARCH - 2 + (int) (rand(720) * 2), right = ARCH;
        if (rand(721) < 0.5) {
            int t = left;
            left = right;
            right = t;
        }
        for (int y = 1; y < left; y++) set(9, h + y, 4, y == 3 ? OBSIDIAN : pillar(9, h + y, 4));
        for (int y = 1; y < right; y++) set(13, h + y, 4, y == 3 ? OBSIDIAN : pillar(13, h + y, 4));
        // The lintel holds from the whole post to the middle; past it, it has come down.
        int whole = left == ARCH ? 9 : 13, step = left == ARCH ? 1 : -1, low = left == ARCH ? 13 : 9;
        set(whole, h + ARCH, 4, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set(whole + step, h + ARCH, 4, PURPUR);
        set(11, h + ARCH, 4, OBSIDIAN);
        set(11 + step, h + ARCH, 4, stair(ModCities.CRUMBLED_PURPUR_STAIRS.get(), step > 0 ? Direction.WEST : Direction.EAST, false));
        set(whole + step, h + ARCH - 1, 4, stair(Blocks.PURPUR_STAIRS, step > 0 ? Direction.WEST : Direction.EAST, true));
        set(low, h + (left == ARCH ? right : left), 4, slab(ModCities.CRUMBLED_PURPUR_SLAB.get(), false));
        set(whole, h + ARCH + 1, 4, Blocks.END_ROD.defaultBlockState());
        set(11, h + ARCH - 1, 4, CHAIN);
        set(11, h + ARCH - 2, 4, SOUL_LANTERN);
        // Up to the parapet from the ground before it, where the ground is level with the island at the shaft.
        for (int x = 10; x <= 12; x++) {
            if (!inClip(x, h, -1)) continue;
            BlockPos p = at(x, h, -1);
            if (level().getBlockState(p).canBeReplaced() && level().getBlockState(p.below()).isSolid())
                set(x, h, -1, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.SOUTH, false));
        }
    }

    /**
     * The binders' cell, across the corridor from the cocoon: where the builders chained their Keepers. The Keeper on its
     * far wall, snapped chains from the ceiling, and two of the builders' urns for whoever clears the way to them.
     */
    private void cell() {
        shell(2, 0, 5, 9, 5, 11);
        for (int x = 3; x <= 8; x++)
            for (int z = 6; z <= 10; z++) {
                boolean rim = x == 3 || x == 8 || z == 6 || z == 10;
                set(x, 0, z, rim ? purpur(x, 0, z) : ModGround.VOID_SLATE_TILES.get().defaultBlockState());
            }
        set(5, 0, 8, CRYING);
        for (int z = 6; z <= 10; z += 4) {
            for (int x = 3; x <= 8; x++) set(x, 4, z, stair(Blocks.END_STONE_BRICK_STAIRS, z == 6 ? Direction.NORTH : Direction.SOUTH, true));
            urn(3, 1, z);
        }
        mural(2, 4, 9, Direction.WEST, 3, 3, 3);
        int[][] chains = {{4, 7}, {6, 7}, {4, 9}, {6, 9}};
        for (int i = 0; i < chains.length; i++) {
            int len = 1 + (int) (rand(730 + i) * 3);
            fill(chains[i][0], 5 - len, chains[i][1], chains[i][0], 4, chains[i][1], CHAIN);
        }
        candles(8, 1, 6, 734);
        candles(8, 1, 10, 735);
    }

    /** One of the builders' urns, one stack of loot in it. */
    private void urn(int x, int y, int z) {
        if (!inClip(x, y, z)) return;
        set(x, y, z, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at(x, y, z).asLong()), at(x, y, z), POT_LOOT);
    }

    private void corridor() {
        for (int z = 4; z <= 14; z++)
            for (int x = 9; x <= 13; x++)
                for (int y = 0; y <= 5; y++) {
                    boolean edge = x == 9 || x == 13 || y == 0 || y == 5;
                    if (z == 4 && !(x >= 10 && x <= 12 && y >= 1 && y <= 3)) {
                        if (x >= 9 && x <= 13 && y <= 5) set(x, y, z, wall(x, y, z));
                        continue;
                    }
                    set(x, y, z, edge ? wall(x, y, z) : AIR);
                }
        fill(10, 1, 4, 12, 3, 4, AIR);
        set(10, 3, 4, stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
        set(12, 3, 4, stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
        for (int z = 5; z <= 14; z++) {
            // An obsidian runner down the floor, a crying stone every fourth step; coved ceiling.
            set(11, 0, z, z % 4 == 2 ? CRYING : OBSIDIAN);
            set(10, 4, z, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.WEST, true));
            set(12, 4, z, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.EAST, true));
            if (z % 3 == 0) {
                for (int y = 1; y <= 4; y++) {
                    set(9, y, z, pillar(9, y, z));
                    if (z < 8 || z > 10) set(13, y, z, pillar(13, y, z));
                }
            }
            if (z % 4 == 0) sconce(11, 4, z, Direction.DOWN);
        }
        // The cell's door in the west wall, a purpur head over it.
        for (int y = 1; y <= 4; y++) for (int z = 6; z <= 10; z += 4) set(9, y, z, pillar(9, y, z));
        fill(9, 1, 7, 9, 3, 9, AIR);
        set(9, 3, 7, stair(Blocks.PURPUR_STAIRS, Direction.NORTH, true));
        set(9, 3, 9, stair(Blocks.PURPUR_STAIRS, Direction.SOUTH, true));
        set(9, 4, 8, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
    }

    /** The cocoon's alcove off the corridor's east side, kept dark. */
    private void alcove() {
        for (int x = 13; x <= 16; x++)
            for (int z = 7; z <= 11; z++)
                for (int y = 0; y <= 4; y++) {
                    boolean edge = x == 16 || z == 7 || z == 11 || y == 0 || y == 4;
                    if (x == 13 && (z == 7 || z == 11)) {
                        set(x, y, z, pillar(x, y, z));
                        continue;
                    }
                    if (x == 13 && !(y >= 1 && y <= 3)) {
                        set(x, y, z, wall(x, y, z));
                        continue;
                    }
                    set(x, y, z, edge ? (y == 0 ? OBSIDIAN : wall(x, y, z)) : AIR);
                }
        set(SPAWNER.getX(), 0, SPAWNER.getZ(), ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        if (!EndOverhaulConfig.keeperDungeonSpawner()) return;
        if (EndOverhaulConfig.keeperDungeonSpawnerMob().isBlank()) {
            set(COCOON.getX(), COCOON.getY() + 1, COCOON.getZ(), CHAIN);
            set(COCOON.getX(), COCOON.getY(), COCOON.getZ(), ModKeeperCompanions.BOUND_COCOON.get().defaultBlockState());
            if (inClip(COCOON.getX(), COCOON.getY(), COCOON.getZ()))
                level().scheduleTick(at(COCOON.getX(), COCOON.getY(), COCOON.getZ()), ModKeeperCompanions.BOUND_COCOON.get(), 40);
            return;
        }
        if (!inClip(SPAWNER.getX(), SPAWNER.getY(), SPAWNER.getZ())) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(EndOverhaulConfig.keeperDungeonSpawnerMob()));
        if (type.isEmpty()) return;
        BlockPos p = at(SPAWNER.getX(), SPAWNER.getY(), SPAWNER.getZ());
        level().setBlock(p, Blocks.SPAWNER.defaultBlockState(), 2);
        if (level().getBlockEntity(p) instanceof SpawnerBlockEntity sp) sp.setEntityId(type.get(), RandomSource.create(seed ^ p.asLong()));
        set(SPAWNER.getX(), 2, SPAWNER.getZ() - 1, CHAIN);
        set(SPAWNER.getX(), 3, SPAWNER.getZ() - 1, CHAIN);
    }

    // ---- the Keeper's hall ----

    private void hall() {
        shell(1, 0, 15, 21, CEILING, 31);
        for (int x = 2; x <= 20; x++)
            for (int z = 16; z <= 30; z++) {
                double d = Math.hypot(x - 11, z - 23);
                BlockState s = (x + z) % 2 != 0 ? wall(x, 0, z) : d < 3.5 ? OBSIDIAN : ModGround.VOID_SLATE_TILES.get().defaultBlockState();
                if (x == 2 || x == 20 || z == 16 || z == 30) s = purpur(x, 0, z);
                if (d > 3.5 && d < 4.5) s = CRYING;
                else if (d < 1.2) s = ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState();
                set(x, 0, z, s);
            }
        fill(10, 1, 15, 12, 3, 15, AIR);
        fill(10, 1, 31, 12, 3, 31, AIR);
        for (int[] d : new int[][] {{9, 15, 13}, {9, 31, 13}}) {
            for (int y = 1; y <= 4; y++) {
                set(d[0], y, d[1], pillar(d[0], y, d[1]));
                set(d[2], y, d[1], pillar(d[2], y, d[1]));
            }
            for (int x = d[0]; x <= d[2]; x++) set(x, 4, d[1], x == 11 ? CRYING : purpur(x, 4, d[1]));
            set(10, 3, d[1], stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
            set(12, 3, d[1], stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
        }
        // Four 2×2 columns (cover from the Eye's Glare) banded with obsidian, plinths and flared capitals.
        int capital = CEILING - 1;
        for (int[] c : new int[][] {{5, 19}, {17, 19}, {5, 27}, {17, 27}}) {
            for (int x = c[0]; x <= c[0] + 1; x++)
                for (int z = c[1]; z <= c[1] + 1; z++)
                    for (int y = 1; y <= capital; y++) set(x, y, z, y == 5 ? OBSIDIAN : pillar(x, y, z));
            for (int x = c[0] - 1; x <= c[0] + 2; x++)
                for (int z = c[1] - 1; z <= c[1] + 2; z++) {
                    boolean ring = x == c[0] - 1 || x == c[0] + 2 || z == c[1] - 1 || z == c[1] + 2;
                    if (!ring) continue;
                    Direction out = x == c[0] - 1 ? Direction.WEST : x == c[0] + 2 ? Direction.EAST : z == c[1] - 1 ? Direction.NORTH : Direction.SOUTH;
                    boolean corner = (x == c[0] - 1 || x == c[0] + 2) && (z == c[1] - 1 || z == c[1] + 2);
                    set(x, 1, z, corner ? slab(Blocks.END_STONE_BRICK_SLAB, false) : stair(Blocks.END_STONE_BRICK_STAIRS, out.getOpposite(), false));
                    set(x, capital, z, corner ? slab(Blocks.PURPUR_SLAB, true) : stair(Blocks.PURPUR_STAIRS, out.getOpposite(), true));
                }
            sconce(c[0], 6, c[1] - 1, Direction.NORTH);
            sconce(c[0] + 1, 6, c[1] + 2, Direction.SOUTH);
        }
        corbels(2, 16, 20, 30, capital);
        for (int z : new int[] {19, 27}) {
            pilaster(2, z, 0, capital, Direction.EAST);
            pilaster(20, z, 0, capital, Direction.WEST);
        }
        mural(1, 7, 18, Direction.WEST, murals, 3, 5);
        mural(1, 7, 30, Direction.WEST, murals + 1, 3, 5);
        mural(21, 7, 16, Direction.EAST, murals + 2, 3, 5);
        mural(21, 7, 28, Direction.EAST, murals + 3, 3, 5);
        mural(5, 7, 31, Direction.SOUTH, murals + 4, 3, 5);
        mural(19, 7, 31, Direction.SOUTH, murals + 2, 3, 5);
        mural(15, 7, 15, Direction.NORTH, 3, 3, 5); // the Keeper in its chains, over the way in
        mural(5, 7, 15, Direction.NORTH, 3, 3, 5);
        // Ribs across the ceiling, a crying-obsidian boss where they cross.
        for (int x = 3; x <= 19; x++) set(x, capital, 23, x == 11 ? CRYING : x % 4 == 3 ? purpur(x, capital, 23) : slab(Blocks.PURPUR_SLAB, true));
        for (int z = 17; z <= 29; z++) if (z != 23) set(11, capital, z, z % 4 == 3 ? purpur(11, capital, z) : slab(Blocks.PURPUR_SLAB, true));
        // Four lights let into the ceiling round its post, each a shaft down to the floor.
        for (int x = 8; x <= 14; x += 6) for (int z = 20; z <= 26; z += 6) set(x, CEILING, z, ModTearPond.VIOLET_FROGLIGHT.get().defaultBlockState());
        // The Keeper's binding: chains slung from column to column, meeting over its post and snapped there.
        BlockState across = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X), along = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z);
        for (int z : new int[] {20, 27}) {
            fill(7, 7, z, 16, 7, z, across);
            fill(11, 8, z, 11, capital - 1, z, CHAIN);
        }
        fill(11, 7, 21, 11, 7, 21 + (int) (rand(740) * 2), along);
        fill(11, 7, 26 - (int) (rand(741) * 2), 11, 7, 26, along);
        fill(11, 7, 23, 11, capital - 1, 23, CHAIN);
        // Chains hang from the ceiling, some with soul lanterns.
        for (int i = 0; i < 10; i++) {
            int x = 3 + (int) (rand(10 + i) * 17), z = 17 + (int) (rand(30 + i) * 13), len = 1 + (int) (rand(50 + i) * 4);
            if (Math.abs(x - 11) <= 1 && Math.abs(z - 23) <= 3 || z == 20 || z == 27) continue;
            int hook = x == 11 || z == 23 ? capital - 1 : capital;
            fill(x, hook + 1 - len, z, x, hook, z, CHAIN);
            if (rand(60 + i) < 0.5) set(x, hook - len, z, SOUL_LANTERN);
        }
        // A corner of the ceiling has come down.
        int corner = (int) (rand(410) * 4);
        int caveX = corner % 2 == 0 ? 7 : 15, caveZ = corner < 2 ? 17 : 29;
        caveIn(caveX, caveZ, 0, CEILING, 2);
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? 3 : 19, z = i < 2 ? 21 : 25;
            if (rand(420 + i) < 0.6) candles(x, 1, z, 430 + i);
        }
        if (inClip(POST.getX(), POST.getY(), POST.getZ())) spawnKeeper(post());
        // The Shellwards, in post order, skipping the posts the fallen corner buried.
        int wards = EndOverhaulConfig.shellwardsPerHall();
        for (BlockPos w : WARD_POSTS) {
            if (wards <= 0) break;
            if (Math.abs(w.getX() - caveX) <= 3 && Math.abs(w.getZ() - caveZ) <= 3) continue;
            wards--;
            if (inClip(w.getX(), w.getY(), w.getZ())) spawnShellward(at(w.getX(), w.getY(), w.getZ()));
        }
    }

    private void spawnShellward(BlockPos pos) {
        Shellward ward = ModKeeperCompanions.SHELLWARD.get().create(level().getLevel());
        if (ward == null) return;
        ward.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
        ward.setPost(pos);
        ward.setPersistenceRequired();
        ward.finalizeSpawn(level(), level().getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level().addFreshEntityWithPassengers(ward);
    }

    private void spawnKeeper(BlockPos pos) {
        ThresholdKeeper keeper = ModEntities.THRESHOLD_KEEPER.get().create(level().getLevel());
        if (keeper == null) return;
        keeper.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
        keeper.setHome(pos);
        keeper.setPersistenceRequired();
        keeper.finalizeSpawn(level(), level().getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level().addFreshEntityWithPassengers(keeper);
    }

    // ---- the reward room ----

    private void rewardRoom() {
        shell(6, 0, 31, 16, 7, 39);
        fill(10, 1, 31, 12, 3, 31, AIR);
        for (int x = 7; x <= 15; x++)
            for (int z = 32; z <= 38; z++)
                set(x, 0, z, (x == 7 || x == 15 || z == 32 || z == 38) ? OBSIDIAN : x == 11 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                        : purpur(x, 0, z));
        // The vault's surround: purpur and obsidian, a void slate keystone (the Trial Key opens it, not crying obsidian), end rods for eyes.
        fill(9, 1, 38, 9, 5, 38, PILLAR);
        fill(13, 1, 38, 13, 5, 38, PILLAR);
        fill(10, 4, 38, 12, 4, 38, OBSIDIAN);
        set(11, 5, 38, ModGround.VOID_SLATE_BRICKS.get().defaultBlockState());
        set(10, 5, 38, stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
        set(12, 5, 38, stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
        sconce(10, 2, 37, Direction.NORTH);
        sconce(12, 2, 37, Direction.NORTH);
        if (inClip(VAULT.getX(), VAULT.getY(), VAULT.getZ())) {
            BlockPos v = at(VAULT.getX(), VAULT.getY(), VAULT.getZ());
            level().setBlock(v, io.github.rowena151.endoverhaul.registry.ModEnchanting.RUIN_VAULT.get().defaultBlockState().setValue(VaultBlock.FACING, Direction.NORTH), 2);
            if (level().getBlockEntity(v) instanceof VaultBlockEntity vault)
                vault.setConfig(new VaultConfig(VAULT_LOOT, 4.0, 4.5, new ItemStack(ModItems.TRIAL_KEY.get()), Optional.empty()));
        }
        // The builders' urns, two each side of the vault, one stack of loot in each.
        for (int[] u : new int[][] {{8, 37}, {8, 36}, {14, 37}, {14, 36}}) {
            urn(u[0], 1, u[1]);
        }
        mural(6, 5, 36, Direction.WEST, murals + 1, 3, 3);
        mural(16, 5, 34, Direction.EAST, 4, 3, 3);
        corbels(7, 32, 15, 38, 6);
        relief(14, 8, 31, Direction.SOUTH, 0, 4); // the Eye, over the door the Keeper guards: under the corbels, resting on the door's lintel
        for (int[] c : new int[][] {{8, 34}, {14, 34}}) {
            set(c[0], 6, c[1], CHAIN);
            set(c[0], 5, c[1], SOUL_LANTERN);
        }
    }
}
