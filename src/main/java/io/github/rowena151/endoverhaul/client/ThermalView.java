package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylayer.ThermalSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The Breath Thermals (docs/22) as something you can see and aim for: a tall column of drifting smoke, as a signal
 * campfire sends up. While the dragon fights the smoke sinks instead. Puffs start all along the column that
 * {@link ThermalSync} told us of, so it stands whole as soon as it is near.
 */
public final class ThermalView {
    private ThermalView() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ThermalSync.client = ThermalSync.View.EMPTY);
    }

    private static void tick(Minecraft mc) {
        ThermalSync.View v = ThermalSync.client;
        if (v.columns().length == 0 || mc.level == null || mc.isPaused() || mc.level.dimension() != Level.END) return;
        ParticleStatus status = mc.options.particles().get();
        double share = status == ParticleStatus.ALL ? 1 : status == ParticleStatus.DECREASED ? 0.6 : 0.3;
        double each = share * SkyConfig.thermalPuffs() / SkyConfig.thermalPuffTicks(), drift = SkyConfig.thermalRise() * 0.5;
        double view = SkyConfig.thermalViewDistance();
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        RandomSource r = mc.level.random;
        for (int i = 0; i + 3 < v.columns().length; i += 4) {
            double x = v.columns()[i] + 0.5, z = v.columns()[i + 1] + 0.5;
            int bottom = v.columns()[i + 2], top = v.columns()[i + 3];
            if ((x - eye.x) * (x - eye.x) + (z - eye.z) * (z - eye.z) > view * view) continue;
            int n = (int) each + (r.nextDouble() < each - (int) each ? 1 : 0);
            for (int k = 0; k < n; k++) {
                double y = bottom + r.nextDouble() * (top - bottom);
                if (r.nextDouble() >= seen(eye.y, y)) continue;
                mc.particleEngine.createParticle(ModWeather.THERMAL_SMOKE.get(), x + (r.nextDouble() - 0.5) * 2.4, y,
                        z + (r.nextDouble() - 0.5) * 2.4, 0, (v.down() ? -drift : drift) * (0.8 + 0.4 * r.nextDouble()), 0);
            }
        }
    }

    /** The Starveil between the eye and height {@code y}: from below the column thins out into the band, from above its foot is sparse. */
    private static double seen(double eye, double y) {
        if (!SkyConfig.veil()) return 1;
        int lo = SkyConfig.veilBottom(), veil = SkyConfig.veilY();
        if (eye < lo) return Mth.clamp((veil - y) / (veil - lo), 0, 1);
        if (eye > veil && y < veil) return Math.max(0.35, 1 - (veil - y) / 24 * 0.65);
        return 1;
    }
}
