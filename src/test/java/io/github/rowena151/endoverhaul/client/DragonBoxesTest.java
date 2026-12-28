package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Stance;
import io.github.rowena151.endoverhaul.dragon.DragonBoxes;
import io.github.rowena151.endoverhaul.dragon.DragonBoxes.Part;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/**
 * Both dragons go through their poses as the game draws them, with their boxes beside them: no leg, body, neck or head may be drawn outside them.
 * After a change to a dragon's model or clips, or a new stance, run {@code WRITE_DRAGON_BOXES=1 ./gradlew test --rerun --tests '*DragonBoxesTest'} to measure the
 * boxes again ({@code src/main/resources/dragon_boxes}), and once more without it.
 */
class DragonBoxesTest {
    /** Its small habits are left out: it does one now and then, standing about with nobody to fight. */
    private static final DragonMotion.Nature NATURE = new DragonMotion.Nature(2.0F, 1.45F, 16, 2.0F, List.of(), 100000);
    /** Blocks a corner may stand out of the boxes (a wing beat lifts and drops its body by as much), and the share of a part's corners that may stand out further. */
    private static final double SLACK = 0.3, STRAY = 0.12;
    /** No corner at all this far out. */
    private static final double MOST = 1.1;
    private static final List<Part> HIT = List.of(Part.HEAD, Part.NECK, Part.BODY, Part.FORE_RIGHT, Part.FORE_LEFT, Part.HIND_RIGHT, Part.HIND_LEFT);
    /** Stances that play a clip once: how long, and measured all the way through. */
    private static final Map<Stance, Float> ONCE = new EnumMap<>(Map.ofEntries(Map.entry(Stance.LAND, 2.6F), Map.entry(Stance.TAKEOFF, 3.4F), Map.entry(Stance.WAKE, 3.4F), Map.entry(Stance.REST, 4.8F), Map.entry(Stance.CRASH, 2.0F), Map.entry(Stance.REBORN, 4.0F), Map.entry(Stance.BREATH, 3.6F), Map.entry(Stance.ROAR, 2.6F), Map.entry(Stance.HANG, 2.0F), Map.entry(Stance.FLY, 1.6F),
            Map.entry(Stance.MAUL, 1.8F), Map.entry(Stance.SLAP, 2.2F), Map.entry(Stance.BUFFET, 2.0F)));
    /** Those that go round in a clip from their first moment (or once they are through the other): which. */
    private static final Map<Stance, String> ROUND = new EnumMap<>(Map.ofEntries(Map.entry(Stance.PERCH, "perch_idle"), Map.entry(Stance.LAND, "perch_idle"), Map.entry(Stance.CRASH, "alert"), Map.entry(Stance.WAKE, "perch_idle"), Map.entry(Stance.WATCH, "perch_idle"), Map.entry(Stance.ALERT, "alert"), Map.entry(Stance.WARN, "warn"), Map.entry(Stance.REST_WATCH, "rest_watch"), Map.entry(Stance.BREATH, "breath_hold"),
            Map.entry(Stance.MAUL, "alert"), Map.entry(Stance.SLAP, "alert"), Map.entry(Stance.BUFFET, "alert")));

    private static DragonMotion.Now now(float t, Stance s, float in) {
        float speed = switch (s) { case FLY -> 14; case CHARGE -> 20; case RAKE -> 24; case HANG -> 1; default -> 0; };
        boolean air = switch (s) { case FLY, HANG, CHARGE, TAKEOFF, RAKE, DEATH -> true; default -> false; };
        // it gathers way and brakes over half a second
        float was = switch (before(s)) { case FLY -> 14; case HANG -> 1; default -> 0; };
        if (s != before(s)) speed = was + (speed - was) * Math.min(1, in / 0.7F);
        return new DragonMotion.Now(t, 5, s, speed, s == Stance.CHARGE ? -12 : 0, 0, 0, 0, false, air, in, null);
    }

    private static Stance before(Stance s) {
        return switch (s) {
            case LAND, CRASH, REBORN, FLY, CHARGE, RAKE -> Stance.HANG;
            case HANG -> Stance.FLY;
            case WAKE -> Stance.REST;
            case MAUL, SLAP, BUFFET -> Stance.ALERT;
            default -> Stance.PERCH;
        };
    }

    @Test
    void theSovereign() throws Exception {
        check("cluster_dragon", false, 0.13F);
    }

    @Test
    void theRagwing() throws Exception {
        check("wild_dragon", true, 0.10F);
    }

