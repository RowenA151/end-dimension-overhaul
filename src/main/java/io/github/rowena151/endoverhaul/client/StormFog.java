package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SkyStormConfig;
import io.github.rowena151.endoverhaul.domain.BreathStormFog;
import io.github.rowena151.endoverhaul.domain.StormFogCurve;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The breath storm's violet fog, drawn only inside a storm the server announced ({@link BreathStormFog}) and only while
 * it hangs: it gathers and clears with the storm and thins out at its edge, so it never lingers anywhere else. The same
 * fog, thinner, hangs inside the cloud deck of a living domain's storm ({@link BreathSky}).
 */
public final class StormFog {
    private StormFog() {}

    /** The near plane's share of the far plane at the storm's full strength. */
    private static final float FULL_NEAR_RATIO = 0.1F;
    private static final float VIOLET_R = 0.36F, VIOLET_G = 0.16F, VIOLET_B = 0.50F;

    static void register() {
        // receiveCanceled and registered after GroveFog: a grove's haze already drawn is the base the storm thickens
        // from (the nearer far plane wins), so a grove can never hide the storm's fog.
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
            Thick t = thickest(e.getCamera().getPosition());
            if (t == null) return;
            float[] planes = StormFogCurve.planes(e.getNearPlaneDistance(), e.getFarPlaneDistance(), t.far, t.strength, FULL_NEAR_RATIO);
            if (planes[1] >= e.getFarPlaneDistance() - 0.5F) return;
            e.setNearPlaneDistance(planes[0]);
            e.setFarPlaneDistance(planes[1]);
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            Thick t = thickest(e.getCamera().getPosition());
            if (t == null) return;
            float s = t.strength * 0.85F;
            e.setRed(e.getRed() + (VIOLET_R - e.getRed()) * s);
            e.setGreen(e.getGreen() + (VIOLET_G - e.getGreen()) * s);
            e.setBlue(e.getBlue() + (VIOLET_B - e.getBlue()) * s);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> BreathStormFog.clientStorms = java.util.List.of());
    }

    private record Thick(float strength, float far) {}

    /** The fog as last drawn: eased in time toward what the storm asks for, so going in or out never snaps it. */
    private static float easedStrength = 0.0F, lastFar = 1024.0F;
    private static long lastNanos;

    /** 0..1: how strongly the storm's fog is drawn now ({@link Starveil}'s haze gives way to it). */
    static float drawn() {
        return easedStrength;
    }

    /** The storm fog to draw now: {@link #raw} eased every frame; null once it has fully cleared. */
    private static Thick thickest(net.minecraft.world.phys.Vec3 eye) {
        Thick want = raw(eye);
        long now = System.nanoTime();
        double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
        lastNanos = now;
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.END) {
            easedStrength = 0.0F;
            return null;
        }
        double tau = EndOverhaulConfig.stormFogEaseSeconds();
        // The far plane eases too, so switching from one storm's fog to another's never snaps it.
        if (want != null) lastFar = easedStrength <= 0.002F ? want.far : StormFogCurve.ease(lastFar, want.far, dt, tau);
        easedStrength = StormFogCurve.ease(easedStrength, want == null ? 0.0F : want.strength, dt, tau);
        if (easedStrength <= 0.002F) return null;
        return new Thick(easedStrength, lastFar);
    }

    /** The storm that hides the most at the camera, or null when none reaches it (or not in the End). */
    private static Thick raw(net.minecraft.world.phys.Vec3 eye) {
        var level = Minecraft.getInstance().level;
        var storms = BreathStormFog.clientStorms;
        // the player's own config can turn the fog off for them (kill.breathStormFog in their copy of the file)
        if (level == null || level.dimension() != Level.END || !EndOverhaulConfig.breathStormFog()) return null;
        long now = level.getGameTime();
        Thick best = null;
        float bestFar = Float.MAX_VALUE;
        // Inside the living storm's deck (BreathSky) the same violet haze closes in, so a body is never seen from within.
        float haze = EndOverhaulConfig.deckFogDistance() > 0 ? BreathSky.haze(eye) : 0.0F;
        if (haze > 0.001F) {
            bestFar = StormFogCurve.blend(1024.0F, EndOverhaulConfig.deckFogDistance(), haze);
            best = new Thick(haze, EndOverhaulConfig.deckFogDistance());
        }
        // So does a storm bank of the sky layer (SkyStorms), the thicker the deeper the eye is in it.
        float bank = SkyStorms.haze(eye);
        if (bank > 0.001F) {
            float far = StormFogCurve.blend(1024.0F, SkyStormConfig.fogDistance(), bank);
            if (far < bestFar) {
                bestFar = far;
                best = new Thick(bank, SkyStormConfig.fogDistance());
            }
        }
        for (BreathStormFog.ClientStorm s : storms) {
            float k = s.strength(eye.x, eye.y, eye.z, now);
            if (k <= 0.001F) continue;
            float far = StormFogCurve.blend(1024.0F, s.far(), k);
            if (far < bestFar) {
                bestFar = far;
                best = new Thick(k, s.far());
            }
        }
        return best;
    }
}
