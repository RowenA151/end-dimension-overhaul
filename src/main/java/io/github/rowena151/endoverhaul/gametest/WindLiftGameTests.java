package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lift.WindLift;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Wind lift (Dec 22): a wall that faces the wind turns it up, and it carries a glider only so fast. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WindLiftGameTests {
    /** A tall column (the lift reads land over y 0, and the test floor lies at -60) stands downwind of one spot and upwind of another: only the first has a wall to rise on. */
    @GameTest(template = "empty5", batch = "windlift")
    public static void onlyAWallThatFacesTheWindLifts(GameTestHelper h) {
        double wind = Math.toRadians(OpenLandConfig.windDegrees());
        BlockPos foot = h.absolutePos(new BlockPos(2, 1, 2));
        for (int k = 0; k < 100; k++) h.getLevel().setBlockAndUpdate(foot.above(k), Blocks.END_STONE.defaultBlockState());
        double x = foot.getX() + 0.5, z = foot.getZ() + 0.5;
        WindLift.Wall front = WindLift.wall(h.getLevel(), x - Math.cos(wind) * 6, z - Math.sin(wind) * 6);
        WindLift.Wall lee = WindLift.wall(h.getLevel(), x + Math.cos(wind) * 6, z + Math.sin(wind) * 6);
        for (int k = 99; k >= 0; k--) h.getLevel().setBlockAndUpdate(foot.above(k), Blocks.AIR.defaultBlockState());
        h.assertTrue(front.turn() == 1 && front.top() >= foot.getY() + 100, "no lift in front of the wall: " + front);
        h.assertTrue(lee.top() < foot.getY() + 100, "lift behind the wall: " + lee);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void windLiftOnlyCarriesAGliderSoFast(GameTestHelper h) {
        Vec3 v = new Vec3(0.8, -0.5, 0.3), look = new Vec3(0, 0, 1);
        for (int i = 0; i < 100; i++) v = WindLift.lifted(v, look, 1);
        h.assertTrue(v.x == 0.8 && v.z == 0.3, "the wind changed the way of a glider at speed");
        h.assertTrue(Math.abs(v.y - OpenLandConfig.liftClimb()) < 1e-9, "climbs at " + v.y);
        Vec3 fast = new Vec3(0, 1.2, 1);
        h.assertTrue(WindLift.lifted(fast, look, 1).equals(fast), "a rocket's climb was slowed");
        Vec3 slow = new Vec3(0, 0.3, 0); // held up, with nothing to fall for: the wind carries it on, the way it looks
        for (int i = 0; i < 100; i++) slow = WindLift.lifted(slow, look, 1).multiply(0.99, 1, 0.99);
        h.assertTrue(slow.x == 0 && slow.z > OpenLandConfig.liftCarry() * 0.95 && slow.z <= OpenLandConfig.liftCarry(), "a glider held up goes at " + slow.z);
        Vec3 up = new Vec3(0, OpenLandConfig.liftClimb() * 1.2, 0.3); // nose up: more speed would only be more climb
        h.assertTrue(WindLift.lifted(up, look, 1).equals(up), "a glider past the fastest climb was carried on");
        h.assertTrue(WindLift.felt(100, 100) == 1 && WindLift.felt(100 + OpenLandConfig.liftReach(), 100) == 0 && WindLift.felt(70, 100) == 0, "felt too far off");
        h.succeed();
    }
}