    private void check(String model, boolean wild, float trunk) throws Exception {
        DragonFigure f = new DragonFigure(model, trunk);
        if (System.getenv("WRITE_DRAGON_BOXES") != null) {
            Files.writeString(DragonFigure.root().resolve("src/main/resources/dragon_boxes/" + model + ".txt"), measure(f));
            return;
        }
        List<String> out = new ArrayList<>();
        for (Stance s : Stance.values()) {
            if (s == Stance.DEATH) continue; // past being hit
            for (int look : new int[] {0, 60, -45}) if (look == 0 || s != Stance.REBORN && s != Stance.REST && s != Stance.WAKE) walk(f, new DragonBoxes(wild), s, look, look / 4, out);
        }
        assertTrue(out.isEmpty(), model + ":\n" + String.join("\n", out));
    }

    /** Five seconds of {@code s}, come to from the stance before it: what is drawn outside the boxes goes in {@code out}. */
    private void walk(DragonFigure f, DragonBoxes boxes, Stance s, float yaw, float pitch, List<String> out) {
        DragonMotion d = new DragonMotion(f.rig, f.clips::get, NATURE);
        Map<Part, int[]> stray = new EnumMap<>(Part.class);
        Map<Part, double[]> most = new EnumMap<>(Part.class);
        float t = 0;
        for (int tick = 0; tick < 160; tick++, t += 0.05F) {
            Stance is = tick < 60 ? before(s) : s;
            d.update(now(t, is, tick < 60 ? 60 : t - 3));
            boxes.tick(is, yaw, pitch);
            if (tick < 66 || tick % 3 != 0) continue; // a pose's first moments are on their way from the last
            f.pose(d.pose());
            f.look(yaw, pitch);
            for (var e : f.corners().entrySet()) {
                Part p = Part.valueOf(e.getKey().toUpperCase(Locale.ROOT));
                if (!HIT.contains(p)) continue;
                for (double heading : new double[] {0, 45, 70}) {
                    int[] n = stray.computeIfAbsent(p, k -> new int[2]);
                    for (Vector3d at : e.getValue()) {
                        double off = off(boxes, at, heading);
                        n[0]++;
                        if (off > SLACK) n[1]++;
                        double[] m = most.computeIfAbsent(p, k -> new double[4]);
                        if (off > m[0]) most.put(p, new double[] {off, at.x, at.y, at.z, t - 3});
                    }
                }
            }
        }
        stray.forEach((p, n) -> {
            double share = n[1] / (double) n[0];
            double[] m = most.get(p);
            if (share > STRAY || m[0] > MOST)
                out.add(String.format(Locale.ROOT, "%s looking %.0f: %.0f%% of its %s is outside its boxes, by %.2f blocks at most (%.1f right, %.1f up, %.1f ahead, after %.1f s)", s, yaw,
                        share * 100, p, m[0], m[1], m[2], m[3], m[4]));
        });
    }

