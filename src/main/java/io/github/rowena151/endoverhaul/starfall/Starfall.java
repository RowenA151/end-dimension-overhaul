package io.github.rowena151.endoverhaul.starfall;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.StarfallConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModStarfall;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Starfall, the End's rare weather (Rowen 2026-12-22, docs/11): for a few minutes stars streak over the whole End, and
 * now and then one comes down near each player ({@link FallingStar}), through every layer it finds open. When it comes is
 * {@link StarfallMath}'s; this tells the players of it and lets the stars fall. Server thread only.
 */
public final class Starfall {
    private Starfall() {}

    /** A layer of the End, by height: what a star leaves goes by it. */
    public enum Layer {
        DEEP, ISLANDS, SKY;

        public static Layer at(double y) {
            return y < StarfallConfig.deepBelow() ? DEEP : y < SkyConfig.biomeBottom() ? ISLANDS : SKY;
        }
    }

    /** One brought on by the command, until it is over or the server stops. */
    @Nullable
    private static StarfallMath.Shower forced;
    /** The Starfall that was called off by the command: the one of the seed's that is not to go on. */
    private static long stopped = Long.MIN_VALUE;
    private static final Map<UUID, Long> nextStar = new HashMap<>();
    private static final Map<UUID, Sync> sent = new HashMap<>();

    /** What a client is told: from when to when it rains stars ({@code until} 0: it does not). */
    public record Sync(long start, long until) implements CustomPacketPayload {
        public static final Sync NONE = new Sync(0, 0);
        public static final Type<Sync> TYPE = new Type<>(EndOverhaul.id("starfall"));
        public static final StreamCodec<FriendlyByteBuf, Sync> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeLong(p.start());
            buf.writeLong(p.until());
        }, buf -> new Sync(buf.readLong(), buf.readLong()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: the last word from the server. Plain data, no client classes. */
    public static volatile Sync client = Sync.NONE;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional().playToClient(Sync.TYPE, Sync.STREAM_CODEC, (payload, ctx) -> client = payload));
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            sent.remove(e.getEntity().getUUID());
            nextStar.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            forced = null;
            stopped = Long.MIN_VALUE;
            sent.clear();
            nextStar.clear();
        });
    }

    /** The Starfall under way in {@code end}, or null. */
    @Nullable
    public static StarfallMath.Shower now(ServerLevel end) {
        long now = end.getGameTime();
        if (forced != null && forced.on(now)) return forced;
        if (!StarfallConfig.enabled()) return null;
        StarfallMath.Shower s = StarfallMath.at(end.getSeed(), now, StarfallConfig.params());
        return s == null || s.start() == stopped ? null : s;
    }

    /** Brings one on now, for {@code ticks}. */
    public static void start(ServerLevel end, int ticks) {
        forced = new StarfallMath.Shower(end.getGameTime(), end.getGameTime() + ticks);
        tell(end);
    }

    /** Ends the one under way; false if there is none. */
    public static boolean stop(ServerLevel end) {
        if (now(end) == null) return false;
        forced = null;
        StarfallMath.Shower own = now(end);
        if (own != null) stopped = own.start();
        tell(end);
        return true;
    }

    private static void tick(ServerLevel end) {
        long now = end.getGameTime();
        if (now % 20 == 0) tell(end);
        if (now(end) == null) {
            nextStar.clear();
            return;
        }
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Long at = nextStar.get(p.getUUID());
            if (at == null || now >= at) nextStar.put(p.getUUID(), now + end.random.nextIntBetweenInclusive(StarfallConfig.gapMin(), StarfallConfig.gapMax()));
            if (at != null && now >= at) dropNear(end, p.position());
        }
    }

    private static void tell(ServerLevel end) {
        StarfallMath.Shower s = now(end);
        Sync here = s == null ? Sync.NONE : new Sync(s.start(), s.until());
        for (ServerPlayer p : end.getServer().getPlayerList().getPlayers()) {
            Sync say = p.level() == end ? here : Sync.NONE;
            if (say.equals(sent.getOrDefault(p.getUUID(), Sync.NONE)) || p.connection == null || !p.connection.hasChannel(Sync.TYPE)) continue;
            sent.put(p.getUUID(), say);
            PacketDistributor.sendToPlayer(p, say);
        }
    }

    /** Where a star that sets out from {@code from} for {@code to} is stopped, or null: it falls into the void. */
    @Nullable
    private static Vec3 landing(ServerLevel end, Vec3 from, Vec3 to) {
        HitResult hit = end.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || !end.getFluidState(BlockPos.containing(hit.getLocation().subtract(0, 0.05, 0))).isEmpty() ? null : hit.getLocation();
    }

    /**
     * Lets a star fall near {@code p}: mostly to ground at that height, else ({@code strayChance}, or if there is none) wherever
     * it comes down. Null if no chunk near ticks.
     */
    @Nullable
    public static FallingStar dropNear(ServerLevel end, Vec3 p) {
        RandomSource r = end.random;
        double top = Math.min(StarfallConfig.top(), end.getMaxBuildHeight() - 2), bottom = end.getMinBuildHeight();
        boolean stray = r.nextDouble() < StarfallConfig.stray();
        Layer mine = Layer.at(p.y);
        Vec3[] pick = null;
        int best = -1;
        for (int i = 0; i < 12 && best < 2; i++) {
            Vec3 from = around(r, p, top), to = around(r, p, bottom);
            if (!end.isPositionEntityTicking(BlockPos.containing(from)) || !end.isPositionEntityTicking(BlockPos.containing(to))) continue;
            Vec3 at = landing(end, from, to);
            int worth = stray || at != null && Layer.at(at.y) == mine ? 2 : at != null ? 1 : 0;
            if (worth > best) {
                best = worth;
                pick = new Vec3[] {from, to};
            }
        }
        return pick == null ? null : drop(end, pick[0], pick[1]);
    }

    private static Vec3 around(RandomSource r, Vec3 p, double y) {
        double a = r.nextDouble() * Math.PI * 2, d = StarfallConfig.near() + r.nextDouble() * (StarfallConfig.far() - StarfallConfig.near());
        return new Vec3(p.x + Math.cos(a) * d, y, p.z + Math.sin(a) * d);
    }

    /** A star that sets out from {@code from} toward {@code to}. */
    public static FallingStar drop(ServerLevel level, Vec3 from, Vec3 to) {
        FallingStar s = new FallingStar(ModStarfall.FALLING_STAR.get(), level);
        s.moveTo(from.x, from.y, from.z, 0, 0);
        s.setDeltaMovement(to.subtract(from).normalize().scale(StarfallConfig.speed()));
        level.addFreshEntity(s);
        level.playSound(null, s, ModSounds.STARFALL_FALL.get(), net.minecraft.sounds.SoundSource.WEATHER, 12.0F, 0.9F + level.random.nextFloat() * 0.2F);
        return s;
    }
}
