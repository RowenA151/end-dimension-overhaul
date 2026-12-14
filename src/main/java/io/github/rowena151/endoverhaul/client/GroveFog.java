package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Chorus Grove's reduced visibility (docs/11): the fog closes in while the camera is in a grove. */
public final class GroveFog {
    private GroveFog() {}

    private static final ResourceKey<Biome> GROVE = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, EndOverhaul.id("chorus_grove"));

    static void register() {
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            var level = Minecraft.getInstance().level;
            if (level == null || e.getCamera().getEntity() == null) return;
            if (!level.getBiome(e.getCamera().getBlockPosition()).is(GROVE)) return;
            float far = Math.min(e.getFarPlaneDistance(), EndOverhaulConfig.groveFogDistance());
            if (far >= e.getFarPlaneDistance()) return;
            e.setFarPlaneDistance(far);
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * 0.3F));
            e.setCanceled(true);
        });
    }
}