    /** How far a corner of the model (x right, y up, z ahead) is from the nearest of the boxes, turned to {@code heading}. */
    private static double off(DragonBoxes boxes, Vector3d c, double heading) {
        double h = Math.toRadians(heading), x = c.x * Math.cos(h) + c.z * Math.sin(h), z = c.x * Math.sin(h) - c.z * Math.cos(h), best = Double.MAX_VALUE;
        for (Part p : Part.values()) {
            double[] at = boxes.at(p, heading, 0, 0, 0, 1);
            double half = boxes.width(p) / 2, dx = Math.max(0, Math.abs(x - at[0]) - half), dz = Math.max(0, Math.abs(z - at[2]) - half);
            double dy = Math.max(0, Math.max(at[1] - c.y, c.y - at[1] - boxes.height(p)));
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return best;
    }

    // ---- measuring ----

    private static String measure(DragonFigure f) {
        StringBuilder out = new StringBuilder("# Where each part of the dragon is in each pose: seconds into it, then for each box the middle (right, up, ahead), width and height.\n"
                + "# Measured by DragonBoxesTest (WRITE_DRAGON_BOXES=1): don't edit by hand.\n# stance s");
        for (Part p : Part.values()) out.append(" | ").append(p.name().toLowerCase(Locale.ROOT));
        out.append(" | head and neck from what a look turns them round (right, ahead), and how much it lifts them");
        for (Stance s : Stance.values()) {
            float once = ONCE.getOrDefault(s, 0F);
            for (float at = once > 0 ? 0.1F : 0; at < once - 0.05F; at += 0.1F) row(out, f, s, at, at, at);
            // then what it goes round in
            if (ROUND.containsKey(s)) {
                float round = f.clips.get(ROUND.get(s)).length();
                for (int i = 0, n = Math.round(round / 0.25F); i <= n; i++) row(out, f, s, once + round * i / n, once + round * i / n, once + round * i / n);
            } else row(out, f, s, once == 0 ? 0 : once, once + 1, once + 13);
        }
        return out.append('\n').toString();
    }

    private static void row(StringBuilder out, DragonFigure f, Stance s, float at, float from, float to) {
        DragonMotion d = new DragonMotion(f.rig, f.clips::get, NATURE);
        float t = 0;
        if (at > 0 && before(s) != s) for (; t < 3; t += 0.05F) d.update(now(t, before(s), 60));
        float begun = t;
        Map<String, double[]> sum = new java.util.HashMap<>(), turned = new java.util.HashMap<>();
        int n = 0;
        for (; t <= begun + to + 0.001F; t += 0.05F) {
            d.update(now(t, s, t - begun));
            if (t < begun + from - 0.03F) continue;
            f.pose(d.pose());
            n++;
            f.corners().forEach((k, v) -> {
                double[] a = sum.computeIfAbsent(k, x -> new double[6]);
                for (int i = 0; i < 3; i++) {
                    int axis = i;
                    a[i] += v.stream().mapToDouble(p -> p.get(axis)).min().orElse(0);
                    a[i + 3] += v.stream().mapToDouble(p -> p.get(axis)).max().orElse(0);
                }
            });
            f.look(DragonBoxes.LOOK_ASIDE, 0);
            var looks = f.corners();
            for (String k : List.of("head", "neck")) {
                double[] a = turned.computeIfAbsent(k, x -> new double[6]);
                for (int i = 0; i < 3; i++) {
                    int axis = i;
                    double low = looks.get(k).stream().mapToDouble(p -> p.get(axis)).min().orElse(0), high = looks.get(k).stream().mapToDouble(p -> p.get(axis)).max().orElse(0);
                    a[i] += (low + high) / 2;
                    a[i + 3] += high - low;
                }
            }
        }
        out.append('\n').append(String.format(Locale.ROOT, "%s %.2f%s", s, at, ROUND.containsKey(s) && at >= ONCE.getOrDefault(s, 0F) ? "~" : ""));
        boolean air = now(0, s, 0).airborne();
        for (Part p : Part.values()) {
            double[] a = sum.get(p.name().toLowerCase(Locale.ROOT));
            double[] m = new double[3], size = new double[3];
            for (int i = 0; i < 3; i++) {
                m[i] = (a[i] + a[i + 3]) / 2 / n;
                size[i] = (a[i + 3] - a[i]) / n;
            }
            double[] aside = turned.get(p.name().toLowerCase(Locale.ROOT));
            if (aside != null) for (int i = 0; i < 3; i++) size[i] = Math.max(size[i], aside[i + 3] / n);
            // square on the ground whichever way it faces, so wide enough for its length and for its corners as it turns
            double w = Math.max(Math.max(size[0], size[2]), (size[0] + size[2]) / Math.sqrt(2)), h = size[1];
            switch (p) {
                case HEAD -> { w *= 0.92; h += 0.1; } // its muzzle is thin
                case NECK -> h += 0.1;
                case BODY -> { w = Math.min(w, 5); h += 0.2; }
                case WING_RIGHT, WING_LEFT -> {
                    if (size[0] > 3.5) { // spread: vanilla's box, about its elbow
                        m[0] = p == Part.WING_RIGHT ? 4.5 : -4.5;
                        m[1] = air ? 3 + ClusterDragonDrop.DROP : m[1] - 1;
                        m[2] = 0;
                        w = 4;
                        h = 2;
                    } else w = Math.min(w, 3);
                }
                case FORE_RIGHT, FORE_LEFT, HIND_RIGHT, HIND_LEFT -> { w += 0.1; h += 0.1; }
                default -> {}
            }
            out.append(String.format(Locale.ROOT, " | %.2f %.2f %.2f %.2f %.2f", m[0], m[1], m[2], w, h));
        }
        for (String k : List.of("head", "neck")) {
            double[] a = sum.get(k), b = turned.get(k);
            double dx = (b[0] - (a[0] + a[3]) / 2) / n, dz = (b[2] - (a[2] + a[5]) / 2) / n, c = Math.cos(Math.toRadians(DragonBoxes.LOOK_ASIDE)) - 1, q = Math.sin(Math.toRadians(DragonBoxes.LOOK_ASIDE)), all = c * c + q * q;
            // turned by DragonBoxes.LOOK_ASIDE round a point this far off, it moved by (dx, dz)
            out.append(String.format(Locale.ROOT, " | %.2f %.2f %.2f", (c * dx - q * dz) / all, (q * dx + c * dz) / all, (b[1] - (a[1] + a[4]) / 2) / n));
        }
    }

    private static final class ClusterDragonDrop {
        static final double DROP = 4.5;
    }
}
