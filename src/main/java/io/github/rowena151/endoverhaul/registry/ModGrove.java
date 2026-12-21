package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.GroveWither;
import io.github.rowena151.endoverhaul.chorus.WyrmClutches;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Chorus Grove rework (change plan Dec 20): the Wyrm Clutch feature, the clutches' life, the slain grove's withering. */
public final class ModGrove {
    private ModGrove() {}

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> WYRM_CLUTCH = FEATURES.register("wyrm_clutch", WyrmClutches.ClutchFeature::new);

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
        WyrmClutches.register();
        NeoForge.EVENT_BUS.addListener(GroveWither::onLevelTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> WyrmClutches.clear());
    }
}
