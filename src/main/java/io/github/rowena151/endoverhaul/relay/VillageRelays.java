package io.github.rowena151.endoverhaul.relay;

import com.mojang.datafixers.util.Pair;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.mixin.StructureTemplatePoolAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Villages may build an Ender Relay plot along a street (docs/10: Relays stand at village edges), weighted like a house:
 * an open pavilion or a lean-to kiosk, each in the village's own materials (scripts/village-relay-plots.py).
 */
public final class VillageRelays {
    private VillageRelays() {}

    public static final String TEMPLATE = EndOverhaul.MODID + ":village/ender_relay";

    /** The plots a village of kind {@code v} may build: its pavilion and its kiosk. Every one's name starts with {@link #TEMPLATE}. */
    public static List<String> templates(String v) {
        return List.of(v.equals("plains") ? TEMPLATE : TEMPLATE + "_" + v, TEMPLATE + "_kiosk_" + v);
    }
    public static final List<String> VILLAGES = List.of("plains", "desert", "savanna", "snowy", "taiga");

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> inject(e.getServer()));
    }

    /** Adds the Relay plot to each village's houses pool, once per server start. Returns how many pools took it. */
    public static int inject(MinecraftServer server) {
        int weight = EndOverhaulConfig.relayVillageWeight();
        if (weight <= 0) return 0;
        Registry<StructureTemplatePool> pools = server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        int n = 0;
        for (String v : VILLAGES) {
            StructureTemplatePool pool = pools.get(ResourceLocation.withDefaultNamespace("village/" + v + "/houses"));
            if (pool == null || holds(pool)) continue;
            StructureTemplatePoolAccessor a = (StructureTemplatePoolAccessor) pool;
            List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(a.endoverhaul$rawTemplates());
            // The weight is the plot's, shared between its two layouts (the pavilion takes the odd one).
            List<String> plots = templates(v);
            for (int i = 0; i < plots.size(); i++) {
                int w = weight / plots.size() + (i < weight % plots.size() ? 1 : 0);
                if (w <= 0) continue;
                StructurePoolElement element = StructurePoolElement.single(plots.get(i)).apply(StructureTemplatePool.Projection.RIGID);
                for (int j = 0; j < w; j++) a.endoverhaul$templates().add(element);
                raw.add(Pair.of(element, w));
            }
            a.endoverhaul$setRawTemplates(raw);
            n++;
        }
        return n;
    }

    /** Whether the pool already offers the Relay plot. */
    public static boolean holds(StructureTemplatePool pool) {
        for (StructurePoolElement el : ((StructureTemplatePoolAccessor) pool).endoverhaul$templates())
            if (el.toString().contains(TEMPLATE)) return true;
        return false;
    }
}
