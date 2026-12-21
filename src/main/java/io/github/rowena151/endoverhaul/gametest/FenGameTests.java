package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.fen.AshenMossBlock;
import io.github.rowena151.endoverhaul.fen.FenAshBlock;
import io.github.rowena151.endoverhaul.fen.FenLife;
import io.github.rowena151.endoverhaul.fen.FenMoss;
import io.github.rowena151.endoverhaul.fen.FenSiltBlock;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Breath Fen's live look (docs/20): moss greys where there is no life and greens again where there is, ash settles
 * and blows away, a pool dries and refills whole, and nothing spawns in a dead fen. The life is passed in, or comes
 * from a placed Dragon Heart (the Overworld has no dragons' life). End terrain is the smoke test's.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FenGameTests {
    private FenGameTests() {}

    /** Random ticks until {@code done}, at most {@code n}; true when it happened. */
    private static boolean until(int n, Runnable step, java.util.function.BooleanSupplier done) {
        for (int i = 0; i < n && !done.getAsBoolean(); i++) step.run();
        return done.getAsBoolean();
    }

    /** A spot in the plot that does (or does not) crumble when dead. */
    private static BlockPos spot(GameTestHelper h, boolean crumbles) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                BlockPos p = new BlockPos(x, 1, z);
                if (AshenMossBlock.crumbles(h.absolutePos(p)) == crumbles && (crumbles || AshenMossBlock.gathersAsh(h.absolutePos(p)) || x == 4 && z == 4))
                    return p;
            }
        return null;
    }

    @GameTest(template = "empty5")
    public static void fenMossGreysWithNoLifeAndGreensWithLife(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        RandomSource r = RandomSource.create(5);
        BlockPos at = spot(h, false);
        if (at == null) {
            h.succeed(); // no non-crumbling spot in this plot (the share is a config value): nothing to check here
            return;
        }
        BlockPos abs = h.absolutePos(at);
        h.setBlock(at, ModBloom.BREATH_MOSS.get());
        // Outside a fen (the test world is no Breath Fen) Breath Moss keeps the Grove's rules: it never greys.
        for (int i = 0; i < 200; i++) FenMoss.tick(level, abs, r);
        h.assertTrue(h.getBlockState(at).is(ModBloom.BREATH_MOSS.get()), "Breath Moss outside a fen greyed");
        h.setBlock(at.above(), io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_CARPET.get());
        h.assertTrue(until(400, () -> FenMoss.settle(level, abs, 0.0, r), () -> h.getBlockState(at).is(ModFen.ASHEN_MOSS.get())),
                "fen moss with no life never greyed");
        h.assertTrue(h.getBlockState(at.above()).isAir(), "a Breath Moss Carpet stayed on moss that greyed");
        // Between the dead and alive thresholds nothing changes.
        for (int i = 0; i < 200; i++) AshenMossBlock.settle(level, abs, (io.github.rowena151.endoverhaul.config.FenConfig.deadLife()
                + io.github.rowena151.endoverhaul.config.FenConfig.aliveLife()) / 2, r);
        h.assertTrue(h.getBlockState(at).is(ModFen.ASHEN_MOSS.get()), "grey moss changed between the dead and alive thresholds");
        if (AshenMossBlock.gathersAsh(abs)) {
            h.assertTrue(until(2000, () -> AshenMossBlock.settle(level, abs, 0.0, r), () -> h.getBlockState(at.above()).is(ModFen.FEN_ASH.get())),
                    "no ash settled on dead grey moss");
            BlockPos ash = abs.above();
            h.assertTrue(until(400, () -> FenAshBlock.settle(level, ash, 1.0, r), () -> h.getBlockState(at.above()).isAir()), "ash stayed where life came back");
        }
        h.assertTrue(h.getBlockState(at).is(ModFen.ASHEN_MOSS.get()), "a non-crumbling spot crumbled");
        h.assertTrue(until(400, () -> AshenMossBlock.settle(level, abs, 1.0, r), () -> h.getBlockState(at).is(ModBloom.BREATH_MOSS.get())),
                "grey moss never greened with full life");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void deadGreyMossCrumblesOnlyOnItsShareOfSpots(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        RandomSource r = RandomSource.create(6);
        BlockPos at = spot(h, true);
        if (at == null) {
            h.succeed();
            return;
        }
        BlockPos abs = h.absolutePos(at);
        h.setBlock(at, ModFen.ASHEN_MOSS.get());
        h.assertTrue(until(2000, () -> AshenMossBlock.settle(level, abs, 0.0, r), () -> h.getBlockState(at).is(Blocks.END_STONE)),
                "dead grey moss on a crumbling spot never crumbled to End Stone");
        h.succeed();
    }

    /** A placed Dragon Heart's zone brings a fen's moss back even with no dragon (the life FenLife reads). */
    @GameTest(template = "empty5", batch = "fen_heart")
    public static void aHeartsZoneGivesAFenLife(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(new BlockPos(2, 1, 2));
        h.assertTrue(FenLife.life(level, abs) == 0, "life in the Overworld with no Heart");
        String dim = level.dimension().location().toString();
        HeartRegistry.get(level.getServer()).add(dim, abs.below());
        try {
            h.assertTrue(FenLife.life(level, abs) >= io.github.rowena151.endoverhaul.config.FenConfig.aliveLife(), "a Heart's zone gives the fen no life");
        } finally {
            HeartRegistry.get(level.getServer()).remove(dim, abs.below());
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aFenPoolDriesAndRefillsWhole(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var silt = ModFen.FEN_SILT.get().defaultBlockState();
        var tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        // A 3x1 pool: two columns 1 deep, the middle 2 deep, walled in by stone.
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 4; y++)
                for (int z = 1; z < 4; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        int[] depth = {1, 2, 1};
        for (int i = 0; i < 3; i++) {
            int d = depth[i];
            h.setBlock(new BlockPos(1 + i, 3 - d, 2), silt.setValue(FenSiltBlock.DEPTH, d));
            for (int k = 0; k < d; k++) h.setBlock(new BlockPos(1 + i, 3 - k, 2), tears);
        }
        BlockPos start = h.absolutePos(new BlockPos(1, 2, 2));
        var pool = FenSiltBlock.settle(level, start, true);
        h.assertTrue(pool.size() == 3, "the pool holds " + pool.size() + " silt, not 3");
        for (BlockPos q : pool) {
            h.assertTrue(level.getBlockState(q).getValue(FenSiltBlock.DRY), "silt stayed wet");
            for (int k = 1; k <= level.getBlockState(q).getValue(FenSiltBlock.DEPTH); k++)
                h.assertTrue(level.getBlockState(q.above(k)).isAir(), "tears left in a dried pool at " + q.above(k));
        }
        FenSiltBlock.settle(level, start, false);
        for (BlockPos q : pool) {
            h.assertFalse(level.getBlockState(q).getValue(FenSiltBlock.DRY), "silt stayed dry");
            for (int k = 1; k <= level.getBlockState(q).getValue(FenSiltBlock.DEPTH); k++)
                h.assertTrue(level.getFluidState(q.above(k)).getType().isSame(ModFluids.VOID_TEARS.get()), "a refilled pool lacks tears at " + q.above(k));
        }
        // Silt set down by hand (depth 0) is never part of a natural pool; it only fills as a home pond (FenReworkGameTests).
        h.setBlock(new BlockPos(0, 3, 0), silt);
        h.assertTrue(FenSiltBlock.settle(level, h.absolutePos(new BlockPos(0, 3, 0)), false).isEmpty(), "plain silt was taken for a pool");
        h.assertTrue(silt.isRandomlyTicking(), "silt set down by hand never random ticks, so it can make no home pond");
        h.succeed();
    }

    /** In a dead Breath Fen nothing spawns; give it life (a Heart's zone) and spawns may come. */
    @GameTest(template = "empty5", batch = "fen_spawns", timeoutTicks = 60)
    public static void nothingSpawnsInADeadFen(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var server = level.getServer();
        BlockPos abs = h.absolutePos(new BlockPos(2, 2, 2));
        int y0 = Math.max(level.getMinBuildHeight(), abs.getY() - 8);
        String box = (abs.getX() - 8) + " " + y0 + " " + (abs.getZ() - 8) + " " + (abs.getX() + 8) + " " + (abs.getY() + 8) + " " + (abs.getZ() + 8);
        String before = level.getBiome(abs).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
        var src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4).withLevel(level);
        server.getCommands().performPrefixedCommand(src, "fillbiome " + box + " endoverhaul:breath_fen");
        String dim = level.dimension().location().toString();
        try {
            h.assertTrue(FenLife.inFen(level, abs), "fillbiome did not make a Breath Fen");
            var grazer = ModGrazers.BREATH_GRAZER.get().create(level);
            grazer.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
            var ev = NeoForge.EVENT_BUS.post(new MobSpawnEvent.PositionCheck(grazer, level, MobSpawnType.NATURAL, null));
            h.assertTrue(ev.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL, "a natural spawn in a dead fen was not refused");
            var place = NeoForge.EVENT_BUS.post(new MobSpawnEvent.SpawnPlacementCheck(ModGrazers.BREATH_GRAZER.get(), level, MobSpawnType.NATURAL, abs,
                    level.random, true));
            h.assertTrue(place.getResult() == MobSpawnEvent.SpawnPlacementCheck.Result.FAIL, "a spawn placement in a dead fen was not refused");
            var egg = NeoForge.EVENT_BUS.post(new MobSpawnEvent.PositionCheck(grazer, level, MobSpawnType.SPAWN_EGG, null));
            h.assertFalse(egg.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL, "a spawn egg in a dead fen was refused");
            HeartRegistry.get(server).add(dim, abs.below());
            h.assertFalse(FenLife.refused(level, abs), "spawns still refused in a fen with life");
        } finally {
            HeartRegistry.get(server).remove(dim, abs.below());
            server.getCommands().performPrefixedCommand(src, "fillbiome " + box + " " + before);
        }
        h.succeed();
    }
}
