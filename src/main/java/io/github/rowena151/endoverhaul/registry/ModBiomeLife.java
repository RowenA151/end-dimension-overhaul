package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.biomelife.BiomeSpawns;
import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Something to find and to fear in the thin biomes (docs/11, 2026-12-20): the wayfarer's urn feature and the biome spawns. */
public final class ModBiomeLife {
    private ModBiomeLife() {}

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> WAYFARER_URN = FEATURES.register("wayfarer_urn", WayfarerUrnFeature::new);

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
        NeoForge.EVENT_BUS.addListener(BiomeSpawns::onLevelTick);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.first.WellPulse::onLevelTick);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.lift.WindLift::onTick);
    }
}
