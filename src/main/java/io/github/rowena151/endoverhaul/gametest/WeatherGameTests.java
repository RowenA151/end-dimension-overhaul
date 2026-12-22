package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.domain.StormBreak;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.weather.DomainWeather;
import io.github.rowena151.endoverhaul.weather.WeatherKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * T14, domain weather: the storm's lightning scorches End Stone and its blooms open wide; creatures read the weather;
 * an Ember Fall quickens growth; a Hush keeps the dragon asleep; a Dragon Storm wakes it to circle; a Mote Swarm's
 * motes follow; a caught mote set down is a light. The superflat test world has no domains, so each test forces its
 * weather inside its own box ({@link DomainWeather#testWeather}).
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WeatherGameTests {
    private WeatherGameTests() {}

    private static DomainWeather.TestZone zone(GameTestHelper h, WeatherKind k) {
        return DomainWeather.testWeather(h.getBounds().inflate(1, 64, 1), k);
    }

    private static void floor(GameTestHelper h, net.minecraft.world.level.block.Block b) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), b);
    }

    @GameTest(template = "empty5")
    public static void aStormStrikeScorchesOpenEndStone(GameTestHelper h) {
        floor(h, Blocks.END_STONE);
        h.setBlock(new BlockPos(3, 2, 2), Blocks.STONE); // End Stone with something on it stays as it is
        int before = DomainWeather.STATS.strikes;
        int n = DomainWeather.strike(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2)));
        h.assertTrue(n > 0, "the strike scorched nothing");
        h.assertTrue(DomainWeather.STATS.strikes == before + 1, "the strike was not counted");
        h.assertBlockPresent(ModGround.SCORCHED_END_STONE.get(), new BlockPos(2, 1, 2));
        h.assertBlockPresent(Blocks.END_STONE, new BlockPos(3, 1, 2));
        h.assertBlockPresent(Blocks.END_STONE, new BlockPos(0, 1, 0)); // beyond the radius
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aDragonStormOpensEveryBloomAndMovesTheCreatures(GameTestHelper h) {
        var level = h.getLevel();
        floor(h, ModBloom.BREATH_MOSS.get());
        BlockPos bloom = new BlockPos(2, 2, 2);
        h.setBlock(bloom, ModBloom.BREATHBLOOM.get().defaultBlockState().setValue(BreathbloomBlock.SPENT, true));
        // a Grazer ate it: shut for a day
        level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(h.absolutePos(bloom)));
        level.scheduleTick(h.absolutePos(bloom), ModBloom.BREATHBLOOM.get(), 24000);
        Wyrm wyrm = h.spawn(ModWyrms.WYRM.get(), new BlockPos(1, 3, 1));
        BreathGrazer grazer = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(3, 3, 3));
        wyrm.setNoAi(true);
        grazer.setNoAi(true);
        h.assertFalse(wyrm.stormy(level), "a Wyrm feels a storm in clear weather");
        h.assertTrue(grazer.cruiseMin() == EndOverhaulConfig.grazerCruiseMin(), "a Grazer cruises low in clear weather");
        var z = zone(h, WeatherKind.DRAGON_STORM);
        try {
            h.assertTrue(DomainWeather.kindAt(level, h.absolutePos(bloom)) == WeatherKind.DRAGON_STORM, "no storm in the test's box");
            h.assertTrue(DomainWeather.touch(level, h.absolutePos(bloom), WeatherKind.DRAGON_STORM), "the storm left the spent bloom shut");
            var s = level.getBlockState(h.absolutePos(bloom));
            h.assertTrue(s.getValue(BreathbloomBlock.OPEN) && !s.getValue(BreathbloomBlock.SPENT) && s.getValue(BreathbloomBlock.POWER) == 15,
                    "the bloom is not open wide: " + s);
            h.assertFalse(DomainWeather.touch(level, h.absolutePos(bloom), WeatherKind.DRAGON_STORM), "an open bloom opened again");
            h.assertTrue(wyrm.stormy(level), "the Wyrm does not feel the storm (it would not hide)");
            h.assertTrue(grazer.cruiseMax() == EndOverhaulConfig.stormGrazerCruiseMax() && grazer.cruiseMin() == EndOverhaulConfig.stormGrazerCruiseMin(),
                    "the Grazer does not dive in the storm");
            h.assertTrue(DomainWeather.kindAt(level, h.absolutePos(bloom).offset(500, 0, 0)) == WeatherKind.CLEAR, "the storm reaches past its domain");
        } finally {
            DomainWeather.clearTest(z);
            wyrm.discard();
            grazer.discard();
        }
        // The storm over, the bloom's usual re-check reads its place again (no domain here: it shuts), not a day later.
        h.runAfterDelay(EndOverhaulConfig.bloomRecheckTicks() + 5, () -> {
            h.assertFalse(level.getBlockState(h.absolutePos(bloom)).getValue(BreathbloomBlock.OPEN), "the storm's bloom stayed open after the storm");
            h.succeed();
        });
    }

    /** A domain's storm breaks from its dragon's death, gathers from a rise, and is whole for a dragon there since the start; clients are told which. */
    @GameTest(template = "empty")
    public static void aStormBreaksWithItsDragonAndGathersWithTheNext(GameTestHelper h) {
        var p = io.github.rowena151.endoverhaul.config.DomainSkyConfig.params();
        long now = 1_000_000;
        var first = new DomainRegistry.Entry(DomainState.ACTIVE, 500, 500);
        var dead = new DomainRegistry.Entry(DomainState.SLAIN, 500, now - 100);
        var risen = new DomainRegistry.Entry(DomainState.ACTIVE, 500, now - 100);
        var settled = new DomainRegistry.Entry(DomainState.ACTIVE, 500, now - p.gatherTicks());
        h.assertTrue(Domains.stormPhase(null, now) == StormBreak.Phase.WHOLE && Domains.stormPhase(first, now) == StormBreak.Phase.WHOLE, "a first dragon's storm is not whole");
        h.assertTrue(Domains.stormPhase(dead, now) == StormBreak.Phase.BREAKING, "a dead dragon's storm does not break");
        h.assertTrue(Domains.stormPhase(risen, now) == StormBreak.Phase.GATHERING, "a risen dragon's storm does not gather");
        h.assertTrue(Domains.stormPhase(settled, now) == StormBreak.Phase.WHOLE, "a risen dragon's storm never closes");
        var sent = new DomainSync.InDomain(false, 160, 16, -4000, 3616, 1200, new DomainSync.Storm(StormBreak.Phase.BREAKING, now - 100), java.util.List.of());
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        DomainSync.InDomain.STREAM_CODEC.encode(buf, sent);
        h.assertTrue(DomainSync.InDomain.STREAM_CODEC.decode(buf).equals(sent) && buf.readableBytes() == 0, "the storm's state is lost on the way to the client");
        h.succeed();
    }

    /** A Mote Swarm brings each player only a few real motes: a caught one is not replaced. */
    @GameTest(template = "empty27", batch = "weather_swarm")
    public static void aMoteSwarmBringsOnlyAFewMotes(GameTestHelper h) {
        var level = h.getLevel();
        // Its own ground to bring motes over: Roost.ground takes no column whose top is within 5 of the world's floor,
        // which is all of the superflat test world, so without this the test only passed when its spots happened to
        // fall on a neighbouring test's blocks (and failed when the batch grid moved).
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 2, z), net.minecraft.world.level.block.Blocks.END_STONE);
        var p = h.makeMockServerPlayerInLevel();
        BlockPos at = h.absolutePos(new BlockPos(13, 3, 13));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        int want = EndOverhaulConfig.swarmMotesPerPlayer(), total = 0;
        long start = level.getGameTime() + 7;
        AABB box = p.getBoundingBox().inflate(EndOverhaulConfig.swarmMoteRange() + 4);
        try {
            for (int i = 0; i < 10; i++) total += DomainWeather.topUpMotes(level, p, start);
            h.assertTrue(total > 0 && total <= want, "the swarm brought " + total + " motes (want 1.." + want + ")");
            // all caught: none come back in the same swarm
            level.getEntitiesOfClass(VoidMote.class, box, VoidMote::swarm).forEach(VoidMote::discard);
            int more = 0;
            for (int i = 0; i < 10; i++) more += DomainWeather.topUpMotes(level, p, start);
            h.assertTrue(total + more <= want, "caught motes were replaced: " + (total + more) + " in one swarm");
        } finally {
            level.getEntitiesOfClass(VoidMote.class, box, VoidMote::swarm).forEach(VoidMote::discard);
            p.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEmberFallQuickensGrowthAndTheCrawlers(GameTestHelper h) {
        var level = h.getLevel();
        floor(h, Blocks.END_STONE);
        BlockPos flower = new BlockPos(2, 2, 2);
        h.setBlock(flower, Blocks.CHORUS_FLOWER);
        ChorusCrawler crawler = h.spawn(ModCrawlers.CHORUS_CRAWLER.get(), new BlockPos(0, 2, 0));
        crawler.setNoAi(true);
        h.assertTrue(crawler.workRate() == 1, "a crawler works fast in clear weather");
        var z = zone(h, WeatherKind.EMBER_FALL);
        try {
            h.assertTrue(crawler.workRate() == EndOverhaulConfig.emberCrawlerRate(), "the crawler works at " + crawler.workRate() + " in an Ember Fall");
            int grown = DomainWeather.STATS.grown;
            h.assertTrue(DomainWeather.touch(level, h.absolutePos(flower), WeatherKind.EMBER_FALL), "the Ember Fall did not tick the chorus flower");
            h.assertTrue(DomainWeather.STATS.grown > grown, "the growth was not counted");
            h.assertFalse(DomainWeather.touch(level, h.absolutePos(new BlockPos(0, 1, 0)), WeatherKind.EMBER_FALL), "the Ember Fall grew bare End Stone");
            h.assertFalse(DomainWeather.touch(level, h.absolutePos(flower), WeatherKind.HUSH), "a Hush grew the flower");
        } finally {
            DomainWeather.clearTest(z);
            crawler.discard();
        }
        h.succeed();
    }

    private static ClusterDragon restingDragon(GameTestHelper h) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), new BlockPos(2, 20, 2));
        d.setNoAi(true);
        d.setPersistenceRequired();
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)));
        d.restNow();
        return d;
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aHushKeepsTheDragonAsleep(GameTestHelper h) {
        ClusterDragon d = restingDragon(h);
        BlockPos origin = d.getFightOrigin();
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        p.moveTo(origin.getX() + 1.5, origin.getY(), origin.getZ() + 0.5); // on its perch: a trespass
        var z = zone(h, WeatherKind.HUSH);
        d.calmTurnDueNow();
        h.runAfterDelay(45, () -> {
            try {
                h.assertTrue(d.weather() == WeatherKind.HUSH, "the dragon does not know it is a Hush");
                h.assertTrue(d.isResting() && d.calm(), "the dragon got up in a Hush (a trespass or its sit's end): resting " + d.isResting() + ", calm " + d.calm() + ", "
                        + d.getPhaseManager().getCurrentPhase().getPhase() + ", health " + d.getHealth() + ", hunt " + d.huntTarget());
                var hit = h.getLevel().damageSources().playerAttack(p);
                for (int i = 1; i < EndOverhaulConfig.hushProvokeHits(); i++) {
                    d.hurt(d.head, hit, 1.0F);
                    h.assertTrue(d.calm() && d.isResting(), "hit " + i + " woke the dragon in a Hush");
                }
                d.hurt(d.head, hit, 1.0F);
                h.assertFalse(d.calm(), "the last hit did not provoke it");
            } finally {
                DomainWeather.clearTest(z);
                p.discard();
                d.discard();
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aDragonStormWakesTheDragonToCircle(GameTestHelper h) {
        ClusterDragon d = restingDragon(h);
        var z = zone(h, WeatherKind.DRAGON_STORM);
        h.runAfterDelay(45, () -> {
            try {
                h.assertFalse(d.isResting(), "the dragon slept through the storm");
                h.assertTrue(d.calm(), "the storm provoked it into a fight");
                h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.TAKEOFF, "it got up into "
                        + d.getPhaseManager().getCurrentPhase().getPhase() + ", not a takeoff");
                d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
                d.calmTurnDueNow();
            } catch (RuntimeException e) {
                DomainWeather.clearTest(z);
                d.discard();
                throw e;
            }
            h.runAfterDelay(45, () -> {
                try {
                    // still up: circling, or on a vanilla strafe past some neighbouring test's player
                    var phase = d.getPhaseManager().getCurrentPhase().getPhase();
                    h.assertTrue(phase == EnderDragonPhase.HOLDING_PATTERN || phase == EnderDragonPhase.STRAFE_PLAYER, "it came down to land in the storm (" + phase + ")");
                } finally {
                    DomainWeather.clearTest(z);
                    d.discard();
                }
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5")
    public static void aCaughtMoteSetDownIsALight(GameTestHelper h) {
        var level = h.getLevel();
        floor(h, Blocks.STONE);
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        ItemStack bottle = new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        BlockPos ground = h.absolutePos(new BlockPos(2, 1, 2));
        var side = new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.NORTH, ground, false));
        h.assertTrue(bottle.getItem().useOn(side) == InteractionResult.PASS, "the bottle was set on the side of a block");
        var top = new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false));
        h.assertTrue(bottle.getItem().useOn(top).consumesAction(), "the bottle was not set down");
        h.assertBlockPresent(ModWeather.MOTE_LIGHT.get(), new BlockPos(2, 2, 2));
        h.assertTrue(bottle.getCount() == 1, "setting it down did not use the bottle");
        int light = level.getBlockState(ground.above()).getLightEmission(level, ground.above());
        h.assertTrue(light == EndOverhaulConfig.moteLightLevel(), "the mote light gives light " + light);
        level.destroyBlock(ground.above(), true);
        h.runAfterDelay(2, () -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(3));
            boolean back = drops.stream().anyMatch(i -> i.getItem().is(ModMotes.BOTTLED_VOID_MOTE.get()));
            drops.forEach(ItemEntity::discard);
            p.discard();
            h.assertTrue(back, "breaking the light did not give the bottled mote back");
            h.succeed();
        });
    }

    /**
     * Its own batch: a swarm mote follows the nearest player, which must be this test's. (It once shared
     * "weather_swarm" with the test above, which clears every swarm mote within ~20 blocks of its player, this one's
     * included whenever that test started second, and counts this one's mote as its own.)
     */
    @GameTest(template = "empty5", timeoutTicks = 200, batch = "weather_swarm_follow")
    public static void aSwarmMoteFollowsAPlayerALittle(GameTestHelper h) {
        var level = h.getLevel();
        var p = h.makeMockServerPlayerInLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new BlockPos(2, 4, 2));
        m.setPersistenceRequired();
        BlockPos far = at.offset(10, 2, 0);
        m.setHome(far);
        m.setSwarm(true);
        h.runAfterDelay(60, () -> {
            try {
                double d0 = far.distSqr(at), d1 = m.home().distSqr(at);
                h.assertTrue(d1 < d0, "the swarm mote's home did not drift toward the player (" + m.home() + ")");
                h.assertTrue(m.swarm(), "it forgot it came with the swarm");
            } finally {
                m.discard();
                p.discard();
            }
            h.succeed();
        });
    }
}
