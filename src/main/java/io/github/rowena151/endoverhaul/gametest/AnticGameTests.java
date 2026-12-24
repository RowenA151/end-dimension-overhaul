package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antic;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/antic: what creatures do about a player, for show. One test a kind, made from the table. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AnticGameTests {
    /** Every kind really plays each of its antics when it has nothing better to do. */
    @GameTestGenerator
    public static Collection<TestFunction> everyKindShowsWhatItHas() {
        List<TestFunction> out = new ArrayList<>();
        for (EntityType<?> type : Antics.kinds()) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            int ticks = Antics.of(type).stream().mapToInt(a -> a.ticks() + 120).sum() + 200;
            out.add(new TestFunction("antic_" + id, "antic_" + id, EndOverhaul.MODID + ":empty5", Rotation.NONE, ticks, 0, true, h -> show(h, type)));
        }
        return out;
    }

    private static void show(GameTestHelper h, EntityType<?> type) {
        MobLifeWaterGameTests.field(h, 14);
        Mob mob = (Mob) MobLifeWaterGameTests.put(h, cast(type), 2.5, 1, 4.5, 180);
        mob.setPersistenceRequired();
        TestPlayers.survivor(h, new Vec3(2.5, 1, 0.5));
        List<Antic> left = new ArrayList<>(Antics.of(type));
        String[] seen = {"nothing"};
        h.onEachTick(() -> {
            if (left.isEmpty()) return;
            String at = Antics.at(mob);
            if (at != null) seen[0] = at;
            if (left.getFirst().clip().equals(at)) left.removeFirst();
            else if (at == null && mob.tickCount % 10 == 0) Antics.ask(mob, left.getFirst().clip());
        });
        h.succeedWhen(() -> h.assertTrue(left.isEmpty(), EntityType.getKey(type).getPath() + " never did " + (left.isEmpty() ? "" : left.getFirst().clip()) + "; last seen at " + seen[0]
                + ", alive " + mob.isAlive() + ", target " + mob.getTarget() + ", on ground " + mob.onGround()));
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob> cast(EntityType<?> type) {
        return (EntityType<? extends Mob>) type;
    }

    /** A player who crouches twice in front of a Scutter gets an answer of its own, without being asked for. */
    @GameTest(template = "empty5", batch = "antic_bow", timeoutTicks = 900)
    public static void aCreatureAnswersAPlayersBow(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        var type = io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get();
        var bows = Antics.of(type).stream().filter(a -> a.cue() == Antic.Cue.BOW).map(Antic::clip).toList();
        h.assertFalse(bows.isEmpty(), "a Scutter has no answer to a bow");
        Mob mob = MobLifeWaterGameTests.put(h, type, 2.5, 1, 3.5, 180);
        mob.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal || g instanceof net.minecraft.world.entity.ai.goal.AvoidEntityGoal<?>);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 1, 0.5));
        h.onEachTick(() -> p.setShiftKeyDown(h.getTick() % 24 < 10));
        h.succeedWhen(() -> h.assertTrue(bows.contains(Antics.at(mob)), "the Scutter took no notice of the bow; it is at " + Antics.at(mob) + ", " + mob.distanceTo(p) + " blocks off"));
    }
}
