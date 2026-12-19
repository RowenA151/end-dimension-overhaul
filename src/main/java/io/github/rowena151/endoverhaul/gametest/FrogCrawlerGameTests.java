package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity;
import io.github.rowena151.endoverhaul.crawler.ChorusNestFeature;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.pond.TearPondSpawner;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.worldgen.TearPoolFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T11: the Tear Frog eats Endermites (experience only); nests in pith trunks; standalone void-tear pools. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FrogCrawlerGameTests {
    private FrogCrawlerGameTests() {}

    @GameTest(template = "empty5", batch = "frog_mite")
    public static void aTearFrogEatsAnEndermiteAndLeavesExperienceAndAtMostAPearl(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        TearFrog frog = h.spawn(ModTearPond.TEAR_FROG.get(), new BlockPos(1, 1, 1));
        Endermite mite = h.spawn(EntityType.ENDERMITE, new BlockPos(3, 1, 3));
        mite.setNoAi(true);
        Frog plain = h.spawn(EntityType.FROG, new BlockPos(1, 1, 3));
        h.assertTrue(TearFrog.eatsExtra(frog, mite), "a Tear Frog won't eat an Endermite");
        h.assertFalse(TearFrog.eatsExtra(plain, mite) || Frog.canEat(mite), "a vanilla frog eats Endermites");
        frog.doHurtTarget(mite);
        h.assertFalse(mite.isAlive(), "the tongue did not kill the Endermite");
        AABB box = new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8);
        int xp = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).stream().mapToInt(ExperienceOrb::getValue).sum();
        h.assertTrue(xp == EndOverhaulConfig.pondEndermiteXp(), "the Endermite left " + xp + " experience");
        h.runAfterDelay(2, () -> {
            // Ticket D: now and then a pearl (smallLife.tearFrogMitePearlChance), nothing else.
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream().allMatch(i -> i.getItem().is(net.minecraft.world.item.Items.ENDER_PEARL)),
                    "the Endermite left an item other than a pearl");
            h.getLevel().getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
            h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).forEach(o -> o.discard());
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "trunk_nest")
    public static void aPithTrunkCanHoldANestInAHollow(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = new BlockPos(2, 1, 2);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) h.setBlock(base.offset(dx, -1, dz), Blocks.END_STONE);
        BlockPos abs = h.absolutePos(base);
        int height = 12;
        try {
            for (BlockPos q : BlockPos.betweenClosed(abs.offset(-3, 0, -3), abs.offset(3, height + 2, 3)))
                if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            h.assertTrue(ChorusTreeFeature.grow(level, abs, RandomSource.create(5), height, false), "the tree did not grow");
            BlockPos spot = ChorusNestFeature.inTrunk(level, abs, RandomSource.create(7));
            h.assertTrue(spot != null, "no hollow for a nest in a 12-high trunk");
            h.assertTrue(level.getBlockState(spot).is(ModCrawlers.CHORUS_NEST.get()), "the hollow holds " + level.getBlockState(spot));
            h.assertTrue(level.getBlockState(spot.above()).is(ModChorusWood.CHORUS_PITH.get()) && level.getBlockState(spot.below()).is(ModChorusWood.CHORUS_PITH.get()),
                    "the nest is not set into the trunk");
            boolean open = false;
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) open |= level.isEmptyBlock(spot.relative(d));
            h.assertTrue(open, "the nest has no way out");
            h.assertTrue(level.getBlockEntity(spot) instanceof ChorusHiveBlockEntity nest && nest.occupants() >= EndOverhaulConfig.crawlerNestMin(),
                    "the trunk nest has no Crawlers");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(abs.offset(-3, 0, -3), abs.offset(3, height + 2, 3)))
                level.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tear_pool")
    public static void aStandalonePoolHoldsTearsInItsBowlAndFrogsFindIt(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos centre = h.absolutePos(new BlockPos(2, 1, 2));
        // A flat island top, 9 x 9 and 3 deep, under the template's floor; no barrier ceiling over it.
        for (BlockPos q : BlockPos.betweenClosed(centre.offset(-4, 0, -4), centre.offset(4, 12, 4)))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos q : BlockPos.betweenClosed(centre.offset(-4, -3, -4), centre.offset(4, -1, 4))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        try {
            h.assertTrue(TearPoolFeature.pool(level, centre, 2, 2, Heightmap.Types.WORLD_SURFACE), "no pool on a flat island top");
            BlockPos surface = centre.below();
            h.assertTrue(level.getFluidState(surface).isSource() && io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(level.getFluidState(surface)),
                    "the pool's middle is not void tears");
            h.assertTrue(level.getFluidState(surface.below()).isSource(), "the pool is not deeper in its middle");
            h.assertTrue(level.getBlockState(surface.offset(3, 0, 0)).is(Blocks.END_STONE), "the rim was dug away");
            h.assertTrue(TearPondSpawner.poolSurface(level, centre.above(3)) != null, "the frogs' spawner does not see the pool");
            h.assertFalse(TearPondSpawner.rim(level, surface, EndOverhaulConfig.pondRimReach()).isEmpty(), "the pool has no rim for frogs");
            h.assertTrue(TearPoolFeature.chance(io.github.rowena151.endoverhaul.lattice.EndZones.Zone.DEEP) == 0, "the deep Wastes get standalone pools too");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(centre.offset(-4, -3, -4), centre.offset(4, 0, 4)))
                level.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        h.succeed();
    }
}
