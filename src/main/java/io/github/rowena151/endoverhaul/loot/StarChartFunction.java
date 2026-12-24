package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.mixin.MapItemSavedDataInvoker;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import io.github.rowena151.endoverhaul.skylayer.SkyAerie;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/**
 * The Star Chart (docs/22): turns the item into a map of the End's sky centred on one of the nearest Elder Aeries, with an X on it
 * and the crags of its High Roost drawn over the land below. From the Starward Observatory's vault: those who counted the
 * dragons there knew where the eldest of them nested. Worked out from the seed alone; no chunk is made or loaded.
 * With no Aerie in reach it is a First Trinket instead.
 */
public class StarChartFunction extends LootItemConditionalFunction {
    public static final MapCodec<StarChartFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, StarChartFunction::new));

    public StarChartFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType<StarChartFunction> getType() {
        return ModLoot.STAR_CHART.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        ServerLevel level = ctx.getLevel();
        if (origin == null || level.dimension() != Level.END) return stack;
        // a vault's display roll (no player): no new map data each time the display cycles
        if (!ctx.hasParam(LootContextParams.THIS_ENTITY) && level.getBlockEntity(BlockPos.containing(origin)) instanceof VaultBlockEntity) return stack;
        List<SkyLayout.Roost> near = nearest(EndLattice.get(level.getServer()), origin.x, origin.z);
        if (near.isEmpty()) return new ItemStack(ModFirst.FIRST_TRINKET.get());
        return chart(level, near.get(ctx.getRandom().nextInt(Math.min(near.size(), SkyConfig.starChartAmong()))));
    }

    /** The High Roosts with an Elder Aerie in the clusters round (x, z) in the End, the nearest Aerie first. */
    public static List<SkyLayout.Roost> nearest(ClusterLattice lattice, double x, double z) {
        List<SkyLayout.Roost> found = new ArrayList<>();
        if (!SkyConfig.islands()) return found;
        double e = lattice.settings().endScale();
        for (Cluster c : lattice.clustersAround(x / e, z / e, 2)) {
            SkyLayout.Roost r = SkyLayout.roost(lattice, SkyConfig.layout(), c);
            if (r.aerie() != null) found.add(r);
        }
        found.sort(Comparator.comparingDouble(r -> off(r, x, z)));
        return found;
    }

    private static double off(SkyLayout.Roost r, double x, double z) {
        return Math.hypot(r.aerie().x() - x, r.aerie().z() - z);
    }

    /** The chart of {@code roost}'s Elder Aerie. */
    public static ItemStack chart(ServerLevel end, SkyLayout.Roost roost) {
        SkyAerie.Aerie a = roost.aerie();
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        MapId id = end.getFreeMapId();
        byte scale = (byte) SkyConfig.starChartScale();
        MapItemSavedData data = MapItemSavedDataInvoker.endoverhaul$create(a.x(), a.z(), scale, true, true, false, Level.END);
        KeeperSurveyFunction.preview(EndLattice.get(end.getServer()), data, a.x(), a.z(), 1 << scale);
        for (SkyLayout.Crag c : roost.crags()) disc(data, c.x(), c.z(), c.radius());
        end.setMapData(id, data);
        map.set(DataComponents.MAP_ID, id);
        MapItemSavedData.addTargetDecoration(map, new BlockPos(a.x(), a.base(), a.z()), "aerie", MapDecorationTypes.TARGET_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.star_chart"));
        map.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("tooltip.endoverhaul.star_chart").withStyle(ChatFormatting.GRAY))));
        return map;
    }

    /** An island of the sky, in violet over the land's yellow. */
    private static void disc(MapItemSavedData data, int x, int z, int radius) {
        int step = 1 << data.scale;
        double r = Math.max(0.75, radius / (double) step), px = 64 + (x - data.centerX) / (double) step, pz = 64 + (z - data.centerZ) / (double) step;
        for (int i = (int) Math.max(0, px - r); i <= Math.min(127, px + r); i++)
            for (int j = (int) Math.max(0, pz - r); j <= Math.min(127, pz + r); j++) {
                double d = Math.hypot(i - px, j - pz);
                if (d <= r) data.setColor(i, j, MapColor.COLOR_PURPLE.getPackedId(d > r - 1 ? MapColor.Brightness.NORMAL : MapColor.Brightness.HIGH));
            }
    }
}
