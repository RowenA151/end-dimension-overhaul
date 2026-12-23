package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.BrewerCageBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.moth.MothHuskBlock;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What the First left standing in an End City's rooms as they came to rest (docs/23): on the ground floor stock for walls
 * nobody built, a ship's stores or a shelf of urns; over it the places where those who could no longer move were stood,
 * some walled up; higher, a chorus bed under the windows and the Brewer that worked its chorus, or a model of the next tower; under a wide tower's roof, a
 * ship's rigging. A Decaying City's has crumbled and partly gone.
 *
 * <p>Everything stands along the walls, in air over a floor, off the stairs, ladders, chests and doors and off the spot
 * where {@link CityFolk} puts somebody. A cell is decided by the seed and its own column alone, so a room cut by a chunk's
 * edge comes out whole. World gen: thread safe.
 */
public final class CityRooms {
    /** Templates with something in them, an End Ship ({@link CityShip}) too. The two rooms built round their treasure are full enough. */
    public static final Set<String> ROOMS = Set.of("base_floor", "second_floor_1", "third_floor_1", "fat_tower_top", "ship");
    private static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/city_room"));
    /** Salts of the seed's rolls for this (CityState.roll); {@link #CELL} is rolled at each cell. */
    private static final int HAS = 120, KIND = 121, NICHE = 122, CELL = 127, FULL = 128, STILL = 129;

    private static final Block BRICK = Blocks.END_STONE_BRICKS, PURPUR = Blocks.PURPUR_BLOCK, PILLAR = Blocks.PURPUR_PILLAR;

    private final WorldGenLevel level;
    private final BlockPos corner;
    private final StructurePlaceSettings settings;
    private final CityState state;
    final boolean worn;
    @Nullable
    private final BlockPos kept;

    private CityRooms(WorldGenLevel level, BlockPos corner, StructurePlaceSettings settings, CityState state, @Nullable BlockPos kept) {
        this.level = level;
        this.corner = corner;
        this.settings = settings;
        this.state = state;
        this.worn = state == CityState.DECAYING;
        this.kept = kept;
    }

