package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.client.renderer.FogRenderer;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Chorus Grove's reduced visibility (docs/11): a haze among the chorus, not over the whole domain. It follows the life
 * value living dragons give a spot (V1-A: thick where life is full, gone where there is none, fading after a kill), and
 * applies only down among the plants (the camera near the ground) and thins
 * to nothing a few blocks up ({@code biomes.groveHazeClear}); from an island's edge, in the air or on a dragon's tail, you see as far
 * as your render distance allows.
 */
public final class GroveFog {
    private GroveFog() {}

    /** The haze's current far plane, eased so passing over a chorus plant or an island edge does not pop it. */
    private static float eased = Float.NaN;
    private static long lastNanos;
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> lastDimension;
    private static net.minecraft.world.phys.Vec3 lastEye;
    /** A camera move longer than this in one frame is a jump, not flight, blocks. */
    private static final double JUMP = 48.0;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
            var level = Minecraft.getInstance().level;
            if (level == null || e.getCamera().getEntity() == null) {
                eased = Float.NaN;
                return;
            }
            float vanilla = e.getFarPlaneDistance();
            // A new dimension or a long jump (teleport, respawn) starts fresh: only moving through the world eases.
            var eyeAt = e.getCamera().getPosition();
            if (level.dimension() != lastDimension || lastEye == null || lastEye.distanceToSqr(eyeAt) > JUMP * JUMP) eased = Float.NaN;
            lastDimension = level.dimension();
            lastEye = eyeAt;
            // How deep among the grove's chorus the camera is (0..1), averaged over the ground under it and a ring of
            // points round it: flying off an island's edge the haze thins over a few blocks, not at the edge's block.
            var eye = e.getCamera().getPosition();
            float clear = EndOverhaulConfig.groveHazeClear();
            double spread = EndOverhaulConfig.groveHazeSpread();
            float among = 0.0F;
            int samples = spread > 0 ? 5 : 1;
            for (int i = 0; i < samples; i++) {
                double ox = i == 0 ? 0 : (i == 1 ? spread : i == 2 ? -spread : 0), oz = i == 3 ? spread : i == 4 ? -spread : 0;
                var at = net.minecraft.core.BlockPos.containing(eye.x + ox, eye.y, eye.z + oz);
                // The haze follows the life living dragons give the spot (V1-A), not the biome: it thins toward a
                // domain's edge and fades over the days after its dragon is killed.
                float life = (float) io.github.rowena151.endoverhaul.domain.DomainSync.clientLife(level.dimension(), at.getX() + 0.5, at.getZ() + 0.5);
                if (life <= EndOverhaulConfig.lifeHazeMin()) continue;
                float up = Mth.clamp(groundBelow(level, eye.add(ox, 0, oz), clear) / clear, 0.0F, 1.0F);
                among += life * (1.0F - io.github.rowena151.endoverhaul.domain.StormFogCurve.smooth(up));
            }
            among /= samples;
            // A Hush (T14) lifts the grove's haze.
            among *= (float) (1.0 - WeatherClient.factor(io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH) * EndOverhaulConfig.hushFogLift());
            float target = Mth.lerp(among, vanilla, EndOverhaulConfig.groveFogDistance());
            // Eased in time, the same at any frame rate.
            long now = System.nanoTime();
            double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
            lastNanos = now;
            eased = io.github.rowena151.endoverhaul.domain.StormFogCurve.ease(eased, target, dt, EndOverhaulConfig.groveHazeEaseSeconds());
            float far = Math.min(eased, vanilla);
            if (far >= vanilla - 0.5F) return;
            // the near plane keeps vanilla's ratio and only closes to half the far plane in the full haze (no pop)
            float grove = Math.min(EndOverhaulConfig.groveFogDistance(), vanilla);
            float[] planes = io.github.rowena151.endoverhaul.domain.StormFogCurve.planes(e.getNearPlaneDistance(), vanilla, grove,
                    io.github.rowena151.endoverhaul.domain.StormFogCurve.strengthOf(vanilla, grove, far), 0.5F);
            e.setNearPlaneDistance(planes[0]);
            e.setFarPlaneDistance(planes[1]);
            e.setCanceled(true);
        });
    }

    /** Blocks from the camera down to the first solid block beneath it, or {@code clear} if there is none that close. */
    private static float groundBelow(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 eye, float clear) {
        var pos = new net.minecraft.core.BlockPos.MutableBlockPos(Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z));
        int steps = Mth.ceil(clear);
        for (int i = 0; i <= steps && pos.getY() >= level.getMinBuildHeight(); i++, pos.move(0, -1, 0)) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return (float) (eye.y - (pos.getY() + 1));
        }
        return clear;
    }
}
