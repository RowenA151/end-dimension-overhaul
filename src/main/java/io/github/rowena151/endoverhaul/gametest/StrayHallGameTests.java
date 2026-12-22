package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dungeon.DungeonThemes;
import io.github.rowena151.endoverhaul.dungeon.ThemeTable;
import io.github.rowena151.endoverhaul.registry.ModStray;
import io.github.rowena151.endoverhaul.stray.StrayHalls;
import io.github.rowena151.endoverhaul.stray.StraySkin;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Strayed Halls (docs/21) as far as the test server goes: it has no Dead Lattice, so the walk through a whole hall
 * is the smoke test's ({@link StrayHallSmoke}).
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class StrayHallGameTests {
    @GameTest(template = "empty5")
    public static void everyCaveHasAStrayedHallFightOfItsOwn(GameTestHelper h) {
        var seen = new java.util.HashSet<String>();
        for (StraySkin s : StraySkin.values())
            for (boolean alive : new boolean[] {true, false}) {
                ThemeTable.Theme t = ThemeTable.pickFor(DungeonThemes.all(), s.ground(), alive, 0.5);
                h.assertTrue(t != null && t.biomes().contains(s.ground()), "no theme of its own for " + s.ground() + ": " + (t == null ? null : t.id()));
                h.assertTrue(t.hazards().blinkTraps() > 0, t.id() + " has no blink traps, in a hall of teleports");
                h.assertTrue(StraySkin.of(s.biome) == s, "the skin of " + s.biome + " is " + StraySkin.of(s.biome));
                seen.add(t.id());
            }
        h.assertTrue(seen.size() == StraySkin.values().length, "halls share a fight: " + seen);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aStrayDoorwayWithNowhereToGoStaysShut(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) for (int y = 2; y <= 4; y++) h.setBlock(x, y, 1, ModStray.STRAY_DOOR.get());
        var p = h.makeMockServerPlayerInLevel();
        try {
            h.assertTrue(StrayHalls.enter(h.getLevel(), p, h.absolutePos(new BlockPos(2, 2, 1))) == null, "a doorway led somewhere without the Dead Lattice");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** A bucket emptied beside a doorway must not wash it away: nothing would ever build it again. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void waterDoesNotWashADoorwayAway(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 1, z, net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(2, 2, 2, ModStray.STRAY_DOOR.get());
        h.setBlock(4, 2, 2, io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get());
        h.setBlock(3, 2, 2, net.minecraft.world.level.block.Blocks.WATER);
        h.runAfterDelay(60, () -> {
            h.assertBlockPresent(ModStray.STRAY_DOOR.get(), 2, 2, 2);
            h.assertBlockPresent(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get(), 4, 2, 2);
            h.assertTrue(!h.getLevel().getFluidState(h.absolutePos(new BlockPos(3, 2, 3))).isEmpty(), "the water never ran");
            h.succeed();
        });
    }
}
