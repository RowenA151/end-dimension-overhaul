package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.AmethystHush;
import io.github.rowena151.endoverhaul.under.CaveShapes;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import io.github.rowena151.endoverhaul.under.ChimeNestBlock;
import io.github.rowena151.endoverhaul.under.CrystalChoir;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Crystal Hollow (plan Dec 21): the amethyst hush, the Chime Crawler's pack and tending, the Chime Nest's breeding. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CrystalHollowGameTests {
    private CrystalHollowGameTests() {}

    private static ChimeCrawler crawler(GameTestHelper h, BlockPos at) {
        ChimeCrawler c = h.spawn(ModUnder.CHIME_CRAWLER.get(), at);
        c.setPersistenceRequired();
        return c;
    }

    @GameTest(template = "empty5")
    public static void ringingAmethystHushesCrawlersAndGoesDull(GameTestHelper h) {
        BlockPos block = new BlockPos(1, 1, 1);
        h.setBlock(block, Blocks.AMETHYST_BLOCK);
        ChimeCrawler c = crawler(h, new BlockPos(3, 1, 3));
        int n = AmethystHush.ring(h.getLevel(), h.absolutePos(block));
        h.assertTrue(n == 1, "hushed " + n);
        h.assertTrue(c.hushed() && c.isFrozen(), "the crawler is not frozen");
        h.assertTrue(AmethystHush.ring(h.getLevel(), h.absolutePos(block)) == -1, "a dull block rang again");
        h.assertTrue(AmethystHush.isDull(h.getLevel(), h.absolutePos(block)), "the block is not dull");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aHurtChimeCrawlerWakesThePack(GameTestHelper h) {
        ChimeCrawler a = crawler(h, new BlockPos(1, 1, 1)), b = crawler(h, new BlockPos(3, 1, 3));
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 3));
        a.hurt(h.getLevel().damageSources().mobAttack(zombie), 1.0F);
        h.assertTrue(b.getTarget() == zombie, "the pack did not turn on the attacker: " + b.getTarget());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aCrawlerOnAmethystGrowsABud(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), Blocks.AMETHYST_BLOCK);
        ChimeCrawler c = crawler(h, new BlockPos(2, 2, 2));
        c.moveTo(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        BlockPos bud = c.tend(h.getLevel());
        h.assertTrue(bud != null, "no bud grew");
        h.assertTrue(h.getLevel().getBlockState(bud).is(Blocks.SMALL_AMETHYST_BUD), "grew " + h.getLevel().getBlockState(bud));
        h.assertTrue(c.tend(h.getLevel()) == null, "tended the same block again at once");
        h.assertTrue(ChimeCrawler.grow(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2)), 0) != null, "grow found no face");
        h.succeed();
    }

    /** Three upright crystals and a small Choir Tree in the pen, as a hollow of their own. */
    private static CrystalChoir.Hollow choir(GameTestHelper h) {
        java.util.List<CaveShapes.Crystal> crystals = new java.util.ArrayList<>();
        int[][] at = {{0, 0}, {4, 0}, {0, 4}};
        for (int i = 0; i < 3; i++) {
            BlockPos foot = h.absolutePos(new BlockPos(at[i][0], 1, at[i][1]));
            crystals.add(new CaveShapes.Crystal(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0, 1, 0, 3.9, 0.5 + 0.01 * i, 0));
            for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(at[i][0], y, at[i][1]), Blocks.AMETHYST_BLOCK);
        }
        for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(4, y, 4), Blocks.AMETHYST_BLOCK);
        BlockPos trunk = h.absolutePos(new BlockPos(4, 1, 4));
        return CrystalChoir.open(h.getLevel(), new CrystalChoir.Hollow(crystals, trunk, 6.5, trunk.getY() - 1, trunk.getY() + 5));
    }

    @GameTest(template = "empty5", timeoutTicks = 200, batch = "choir")
    public static void ringingItsCrystalsMakesTheChoirTreeSing(GameTestHelper h) {
        var level = h.getLevel();
        var hollow = choir(h);
        BlockPos bud = new BlockPos(1, 2, 0);
        h.setBlock(bud, Blocks.SMALL_AMETHYST_BUD.defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, net.minecraft.core.Direction.EAST));
        ChimeCrawler c = crawler(h, new BlockPos(2, 1, 2));
        AmethystHush.ring(level, h.absolutePos(new BlockPos(0, 1, 0)));
        h.assertTrue(hollow.ringing(level.getGameTime()) == 1, "one crystal touched, ringing: " + hollow.ringing(level.getGameTime()));
        h.assertTrue(AmethystHush.ring(level, h.absolutePos(new BlockPos(0, 4, 0))) == -1, "the same crystal rang again from its other end");
        AmethystHush.ring(level, h.absolutePos(new BlockPos(4, 2, 0)));
        h.assertFalse(hollow.singing(), "two of three woke the tree");
        var arrow = h.spawn(EntityType.ARROW, new BlockPos(2, 2, 4)); // the third is shot
        arrow.setPos(h.absoluteVec(new Vec3(2.5, 2.5, 4.5)));
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(h.absoluteVec(new Vec3(0, 0, 0)).subtract(h.absoluteVec(new Vec3(1, 0, 0))));
        h.succeedWhen(() -> {
            h.assertTrue(CrystalChoir.quiet(level, h.absolutePos(bud)), "no song, and the nests are not asleep; ringing: " + hollow.ringing(level.getGameTime()));
            h.assertTrue(c.hushed(), "the crawler is not asleep");
            h.assertBlockPresent(Blocks.AMETHYST_CLUSTER, bud);
            c.invulnerableTime = 0;
            c.hurt(level.damageSources().generic(), 1);
            h.assertFalse(c.hushed(), "a blow did not wake it");
            h.assertTrue(hollow.ringing(level.getGameTime()) == 0, "crystals still count as ringing after the song");
            h.setBlock(new BlockPos(0, 3, 0), Blocks.AIR);
            h.assertTrue(CrystalChoir.voice(level, h.absolutePos(new BlockPos(0, 1, 0))) == null, "a stump still has a voice");
            CrystalChoir.close(level, hollow);
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aFedNestLaysAnEggAndHatchesInTheDark(GameTestHelper h) {
        CaveGameTests.cave(h);
        BlockPos nest = new BlockPos(2, 1, 2);
        h.setBlock(nest, ModUnder.CHIME_NEST.get());
        BlockPos abs = h.absolutePos(nest);
        ChimeNestBlock.feed(h.getLevel(), abs);
        h.assertTrue(h.getBlockState(nest).getValue(ChimeNestBlock.FED), "not fed");
        h.getBlockState(nest).tick(h.getLevel(), abs, RandomSource.create(1));
        h.assertTrue(h.getBlockState(nest).getValue(ChimeNestBlock.EGG), "no egg after the cooldown");
        h.succeedWhen(() -> {
            h.assertFalse(io.github.rowena151.endoverhaul.crawler.SeamCrawler.isBright(h.getLevel(), abs.above()), "still bright");
            var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
            boolean was = rule.get();
            rule.set(true, h.getLevel().getServer());
            try {
                h.getBlockState(nest).tick(h.getLevel(), abs, RandomSource.create(2));
            } finally {
                rule.set(was, h.getLevel().getServer());
            }
            h.assertFalse(h.getBlockState(nest).getValue(ChimeNestBlock.EGG), "the egg did not hatch");
            var out = h.getLevel().getEntitiesOfClass(ChimeCrawler.class, new net.minecraft.world.phys.AABB(abs).inflate(3));
            h.assertTrue(out.size() == 1 && out.get(0).isPersistenceRequired(), "no lasting crawler hatched: " + out);
        });
    }

    /** Where a hollow's own four live, its nests hatch no more by themselves, but a broken cache still brings them out. */
    @GameTest(template = "empty5", timeoutTicks = 200, batch = "chime_crowd")
    public static void aBrokenCacheHatchesBesideTheOnesAtHome(GameTestHelper h) {
        CaveGameTests.cave(h);
        BlockPos nest = new BlockPos(2, 1, 2), abs = h.absolutePos(nest);
        h.setBlock(nest, ModUnder.CHIME_NEST.get());
        for (int i = 0; i < io.github.rowena151.endoverhaul.config.UnderConfig.nestCap(); i++) {
            ChimeCrawler c = h.spawn(ModUnder.CHIME_CRAWLER.get(), new BlockPos(1, 2, 1));
            c.setNoAi(true);
            c.setPersistenceRequired();
        }
        h.succeedWhen(() -> {
            h.assertFalse(io.github.rowena151.endoverhaul.crawler.SeamCrawler.isBright(h.getLevel(), abs.above()), "still bright");
            var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
            boolean was = rule.get();
            rule.set(true, h.getLevel().getServer());
            try {
                h.assertTrue(ChimeNestBlock.hatch(h.getLevel(), abs, false) == null, "it hatched one over its cap");
                h.assertValueEqual(ChimeNestBlock.alarm(h.getLevel(), abs, 1), 1, "hatched by the alarm");
            } finally {
                rule.set(was, h.getLevel().getServer());
            }
            h.setBlock(nest, Blocks.AIR); // a later test beside this one would find a nest to sleep at
        });
    }
}
