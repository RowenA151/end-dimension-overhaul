package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Chorus Grove's reduced visibility (docs/11): a haze among the chorus, not over the whole domain. The grove biome
 * covers every living domain, so the haze applies only down among the plants (the camera near the ground) and thins
 * to nothing {@link #CLEAR_ABOVE} blocks up; from an island's edge, in the air or on a dragon's tail, you see as far
 * as your render distance allows.
 */
public final class GroveFog {
    private GroveFog() {}

    private static final ResourceKey<Biome> GROVE = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, EndOverhaul.id("chorus_grove"));
    /** Blocks above the ground at which the haze is gone. */
    static final float CLEAR_ABOVE = 24.0F;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            var level = Minecraft.getInstance().level;
            if (level == null || e.getCamera().getEntity() == null) return;
            var at = e.getCamera().getBlockPosition();
            if (!level.getBiome(at).is(GROVE)) return;
            float above = (float) e.getCamera().getPosition().y - level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
            float t = Mth.clamp(above / CLEAR_ABOVE, 0.0F, 1.0F);
            float far = Mth.lerp(t * t, EndOverhaulConfig.groveFogDistance(), e.getFarPlaneDistance());
            if (far >= e.getFarPlaneDistance()) return;
            e.setFarPlaneDistance(far);
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * 0.5F));
            e.setCanceled(true);
        });
    }
}
