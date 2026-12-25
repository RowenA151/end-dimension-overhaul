package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import java.util.function.BooleanSupplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/FirstMeetings: the First with each other, and what came of them. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FirstMeetingGameTests {
    /** They come within {@code near} blocks of each other, stay so for {@code ticks}, and part unhurt. */
    private static void two(GameTestHelper h, String name, EntityType<? extends PathfinderMob> who, EntityType<? extends PathfinderMob> whom, double up, double near, int ticks) {
        MobLifeWaterGameTests.field(h, 14);
        PathfinderMob a = MobLifeWaterGameTests.put(h, who, 2.5, 1 + (who == ModOnlookers.ONLOOKER.get() ? up : 0), -0.5, 0);
        PathfinderMob b = MobLifeWaterGameTests.put(h, whom, 2.5, 1 + up, 4.5, 180);
        if (a instanceof ThresholdKeeper) PastimeCast.dress(a, "");
        int[] close = {0};
        h.onEachTick(() -> {
            if (Encounters.at(a, name) && centre(a).distanceTo(centre(b)) < near) close[0]++;
        });
        BooleanSupplier done = () -> close[0] > ticks;
        MobLifeWaterGameTests.meet(h, name, a, b, done);
    }

    private static net.minecraft.world.phys.Vec3 centre(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    @GameTest(template = "empty5", batch = "first_robe", timeoutTicks = 700)
    public static void aFirstSetsAnothersRobeToRights(GameTestHelper h) {
        two(h, "robe", ModFirst.THE_FIRST.get(), ModFirst.THE_FIRST.get(), 0, 1.9, 120);
    }

    @GameTest(template = "empty5", batch = "first_hand", timeoutTicks = 700)
    public static void aFirstHandsAnotherALight(GameTestHelper h) {
        two(h, "hand_over", ModFirst.THE_FIRST.get(), ModFirst.THE_FIRST.get(), 0, 1.9, 110);
    }

    @GameTest(template = "empty5", batch = "first_mark", timeoutTicks = 700)
    public static void twoFirstLookAtAMark(GameTestHelper h) {
        two(h, "mark", ModFirst.THE_FIRST.get(), ModFirst.THE_FIRST.get(), 0, 2.4, 110);
    }

    @GameTest(template = "empty5", batch = "first_echo", timeoutTicks = 700)
    public static void onePeeledDoesAsTheOther(GameTestHelper h) {
        two(h, "echo", ModPeeled.PEELED.get(), ModPeeled.PEELED.get(), 0, 2.8, 120);
    }

    @GameTest(template = "empty5", batch = "first_crew", timeoutTicks = 700)
    public static void aKeeperOpensItsVisorToAShellless(GameTestHelper h) {
        two(h, "crew", ModEntities.THRESHOLD_KEEPER.get(), ModShellless.SHELLLESS.get(), 0, 2.6, 110);
    }

    @GameTest(template = "empty5", batch = "first_ask", timeoutTicks = 700)
    public static void anOnlookerFollowsAHollowsHand(GameTestHelper h) {
        two(h, "ask", ModHollow.HOLLOW.get(), ModOnlookers.ONLOOKER.get(), 3, 4.2, 110);
    }

    @GameTest(template = "empty5", batch = "first_match", timeoutTicks = 700)
    public static void twoOnlookersMatchEachOther(GameTestHelper h) {
        two(h, "match", ModOnlookers.ONLOOKER.get(), ModOnlookers.ONLOOKER.get(), 2, 3.6, 110);
    }
}
