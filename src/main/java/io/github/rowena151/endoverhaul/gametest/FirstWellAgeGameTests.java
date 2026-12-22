package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.WellAgeConfig;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.first.WellSink;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModTear;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.structure.FirstWellPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Wells of three ages (w5 ticket C): every age builds its full 3x3 basin round its Heart; an old well has exactly one
 * Cracked Vault rolling its own table, and its columns; a border well has its tears and its rubble, and still takes a
 * player in.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FirstWellAgeGameTests {
    private FirstWellAgeGameTests() {}

    private static final BlockPos CENTRE = new BlockPos(13, 1, 13);

    /** End Stone ground over the test area at relative y 0, the sky over it cleared (as FirstWellGameTests). */
    private static void ground(GameTestHelper h) {
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
                for (int y = 1; y < 48; y++) {
                    BlockPos p = h.absolutePos(new BlockPos(x, y, z));
                    if (!h.getLevel().getBlockState(p).isAir()) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            }
    }

    private static FirstWellPiece build(ServerLevel level, BlockPos heart, FirstWellSites.Age age) {
        var piece = new FirstWellPiece(heart, level.getSeed(), false, age);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), new ChunkPos(heart), heart);
        return piece;
    }

    /**
     * An old well's niche stands only on a side where world gen found ground (the rest of the island may fall away out
     * there): with one side its vault is on that side, with none it has no niche at all.
     */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void anOldWellsNicheStandsOnlyWhereThereIsGround(GameTestHelper h) {
        if (WellAgeConfig.oldVaultLoot() == null) {
            h.succeed();
            return;
        }
        ground(h);
        BlockPos heart = h.absolutePos(CENTRE);
        var level = h.getLevel();
        int placed = 0;
        for (int k = 0; k < 4; k++) {
            var piece = new FirstWellPiece(heart, level.getSeed(), false, FirstWellSites.Age.OLD, 1 << k);
            int[] v = piece.layout().vault();
            int[][] axes = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
            if (v == null) continue; // a starter cairn may fill that one side
            placed++;
            h.assertTrue(v[0] * axes[k][0] + v[1] * axes[k][1] >= WellAgeConfig.oldVaultRadius() - 2,
                    "with ground only on side " + k + " the niche is at " + v[0] + "," + v[1]);
        }
        h.assertTrue(placed >= 3, "the niche found room on only " + placed + " of 4 single sides");
        var none = build(level, heart, FirstWellSites.Age.OLD, 0);
        h.assertTrue(none.layout().vault() == null && none.vaultPos() == null && count(level, heart, ModEnchanting.CRACKED_VAULT.get()) == 0,
                "an old well with no ground for its niche still has one");
        h.succeed();
    }

    private static FirstWellPiece build(ServerLevel level, BlockPos heart, FirstWellSites.Age age, int sides) {
        var piece = new FirstWellPiece(heart, level.getSeed(), false, age, sides);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), new ChunkPos(heart), heart);
        return piece;
    }

    /** A house of the village (2026-12-22): walls, a doorway toward the well one can walk through into the room, a slate street to it. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aHouseHasWallsADoorwayAndAStreet(GameTestHelper h) {
        ground(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(new BlockPos(13, 0, 2));
        var house = new io.github.rowena151.endoverhaul.structure.FirstHouse(0, 14, 0, -1, io.github.rowena151.endoverhaul.structure.FirstHouse.Kind.HALL, 0);
        var piece = new FirstWellPiece(heart, level.getSeed(), false, FirstWellSites.Age.COMMON, FirstWellPiece.ALL_SIDES, List.of(house));
        var again = io.github.rowena151.endoverhaul.structure.FirstHouse.decode(house.encode(), 0);
        h.assertTrue(again.equals(house), "a saved house comes back as " + again);
        var a = h.absolutePos(new BlockPos(0, 0, 0));
        var b = h.absolutePos(new BlockPos(26, 26, 26));
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(a, b), new ChunkPos(heart), heart);
        for (int v = -1; v < 5; v++)
            for (int up = 1; up <= 2; up++) {
                if (v == 4 && up == 1) continue; // the bale may stand at the back
                BlockPos p = heart.offset(house.cellX(0, v), up, house.cellZ(0, v));
                h.assertTrue(level.getBlockState(p).getCollisionShape(level, p).isEmpty(), "the way in is shut " + v + " in by " + level.getBlockState(p));
            }
        int walls = 0, ring = 0;
        for (int u = -3; u <= 3; u++)
            for (int v = 0; v < 6; v++) {
                if (Math.abs(u) != 3 && v != 0 && v != 5 || u == 0 && v == 0) continue;
                ring++;
                if (!level.getBlockState(heart.offset(house.cellX(u, v), 1, house.cellZ(u, v))).isAir()) walls++;
            }
        h.assertTrue(walls >= ring - 1, "the house has " + walls + " of " + ring + " blocks of its lowest wall");
        // The court is laid out anew for every seed, and on none of them may it break the street up.
        for (int seed = 0; seed < 40; seed++) {
            ground(h);
            var court = new FirstWellPiece(heart, seed, false, FirstWellSites.Age.COMMON, FirstWellPiece.ALL_SIDES, List.of(house));
            court.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                    net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(a, b), new ChunkPos(heart), heart);
            int slate = 0;
            for (int z = 4; z < 14; z++)
                for (int x = -7; x <= 7; x++) { // it may bow out round the crop patch
                    var s = level.getBlockState(heart.offset(x, 0, z));
                    if (s.is(io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE_BRICKS.get())) {
                        slate++;
                        break;
                    }
                }
            h.assertTrue(slate >= 6, "with seed " + seed + " the street has slate in only " + slate + " of 10 rows");
        }
        h.succeed();
    }

    /** Nothing in a house drops at its first block update: every block of each kind, at both ages, can stay where it was put. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void everyBlockOfAHouseHolds(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(new BlockPos(13, 0, 2));
        var clip = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(26, 26, 26)));
        int lanterns = 0;
        for (var kind : io.github.rowena151.endoverhaul.structure.FirstHouse.Kind.values())
            for (var age : new FirstWellSites.Age[] {FirstWellSites.Age.COMMON, FirstWellSites.Age.BORDER}) {
                ground(h);
                var house = new io.github.rowena151.endoverhaul.structure.FirstHouse(0, 14, 0, -1, kind, 0);
                new FirstWellPiece(heart, level.getSeed() + kind.ordinal(), false, age, FirstWellPiece.ALL_SIDES, List.of(house))
                        .postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), clip, new ChunkPos(heart), heart);
                for (int u = -kind.half - 2; u <= kind.half + 2; u++)
                    for (int v = -2; v <= kind.depth + 1; v++)
                        for (int y = 0; y <= 13; y++) {
                            BlockPos p = heart.offset(house.cellX(u, v), y, house.cellZ(u, v));
                            var s = level.getBlockState(p);
                            if (s.is(Blocks.SOUL_LANTERN) && v == -1) lanterns++;
                            h.assertTrue(s.isAir() || s.canSurvive(level, p), "in a " + age + " " + kind + " " + s + " cannot stay at " + u + " " + y + " " + v);
                        }
            }
        h.assertTrue(lanterns == 8, lanterns + " of 8 houses have the lantern by the door");
        h.succeed();
    }

    /** The full basin: the Heart and its eight well blocks. */
    private static void assertBasin(GameTestHelper h, ServerLevel level, BlockPos heart, FirstWellSites.Age age) {
        h.assertTrue(level.getBlockState(heart).is(ModFirst.WELL_HEART.get()), age + " well has no Heart");
        int wells = 0;
        for (BlockPos q : BlockPos.betweenClosed(heart.offset(-1, 0, -1), heart.offset(1, 0, 1)))
            if (level.getBlockState(q).is(ModFirst.VOID_WELL.get())) wells++;
        h.assertTrue(wells == 8, age + " well's Heart has " + wells + " of 8 well blocks round it");
    }

    private static int count(ServerLevel level, BlockPos heart, net.minecraft.world.level.block.Block b) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(heart.offset(-14, -3, -14), heart.offset(14, 8, 14))) if (level.getBlockState(q).is(b)) n++;
        return n;
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aCommonWellIsAsItWas(GameTestHelper h) {
        ground(h);
        BlockPos heart = h.absolutePos(CENTRE);
        var level = h.getLevel();
        var piece = build(level, heart, FirstWellSites.Age.COMMON);
        assertBasin(h, level, heart, FirstWellSites.Age.COMMON);
        h.assertTrue(count(level, heart, ModEnchanting.CRACKED_VAULT.get()) == 0 && count(level, heart, ModTear.DIMENSIONAL_TEAR.get()) == 0
                && count(level, heart, ModCities.FRAGMENT_RUBBLE.get()) == 0, "a common well has an old or a border well's things");
        h.assertTrue(piece.layout().columns().isEmpty() && piece.layout().vault() == null && piece.layout().tears().isEmpty(), "a common well plans an age's things");
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void anOldWellHasOneVaultItsColumnsAndPlinth(GameTestHelper h) {
        ground(h);
        BlockPos heart = h.absolutePos(CENTRE);
        var level = h.getLevel();
        var piece = build(level, heart, FirstWellSites.Age.OLD);
        assertBasin(h, level, heart, FirstWellSites.Age.OLD);
        if (WellAgeConfig.oldVaultLoot() != null) {
            h.assertTrue(count(level, heart, ModEnchanting.CRACKED_VAULT.get()) == 1, "an old well has " + count(level, heart, ModEnchanting.CRACKED_VAULT.get()) + " vaults");
            BlockPos v = piece.vaultPos();
            h.assertTrue(v != null && level.getBlockEntity(v) instanceof CrackedVaultBlockEntity c && c.loot().equals(WellAgeConfig.oldVaultLoot()),
                    "the old well's vault at " + v + " does not roll " + WellAgeConfig.oldVaultLoot());
            var facing = level.getBlockState(v).getValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING);
            h.assertTrue(level.getBlockState(v.relative(facing)).isAir(), "the vault's front is blocked: " + level.getBlockState(v.relative(facing)));
            h.assertTrue(v.relative(facing).distSqr(heart) < v.distSqr(heart), "the vault does not face the well");
        }
        int columns = 0;
        for (int[] c : piece.layout().columns()) {
            BlockPos col = heart.offset(c[0], 0, c[1]);
            for (int dy = -2; dy <= 4; dy++)
                if (level.getBlockState(col.above(dy)).is(Blocks.END_ROD) && level.getBlockState(col.above(dy - 1)).is(Blocks.PURPUR_PILLAR)) columns++;
        }
        h.assertTrue(columns >= WellAgeConfig.oldColumnsMin() && columns == piece.layout().columns().size(),
                "an old well stands " + columns + " of " + piece.layout().columns().size() + " columns");
        if (WellAgeConfig.oldPlinth()) {
            int paving = 0;
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++)
                    if (Math.max(Math.abs(x), Math.abs(z)) == 3 && level.getBlockState(heart.offset(x, 0, z)).is(io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get())) paving++;
            h.assertTrue(paving >= 10, "the old well's plinth ring has " + paving + " slate stones");
        }
        h.succeed();
    }

    /**
     * A border well stands all its planned tears, its rubble and its basin. Its layout is seeded by its seed and its
     * position, so it is built with several seeds at the test's spot: a tear landing on a fallen pillar, the crop patch or
     * a sculk vein (2026-12-21: about one border well in twenty) shows whatever the batch's position.
     */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aBorderWellHasTearsAndRubbleAndItsBasin(GameTestHelper h) {
        BlockPos heart = h.absolutePos(CENTRE);
        var level = h.getLevel();
        for (long k = 0; k < BORDER_SEEDS; k++) {
            long seed = level.getSeed() + k;
            for (int x = 0; x < 27; x++)
                for (int z = 0; z < 27; z++)
                    for (int y = 1; y < 14; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            ground(h);
            var piece = new FirstWellPiece(heart, seed, false, FirstWellSites.Age.BORDER);
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), new ChunkPos(heart), heart);
            assertBasin(h, level, heart, FirstWellSites.Age.BORDER);
            int tearBlocks = count(level, heart, ModTear.DIMENSIONAL_TEAR.get()), rubble = count(level, heart, ModCities.FRAGMENT_RUBBLE.get());
            int planned = piece.layout().tears().size();
            h.assertTrue(planned >= WellAgeConfig.borderTearsMin() && tearBlocks == planned * 3,
                    "a border well has " + tearBlocks + " tear blocks for " + planned + " planned tears of three (seed " + seed + ")");
            h.assertTrue(rubble >= WellAgeConfig.borderRubbleMin() && rubble <= WellAgeConfig.borderRubbleMax(), "a border well has " + rubble + " heaps of rubble (seed " + seed + ")");
            h.assertTrue(count(level, heart, ModEnchanting.CRACKED_VAULT.get()) == 0, "a border well has a vault (seed " + seed + ")");
            int rim = 0;
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++)
                    if (Math.max(Math.abs(x), Math.abs(z)) == 2 && level.getBlockState(heart.offset(x, 0, z)).isSolid()) rim++;
            h.assertTrue(WellAgeConfig.borderRimLoss() <= 0 || rim < 16, "a border well's rim is whole (seed " + seed + ")");
        }
        h.succeed();
    }

    /** Seeds {@link #aBorderWellHasTearsAndRubbleAndItsBasin} builds a border well with. */
    private static final int BORDER_SEEDS = 64;

    /** A border well, half-ruined, still takes a player in: built in the End, a player in its basin sinks. */
    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aBorderWellStillTakesAPlayerIn(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        BlockPos heart = new BlockPos(42600, 200, 41000);
        for (int cx = (heart.getX() - 16) >> 4; cx <= (heart.getX() + 16) >> 4; cx++)
            for (int cz = (heart.getZ() - 16) >> 4; cz <= (heart.getZ() + 16) >> 4; cz++) end.getChunk(cx, cz);
        for (int dx = -14; dx <= 14; dx++)
            for (int dz = -14; dz <= 14; dz++) {
                end.setBlock(heart.offset(dx, -1, dz), Blocks.END_STONE.defaultBlockState(), 2);
                for (int dy = 0; dy <= 6; dy++) end.setBlock(heart.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
            }
        build(end, heart, FirstWellSites.Age.BORDER);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            assertBasin(h, end, heart, FirstWellSites.Age.BORDER);
            h.assertTrue(end.getBlockEntity(heart) instanceof WellHeartBlockEntity be && be.full(), "the border well is not full");
            p.setGameMode(GameType.SURVIVAL);
            p.getPersistentData().remove(WellSink.REST);
            p.getPersistentData().remove(WellSink.FROM);
            StarLock.set(p, 4251L, -600, 800);
            p.teleportTo(end, heart.getX() + 1.5, heart.getY() + 0.25, heart.getZ() + 0.5, 0, 0);
            WellSink.forget(p);
            h.assertTrue(WellSink.basin(p) != null, "a player on the border well's liquid is not in its basin");
            for (int t = 1; t < WellEntryConfig.sinkTicks(); t++)
                h.assertTrue(WellSink.tick(p).kind() == WellSink.Kind.SINKING, "tick " + t + " in the border well: not sinking");
        } finally {
            WellSink.forget(p);
            StarLock.clear(p);
            h.getLevel().getServer().getPlayerList().remove(p);
            for (BlockPos q : BlockPos.betweenClosed(heart.offset(-14, -14, -14), heart.offset(14, 10, 14)))
                if (!end.getBlockState(q).isAir()) {
                    end.removeBlockEntity(q);
                    end.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
        }
        h.succeed();
    }

    /** The old well's vault table resolves and pays fragments and First Liquid every time, the rarer finds over many opens. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theOldWellVaultPaysFragmentsAndLiquid(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var key = WellAgeConfig.oldVaultLoot();
        h.assertTrue(key != null, "no old well vault table");
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        List<ItemStack> all = new ArrayList<>();
        int opens = 400;
        for (int i = 0; i < opens; i++)
            all.addAll(table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.VAULT)));
        int frags = count(all, ModFirst.ARCHITECTURAL_FRAGMENT.get()), liquid = count(all, ModFirst.FIRST_LIQUID.get());
        h.assertTrue(frags >= opens && liquid >= opens, "the old well's vault pays too little: " + frags + " fragments, " + liquid + " First Liquid");
        int sealed = count(all, ModFirst.SEALED_FIRST_LIQUID.get()), trinkets = count(all, ModFirst.FIRST_TRINKET.get());
        h.assertTrue(sealed > opens * 0.15 && sealed < opens * 0.35, sealed + " Sealed First Liquid in " + opens + " opens");
        h.assertTrue(trinkets > 0, "no First Trinket in " + opens + " opens");
        h.succeed();
    }

    private static int count(List<ItemStack> all, net.minecraft.world.item.Item item) {
        return all.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
