package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The lamps of the stage: a scene's and a shot's {@code light}, told to our shader pack (film/ingame/pack) as numbers in a small texture.
 * {@code key} is where the main light stands, [degrees to the right of the camera, degrees up]; it turns the shadow map.
 */
public final class Stagelight {
    static final ResourceLocation PLACE = ResourceLocation.fromNamespaceAndPath("endfilm", "stagelight");
    /** Where each dial's numbers begin in the texture (film/ingame/pack/shaders/lib/stage.glsl). */
    private static final Map<String, Integer> DIALS = new LinkedHashMap<>();
    private static final Map<String, double[]> PLAIN = new LinkedHashMap<>();
    private static DynamicTexture texture;
    private static JsonObject scene = new JsonObject(), shot = new JsonObject();
    private static boolean turned;
    private static float angle, tilt;
    private static double shotFrom;

    private Stagelight() {}

    private static void dial(String name, int at, double... plain) {
        DIALS.put(name, at);
        PLAIN.put(name, plain);
    }

    static {
        dial("sun", 0, 3.0, 2.7, 2.35);
        dial("sky", 3, 0.36, 0.42, 0.62);
        dial("ground", 6, 0.2, 0.17, 0.24);
        dial("lamp", 9, 1.9, 1.15, 0.62);
        dial("zenith", 12, 0.012, 0.016, 0.05);
        dial("horizon", 15, 0.05, 0.16, 0.2);
        dial("haze", 18, 0.006);
        dial("hazefrom", 19, 14);
        dial("shafts", 20, 0.05);
        dial("exposure", 21, 1);
        dial("rim", 22, 0.7, 0.8, 1.1);
        dial("fill", 25, 0.25);
        dial("glow", 26, 2.4);
        dial("bloom", 27, 0.5);
        dial("contrast", 28, 0.25);
        dial("saturation", 29, 1.08);
        dial("corners", 31, 1.1);
        dial("soft", 32, 0.09);
        dial("stars", 33, 0.8);
    }

    /** Two lamps that stand or walk in the picture, 7 numbers each: where (from the camera), colour, reach in blocks (0: out). */
    private static final int LAMPS = 34;
    private static Vec3 eye0 = Vec3.ZERO, at0 = Vec3.ZERO;

    static void ready() {
        if (texture != null) return;
        texture = new DynamicTexture(new NativeImage(64, 1, false));
        Minecraft.getInstance().getTextureManager().register(PLACE, texture);
    }

    private static double[] value(String name) {
        JsonElement e = shot.has(name) ? shot.get(name) : scene.get(name);
        return e == null ? PLAIN.get(name) : numbers(e);
    }

    private static double[] numbers(JsonElement e) {
        if (!e.isJsonArray()) return new double[] {e.getAsDouble()};
        JsonArray a = e.getAsJsonArray();
        double[] v = new double[a.size()];
        for (int i = 0; i < v.length; i++) v[i] = a.get(i).getAsDouble();
        return v;
    }

    /** {@code "over": [[seconds into the shot, {dial: value}], ...]}: a dial's value on the way from one of its keys to the next, or null if it stays. */
    private static double[] over(String name, double t) {
        if (!shot.has("over")) return null;
        double[] before = null, after = null;
        double from = 0, to = 0;
        for (JsonElement k : shot.getAsJsonArray("over")) {
            JsonObject o = k.getAsJsonArray().get(1).getAsJsonObject();
            if (!o.has(name)) continue;
            double when = k.getAsJsonArray().get(0).getAsDouble();
            if (when <= t || before == null) {
                before = numbers(o.get(name));
                from = when;
            }
            if (when > t) {
                after = numbers(o.get(name));
                to = when;
                break;
            }
        }
        if (before == null || after == null || t <= from) return before;
        double u = (t - from) / (to - from);
        u = u * u * (3 - 2 * u);
        double[] v = new double[before.length];
        for (int i = 0; i < v.length; i++) v[i] = before[i] + (after[i] - before[i]) * u;
        return v;
    }

