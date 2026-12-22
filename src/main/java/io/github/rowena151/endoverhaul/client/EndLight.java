package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * The End's light, as in the mod's films (Rowen 2026-12-22: the game must "look as good ... as these do in the videos"):
 * vanilla lights the End the same from all round, a flat, greenish half-dark. Here it has a side it comes from.
 * <ul>
 *   <li>{@link #ambient}: open land's own light is brighter and without the green, so End Stone is pale, not olive.
 *       Caves, the deep layer and everything near a lamp keep the light they had.</li>
 *   <li>{@link #shade}: blocks have a lit side (south and east) and a dark one, and creatures are lit from there too.</li>
 *   <li>{@link #haze}: the air thickens over the whole view instead of at its last few blocks, so far islands stand back.</li>
 * </ul>
 * All of it is {@code look.light} and only looks: no light level changes, so nothing spawns differently.
 */
public final class EndLight {
    private EndLight() {}

    /** Vanilla's light in the End where no lamp shines (LightTexture: a quarter of the way to .99, 1.12, 1). */
    private static final float R = 0.2475F, G = 0.28F, B = 0.25F;
    private static final int[][] ROUND = {{0, 0}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}, {12, 12}, {-12, 12}, {12, -12}, {-12, -12}};

    /** How open the land round the camera is, eased, 0..1. */
    private static float open = 1;
    private static boolean fresh = true;
    private static boolean hazed;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> fresh = true);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.END) {
            fresh = true;
            return;
        }
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        int x = Mth.floor(eye.x), z = Mth.floor(eye.z);
        int[] ground = new int[ROUND.length];
        for (int i = 0; i < ROUND.length; i++) ground[i] = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + ROUND[i][0], z + ROUND[i][1]);
        float want = LightMath.open(eye.y, ground, LookConfig.LIGHT_FREE.get());
        open = fresh ? want : open + (want - open) * (float) Math.min(1, 0.05 / Math.max(0.05, LookConfig.LIGHT_EASE.get()));
        fresh = false;
    }

    private static boolean on() {
        return LookConfig.endSky();
    }

    /** How open the land round the camera is: 1 under the sky, 0 in a cave. */
    static float open() {
        return open;
    }

    /** Open land's light on one entry of the lightmap. */
    static void ambient(Vector3f c) {
        if (!on()) return;
        float k = open * (1 - DeepVeil.depth(Minecraft.getInstance().gameRenderer.getMainCamera()));
        if (k <= 0) return;
        int want = FastColor.ARGB32.lerp(AbyssSky.life(), LookConfig.LIGHT_OPEN.i(), LookConfig.LIGHT_ALIVE.i());
        float block = (c.x - R) / (1 - R);
        c.x = LightMath.ambient(c.x, R, (want >> 16 & 255) / 255F, block, k);
        c.y = LightMath.ambient(c.y, G, (want >> 8 & 255) / 255F, block, k);
        c.z = LightMath.ambient(c.z, B, (want & 255) / 255F, block, k);
    }

    /** Whether the End's blocks take their shade from here. */
    public static boolean shades(Level level) {
        return on() && level.dimension() == Level.END && LookConfig.LIGHT_SIDED.get() > 0;
    }

    /** A block face's shade, from vanilla's to the End's own by {@code look.light.sided}. Called by the chunk builders' threads. */
    public static float shade(Direction face, float vanilla) {
        return Mth.lerp(LookConfig.LIGHT_SIDED.f(), vanilla, shade(face.getStepX(), face.getStepY(), face.getStepZ()));
    }

    /** The same for a face that looks any way. */
    public static float shade(float x, float y, float z, float vanilla) {
        return Mth.lerp(LookConfig.LIGHT_SIDED.f(), vanilla, shade(x, y, z));
    }

    private static float shade(float x, float y, float z) {
        return LightMath.shade(x, y, z, 1, LookConfig.SHADE_DOWN.f(), LookConfig.SHADE_NORTH.f(), LookConfig.SHADE_SOUTH.f(), LookConfig.SHADE_WEST.f(), LookConfig.SHADE_EAST.f());
    }

    /** Where the light comes from, for creatures: the key light low over the lit sides, a weak one from above. Null: leave vanilla's. */
    public static Vector3f[] creatures() {
        Level level = Minecraft.getInstance().level;
        if (level == null || !shades(level)) return null;
        float key = LookConfig.LIGHT_KEY.f();
        return new Vector3f[] {new Vector3f(0.46F, 0.65F, 0.6F).normalize(key), new Vector3f(-0.2F, 1, -0.15F).normalize(0.75F)};
    }

    /** Starts the haze nearer. {@link CloseFog} calls it before any other fog; only the near plane moves, so those build on it. */
    static void haze(ViewportEvent.RenderFog e) {
        hazed = false;
        Camera camera = e.getCamera();
        var level = Minecraft.getInstance().level;
        if (!on() || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || level == null || level.dimension() != Level.END || camera.getFluidInCamera() != FogType.NONE
                || DeepVeil.blind(camera)) return;
        float near = e.getFarPlaneDistance() * Mth.lerp(DeepVeil.depth(camera), LookConfig.HAZE_START.f(), 1);
        if (near >= e.getNearPlaneDistance()) return;
        e.setNearPlaneDistance(near);
        hazed = true;
    }

    /** The planes only take effect on a cancelled event, and a cancelled one is not seen by every fog of ours: so last of all. */
    static void keepHaze(ViewportEvent.RenderFog e) {
        if (hazed && e.getMode() == FogRenderer.FogMode.FOG_TERRAIN) e.setCanceled(true);
    }
}
