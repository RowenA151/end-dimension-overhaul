package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawlerSpawner;
import io.github.rowena151.endoverhaul.entity.DrifterSpawner;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeldWater;
import io.github.rowena151.endoverhaul.under.HushCharge;
import io.github.rowena151.endoverhaul.under.SpoutBottles;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The deep layer (plan Dec 21): the deep_shelf biome band, Tearspouts and Abyss Moss. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DeepLayerGameTests {
    private DeepLayerGameTests() {}

    static final ResourceKey<Biome> DEEP_SHELF = ResourceKey.create(Registries.BIOME, EndOverhaul.id("deep_shelf"));

    /** deep_shelf claims the band under every surface biome, never the world's floor quart (features placed with no height read it) nor above biomeTop. */
    @GameTest(template = "empty5")
    public static void deepShelfClaimsTheBandUnderEverything(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var end = biomes.getHolderOrThrow(Biomes.THE_END);
        var deep = biomes.getHolderOrThrow(DEEP_SHELF);
        h.assertTrue(EndLattice.activeOrNull() != null, "no active lattice");
        var src = new ClusterBiomeSource(end, end, end, end, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), List.of(new ClusterBiomeSource.Vertical(UnderBiomes.DEEP_SHELF, deep)));
        var s = net.minecraft.world.level.biome.Climate.empty();
        h.assertTrue(src.getNoiseBiome(3, -8, 7, s).is(DEEP_SHELF), "y -30 is not deep_shelf");
        h.assertTrue(src.getNoiseBiome(-90, -14, 40, s).is(DEEP_SHELF), "the sea surface is not deep_shelf");
        h.assertFalse(src.getNoiseBiome(3, -16, 7, s).is(DEEP_SHELF), "the floor quart (y -64) was claimed");
        h.assertFalse(src.getNoiseBiome(3, 0, 7, s).is(DEEP_SHELF), "y 2 was claimed");
        h.succeed();
    }

    /** The Hushed Shoals take their own columns of the band, and only those; deep_shelf keeps the rest. */
    @GameTest(template = "empty5")
    public static void theHushedShoalsTakeTheirOwnColumns(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var end = biomes.getHolderOrThrow(Biomes.THE_END);
        var lat = EndLattice.activeOrNull();
        h.assertTrue(lat != null, "no active lattice");
        var src = new ClusterBiomeSource(end, end, end, end, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), List.of(new ClusterBiomeSource.Vertical(UnderBiomes.HUSHED_SHOALS, biomes.getHolderOrThrow(UnderBiomes.HUSHED_KEY)),
                        new ClusterBiomeSource.Vertical(UnderBiomes.DEEP_SHELF, biomes.getHolderOrThrow(DEEP_SHELF))));
        var s = net.minecraft.world.level.biome.Climate.empty();
        int hushed = 0, plain = 0;
        for (int qx = -600; qx < 600; qx += 9)
            for (int qz = -600; qz < 600; qz += 9) {
                int x = (qx << 2) + 2, z = (qz << 2) + 2;
                var want = io.github.rowena151.endoverhaul.under.HushedShoals.in(lat, x, z) ? UnderBiomes.HUSHED_KEY : DEEP_SHELF;
                if (want == UnderBiomes.HUSHED_KEY) hushed++;
                else plain++;
                var got = src.getNoiseBiome(qx, -10, qz, s);
                h.assertTrue(got.is(want), "at " + x + " " + z + " the deep is " + got + ", not " + want);
            }
        h.assertTrue(hushed > 0 && plain > hushed, "hushed " + hushed + ", plain " + plain);
        h.succeed();
    }

    // seven up: a charge may drop 4, and the plot has a floor
    /** A noise's charge runs over uneven ground to the ring's catalyst and stirs it; with the catalyst gone none sets out, and a gap stops one. */
    @GameTest(template = "empty27", batch = "hush_charge", timeoutTicks = 200)
    public static void sculkCarriesNoiseToTheRing(GameTestHelper h) {
        BlockPos from = new BlockPos(2, 7, 5), heart = new BlockPos(20, 7, 7), cut = new BlockPos(2, 7, 20), other = new BlockPos(20, 7, 20);
        for (int x = 1; x < 23; x++)
            for (int z = 3; z < 23; z++) if (z < 10 || z > 17 && (x < 8 || x > 14)) h.setBlock(new BlockPos(x, 7 + (x > 9 && x < 13 ? 2 : 0), z), Blocks.SCULK);
        var level = h.getLevel();
        h.assertFalse(HushCharge.send(level, h.absolutePos(from), h.absolutePos(heart)), "a charge set out with no catalyst to go to");
        h.setBlock(heart, Blocks.SCULK_CATALYST);
        h.setBlock(other, Blocks.SCULK_CATALYST);
        int before = HushCharge.stirred();
        h.assertTrue(HushCharge.send(level, h.absolutePos(from), h.absolutePos(heart)), "no charge set out");
        h.assertTrue(HushCharge.send(level, h.absolutePos(cut), h.absolutePos(other)), "no second charge set out");
        h.succeedWhen(() -> {
            h.assertTrue(HushCharge.out() == 0, "still on its way");
            h.assertTrue(HushCharge.stirred() == before + 1, "stirred " + (HushCharge.stirred() - before) + " rings, not the one it could reach");
        });
    }

    /** Water that hangs in the waters' shape flows inside it and never out of it; water elsewhere is vanilla's. */
    @GameTest(template = "empty5")
    public static void hangingWaterNeverFlowsOutOfItsShape(GameTestHelper h) {
        var l = EndLattice.activeOrNull();
        h.assertTrue(l != null, "no active lattice");
        var end = h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END);
        var at = HangingWatersSmoke.nearest(l, 4, c -> c.depth >= 8);
        h.assertTrue(at != null, "no lake within 3000 blocks");
        var c = io.github.rowena151.endoverhaul.worldgen.HangingWatersSource.column(l, at.getX(), at.getZ());
        BlockPos bottom = at.atY(c.bottom), top = at.atY(c.top - 1);
        var water = net.minecraft.world.level.material.Fluids.FLOWING_WATER;
        h.assertTrue(HeldWater.stops(end, bottom, bottom.below(), water), "it may fall out of the bottom");
        h.assertFalse(HeldWater.stops(end, top, top.below(), water), "it may not flow down inside");
        h.assertFalse(HeldWater.stops(end, top.above(12), top.above(11), water), "water poured over the lake is held too");
        h.assertFalse(HeldWater.stops(end, bottom, bottom.below(), io.github.rowena151.endoverhaul.registry.ModFluids.FLOWING_VOID_TEARS.get()), "void tears are held too");
        h.assertFalse(HeldWater.stops(h.getLevel().getServer().overworld(), bottom, bottom.below(), water), "the Overworld's water is held too");
        h.succeed();
    }

    /** Seam Crawlers want the deep's rock wholly dark: Abyss Moss, lit or quiet, keeps them off. */
    @GameTest(template = "empty5", timeoutTicks = 2000)
    public static void mossLightKeepsSeamCrawlersOff(GameTestHelper h) {
        // a sealed 1-block hollow, so the lights of the tests next door don't reach it
        var spot = new BlockPos(2, 2, 2);
        BlockPos.betweenClosed(1, 1, 1, 3, 3, 3).forEach(p -> { if (!p.equals(spot)) h.setBlock(p, ModGround.VOID_SLATE.get()); });
        // light is worked out on its own thread while the test server ticks as fast as it can: wait for it, never a set time
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(SeamCrawlerSpawner.darkInTheDeep(h.getLevel(), h.absolutePos(spot)), "the bare rock is not dark"))
                .thenExecute(() -> h.setBlock(spot.east(), ModUnder.ABYSS_MOSS.get()))
                .thenWaitUntil(() -> h.assertFalse(SeamCrawlerSpawner.darkInTheDeep(h.getLevel(), h.absolutePos(spot)), "a crawler could spawn in the moss's light"))
                .thenSucceed();
    }

    /** More Drifters for a player down in the deep layer; a cap of 0 turns them off there too. */
    @GameTest(template = "empty5")
    public static void moreDriftersInTheDeep(GameTestHelper h) {
        int top = UnderConfig.biomeTop();
        h.assertValueEqual(DrifterSpawner.capAt(6, top + 10), 6, "the cap over the deep");
        h.assertValueEqual(DrifterSpawner.capAt(6, top - 10), Math.max(6, HushedConfig.drifterCap()), "the cap in the deep");
        h.assertValueEqual(DrifterSpawner.capAt(0, top - 10), 0, "a cap of 0 in the deep");
        h.succeed();
    }

    /** A mob standing in a Tearspout rises; one falling in is caught. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aTearspoutLiftsAndCatches(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(2, y, 2), ModUnder.TEARSPOUT.get());
        var z = h.spawn(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 2.5));
        z.setDeltaMovement(0, -2.0, 0);
        double y0 = z.getY();
        h.runAfterDelay(10, () -> {
            h.assertTrue(z.getY() > y0 + 0.5, "the spout did not lift the mob: " + z.getY() + " from " + y0);
            h.assertTrue(z.fallDistance < 1, "fall distance not reset in the spout");
            h.succeed();
        });
    }

    /** Only the top block of a Tearspout is its crown, and it follows the column up and down. */
    @GameTest(template = "empty5")
    public static void aTearspoutIsCrownedOnTopOnly(GameTestHelper h) {
        var crown = io.github.rowena151.endoverhaul.under.TearspoutBlock.CROWN;
        BlockPos low = new BlockPos(2, 1, 2), mid = low.above(), high = mid.above();
        h.setBlock(low, ModUnder.TEARSPOUT.get().defaultBlockState().setValue(crown, true));
        h.setBlock(mid, ModUnder.TEARSPOUT.get().defaultBlockState().setValue(crown, true));
        h.assertBlockProperty(low, crown, false);
        h.assertBlockProperty(mid, crown, true);
        h.setBlock(high, ModUnder.TEARSPOUT.get().defaultBlockState().setValue(crown, true));
        h.assertBlockProperty(mid, crown, false);
        h.setBlock(high, Blocks.AIR);
        h.assertBlockProperty(mid, crown, true);
        h.succeed();
    }

    /** Abyss Moss takes 80% of a fall's damage away. */
    @GameTest(template = "empty5")
    public static void abyssMossCutsFallDamage(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModUnder.ABYSS_MOSS.get());
        Zombie z = h.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2.0, 2.5));
        float before = z.getHealth();
        ModUnder.ABYSS_MOSS.get().fallOn(h.getLevel(), h.getBlockState(at), h.absolutePos(at), z, 23.0F);
        float lost = before - z.getHealth();
        h.assertTrue(lost > 0 && lost <= 4.01F, "a 23-block fall onto moss cost " + lost + " (unmossed: 20)");
        h.succeed();
    }

    /** Abyss Moss's light: its configured alive and quiet levels, the quiet one dimmer and both above 0 (any block light stops hostile spawns in the End). */
    @GameTest(template = "empty5")
    public static void abyssMossGlows(GameTestHelper h) {
        var s = ModUnder.ABYSS_MOSS.get().defaultBlockState();
        int quiet = s.setValue(io.github.rowena151.endoverhaul.under.TearspoutBlock.QUIET, true).getLightEmission();
        h.assertTrue(s.getLightEmission() == io.github.rowena151.endoverhaul.config.UnderConfig.abyssMossLight(), "alive moss light " + s.getLightEmission());
        h.assertTrue(quiet == io.github.rowena151.endoverhaul.config.UnderConfig.abyssMossLightQuiet(), "quiet moss light " + quiet);
        h.assertTrue(quiet > 0 && quiet <= s.getLightEmission(), "quiet moss should glow no brighter, but still glow");
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos floor = h.absolutePos(new BlockPos(2, 0, 2));
        var hit = new net.minecraft.world.phys.BlockHitResult(floor.above().getBottomCenter(), net.minecraft.core.Direction.UP, floor, false);
        for (var item : List.of(ModUnder.ABYSS_MOSS_ITEM.get(), ModUnder.BREATHING_SLATE_ITEM.get())) {
            var laid = item.getBlock().getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(item), hit));
            var set = laid.is(ModUnder.ABYSS_MOSS.get()) ? io.github.rowena151.endoverhaul.under.TearspoutBlock.QUIET : io.github.rowena151.endoverhaul.under.BreathingSlateBlock.QUIET;
            h.assertTrue(laid.getValue(set), item + " laid outside the End is lively until its first random tick");
        }
        h.succeed();
    }

    /** A glass bottle used in a spout fills a Bottle of Void Tears. */
    @GameTest(template = "empty5")
    public static void aBottleFillsInASpout(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModUnder.TEARSPOUT.get());
        h.setBlock(new BlockPos(2, 2, 2), ModUnder.TEARSPOUT.get());
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        h.assertTrue(SpoutBottles.inSpout(p), "player not seen in the spout");
        var e = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        SpoutBottles.onUse(e);
        // (a mock player counts as creative: the bottle stays in hand and the filled one goes to the inventory)
        h.assertTrue(p.getInventory().countItem(ModItems.VOID_TEARS_BOTTLE.get()) == 1, "no tears bottle: " + p.getMainHandItem());
        h.assertTrue(p.getStats().getValue(net.minecraft.stats.Stats.ITEM_USED.get(Items.GLASS_BOTTLE)) == 1, "the bottle does not count as used");
        h.succeed();
    }
}
