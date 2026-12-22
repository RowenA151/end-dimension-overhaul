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
 * (client.LatticeSkyRenderer). {@code stars}: the Fixed Stars, three ints each (End x, z, a LatticeRoad state: whether the traveller may come out there). Sent when it changes.
 */
public record LatticeView(double x, double z, int entryX, int entryZ, boolean hasAim, int aimX, int aimZ, int[] gates, LatticeSky.Params sky,
        int[] wells, byte[] signs, String place, boolean toWell, boolean canDivert, LatticeSky.WellLook look, int aimLinks, int[] stars, LatticeSky.StarLook starLook)
        implements CustomPacketPayload {
    /** Most gates one view carries. */
    public static final int MAX_GATES = 4096;
    /** Most passing wells (w5 B) and far-end signs one view carries. */
    public static final int MAX_WELLS = 64, MAX_STARS = 64, MAX_SIGNS = 8, MAX_PLACE = 128;
    public static final LatticeView NONE = new LatticeView(0, 0, 0, 0, false, 0, 0, new int[0], LatticeSky.Params.DEFAULT);

    public LatticeView(double x, double z, int entryX, int entryZ, boolean hasAim, int aimX, int aimZ, int[] gates, LatticeSky.Params sky) {
        this(x, z, entryX, entryZ, hasAim, aimX, aimZ, gates, sky, new int[0], new byte[0], "", false, false, LatticeSky.WellLook.DEFAULT, -1, new int[0], LatticeSky.StarLook.DEFAULT);
    }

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
        int w = Math.min(v.wells().length / 2, MAX_WELLS);
        buf.writeVarInt(w);
        for (int i = 0; i < 2 * w; i++) buf.writeInt(v.wells()[i]);
        int sg = Math.min(v.signs().length, MAX_SIGNS);
        buf.writeVarInt(sg);
        for (int i = 0; i < sg; i++) buf.writeByte(v.signs()[i]);
        buf.writeUtf(v.place().length() > MAX_PLACE ? "" : v.place(), MAX_PLACE);
        buf.writeBoolean(v.toWell());
        buf.writeBoolean(v.canDivert());
        LatticeSky.WellLook l = v.look();
        buf.writeDouble(l.scale());
        buf.writeVarInt(l.minStars());
        buf.writeVarInt(l.maxStars());
        buf.writeDouble(l.band());
        buf.writeDouble(l.range());
        buf.writeDouble(l.cone());
        buf.writeVarInt(v.aimLinks() + 1);
        int st = Math.min(v.stars().length / 3, MAX_STARS);
        buf.writeVarInt(st);
        for (int i = 0; i < 3 * st; i++) buf.writeInt(v.stars()[i]);
        buf.writeDouble(v.starLook().height());
        buf.writeDouble(v.starLook().spread());
        buf.writeDouble(v.starLook().size());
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
        int w = buf.readVarInt();
        if (w < 0 || w > MAX_WELLS) throw new IllegalArgumentException("Too many passing wells in one view: " + w);
        int[] wells = new int[w * 2];
        for (int i = 0; i < wells.length; i++) wells[i] = buf.readInt();
        int sg = buf.readVarInt();
        if (sg < 0 || sg > MAX_SIGNS) throw new IllegalArgumentException("Too many signs in one view: " + sg);
        byte[] signs = new byte[sg];
        for (int i = 0; i < sg; i++) signs[i] = buf.readByte();
        String place = buf.readUtf(MAX_PLACE);
        boolean toWell = buf.readBoolean(), canDivert = buf.readBoolean();
        double scale = buf.readDouble();
        int wMin = Math.min(buf.readVarInt(), 16), wMax = Math.min(buf.readVarInt(), 16);
        double wBand = buf.readDouble(), wRange = buf.readDouble(), cone = buf.readDouble();
        int aimLinks = Math.min(buf.readVarInt(), 4096) - 1;
        int st = buf.readVarInt();
        if (st < 0 || st > MAX_STARS) throw new IllegalArgumentException("Too many Fixed Stars in one view: " + st);
        int[] stars = new int[st * 3];
        for (int i = 0; i < stars.length; i++) stars[i] = buf.readInt();
        var starLook = new LatticeSky.StarLook(buf.readDouble(), buf.readDouble(), buf.readDouble());
        return new LatticeView(x, z, ex, ez, aim, ax, az, gates, new LatticeSky.Params(band, size, apparent, minR, maxR, minS, maxS, mh, ms, mmin, mmax, field),
                wells, signs, place, toWell, canDivert, new LatticeSky.WellLook(scale, wMin, wMax, wBand, wRange, cone), aimLinks, stars, starLook);
    });

    /** Same sky as {@code o}: equal fields, gates compared by content. */
    public boolean same(LatticeView o) {
        return o != null && x == o.x && z == o.z && entryX == o.entryX && entryZ == o.entryZ && hasAim == o.hasAim && aimX == o.aimX && aimZ == o.aimZ
                && Arrays.equals(gates, o.gates) && sky.equals(o.sky) && Arrays.equals(wells, o.wells) && Arrays.equals(signs, o.signs)
                && place.equals(o.place) && toWell == o.toWell && canDivert == o.canDivert && look.equals(o.look) && aimLinks == o.aimLinks
                && Arrays.equals(stars, o.stars) && starLook.equals(o.starLook);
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
