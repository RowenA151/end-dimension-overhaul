package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antic;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the dragons do about a player (alive/antic/GreatAntics). They are held where they stand: left to themselves they fly off. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GreatAnticGameTests {
    @GameTestGenerator
    public static Collection<TestFunction> everyDragonShowsWhatItHas() {
        return List.of(
                test("sovereign", h -> all(h, dragon(h, false))),
                test("ragwing", h -> all(h, dragon(h, true))),
                test("veilwing", h -> all(h, veilwing(h))),
                test("eyas", h -> all(h, eyas(h))));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction("great_antic_" + name, "great_antic_" + name, EndOverhaul.MODID + ":empty5", Rotation.NONE, 3200, 0, true, body);
    }

    /** Asked for each of its antics in turn, it plays it. */
    private static void all(GameTestHelper h, Mob mob) {
        player(h, new Vec3(2.5, 1, -18.5));
        List<String> left = new ArrayList<>(Antics.of(mob.getType()).stream().map(Antic::clip).toList());
        h.onEachTick(() -> {
            String at = Antics.at(mob);
            if (at != null) left.remove(at);
            else if (!left.isEmpty() && h.getTick() % 10 == 0) Antics.ask(mob, left.getFirst());
        });
        h.succeedWhen(() -> h.assertTrue(left.isEmpty(), "never did " + left + about(mob)));
    }

    /** With nobody asking: a dragon at rest answers a player who bows to it, each kind in its own way. */
    @GameTest(template = "empty5", batch = "great_antic_bow_sovereign", timeoutTicks = 4000)
    public static void aSovereignAtRestAnswersABow(GameTestHelper h) {
        answers(h, dragon(h, false), "old_greet", 20);
    }

    @GameTest(template = "empty5", batch = "great_antic_bow_ragwing", timeoutTicks = 4000)
    public static void aRagwingAtRestAnswersABow(GameTestHelper h) {
        answers(h, dragon(h, true), "scrape_greet", 20);
    }

    @GameTest(template = "empty5", batch = "great_antic_bow_veilwing", timeoutTicks = 4000)
    public static void aPerchedVeilwingAnswersABow(GameTestHelper h) {
        answers(h, veilwing(h), "curtain_display", 25);
    }

    @GameTest(template = "empty5", batch = "great_antic_bow_eyas", timeoutTicks = 4000)
    public static void anEyasAtEaseAnswersABow(GameTestHelper h) {
        answers(h, eyas(h), "bow_play", 12);
    }

    /** Somebody before it, with nothing of another test's left where they stand or between the two. */
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, (int) at.z - 3, 5, 12, 2)) h.setBlock(p, net.minecraft.world.level.block.Blocks.AIR);
        return TestPlayers.survivor(h, at);
    }

    /** What may have kept it from it. */
    private static String about(Mob m) {
        var p = m.level().getNearestPlayer(m, 200);
        return "; " + m.tickCount + " ticks old" + (m.isRemoved() ? ", gone" : "") + (m.hurtTime > 0 ? ", hurt" : "") + ", target " + m.getTarget() + ", pastime " + io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(m)
                + (m instanceof SkyDragon d ? ", mode " + d.mode() + (d.isWarning() ? " warns" : "") : m instanceof YoungDragon y ? ", mode " + y.mode() + (y.isAsleep() ? " asleep" : "") : "")
                + (p == null ? ", nobody there" : ", player " + p.distanceTo(m) + " off, health " + p.getHealth() + ", seen " + m.hasLineOfSight(p));
    }

    private static void answers(GameTestHelper h, Mob mob, String clip, double far) {
        ServerPlayer p = player(h, new Vec3(2.5, 1, 4.5 - far));
        List<String> seen = new ArrayList<>();
        h.onEachTick(() -> {
            p.setShiftKeyDown(h.getTick() % 24 < 10);
            String at = Antics.at(mob);
            if (at != null && !seen.contains(at)) seen.add(at);
        });
        h.succeedWhen(() -> h.assertTrue(seen.contains(clip), "no answer to the bow: it did " + seen + about(mob)));
    }

    /** One that is fought has no manners. */
    @GameTest(template = "empty5", batch = "great_antic_fight", timeoutTicks = 700)
    public static void aDragonInAFightDoesNoneOfIt(GameTestHelper h) {
        ClusterDragon d = dragon(h, false);
        ServerPlayer p = player(h, new Vec3(2.5, 1, -15.5));
        h.runAfterDelay(100, () -> d.hurt(d.damageSources().playerAttack(p), 1));
        h.onEachTick(() -> {
            if (h.getTick() < 110) return;
            Antics.ask(d, "old_greet");
            h.assertTrue(d.calm() || Antics.at(d) == null, "it plays " + Antics.at(d) + " in a fight");
            if (h.getTick() == 115) h.assertFalse(d.calm(), "the blow did not rouse it");
        });
        h.runAfterDelay(300, h::succeed);
    }

    private static ClusterDragon dragon(GameTestHelper h, boolean wild) {
        MobLifeWaterGameTests.field(h, 14);
        ClusterDragon d = held(h, ModDragon.CLUSTER_DRAGON.get());
        d.setCell(new CellPos(9999, wild ? 9998 : 9999));
        if (wild) d.setWild(1);
        d.setFightOrigin(BlockPos.containing(d.position()));
        h.onEachTick(() -> {
            if (!d.calm()) return;
            if (d.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.SITTING_SCANNING) d.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
            d.stirNow(100);
        });
        return d;
    }

    private static SkyDragon veilwing(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        SkyDragon d = held(h, ModSkyLife.SKY_DRAGON.get());
        d.keepTo(d.blockPosition(), 0); // with no island of its own it is off to find one
        d.sitForTests();
        return d;
    }

    private static YoungDragon eyas(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        YoungDragon d = held(h, ModYoungDragons.YOUNG_DRAGON.get());
        var tag = d.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putLong("CalmUntil", h.getLevel().getGameTime() + 100_000);
        d.load(tag);
        d.settle(d.blockPosition(), 0);
        d.sit(90_000);
        return d;
    }

    /** On the field, its nose toward -z, and kept there. */
    private static <T extends Mob> T held(GameTestHelper h, EntityType<T> type) {
        float yaw = type == ModDragon.CLUSTER_DRAGON.get() ? 0 : 180;
        T m = MobLifeWaterGameTests.put(h, type, 2.5, 1, 4.5, yaw);
        Vec3 at = m.position();
        h.onEachTick(() -> {
            m.setPos(at);
            m.setYRot(yaw);
        });
        return m;
    }
}
