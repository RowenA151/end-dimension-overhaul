package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Entity Texture Features (optional, client): a bundled resource pack, on by default when ETF is installed, gives the
 * End's mobs three variants each (pale, deep, mottled; some leaning on a biome) and glow that follows the variant. Made by
 * scripts/etf-pack.py from the mob textures; without ETF it isn't offered at all. EMF needs nothing: these mobs don't
 * use vanilla models for it to replace. Our GeckoLib mobs' _e glow layers are drawn by {@link EtfGlowLayer}.
 */
public final class EtfPack {
    private EtfPack() {}

    public static final String MODID = "entity_texture_features";

    public static void register(IEventBus modBus) {
        modBus.addListener((AddPackFindersEvent e) -> {
            if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
            // The 3D flora models are the default; this optional pack brings back the old flat sprites (T8).
            e.addPackFinders(EndOverhaul.id("resourcepacks/flat_flora"), PackType.CLIENT_RESOURCES,
                    Component.literal("End Overhaul: flat flora"), PackSource.BUILT_IN, false, Pack.Position.TOP);
            // packs/endoverhaul3d, copied in by the build: every flat item in 3D, off until the player picks it.
            e.addPackFinders(EndOverhaul.id("resourcepacks/endoverhaul3d"), PackType.CLIENT_RESOURCES,
                    Component.literal("End Overhaul: 3D items"), PackSource.BUILT_IN, false, Pack.Position.TOP);
            if (!ModList.get().isLoaded(MODID)) return;
            e.addPackFinders(EndOverhaul.id("resourcepacks/etf_variants"), PackType.CLIENT_RESOURCES,
                    Component.literal("End Overhaul: mob variants"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        });
    }
}
