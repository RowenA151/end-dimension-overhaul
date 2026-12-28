package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.mixin.LivingEntityJumpingAccessor;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * An Upfall beam that lies on its side (Rowen, 2026-12-22: gravity lifts that "push you up or out to the boat"): it does
 * not flip whoever is in it, it carries them along the way its crystal points, holds them to the middle of the beam and
 * slows them to a drift at its far end, so they always come down where it was aimed. The beam in a tower's shaft is
 * another: it stops at every floor ({@link Shaft}). Only players on their own feet; an
 * Elytra or creative flight goes through it.
 *
 * <p>A player's own client moves them, so the server tells it of the beam it is near ({@link Near}) and the client does
 * the pushing; the server minds the fall and the floating.
 */
public final class Push {
    private Push() {}

    /** This client left its world: the beams it knew are of no other. */
    public static void forget() {
        clientBeams = List.of();
        rider = null;
    }

    /** How near a beam a player is told of it, so their client has it before they are in it. */
    private static final double TELL = 12, TELL_SHAFT = 32;
    /** How often a client that never used the keys in a shaft is told of them. */
    private static final int HINTS = 3;
    /** Fastest a carried player is drawn back to the middle, and the share of the full speed they gain each tick. */
    private static final double CENTER_MAX = 0.35, GAIN = 0.12;

    /** A beam: its crystal's middle, the way it runs, its radius and its length. */
    public record Beam(BlockPos pos, Direction way, float radius, float length) {
        static final StreamCodec<RegistryFriendlyByteBuf, Beam> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Beam::pos, Direction.STREAM_CODEC, Beam::way,
                ByteBufCodecs.FLOAT, Beam::radius, ByteBufCodecs.FLOAT, Beam::length, Beam::new);

        /** Whether it stands in a tower's shaft and sets riders down at its floors ({@link Shaft}). */
        public boolean shaft() {
            return way == Direction.UP;
        }

