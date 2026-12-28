package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.sound.Tuned;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** How a pack of Chime Crawlers hunts: the ring, the turns, and how often it bites (CHIMEPACK lines in the log). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ChimePackGameTests {
    private ChimePackGameTests() {}

    private static final int MINUTE = 1200;

    /** A dark stone hall from (0, 0) to ({@code wide}, {@code deep}), with 4 of air. */
    private static void hall(GameTestHelper h, int wide, int deep) {
        for (int x = 0; x <= wide; x++)
            for (int z = 0; z <= deep; z++)
                for (int y = 0; y <= 5; y++)
                    if (y == 0 || y == 5 || x == 0 || x == wide || z == 0 || z == deep) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
    }

    /** Takes the hall down again: a later test may stand where it was, and build no further than its own walls. */
    private static void clear(GameTestHelper h, List<ChimeCrawler> pack) {
        pack.forEach(ChimeCrawler::discard);
        for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 25, 5, 25)) if (!h.getBlockState(p).isAir()) h.setBlock(p, Blocks.AIR);
    }

    /** Fails the test at once: what a step throws only makes it wait and look again, and anything but a failed assertion ends the server. */
    private static net.minecraft.gametest.framework.GameTestAssertException wrong(GameTestHelper h, String why) {
        h.runAfterDelay(1, () -> h.fail(why));
        return new net.minecraft.gametest.framework.GameTestAssertException(why);
    }

    private static Pig prey(GameTestHelper h, Vec3 at) {
        Pig pig = h.spawn(EntityType.PIG, BlockPos.containing(at));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        pig.moveTo(h.absoluteVec(at));
        return pig;
    }

    private static ChimeCrawler crawler(GameTestHelper h, double x, double z) {
        ChimeCrawler c = h.spawn(ModUnder.CHIME_CRAWLER.get(), new BlockPos((int) x, 1, (int) z));
        c.setPersistenceRequired();
        c.moveTo(h.absoluteVec(new Vec3(x, 1, z)));
        return c;
    }

    /** Two minutes of {@code pack} hunting one that is at {@code way} each tick: how often it is bitten and burst at. Before they kept a
     * ring it was bitten 44 times a minute by three or four, 45 by two, 38 in the tunnel and 8 on the move, with 15 bursts of 5 to 6 damage. */
    private static void bench(GameTestHelper h, String name, int wide, int deep, Vec3[] pack, IntFunction<Vec3> way, double least, double most) {
        hall(h, wide, deep);
        Pig[] prey = {null};
        List<ChimeCrawler> all = new ArrayList<>();
        float[] last = {1000}, burst = {0};
        int[] n = {0, 0};
        BlockPos dark = BlockPos.containing(way.apply(0));
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, dark, false), () -> {
            prey[0] = prey(h, way.apply(0));
            for (Vec3 at : pack) all.add(crawler(h, at.x, at.z));
        }, t -> {
            for (ChimeCrawler c : all) if (c.getTarget() == null) c.setTarget(prey[0]);
            prey[0].moveTo(h.absoluteVec(way.apply(t)));
            float lost = last[0] - prey[0].getHealth();
            if (lost > 0.01F) {
                if (Math.abs(lost - 4.2F) < 0.05F) n[0]++;
                else {
                    n[1]++;
                    burst[0] += lost;
                }
                prey[0].setHealth(1000);
            }
            last[0] = prey[0].getHealth();
            h.assertTrue(t >= 2 * MINUTE, "still counting");
            double bites = n[0] / 2.0;
            EndOverhaul.LOGGER.info("CHIMEPACK {} bites {} a minute, bursts {}, burst damage {} each", name, bites, n[1] / 2.0, n[1] == 0 ? 0 : burst[0] / n[1]);
            clear(h, all);
            if (bites < least || bites > most) throw wrong(h, name + ": " + bites + " bites a minute, not " + least + " to " + most);
        });
    }

    private static final Vec3 MIDDLE = new Vec3(12.5, 1, 12.5);
    private static final Vec3[] FOUR = {new Vec3(5, 1, 5), new Vec3(20, 1, 6), new Vec3(6, 1, 20), new Vec3(20, 1, 20)};
    private static final Vec3[] THREE = {FOUR[0], FOUR[1], FOUR[2]};

    @GameTest(template = "empty27", batch = "chimebench1", timeoutTicks = 3000)
    public static void chimeBenchFourRoundOneThatStands(GameTestHelper h) {
        bench(h, "four, standing prey", 25, 25, FOUR, t -> MIDDLE, 36, 56);
    }

    @GameTest(template = "empty27", batch = "chimebench2", timeoutTicks = 3000)
    public static void chimeBenchThreeRoundOneThatStands(GameTestHelper h) {
        bench(h, "three, standing prey", 25, 25, THREE, t -> MIDDLE, 34, 54);
    }

    @GameTest(template = "empty27", batch = "chimebench3", timeoutTicks = 3000)
    public static void chimeBenchFourAfterOneThatWalks(GameTestHelper h) {
        bench(h, "four, walking prey", 25, 25, FOUR, t -> new Vec3(12.5 + 6 * Math.cos(t * 0.02), 1, 12.5 + 6 * Math.sin(t * 0.02)), 3, 24);
    }

    @GameTest(template = "empty27", batch = "chimebench4", timeoutTicks = 3000)
    public static void chimeBenchFourInATunnel(GameTestHelper h) {
        bench(h, "four, tunnel", 25, 4, new Vec3[] {new Vec3(4, 1, 2), new Vec3(7, 1, 2), new Vec3(18, 1, 2), new Vec3(21, 1, 2)}, t -> new Vec3(12.5, 1, 2.5), 28, 56);
    }

    @GameTest(template = "empty27", batch = "chimebench5", timeoutTicks = 3000)
    public static void chimeBenchTwoRoundOneThatStands(GameTestHelper h) {
        bench(h, "two, standing prey", 25, 25, new Vec3[] {FOUR[0], FOUR[3]}, t -> MIDDLE, 36, 56);
    }

    private record Hunt(Pig prey, List<ChimeCrawler> pack) {}

    /** {@code pack} hunting one in the middle of the hall, {@code check} asked every tick until it no longer fails. */
    private static void hunt(GameTestHelper h, int wide, int deep, Vec3 at, Vec3[] pack, java.util.function.BiConsumer<Hunt, Integer> check) {
        hall(h, wide, deep);
        Hunt[] s = {null};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, BlockPos.containing(at), false), () -> {
            s[0] = new Hunt(prey(h, at), new ArrayList<>());
            for (Vec3 p : pack) {
                ChimeCrawler c = crawler(h, p.x, p.z);
                c.setTarget(s[0].prey);
                c.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
                c.setHealth(200);
                s[0].pack.add(c);
            }
        }, t -> {
            for (ChimeCrawler c : s[0].pack) if (c.getTarget() == null) c.setTarget(s[0].prey);
            check.accept(s[0], t);
            s[0].prey.discard();
            clear(h, s[0].pack);
        });
    }

    /** No more than two have their turn, the others keep off and go round, each comes in and goes out again, none stays where it is, and they are all round it, not on one side. */
    @GameTest(template = "empty27", batch = "chimering", timeoutTicks = 900)
    public static void aChimePackGoesRoundItsPreyAndTakesTurns(GameTestHelper h) {
        double[] round = new double[4], last = new double[4];
        int[] near = new int[4], out = new int[4], stood = new int[4], most = {0, 0}, bunched = {0};
        Vec3[] was = new Vec3[4];
        hunt(h, 25, 25, MIDDLE, FOUR, (s, t) -> {
            int turns = 0;
            for (int i = 0; i < 4; i++) {
                ChimeCrawler c = s.pack.get(i);
                c.setBurstCooldown(1000);
                Vec3 off = c.position().subtract(s.prey.position());
                double a = Math.atan2(off.z, off.x), d = off.horizontalDistance();
                if (t > 60) {
                    round[i] += Math.abs(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(a - last[i])));
                    if (d < 2.6) near[i]++;
                    if (d > 3.4) out[i]++;
                    stood[i] = c.position().distanceTo(was[i]) > 1 ? 0 : stood[i] + 1;
                    most[1] = Math.max(most[1], stood[i]);
                }
                if (was[i] == null || stood[i] == 0) was[i] = c.position();
                last[i] = a;
                if (c.hasTurn() && !io.github.rowena151.endoverhaul.combat.WindUp.of(c)) turns++;
            }
            if (t > 200) { // the widest gap between one and the next
                double[] at = java.util.Arrays.stream(last).sorted().toArray();
                double gap = at[0] + Math.PI * 2 - at[3];
                for (int i = 1; i < 4; i++) gap = Math.max(gap, at[i] - at[i - 1]);
                if (gap > Math.toRadians(200)) bunched[0]++;
            }
            if (t > 60) most[0] = Math.max(most[0], turns);
            h.assertTrue(t > 700, "still watching");
            String told = "round " + java.util.Arrays.toString(round) + " near " + java.util.Arrays.toString(near) + " out " + java.util.Arrays.toString(out) + " turns " + most[0] + " stood " + most[1] + " bunched " + bunched[0];
            EndOverhaul.LOGGER.info("CHIMEPACK ring: {}", told);
            for (int i = 0; i < 4; i++) if (round[i] < 360 || near[i] < 20 || out[i] < 150) throw wrong(h, "one of them doesn't take part: " + told);
            if (most[0] > io.github.rowena151.endoverhaul.config.CrawlerCombatConfig.biters()) throw wrong(h, "too many go in at once: " + told);
            // of 500 ticks: over 100 in 3 of 600 runs, by chance, and never over 160
            if (bunched[0] > 180) throw wrong(h, "they are all on one side of it: " + told);
            if (most[1] > 90) throw wrong(h, "one of them is stuck: " + told);
        });
    }

    /** One that dashes in and is caught by a light turns and runs for the dark, whoever's turn it is. */
    @GameTest(template = "empty27", batch = "chimelight", timeoutTicks = 900)
    public static void aChimePackLeavesOneThatLightsALamp(GameTestHelper h) {
        int[] lit = {0, 0};
        hunt(h, 25, 25, MIDDLE, FOUR, (s, t) -> {
            for (ChimeCrawler c : s.pack) c.setBurstCooldown(1000);
            if (lit[0] == 0 && t > 60 && s.pack.stream().anyMatch(c -> c.hasTurn() && c.distanceTo(s.prey) < 3)) {
                lit[0] = t;
                h.setBlock(new BlockPos(12, 3, 12), Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 15));
            }
            if (lit[0] > 0) for (ChimeCrawler c : s.pack) if (c.isBright(c.blockPosition())) lit[1]++;
            h.assertTrue(lit[0] > 0 && t > lit[0] + 200, "still watching");
            EndOverhaul.LOGGER.info("CHIMEPACK light: {} ticks in it", lit[1]);
            if (lit[1] > 45) throw wrong(h, "they stay in the light: " + lit[1]);
        });
    }

    /** Magma Blocks beside its prey: they go round, and one that slides onto them gets off (lava's light alone keeps them off). */
    @GameTest(template = "empty27", batch = "chimemagma", timeoutTicks = 900)
    public static void aChimePackKeepsOffMagma(GameTestHelper h) {
        int[] burnt = {0};
        hunt(h, 25, 25, MIDDLE, FOUR, (s, t) -> {
            if (h.getBlockState(new BlockPos(9, 0, 12)).is(Blocks.STONE)) for (int x = 8; x <= 10; x++) for (int z = 10; z <= 14; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.MAGMA_BLOCK);
            for (ChimeCrawler c : s.pack) {
                c.setBurstCooldown(1000);
                if (c.getBlockStateOn().is(Blocks.MAGMA_BLOCK)) burnt[0]++;
            }
            h.assertTrue(t > 500, "still watching");
            EndOverhaul.LOGGER.info("CHIMEPACK magma: {} ticks on it", burnt[0]);
            if (burnt[0] > 45) throw wrong(h, "they stay on the magma: " + burnt[0]);
        });
    }

    /** While one rings, no other bites, and they stand clear of it. */
    @GameTest(template = "empty27", batch = "chimebrace", timeoutTicks = 600)
    public static void aChimePackGivesTheOneThatRingsRoom(GameTestHelper h) {
        int[] hum = {0, 0};
        hunt(h, 25, 25, MIDDLE, FOUR, (s, t) -> {
            for (ChimeCrawler c : s.pack) c.setBurstCooldown(t < 120 || hum[0] > 0 ? 1000 : 0);
            for (ChimeCrawler c : s.pack) if (c.isHumming()) {
                hum[0]++;
                if (hum[0] == 26) for (ChimeCrawler o : s.pack) if (o != c && o.distanceTo(c) > 2.2) hum[1]++;
            }
            h.assertTrue(hum[0] >= 26, "none rang; " + hum[0]);
            if (hum[1] < 3) throw wrong(h, "only " + hum[1] + " of three stand clear of the one that rings");
        });
    }

    /** Its note broken by a blow, it staggers; the others run, some up the walls, nobody bites, and then they are back at it. */
    @GameTest(template = "empty27", batch = "chimescatter", timeoutTicks = 900)
    public static void aBrokenNoteScattersTheChimePackUpTheWallsAndBack(GameTestHelper h) {
        int[] at = {0, 0, 0};
        double[] high = {0, 0};
        float[] left = {0};
        hunt(h, 17, 17, new Vec3(8.5, 1, 8.5), new Vec3[] {new Vec3(4, 1, 4), new Vec3(13, 1, 5), new Vec3(5, 1, 13), new Vec3(13, 1, 13)}, (s, t) -> {
            if (at[0] == 0) {
                for (ChimeCrawler c : s.pack) c.setBurstCooldown(t < 80 ? 1000 : 0);
                for (ChimeCrawler c : s.pack) if (c.isHumming()) {
                    c.invulnerableTime = 0;
                    c.hurt(h.getLevel().damageSources().mobAttack(s.prey), 8);
                    if (!c.isStaggering() || !s.pack.stream().allMatch(ChimeCrawler::isScattering)) throw wrong(h, "the broken note scattered nobody");
                    at[0] = t;
                    left[0] = s.prey.getHealth();
                    break;
                }
                h.assertTrue(at[0] > 0, "none rang");
            }
            int since = t - at[0];
            double y = h.absoluteVec(MIDDLE).y;
            if (since < io.github.rowena151.endoverhaul.config.CrawlerCombatConfig.scatterTicks()) {
                if (s.prey.getHealth() < left[0]) throw wrong(h, "it was bitten " + since + " ticks after they scattered");
                for (ChimeCrawler c : s.pack) high[0] = Math.max(high[0], c.getY() - y);
                if (since == 45) for (ChimeCrawler c : s.pack) if (c.distanceTo(s.prey) > 4) at[1]++;
            }
            h.assertTrue(since > 160, "still away");
            EndOverhaul.LOGGER.info("CHIMEPACK scatter: {} of 4 well away, one {} blocks up a wall, prey at {} of {}", at[1], high[0], s.prey.getHealth(), left[0]);
            h.assertTrue(s.prey.getHealth() < left[0], "they never came back");
            for (ChimeCrawler c : s.pack) h.assertTrue(c.getY() - y < 1.1, "one still hangs on the wall");
            if (at[1] < 3 || high[0] < 1.2) throw wrong(h, at[1] + " well away, " + high[0] + " blocks up a wall");
        });
    }

    /** A player comes on them: all stop, then their crystals go up one after another, and only then do they hunt. */
    @GameTest(template = "empty27", batch = "chimenotice", timeoutTicks = 400)
    public static void aChimePackStopsAndTurnsToAPlayerBeforeItHunts(GameTestHelper h) {
        hall(h, 25, 25);
        List<ChimeCrawler> all = new ArrayList<>();
        int[] froze = {0};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, BlockPos.containing(MIDDLE), false), () -> {
            for (Vec3 p : new Vec3[] {new Vec3(6, 1, 9), new Vec3(10, 1, 6), new Vec3(15, 1, 6)}) all.add(crawler(h, p.x, p.z));
            all.forEach(c -> c.setYRot(180));
            var p = TestPlayers.survivor(h, new Vec3(12.5, 1, 14));
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p.setHealth(1000);
        }, t -> {
            if (all.stream().allMatch(ChimeCrawler::isNoticing)) {
                froze[0]++;
                if (all.stream().anyMatch(c -> c.getTarget() != null)) throw wrong(h, "one hunts already");
            }
            h.assertTrue(froze[0] > 30, "they never stopped for the player: " + froze[0]);
            h.assertTrue(all.stream().noneMatch(ChimeCrawler::isNoticing), "still at it");
            h.assertTrue(all.stream().anyMatch(c -> c.getTarget() != null), "none hunts afterwards");
            clear(h, all);
        });
    }

    /** Struck again and again, the pack rings once, answers in a chord and is still then; all of it turns on whoever struck. */
    @GameTest(template = "empty5", batch = "chimeChord")
    public static void aStruckChimePackRingsOneChordAndNoMore(GameTestHelper h) {
        List<ChimeCrawler> pack = new ArrayList<>();
        for (double[] at : new double[][] {{1.5, 1.5}, {3.5, 1.5}, {1.5, 3.5}, {3.5, 3.5}, {2.5, 2.5}}) pack.add(crawler(h, at[0], at[1]));
        Pig pig = prey(h, new Vec3(2.5, 1, 0.5));
        pack.forEach(c -> c.setNoAi(true));
        List<Float> rung = new ArrayList<>();
        Vec3 middle = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        java.util.function.Consumer<PlayLevelSoundEvent.AtPosition> ear = e -> {
            if (e.getSound() != null && e.getSound().value() == ModSounds.CHIME_CRAWLER_CHIME.get() && e.getPosition().distanceTo(middle) < 6) rung.add(e.getNewPitch());
        };
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, ear);
        for (int t = 1; t <= 31; t += 10) h.runAfterDelay(t, () -> {
            pack.get(0).invulnerableTime = 0;
            pack.get(0).hurt(h.getLevel().damageSources().mobAttack(pig), 1);
        });
        h.runAfterDelay(45, () -> {
            NeoForge.EVENT_BUS.unregister(ear);
            long after = pack.stream().filter(c -> c.getTarget() == pig).count();
            pack.forEach(ChimeCrawler::discard);
            pig.discard();
            h.assertTrue(rung.equals(List.of(1F, Tuned.step(-2), Tuned.step(2), Tuned.step(3))), "it rang at " + rung);
            h.assertTrue(after >= 4, "only " + after + " turned on it");
            h.succeed();
        });
    }
}
