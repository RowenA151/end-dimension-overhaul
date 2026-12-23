package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/ on the tears and in the air: Drifter pods, the frogs' chorus, Onlookers that hear, motes that scatter. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MobLifeWaterGameTests {
    /** What a pen or pool covers can reach past the template's own chunks, where nothing would tick. */
    private static void force(GameTestHelper h, boolean on) {
        ChunkPos c = new ChunkPos(h.absolutePos(new BlockPos(2, 0, 2)));
        if (on) {
            MobLifeGameTests.dismiss(h);
            TestChunks.force(h, c.x - 2, c.z - 2, c.x + 2, c.z + 3);
        } else for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 3; cz++) h.getLevel().setChunkForced(c.x + cx, c.z + cz, false);
    }

    /** A long pool of tears, 23 wide (they veer as they swim, and none leaps with a shore close by), its surface near relative y 2.9, open above. */
    private static void pool(GameTestHelper h) {
        force(h, true);
        for (int x = -10; x <= 14; x++) for (int z = -2; z <= 34; z++) {
            boolean wall = x == -10 || x == 14 || z == -2 || z == 34;
            h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
            for (int y = 1; y <= 14; y++)
                h.setBlock(new BlockPos(x, y, z), y > 3 ? Blocks.AIR.defaultBlockState() : wall ? Blocks.GLASS.defaultBlockState()
                        : y < 3 ? ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
    }

    static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z, float yaw) {
        T m = type.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        m.moveTo(at.x, at.y, at.z, yaw, 0);
        m.setPersistenceRequired();
        h.getLevel().addFreshEntity(m);
        return m;
    }

    /** Over the wall of the pool: it leapt off on its own, and a pool this small is soon behind it. */
    private static boolean outside(GameTestHelper h, VoidDrifter d) {
        Vec3 at = h.relativeVec(d.position());
        return at.x < -9.5 || at.x > 14.5 || at.z < -1.5 || at.z > 34.5;
    }

    /** Both where they began. */
    private static void back(GameTestHelper h, VoidDrifter a, double za, VoidDrifter b, double zb) {
        Vec3 to = h.absoluteVec(new Vec3(2, 1.8, za));
        a.moveTo(to.x, to.y, to.z, 0, 0);
        a.setDeltaMovement(Vec3.ZERO);
        to = h.absoluteVec(new Vec3(2, 1.8, zb));
        b.moveTo(to.x, to.y, to.z, 180, 0);
        b.setDeltaMovement(Vec3.ZERO);
    }

    static void clear(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Mob.class, new AABB(h.absolutePos(new BlockPos(2, 2, 16))).inflate(24)).forEach(Entity::discard);
        force(h, false);
    }

    @GameTest(template = "empty5", batch = "moblife_pod", timeoutTicks = 240)
    public static void aPodBreachesTogether(GameTestHelper h) {
        pool(h);
        VoidDrifter a = put(h, ModDrifters.VOID_DRIFTER.get(), 1, 1.8, 6, 0), b = put(h, ModDrifters.VOID_DRIFTER.get(), 4, 1.8, 2, 0);
        a.setLarge(false);
        b.setLarge(false);
        double[] top = {0, 0};
        boolean[] went = {false};
        StringBuilder path = new StringBuilder();
        h.onEachTick(() -> {
            if (went[0] && h.getTick() % 8 == 0) for (VoidDrifter d : new VoidDrifter[] {a, b}) {
                Vec3 p = h.relativeVec(d.position());
                path.append(String.format(" %s%.1f,%.1f,%.1f", d == a ? "a" : "b", p.x, p.y, p.z));
            }
            top[0] = Math.max(top[0], a.getY() - a.level().getMinBuildHeight());
            top[1] = Math.max(top[1], b.getY() - b.level().getMinBuildHeight());
        });
        h.runAfterDelay(25, () -> {
            a.setYRot(0);
            a.swimTo(0, 60);
            b.swimTo(0, 60);
        });
        // it bobs, and leaps only from under the surface: ask until the moment is right
        h.onEachTick(() -> {
            if (went[0] || h.getTick() < 25) return;
            went[0] = a.breach();
            if (went[0]) for (int i = 0; i < 8; i++) a.pod().follow(); // each has a chance to stay down; ask until it comes
        });
        double rest = h.absoluteVec(new Vec3(0, 1.8, 0)).y - h.getLevel().getMinBuildHeight();
        h.succeedWhen(() -> {
            h.assertTrue(went[0], "it did not leap");
            h.assertTrue(top[0] > rest + 1.5, "it only rose to " + (top[0] - rest));
            h.assertTrue(top[1] > rest + 1.5, "its pod did not follow it up: " + (top[1] - rest) + path + " yaw " + b.getYRot() + " " + b.driftYaw());
            h.assertTrue(!Double.isNaN(a.tearsSurface()) && !Double.isNaN(b.tearsSurface()), "one is off the tears:" + path);
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_podshore", timeoutTicks = 600)
    public static void aDrifterFacingTheShoreTurnsToLeapAfterItsPod(GameTestHelper h) {
        pool(h);
        VoidDrifter a = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 18, 180), b = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 26, 0);
        a.setLarge(false);
        b.setLarge(false);
        // Each lies in chunks of its own, and one whose chunk isn't up yet can't be seen by the other: no fixed tick will do, so ask until it is.
        boolean[] called = {false};
        h.onEachTick(() -> {
            if (called[0] || h.getTick() < 25 || b.pod().rising() || b.leaping()) return;
            b.setYRot(0);
            b.swimTo(0, 10);
            a.pod().follow();
            called[0] = b.pod().rising();
        });
        double rest = h.absoluteVec(new Vec3(0, 1.8, 0)).y;
        h.succeedWhen(() -> {
            h.assertTrue(called[0], "it does not mean to follow: ages " + a.tickCount + " " + b.tickCount + ", at " + h.relativeVec(a.position()) + " " + h.relativeVec(b.position())
                    + ", sees " + a.pod().near().size());
            h.assertTrue(b.getY() > rest + 1.5, "it never leapt: at " + h.relativeVec(b.position()) + " yaw " + b.getYRot());
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_podlead", timeoutTicks = 600)
    public static void aPodSwimsTheWayItsLeaderGoesAndMakesOffTogether(GameTestHelper h) {
        pool(h);
        VoidDrifter lead = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 14, 0), calf = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 6, 180);
        lead.setLarge(false);
        calf.setLarge(false);
        calf.setBaby(true);
        // Now and then one leaps by itself, and comes down too far off for the other ever to have seen it: then both start over.
        h.onEachTick(() -> {
            if (lead.isRemoved() || lead.distanceTo(calf) <= MobLifeConfig.podRange() || Double.isNaN(lead.tearsSurface()) || lead.getY() > lead.tearsSurface()) return;
            Vec3 l = h.absoluteVec(new Vec3(2, 1.8, 14)), c = h.absoluteVec(new Vec3(2, 1.8, 6));
            lead.moveTo(l.x, l.y, l.z, 0, 0);
            calf.moveTo(c.x, c.y, c.z, 180, 0);
        });
        // Each looks round once a second, and only once it ticks and floats, so there is no fixed tick by which the young one has seen the other.
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(calf.pod().leader() == lead && lead.pod().leader() == null, "the grown one does not lead: ages " + lead.tickCount + " " + calf.tickCount
                    + ", near " + calf.pod().near() + " and " + lead.pod().near() + ", at " + h.relativeVec(lead.position()) + " and " + h.relativeVec(calf.position()));
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(calf.driftYaw())) < 40, "the young one heads " + calf.driftYaw() + ", not after it");
            Vec3 off = lead.position().subtract(calf.position()); // what each saw may be a second old; making off goes by where they are
            h.assertTrue(off.horizontalDistance() < 16 && Math.abs(off.y) < 5, "too far apart to be one pod now: " + off);
        }).thenExecute(() -> {
            lead.hurt(h.getLevel().damageSources().explosion(null, null), 1);
            lead.pod().bolt(lead.position().add(0, 0, 8));
            h.assertTrue(lead.pod().bolting() && calf.pod().bolting(), "the pod did not make off");
            clear(h);
        }).thenSucceed();
    }

    @GameTest(template = "empty5", batch = "moblife_frogs", timeoutTicks = 160)
    public static void frogsAnswerAndHush(GameTestHelper h) {
        for (int x = -1; x <= 5; x++) for (int z = -1; z <= 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        TearFrog a = put(h, ModTearPond.TEAR_FROG.get(), 1.5, 1, 1.5, 0), b = put(h, ModTearPond.TEAR_FROG.get(), 3.5, 1, 3.5, 0);
        h.runAfterDelay(10, () -> {
            a.playAmbientSound();
            h.assertTrue(b.chorus().answering(), "nobody answers");
            b.chorus().hush();
            h.assertTrue(!b.chorus().answering() && b.chorus().hushed(), "it still means to croak");
            a.playAmbientSound();
            h.assertTrue(!b.chorus().answering(), "a hushed frog answers");
            clear(h);
            h.succeed();
        });
    }

    static void field(GameTestHelper h, int r) {
        force(h, true);
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, h.getLevel().getServer()); // at sunrise they stop and look, whatever was asked of them
        for (int x = 2 - r; x <= 2 + r; x++) for (int z = 2 - r; z <= 2 + r; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
            for (int y = 1; y < 14; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
    }

    /** Puts two creatures down, asks for the meeting, and waits for {@code done}. */
    private static String why(GameTestHelper h, net.minecraft.world.entity.PathfinderMob a) {
        var m = io.github.rowena151.endoverhaul.alive.Minds.of(a);
        return " [" + (m == null ? "no mind" : m.about()) + ", target " + a.getTarget() + ", doing "
                + a.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList()
                + ", players near " + h.getLevel().players().stream().filter(p -> p.distanceToSqr(a) < 40 * 40).map(p -> p.getName().getString() + " " + (int) p.distanceTo(a) + " " + p.getMainHandItem()).toList() + "]";
    }

    static void meet(GameTestHelper h, String name, net.minecraft.world.entity.PathfinderMob a, net.minecraft.world.entity.LivingEntity b, java.util.function.BooleanSupplier done) {
        boolean[] began = {false};
        int[] idle = {0};
        // it may have begun by itself: asked in the middle of one, it would have a second right after
        h.runAfterDelay(15, () -> h.assertTrue(Encounters.at(a, name) || Encounters.ask(a, name, b), "it has no such meeting"));
        h.onEachTick(() -> {
            began[0] |= Encounters.at(a, name);
            idle[0] = Encounters.at(a, name) ? 0 : idle[0] + 1;
            if (h.getTick() > 40 && idle[0] >= 20 && idle[0] % 20 == 0) Encounters.ask(a, name, b); // it had something else on
        });
        float health = b.getHealth();
        h.succeedWhen(() -> {
            h.assertTrue(began[0], name + " never began" + why(h, a));
            h.assertTrue(done.getAsBoolean(), name + " came to nothing" + why(h, a) + " to " + a.distanceTo(b));
            h.assertTrue(b.getHealth() >= health, "it was hurt");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_vault", timeoutTicks = 300)
    public static void aVaulterGoesOverAGrazer(GameTestHelper h) {
        goesOver(h, 7);
    }

    /** One that stands right beside it walks off for a run at it first. */
    @GameTest(template = "empty5", batch = "moblife_vaultnear", timeoutTicks = 300)
    public static void aVaulterTooCloseToAGrazerBacksOffFirst(GameTestHelper h) {
        goesOver(h, 1.9);
    }

    private static void goesOver(GameTestHelper h, double from) {
        field(h, 16);
        var v = put(h, ModVaulters.VAULTER.get(), 2.5, 1, 2.5 - from, 0);
        var g = put(h, ModGrazers.BREATH_GRAZER.get(), 2.5, 1.5, 2.5, 0);
        g.setNoAi(true);
        boolean[] over = {false};
        h.onEachTick(() -> over[0] |= v.isLeaping() && Math.hypot(v.getX() - g.getX(), v.getZ() - g.getZ()) < 1.2 && v.getY() > g.getBoundingBox().maxY - 0.1);
        meet(h, "vault", v, g, () -> over[0] && v.onGround());
    }

    @GameTest(template = "empty5", batch = "moblife_pounce", timeoutTicks = 300)
    public static void aYoungVaulterPouncesAtATearCube(GameTestHelper h) {
        field(h, 8);
        var v = put(h, ModVaulters.VAULTER.get(), 2.5, 1, -1.5, 0);
        v.setBaby(true);
        var c = put(h, ModTearPond.TEAR_CUBE.get(), 2.5, 1, 3.5, 0);
        c.setSize(1, true);
        boolean[] sprang = {false};
        h.onEachTick(() -> sprang[0] |= Encounters.at(v, "pounce") && !v.onGround() && v.distanceToSqr(c) < 16);
        meet(h, "pounce", v, c, () -> sprang[0]);
    }

    @GameTest(template = "empty5", batch = "moblife_regard", timeoutTicks = 300)
    public static void aPeeledStandsBeforeAnEnderman(GameTestHelper h) {
        field(h, 8);
        var p = put(h, ModPeeled.PEELED.get(), 2.5, 1, -2.5, 0);
        var e = put(h, EntityType.ENDERMAN, 2.5, 1, 4.5, 180);
        e.setNoAi(true);
        int[] stood = {0};
        h.onEachTick(() -> {
            if (Encounters.at(p, "regard") && p.distanceToSqr(e) < 16 && p.getLookAngle().dot(e.getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.8) stood[0]++;
        });
        meet(h, "regard", p, e, () -> stood[0] > 40);
    }

    @GameTest(template = "empty5", batch = "moblife_shell", timeoutTicks = 300)
    public static void aShelllessComesToAShulker(GameTestHelper h) {
        field(h, 8);
        var s = put(h, ModShellless.SHELLLESS.get(), 2.5, 1, -2.5, 0);
        var k = EntityType.SHULKER.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 4.5));
        k.moveTo(at.x, at.y, at.z);
        k.setPersistenceRequired();
        k.setNoAi(true);
        h.getLevel().addFreshEntity(k);
        int[] by = {0};
        h.onEachTick(() -> {
            if (Encounters.at(s, "shell") && s.distanceToSqr(k) < 3) by[0]++;
        });
        meet(h, "shell", s, k, () -> by[0] > 40);
    }

    @GameTest(template = "empty5", batch = "moblife_creep", timeoutTicks = 400)
    public static void aCrawlerStealsUpOnAMothAndMisses(GameTestHelper h) {
        field(h, 8);
        var c = put(h, ModCrawlers.CHORUS_CRAWLER.get(), 2.5, 1, -2.5, 0);
        // Its own work (feeding, weaving, going home): chorus or a hive another test left near would have it phase over there.
        c.goalSelector.removeAllGoals(g -> g.getClass().getEnclosingClass() == ChorusCrawler.class);
        var m = put(h, ModPrey.CHORUS_MOTH.get(), 2.5, 1, 3.5, 0);
        m.setNoAi(true);
        m.setResting(true);
        meet(h, "creep", c, m, () -> !m.resting() && m.isAlive());
    }

    @GameTest(template = "empty5", batch = "moblife_wake", timeoutTicks = 300)
    public static void aScutterKeepsUnderAGrazer(GameTestHelper h) {
        field(h, 10);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 1, -4.5, 0);
        var g = put(h, ModGrazers.BREATH_GRAZER.get(), 2.5, 3, 5.5, 0);
        g.setNoAi(true);
        meet(h, "wake", s, g, () -> Math.hypot(s.getX() - g.getX(), s.getZ() - g.getZ()) < 2.5);
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty5", batch = "moblife_tempt", timeoutTicks = 300)
    public static void foodComesBeforeAMeeting(GameTestHelper h) {
        field(h, 10);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 1, -4.5, 0);
        var g = put(h, ModGrazers.BREATH_GRAZER.get(), 2.5, 3, 5.5, 0);
        g.setNoAi(true);
        var food = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().map(net.minecraft.world.item.ItemStack::new).filter(s::isFood).findFirst().orElseThrow();
        h.runAfterDelay(15, () -> h.assertTrue(Encounters.ask(s, "wake", g), "it has no such meeting"));
        h.runAfterDelay(40, () -> {
            h.assertTrue(Encounters.at(s, "wake"), "it did not go under the Grazer");
            var p = h.makeMockServerPlayerInLevel();
            p.moveTo(s.getX() + 5, s.getY(), s.getZ());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, food);
            h.runAfterDelay(10, () -> {
                boolean at = Encounters.at(s, "wake");
                h.getLevel().getServer().getPlayerList().remove(p);
                h.assertTrue(!at, "it would sooner follow the Grazer than eat");
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5", batch = "moblife_eye", timeoutTicks = 120)
    public static void anOnlookerTurnsToANoise(GameTestHelper h) {
        Onlooker o = put(h, ModOnlookers.ONLOOKER.get(), 2.5, 3, 2.5, 180);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 9.5));
        h.runAfterDelay(5, () -> h.assertTrue(Onlooker.hear(h.getLevel(), at, 24, 60) >= 1, "it is deaf"));
        h.succeedWhen(() -> {
            Vec3 to = at.subtract(o.getEyePosition()).normalize();
            h.assertTrue(o.tickCount > 5 && o.getViewVector(1).dot(to) > 0.9, "it looks elsewhere: " + o + " aged " + o.tickCount + ", " + o.getViewVector(1).dot(to));
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_motes", timeoutTicks = 60)
    public static void motesScatter(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int y = 1; y < 6; y++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        VoidMote m = put(h, ModMotes.VOID_MOTE.get(), 2.5, 2.5, 2.5, 0);
        Vec3 was = m.position();
        h.runAfterDelay(5, () -> m.scatter(was.add(-0.5, -0.5, 0)));
        h.succeedWhen(() -> {
            h.assertTrue(m.distanceToSqr(was) > 0.8, "it stayed put");
            m.discard();
        });
    }

    @GameTest(template = "empty5", batch = "moblife_podmeet", timeoutTicks = 1600)
    public static void twoDriftersDrawUpAndPart(GameTestHelper h) {
        pool(h);
        VoidDrifter a = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 12, 0), b = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 20, 180);
        a.setLarge(false);
        b.setLarge(false);
        boolean[] met = {false}, up = {false, false};
        double[] moved = {0};
        Vec3[] at = {null};
        h.onEachTick(() -> {
            if (!met[0] && (outside(h, a) || outside(h, b))) back(h, a, 12, b, 20);
            if (h.getTick() >= 25 && !met[0]) a.pod().meet(b); // asked again if something came between them; no more once they have met
            if (a.pod().meeting() && b.pod().meeting()) {
                met[0] = true;
                if (at[0] == null) at[0] = a.position();
                moved[0] = Math.max(moved[0], a.position().distanceTo(at[0]));
            } else if (met[0]) {
                up[0] |= a.pod().rising();
                up[1] |= b.pod().rising();
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(met[0], "they never drew up to each other: " + a.distanceTo(b));
            h.assertTrue(!a.pod().meeting() && !b.pod().meeting(), "they never parted");
            h.assertTrue(up[0] && up[1], "only one of them went on to leap: " + up[0] + " " + up[1]);
            h.assertTrue(moved[0] < 2, "it drifted off by " + moved[0] + " in the middle of it");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_podslide", timeoutTicks = 1600)
    public static void aDrifterFreshFromALeapStopsBeforeItGreets(GameTestHelper h) {
        pool(h);
        VoidDrifter a = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 4, 0), b = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 14, 180);
        a.setLarge(false);
        b.setLarge(false);
        Vec3[] at = {null};
        boolean[] leapt = {false}, met = {false};
        h.onEachTick(() -> {
            if (h.getTick() < 25) return;
            if (!met[0] && (outside(h, a) || outside(h, b))) {
                back(h, a, 4, b, 14);
                leapt[0] = false;
            }
            if (!leapt[0]) {
                if (!a.breach()) return;
                leapt[0] = true;
                h.assertFalse(a.pod().meet(b), "it turned to another in the middle of its leap");
            } else if (!met[0]) a.pod().meet(b);
            if (a.pod().meeting() && !met[0]) {
                met[0] = true;
                at[0] = a.position();
            } else if (a.pod().meeting()) h.assertTrue(a.position().distanceTo(at[0]) < 2, "it slid on by " + a.position().distanceTo(at[0]));
        });
        h.succeedWhen(() -> {
            h.assertTrue(met[0] && !a.pod().meeting(), "leapt " + leapt[0] + ", met " + met[0]);
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_podlow", timeoutTicks = 300)
    public static void aDrifterLiesLowUnderADragon(GameTestHelper h) {
        pool(h);
        VoidDrifter a = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 14, 0);
        a.setLarge(false);
        var d = EntityType.ENDER_DRAGON.create(h.getLevel());
        for (int y = 3; y < 30; y++) for (int x = -1; x < 6; x++) for (int z = 11; z < 18; z++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        Vec3 up = h.absoluteVec(new Vec3(2, 16, 14));
        d.moveTo(up.x, up.y, up.z);
        d.setNoAi(true);
        h.getLevel().addFreshEntity(d);
        boolean[] low = {false};
        h.onEachTick(() -> {
            if (!low[0] && a.pod().cowering()) {
                low[0] = true;
                d.discard();
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(low[0], "it swam on under the dragon");
            h.assertTrue(!a.pod().still(), "it lies there with the dragon gone");
            clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "moblife_podbank", timeoutTicks = 400)
    public static void aDrifterTurnsBackFromABank(GameTestHelper h) {
        pool(h);
        VoidDrifter a = put(h, ModDrifters.VOID_DRIFTER.get(), 2, 1.8, 31, 0);
        a.setLarge(false);
        float[] from = {Float.NaN};
        int[] since = {0};
        h.onEachTick(() -> {
            if (Float.isNaN(from[0])) {
                if (h.getTick() % 40 == 2) a.swimTo(0, 200); // straight for it
                if (!a.turningBack()) return;
                from[0] = a.getYRot();
                since[0] = (int) h.getTick();
            }
            float off = Math.abs(net.minecraft.util.Mth.wrapDegrees(a.getYRot() - from[0]));
            if (off > 135) {
                clear(h);
                h.succeed();
            } else h.assertTrue(h.getTick() - since[0] < 70, "its nose is still to the bank, turned by " + off);
        });
    }
}
