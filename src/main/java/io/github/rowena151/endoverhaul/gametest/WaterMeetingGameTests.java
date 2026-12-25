package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.CubeCompany;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/WaterMeetings: the games two of a kind have by the tears, in the water and in the sky. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WaterMeetingGameTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 3, 2);

    private record Game(EntityType<? extends PathfinderMob> type, String name, double near, int ticks) {}

    @GameTestGenerator
    public static Collection<TestFunction> everyGameIsPlayedByBoth() {
        List<TestFunction> out = new ArrayList<>();
        List<Game> all = new ArrayList<>(List.of(
                new Game(ModTearPond.TEAR_FROG.get(), "wrestle", 1.2, 80),
                new Game(ModPuffwisps.PUFFWISP.get(), "round", 2.8, 50),
                new Game(ModWaterKin.TIDERAY.get(), "trail", 3.6, 190),
                new Game(ModWaterKin.BELLFISH.get(), "trail", 3.6, 190),
                new Game(ModWaterKin.REEDLANCE.get(), "trail", 3.6, 190),
                new Game(ModWaterKin.DEEPWISP.get(), "beats", 2.2, 150),
                new Game(ModSkyfish.MOONFISH.get(), "trail", 3.6, 190),
                new Game(ModSkyfish.SKYLANCE.get(), "trail", 3.6, 190),
                new Game(ModSkyfish.SKYRAY.get(), "trail", 3.6, 190),
                new Game(ModSkyfish.GLOAMFISH.get(), "trail", 3.6, 190)));
        for (Game g : all) {
            String id = "watergame_" + BuiltInRegistries.ENTITY_TYPE.getKey(g.type).getPath();
            out.add(new TestFunction(id, id, EndOverhaul.MODID + ":empty5", Rotation.NONE, 1200, 0, true, h -> both(h, g)));
        }
        return out;
    }

    /** They come together, keep together as long as the game lasts, and are let go again. */
    private static void both(GameTestHelper h, Game g) {
        MobLifeWaterGameTests.force(h, true);
        var probe = g.type.create(h.getLevel());
        if (PastimeYard.swims(probe)) PastimeYard.tank(probe instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin, (p, s) -> h.setBlock(p.offset(MIDDLE), s));
        else MobLifeWaterGameTests.field(h, 9);
        Vec3 mid = h.absoluteVec(Vec3.atBottomCenterOf(PastimeYard.swims(probe) ? MIDDLE : MIDDLE.below(2)));
        var a = (PathfinderMob) PastimeYard.actor(h.getLevel(), g.type, "", mid.add(-1.5, 0, 0));
        var b = (PathfinderMob) PastimeYard.actor(h.getLevel(), g.type, "", mid.add(1.5, 0, 1));
        int[] near = {0};
        h.onEachTick(() -> {
            if (Encounters.at(a, g.name) && a.distanceTo(b) < g.near) near[0]++;
        });
        MobLifeWaterGameTests.meet(h, g.name, a, b, () -> near[0] > g.ticks && !Encounters.at(a, g.name));
    }

    /** The two sit side by side and look the same way. */
    @GameTest(template = "empty5", batch = "watergame_bench", timeoutTicks = 900)
    public static void aFrogSitsDownBesideAnother(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 9);
        var a = MobLifeWaterGameTests.put(h, ModTearPond.TEAR_FROG.get(), 0.5, 1, 2.5, 0);
        var b = MobLifeWaterGameTests.put(h, ModTearPond.TEAR_FROG.get(), 4.5, 1, 3.5, 40);
        boolean[] sat = {false};
        h.onEachTick(() -> {
            sat[0] |= Encounters.at(a, "bench") && a.distanceTo(b) < 1 && Math.abs(net.minecraft.util.Mth.wrapDegrees(a.yBodyRot - b.yBodyRot)) < 15;
        });
        MobLifeWaterGameTests.meet(h, "bench", a, b, () -> sat[0]);
    }

    /** Two cubes press their faces together, and come apart again. */
    @GameTest(template = "empty5", batch = "watergame_press", timeoutTicks = 400)
    public static void twoCubesStickTogetherAndComeApart(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 9);
        TearCube a = MobLifeWaterGameTests.put(h, ModTearPond.TEAR_CUBE.get(), 1.8, 1, 2.5, -90), b = MobLifeWaterGameTests.put(h, ModTearPond.TEAR_CUBE.get(), 3.4, 1, 2.5, 90);
        a.setSize(2, true);
        b.setSize(2, true);
        double[] least = {9};
        h.onEachTick(() -> {
            if (a.company().meeting()) least[0] = Math.min(least[0], Math.sqrt(a.distanceToSqr(b)) - a.getBbWidth());
        });
        h.runAfterDelay(30, () -> a.company().meet(b, CubeCompany.Way.PRESS));
        h.succeedWhen(() -> {
            h.assertTrue(least[0] < 0.25, "their faces never touched, nearest " + least[0]);
            h.assertTrue(!a.company().busy() && !b.company().busy(), "they still have hold of each other");
        });
    }
}
