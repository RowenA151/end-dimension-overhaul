package io.github.rowena151.endoverhaul.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;
import net.neoforged.testframework.gametest.GameTestPlayer;

/**
 * A survival player for game tests that behaves like a real one. Unlike {@code makeMockServerPlayerInLevel}'s it ticks by itself
 * (effects run out, held items are used, {@code PlayerTickEvent} fires), {@code isCreative()} tells the truth, it can be sent our
 * payloads, and it leaves the server when its test ends, passed or failed. As with any player, the server puts it back each tick
 * where its client last said it was, and there is no client: it neither falls nor walks, move it with {@code moveTo}.
 *
 * <p>Only {@code runGameTestServer} has NeoForge's test framework. Its types stay inside this class, so that the test classes
 * still load in the other runs; a test that uses it can't be run there with {@code /test}.
 */
final class TestPlayers {
    private TestPlayers() {}

    /** At {@code at} in the test's own coordinates, looking along +x. */
    static ServerPlayer survivor(GameTestHelper h, Vec3 at) {
        ServerPlayer p = new ExtendedGameTestHelper(h.testInfo).makeTickingMockServerPlayerInLevel(GameType.SURVIVAL);
        Vec3 to = h.absoluteVec(at);
        p.moveTo(to.x, to.y, to.z);
        p.setYRot(-90);
        p.setYHeadRot(-90);
        p.connection.resetPosition();
        return p;
    }

    /** The payloads of this kind that {@code p} (from {@link #survivor}) was sent so far, the oldest first. */
    static <T extends CustomPacketPayload> List<T> sent(ServerPlayer p, Class<T> kind) {
        return ((GameTestPlayer) p).getOutboundPayloads(kind).toList();
    }
}
