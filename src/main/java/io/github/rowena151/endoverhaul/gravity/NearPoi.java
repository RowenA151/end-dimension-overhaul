package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.mixin.SectionStorageInvoker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiSection;
import net.minecraft.world.entity.ai.village.poi.PoiType;

/**
 * Points of interest close by. {@code PoiManager.getInRange} asks for every section of each column it looks at, and the
 * End's columns are over twice as tall as vanilla's: a search of 12 blocks looked at hundreds of sections where eight or
 * so can hold an answer, for every creature in a sky biome twice a second.
 */
public final class NearPoi {
    private NearPoi() {}

    /** The points of {@code type} within {@code reach} blocks of {@code pos}, in {@code getInRange}'s order. */
    public static List<BlockPos> within(ServerLevel level, ResourceKey<PoiType> type, BlockPos pos, int reach) {
        List<BlockPos> out = new ArrayList<>();
        SectionStorageInvoker pois = (SectionStorageInvoker) level.getPoiManager();
        double most = (double) reach * reach;
        int x0 = SectionPos.blockToSectionCoord(pos.getX() - reach), x1 = SectionPos.blockToSectionCoord(pos.getX() + reach);
        int y0 = SectionPos.blockToSectionCoord(pos.getY() - reach), y1 = SectionPos.blockToSectionCoord(pos.getY() + reach);
        int z0 = SectionPos.blockToSectionCoord(pos.getZ() - reach), z1 = SectionPos.blockToSectionCoord(pos.getZ() + reach);
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++)
                for (int y = y0; y <= y1; y++) {
                    var section = pois.endoverhaul$getOrLoad(SectionPos.asLong(x, y, z));
                    if (section.isEmpty()) continue;
                    ((PoiSection) section.get()).getRecords(h -> h.is(type), PoiManager.Occupancy.ANY).forEach(r -> {
                        if (r.getPos().distSqr(pos) <= most) out.add(r.getPos());
                    });
                }
        return out;
    }
}