    private static void put(int i, double v) {
        long n = Math.round((Mth.clamp(v, -1024, 1024) + 1024) / 2048 * 16777215);
        // RGBA in memory: red is the lowest byte
        texture.getPixels().setPixelRGBA(i, 0, (int) (0xFF000000L | (n & 255) << 16 | (n >> 8 & 255) << 8 | n >> 16 & 255));
    }

    /** A new shot: its lamps, set from where its camera first looks. */
    static void set(JsonObject inScene, JsonObject inShot, Vec3 eye, Vec3 at, double from) {
        shotFrom = from;
        scene = inScene == null ? new JsonObject() : inScene;
        shot = inShot == null ? new JsonObject() : inShot;
        ready();
        DIALS.forEach((name, i) -> {
            double[] v = value(name);
            for (int k = 0; k < v.length; k++) put(i + k, v[k]);
        });
        eye0 = eye;
        at0 = at;
        // the Overworld has a sun of its own
        turned = Packs.ours() && Director.stage != net.minecraft.world.level.Level.OVERWORLD && (shot.has("key") || scene.has("key"));
        if (turned) turn(numbers((shot.has("key") ? shot : scene).get("key")));
    }

    private static void turn(double[] k) {
        // from what the camera looks at: straight back to the camera, then round to its right
        double yaw = Math.atan2(eye0.z - at0.z, eye0.x - at0.x) - k[0] * Mth.DEG_TO_RAD, up = k[1] * Mth.DEG_TO_RAD;
        double x = Math.cos(yaw) * Math.cos(up), y = Math.sin(up), z = Math.sin(yaw) * Math.cos(up);
        // Iris turns its shadow camera by 90 about x, by this angle about z, and by the sun's tilt about x: solved for our direction
        double about = -Math.toDegrees(Math.asin(x)) / 360;
        about -= Math.floor(about);
        angle = (float) (about < 0.75 ? about + 0.25 : about - 0.75);
        tilt = (float) Math.toDegrees(Math.atan2(-z, y));
    }

    /** Each drawing: its number, so that the samples of one picture differ. */
    static void take(int sample, Vec3 eye, double t) {
        if (texture == null) return;
        if (shot.has("over")) {
            DIALS.forEach((name, i) -> {
                double[] v = over(name, t);
                for (int k = 0; v != null && k < v.length; k++) put(i + k, v[k]);
            });
            double[] key = over("key", t);
            if (turned && key != null) turn(key);
        }
        JsonArray lamps = shot.has("lamps") ? shot.getAsJsonArray("lamps") : new JsonArray();
        for (int i = 0; i < 2; i++) {
            int n = LAMPS + i * 7;
            if (i >= lamps.size()) {
                put(n + 6, 0);
                continue;
            }
            // {"of": actor, "at": [x, y, z] from it (or from the origin), "color": [r, g, b], "reach": blocks, "flicker": share}; "lamp0" and "lamp1" in "over" dim them
            JsonObject l = lamps.get(i).getAsJsonObject();
            Actor of = l.has("of") ? Director.cast.get(l.get("of").getAsString()) : null;
            double[] by = numbers(l.get("at")), color = numbers(l.get("color")), dim = over("lamp" + i, t);
            Vec3 at = (of == null ? Director.origin : of.pos(t + shotFrom, Director.cast)).add(by[0], by[1], by[2]).subtract(eye);
            double flame = l.has("flicker") ? l.get("flicker").getAsDouble() : 0;
            double f = (dim == null ? 1 : dim[0]) * (1 - flame * (0.5 + 0.25 * Math.sin(t * 23 + i) + 0.25 * Math.sin(t * 37.7 + 2 * i)));
            for (int k = 0; k < 3; k++) {
                put(n + k, new double[] {at.x, at.y, at.z}[k]);
                put(n + 3 + k, color[k] * f);
            }
            put(n + 6, l.get("reach").getAsDouble());
        }
        put(30, sample);
        texture.upload();
    }

    public static float angle(float own) {
        return turned && Director.clockHeld() ? angle : own;
    }

    public static float tilt(float own) {
        return turned && Director.clockHeld() ? tilt : own;
    }
}
