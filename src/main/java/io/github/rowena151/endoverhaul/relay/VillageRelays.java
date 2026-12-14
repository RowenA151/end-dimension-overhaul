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

/** Villages may build an Ender Relay plot along a street (docs/10: Relays stand at village edges), weighted like a house. */
public final class VillageRelays {
    private VillageRelays() {}

    public static final String TEMPLATE = EndOverhaul.MODID + ":village/ender_relay";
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
            StructurePoolElement element = StructurePoolElement.single(TEMPLATE).apply(StructureTemplatePool.Projection.RIGID);
            StructureTemplatePoolAccessor a = (StructureTemplatePoolAccessor) pool;
            for (int i = 0; i < weight; i++) a.endoverhaul$templates().add(element);
            List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(a.endoverhaul$rawTemplates());
            raw.add(Pair.of(element, weight));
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
