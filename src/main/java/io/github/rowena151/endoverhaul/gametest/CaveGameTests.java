package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** End caves: the Seam Crawler is light-shy and drops string; Crawler Sacs hatch hatchlings in the dark, which frogs eat. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CaveGameTests {
    private CaveGameTests() {}

    /** A dark cave in the 5x5 template: stone floor (y 0), walls round the edge and a roof at y 3; inside is 3x3x2 of air. */
    static void cave(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean shell = y == 0 || y == 3 || x == 0 || x == 4 || z == 0 || z == 4;
                    h.setBlock(new BlockPos(x, y, z), shell ? Blocks.STONE : Blocks.AIR);
                }
    }

    private static AABB area(GameTestHelper h) {
        return new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8);
    }

    private static SeamCrawler crawler(GameTestHelper h, BlockPos at) {
        SeamCrawler c = h.spawn(ModCaves.SEAM_CRAWLER.get(), at); // spawn() makes it persistent
        c.setPersistenceRequired();
        return c;
    }

    private static final net.minecraft.gametest.framework.GameTestAssertException WAIT = new net.minecraft.gametest.framework.GameTestAssertException("waiting");

    /**
     * A test in steps: {@code setup} runs once the light engine has settled the cave (at tick {@link #SETUP} at the
     * soonest, and only when {@code settled} holds: the light engine runs on its own thread and, on a loaded machine,
     * lags the ticks, so a fixed wait sometimes read the cave's light before it was there; a failure in setup fails the
     * test), then {@code check} each tick after, with {@link #SETUP} plus the ticks since setup, throwing an assert until
     * it passes.
     */
    static void stepped(GameTestHelper h, java.util.function.BooleanSupplier settled, Runnable setup, java.util.function.IntConsumer check) {
        int[] tick = {0}, setupAt = {-1};
        String[] broken = {null};
        // The light engine applies queued block changes on its own thread, up to 1000 a run, publishing each run's
        // result as it goes; with a whole batch of caves built in one tick, one good reading can come from a run that
        // hasn't reached every block of this cave yet. Wait for the engine to have worked through everything queued
        // for the cave's chunks (a marker task queued behind the cave's blocks), then for the reading.
        var engine = h.getLevel().getChunkSource().getLightEngine();
        var bounds = h.getBounds();
        java.util.List<java.util.concurrent.CompletableFuture<?>> lightDone = new java.util.ArrayList<>();
        for (int cx = (int) Math.floor(bounds.minX) >> 4; cx <= (int) Math.floor(bounds.maxX) >> 4; cx++)
            for (int cz = (int) Math.floor(bounds.minZ) >> 4; cz <= (int) Math.floor(bounds.maxZ) >> 4; cz++)
                lightDone.add(engine.waitForPendingTasks(cx, cz));
        h.succeedWhen(() -> {
            if (broken[0] != null) throw new net.minecraft.gametest.framework.GameTestAssertException(broken[0]);
            int t = ++tick[0];
            if (setupAt[0] < 0) {
                // The test server doesn't pace its ticks: two hundred can go by in a tenth of a second, and light that is late by the
                // clock would leave the check no ticks at all. So the server itself waits for it, ten seconds at most.
                if (t == SETUP)
                    for (long end = System.nanoTime() + 10_000_000_000L; System.nanoTime() < end && !(lightDone.stream().allMatch(java.util.concurrent.CompletableFuture::isDone) && settled.getAsBoolean()); ) {
                        engine.tryScheduleUpdate();
                        java.util.concurrent.locks.LockSupport.parkNanos(200_000L);
                    }
                if (t < SETUP || !lightDone.stream().allMatch(java.util.concurrent.CompletableFuture::isDone) || !settled.getAsBoolean()) throw new net.minecraft.gametest.framework.GameTestAssertException("the light in the cave never settled");
                setupAt[0] = t;
                try {
                    setup.run();
                } catch (RuntimeException e) {
                    broken[0] = "setup: " + e.getMessage();
                }
                throw WAIT;
            }
            check.accept(SETUP + t - setupAt[0]);
        });
    }

    /** Whether the light engine has caught up with {@code pos} being bright ({@code bright}) or dark. */
    static boolean lit(GameTestHelper h, BlockPos pos, boolean bright) {
        return SeamCrawler.isBright(h.getLevel(), h.absolutePos(pos)) == bright;
    }

    static final int SETUP = 10;

    /** {@link CrawlerSacBlock#hatch} with doMobSpawning on for the call (the test server has it off). */
    static SeamCrawler hatch(GameTestHelper h, BlockPos absolute) {
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        try {
            return CrawlerSacBlock.hatch(h.getLevel(), absolute);
        } finally {
            rule.set(was, h.getLevel().getServer());
        }
    }

    /**
     * A hatchling (one block wide, so it has room to move in the 3x3 cave) chases an armor stand in the lit corner. Its
     * path must exist, end short of the stand and stay dark; then it must close in (get to the dark end of that path, as
     * near as its navigator counts a node reached) without ever standing in light. Vanilla's climber steers straight at the target's block once such a partial path runs out,
     * which walks it into the light.
     */
    @GameTest(template = "empty5", batch = "caves", timeoutTicks = 200)
    public static void aSeamCrawlerNeverStepsIntoBrightLightToReachItsTarget(GameTestHelper h) {
        cave(h);
        // Light 11 in one corner falls one a block: that corner and the two beside it are bright (11, 10), the rest 9 or less.
        BlockPos lit = new BlockPos(3, 1, 3), dark = new BlockPos(2, 1, 2), start = new BlockPos(1, 1, 1);
        h.setBlock(lit, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
        Object[] state = new Object[3]; // crawler, target, start position
        String[] stepped = {null}, pathed = {null};
        double[] moved = {0}, nearEnd = {Double.MAX_VALUE};
        BlockPos[] end = {null};
        stepped(h, () -> lit(h, lit, true) && lit(h, dark, false) && lit(h, start, false), () -> {
            var level = h.getLevel();
            h.assertTrue(SeamCrawler.isBright(level, h.absolutePos(lit)), "the lit end isn't bright: " + level.getMaxLocalRawBrightness(h.absolutePos(lit)));
            h.assertFalse(SeamCrawler.isBright(level, h.absolutePos(dark)), "the dark middle is bright: " + level.getMaxLocalRawBrightness(h.absolutePos(dark)));
            // an armor stand, not a mob: it neither pushes nor is pushed, so nothing but light keeps the crawler out of its corner
            var pig = h.spawn(EntityType.ARMOR_STAND, lit);
            pig.setInvulnerable(true);
            SeamCrawler c = crawler(h, start);
            c.setHatchling(true);
            h.assertTrue(c.getBbWidth() < 1, "the hatchling is " + c.getBbWidth() + " wide");
            h.assertFalse(c.isBright(c.blockPosition()), "the crawler starts in light");
            c.setTarget(pig);
            state[0] = c;
            state[1] = pig;
            state[2] = c.position();
        }, t -> {
            SeamCrawler c = (SeamCrawler) state[0];
            if (pathed[0] == null && c.onGround()) { // a ground navigator plans nothing until it has landed
                Path p = c.getNavigation().createPath((net.minecraft.world.entity.Entity) state[1], 0);
                pathed[0] = p == null ? "no path toward the pig at all" : p.canReach() ? "the path reaches the pig in the light" : "";
                if (p != null) {
                    end[0] = p.getEndNode() == null ? null : p.getEndNode().asBlockPos();
                    for (int i = 0; i < p.getNodeCount(); i++)
                        if (c.isBright(p.getNodePos(i))) stepped[0] = "its path to the pig steps into light at " + p.getNodePos(i);
                }
            }
            moved[0] = Math.max(moved[0], c.position().distanceTo((Vec3) state[2]));
            if (end[0] != null) nearEnd[0] = Math.min(nearEnd[0], Math.hypot(c.getX() - (end[0].getX() + 0.5), c.getZ() - (end[0].getZ() + 0.5)));
            if (stepped[0] == null && c.isBright(c.blockPosition())) stepped[0] = "the crawler stepped into light at " + c.blockPosition();
            if (t < SETUP + 100) throw WAIT;
            c.discard();
            ((net.minecraft.world.entity.Entity) state[1]).discard();
            h.assertTrue(stepped[0] == null, String.valueOf(stepped[0]));
            h.assertTrue(pathed[0] != null, "the crawler never landed to plan a path");
            h.assertTrue(pathed[0].isEmpty(), pathed[0]);
            h.assertTrue(end[0] != null, "its path to the pig has no end node");
            // the path must end nearer the pig than where the crawler started, or "reaching its end" proves no closing in
            BlockPos from = BlockPos.containing((Vec3) state[2]), to = h.absolutePos(lit);
            h.assertTrue(end[0].distSqr(to) < from.distSqr(to), "its path to the pig ends at " + end[0] + ", no nearer the pig than its start " + from);
            // The navigator counts a node reached within getMaxDistanceToWaypoint on each axis (about 0.46 for a
            // hatchling), so the walk can stop up to that far short of the node's centre on both axes; the old "moved a
            // whole block" bar failed on a crawler that had walked its whole path (moved 0.98).
            double reach = c.getNavigation().getMaxDistanceToWaypoint() * Math.sqrt(2) + 0.05;
            h.assertTrue(nearEnd[0] <= reach, "the crawler never closed in on the pig: it came within " + nearEnd[0]
                    + " of the dark end of its path at " + end[0] + " (needs " + reach + "; moved " + moved[0] + ")");
        });
    }

    @GameTest(template = "empty5", batch = "caves", timeoutTicks = 200)
    public static void aSeamCrawlerCaughtInLightRunsForTheDark(GameTestHelper h) {
        cave(h);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12));
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        h.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
        SeamCrawler[] c = {null};
        stepped(h, () -> lit(h, new BlockPos(3, 1, 3), true), () -> {
            c[0] = crawler(h, new BlockPos(3, 1, 3));
            c[0].setHatchling(true); // one block wide: a grown one has no room to pass the pillar in the 3x3 cave
            h.assertTrue(c[0].isBright(c[0].blockPosition()), "it doesn't start in light");
        }, t -> {
            h.assertFalse(c[0].isBright(c[0].blockPosition()), "still in light at " + c[0].blockPosition() + " (" + c[0].level().getMaxLocalRawBrightness(c[0].blockPosition()) + ")");
            c[0].discard();
        });
    }

    /**
     * A grown crawler is two blocks wide to a path. In a corridor that is dark only towards -x it must end up whole in the
     * dark and stay there, not stop with its middle on the bright side of the edge.
     */
    @GameTest(template = "empty5", batch = "caves_grown", timeoutTicks = 300)
    public static void aGrownSeamCrawlerGetsRightOutOfTheLightAndStaysOut(GameTestHelper h) {
        for (int x = -7; x <= 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean shell = y == 0 || y == 3 || x == -7 || x == 5 || z == 0 || z == 4;
                    h.setBlock(new BlockPos(x, y, z), shell ? Blocks.STONE : Blocks.AIR);
                }
        for (int z = 1; z < 4; z++) h.setBlock(new BlockPos(4, 1, z), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13));
        SeamCrawler[] c = {null};
        int[] dark = {0};
        stepped(h, () -> lit(h, new BlockPos(3, 1, 2), true) && lit(h, new BlockPos(-2, 1, 2), false), () -> {
            c[0] = crawler(h, new BlockPos(3, 1, 2));
            h.assertTrue(c[0].isBright(c[0].blockPosition()), "it doesn't start in light");
        }, t -> {
            dark[0] = c[0].isBright(c[0].blockPosition()) ? 0 : dark[0] + 1;
            h.assertTrue(dark[0] >= 60, "in light at " + h.relativePos(c[0].blockPosition()) + ", dark for " + dark[0] + " ticks");
            c[0].discard();
        });
    }

    @GameTest(template = "empty5", batch = "caves", timeoutTicks = 60)
    public static void seamCrawlersDropStringAndNothingElse(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        int strings = 0;
        for (int i = 0; i < 8; i++) {
            SeamCrawler c = crawler(h, new BlockPos(2, 1, 2));
            c.setNoAi(true);
            c.kill();
        }
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h));
        for (ItemEntity d : drops) {
            h.assertTrue(d.getItem().is(Items.STRING), "a Seam Crawler dropped " + d.getItem());
            h.assertTrue(d.getItem().getCount() <= 2, "a drop of " + d.getItem().getCount() + " string");
            strings += d.getItem().getCount();
            d.discard();
        }
        h.assertTrue(strings > 0, "eight Seam Crawlers dropped no string");
        h.succeed();
    }

    /**
     * The sac stands inside the cave against its west wall, so every face it could hatch from opens into the cave (in
     * the wall, its outer face opened onto the world outside the test, dark or not by the time of day). It hatches once
     * the light engine has the cave dark; once it has the new light on every open face, it won't.
     */
    @GameTest(template = "empty5", batch = "caves", timeoutTicks = 200)
    @SuppressWarnings("deprecation")
    public static void aCrawlerSacHatchesAHatchlingInTheDarkThatFrogsEat(GameTestHelper h) {
        cave(h);
        BlockPos sac = new BlockPos(1, 1, 2), light = new BlockPos(2, 1, 2);
        BlockPos[] faces = {new BlockPos(1, 1, 1), new BlockPos(1, 1, 3), light};
        h.setBlock(sac, ModCaves.CRAWLER_SAC.get());
        var player = h.makeMockServerPlayerInLevel();
        player.moveTo(h.absoluteVec(new Vec3(3.5, 1, 2.5)));
        stepped(h, () -> java.util.Arrays.stream(faces).allMatch(f -> lit(h, f, false)), () -> {
            SeamCrawler young = hatch(h, h.absolutePos(sac));
            h.assertTrue(young != null, "the sac didn't hatch in the dark with a player by it");
            h.assertTrue(young.isHatchling(), "it hatched a grown crawler");
            h.assertTrue(young.getAttributeValue(Attributes.SCALE) < 1, "the hatchling isn't small");
            h.assertTrue(young.getHealth() <= 10, "a frog's bite (10) wouldn't kill the hatchling: " + young.getHealth());
            h.assertTrue(Frog.canEat(young), "frogs don't eat hatchlings");
            SeamCrawler grown = crawler(h, new BlockPos(3, 1, 3));
            h.assertFalse(Frog.canEat(grown), "frogs eat grown Seam Crawlers");
            young.setHatchling(false);
            h.assertFalse(Frog.canEat(young), "frogs still eat a crawler that grew up");
            young.discard();
            grown.discard();
            // light stops it hatching
            h.setBlock(light, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15));
        }, t -> {
            for (BlockPos f : faces)
                if (!lit(h, f, true)) throw new net.minecraft.gametest.framework.GameTestAssertException("the new light never reached " + f); // the light engine catches up
            SeamCrawler bright = hatch(h, h.absolutePos(sac));
            if (bright != null) bright.discard();
            h.assertTrue(bright == null, "the sac hatched into bright light");
            h.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    private static void spawning(GameTestHelper h, Runnable r) {
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        try {
            r.run();
        } finally {
            rule.set(was, h.getLevel().getServer());
        }
    }

    private static int stringAt(GameTestHelper h, BlockPos pos) {
        int n = 0;
        for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(3)))
            if (e.getItem().is(net.minecraft.world.item.Items.STRING)) {
                n += e.getItem().getCount();
                e.discard();
            }
        return n;
    }

    private static void discardCrawlers(GameTestHelper h, BlockPos pos) {
        h.getLevel().getEntitiesOfClass(SeamCrawler.class, new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(4)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static int eggs(GameTestHelper h, BlockPos pos) {
        return h.getBlockState(pos).getValue(CrawlerSacBlock.EGGS);
    }

    /** Shears on a full sac in the dark: string, the sac stays with no eggs, and they hatch; not full, nothing; smoked, none hatch. */
    @GameTest(template = "empty5", batch = "caves", timeoutTicks = 200)
    @SuppressWarnings("deprecation")
    public static void shearingACrawlerSacGivesStringAndWakesItUnlessCalmed(GameTestHelper h) {
        cave(h);
        BlockPos sac = new BlockPos(1, 2, 2), face = new BlockPos(2, 2, 2);
        h.setBlock(sac, ModCaves.CRAWLER_SAC.get());
        var player = h.makeMockServerPlayerInLevel();
        player.moveTo(h.absoluteVec(new Vec3(3.5, 1, 2.5)));
        stepped(h, () -> lit(h, face, false), () -> {
            var block = ModCaves.CRAWLER_SAC.get();
            BlockPos abs = h.absolutePos(sac);
            spawning(h, () -> h.assertTrue(block.harvest(h.getLevel(), abs, player), "a full sac can't be shorn"));
            int woke = h.getLevel().getEntitiesOfClass(SeamCrawler.class, new net.minecraft.world.phys.AABB(abs).inflate(4)).size();
            discardCrawlers(h, sac);
            h.assertTrue(woke > 0, "nothing hatched at whoever shore it");
            h.assertTrue(eggs(h, sac) == 0, "eggs left: " + eggs(h, sac));
            int n = stringAt(h, sac);
            h.assertTrue(n >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerSacShearMin() && n <= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerSacShearMax(), "sheared " + n + " string");
            h.assertFalse(block.harvest(h.getLevel(), abs, player), "an empty sac was shorn again");
            h.assertTrue(hatch(h, abs) == null, "a sac with no eggs hatched");
            // smoke: a soul campfire below, unlit faces or not
            h.setBlock(sac, ModCaves.CRAWLER_SAC.get());
            h.setBlock(sac.below(), Blocks.SOUL_CAMPFIRE);
            spawning(h, () -> block.harvest(h.getLevel(), abs, player));
            woke = h.getLevel().getEntitiesOfClass(SeamCrawler.class, new net.minecraft.world.phys.AABB(abs).inflate(4)).size();
            discardCrawlers(h, sac);
            h.assertTrue(woke == 0, woke + " hatched out of a smoked sac");
            h.assertTrue(stringAt(h, sac) > 0, "no string from a smoked sac");
        }, t -> h.getLevel().getServer().getPlayerList().remove(player));
    }

    @GameTest(template = "empty5", batch = "caves")
    public static void fireDrivesBurningHatchlingsOutOfACrawlerSac(GameTestHelper h) {
        BlockPos sac = new BlockPos(2, 2, 2);
        h.setBlock(sac, ModCaves.CRAWLER_SAC.get().defaultBlockState().setValue(CrawlerSacBlock.EGGS, 2));
        spawning(h, () -> h.setBlock(sac.east(), Blocks.FIRE));
        var out = h.getLevel().getEntitiesOfClass(SeamCrawler.class, new net.minecraft.world.phys.AABB(h.absolutePos(sac)).inflate(3));
        boolean burning = out.stream().allMatch(c -> c.isHatchling() && c.getRemainingFireTicks() > 0);
        int n = out.size();
        discardCrawlers(h, sac);
        h.setBlock(sac.east(), Blocks.AIR);
        h.assertTrue(n == 2, n + " came out of 2 eggs");
        h.assertTrue(burning, "they are not burning");
        h.assertTrue(eggs(h, sac) == 0, "eggs left in the fire");
        h.succeed();
    }

    /** A burning arrow sets a sac alight on the side it struck; a plain one does nothing. */
    @GameTest(template = "empty5", batch = "caves")
    public static void aBurningArrowLightsACrawlerSac(GameTestHelper h) {
        BlockPos sac = new BlockPos(2, 2, 2), abs = h.absolutePos(sac);
        h.setBlock(sac, ModCaves.CRAWLER_SAC.get().defaultBlockState().setValue(CrawlerSacBlock.EGGS, 0));
        var arrow = net.minecraft.world.entity.EntityType.ARROW.create(h.getLevel());
        arrow.setPos(Vec3.atCenterOf(abs.west()));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.WEST, abs, false);
        h.getBlockState(sac).onProjectileHit(h.getLevel(), h.getBlockState(sac), hit, arrow);
        h.assertBlockPresent(Blocks.AIR, sac.west());
        arrow.igniteForSeconds(5);
        h.getBlockState(sac).onProjectileHit(h.getLevel(), h.getBlockState(sac), hit, arrow);
        h.assertBlockPresent(Blocks.FIRE, sac.west());
        h.setBlock(sac.west(), Blocks.AIR);
        h.succeed();
    }

    /**
     * Well above the test, in a sealed dark stone box (further from every test's player than the hatch range, so it
     * doesn't depend on what else runs): no player near, no hatch; a player beside the box, and the same sac hatches
     * (with doMobSpawning on only).
     */
    @GameTest(template = "empty5", batch = "caves", timeoutTicks = 200)
    @SuppressWarnings("deprecation")
    public static void aCrawlerSacDoesntHatchWithNoPlayerNear(GameTestHelper h) {
        var level = h.getLevel();
        int range = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerHatchRange();
        BlockPos box = h.absolutePos(new BlockPos(0, 3 * range, 0));
        for (int dx = 0; dx < 3; dx++)
            for (int dy = 0; dy < 3; dy++)
                for (int dz = 0; dz < 3; dz++)
                    level.setBlockAndUpdate(box.offset(dx, dy, dz), dx == 1 && dy == 1 && dz == 1 ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
        BlockPos sac = box.offset(0, 1, 1), inside = box.offset(1, 1, 1);
        level.setBlockAndUpdate(sac, ModCaves.CRAWLER_SAC.get().defaultBlockState());
        level.setBlockAndUpdate(sac.west(), Blocks.STONE.defaultBlockState()); // a sac lets light through
        String[] result = {null};
        h.succeedWhen(() -> {
            if (result[0] == null) {
                // wait for the sky light to leave the sealed box
                if (SeamCrawler.isBright(level, inside)) throw new net.minecraft.gametest.framework.GameTestAssertException("the sky box isn't dark: " + level.getMaxLocalRawBrightness(inside));
                result[0] = "";
                try {
                    h.assertFalse(level.hasNearbyAlivePlayer(sac.getX() + 0.5, sac.getY() + 0.5, sac.getZ() + 0.5, range), "a player is near the sky box");
                    h.assertTrue(hatch(h, sac) == null, "the sac hatched with no player near");
                    var player = h.makeMockServerPlayerInLevel();
                    player.moveTo(box.getX() - 2.5, box.getY() + 1, box.getZ() + 1.5);
                    h.assertTrue(level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                            || CrawlerSacBlock.hatch(level, sac) == null, "the sac hatched with doMobSpawning off");
                    SeamCrawler young = hatch(h, sac);
                    level.getServer().getPlayerList().remove(player);
                    if (young != null) young.discard();
                    h.assertTrue(young != null, "the same sac didn't hatch with a player beside it");
                } catch (net.minecraft.gametest.framework.GameTestAssertException e) {
                    result[0] = e.getMessage();
                } finally {
                    level.setBlockAndUpdate(sac.west(), Blocks.AIR.defaultBlockState());
                    for (int dx = 0; dx < 3; dx++)
                        for (int dy = 0; dy < 3; dy++)
                            for (int dz = 0; dz < 3; dz++) level.setBlockAndUpdate(box.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
            if (!result[0].isEmpty()) throw new net.minecraft.gametest.framework.GameTestAssertException(result[0]);
        });
    }
}
