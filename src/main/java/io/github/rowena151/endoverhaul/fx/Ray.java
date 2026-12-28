package io.github.rowena151.endoverhaul.fx;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * An attack that is a beam, a breath or a wave, shown as one from the moment it is let go (docs/THEME.md, Rowen 2026-12-28).
 * The server sends it on the tick it hits and never before; {@code client/RayView} draws it, apart from whoever sent it, so it
 * is there with them out of view.
 *
 * @param kind what it is, and with it what the numbers mean
 * @param by   who lets it go ({@link Source}), or -1
 * @param on   who it burns: its end stays on them while nothing comes between, or -1
 * @param from where it begins (while {@code by} is not to be seen)
 * @param to   where it ends
 * @param wide {@link Kind#GLARE}, {@link Kind#BREATH}: half its width; {@link Kind#ARM}, {@link Kind#GUST}: its whole width; {@link Kind#WAVE}: blocks a tick
 * @param high GLARE, BREATH: how far up {@code on} it burns, 0 to 1; ARM: how far from the middle it comes down; GUST, WAVE: its height
 * @param turn BREATH: how many solid blocks stop it; ARM: degrees a tick; WAVE: how far out it is as it is sent
 * @param hold ticks it stands whole, and {@code fade}: ticks it takes to thin out (WAVE runs until it is at {@code to})
 */
public record Ray(Kind kind, int by, int on, Vec3 from, Vec3 to, float wide, float high, float turn, int hold, int fade) implements CustomPacketPayload {
    public enum Kind {
        /** Light out of an Eye. */
        GLARE,
        /** A dragon's breath in one stream. */
        BREATH,
        /** Breath poured down and swept round over the ground; {@code to} is its far end as it starts. */
        ARM,
        /** An arena's pushing beam, along the floor. */
        GUST,
        /** An arena's pulse: a low wall running out from {@code from}, all round, as far as {@code to}. */
        WAVE
    }

    /** One whose beam leaves its body somewhere: both sides. */
    public interface Source {
        Vec3 raySource(float partialTick);
    }

    /** Whatever {@code by} is breathing or burning ends here. */
    public record Over(int by) implements CustomPacketPayload {
        public static final Type<Over> TYPE = new Type<>(EndOverhaul.id("ray_over"));
        public static final StreamCodec<FriendlyByteBuf, Over> STREAM_CODEC = StreamCodec.of((buf, p) -> buf.writeVarInt(p.by), buf -> new Over(buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static final Type<Ray> TYPE = new Type<>(EndOverhaul.id("ray"));
    public static final StreamCodec<FriendlyByteBuf, Ray> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeEnum(p.kind);
        buf.writeVarInt(p.by + 1);
        buf.writeVarInt(p.on + 1);
        buf.writeVec3(p.from);
        buf.writeVec3(p.to);
        buf.writeFloat(p.wide);
        buf.writeFloat(p.high);
        buf.writeFloat(p.turn);
        buf.writeVarInt(p.hold);
        buf.writeVarInt(p.fade);
    }, buf -> new Ray(buf.readEnum(Kind.class), buf.readVarInt() - 1, buf.readVarInt() - 1, buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
            buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** What the client does with them (set by client/RayView; plain data here, no client classes). */
    public static volatile Consumer<Ray> shown = r -> {};
    public static volatile Consumer<Over> over = o -> {};

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(TYPE, STREAM_CODEC, (p, ctx) -> shown.accept(p))
                .playToClient(Over.TYPE, Over.STREAM_CODEC, (p, ctx) -> over.accept(p)));
    }

    /** Lets it go: everyone within {@code look.rays.range} of any of it sees it. */
    public void send(ServerLevel level) {
        double range = LookConfig.RAY_RANGE.get() + (kind == Kind.ARM || kind == Kind.WAVE ? from.distanceTo(to) : 0);
        double[] a = {from.x, from.y, from.z}, b = kind == Kind.ARM || kind == Kind.WAVE ? a : new double[] {to.x, to.y, to.z};
        for (ServerPlayer p : level.players())
            if (RayMath.off(new double[] {p.getX(), p.getY(), p.getZ()}, a, b) <= range) tell(p, this);
    }

    /** Ends what {@code by} was letting go. */
    public static void end(ServerLevel level, Entity by) {
        Over o = new Over(by.getId());
        for (ServerPlayer p : level.players()) tell(p, o);
    }

    private static void tell(ServerPlayer p, CustomPacketPayload what) {
        if (p.connection != null && p.connection.hasChannel(what.type())) PacketDistributor.sendToPlayer(p, what);
    }

    /** Where the {@code many}th solid block on the way from {@code from} to {@code to} begins, or null when there are fewer: that many stop a breath. */
    @Nullable
    public static Vec3 stopped(Level level, Vec3 from, Vec3 to, int many) {
        Vec3 v = to.subtract(from);
        double len = v.length();
        if (len < 1.0E-3) return null;
        Set<BlockPos> seen = new HashSet<>();
        int solid = 0;
        for (double s = 0; s < len; s += 0.4) {
            Vec3 at = from.add(v.scale(s / len));
            BlockPos bp = BlockPos.containing(at);
            if (seen.add(bp) && !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty() && !DragonFightPlan.exposed(++solid, many)) return at;
        }
        return null;
    }
}
