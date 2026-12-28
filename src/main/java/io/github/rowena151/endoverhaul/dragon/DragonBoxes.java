package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Stance;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Where a dragon's hit boxes lie: on the parts of it that are drawn, pose by pose. Where each part is in each
 * {@link Stance} is measured from its model and its clips ({@code dragon_boxes/<model>.txt}, written and checked by
 * DragonBoxesTest); this eases from one pose to the next as its body does and turns, tips and lowers the boxes as the
 * renderer does the model. The server and every client work it out for themselves from what is synced anyway (its stance,
 * its flight, whom it watches), so nothing is sent and both have the same boxes. Pure maths (no Minecraft types).
 */
public final class DragonBoxes {
    /** Its boxes: vanilla's eight in vanilla's order, then its legs. */
    public enum Part { HEAD, NECK, BODY, TAIL_1, TAIL_2, TAIL_3, WING_RIGHT, WING_LEFT, FORE_RIGHT, FORE_LEFT, HIND_RIGHT, HIND_LEFT }

    private static final Part[] PARTS = Part.values();
    /** Vanilla's, which {@code EnderDragon} makes itself. */
    public static final int VANILLA = 8;
    /** x (to its right), y (up from its feet), z (ahead) of a box's middle, its width and its height, in blocks for a full-sized dragon. */
    static final int NUMBERS = 5;

    /** One pose at {@code at} seconds into a stance; those that {@code loop} it goes round in once it is through the others. */
    record Frame(float at, boolean loop, float[] row) {}

    private static final Map<String, Map<Stance, List<Frame>>> READ = new java.util.concurrent.ConcurrentHashMap<>();
    /** The share of what is left of the last pose that goes in a tick. */
    private static final float EASE = 0.3F;
    /** The head and the neck, which a look turns. */
    private static final int LOOKS = 2;
    /** A frame's numbers: every box's, then for the head and the neck how far ({@code x} right, {@code z} ahead) they are from what a look turns them round, and how much a look aside lifts them. */
    static final int ROW = PARTS.length * NUMBERS + LOOKS * 3;
    /** Its head turns and nods no further than this (anim/life/creatures/ClusterDragonLife). */
    public static final float LOOK_YAW = 70, LOOK_PITCH = 40;

    /** The look aside it was measured with, in degrees. */
    public static final float LOOK_ASIDE = 50;

    private final Map<Stance, List<Frame>> poses;
    private final float[] now = new float[ROW], want = new float[ROW], off = new float[ROW];
    private Stance stance;
    /** Seconds in it, and standing about at all. */
    private float in, idle, yaw, pitch;

    public DragonBoxes(boolean wild) {
        poses = read(wild ? "wild_dragon" : "cluster_dragon");
        lay(Stance.HANG, 0);
        System.arraycopy(want, 0, now, 0, now.length);
    }

    /**
     * One tick on: it is in {@code s}, and its head turns {@code lookYaw} degrees to its right and {@code lookPitch} down.
     */
    public void tick(Stance s, float lookYaw, float lookPitch) {
        boolean fresh = stance == null;
        boolean turned = s != stance;
        idle = idles(s) && (idles(stance) || s == stance) ? idle + 0.05F : 0;
        in = s == stance ? in + 0.05F : fresh || s == Stance.HANG && stance != Stance.FLY && stance != Stance.CHARGE ? round(s) : 0; // come upon already doing it; and it brakes only from its flight
        stance = s;
        if (s == Stance.WATCH) lay(Stance.PERCH, idle); // the same clip, gone on in
        else lay(s, s == Stance.PERCH ? idle : in);
        for (int i = 0; i < now.length; i++) {
            if (turned) off[i] = fresh ? 0 : now[i] - want[i];
            off[i] *= 1 - EASE;
            now[i] = want[i] + off[i];
        }
        float k = fresh ? 1 : EASE;
        yaw += (clamp(lookYaw, LOOK_YAW) - yaw) * k * 0.6F;
        pitch += (clamp(lookPitch, LOOK_PITCH) - pitch) * k * 0.6F;
    }

    /** Standing about: whatever it thinks of anybody, it goes on in the same clip. */
    private static boolean idles(Stance s) {
        return s == Stance.PERCH || s == Stance.WATCH || s == Stance.ROAR || s == Stance.BREATH;
    }

