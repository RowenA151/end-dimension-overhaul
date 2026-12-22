package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * An Upfall beam that lies on its side (Rowen, 2026-12-22: gravity lifts that "push you up or out to the boat"): it does
 * not flip whoever is in it, it carries them along the way its crystal points, holds them to the middle of the beam and
 * slows them to a drift at its far end, so they always come down where it was aimed. Only players on their own feet; an
 * Elytra or creative flight goes through it.
 *
 * <p>A player's own client moves them, so the server tells it of the beam it is near ({@link Near}) and the client does
 * the pushing; the server minds the fall and the floating.
 */
public final class Push {
    private Push() {}

    /** This client left its world: the beam it knew is of no other. */
    public static void forget() {
        clientBeam = null;
    }

    /** How near a beam a player is told of it, so their client has it before they are in it. */
    private static final double TELL = 12;
    /** Fastest a carried player is drawn back to the middle, and the share of the full speed they gain each tick. */
    private static final double CENTER_MAX = 0.35, GAIN = 0.12;

    /** A beam: its crystal's middle, the way it runs, its radius and its length. */
    public record Beam(BlockPos pos, Direction way, float radius, float length) {
        static final StreamCodec<RegistryFriendlyByteBuf, Beam> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Beam::pos, Direction.STREAM_CODEC, Beam::way,
                ByteBufCodecs.FLOAT, Beam::radius, ByteBufCodecs.FLOAT, Beam::length, Beam::new);

        boolean holds(Vec3 at) {
            Vec3 d = at.subtract(Vec3.atCenterOf(pos));
            return FlipMath.inField(d.x, d.y, d.z, way.getStepX(), way.getStepY(), way.getStepZ(), radius, length, 0);
        }
    }

    /** The beam a player is in or near; empty: none. */
    public record Near(Optional<Beam> beam) implements CustomPacketPayload {
        public static final Type<Near> TYPE = new Type<>(EndOverhaul.id("push_beam"));
        static final StreamCodec<RegistryFriendlyByteBuf, Near> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(Beam.CODEC), Near::beam, Near::new);

        @Override
        public Type<Near> type() {
            return TYPE;
        }
    }

    /** What each player was last told (server thread). */
    private static final Map<UUID, Beam> TOLD = new HashMap<>();
    /** The beam this client's own player is near. */
    @Nullable
    private static Beam clientBeam;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Near.TYPE, Near.STREAM_CODEC, (payload, ctx) -> clientBeam = payload.beam().orElse(null)));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> TOLD.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> TOLD.remove(e.getEntity().getUUID()));
    }

    /** Whether the crystal {@code s} pushes along its beam rather than flipping what is in it. */
    public static boolean pushes(BlockState s) {
        return s.getValue(UpfallClusterBlock.SPAN) > 0 && s.getValue(UpfallClusterBlock.FACING).getAxis().isHorizontal();
    }

    /** Whether {@code e} can be carried: a player on their own feet, or falling. */
    static boolean takes(LivingEntity e) {
        return e instanceof Player p && !p.isSpectator() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger();
    }

    /** Tells {@code p}'s client of the beam it is near, when that changed. */
    static void tell(ServerPlayer p, @Nullable Beam near) {
        if (p.connection == null || !p.connection.hasChannel(Near.TYPE)) return;
        Beam was = near == null ? TOLD.remove(p.getUUID()) : TOLD.put(p.getUUID(), near);
        if (!java.util.Objects.equals(was, near)) PacketDistributor.sendToPlayer(p, new Near(Optional.ofNullable(near)));
    }

    static double tellWithin() {
        return TELL;
    }

    /** One tick of {@code e}'s motion on the side that moves it; false: no beam has it. */
    static boolean carry(LivingEntity e) {
        Beam b = clientBeam;
        if (b == null || !e.level().isClientSide || !e.isControlledByLocalInstance() || !takes(e) || !b.holds(e.position())) return false;
        e.setDeltaMovement(motion(b, e.position(), e.getDeltaMovement()));
        e.resetFallDistance();
        return true;
    }

    /** The speed the beam {@code b} gives whoever is at {@code at} with speed {@code v}. Public for tests. */
    public static Vec3 motion(Beam b, Vec3 at, Vec3 v) {
        Vec3 way = Vec3.atLowerCornerOf(b.way().getNormal()), d = at.subtract(Vec3.atCenterOf(b.pos()));
        double along = d.dot(way), off = Math.max(0, b.length() - along);
        double want = FlipMath.push(off, GravityConfig.pushSpeed()), now = v.dot(way);
        double speed = now < want ? Math.min(want, now + GravityConfig.pushSpeed() * GAIN) : want;
        Vec3 back = way.scale(along).subtract(d).scale(GravityConfig.pushCentering());
        if (back.length() > CENTER_MAX) back = back.normalize().scale(CENTER_MAX);
        return way.scale(speed).add(back);
    }
}
