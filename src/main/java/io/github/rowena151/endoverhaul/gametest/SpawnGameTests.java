package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.SpawnStructures;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.registry.ModRift;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** {@code /endoverhaul spawn}: builds structures where it is told, far from the lattice's own spots. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SpawnGameTests {
    private SpawnGameTests() {}

    /** The ground's first open block at (x, z), the chunk generated first. */
    private static BlockPos ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    /** An XP Altar and an Ender Relay spawned 240 blocks off stand where they were put. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void spawnBuildsAtTheSpot(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            var src = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            var dispatcher = level.getServer().getCommands().getDispatcher();
            BlockPos o = h.absolutePos(BlockPos.ZERO);
            BlockPos altar = ground(level, o.getX() + 240, o.getZ() - 240);
            dispatcher.execute("endoverhaul spawn xp_altar " + altar.getX() + " " + altar.getY() + " " + altar.getZ() + " chapel", src);
            boolean found = false;
            for (BlockPos q : BlockPos.betweenClosed(altar.offset(-11, -1, -11), altar.offset(11, 8, 11)))
                if (level.getBlockState(q).is(ModRift.XP_ALTAR.get())) found = true;
            h.assertTrue(found, "no XP Altar round " + altar);
            h.assertTrue(!level.getBlockState(altar.below()).isAir(), "no floor under the altar site at " + altar);
            BlockPos relay = ground(level, o.getX() - 240, o.getZ() - 240);
            dispatcher.execute("endoverhaul spawn endoverhaul:ender_relay " + relay.getX() + " " + relay.getY() + " " + relay.getZ(), src);
            h.assertTrue(level.getBlockState(relay).is(ModRelay.ENDER_RELAY.get()), "no Ender Relay at " + relay + ": " + level.getBlockState(relay));
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
    }

    /** Every listed structure, and a vanilla one by its own rules, spawns without throwing, each 400 blocks from the last. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void everySpawnablePlaces(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            var src = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            var dispatcher = level.getServer().getCommands().getDispatcher();
            BlockPos o = h.absolutePos(BlockPos.ZERO);
            int i = 0;
            java.util.List<String> ids = new java.util.ArrayList<>(SpawnStructures.spawnable());
            ids.add("minecraft:igloo");
            for (String id : ids) {
                BlockPos at = ground(level, o.getX() + 1200 + 400 * i, o.getZ() + 1200);
                i++;
                int n;
                try {
                    n = dispatcher.execute("endoverhaul spawn " + id + " " + at.getX() + " " + at.getY() + " " + at.getZ(), src);
                } catch (Exception e) {
                    throw new IllegalStateException(id + " failed: " + e, e);
                }
                h.assertTrue(n >= 1, id + " placed no pieces");
            }
            boolean refused = false;
            try {
                dispatcher.execute("endoverhaul spawn xp_altar ~ ~ ~ nonsense", src);
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                refused = true;
            }
            h.assertTrue(refused, "an unknown variant was accepted");
            h.assertTrue(dispatcher.execute("endoverhaul spawn", src) == ids.size() - 1, "the list does not offer every spawnable");
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
    }
}
