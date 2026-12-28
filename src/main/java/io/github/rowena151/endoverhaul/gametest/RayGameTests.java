package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chain.ChainShot;
import io.github.rowena151.endoverhaul.config.DragonAttackConfig;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.dungeon.DungeonHazards;
import io.github.rowena151.endoverhaul.dungeon.ThemeTable;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.fx.Glare;
import io.github.rowena151.endoverhaul.fx.Ray;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** An attack that is a beam, a chain or a wave is shown as one, from the tick it hits and no sooner, and as far as it reaches (Rowen, 2026-12-28). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class RayGameTests {
    private RayGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    private static Pig tank(GameTestHelper h, double x, double z) {
        Pig pig = h.spawn(EntityType.PIG, new Vec3(x, 1, z));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        return pig;
    }

    /** Sees it all, and nobody goes for them. */
    private static ServerPlayer watcher(GameTestHelper h, Vec3 at) {
        ServerPlayer p = TestPlayers.survivor(h, at);
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        return p;
    }

    private static List<Ray> rays(ServerPlayer p, Ray.Kind kind) {
        p.connection.resumeFlushing(); // sent this very tick
        return TestPlayers.sent(p, Ray.class).stream().filter(r -> r.kind() == kind).toList();
    }

    @GameTest(template = "empty27", batch = "rays", timeoutTicks = 300)
    public static void aShellwardsBeamIsSeenAsItBurns(GameTestHelper h) {
        floor(h);
        ServerPlayer p = watcher(h, new Vec3(13.5, 1, 22.5));
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new Vec3(8.5, 1, 8.5));
        w.setPersistenceRequired();
        Pig pig = tank(h, 15.5, 8.5);
        w.wake(pig);
        w.setGlareCooldown(0);
        h.onEachTick(() -> {
            var seen = rays(p, Ray.Kind.GLARE).stream().filter(r -> r.by() == w.getId()).toList();
            boolean hurt = pig.getHealth() < pig.getMaxHealth();
            h.assertTrue(hurt == !seen.isEmpty(), hurt ? "it burned with no beam to be seen" : "a beam, and the pig unhurt: " + seen);
            if (!hurt) return;
            Ray r = seen.getFirst();
            h.assertTrue(r.on() == pig.getId(), "the beam ends on " + r.on());
            h.assertTrue(r.from().distanceTo(w.raySource(1)) < 0.6, "it doesn't leave its Eye: " + r.from());
            h.assertTrue(pig.getBoundingBox().inflate(0.3).contains(r.to()), "it ends at " + r.to() + ", beside the pig");
            h.assertTrue(r.hold() == LookConfig.RAY_HOLD.i() && r.hold() >= 8, "it stands only " + r.hold() + " ticks");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "rays", timeoutTicks = 60)
    public static void coverAndWhoeverStandsBeforeYouTakeTheBeam(GameTestHelper h) {
        floor(h);
        ServerPlayer p = watcher(h, new Vec3(13.5, 1, 22.5));
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new Vec3(4.5, 1, 8.5));
        w.setNoAi(true);
        Pig aim = tank(h, 16.5, 8.5);
        for (int y = 1; y < 5; y++) for (int z = 6; z < 12; z++) h.setBlock(new BlockPos(10, y, z), Blocks.OBSIDIAN);
        h.runAfterDelay(5, () -> {
            h.assertTrue(Glare.fire(h.getLevel(), w, w.raySource(1), aim, 24, 4, 0.1F) == null && aim.getHealth() == 1000, "it burned through a wall");
            Ray r = rays(p, Ray.Kind.GLARE).stream().filter(q -> q.by() == w.getId()).toList().getLast();
            double x = h.relativeVec(r.to()).x;
            h.assertTrue(r.on() < 0 && Math.abs(x - 10) < 0.05, "it should be seen to strike the wall at 10: " + x + " on " + r.on());
            for (int y = 1; y < 5; y++) for (int z = 6; z < 12; z++) h.setBlock(new BlockPos(10, y, z), Blocks.AIR);
        });
        h.runAfterDelay(10, () -> {
            var before = h.spawn(io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), new Vec3(10.5, 1, 8.5));
            before.setNoAi(true);
        });
        h.runAfterDelay(15, () -> {
            var hit = Glare.fire(h.getLevel(), w, w.raySource(1), aim, 24, 4, 0.1F);
            h.assertTrue(hit != null && hit != aim && aim.getHealth() == 1000, "it burned " + hit);
            h.assertTrue(rays(p, Ray.Kind.GLARE).stream().filter(q -> q.by() == w.getId()).toList().getLast().on() == hit.getId(), "the beam ends on another than it burned");
            // its mark safe behind a wall, whoever stands before the wall still takes it
            for (int y = 1; y < 5; y++) for (int z = 6; z < 12; z++) h.setBlock(new BlockPos(13, y, z), Blocks.OBSIDIAN);
        });
        h.runAfterDelay(35, () -> {
            var hit = Glare.fire(h.getLevel(), w, w.raySource(1), aim, 24, 4, 0.1F);
            h.assertTrue(hit != null && hit != aim && aim.getHealth() == 1000, "with its mark in cover it went through whoever stood before it: " + hit);
            h.succeed();
        });
    }

    /** A pushing beam and a pulse are there from the tick they hit, as wide, as high and as fast as they catch. */
    @GameTest(template = "empty27", batch = "rays", timeoutTicks = 100)
    public static void anArenasBeamAndPulseAreSeen(GameTestHelper h) {
        floor(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 24.5));
        var hz = new DungeonHazards();
        var l = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(13, 1, 13));
        Vec3 mid = Vec3.atBottomCenterOf(c);
        DungeonHazards.fire(l, new DungeonHazards.Beam(mid.add(-8, 0, 3), mid.add(8, 0, 3), 0), List.of());
        Ray g = rays(p, Ray.Kind.GUST).getLast();
        h.assertTrue(g.wide() == (float) (2 * DungeonConfig.beamWidth()) && g.high() == (float) DungeonConfig.beamHeight() && g.from().distanceTo(mid.add(-8, 0, 3)) < 0.01, "the pushing beam is drawn as " + g);
        hz.lay(l, c, new ThemeTable.Hazards(0, 0, 1, 0, 0, "minecraft:purpur_block"), () -> c.above());
        hz.mark(l, DungeonHazards.Kind.PULSE, mid, 10);
        h.onEachTick(() -> {
            var s = hz.strikes().isEmpty() ? null : hz.strikes().getFirst();
            hz.tick(l, c, List.of(), List.of(), (x, z) -> new BlockPos(x, c.getY(), z), false);
            var seen = rays(p, Ray.Kind.WAVE);
            if (s == null) return;
            double front = s.front(l.getGameTime());
            h.assertTrue(seen.isEmpty() == front < 0, front < 0 ? "a wave before the slam" : "it runs unseen");
            if (seen.isEmpty()) return;
            Ray w = seen.getFirst();
            h.assertTrue(w.high() == (float) DungeonConfig.pulseHeight() && w.wide() == (float) DungeonConfig.pulseSpeed(), "the wave is drawn as " + w);
            h.assertTrue(Math.abs(w.turn() - front) < 1.0E-4, "it is drawn at " + w.turn() + " and hits at " + front);
            hz.clear();
            h.succeed();
        });
    }

    private static ClusterDragon dragon(GameTestHelper h, BlockPos origin, Vec3 at) {
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        d.moveTo(at.x, at.y, at.z, -90.0F, 0.0F);
        d.setNoAi(true);
        d.setFightOrigin(origin);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    @GameTest(template = "empty27", batch = "raydragon", timeoutTicks = 200)
    public static void spiralBreathIsSeenAsItsArms(GameTestHelper h) {
        floor(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 13.5));
        ClusterDragon d = dragon(h, h.absolutePos(new BlockPos(13, 1, 13)), h.absoluteVec(new Vec3(13.5, 16, 13.5)));
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.SPIRAL_BREATH, p), "no Spiral Breath");
        int[] since = {-1};
        h.onEachTick(() -> {
            d.attacks().tickForTests(h.getLevel());
            var arms = rays(p, Ray.Kind.ARM);
            if (arms.isEmpty()) {
                h.assertTrue(d.attacks().struckForTests().isEmpty(), "it burned unseen");
                return;
            }
            if (since[0]++ < 0) {
                h.assertTrue(arms.size() == DragonAttackConfig.SP_ARMS.i(), arms.size() + " arms");
                Ray a = arms.getFirst(), b = arms.getLast();
                h.assertTrue(a.hold() == DragonAttackConfig.SP_TICKS.i(), "an arm is seen " + a.hold() + " ticks");
                h.assertTrue(arms.size() != 2 || a.to().add(b.to()).scale(0.5).distanceTo(a.from()) < 0.05, "the arms don't lie across from each other");
            }
            if (since[0] < 10) return;
            d.attacks().abort(); // cut short: what is seen goes with it
            p.connection.resumeFlushing();
            h.assertTrue(TestPlayers.sent(p, Ray.Over.class).stream().anyMatch(o -> o.by() == d.getId()), "its arms outlast it");
            d.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "raydragon", timeoutTicks = 260)
    public static void lastBreathReachesYouOrBreaksOnYourCover(GameTestHelper h) {
        floor(h);
        BlockPos origin = h.absolutePos(new BlockPos(13, -30, 13));
        ClusterDragon d = dragon(h, origin, Vec3.atBottomCenterOf(origin).add(0, DragonAttackConfig.LB_HEIGHT.get(), 0));
        ServerPlayer open = TestPlayers.survivor(h, new Vec3(4.5, 1, 13.5)), hidden = TestPlayers.survivor(h, new Vec3(24.5, 1, 13.5));
        for (int x = 20; x <= 21; x++) for (int y = 1; y <= 13; y++) for (int z = 9; z <= 17; z++) h.setBlock(new BlockPos(x, y, z), Blocks.OBSIDIAN);
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.LAST_BREATH, open), "no Last Breath");
        h.onEachTick(() -> {
            d.attacks().tickForTests(h.getLevel());
            var seen = rays(open, Ray.Kind.BREATH).stream().filter(r -> r.by() == d.getId()).toList();
            var struck = d.attacks().struckForTests();
            h.assertTrue(struck.isEmpty() == seen.isEmpty(), "struck " + struck.size() + ", seen " + seen.size());
            if (seen.isEmpty()) return;
            h.assertTrue(seen.stream().anyMatch(r -> r.on() == open.getId()), "no torrent reaches the one it burns");
            h.assertTrue(seen.stream().noneMatch(r -> r.on() == hidden.getId()), "one goes through cover");
            // the second of the two blocks that stop it
            h.assertTrue(seen.stream().anyMatch(r -> r.on() < 0 && h.relativeVec(r.to()).x > 20 && h.relativeVec(r.to()).x < 22), "none breaks on the cover: " + seen);
            d.discard();
            h.succeed();
        });
    }

    /** A Chainbound Crawler's lash is its chain: out before it bites, on whom it caught, and gone home after. */
    @GameTest(template = "empty27", batch = "rays", timeoutTicks = 300)
    public static void aCrawlersLashIsItsChain(GameTestHelper h) {
        floor(h);
        ChainboundCrawler c = h.spawn(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), new Vec3(6.5, 1, 13.5));
        c.setPersistenceRequired();
        Pig pig = tank(h, 11.5, 13.5);
        c.setLashCooldown(0);
        c.setTarget(pig);
        boolean[] out = {false, false};
        AABB room = new AABB(h.absolutePos(new BlockPos(13, 1, 13))).inflate(14);
        h.onEachTick(() -> {
            var chains = h.getLevel().getEntitiesOfClass(ChainShot.class, room, s -> s.kind() == ChainShot.Kind.CRAWLER);
            boolean lashed = pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            if (!chains.isEmpty() && !lashed) out[0] = true;
            if (!lashed && !out[1]) return;
            h.assertTrue(out[0], "it was caught before the chain was seen");
            if (!out[1]) h.assertTrue(chains.size() == 1 && chains.getFirst().held() == pig && chains.getFirst().bearer() == c, "no chain holds it");
            out[1] = true;
            if (chains.isEmpty()) h.succeed(); // home again
        });
    }

    /** One step behind a pillar and the chain strikes that. */
    @GameTest(template = "empty27", batch = "rays", timeoutTicks = 60)
    public static void aWallStopsACrawlersChain(GameTestHelper h) {
        floor(h);
        ChainboundCrawler c = h.spawn(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), new Vec3(6.5, 1, 13.5));
        c.setNoAi(true);
        Pig pig = tank(h, 12.5, 13.5);
        for (int y = 1; y < 4; y++) for (int z = 11; z < 17; z++) h.setBlock(new BlockPos(9, y, z), Blocks.OBSIDIAN);
        ChainShot s = ChainShot.lash(h.getLevel(), c, pig, 3);
        h.assertTrue(s.blocked(), "the wall doesn't count");
        h.runAfterDelay(8, () -> {
            h.assertTrue(h.relativeVec(s.position()).x < 9.1, "it went through the wall, to " + h.relativeVec(s.position()));
            s.haul(null);
        });
        h.runAfterDelay(25, () -> {
            h.assertFalse(s.isAlive(), "it never came home");
            h.succeed();
        });
    }
}
