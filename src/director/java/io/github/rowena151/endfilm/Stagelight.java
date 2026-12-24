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

    static void ready() {
        if (texture != null) return;
        texture = new DynamicTexture(new NativeImage(64, 1, false));
        Minecraft.getInstance().getTextureManager().register(PLACE, texture);
    }

    private static double[] value(String name) {
        JsonElement e = shot.has(name) ? shot.get(name) : scene.get(name);
        if (e == null) return PLAIN.get(name);
        if (!e.isJsonArray()) return new double[] {e.getAsDouble()};
        JsonArray a = e.getAsJsonArray();
        double[] v = new double[a.size()];
        for (int i = 0; i < v.length; i++) v[i] = a.get(i).getAsDouble();
        return v;
    }

    private static void put(int i, double v) {
        long n = Math.round((Mth.clamp(v, -1024, 1024) + 1024) / 2048 * 16777215);
        // RGBA in memory: red is the lowest byte
        texture.getPixels().setPixelRGBA(i, 0, (int) (0xFF000000L | (n & 255) << 16 | (n >> 8 & 255) << 8 | n >> 16 & 255));
    }

    /** A new shot: its lamps, set from where its camera first looks. */
    static void set(JsonObject inScene, JsonObject inShot, Vec3 eye, Vec3 at) {
        scene = inScene == null ? new JsonObject() : inScene;
        shot = inShot == null ? new JsonObject() : inShot;
        ready();
        DIALS.forEach((name, i) -> {
            double[] v = value(name);
            for (int k = 0; k < v.length; k++) put(i + k, v[k]);
        });
        turned = Packs.ours() && (shot.has("key") || scene.has("key"));
        if (turned) {
            JsonArray k = (shot.has("key") ? shot : scene).getAsJsonArray("key");
            // from what the camera looks at: straight back to the camera, then round to its right
            double yaw = Math.atan2(eye.z - at.z, eye.x - at.x) - k.get(0).getAsDouble() * Mth.DEG_TO_RAD, up = k.get(1).getAsDouble() * Mth.DEG_TO_RAD;
            double x = Math.cos(yaw) * Math.cos(up), y = Math.sin(up), z = Math.sin(yaw) * Math.cos(up);
            // Iris turns its shadow camera by 90 about x, by this angle about z, and by the sun's tilt about x: solved for our direction
            double about = -Math.toDegrees(Math.asin(x)) / 360;
            about -= Math.floor(about);
            angle = (float) (about < 0.75 ? about + 0.25 : about - 0.75);
            tilt = (float) Math.toDegrees(Math.atan2(-z, y));
        }
    }

    /** Each drawing: its number, so that the samples of one picture differ. */
    static void take(int sample) {
        if (texture == null) return;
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
