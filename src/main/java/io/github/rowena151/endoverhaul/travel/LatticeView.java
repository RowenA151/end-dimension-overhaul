package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import java.util.Arrays;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What a traveller's sky needs: their virtual position, the gate they came in by, the gate they are aimed at, the
 * gates in sight (End x, z pairs) and the sky's config numbers. Plain data; the client draws it
 * (client.LatticeSkyRenderer). Sent when it changes.
 */
public record LatticeView(double x, double z, int entryX, int entryZ, boolean hasAim, int aimX, int aimZ, int[] gates, LatticeSky.Params sky)
        implements CustomPacketPayload {
    /** Most gates one view carries. */
    public static final int MAX_GATES = 4096;
    public static final LatticeView NONE = new LatticeView(0, 0, 0, 0, false, 0, 0, new int[0], LatticeSky.Params.DEFAULT);
    public static final Type<LatticeView> TYPE = new Type<>(EndOverhaul.id("lattice_view"));
    public static final StreamCodec<FriendlyByteBuf, LatticeView> STREAM_CODEC = StreamCodec.of((buf, v) -> {
        buf.writeDouble(v.x());
        buf.writeDouble(v.z());
        buf.writeInt(v.entryX());
        buf.writeInt(v.entryZ());
        buf.writeBoolean(v.hasAim());
        buf.writeInt(v.aimX());
        buf.writeInt(v.aimZ());
        int n = Math.min(v.gates().length / 2, MAX_GATES);
        buf.writeVarInt(n);
        for (int i = 0; i < 2 * n; i++) buf.writeInt(v.gates()[i]);
        LatticeSky.Params p = v.sky();
        for (double d : new double[] {p.band(), p.size(), p.apparent(), p.minRadius(), p.maxRadius(), p.markerHeight(), p.markerSize(), p.markerMin(), p.markerMax()})
            buf.writeDouble(d);
        buf.writeVarInt(p.minStars());
        buf.writeVarInt(p.maxStars());
        buf.writeVarInt(p.field());
    }, buf -> {
        double x = buf.readDouble(), z = buf.readDouble();
        int ex = buf.readInt(), ez = buf.readInt();
        boolean aim = buf.readBoolean();
        int ax = buf.readInt(), az = buf.readInt();
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_GATES) throw new IllegalArgumentException("Too many constellations in one view: " + n);
        int[] gates = new int[n * 2];
        for (int i = 0; i < gates.length; i++) gates[i] = buf.readInt();
        double band = buf.readDouble(), size = buf.readDouble(), apparent = buf.readDouble(), minR = buf.readDouble(), maxR = buf.readDouble(),
                mh = buf.readDouble(), ms = buf.readDouble(), mmin = buf.readDouble(), mmax = buf.readDouble();
        int minS = Math.min(buf.readVarInt(), 16), maxS = Math.min(buf.readVarInt(), 16), field = Math.min(buf.readVarInt(), 5000);
        return new LatticeView(x, z, ex, ez, aim, ax, az, gates, new LatticeSky.Params(band, size, apparent, minR, maxR, minS, maxS, mh, ms, mmin, mmax, field));
    });

    /** Same sky as {@code o}: equal fields, gates compared by content. */
    public boolean same(LatticeView o) {
        return o != null && x == o.x && z == o.z && entryX == o.entryX && entryZ == o.entryZ && hasAim == o.hasAim && aimX == o.aimX && aimZ == o.aimZ
                && Arrays.equals(gates, o.gates) && sky.equals(o.sky);
    }

    /** On the client: the latest view (NONE outside the Lattice), the one before it, and the game time it came. */
    public static volatile LatticeView client = NONE, previous = NONE;
    public static volatile long receivedAt;

    /** Client side, on arrival: keep the last one so the sky can glide between them rather than step at 20 Hz. */
    public static void receive(LatticeView v, long gameTime) {
        previous = client == NONE ? v : client;
        client = v;
        receivedAt = gameTime;
    }

    public static void clear() {
        client = NONE;
        previous = NONE;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
