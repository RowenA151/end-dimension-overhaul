package io.github.rowena151.endoverhaul.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/** A real player on a ticking server with nobody behind it, for the smoke checks that take many ticks. Call {@link #tick} every tick. */
final class FakeGuest {
    final ServerPlayer player;
    private final EmbeddedChannel wire;

    FakeGuest(MinecraftServer server, ServerLevel level, String name, GameType mode) {
        // a client that sees as far as the server lets it (the default one asks for 2 chunks)
        var sees = new ClientInformation("en_us", 12, ChatVisiblity.FULL, true, 0, Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new CommonListenerCookie(new GameProfile(UUID.randomUUID(), name), 0, sees, false);
        player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        var conn = new Connection(PacketFlow.SERVERBOUND);
        wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, player, cookie);
        player.setGameMode(mode);
    }

    /** What its client's packets would do: it ticks, and has read all it was sent. */
    void tick() {
        wire.releaseOutbound();
        player.doTick();
        player.connection.chunkSender.onChunkBatchReceivedByClient(64);
    }

    /** Only throws away what it was sent (it has left). */
    void drain() {
        wire.releaseOutbound();
    }

    void put(double x, double y, double z) {
        player.moveTo(x, y, z);
        player.setDeltaMovement(0, 0, 0);
        player.serverLevel().getChunkSource().move(player);
    }
}
