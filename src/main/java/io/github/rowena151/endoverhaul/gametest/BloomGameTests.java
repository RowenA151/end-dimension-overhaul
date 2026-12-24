package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class BloomGameTests {
    private static BlockPos bed(GameTestHelper h) {
        // Blooms root only in Breath Moss.
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), ModBloom.BREATH_MOSS.get());
        BlockPos b = new BlockPos(2, 1, 2);
        h.setBlock(b, ModBloom.BREATHBLOOM.get());
        return b;
    }

    private static int count(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x < 5; x++) for (int y = 0; y < 4; y++) for (int z = 0; z < 5; z++)
            if (h.getBlockState(new BlockPos(x, y, z)).is(ModBloom.BREATHBLOOM.get())) n++;
        return n;
    }

    @GameTest(template = "empty5", batch = "bloom_alarm")
    public static void bloomPowerComesFromItsPlaceInTheDomain(GameTestHelper h) {
        h.assertTrue(DomainLife.bloomPower(0, 800) == 15, "no full power at the domain's centre");
        h.assertTrue(DomainLife.bloomPower(800, 800) == 1, "no faint power at the domain's edge");
        h.assertTrue(DomainLife.bloomPower(801, 800) == 0, "power outside the domain");
        h.assertTrue(DomainLife.bloomPower(200, 800) > DomainLife.bloomPower(400, 800), "power does not rise toward the centre");
        h.assertTrue(DomainLife.withTide(14, 1.0, EndOverhaulConfig.bloomTideBonus()) == 15, "the tide lifted a bloom past 15");
        BlockPos b = bed(h);
        BlockPos abs = h.absolutePos(b);
        BlockState s = h.getBlockState(b);
        h.assertTrue(s.getAnalogOutputSignal(h.getLevel(), abs) == 0, "a shut bloom gives a signal");
        // The test world is no End domain: no power here, and a random tick leaves the bud shut.
        h.assertTrue(BreathbloomBlock.domainPower(h.getLevel(), abs) == 0, "power outside any domain");
        s.randomTick(h.getLevel(), abs, h.getLevel().random);
        h.assertFalse(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "a bloom opened outside any domain");
        BreathbloomBlock.open(h.getLevel(), abs, s, 9);
        BlockState open = h.getBlockState(b);
        h.assertTrue(open.getValue(BreathbloomBlock.OPEN), "the bloom did not open");
        h.assertTrue(open.getLightEmission(h.getLevel(), abs) == EndOverhaulConfig.bloomLight(), "an open bloom gives no light");
        h.assertTrue(open.getAnalogOutputSignal(h.getLevel(), abs) == 9, "a comparator does not read the bloom's power");
        // Outside a living domain (and with no Heart), its re-check shuts it.
        open.tick(h.getLevel(), abs, h.getLevel().random);
        h.assertFalse(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "the bloom stayed open outside a living domain");
        h.assertTrue(h.getBlockState(b).getLightEmission(h.getLevel(), abs) == 0, "a shut bloom gives light");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "bloom_heart")
    public static void bloomOpensOverAHeartsZone(GameTestHelper h) {
        BlockPos b = bed(h);
        BlockPos abs = h.absolutePos(b);
        String dim = h.getLevel().dimension().location().toString();
        HeartRegistry.get(h.getLevel().getServer()).add(dim, abs.below());
        try {
            h.getBlockState(b).randomTick(h.getLevel(), abs, h.getLevel().random);
            h.assertTrue(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "a Heart's zone did not open the bloom");
            h.getBlockState(b).tick(h.getLevel(), abs, h.getLevel().random);
            h.assertTrue(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "the bloom shut inside a Heart's zone");
        } finally {
            HeartRegistry.get(h.getLevel().getServer()).remove(dim, abs.below());
        }
        h.getBlockState(b).tick(h.getLevel(), abs, h.getLevel().random);
        // Another test's Heart nearby may still hold it open: only then is open right.
        boolean held = io.github.rowena151.endoverhaul.domain.Destabilisation.inHeartZone(h.getLevel(), Vec3.atCenterOf(abs))
                || h.getBlockState(b).getValue(BreathbloomBlock.POWER) > 0;
        if (!held) h.assertFalse(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "the bloom stayed open with the Heart gone");
        h.succeed();
    }

    /**
     * Economy pass (2026-12-20): blooms packed into one crowding box share the dragon's presence, so a stacked bed is
     * no bigger XP farm than a wild patch. A lone bloom counts only itself; a bed of 25 counts all 25 and, over many
     * condenses, gives about {@code bloom.xpCrowdShare} blooms' worth.
     */
    @GameTest(template = "empty5", batch = "bloom_crowd")
    public static void aPackedBloomBedSharesTheDragonsPresence(GameTestHelper h) {
        BlockPos lone = bed(h);
        h.assertTrue(BreathbloomBlock.crowd(h.getLevel(), h.absolutePos(lone)) == 1, "a lone bloom is crowded");
        // A layer stacked far above (past any small box) still shares: bloom towers are no way round the share.
        BlockPos high = h.absolutePos(lone).above(40);
        h.getLevel().setBlock(high.below(), ModBloom.BREATH_MOSS.get().defaultBlockState(), 2);
        h.getLevel().setBlock(high, ModBloom.BREATHBLOOM.get().defaultBlockState(), 2);
        int stacked = BreathbloomBlock.crowd(h.getLevel(), h.absolutePos(lone));
        h.getLevel().setBlock(high, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        h.getLevel().setBlock(high.below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(stacked == 2, "a bloom 40 blocks above counted " + stacked + " in the crowd, not 2");
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), ModBloom.BREATHBLOOM.get());
        int crowd = BreathbloomBlock.crowd(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 0)));
        h.assertTrue(crowd == 25, "a bed of 25 blooms counted " + crowd);
        int share = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.bloomXpCrowdShare();
        if (share > 0 && share < 25) {
            int orbs = 0, rounds = 400;
            for (int k = 0; k < rounds; k++) for (int b = 0; b < 25; b++) if (io.github.rowena151.endoverhaul.bloom.BloomXp.shares(crowd, share, h.getLevel().random.nextDouble())) orbs++;
            double per = orbs / (double) rounds;
            h.assertTrue(per < share * 1.2, "25 crowded blooms condensed " + per + " a round, their share is " + share);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "bloom_plant")
    public static void breathPlantsABudAndBoneMealDoesNothing(GameTestHelper h) {
        BlockPos b = bed(h);
        BlockPos abs = h.absolutePos(b);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertTrue(count(h) == 1, "bone meal spread a bloom");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_BREATH));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertTrue(count(h) == 2, "a bottle of breath did not plant a bud");
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle did not come back");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "bloom_bottle", timeoutTicks = 400)
    public static void aGlassBottleDrawsAnOpenBloomsBreathOnceADay(GameTestHelper h) {
        BlockPos b = bed(h);
        BlockPos abs = h.absolutePos(b);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        String dim = h.getLevel().dimension().location().toString();
        HeartRegistry.get(h.getLevel().getServer()).add(dim, abs.below());
        Runnable done = () -> {
            HeartRegistry.get(h.getLevel().getServer()).remove(dim, abs.below());
            h.getLevel().getServer().getPlayerList().remove(p);
        };
        try {
            BreathbloomBlock.open(h.getLevel(), abs, h.getBlockState(b), 0);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            h.assertTrue(p.getMainHandItem().is(Items.DRAGON_BREATH), "the bottle holds " + p.getMainHandItem());
            h.assertTrue(h.getBlockState(b).getValue(BreathbloomBlock.SPENT), "the bottled bloom did not shut");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "a shut bloom filled a bottle");
            // Broken and set down again it is still spent: no endless breath from one bloom.
            var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(b), h.getLevel(), abs, null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(ModBloom.BREATHBLOOM.get().asItem()), "a spent bloom dropped " + drops);
            h.setBlock(b, net.minecraft.world.level.block.Blocks.AIR);
            p.setItemInHand(InteractionHand.MAIN_HAND, drops.get(0));
            BlockPos soil = abs.below();
            p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
            h.assertTrue(h.getBlockState(b).is(ModBloom.BREATHBLOOM.get()), "the bloom was not set down again");
        } catch (RuntimeException e) {
            done.run();
            throw e;
        }
        // The re-check that was pending when it was bottled must not end its day early.
        h.runAfterDelay(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.bloomRecheckTicks() + 20, () -> {
            boolean spent = h.getBlockState(b).getValue(BreathbloomBlock.SPENT);
            done.run();
            h.assertTrue(spent, "the bottled bloom's day ended at its old re-check");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "bloom_grazer")
    public static void aGrazerEatsAnOpenBloomAndBreeds(GameTestHelper h) {
        BlockPos b = bed(h);
        BlockPos abs = h.absolutePos(b);
        BreathGrazer g = h.spawn(ModGrazers.BREATH_GRAZER.get(), new Vec3(2.5, 2, 2.5));
        g.setPersistenceRequired();
        g.setNoAi(true);
        String dim = h.getLevel().dimension().location().toString();
        HeartRegistry.get(h.getLevel().getServer()).add(dim, abs.below());
        try {
            BreathbloomBlock.open(h.getLevel(), abs, h.getBlockState(b), 0);
            h.getBlockState(b).tick(h.getLevel(), abs, h.getLevel().random);
            BlockState s = h.getBlockState(b);
            h.assertTrue(g.isInLove(), "the Grazer did not come into breeding mode");
            h.assertTrue(s.getValue(BreathbloomBlock.SPENT) && !s.getValue(BreathbloomBlock.OPEN), "the eaten bloom did not shut");
            // A spent bloom ignores its domain and its Heart until its day is up.
            BreathbloomBlock.open(h.getLevel(), abs, s, 12);
            h.assertFalse(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "a spent bloom opened");
            g.resetLove();
            g.setAge(6000); // not ready to breed again, so it does not eat the bloom twice
            h.getBlockState(b).tick(h.getLevel(), abs, h.getLevel().random); // the long tick: its day is over
            h.assertFalse(h.getBlockState(b).getValue(BreathbloomBlock.SPENT), "the bloom stayed spent after its day");
            h.assertTrue(h.getBlockState(b).getValue(BreathbloomBlock.OPEN), "the bloom did not reopen over the Heart");
        } finally {
            HeartRegistry.get(h.getLevel().getServer()).remove(dim, abs.below());
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "bloom_floor")
    public static void sproutsAndBloomsRootOnlyInBreathMoss(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        var level = h.getLevel();
        BlockPos moss = new BlockPos(1, 0, 1), sprout = new BlockPos(1, 1, 1), carpet = new BlockPos(3, 1, 3);
        h.setBlock(moss, ModBloom.BREATH_MOSS.get());
        h.assertTrue(h.getBlockState(moss).getLightEmission(level, h.absolutePos(moss)) == EndOverhaulConfig.breathMossLight(), "Breath Moss gives no glow");
        h.assertTrue(h.getBlockState(moss).isCollisionShapeFullBlock(level, h.absolutePos(moss)), "Breath Moss is not a full block");
        // On End Stone, or any ground but moss, neither a sprout nor a bloom holds.
        h.assertFalse(ModBloom.GROVE_SPROUT.get().defaultBlockState().canSurvive(level, h.absolutePos(new BlockPos(2, 1, 2))), "a sprout roots in End Stone");
        h.assertFalse(ModBloom.BREATHBLOOM.get().defaultBlockState().canSurvive(level, h.absolutePos(new BlockPos(2, 1, 2))), "a bloom roots in End Stone");
        h.setBlock(new BlockPos(2, 0, 2), io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get());
        h.assertFalse(ModBloom.GROVE_SPROUT.get().defaultBlockState().canSurvive(level, h.absolutePos(new BlockPos(2, 1, 2))), "a sprout roots in Chorus Loam");
        h.assertTrue(ModBloom.GROVE_SPROUT.get().defaultBlockState().canSurvive(level, h.absolutePos(sprout)), "a sprout will not root in Breath Moss");
        h.assertTrue(ModBloom.BREATHBLOOM.get().defaultBlockState().canSurvive(level, h.absolutePos(sprout)), "a bloom will not root in Breath Moss");
        h.setBlock(sprout, ModBloom.GROVE_SPROUT.get());
        // The carpet lies on any sturdy top and glows like the moss.
        h.setBlock(carpet, io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_CARPET.get());
        h.assertTrue(h.getBlockState(carpet).getLightEmission(level, h.absolutePos(carpet)) == EndOverhaulConfig.breathMossLight(), "the carpet gives no glow");
        h.assertFalse(io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_CARPET.get().defaultBlockState().canSurvive(level,
                h.absolutePos(new BlockPos(2, 3, 2))), "a carpet would hang in the air");
        h.setBlock(moss, Blocks.END_STONE);
        h.setBlock(carpet.below(), Blocks.AIR);
        h.assertBlockNotPresent(ModBloom.GROVE_SPROUT.get(), sprout);
        h.assertBlockNotPresent(io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_CARPET.get(), carpet);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "bloom_floor")
    public static void boneMealSpreadsBreathMossFasterNearCoral(GameTestHelper h) {
        var level = h.getLevel();
        // Two beds side by side would share their coral: run the plain one first, then add coral and run again.
        int plain = 0, coral = 0;
        for (int round = 0; round < 2; round++) {
            for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 1, z), x % 2 == 0 ? Blocks.END_STONE : io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get());
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
            if (round == 1) h.setBlock(new BlockPos(0, 2, 0), io.github.rowena151.endoverhaul.registry.ModCoral.DOMAIN_CORAL_BLOCK.get());
            BlockPos m = new BlockPos(2, 1, 2);
            h.setBlock(m, ModBloom.BREATH_MOSS.get());
            var abs = h.absolutePos(m);
            h.assertTrue(io.github.rowena151.endoverhaul.ground.BreathMossBlock.coralNear(level, abs) == (round == 1), "coral seen wrong in round " + round);
            var block = (io.github.rowena151.endoverhaul.ground.BreathMossBlock) ModBloom.BREATH_MOSS.get();
            for (int i = 0; i < 6; i++) block.performBonemeal(level, net.minecraft.util.RandomSource.create(100 + i), abs, h.getBlockState(m));
            int n = 0;
            for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (h.getBlockState(new BlockPos(x, 1, z)).is(ModBloom.BREATH_MOSS.get())) n++;
            if (round == 0) plain = n; else coral = n;
        }
        h.assertTrue(plain > 3, "bone meal spread Breath Moss to only " + (plain - 1) + " blocks");
        h.assertTrue(coral > plain, "coral did not speed the moss (" + coral + " with, " + plain + " without)");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "bloom_floor")
    public static void chorusRootsInTheGrovesSoils(GameTestHelper h) {
        var level = h.getLevel();
        var soils = new net.minecraft.world.level.block.Block[] {io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get(),
                io.github.rowena151.endoverhaul.registry.ModGround.PEBBLED_LOAM.get(), io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get()};
        for (int i = 0; i < soils.length; i++) {
            BlockPos g = new BlockPos(i + 1, 1, 2);
            h.setBlock(g, soils[i]);
            h.assertTrue(Blocks.CHORUS_FLOWER.defaultBlockState().canSurvive(level, h.absolutePos(g.above())), "a chorus flower will not stand on " + soils[i]);
            h.assertTrue(Blocks.CHORUS_PLANT.defaultBlockState().canSurvive(level, h.absolutePos(g.above())), "a chorus stem will not stand on " + soils[i]);
        }
        h.succeed();
    }

    /** Moss that goes gray with its domain keeps its sprouts and blooms: they don't pop off as litter. Dug out, they do. */
    @GameTest(template = "empty5")
    public static void sproutsStandOnGrayedMoss(GameTestHelper h) {
        var level = h.getLevel();
        var up = new net.minecraft.core.BlockPos[] {h.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1)), h.absolutePos(new net.minecraft.core.BlockPos(3, 2, 1)),
                h.absolutePos(new net.minecraft.core.BlockPos(1, 2, 3))};
        var plants = new net.minecraft.world.level.block.Block[] {io.github.rowena151.endoverhaul.registry.ModChorus.STABLE_GROVE_SPROUT.get(), ModBloom.BREATHBLOOM.get(),
                io.github.rowena151.endoverhaul.registry.ModBrewer.CULTURE_BLOOM.get()};
        var ashen = io.github.rowena151.endoverhaul.registry.ModFen.ASHEN_MOSS.get().defaultBlockState();
        for (int i = 0; i < up.length; i++) {
            level.setBlockAndUpdate(up[i].below(), ModBloom.BREATH_MOSS.get().defaultBlockState());
            level.setBlockAndUpdate(up[i], plants[i].defaultBlockState());
            level.setBlockAndUpdate(up[i].below(), ashen);
            h.assertTrue(level.getBlockState(up[i]).is(plants[i]), plants[i] + " popped off when its moss went gray");
            level.setBlockAndUpdate(up[i].below(), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState());
            h.assertTrue(level.getBlockState(up[i]).isAir(), plants[i] + " stands on bare End Stone");
        }
        h.succeed();
    }
}