        boolean holds(Vec3 at) {
            Vec3 d = at.subtract(Vec3.atCenterOf(pos));
            return FlipMath.inField(d.x, d.y, d.z, way.getStepX(), way.getStepY(), way.getStepZ(), radius, length, 0);
        }
    }

    /** The beams a player is in or near. */
    public record Near(List<Beam> beams) implements CustomPacketPayload {
        public static final Type<Near> TYPE = new Type<>(EndOverhaul.id("push_beam"));
        static final StreamCodec<RegistryFriendlyByteBuf, Near> STREAM_CODEC = StreamCodec.composite(Beam.CODEC.apply(ByteBufCodecs.list(16)), Near::beams, Near::new);

        @Override
        public Type<Near> type() {
            return TYPE;
        }
    }

    /** What each player was last told (server thread). */
    private static final Map<UUID, List<Beam>> TOLD = new HashMap<>();
    /** The beams this client's own player is near. */
    private static List<Beam> clientBeams = List.of();
    /** This client's own player in a shaft's beam, if they are in one. */
    @Nullable
    private static Shaft.Rider rider;
    /** How often this client was told of the keys. */
    private static int hints;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Near.TYPE, Near.STREAM_CODEC, (payload, ctx) -> clientBeams = payload.beams()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> TOLD.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> TOLD.remove(e.getEntity().getUUID()));
        // held at a floor one stands: Jump is the beam's key then, and opens no wings
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (rider != null && rider.stands() && e.getEntity() instanceof Player p && p.isLocalPlayer()) p.setOnGround(true);
        });
    }

    /** Whether the crystal {@code s} carries players along its beam rather than flipping what is in it. */
    public static boolean pushes(BlockState s) {
        return shaft(s) || s.getValue(UpfallClusterBlock.SPAN) > 0 && s.getValue(UpfallClusterBlock.FACING).getAxis().isHorizontal();
    }

    /** Whether the crystal {@code s} holds the beam in a tower's shaft ({@link Shaft}). */
    public static boolean shaft(BlockState s) {
        return s.getValue(UpfallClusterBlock.SHAFT) && s.getValue(UpfallClusterBlock.SPAN) > 0 && s.getValue(UpfallClusterBlock.FACING) == Direction.UP;
    }

    /** Whether {@code e} can be carried: a player on their own feet, or falling. */
    static boolean takes(LivingEntity e) {
        return e instanceof Player p && !p.isSpectator() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger();
    }

    /** Tells {@code p}'s client of the beams it is near, when those changed. */
    static void tell(ServerPlayer p, List<Beam> near) {
        if (p.connection == null || !p.connection.hasChannel(Near.TYPE)) return;
        List<Beam> was = near.isEmpty() ? TOLD.remove(p.getUUID()) : TOLD.put(p.getUUID(), near);
        if (!(was == null ? List.of() : was).equals(near)) PacketDistributor.sendToPlayer(p, new Near(near));
    }

    /** How near a beam someone is told of it: one in a shaft from further off, as it is drawn as well. */
    static double tellWithin(boolean shaft) {
        return shaft ? TELL_SHAFT : TELL;
    }

    /** The beams this client's own player is near, for drawing them. */
    public static List<Beam> near() {
        return clientBeams;
    }

    /** One tick of {@code e}'s motion on the side that moves it; false: no beam has it. */
    static boolean carry(LivingEntity e) {
        if (!e.level().isClientSide || clientBeams.isEmpty() && rider == null || !e.isControlledByLocalInstance() || !(e instanceof Player p) || !p.isLocalPlayer()) return false;
        if (!takes(e)) {
            rider = null;
            return false;
        }
        for (Beam b : clientBeams) {
            if (b.shaft() || !b.holds(e.position())) continue;
            rider = null;
            e.setDeltaMovement(motion(b, e.position(), e.getDeltaMovement()));
            e.resetFallDistance();
            return true;
        }
        return ride(p);
    }

    /** One tick in a tower's shaft. */
    private static boolean ride(Player p) {
        Beam in = null;
        for (Beam b : clientBeams) {
            if (!b.shaft()) continue;
            boolean same = rider != null && rider.crystal.equals(b.pos());
            Shaft.Rider r = same ? rider : new Shaft.Rider(b.pos(), b.pos().getY() + b.length());
            if (!r.in(p.getX() - b.pos().getX() - 0.5, p.getY(), p.getZ() - b.pos().getZ() - 0.5, b.radius())) continue;
            in = b;
            if (same) break; // whoever is in one stays in it
        }
        if (in == null) {
            rider = null;
            return false;
        }
        if (rider == null || !rider.crystal.equals(in.pos())) rider = new Shaft.Rider(in.pos(), in.pos().getY() + in.length());
        long now = p.level().getGameTime();
        if (rider.looked == Long.MIN_VALUE || now - rider.looked >= 10) {
            rider.stops = Shaft.stops(p.level(), in.pos(), Math.round(in.length()));
            rider.looked = now;
        }
        Vec3 v = rider.step(p.getX() - in.pos().getX() - 0.5, p.getY(), p.getZ() - in.pos().getZ() - 0.5, p.getDeltaMovement(),
                ((LivingEntityJumpingAccessor) p).endoverhaul$jumping(), p.isShiftKeyDown());
        if (rider.left) p.playSound(ModSounds.SHAFT_RIDE.get(), 0.5F, 1);
        if (rider.steered) hints = HINTS;
        else if (rider.arrived && rider.mode == Shaft.Mode.HELD && hints < HINTS) {
            hints++;
            p.displayClientMessage(Component.translatable("message.endoverhaul.shaft", Component.keybind("key.jump"), Component.keybind("key.sneak")), true);
        }
        if (v == null) return false;
        p.setDeltaMovement(v);
        p.resetFallDistance();
        if (rider.mode == Shaft.Mode.HELD) p.setOnGround(true);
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