    /** Seconds into {@code s} by which it goes round. */
    private float round(Stance s) {
        List<Frame> f = poses.get(s);
        for (Frame a : f) if (a.loop) return a.at;
        return f.getLast().at;
    }

    private void lay(Stance s, float t) {
        List<Frame> f = poses.get(s);
        Frame last = f.getLast();
        if (t > last.at && last.loop) {
            float from = round(s);
            if (last.at > from) t = from + (t - from) % (last.at - from);
        }
        int i = 0;
        while (i < f.size() - 1 && f.get(i + 1).at <= t) i++;
        Frame a = f.get(i), b = f.get(Math.min(i + 1, f.size() - 1));
        float k = a == b ? 0 : clamp((t - a.at) / (b.at - a.at), 1);
        for (int n = 0; n < want.length; n++) want[n] = a.row[n] + (b.row[n] - a.row[n]) * k;
    }

    public float width(Part p) {
        return now[p.ordinal() * NUMBERS + 3];
    }

    public float height(Part p) {
        return now[p.ordinal() * NUMBERS + 4];
    }

    /**
     * The middle of {@code p}'s floor from where the dragon is, in the world's axes, as its renderer turns it:
     * {@code heading} its own yaw, {@code roll} and {@code tip} degrees (a positive tip lifts its nose), {@code drop} blocks lowered, drawn {@code scale} large.
     */
    public double[] at(Part p, double heading, double roll, double tip, double drop, double scale) {
        int i = p.ordinal() * NUMBERS;
        double x = now[i], y = now[i + 1], z = now[i + 2];
        if (p == Part.HEAD || p == Part.NECK) {
            int arm = PARTS.length * NUMBERS + p.ordinal() * 3;
            double ax = now[arm], az = now[arm + 1], a = Math.toRadians(yaw), b = Math.toRadians(pitch);
            y += now[arm + 2] * Math.abs(yaw) / LOOK_ASIDE - Math.sqrt(ax * ax + az * az) * Math.sin(b);
            ax *= Math.cos(b); // nodding draws it in
            az *= Math.cos(b);
            x += ax * Math.cos(a) + az * Math.sin(a) - now[arm];
            z += az * Math.cos(a) - ax * Math.sin(a) - now[arm + 1];
        }
        y -= drop;
        double t = Math.toRadians(tip), r = Math.toRadians(roll), h = Math.toRadians(heading);
        double y1 = y * Math.cos(t) + z * Math.sin(t), z1 = z * Math.cos(t) - y * Math.sin(t);
        double x2 = x * Math.cos(r) - y1 * Math.sin(r), y2 = x * Math.sin(r) + y1 * Math.cos(r);
        return new double[] {(x2 * Math.cos(h) + z1 * Math.sin(h)) * scale, (y2 - now[i + 4] / 2) * scale, (x2 * Math.sin(h) - z1 * Math.cos(h)) * scale};
    }

    private static float clamp(float v, float most) {
        return Math.max(-most, Math.min(most, v));
    }

    /** Every stance's frames for {@code model}. */
    static Map<Stance, List<Frame>> read(String model) {
        return READ.computeIfAbsent(model, m -> {
            Map<Stance, List<Frame>> out = new EnumMap<>(Stance.class);
            try (InputStream in = DragonBoxes.class.getResourceAsStream("/dragon_boxes/" + m + ".txt")) {
                if (in == null) throw new IOException("no dragon_boxes/" + m + ".txt");
                BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = lines.readLine()) != null; ) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] w = line.trim().split("[\\s|]+");
                    float[] boxes = new float[ROW];
                    for (int i = 0; i < boxes.length; i++) boxes[i] = Float.parseFloat(w[i + 2]);
                    boolean loop = w[1].endsWith("~");
                    out.computeIfAbsent(Stance.valueOf(w[0]), k -> new ArrayList<>()).add(new Frame(Float.parseFloat(loop ? w[1].substring(0, w[1].length() - 1) : w[1]), loop, boxes));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            for (Stance s : Stance.values()) if (!out.containsKey(s)) throw new IllegalStateException(m + " has no boxes for " + s + ", only " + Arrays.toString(out.keySet().toArray()));
            return out;
        });
    }
}
