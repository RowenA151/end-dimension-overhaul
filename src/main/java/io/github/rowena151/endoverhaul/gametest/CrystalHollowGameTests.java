package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.AmethystHush;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import io.github.rowena151.endoverhaul.under.ChimeNestBlock;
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
}
