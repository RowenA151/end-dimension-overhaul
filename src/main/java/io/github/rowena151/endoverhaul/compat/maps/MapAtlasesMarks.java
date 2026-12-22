package io.github.rowena151.endoverhaul.compat.maps;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.mehvahdjukaar.moonlight.api.map.ExpandedMapData;
import net.mehvahdjukaar.moonlight.api.map.MapDataRegistry;
import net.mehvahdjukaar.moonlight.api.map.decoration.MLMapMarker;
import net.mehvahdjukaar.moonlight.api.map.decoration.SimpleMapMarker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import pepjebs.mapatlases.api.MapAtlasesApi;
import pepjebs.mapatlases.item.MapAtlasItem;

/**
 * Map Atlases: portals become Moonlight markers saved on the maps of the atlas the player carries, so they show in the
 * atlas and on its minimap, and go with the map. A locked atlas is left alone. Only {@link PortalMarks} refers to this
 * class, once the mod is loaded.
 */
final class MapAtlasesMarks {
    private MapAtlasesMarks() {}

    static void update(ServerPlayer player, PortalScan scan) {
        ItemStack atlas = MapAtlasesApi.getActiveAtlas(player);
        if (atlas.isEmpty() || MapAtlasItem.isLocked(atlas)) return;
        for (MapItemSavedData map : maps(player, atlas, scan)) update(player, map, scan);
    }

    /** The atlas's maps that hold a portal from the scan, or lie under the player's surroundings (for marks to clear). */
    private static Set<MapItemSavedData> maps(ServerPlayer player, ItemStack atlas, PortalScan scan) {
        Set<MapItemSavedData> out = Collections.newSetFromMap(new IdentityHashMap<>());
        for (BlockPos p : scan.portals().keySet()) out.add(MapAtlasesApi.getMapDataAt(atlas, player.level(), p.getX(), p.getZ()));
        if (scan.box() != null)
            for (int x : new int[] {scan.box().minX(), scan.box().maxX()})
                for (int z : new int[] {scan.box().minZ(), scan.box().maxZ()}) out.add(MapAtlasesApi.getMapDataAt(atlas, player.level(), x, z));
        out.remove(null);
        return out;
    }

    static void update(ServerPlayer player, MapItemSavedData map, PortalScan scan) {
        if (map.locked || map.dimension != player.level().dimension()) return;
        ExpandedMapData data = (ExpandedMapData) map;
        var types = MapDataRegistry.getMapDecorationRegistry(player.registryAccess());
        for (MLMapMarker<?> old : List.copyOf(data.ml$getCustomMarkers().values())) {
            var type = old.getType().unwrapKey().orElse(null);
            if (type == null || !type.location().getNamespace().equals(EndOverhaul.MODID)) continue;
            PortalScan.Portal now = scan.portals().get(old.getPos());
            if (now == null ? scan.covers(old.getPos()) : !type.location().getPath().equals(now.kind().id()) || !old.getDisplayName().equals(Optional.of(now.name()))) {
                data.ml$removeCustomMarker(old.getMarkerUniqueId());
                if (now != null) add(data, types, now); // unlocked, chained again or led elsewhere: a new icon in its place
            }
        }
        for (BlockPos p : scan.seen()) add(data, types, scan.portals().get(p));
    }

    private static void add(ExpandedMapData data,
            net.minecraft.core.Registry<net.mehvahdjukaar.moonlight.api.map.decoration.MLMapDecorationType<?, ?>> types, PortalScan.Portal p) {
        types.getHolder(EndOverhaul.id(p.kind().id())).ifPresent(type -> {
            // Saved with the map; never refreshed from the world by Moonlight, as the scan does that.
            var marker = new SimpleMapMarker(type, p.pos(), 0.0F, Optional.of(p.name()), Optional.of(false), Optional.of(true), false);
            if (!data.ml$getCustomMarkers().containsKey(marker.getMarkerUniqueId())) data.ml$addCustomMarker(marker);
        });
    }
}
