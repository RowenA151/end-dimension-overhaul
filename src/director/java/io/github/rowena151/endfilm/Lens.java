package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A shot told by what it shows instead of by coordinates: {@code see} names the subjects, {@code size} how much of them fills the picture,
 * {@code from} and {@code up} the side it is seen from. When the land has loaded, it tries the sides around that one and keeps the best
 * clear view. It also writes down, for every shot, where the subjects are in the picture and what hides them ({@link #mark}).
 */
final class Lens {
    private static final Minecraft MC = Minecraft.getInstance();

    /** Somebody or something in the picture: an actor, a creature on the server by its tag, or a bare place. */
    private static final class Subject {
        String name;
        Actor actor;
        Vec3 at;
        float yaw;
        double high, wide;
        /** How far above its box's foot the entity itself hangs. */
        double hang;
        Entity live;
        boolean gone;
        Vec3 smooth;
        double smoothed = -1.0E9;

        Entity entity() {
            return actor != null ? actor.entity : live;
        }

        Vec3 pos(double t) {
            if (actor != null) return actor.pos(t, Director.cast);
            return smooth == null ? at : smooth;
        }
    }

    private final JsonObject shot;
    private final double start, end, fov, aspect;
    private final List<Subject> cast = new ArrayList<>();
    private final String size;
    private double az, el, near = 1, room;
    private boolean found;
    String told = "";

    Lens(JsonObject shot, double start, double end, double fov, double aspect) {
        this.shot = shot;
        this.start = start;
        this.end = end;
        this.fov = fov * Mth.DEG_TO_RAD;
        this.aspect = aspect;
        size = shot.has("size") ? shot.get("size").getAsString() : "full";
        for (JsonElement e : shot.getAsJsonArray("see")) {
            Subject s = new Subject();
            if (e.isJsonPrimitive()) {
                s.name = e.getAsString();
                s.actor = Director.cast.get(s.name);
                if (s.actor == null) throw new IllegalArgumentException("no actor called " + s.name);
                s.high = s.actor.entity.getBbHeight();
                s.wide = s.actor.entity.getBbWidth();
                s.yaw = s.actor.facing(start)[0];
            } else {
                JsonObject o = e.getAsJsonObject();
                JsonArray p = o.getAsJsonArray("at");
                s.name = o.has("tag") ? o.get("tag").getAsString() : null;
                s.at = Director.floored(new Vec3(p.get(0).getAsDouble(), p.get(1).getAsDouble(), p.get(2).getAsDouble()).add(Director.origin), o.has("floor")).add(0, num(o, "rise", 0), 0);
                // as big as its kind is; legs and wings reach past the box the game gives it
                var size = o.has("type") ? net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse(o.get("type").getAsString())).getDimensions() : null;
                s.high = num(o, "high", size == null ? 1 : size.height() * 1.1);
                s.wide = num(o, "wide", size == null ? 1 : size.width() * 1.5);
                s.yaw = (float) num(o, "yaw", 0);
                s.hang = num(o, "lies", num(o, "rise", 0)) - num(o, "rise", 0);
            }
            cast.add(s);
        }
    }

    private static double num(JsonObject o, String key, double other) {
        return o.has(key) ? o.get(key).getAsDouble() : other;
    }

    /** The part of a subject the shot is about, as a box. */
    private AABB part(Subject s, double t) {
        Vec3 p = s.pos(t);
        double w = s.wide / 2, h = s.high;
        return switch (size) {
            case "medium" -> new AABB(p.x - w, p.y + h * 0.42, p.z - w, p.x + w, p.y + h * 1.04, p.z + w);
            case "close" -> new AABB(p.x - w, p.y + h * 0.7, p.z - w, p.x + w, p.y + h * 1.06, p.z + w);
            case "hand" -> {
                float yaw = (s.actor != null ? s.actor.facing(t)[0] : s.yaw) * Mth.DEG_TO_RAD;
                double side = shot.has("off") ? -1 : 1, fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
                yield AABB.ofSize(new Vec3(p.x + fx * 0.45 - fz * 0.36 * side, p.y + h * 0.5, p.z + fz * 0.45 + fx * 0.36 * side), 0.7, 0.8, 0.7);
            }
            default -> new AABB(p.x - w, p.y, p.z - w, p.x + w, p.y + h, p.z + w);
        };
    }

    private double fill() {
        return num(shot, "fill", switch (size) {
            case "wide" -> 0.26;
            case "medium" -> 0.8;
            case "close" -> 0.62;
            case "hand" -> 0.75;
            default -> 0.66;
        });
    }

    private AABB all(double t) {
        AABB b = null;
        for (Subject s : cast) b = b == null ? part(s, t) : b.minmax(part(s, t));
        return b;
    }

    private static double ease(double u) {
        return u * 0.5 + u * u * (3 - 2 * u) * 0.5;
    }

    private double[] move(String key) {
        JsonObject m = shot.has("move") ? shot.getAsJsonObject("move") : new JsonObject();
        return new double[] {num(m, key, 0)};
    }

    /** Eye and look for a side and a nearness; {@code focus} may trail behind what moves. */
    private Vec3[] view(double t, double az, double el, double near) {
        double u = ease(Mth.clamp((t - start) / Math.max(0.01, end - start), 0, 1));
        double lag = num(shot, "lag", 0.12);
        AABB b = all(t);
        Vec3 mid = b.getCenter().add(all(t - lag).getCenter()).add(all(t - lag * 2).getCenter()).scale(1 / 3.0);
        // the room it takes: the widest of the shot's start, middle and end, so the size doesn't pump
        double far = 0;
        double v = Math.tan(fov / 2), h = v * aspect;
        for (double q : new double[] {start, (start + end) / 2, end}) {
            AABB a = all(q);
            double flat = Math.hypot(a.getXsize(), a.getZsize()) / 2;
            far = Math.max(far, Math.max(a.getYsize() / 2 / (fill() * v), flat / (0.82 * h)) + (cast.size() > 1 ? 0 : a.getXsize() / 2));
        }
        // somebody thrown far off is let go rather than pulled after: the shot keeps its size
        if (t <= start || room == 0) room = far;
        far = Math.min(far, room * 1.3);
        far *= near * (1 - move("push")[0] * u);
        double yaw = (az + move("orbit")[0] * (u - 0.5)) * Mth.DEG_TO_RAD, pitch = (el + move("rise")[0] * (u - 0.5)) * Mth.DEG_TO_RAD;
        Vec3 dir = new Vec3(-Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 eye = mid.add(dir.scale(far));
        // to one side of the picture: the camera looks past the subject
        double turn = Math.atan(h * num(shot, "side", 0) / 3) , tilt = Math.atan(v * num(shot, "lift", 0) / 3);
        Vec3 look = mid.subtract(eye), side = new Vec3(-look.z, 0, look.x).normalize();
        Vec3 at = eye.add(look).add(side.scale(-Math.tan(turn) * far)).add(0, -Math.tan(tilt) * far, 0);
        double k = num(shot, "hand", 0.25) * far * 0.006;
        at = at.add(k * (Math.sin(t * 1.9) + 0.5 * Math.sin(t * 4.3 + 1)), k * (Math.sin(t * 2.3 + 2) + 0.5 * Math.sin(t * 3.7)), k * Math.sin(t * 1.7 + 4));
        return new Vec3[] {eye, at};
    }

    private static BlockHitResult ray(Vec3 a, Vec3 b) {
        return MC.level.clip(new ClipContext(a, b, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, MC.player));
    }

    private static Vec3[] points(AABB b) {
        Vec3 c = b.getCenter();
        double x = b.getXsize() * 0.35, y = b.getYsize() * 0.38, z = b.getZsize() * 0.35;
        return new Vec3[] {c, c.add(0, y, 0), c.add(0, -y, 0), c.add(x, 0, z), c.add(-x, 0, -z), c.add(x, y, -z), c.add(-x, -y * 0.8, z)};
    }

    /** How much of a box can be seen from there, 0 to 1. */
    private static double seen(Vec3 eye, AABB b) {
        int n = 0;
        Vec3[] ps = points(b);
        for (Vec3 p : ps) if (ray(eye, p).getType() == HitResult.Type.MISS) n++;
        return n / (double) ps.length;
    }

    /** Tries the sides around the one asked for, and keeps the best. */
    void find() {
        found = true;
        double want = num(shot, "from", 35) + cast.get(0).yaw, up = num(shot, "up", 8), best = -1.0E9;
        boolean pinned = shot.has("pin");
        for (int i = 0; i < (pinned ? 1 : 24); i++) for (double e : pinned ? new double[] {up} : new double[] {up, up + 8, up + 18, up - 7}) for (double n : pinned ? new double[] {1} : new double[] {1, 0.8}) {
            double off = ((i + 1) / 2) * 15 * (i % 2 == 0 ? 1 : -1), a = want + off;
            double score = -Math.abs(off) / 60 - Math.abs(e - up) / 30 - (1 - n) * 1.2;
            int k = 5;
            double deep = 0;
            for (int q = 0; q < k; q++) {
                double t = start + (end - start) * q / (k - 1);
                Vec3[] w = view(t, a, e, n);
                if (!MC.level.noCollision(AABB.ofSize(w[0], 0.7, 0.7, 0.7))) score -= 2;
                for (Subject s : cast) score -= (1 - seen(w[0], part(s, t))) * 5 / k;
                // land close behind a subject makes a flat picture
                Vec3 back = w[1].subtract(w[0]).normalize();
                for (double yaw : new double[] {-0.3, 0, 0.3}) {
                    Vec3 d = back.yRot((float) yaw).add(0, 0.05, 0);
                    BlockHitResult r = ray(w[1].add(d.scale(1.5)), w[1].add(d.scale(32)));
                    deep += (r.getType() == HitResult.Type.MISS ? 32 : r.getLocation().distanceTo(w[1])) / 32 / 3 / k;
                }
                if (cast.size() > 1) { // two of them stand apart in the picture
                    Vec3 one = part(cast.get(0), t).getCenter().subtract(w[0]).normalize(), two = part(cast.get(1), t).getCenter().subtract(w[0]).normalize();
                    double gap = Math.abs(Mth.wrapDegrees(Mth.atan2(one.x, one.z) * Mth.RAD_TO_DEG - Mth.atan2(two.x, two.z) * Mth.RAD_TO_DEG));
                    if (gap < 9) score -= (9 - gap) / 9 / k;
                }
            }
            score += deep * num(shot, "depth", cast.stream().anyMatch(q -> q.name != null) ? 0.8 : 0); // a shot of the land wants land behind it
            if (score > best) {
                best = score;
                az = a;
                el = e;
                near = n;
                told = String.format(Locale.ROOT, "from=%.0f up=%.0f near=%.1f score=%.2f", want - cast.get(0).yaw + off, e, n, score);
            }
        }
    }

    /** The shot begins: with a preroll of its own, its creatures have gone their way since they came. It looks again, from where they are and the way they go now. */
    void begin() {
        if (!shot.has("preroll")) return;
        for (Subject s : cast) {
            Entity e = s.actor == null && s.name != null ? entity(s) : null;
            if (e == null) continue;
            s.yaw = (float) num(shot, "facing", e.getYRot()); // "facing": the camera's side is told from this way, not from the creature's own
            s.at = e.position().subtract(0, s.hang, 0);
            // as far behind as it will stay, so that the picture doesn't start with a jerk
            s.smooth = s.at.subtract(e.position().subtract(e.xo, e.yo, e.zo).scale(20 / Math.max(0.5, num(shot, "follow", 2.5))));
        }
        company("beside", start, true);
        company("along", start, true);
        find();
    }

    /** An actor's way counts from where a creature is as the shot begins ("beside"), or from where it is all the time ("along"). */
    private void company(String how, double t, boolean first) {
        if (!shot.has(how)) return;
        Vec3 base = Director.origin;
        if (shot.has("near")) base = base.add(shot.getAsJsonArray("near").get(0).getAsDouble(), shot.getAsJsonArray("near").get(1).getAsDouble(), shot.getAsJsonArray("near").get(2).getAsDouble());
        for (var w : shot.getAsJsonObject(how).entrySet()) {
            Entity e = entity(friends.computeIfAbsent(w.getValue().getAsString(), Lens::named));
            if (e != null) Director.cast.get(w.getKey()).along(e.position().subtract(base), how.equals("along") ? e.position().subtract(e.xo, e.yo, e.zo).scale(20) : Vec3.ZERO, t, first);
        }
    }

    private final java.util.Map<String, Subject> friends = new java.util.HashMap<>();

    private static Subject named(String tag) {
        Subject s = new Subject();
        s.name = tag;
        return s;
    }

    /** "watch": {actor: "lance"}: it keeps its eyes, and its shield, on the one of the Skylances lance0, lance1 ... that comes at it. */
    private void watch(double t) {
        if (!shot.has("watch") || t < start) return;
        for (var w : shot.getAsJsonObject("watch").entrySet()) for (int i = 0; ; i++) {
            Subject s = friends.computeIfAbsent(w.getValue().getAsString() + i, Lens::named);
            Entity e = s.gone ? null : entity(s);
            if (e == null) { // the last of them; one that is gone from the middle of the row must not end it
                s.gone = true;
                if (i > 40) break;
                continue;
            }
            if (comes(e)) Director.cast.get(w.getKey()).watch(e.getBoundingBox().getCenter(), t);
        }
    }

    private static boolean comes(Entity e) {
        if (!(e instanceof io.github.rowena151.endoverhaul.skylife.Skyfish)) return false;
        try {
            var m = io.github.rowena151.endoverhaul.skylife.Skyfish.class.getDeclaredMethod("lance");
            m.setAccessible(true);
            byte b = (byte) m.invoke(e);
            return b == 1 || b == 2; // poised, or on its way
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(x);
        }
    }

    /** Eye and look at a time of the film. */
    Vec3[] at(double t) {
        for (Subject s : cast) if (s.actor == null && s.name != null && num(shot, "follow", 2.5) > 0) {
            Entity e = entity(s);
            if (e != null && t > s.smoothed) {
                Vec3 to = e.position().subtract(0, s.hang, 0);
                s.smooth = s.smooth == null ? s.at : s.smooth.lerp(to, 1 - Math.exp(-Math.min(1, t - Math.max(s.smoothed, start - 1)) * num(shot, "follow", 2.5)));
            }
            s.smoothed = Math.max(t, s.smoothed);
        }
        if (t >= start) company("along", t, false);
        watch(t);
        if (!found) find();
        return view(t, az, el, near);
    }

    private static Entity entity(Subject s) {
        if (s.actor != null || s.name == null) return s.entity();
        if (s.live != null && !s.live.isRemoved()) return s.live;
        MinecraftServer server = MC.getSingleplayerServer();
        Integer id = server.submit(() -> {
            for (Entity e : server.getLevel(Director.stage).getAllEntities()) if (e.getTags().contains(s.name)) return e.getId();
            return null;
        }).join();
        s.live = id == null ? null : MC.level.getEntity(id);
        return s.live;
    }

    /** One line for each subject: where it is in the picture (0 to 1 from the top left), how much of it shows, how it faces the camera, how far its feet are off the ground, where it is and which way its front is. */
    static void mark(Lens lens, List<Subject> cast, int shot, int frame, double t, Vec3 eye, Vec3 at, double fov, double aspect, List<String> out) {
        Vec3 f = at.subtract(eye).normalize(), r = new Vec3(-f.z, 0, f.x).normalize(), u = r.cross(f);
        double v = Math.tan(fov * Mth.DEG_TO_RAD / 2), h = v * aspect;
        boolean stuck = !MC.level.noCollision(AABB.ofSize(eye, 0.3, 0.3, 0.3));
        for (Subject s : cast) {
            Entity e = entity(s);
            if (s.name != null && e == null) {
                out.add(String.format(Locale.ROOT, "%d\t%d\t%.3f\t%s\tgone", shot, frame, t, s.name));
                continue;
            }
            AABB b;
            if (lens == null) b = AABB.ofSize(e.position().add(0, e.getBbHeight() / 2, 0), e.getBbWidth(), e.getBbHeight(), e.getBbWidth());
            else { // what the shot is about, not all of it; a creature is where it is now, the camera may be late
                b = lens.part(s, t);
                if (s.actor == null && e != null) b = b.move(e.position().subtract(0, s.hang, 0).subtract(s.pos(t)));
            }
            double x0 = 9, y0 = 9, x1 = -9, y1 = -9;
            for (int i = 0; i < 8; i++) {
                Vec3 d = new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ).subtract(eye);
                double z = Math.max(0.05, d.dot(f)), x = 0.5 + d.dot(r) / z / h / 2, y = 0.5 - d.dot(u) / z / v / 2;
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                y0 = Math.min(y0, y);
                y1 = Math.max(y1, y);
            }
            double face = e == null ? 0 : Mth.wrapDegrees(e.getYHeadRot() - (Mth.atan2(eye.z - e.getZ(), eye.x - e.getX()) * Mth.RAD_TO_DEG - 90));
            double feet = e == null ? 0 : feet(e);
            out.add(String.format(Locale.ROOT, "%d\t%d\t%.3f\t%s\t%.3f\t%.3f\t%.3f\t%.3f\t%.2f\t%.0f\t%.2f\t%b\t%.1f %.1f %.1f\t%.0f", shot, frame, t, s.name == null ? "place" : s.name, x0, y0, x1, y1, seen(eye, b), face, feet, stuck,
                    e == null ? 0 : e.getX(), e == null ? 0 : e.getY(), e == null ? 0 : e.getZ(), e == null ? 0 : front(e)));
        }
    }

    /** Which way its front is drawn. */
    private static double front(Entity e) {
        if (e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon d) return Mth.wrapDegrees(d.getLatencyPos(7, 1)[0] + 180);
        return Mth.wrapDegrees(e instanceof LivingEntity l ? l.yBodyRot : e.getYRot());
    }

    /** How far {@code e} is off what it stands on (4 at most, less than nothing: sunk in): the nearest under its middle and its corners, or over them if it hangs head-down. */
    private static double feet(Entity e) {
        if (e.isInWater()) return 0;
        boolean over = e instanceof LivingEntity l && io.github.rowena151.endoverhaul.gravity.Upfall.headDown(l);
        double way = over ? 1 : -1, foot = over ? e.getY() + e.getBbHeight() : e.getY(), half = Math.min(0.15, e.getBbWidth() / 2), least = 4;
        for (int i = 0; i < 5; i++) {
            Vec3 p = new Vec3(e.getX() + (i == 0 ? 0 : (i & 1) == 0 ? half : -half), foot, e.getZ() + (i == 0 ? 0 : i < 3 ? half : -half));
            BlockHitResult g = MC.level.clip(new ClipContext(p.add(0, -way * 0.6, 0), p.add(0, way * 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
            double off = g.getType() == HitResult.Type.MISS ? 4 : (g.getLocation().y - foot) * way;
            if (i == 0 && off < 0.3) return off;
            if (i > 0 && off < least) least = Math.max(0, off); // a corner in the wall beside it isn't sunk
            else if (i == 0) least = off;
        }
        return least;
    }

    void mark(int n, int frame, double t, Vec3 eye, Vec3 at, double fov, List<String> out) {
        mark(this, cast, n, frame, t, eye, at, fov, aspect, out);
    }

    /** For a shot with its camera given outright: marks for the actors in it. */
    static void markAll(int n, int frame, double t, Vec3 eye, Vec3 at, double fov, double aspect, List<String> out) {
        List<Subject> all = new ArrayList<>();
        for (Actor a : Director.cast.values()) if (a.shown(t)) {
            Subject s = new Subject();
            s.name = a.name;
            s.actor = a;
            all.add(s);
        }
        mark(null, all, n, frame, t, eye, at, fov, aspect, out);
    }

    void log() {
        LogUtils.getLogger().info("FILM camera {}: {}", shot.has("name") ? shot.get("name").getAsString() : "", told);
    }
}
