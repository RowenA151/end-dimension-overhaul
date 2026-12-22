package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModPrey;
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
    private static void pen(GameTestHelper h, int r) {
        // The pen can reach into a chunk next to the template's, where nothing would tick.
        force(h, true);
        for (int x = 2 - r - 1; x <= 2 + r + 1; x++) for (int z = 2 - r - 1; z <= 2 + r + 1; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
            boolean wall = x == 2 - r - 1 || x == 2 + r + 1 || z == 2 - r - 1 || z == 2 + r + 1;
            for (int y = 1; y < 12; y++) h.setBlock(new BlockPos(x, y, z), wall && y < 4 ? Blocks.GLASS : Blocks.AIR);
        }
    }

    private static void force(GameTestHelper h, boolean on) {
        var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(new BlockPos(2, 0, 2)));
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) h.getLevel().setChunkForced(c.x + cx, c.z + cz, on);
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

    private static boolean doing(PathfinderMob m, String goal) {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && name(g.getGoal()).endsWith(goal));
    }

    private static String name(Goal g) {
        return g.getClass().getName();
    }

    private static void clear(GameTestHelper h) {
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

    @GameTest(template = "empty5", batch = "moblife_moth", timeoutTicks = 200)
    public static void aMothComesToALightInTheHandAndLeavesWhenItGoesOut(GameTestHelper h) {
        pen(h, 5);
        var moth = put(h, ModPrey.CHORUS_MOTH.get(), -1.5, -1.5);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.moveTo(at.x, at.y, at.z);
        h.runAfterDelay(30, () -> h.assertFalse(doing(moth, "MothLight"), "it came to an empty hand"));
        h.runAfterDelay(31, () -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN)));
        boolean[] came = {false};
        h.onEachTick(() -> came[0] |= doing(moth, "MothLight") && moth.distanceTo(p) < 3.5);
        h.runAfterDelay(170, () -> {
            h.assertTrue(came[0], "it never came to the lantern: " + moth.distanceTo(p) + " away");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        h.runAfterDelay(175, () -> {
            h.assertFalse(doing(moth, "MothLight"), "it still circles a dark hand: " + p.getMainHandItem() + p.getOffhandItem() + " " + moth.isRemoved() + " " + moth.tickCount + " " + moth.hurtTime + " " + moth.getHealth());
            clear(h);
            h.succeed();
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
}
