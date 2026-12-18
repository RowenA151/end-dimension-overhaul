package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** {@code /endoverhaul locate}: structures offered per dimension, and the teleport button landing on ground. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LocateGameTests {
    private LocateGameTests() {}

    private static boolean has(ServerLevel level, String id) {
        ResourceLocation rl = ResourceLocation.parse(id);
        return LocateStructures.structuresIn(level).stream().anyMatch(h -> h.key().location().equals(rl));
    }

    /** The End offers End structures only; the Overworld never offers them. */
    @GameTest(template = "empty")
    public static void locateOffersOnlyThatDimensionsStructures(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ServerLevel overworld = h.getLevel().getServer().overworld();
        h.assertTrue(end != null, "no End");
        for (String id : new String[] {"endoverhaul:eyrie_spire", "endoverhaul:first_village", "endoverhaul:lattice_gate", "endoverhaul:keeper_dungeon", "minecraft:end_city"})
            h.assertTrue(has(end, id), "the End does not offer " + id);
        for (String id : new String[] {"endoverhaul:xp_altar", "endoverhaul:threshold_stronghold", "minecraft:stronghold", "minecraft:village_plains", "minecraft:fortress"})
            h.assertFalse(has(end, id), "the End offers " + id);
        for (String id : new String[] {"endoverhaul:eyrie_spire", "endoverhaul:first_village", "endoverhaul:keeper_dungeon", "minecraft:end_city", "minecraft:fortress", "endoverhaul:xp_altar"})
            h.assertFalse(has(overworld, id), "the Overworld offers " + id);
        h.succeed();
    }

    /** The command refuses an End structure in the Overworld; the teleport button puts the player on solid ground. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void locateTeleportLandsOnGround(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            var src = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            var dispatcher = level.getServer().getCommands().getDispatcher();
            boolean refused = false;
            try {
                dispatcher.execute("endoverhaul locate overworld endoverhaul:eyrie_spire", src);
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                refused = true;
            }
            h.assertTrue(refused, "an End structure was accepted for the Overworld");
            BlockPos far = h.absolutePos(BlockPos.ZERO).offset(3000, 0, 3000);
            dispatcher.execute("endoverhaul locate goto overworld " + far.getX() + " " + far.getZ(), src);
            BlockPos at = p.blockPosition();
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            h.assertTrue(p.level() == level && Math.abs(at.getX() - far.getX()) <= LocateStructures.GROUND_RADIUS
                    && Math.abs(at.getZ() - far.getZ()) <= LocateStructures.GROUND_RADIUS, "teleported to " + at + ", not near " + far);
            h.assertTrue(at.getY() == ground && !level.getBlockState(at.below()).isAir(), "not standing on the ground at " + at + " (ground " + ground + ")");
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
    }
}
