package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import io.github.rowena151.endoverhaul.mixin.MapItemSavedDataInvoker;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/**
 * Turns the item into the Cluster Chart for the cluster at the loot origin: an Overworld map centered on the main
 * stronghold, wide enough for the whole domain, marking the stronghold (where the Eyrie stands at 8×) and every
 * satellite. A map, not a screen: no GUI, it is read in the hand.
 */
public class ClusterChartFunction extends LootItemConditionalFunction {
    public static final MapCodec<ClusterChartFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, ClusterChartFunction::new));

    public ClusterChartFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType<ClusterChartFunction> getType() {
        return ModLoot.CLUSTER_CHART.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        ServerLevel level = ctx.getLevel();
        if (origin == null) return stack;
        // A vault's display roll (no player): a plain chart, no new map data each time the display cycles.
        if (!ctx.hasParam(LootContextParams.THIS_ENTITY)
                && level.getBlockEntity(BlockPos.containing(origin)) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity) {
            ItemStack plain = new ItemStack(Items.MAP);
            plain.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.cluster_chart"));
            return plain;
        }
        ItemStack chart = chartAt(level, origin.x, origin.z);
        return chart == null ? stack : chart;
    }

    /** The chart of the cluster under (x, z) in {@code level}'s own coordinates (mapped to the Overworld), or null. */
    public static ItemStack chartAt(ServerLevel level, double x, double z) {
        if (level.dimension() == Level.OVERWORLD) return chart(level, x, z);
        // Elsewhere (the Keeper's vault in the End): the chart of the cluster under this spot, mapped down to the Overworld.
        var xz = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.scale().scale(level.dimension().location().toString(),
                Level.OVERWORLD.location().toString(), x, z);
        return xz.isPresent() ? chart(level.getServer().overworld(), xz.get()[0], xz.get()[1]) : null;
    }

    public static ItemStack chart(ServerLevel level, double x, double z) {
        ClusterLattice l = EndLattice.get(level.getServer());
        Cluster c = l.nearestCluster(x, z);
        // Centered exactly on the stronghold (vanilla would snap to its 2,048-block grid and drop satellites off the
        // edge). Scale 4 shows ±1,008 blocks of markers, more than a domain's radius.
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        MapId id = level.getFreeMapId();
        level.setMapData(id, MapItemSavedDataInvoker.endoverhaul$create(c.centerX(), c.centerZ(), (byte) 4, true, true, false, Level.OVERWORLD));
        map.set(DataComponents.MAP_ID, id);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, new BlockPos(c.centerX(), 0, c.centerZ()), "eyrie", MapDecorationTypes.TARGET_X);
        for (Satellite s : c.satellites())
            MapItemSavedData.addTargetDecoration(map, new BlockPos(s.x(), 0, s.z()), "satellite_" + s.index(), MapDecorationTypes.TARGET_POINT);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.cluster_chart"));
        map.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("tooltip.endoverhaul.cluster_chart").withStyle(ChatFormatting.GRAY))));
        return map;
    }
}
