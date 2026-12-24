package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.lang.reflect.Field;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Falls that end in another dimension, by a player who moves as a client does; and the roar on the perch. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class TearsFallGameTests {
    private TearsFallGameTests() {}

    /** A player just made can't be hurt for three seconds, which would pass this test whatever the fall did. */
    private static void vulnerable(ServerPlayer p) {
        try {
            Field f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.invulnerableTime = 0;
    }

    private static Object waiting(ServerPlayer p, String field) {
        try {
            Field f = ServerGamePacketListenerImpl.class.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(p.connection);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The client's answer to a teleport, if it was sent one. */
    private static void answer(ServerPlayer p) {
        if (waiting(p, "awaitingPositionFromClient") != null)
            p.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket((int) waiting(p, "awaitingTeleport")));
        p.hasChangedDimension();
    }

    private static void step(ServerPlayer p, double dy, boolean ground) {
        p.connection.handleMovePlayer(new ServerboundMovePlayerPacket.Pos(p.getX(), p.getY() + dy, p.getZ(), ground));
    }

    /**
     * A player falls 100 blocks in the End into tears laid under them; {@code atTheEnd} then does what sends them off.
     * Out in the other dimension they land on the ground, and must not be hurt.
     */
    private static void fallsAndLives(GameTestHelper h, boolean intoTears, Consumer<ServerPlayer> atTheEnd) {
        ServerLevel ow = h.getLevel(), end = ow.getServer().getLevel(Level.END);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        BlockPos here = h.absolutePos(new BlockPos(2, 0, 2));
        BlockPos pool = new BlockPos(here.getX(), 120, here.getZ());
        // a player within a block or so of a chunk that isn't there doesn't count its fall (Entity.touchingUnloadedChunk)
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) end.getChunk(pool.offset(dx, 0, dz));
        for (BlockPos q : BlockPos.betweenClosed(pool.offset(-1, -5, -1), pool.offset(1, 105, 1)))
            end.setBlock(q, intoTears && q.getY() <= pool.getY() && q.getY() > pool.getY() - 4 ? ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        // a player counts no fall while a chunk within two blocks of them isn't loaded, and the test's spot may lie at a chunk's edge
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) end.getChunk(pool.offset(dx, 0, dz));
        p.teleportTo(end, pool.getX() + 0.5, pool.getY() + 101, pool.getZ() + 0.5, 0, 0);
        answer(p);
        vulnerable(p);
        float whole = p.getHealth(), fell = 0;
        for (int i = 0; i < 26 && p.level() == end && p.getY() > pool.getY() + (intoTears ? -1 : 6); i++) {
            fell = p.fallDistance;
            step(p, -3.9, false);
        }
        h.assertTrue(fell > 80, "the player did not fall: " + fell);
        atTheEnd.accept(p);
        int[] landed = {0};
        h.succeedWhen(() -> {
            h.assertTrue(p.level() == ow, "still in " + p.level().dimension().location() + " at " + p.position());
            if (landed[0] == 0) // out of the End: its tears go, whatever becomes of the test
                for (BlockPos q : BlockPos.betweenClosed(pool.offset(-1, -5, -1), pool.offset(1, 0, 1))) end.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            answer(p);
            vulnerable(p);
            step(p, -0.05, true);
            step(p, 0, true);
            h.assertTrue(p.isAlive() && p.getHealth() >= whole, "the fall came along: " + p.getHealth() + " of " + whole + " left, " + p.fallDistance + " fallen");
            h.assertTrue(++landed[0] >= 5, "waiting a few steps");
            ow.getServer().getPlayerList().remove(p);
        });
    }

    /** Off an island and into the sea: the player comes out in the Overworld, not dead (what the guide promises). */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void fallingIntoTheTearsBringsYouHomeUnhurt(GameTestHelper h) {
        fallsAndLives(h, true, p -> {});
    }

    /** A Bottle of Void Tears drunk in the middle of a fall, a panic escape, leaves the fall behind. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aBottleOfTearsDrunkInAFallLeavesTheFallBehind(GameTestHelper h) {
        fallsAndLives(h, false, p -> ModItems.VOID_TEARS_BOTTLE.get().getDefaultInstance().finishUsingItem(p.level(), p));
    }

    /** So does the Phase potion, down to the Overworld. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aPhasePotionDrunkInAFallLeavesTheFallBehind(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        fallsAndLives(h, false, p -> {
            h.assertTrue(io.github.rowena151.endoverhaul.effect.DimensionalPhaseEffect.shift(end, p, -1, 1.0), "the potion fizzled in the End");
        });
    }

    /** The phase before the breath ticks forty times on a client; the dragon roars on the first, and again the next time it sits down to breathe. */
    @GameTest(template = "empty5")
    public static void theDragonRoarsOnceBeforeItBreathes(GameTestHelper h) {
        int[] roars = {0};
        var d = new io.github.rowena151.endoverhaul.dragon.ClusterDragon(ModDragon.CLUSTER_DRAGON.get(), h.getLevel()) {
            @Override
            public void roarOnPerch() {
                roars[0]++;
                super.roarOnPerch();
            }
        };
        d.moveTo(h.absoluteVec(new Vec3(2, 2, 2)));
        var phase = d.getPhaseManager().getPhase(EnderDragonPhase.SITTING_ATTACKING);
        for (int breath = 1; breath <= 2; breath++) {
            phase.begin();
            for (int i = 0; i < 40; i++) phase.doClientTick();
            h.assertTrue(roars[0] == breath, "after " + breath + " breaths it had roared " + roars[0] + " times");
        }
        h.succeed();
    }
}
