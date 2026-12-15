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
 * Chorus Grove's reduced visibility (docs/11): a haze among the chorus, not over the whole domain. The grove biome
 * covers every living domain, so the haze applies only down among the plants (the camera near the ground) and thins
 * to nothing a few blocks up ({@code biomes.groveHazeClear}); from an island's edge, in the air or on a dragon's tail, you see as far
 * as your render distance allows.
 */
public final class GroveFog {
    private GroveFog() {}

    private static final ResourceKey<Biome> GROVE = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, EndOverhaul.id("chorus_grove"));
    /** The haze's current far plane, eased so passing over a chorus plant or an island edge does not pop it. */
    private static float eased = Float.NaN;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
            var level = Minecraft.getInstance().level;
            if (level == null || e.getCamera().getEntity() == null) {
                eased = Float.NaN;
                return;
            }
            float vanilla = e.getFarPlaneDistance();
            float target = vanilla;
            var at = e.getCamera().getBlockPosition();
            if (level.getBiome(at).is(GROVE)) {
                float clear = EndOverhaulConfig.groveHazeClear();
                float t = Mth.clamp(groundBelow(level, e.getCamera().getPosition(), clear) / clear, 0.0F, 1.0F);
                target = Mth.lerp(t * t, EndOverhaulConfig.groveFogDistance(), vanilla);
            }
            eased = Float.isNaN(eased) ? target : eased + (target - eased) * 0.08F;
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
