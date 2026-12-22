package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mixin.ChunkMapHoldersInvoker;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Do the chunks a player leaves behind leave the heap? {@code ./gradlew runSmokeTest -PsmokeOnly=leakwalk} (about 4
 * minutes): a player flies {@link #LEGS} legs of {@link #LEG} chunks over fresh End on a server that ticks as usual, and
 * after each leg a full collection counts the chunk sections in memory against those the chunk maps still hold, and the chunks held against those held before the first leg. The smoke
 * test itself can't tell: it runs inside one server tick. Fails if more than a leg's worth stays behind.
 */
final class ChunkLeakWalk {
    private static final int LEG = 50, LEGS = 5, SETTLE = 300, FROM = 1500;
    /** A leg's strip is at least the 9 chunks across the view distance the smoke server runs with. */
    private static final int STRIP = LEG * 9;
    private static final String SECTION = "net.minecraft.world.level.chunk.LevelChunkSection";

    private final MinecraftServer server;
    private final ServerLevel end;
    private final EmbeddedChannel wire;
    private final ServerPlayer walker;
    private final Runnable passed;
    private int leg, step, stalled, wait = SETTLE;
    /** Chunks held before the first leg, or -1 until then. */
    private long atFirst = -1;
    private long worst;
    private boolean over;

    private ChunkLeakWalk(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        // a client that sees as far as the server lets it (the default one asks for 2 chunks)
        var sees = new net.minecraft.server.level.ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 0,
                net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new net.minecraft.server.network.CommonListenerCookie(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "leak_walker"), 0, sees, false);
        walker = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, walker, cookie);
        walker.setGameMode(GameType.CREATIVE);
        walker.getAbilities().flying = true;
        walker.teleportTo(end, (FROM << 4) + 8, 200, (FROM << 4) + 8, 0, 0);
        walker.hasChangedDimension();
    }

    static void start(MinecraftServer server, Runnable passed) {
        ChunkLeakWalk w = new ChunkLeakWalk(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
    }

    private void tick() {
        if (over) return;
        wire.releaseOutbound(); // no client reads them
        if (leg <= LEGS) {
            walker.doTick();
            walker.connection.chunkSender.onChunkBatchReceivedByClient(64);
        }
        if (wait > 0) {
            if (--wait == 0) measure();
            return;
        }
        // on to the next chunk as soon as the land round the one after it stands, so none is left half made on purpose
        ChunkPos at = new ChunkPos(FROM + (leg - 1) * LEG + step, FROM);
        if (end.getChunkSource().getChunkNow(at.x + 3, at.z) == null || end.getChunkSource().getChunkNow(at.x + 3, at.z + 3) == null) {
            if (++stalled > 1200) finish("no land came up ahead of the walker at chunk " + at + " for a minute");
            return;
        }
        stalled = 0;
        step++;
        walker.moveTo(((at.x + 1) << 4) + 8, 200, (at.z << 4) + 8);
        end.getChunkSource().move(walker);
        if (step == LEG) {
            step = 0;
            wait = SETTLE;
        }
    }

    private void measure() {
        long held = 0, chunks = 0;
        for (ServerLevel l : server.getAllLevels()) {
            var map = (ChunkMapHoldersInvoker) l.getChunkSource().chunkMap;
            var all = new java.util.ArrayList<net.minecraft.server.level.ChunkHolder>(map.endoverhaul$pendingUnloads().values());
            map.endoverhaul$getChunks().forEach(all::add);
            for (var h : all) {
                var c = h.getLatestChunk();
                if (c == null) continue;
                chunks++;
                held += c.getSectionsCount();
            }
        }
        System.gc();
        Map<String, Long> n = SmokeTest.histogram();
        if (!n.containsKey(SECTION)) {
            finish("could not count what is in memory");
            return;
        }
        long stray = n.get(SECTION) - held;
        String p = "net.minecraft.";
        EndOverhaul.LOGGER.info("LEAKWALK leg {}: {} chunks held ({} sections); in memory {} sections, so {} stray ({} chunks' worth); LevelChunk {} ProtoChunk {} ChunkHolder {} ItemEntity {}",
                leg, chunks, held, n.get(SECTION), stray, stray / 32, n.get(p + "world.level.chunk.LevelChunk"), n.get(p + "world.level.chunk.ProtoChunk"),
                n.get(p + "server.level.ChunkHolder"), n.get(p + "world.entity.item.ItemEntity"));
        worst = Math.max(worst, stray);
        if (atFirst < 0) atFirst = chunks;
        if (chunks > atFirst + STRIP) {
            finish("chunks left behind are never let go: " + chunks + " held, " + atFirst + " before the first leg");
            return;
        }
        if (leg == LEGS + 1) {
            finish(worst > STRIP * 32L ? "chunks left behind stay in memory" : null);
            return;
        }
        if (leg == LEGS) { // then with nobody there
            server.getPlayerList().remove(walker);
            wait = SETTLE * 2;
        }
        leg++;
    }

    private void finish(String wrong) {
        over = true;
        if (wrong == null) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: leakwalk: at most {} chunks' worth of sections left behind over {} blocks", worst / 32, LEGS * LEG * 16);
        } else {
            EndOverhaul.LOGGER.error("SMOKE FAIL: leakwalk: {}", wrong);
        }
        server.halt(false);
    }
}
