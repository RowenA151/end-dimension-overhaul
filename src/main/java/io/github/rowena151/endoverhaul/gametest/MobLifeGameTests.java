package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.under.MothLead;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/: creatures hear, bolt together, hold still under a dragon, sleep and wake, greet, hunt, and come to a light. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MobLifeGameTests {
    /** A walled floor {@code r} blocks out from the middle of the template, open above. */
    static void pen(GameTestHelper h, int r) {
        // The pen can reach into a chunk next to the template's, where nothing would tick.
        force(h, true);
        for (int x = 2 - r - 1; x <= 2 + r + 1; x++) for (int z = 2 - r - 1; z <= 2 + r + 1; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
            boolean wall = x == 2 - r - 1 || x == 2 + r + 1 || z == 2 - r - 1 || z == 2 + r + 1;
            for (int y = 1; y < 12; y++) h.setBlock(new BlockPos(x, y, z), wall && y < 4 ? Blocks.GLASS : Blocks.AIR);
        }
    }

    /** Over a {@link #pen} of the same {@code r}, for one that flies. */
    static void roof(GameTestHelper h, int r, net.minecraft.world.level.block.Block b) {
        for (int x = 1 - r; x <= 3 + r; x++) for (int z = 1 - r; z <= 3 + r; z++) h.setBlock(new BlockPos(x, 4, z), b);
    }

    /** Sends off the mock players that tests of earlier batches left standing about: creatures see them, hunt them and beg from them. */
    static void dismiss(GameTestHelper h) {
        var list = h.getLevel().getServer().getPlayerList();
        List.copyOf(h.getLevel().players()).forEach(list::remove);
    }

    private static void force(GameTestHelper h, boolean on) {
        var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(new BlockPos(2, 0, 2)));
        if (on) {
            dismiss(h);
            TestChunks.force(h, c.x - 1, c.z - 1, c.x + 1, c.z + 1);
        } else for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) h.getLevel().setChunkForced(c.x + cx, c.z + cz, false);
    }

    private static <T extends PathfinderMob> T put(GameTestHelper h, EntityType<T> type, double x, double z) {
        T m = wild(h, type, x, z);
        m.setPersistenceRequired();
        return m;
    }

    private static <T extends PathfinderMob> T wild(GameTestHelper h, EntityType<T> type, double x, double z) {
        T m = type.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        m.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    static boolean doing(PathfinderMob m, String goal) {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && name(g.getGoal()).endsWith(goal));
    }

    private static String name(Goal g) {
        return g.getClass().getName();
    }

    static void clear(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(PathfinderMob.class, new AABB(h.absolutePos(new BlockPos(2, 2, 2))).inflate(12)).forEach(PathfinderMob::discard);
        force(h, false);
    }

    @GameTest(template = "empty5", batch = "moblife_hear", timeoutTicks = 100)
    public static void aSoundTurnsHeads(GameTestHelper h) {
        pen(h, 4);
        var s = put(h, ModPrey.SCUTTER.get(), 1.5, 1.5);
        Vec3 at = h.absoluteVec(new Vec3(5.5, 1.5, 5.5));
        h.runAfterDelay(10, () -> h.assertTrue(Minds.hear(h.getLevel(), at, 12) >= 1, "nothing heard it"));
        boolean[] turned = {false};
        h.onEachTick(() -> {
            if (s.getPose() != Mind.ALERT || !doing(s, "Listen")) return;
            Vec3 to = at.subtract(s.getEyePosition()).multiply(1, 0, 1).normalize();
            if (s.getViewVector(1).multiply(1, 0, 1).normalize().dot(to) > 0.9) turned[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(turned[0], "it never looked toward the sound");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_alarm", timeoutTicks = 100)
    public static void oneHurtScutterSendsItsHerdRunning(GameTestHelper h) {
        pen(h, 6);
        List<PathfinderMob> herd = new ArrayList<>();
        for (int i = 0; i < 4; i++) herd.add(put(h, ModPrey.SCUTTER.get(), 1.5 + i, 2.5));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 by = h.absoluteVec(new Vec3(1, 1, -1));
        p.moveTo(by.x, by.y, by.z);
        h.runAfterDelay(5, () -> herd.get(0).hurt(h.getLevel().damageSources().playerAttack(p), 1));
        boolean[] ran = new boolean[4];
        h.onEachTick(() -> {
            for (int i = 1; i < 4; i++) ran[i] |= doing(herd.get(i), "Bolt");
        });
        h.succeedWhen(() -> {
            h.assertTrue(ran[1] && ran[2] && ran[3], "part of the herd stood and watched");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_dread", timeoutTicks = 240)
    public static void aDragonOverheadCurlsAScutterUp(GameTestHelper h) {
        pen(h, 4);
        for (int x = -2; x < 7; x++) for (int z = -2; z < 7; z++) for (int y = 12; y < 26; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 2.5);
        var d = EntityType.ENDER_DRAGON.create(h.getLevel());
        Vec3 up = h.absoluteVec(new Vec3(2.5, 14, 2.5));
        d.moveTo(up.x, up.y, up.z);
        d.setNoAi(true);
        h.getLevel().addFreshEntity(d);
        long[] since = {-1};
        h.onEachTick(() -> {
            if (since[0] < 0 && s.curled()) since[0] = h.getTick();
        });
        h.succeedWhen(() -> {
            h.assertTrue(since[0] >= 0, "it took no notice of the dragon");
            h.assertTrue(h.getTick() >= since[0] + 60, "waiting");
            if (!s.curled()) h.fail("it unrolled with the dragon still over it");
            d.discard();
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_doze", timeoutTicks = 200)
    public static void aScutterInPeaceSleepsAndASoundWakesIt(GameTestHelper h) {
        pen(h, 3);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 2.5);
        Mind m = Minds.of(s);
        h.assertTrue(m != null, "it has no mind");
        boolean[] called = {false}, woke = {false};
        h.onEachTick(() -> {
            if (!s.isRemoved() && !called[0]) m.settle(); // not after the noise, or it lies straight down again
            woke[0] |= called[0] && s.getPose() != Mind.DOZING;
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(s.getPose() == Mind.DOZING, "left in peace it did not sleep: " + s.getPose());
            h.assertTrue(m.hear(s.position().add(3, 0, 0)), "it is deaf");
            called[0] = true;
        });
        h.runAfterDelay(125, () -> {
            h.assertTrue(woke[0], "it slept through the noise");
            clear(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "moblife_watch", timeoutTicks = 500)
    public static void oneSeamCrawlerKeepsWatchWhileTheRestSleep(GameTestHelper h) {
        pen(h, 4);
        for (int x = -3; x < 8; x++) for (int z = -3; z < 8; z++) for (int y = 1; y < 5; y++)
            if (y == 4 || x == -3 || x == 7 || z == -3 || z == 7) h.setBlock(new BlockPos(x, y, z), Blocks.BLACK_CONCRETE); // dark all round: it is light-shy
        var all = List.of(put(h, ModCaves.SEAM_CRAWLER.get(), 0.5, 0.5), put(h, ModCaves.SEAM_CRAWLER.get(), 4.5, 0.5), put(h, ModCaves.SEAM_CRAWLER.get(), 2.5, 4.5));
        int[] since = {-1}; // when two of them had lain down
        h.onEachTick(() -> {
            if (all.getFirst().isRemoved()) return;
            long asleep = all.stream().filter(c -> c.getPose() == Mind.DOZING).count();
            h.assertTrue(asleep < 3, "nobody keeps watch");
            if (since[0] < 0) {
                if (asleep == 2) since[0] = (int) h.getTick();
                else all.forEach(c -> { if (!Minds.of(c).dozing()) Minds.of(c).settle(); });
            } else if (h.getTick() == since[0] + 20) {
                var watch = all.stream().filter(c -> c.getPose() != Mind.DOZING).findFirst().orElseThrow();
                var sleeper = all.stream().filter(c -> c.getPose() == Mind.DOZING).findFirst().orElseThrow();
                var prey = wild(h, ModPrey.SCUTTER.get(), 2.5, 2.5);
                sleeper.setTarget(prey);
                h.assertTrue(sleeper.getTarget() == null, "it hunts in its sleep");
                watch.setTarget(null);
                watch.setTarget(prey);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(since[0] >= 0, "two of three never slept at once");
            h.assertTrue(h.getTick() > since[0] + 22 && all.stream().noneMatch(c -> c.getPose() == Mind.DOZING), "the watch did not wake them");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_nest", timeoutTicks = 600) // it may be up a wall when its nest is set down
    public static void aChimeCrawlerSleepsAtItsNest(GameTestHelper h) {
        pen(h, 6);
        for (int x = -5; x < 10; x++) for (int z = -5; z < 10; z++) for (int y = 1; y < 5; y++)
            if (y == 4 || x == -5 || x == 9 || z == -5 || z == 9) h.setBlock(new BlockPos(x, y, z), Blocks.BLACK_CONCRETE); // dark all round: it is light-shy
        var c = put(h, io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), -2.5, -2.5);
        h.onEachTick(() -> { if (!c.isRemoved() && Minds.of(c) instanceof Mind m && !m.dozing()) m.settle(); });
        h.runAfterDelay(40, () -> {
            h.assertTrue(c.getPose() != Mind.DOZING, "it sleeps with no nest near");
            h.setBlock(new BlockPos(6, 1, 6), io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_NEST.get());
        });
        h.succeedWhen(() -> {
            h.assertTrue(c.getPose() == Mind.DOZING, "it does not sleep: " + Minds.of(c).about() + " at " + h.relativeVec(c.position()) + ", " + c.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList());
            Vec3 n = h.absoluteVec(new Vec3(6.5, 1, 6.5));
            h.assertTrue(Math.hypot(c.getX() - n.x, c.getZ() - n.z) < 3.5, "not at its nest");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_stalk", timeoutTicks = 400)
    public static void aFedSeamCrawlerLeavesTheRestAlone(GameTestHelper h) {
        pen(h, 4);
        for (int x = -3; x < 8; x++) for (int z = -3; z < 8; z++) h.setBlock(new BlockPos(x, 4, z), Blocks.BLACK_CONCRETE); // dark: it is light-shy
        var c = put(h, ModCaves.SEAM_CRAWLER.get(), 0.5, 0.5);
        var s = wild(h, ModPrey.SCUTTER.get(), 4.5, 4.5);
        boolean[] hunted = {false};
        h.onEachTick(() -> {
            if (c.getTarget() != s || hunted[0]) return;
            hunted[0] = true;
            s.hurt(h.getLevel().damageSources().mobAttack(c), 1000);
            wild(h, ModPrey.SCUTTER.get(), 4.5, 0.5);
            h.runAfterDelay(120, () -> {
                h.assertTrue(c.getTarget() == null, "it went straight for the next one");
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5", batch = "moblife_kept", timeoutTicks = 100)
    public static void aYoungSleeperStaysPutAndKeptPreyIsLeftAlone(GameTestHelper h) {
        pen(h, 6);
        var mother = put(h, ModPrey.SCUTTER.get(), -2.5, 2.5);
        var calf = put(h, ModPrey.SCUTTER.get(), 6.5, 2.5);
        mother.setNoAi(true);
        calf.setBaby(true);
        Vec3[] at = {null};
        h.onEachTick(() -> {
            if (!calf.isRemoved() && calf.getPose() != Mind.DOZING && at[0] == null) Minds.of(calf).settle();
            if (at[0] == null && calf.getPose() == Mind.DOZING) at[0] = calf.position();
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(at[0] != null, "it never slept");
            h.assertTrue(calf.position().distanceTo(at[0]) < 0.5, "it walked " + calf.position().distanceTo(at[0]) + " in its sleep");
            h.assertTrue(!Minds.prey(calf), "a kept Scutter is prey");
            clear(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "moblife_moth", timeoutTicks = 800)
    public static void aMothComesToALightInTheHandAndLeavesWhenItGoesOut(GameTestHelper h) {
        pen(h, 5);
        roof(h, 5, Blocks.GLASS); // or it flutters out over the wall, out of sight of the light
        var moth = put(h, ModPrey.CHORUS_MOTH.get(), -1.5, -1.5);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.moveTo(at.x, at.y, at.z);
        h.runAfterDelay(30, () -> h.assertFalse(doing(moth, "MothLight"), "it came to an empty hand"));
        h.runAfterDelay(31, () -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN)));
        int[] came = {0};
        String[] stays = {null};
        h.onEachTick(() -> { // one that rests on the wall comes when it has rested
            if (came[0] == 0 && h.getTick() > 31 && doing(moth, "MothLight") && moth.distanceTo(p) < 3.5) {
                came[0] = (int) h.getTick();
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            if (came[0] > 0 && h.getTick() == came[0] + 5 && doing(moth, "MothLight"))
                stays[0] = "it still circles a dark hand: " + p.getMainHandItem() + p.getOffhandItem() + " " + moth.isRemoved() + " " + moth.tickCount + " " + moth.hurtTime + " " + moth.getHealth();
        });
        h.succeedWhen(() -> {
            h.assertTrue(came[0] > 0, "it never came to the lantern: " + moth.distanceTo(p) + " away, resting " + moth.resting() + ", at it " + doing(moth, "MothLight") + ", sees it " + moth.hasLineOfSight(p));
            h.assertTrue(h.getTick() > came[0] + 5, "waiting to see it leave");
            h.assertTrue(stays[0] == null, stays[0]);
            roof(h, 5, Blocks.AIR);
            clear(h);
        });
    }

    /** A few moths round a light fly ahead toward what they know; with it put away they stop. */
    @GameTest(template = "empty5", batch = "moblife_moth_lead", timeoutTicks = 400)
    public static void mothsLeadTheirLightBearer(GameTestHelper h) {
        pen(h, 6);
        roof(h, 6, Blocks.GLASS);
        List<io.github.rowena151.endoverhaul.prey.ChorusMoth> moths = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) moths.add(put(h, ModPrey.CHORUS_MOTH.get(), -1.5 + i, -1.5));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(-1.5, 1, 0.5)), there = h.absoluteVec(new Vec3(7.5, 2.5, 7.5));
        p.moveTo(at.x, at.y, at.z);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
        int[] step = {0};
        h.succeedWhen(() -> {
            if (step[0] == 0) {
                h.assertTrue(moths.stream().allMatch(m -> doing(m, "MothLight")), "they don't come to the torch");
                h.assertTrue(MothLead.leadsTo(p) == null, "they lead somewhere outside the End");
                MothLead.lead(p, List.of(there));
                step[0] = 1;
            }
            if (step[0] == 1) {
                Vec3 way = there.subtract(p.position()).normalize();
                for (var m : moths) h.assertTrue(m.position().subtract(p.position()).dot(way) > 2.5, "a moth is not ahead: " + m.position().subtract(p.position()));
                p.moveTo(there.x - 1, at.y, there.z - 1);
                step[0] = 2;
            }
            if (step[0] == 2) {
                for (var m : moths) h.assertTrue(m.position().distanceTo(there) < 2.5, "a moth is not at the place: " + m.position().distanceTo(there));
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                step[0] = 3;
            }
            if (step[0] == 3) {
                for (var m : moths) h.assertFalse(doing(m, "MothLight") || m.noPhysics, "it still leads a dark hand");
                h.assertTrue(MothLead.leadsTo(p) == null, "the lead outlives its moths");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
                step[0] = 4;
            }
            for (var m : moths) h.assertTrue(doing(m, "MothLight") && !m.noPhysics, "it doesn't come back to the light");
            roof(h, 6, Blocks.AIR);
            clear(h);
        });
    }

    /** The fruit it is fed draws a moth too. */
    @GameTest(template = "empty5", batch = "moblife_moth_food", timeoutTicks = 200)
    public static void aMothComesToTheFruitItIsFed(GameTestHelper h) {
        pen(h, 5);
        roof(h, 5, Blocks.GLASS);
        var moth = put(h, ModPrey.CHORUS_MOTH.get(), -1.5, -1.5);
        moth.setMeals(1);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.moveTo(at.x, at.y, at.z);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.STABILISED_CHORUS_FRUIT.get()));
        h.succeedWhen(() -> {
            h.assertTrue(doing(moth, "MothLight") && moth.distanceTo(p) < 3.5, "it does not come: " + moth.distanceTo(p) + " away");
            roof(h, 5, Blocks.AIR);
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_greet", timeoutTicks = 320)
    public static void twoOfAKindGreet(GameTestHelper h) {
        pen(h, 3);
        var a = put(h, ModPrey.SCUTTER.get(), 0.5, 0.5);
        var b = put(h, ModPrey.SCUTTER.get(), 4.5, 4.5);
        boolean[] asked = {false}, met = {false};
        h.onEachTick(() -> {
            // either may be in the air, listening, or already on its way to the other of its own accord
            if (h.getTick() >= 20 && !asked[0] && !a.isRemoved()) asked[0] = doing(a, "Greet") || Minds.of(a).meet(b);
            met[0] |= doing(a, "Greet") && doing(b, "Greet") && a.distanceTo(b) < 1.9;
        });
        h.runAfterDelay(260, () -> {
            h.assertTrue(asked[0], "they would not meet");
            h.assertTrue(met[0], "they never stood face to face");
            h.assertFalse(doing(a, "Greet") || doing(b, "Greet"), "they never parted");
            clear(h);
            h.succeed();
        });
    }

    /** A Brewer near one that bursts out as an Ingestor ducks, then looks up at it; when it has shrunk again they greet. */
    @GameTest(template = "empty5", batch = "moblife_brewers", timeoutTicks = 800)
    public static void aBrewerDucksFromAnIngestorAndGreetsItSmall(GameTestHelper h) {
        pen(h, 5);
        var b = put(h, ModBrewer.END_BREWER.get(), 5.5, 2.5);
        var i = put(h, ModBrewer.INGESTOR.get(), 1.5, 2.5);
        boolean[] ducked = {false}, asked = {false}, looked = {false}, met = {false};
        h.onEachTick(() -> {
            if (h.getTick() >= 20 && !ducked[0]) {
                Minds.duck(i);
                ducked[0] = doing(b, "Duck");
            }
            if (!looked[0] && ducked[0]) {
                Vec3 to = i.position().subtract(b.position()).multiply(1, 0, 1).normalize();
                looked[0] = b.getViewVector(1).multiply(1, 0, 1).normalize().dot(to) > 0.9;
            }
            if (looked[0] && !asked[0] && !doing(b, "Duck")) {
                i.shrink();
                asked[0] = true;
            }
            if (asked[0]) met[0] |= doing(b, "Greet");
        });
        h.succeedWhen(() -> {
            h.assertTrue(ducked[0], "it stood there");
            h.assertTrue(looked[0], "it never looked up at the Ingestor");
            h.assertTrue(met[0], "nobody came to greet the shrunken one");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_brewerhurt", timeoutTicks = 200)
    public static void aBrewerLooksRoundWhenAnotherIsHurt(GameTestHelper h) {
        pen(h, 5);
        var a = put(h, ModBrewer.END_BREWER.get(), 1.5, 1.5);
        var b = put(h, ModBrewer.END_BREWER.get(), 5.5, 5.5);
        h.runAfterDelay(20, () -> a.hurt(h.getLevel().damageSources().generic(), 1));
        boolean[] turned = {false};
        h.onEachTick(() -> turned[0] |= h.getTick() > 20 && doing(b, "Listen"));
        h.succeedWhen(() -> {
            h.assertTrue(turned[0], "it took no notice");
            clear(h);
        });
    }

    /** Also one that has just come to show it something. */
    @GameTest(template = "empty5", batch = "moblife_brewerhurt2", timeoutTicks = 500)
    public static void aBrewerLeavesOffItsVisitWhenTheOtherIsHurt(GameTestHelper h) {
        pen(h, 5);
        var a = put(h, ModBrewer.END_BREWER.get(), 1.5, 1.5);
        var b = put(h, ModBrewer.END_BREWER.get(), 5.5, 5.5);
        h.runAfterDelay(15, () -> h.assertTrue(Encounters.ask(b, "bowls", a), "it has no such meeting"));
        long[] hurt = {-1};
        boolean[] left = {false};
        h.onEachTick(() -> {
            if (hurt[0] < 0 && Encounters.at(b, "bowls")) {
                hurt[0] = h.getTick();
                a.hurt(h.getLevel().damageSources().generic(), 1);
            }
            left[0] |= hurt[0] >= 0 && h.getTick() <= hurt[0] + 5 && !Encounters.at(b, "bowls");
        });
        h.succeedWhen(() -> {
            h.assertTrue(hurt[0] >= 0, "it never came to visit");
            h.assertTrue(left[0], "it went on with its visit");
            clear(h);
        });
    }

    /** A moth nods off on its perch, and a noise sends it up. */
    @GameTest(template = "empty5", batch = "moblife_mothdoze", timeoutTicks = 2400)
    public static void aMothSleepsOnItsPerchAndANoiseSendsItUp(GameTestHelper h) {
        pen(h, 3);
        roof(h, 3, Blocks.GLASS); // or it flutters out over the wall and never finds its way back to a perch
        for (int x = 0; x <= 4; x += 2) for (int z = 0; z <= 4; z += 4) h.setBlock(new BlockPos(x, 1, z), Blocks.END_ROD);
        var m = put(h, ModPrey.CHORUS_MOTH.get(), 2.5, 2.5);
        h.runAfterDelay(5, () -> Minds.of(m).settle());
        long[] slept = {-1};
        boolean[] still = {true};
        h.onEachTick(() -> {
            if (slept[0] < 0 && m.sleeping()) slept[0] = h.getTick();
            if (slept[0] < 0) return;
            if (h.getTick() <= slept[0] + 40) still[0] &= m.sleeping() && m.resting();
            if (h.getTick() == slept[0] + 45) Minds.hear(h.getLevel(), h.absoluteVec(new Vec3(5, 1, 5)), 12);
        });
        h.succeedWhen(() -> {
            h.assertTrue(slept[0] >= 0, "it never slept: at " + h.relativeVec(m.position()) + ", resting " + m.resting() + ", disturbed " + Minds.of(m).disturbed() + ", perch " + m.perchInReach());
            h.assertTrue(h.getTick() > slept[0] + 46, "waiting");
            if (!still[0]) h.fail("it did not sleep on");
            h.assertTrue(!m.sleeping() && !m.resting(), "the noise did not wake it");
            roof(h, 3, Blocks.AIR);
            clear(h);
        });
    }
}