    public static void place(WorldGenLevel level, String name, StructureTemplate template, BlockPos at, StructurePlaceSettings settings, CityState state, @Nullable BlockPos stairHead) {
        if (CityTerraces.has(name)) CityTerraces.fit(new CityRooms(level, at, settings, state, null), level.getSeed(), name, at, settings);
        else if (ROOMS.contains(name) && (name.equals("ship") || CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), HAS) < EndOverhaulConfig.cityRoomsFurnished())) furnish(level, name, template, at, settings, state, stairHead);
    }

    /** The same, whatever {@code cities.roomsFurnished} says. {@code stairHead}: where one steps off the stair of the undercroft below, if there is one. */
    public static void furnish(WorldGenLevel level, String name, StructureTemplate template, BlockPos at, StructurePlaceSettings settings, CityState state, @Nullable BlockPos stairHead) {
        CityRooms r = new CityRooms(level, at, settings, state, CityFolk.standing(level.getSeed(), name, template, at));
        switch (name) {
            case "base_floor" -> r.groundFloor(stairHead == null || r.towardsTheDoor(stairHead));
            case "second_floor_1" -> r.standingPlaces();
            case "third_floor_1" -> r.loft();
            case "ship" -> CityShip.fit(r);
            default -> r.riggingLoft();
        }
    }

    /** One of the things that can stand on a roof or a bridge ({@link CityTerraces}), whatever the seed has there. For tests. */
    public static void terrace(WorldGenLevel level, String name, int kind, BlockPos at, StructurePlaceSettings settings, CityState state) {
        CityTerraces.fit(new CityRooms(level, at, settings, state, null), level.getSeed(), name, at, settings, kind);
    }

    // ---- the rooms, each in its template's own coordinates ----

    /** Beside the door: masons' stock, what a ship brought in, or urns on a shelf. */
    private void groundFloor(boolean allOfTheWall) {
        double kind = room(KIND);
        if (!allOfTheWall) {
            // the way round the undercroft's stair goes along the wall: only the corners by the door
            column(2, 1, 7, kind < 0.8 ? mat() : slab(true), urnState());
            column(7, 1, 7, kind < 0.5 ? pillar(Direction.Axis.Y) : urnState());
            return;
        }
        if (kind < 0.5) {
            column(2, 1, 3, PURPUR.defaultBlockState(), slab(false));
            column(2, 1, 4, PURPUR.defaultBlockState(), PURPUR.defaultBlockState(), slab(false));
            column(2, 1, 5, PURPUR.defaultBlockState(), PURPUR.defaultBlockState());
            column(2, 1, 6, pillar(Direction.Axis.Z));
            column(2, 1, 7, pillar(Direction.Axis.Z), pillar(Direction.Axis.Z));
            // a stub of wall for no room
            column(7, 1, 6, BRICK.defaultBlockState(), stairs(Direction.SOUTH));
            column(7, 1, 7, BRICK.defaultBlockState(), PURPUR.defaultBlockState(), BRICK.defaultBlockState());
        } else if (kind < 0.8) {
            column(2, 1, 3, mat(), mat());
            column(2, 1, 4, mat(), mat(), mat());
            column(2, 1, 5, mat());
            column(2, 1, 6, chain(Direction.Axis.Z));
            column(2, 1, 7, mat(), urnState());
            column(7, 1, 6, pillar(Direction.Axis.Z));
            column(7, 1, 7, pillar(Direction.Axis.Z), chain(Direction.Axis.Z));
        } else {
            for (int z = 3; z <= 7; z++) {
                boolean pot = z != 4 && z != 6;
                if (pot) column(2, 1, z, slab(true), urnState());
                else column(2, 1, z, slab(true));
            }
            column(7, 1, 7, urnState());
        }
    }

    /** Whether one steps off the undercroft's stair on the door's side of the room, with no need to pass along the west wall. */
    private boolean towardsTheDoor(BlockPos stairHead) {
        for (int x = 3; x <= 6; x++)
            for (int z = 5; z <= 6; z++) {
                BlockPos p = CityTops.at(corner, settings, new BlockPos(x, 1, z));
                if (p.getX() == stairHead.getX() && p.getZ() == stairHead.getZ()) return true;
            }
        return false;
    }

    /** Where those who could no longer move were stood: a mark in the floor between two pillars, chain from the lintel. The east wall stays bare: it is the way round the stairwell. */
    private void standingPlaces() {
        niche(2, 3, Direction.EAST, 0);
        niche(2, 5, Direction.EAST, 1);
        niche(6, 2, Direction.SOUTH, 2);
        niche(8, 2, Direction.SOUTH, 3);
        for (int z = 2; z <= 6; z += 2) post(2, z);
        for (int x = 5; x <= 9; x += 2) post(x, 2);
    }

    private void post(int x, int z) {
        column(x, 5, z, pillar(Direction.Axis.Y), pillar(Direction.Axis.Y), PURPUR.defaultBlockState());
    }

    /** One place, opening {@code out} into the room: walled up, kept with an urn, or empty with its irons left hanging. */
    private void niche(int x, int z, Direction out, int n) {
        double what = room(NICHE + n);
        floor(x, 4, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        if (what < 0.35) {
            column(x, 5, z, BRICK.defaultBlockState(), ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState(), PURPUR.defaultBlockState());
            return;
        }
        if (what > 0.8) column(x, 5, z, urnState());
        if (worn && what > 0.6) return; // its lintel fell long ago
        put(x, 7, z, stairs(out.getOpposite()).setValue(StairBlock.HALF, Half.TOP), false);
        if (what <= 0.8) put(x, 6, z, chain(Direction.Axis.Y), false);
    }

    /** A chorus bed under the west windows, urns by the south wall, and opposite a Brewer at its work or a model of the tower to come. */
    private void loft() {
        for (int z = 2; z <= 8; z++) {
            boolean end = z == 2 || z == 8;
            if (end) column(2, 5, z, BRICK.defaultBlockState(), slab(false));
            else if (z == 5) column(2, 5, z, moss());
            else column(2, 5, z, moss(), ModChorus.STABLE_GROVE_SPROUT.get().defaultBlockState());
            column(3, 5, z, slab(false));
        }
        if (room(STILL) < EndOverhaulConfig.cityStillRooms()) stillTable();
        else modelTable();
        column(2, 5, 11, urnState());
        column(4, 5, 11, urnState());
    }

    /** A model of the tower to come. */
    private void modelTable() {
        for (int z = 3; z <= 7; z++) {
            BlockState table = slab(true);
            switch (z) {
                case 3 -> column(11, 5, z, table, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
                case 4 -> column(11, 5, z, table, pillar(Direction.Axis.Y), rod());
                case 5 -> column(11, 5, z, table, chain(Direction.Axis.Z));
                case 6 -> column(11, 5, z, table, Blocks.END_STONE_BRICK_WALL.defaultBlockState(), rod());
                default -> column(11, 5, z, table, slab(false));
            }
        }
    }

    /** Where the chorus from the bed was brewed: a Brewer in its cage between the urns it filled. A ruin's has broken out. */
    private void stillTable() {
        BlockState table = slab(true);
        column(11, 5, 3, table, urnState());
        column(11, 5, 4, table);
        column(11, 5, 5, table);
        column(11, 5, 6, table, rod());
        column(11, 5, 7, table, urnState());
        BlockPos cage = CityTops.at(corner, settings, new BlockPos(11, 6, 5));
        if (put(11, 6, 5, ModBrewer.BREWER_CAGE.get().defaultBlockState().setValue(BrewerCageBlock.BROKEN, worn), true)) EndCities.brewer(level, cage, worn);
    }

    /**
     * What a ship still wanted: bales of tendril, spare masts stacked, and cable strung under the ceiling to dry. The tower's two
     * stairs come up in halves joined only by the row by the south wall and the cells at (13, 7..9), and the ladder to the roof lies behind (3, 8..9): all stay clear.
     */
    private void riggingLoft() {
        column(13, 1, 4, mat());
        column(13, 1, 5, mat(), mat(), mat());
        column(13, 1, 6, mat(), mat());
        for (int z = 11; z <= 13; z++) column(13, 1, z, pillar(Direction.Axis.Z), pillar(Direction.Axis.Z));
        for (int x = 3; x <= 13; x++) put(x, 3, 13, chain(Direction.Axis.X), false);
        column(3, 1, 13, urnState());
    }

    // ---- blocks ----

    static BlockState slab(boolean top) {
        return Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState stairs(Direction high) {
        return Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, high);
    }

    static BlockState pillar(Direction.Axis along) {
        return PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
    }

    static BlockState chain(Direction.Axis along) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, along);
    }

    static BlockState rod() {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
    }

    static BlockState mat() {
        return ModWorldgen.TENDRIL_MAT.get().defaultBlockState();
    }

    private static BlockState moss() {
        return ModBloom.BREATH_MOSS.get().defaultBlockState();
    }

    static BlockState urnState() {
        return ModEndStone.FIRST_URN.get().defaultBlockState();
    }

    // ---- setting them ----

    double room(int salt) {
        return CityState.roll(level.getSeed(), corner.getX(), corner.getY(), corner.getZ(), salt);
    }

    /** The seed's roll for one cell of the template. */
    double cell(int x, int y, int z, int salt) {
        BlockPos at = CityTops.at(corner, settings, new BlockPos(x, y, z));
        return CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), salt);
    }

    /** Set one on the other from the floor up, as far as they hold: in a Decaying City the top of a stack may be gone. */
    void column(int x, int y, int z, BlockState... up) {
        for (int i = 0; i < up.length; i++) if (!put(x, y + i, z, up[i], true)) return;
    }

    boolean put(int x, int y, int z, BlockState s, boolean stands) {
        if (kept != null && kept.getX() == x && kept.getZ() == z) return false;
        BlockPos at = CityTops.at(corner, settings, new BlockPos(x, y, z));
        if (settings.getBoundingBox() != null && !settings.getBoundingBox().isInside(at)) return false;
        if (!level.getBlockState(at).isAir() || stands && level.getBlockState(at.below()).isAir()) return false;
        double roll = CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), CELL);
        if (worn) {
            if (roll < 0.22) return false;
            BlockState old = roll < 0.22 + 0.78 * EndOverhaulConfig.cityCrumble() ? ModCities.crumbledShape(s) : null;
            if (old != null) s = old;
        }
        s = s.rotate(settings.getRotation());
        // a husk needs its wall, unless that lies over the edge of what is being built and can't be asked about yet
        if (s.is(ModUnder.MOTH_HUSK.get()) && !s.canSurvive(level, at)
                && (settings.getBoundingBox() == null || settings.getBoundingBox().isInside(at.relative(s.getValue(MothHuskBlock.FACING).getOpposite())))) return false;
        if (!CityTops.set(level, at, settings, state, s)) return false;
        if (s.is(ModEndStone.FIRST_URN.get()) && CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), FULL) < EndOverhaulConfig.cityRoomUrnChance())
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(level.getSeed() ^ at.asLong()), at, URN);
        return true;
    }

    /** A mark let into the floor, where there still is one. */
    void floor(int x, int y, int z, BlockState s) {
        BlockPos at = CityTops.at(corner, settings, new BlockPos(x, y, z));
        if (settings.getBoundingBox() != null && !settings.getBoundingBox().isInside(at) || !level.getBlockState(at).is(PURPUR)) return;
        CityTops.set(level, at, settings, state, s);
    }
}
