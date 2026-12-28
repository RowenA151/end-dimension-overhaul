package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Crawlers walk over an edge and down its face instead of dropping off it (2026-12-22). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CrawlerLedgeGameTests {
    private CrawlerLedgeGameTests() {}

    /** Sends one east off a block four high, steering it straight on. */
    private static <T extends Mob> T overTheEdge(GameTestHelper h, EntityType<T> type) {
        for (int x = 0; x <= 12; x++)
            for (int z = 3; z <= 9; z++)
                for (int y = 0; y <= 4; y++) if (y == 0 || x <= 5) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        T c = h.spawn(type, new BlockPos(3, 5, 6));
        c.setPersistenceRequired();
        c.goalSelector.removeAllGoals(g -> true);
        c.targetSelector.removeAllGoals(g -> true);
        Vec3 to = h.absoluteVec(new Vec3(11, 1, 6.5));
        h.onEachTick(() -> c.getMoveControl().setWantedPosition(to.x, c.getY(), to.z, 1.0));
        return c;
    }

    /** ... and checks it holds the face all the way down. */
    private static <T extends Mob> void overTheEdge(GameTestHelper h, EntityType<T> type, Predicate<T> holds) {
        T c = overTheEdge(h, type);
        double top = h.absoluteVec(new Vec3(0, 5, 0)).y;
        int[] held = {0};
        double[] last = {top};
        h.onEachTick(() -> {
            double fell = last[0] - c.getY();
            last[0] = c.getY();
            if (holds.test(c)) held[0]++;
            h.assertTrue(fell < 0.45, "it dropped " + fell + " blocks in a tick at " + c.position());
        });
        h.succeedWhen(() -> {
            h.assertTrue(c.onGround() && c.getY() < top - 3.9, "it is not down yet: " + c.position());
            h.assertTrue(held[0] >= 8, "it held the face for only " + held[0] + " ticks");
            h.assertTrue(c.getX() > h.absoluteVec(new Vec3(7.5, 0, 0)).x, "it has not walked on from the foot: " + c.position());
            h.assertTrue(c.getHealth() == c.getMaxHealth(), "it hurt itself");
        });
    }

    @GameTest(template = "empty27", batch = "crawler_ledge_seam", timeoutTicks = 200)
    public static void aSeamCrawlerRunsDownALedge(GameTestHelper h) {
        overTheEdge(h, ModCaves.SEAM_CRAWLER.get(), SeamCrawler::isClimbingDown);
    }

    @GameTest(template = "empty27", batch = "crawler_ledge_chime", timeoutTicks = 200)
    public static void aChimeCrawlerRunsDownALedge(GameTestHelper h) {
        overTheEdge(h, ModUnder.CHIME_CRAWLER.get(), SeamCrawler::isClimbingDown);
    }

    @GameTest(template = "empty27", batch = "crawler_ledge_chainbound", timeoutTicks = 200)
    public static void aChainboundCrawlerRunsDownALedge(GameTestHelper h) {
        overTheEdge(h, ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), SeamCrawler::isClimbingDown);
    }

    @GameTest(template = "empty27", batch = "crawler_ledge_chorus", timeoutTicks = 400)
    public static void aChorusCrawlerClimbsDownALedge(GameTestHelper h) {
        overTheEdge(h, ModCrawlers.CHORUS_CRAWLER.get(), ChorusCrawler::clinging);
    }

    /** A shove takes it off the face it is climbing down. */
    @GameTest(template = "empty27", batch = "crawler_ledge_shove", timeoutTicks = 200)
    public static void aShoveTearsACrawlerOffTheFace(GameTestHelper h) {
        boolean[] shoved = {false};
        SeamCrawler c = overTheEdge(h, ModCaves.SEAM_CRAWLER.get());
        h.onEachTick(() -> {
            if (shoved[0] || !c.isClimbingDown()) return;
            shoved[0] = true;
            c.setDeltaMovement(0.8, 0.3, 0);
        });
        h.succeedWhen(() -> {
            h.assertTrue(shoved[0] && !c.isClimbingDown(), "it still holds on");
            h.assertTrue(c.getX() > h.absoluteVec(new Vec3(8, 0, 0)).x, "the shove did not move it: " + c.position());
        });
    }

    /** Up a wall under a roof, with its prey behind that wall, it comes down and goes round. */
    @GameTest(template = "empty27", batch = "crawler_ledge_roof", timeoutTicks = 400)
    public static void aCrawlerUnderARoofComesDownAndGoesRound(GameTestHelper h) {
        for (int x = 0; x <= 14; x++)
            for (int z = 0; z <= 14; z++)
                for (int y = 0; y <= 8; y++) if (y == 0 || y == 8 || x == 7 && z >= 4 && z <= 10) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        var c = h.spawn(ModUnder.CHIME_CRAWLER.get(), new Vec3(6.3, 6, 7.5));
        c.setPersistenceRequired();
        c.addTag(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG); // no fear of the light
        var prey = h.spawnWithNoFreeWill(EntityType.COW, new Vec3(11.5, 1, 7.5));
        double roof = h.absoluteVec(new Vec3(0, 7, 0)).y;
        boolean[] up = {false};
        h.onEachTick(() -> {
            c.setTarget(prey);
            if (up[0]) return;
            c.holdWall(2, 0.2);
            if (c.getY() > roof) {
                up[0] = true;
                c.getNavigation().moveTo(prey, 1); // no path from up there: it heads straight for it
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(up[0], "it never was up under the roof: " + h.relativeVec(c.position()));
            h.assertTrue(c.distanceTo(prey) < 3, "it is still at " + h.relativeVec(c.position()) + " after " + c.tickCount + (c.isClimbing() ? ", up the wall" : ""));
        });
    }
}
