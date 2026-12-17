package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DriftingEyeGameTests {
    /** Outside the End there is no gate to drift to: the eye hangs still and is kept. (End behaviour: SmokeTest.) */
    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void outsideTheEndTheEyeHangsStillAndIsKept(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRIFTING_ENDER_EYE.get(), 2));
        var r = p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertFalse(r.getResult().consumesAction(), "the eye was used outside the End");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "an eye was spent outside the End");
        h.assertTrue(h.getLevel().getEntitiesOfClass(EyeOfEnder.class, p.getBoundingBox().inflate(8)).isEmpty(), "an eye flew outside the End");
        h.succeed();
    }

    /** When its flight ends near the thrower, the eye comes back into their inventory. */
    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void theEyeComesBackToItsThrower(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.getInventory().clearContent();
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2, 3, 2));
        p.moveTo(at.x, at.y - 1, at.z);
        var eye = io.github.rowena151.endoverhaul.item.DriftingEyeItem.launch(h.getLevel(), at.x, at.y, at.z, new ItemStack(ModItems.DRIFTING_ENDER_EYE.get()),
                new io.github.rowena151.endoverhaul.lattice.Locators.Target(io.github.rowena151.endoverhaul.lattice.Locators.Kind.WELL, (int) at.x + 5000, (int) at.z), p.getUUID());
        io.github.rowena151.endoverhaul.item.DriftingEyeItem.land(eye);
        h.assertTrue(eye.isRemoved(), "the eye's flight did not end");
        h.assertTrue(p.getInventory().countItem(ModItems.DRIFTING_ENDER_EYE.get()) == 1, "the eye did not come back to its thrower");
        h.succeed();
    }

    /**
     * With gate travel off (the default since 1.0.0) the eye aims at the nearest standing First well, worked out apart
     * from the code under test from the seeded sites; with it on, at the nearest Lattice Gate.
     */
    @GameTest(template = "empty5")
    public static void theEyeAimsAtTheNearestWellWhileGateTravelIsOff(GameTestHelper h) {
        var l = h.getLevel();
        var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        var got = io.github.rowena151.endoverhaul.item.DriftingEyeItem.target(l, at.getX(), at.getZ());
        if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.latticeTravel()) {
            var gate = io.github.rowena151.endoverhaul.lattice.EndLattice.gates(l.getSeed())
                    .near(at.getX(), at.getZ(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.driftRange()).stream().findFirst().orElse(null);
            h.assertTrue(got == null ? gate == null : got.kind() == io.github.rowena151.endoverhaul.lattice.Locators.Kind.GATE, "with travel on the eye seeks " + got);
            h.succeed();
            return;
        }
        // Thrown from beside a well (wherever the seed put one), so there is always a well in reach.
        var wells = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(l.getSeed());
        var some = wells.near(0, 0, 200000).stream().filter(s -> io.github.rowena151.endoverhaul.first.Wells.stands(l, s)).findFirst().orElse(null);
        h.assertTrue(some != null, "no well anywhere near the origin");
        int qx = some.x() + 150, qz = some.z() - 40;
        got = io.github.rowena151.endoverhaul.item.DriftingEyeItem.target(l, qx, qz);
        io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site want = null;
        for (var s : wells.near(qx, qz, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellWayfinderRange()))
            if (io.github.rowena151.endoverhaul.first.Wells.stands(l, s) && (want == null || s.distance(qx, qz) < want.distance(qx, qz))) want = s;
        h.assertTrue(want != null, "the well beside the throw is out of reach");
        h.assertTrue(got != null && got.kind() == io.github.rowena151.endoverhaul.lattice.Locators.Kind.WELL && got.x() == want.x() && got.z() == want.z(),
                "the eye seeks " + got + ", not the nearest well " + want);
        h.succeed();
    }
}
