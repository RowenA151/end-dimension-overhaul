package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StarfallConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModStarfall;
import io.github.rowena151.endoverhaul.starfall.FallingStar;
import io.github.rowena151.endoverhaul.starfall.Starfall;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Starfall (docs/11): a star falls, lies, lights the ground and goes out; whoever reaches it, lying or falling, has it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class StarfallGameTests {
    private StarfallGameTests() {}

    /** Sends off the players that finished tests left on this plot: one would catch the star. The tests that ask for it run in a batch of their own, as another's player may still be in use. */
    private static void clear(GameTestHelper h) {
        AABB plot = AABB.ofSize(h.absoluteVec(new Vec3(2.5, 2.5, 2.5)), 5, 7, 5);
        List.copyOf(h.getLevel().players()).stream().filter(p -> plot.intersects(p.getBoundingBox())).forEach(Entity::discard);
    }

    private static FallingStar drop(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        Vec3 from = h.absoluteVec(new Vec3(2.5, 4.5, 2.5));
        return Starfall.drop(h.getLevel(), from, from.subtract(0, 4, 0));
    }

    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        Vec3 to = h.absoluteVec(at);
        p.teleportTo(to.x, to.y, to.z);
        return p;
    }

    private static int points(ServerPlayer p) {
        return p.totalExperience;
    }

    @GameTest(template = "empty5", batch = "starfall")
    public static void aStarLandsAndLightsTheGroundAndIsTakenOnce(GameTestHelper h) {
        clear(h);
        FallingStar s = drop(h);
        h.runAfterDelay(8, () -> {
            h.assertTrue(s.isAlive() && s.landed(), "it did not land");
            h.assertBlockPresent(ModGround.SCORCHED_END_STONE.get(), new BlockPos(2, 0, 2));
            h.assertTrue(s.glowAt() != null && h.getLevel().getBlockState(s.glowAt()).is(ModCityFolk.WICK_GLOW.get()), "it gives no light");
            BlockPos glow = s.glowAt();
            ServerPlayer p = player(h, new Vec3(2.5, 1, 3.5));
            h.runAfterDelay(3, () -> {
                h.assertTrue(s.isRemoved(), "the player beside it did not get it");
                h.assertFalse(p.getInventory().isEmpty(), "it held nothing");
                h.assertTrue(points(p) == StarfallConfig.xp(), "it gave " + points(p) + " experience");
                h.assertTrue(h.getLevel().getBlockState(glow).isAir(), "its light was left behind");
                p.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5", batch = "starfall")
    public static void aStarIsCaughtAsItFalls(GameTestHelper h) {
        clear(h);
        ServerPlayer p = player(h, new Vec3(2.5, 1, 2.5));
        float health = p.getHealth();
        FallingStar s = drop(h);
        h.runAfterDelay(6, () -> {
            h.assertTrue(s.isRemoved() && !s.landed(), "it was not caught in the air");
            h.assertFalse(p.getInventory().isEmpty(), "it held nothing");
            h.assertTrue(p.getHealth() == health, "it hurt");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "starfall", timeoutTicks = 200)
    public static void aStarGoesOutWithTheGroundUnderIt(GameTestHelper h) {
        clear(h);
        FallingStar s = drop(h);
        h.runAfterDelay(8, () -> {
            h.assertTrue(s.landed(), "it did not land");
            h.setBlock(new BlockPos(2, 0, 2), Blocks.AIR);
            h.succeedWhen(() -> h.assertTrue(s.isRemoved(), "it hangs over nothing"));
        });
    }

    @GameTest(template = "empty5", batch = "starfall")
    public static void aStarThatFallsInWaterIsLost(GameTestHelper h) {
        clear(h);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);
        Vec3 from = h.absoluteVec(new Vec3(2.5, 4.5, 2.5));
        FallingStar s = Starfall.drop(h.getLevel(), from, from.subtract(0, 4, 0));
        h.runAfterDelay(8, () -> {
            h.assertTrue(s.isRemoved() && !s.landed(), "it lies in the water");
            h.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void everyLayersStarHoldsSomething(GameTestHelper h) {
        ServerPlayer p = player(h, new Vec3(2.5, 1, 2.5));
        for (double y : new double[] {StarfallConfig.deepBelow() - 1, StarfallConfig.deepBelow() + 1, 400}) {
            p.getInventory().clearContent();
            FallingStar s = new FallingStar(ModStarfall.FALLING_STAR.get(), h.getLevel());
            s.setPos(p.getX(), y, p.getZ());
            s.give(h.getLevel(), p, false);
            h.assertFalse(p.getInventory().isEmpty(), Starfall.Layer.at(y) + " star held nothing");
        }
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aStarfallIsBroughtOnAndCalledOff(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Starfall.stop(end);
        h.assertTrue(Starfall.now(end) == null, "it goes on after it was called off");
        h.assertFalse(Starfall.stop(end), "there was one left to call off");
        Starfall.start(end, 400);
        h.assertTrue(Starfall.now(end) != null && Starfall.now(end).until() == end.getGameTime() + 400, "it did not come");
        h.assertTrue(Starfall.stop(end) && Starfall.now(end) == null, "it could not be called off");
        h.succeed();
    }
}
