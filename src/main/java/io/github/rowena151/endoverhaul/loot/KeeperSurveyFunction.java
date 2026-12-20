package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.mixin.MapItemSavedDataInvoker;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import io.github.rowena151.endoverhaul.structure.KeeperSurvey;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import java.util.List;
import java.util.Optional;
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
 * The Keeper's Survey (audit 2026-12-19, "the Keeper hunt"): turns the item into a map of the End centred on the
 * nearest Keeper's dungeon, with a red X on its hall and the islands round it drawn in from the seed. Found in the
 * Threshold Stronghold's chest (searched from the chest's End position) and in the Keeper's vault with {@code next}
 * set, where it skips the vault's own dungeon and leads to the next one. The search ({@link KeeperSurvey}) generates
 * and loads no chunk. With no dungeon in reach it becomes the Cluster Chart instead. A map, not a screen.
 */
public class KeeperSurveyFunction extends LootItemConditionalFunction {
    public static final MapCodec<KeeperSurveyFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(Codec.BOOL.optionalFieldOf("next", false).forGetter(f -> f.next)).apply(i, KeeperSurveyFunction::new));

    private final boolean next;

    public KeeperSurveyFunction(List<LootItemCondition> conditions, boolean next) {
        super(conditions);
        this.next = next;
    }

    @Override
    public LootItemFunctionType<KeeperSurveyFunction> getType() {
        return ModLoot.KEEPER_SURVEY.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        ServerLevel level = ctx.getLevel();
        if (origin == null) return stack;
        // A vault's display roll (no player): show a plain survey, search nothing and make no map.
        if (!ctx.hasParam(LootContextParams.THIS_ENTITY) && level.getBlockEntity(BlockPos.containing(origin)) instanceof VaultBlockEntity) return named(Items.MAP);
        if (!next && ctx.getRandom().nextDouble() >= KeeperCombatConfig.strongholdSurveyChance()) return ItemStack.EMPTY;
        ServerLevel end = level.getServer().getLevel(Level.END);
        if (end == null) return stack;
        double x = origin.x, z = origin.z;
        if (level.dimension() != Level.END) {
            var xz = EndOverhaulConfig.scale().scale(level.dimension().location().toString(), Level.END.location().toString(), x, z);
            if (xz.isEmpty()) return stack;
            x = xz.get()[0];
            z = xz.get()[1];
        }
        Optional<KeeperSurvey.Found> hall = KeeperSurvey.nearest(end, x, z, next ? KeeperCombatConfig.surveySkipOwn() : 0);
        if (hall.isEmpty()) {
            ItemStack chart = ClusterChartFunction.chartAt(level, origin.x, origin.z);
            return chart == null ? stack : chart;
        }
        return survey(end, hall.get().hall());
    }

    private static ItemStack named(net.minecraft.world.item.Item item) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.keeper_survey"));
        return s;
    }

    /** A Keeper's Survey of the dungeon whose hall is at {@code hall}: an End map centred on it, an X on the hall. */
    public static ItemStack survey(ServerLevel end, BlockPos hall) {
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        MapId id = end.getFreeMapId();
        byte scale = (byte) KeeperCombatConfig.surveyScale();
        MapItemSavedData data = MapItemSavedDataInvoker.endoverhaul$create(hall.getX(), hall.getZ(), scale, true, true, false, Level.END);
        if (KeeperCombatConfig.surveyPreview()) preview(EndLattice.get(end.getServer()), data, hall.getX(), hall.getZ(), 1 << scale);
        end.setMapData(id, data);
        map.set(DataComponents.MAP_ID, id);
        MapItemSavedData.addTargetDecoration(map, hall, "keeper", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.keeper_survey"));
        map.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("tooltip.endoverhaul.keeper_survey").withStyle(ChatFormatting.GRAY))));
        return map;
    }

    /** Draws the islands round (cx, cz) from the seed's island density: End Stone where land is, the void left blank. */
    private static void preview(ClusterLattice l, MapItemSavedData data, int cx, int cz, int step) {
        byte low = MapColor.SAND.getPackedId(MapColor.Brightness.LOW), mid = MapColor.SAND.getPackedId(MapColor.Brightness.NORMAL),
                high = MapColor.SAND.getPackedId(MapColor.Brightness.HIGH);
        for (int px = 0; px < 128; px++)
            for (int pz = 0; pz < 128; pz++) {
                int bx = cx + (px - 64) * step, bz = cz + (pz - 64) * step;
                float h = ClusterIslandsDensity.height(l, bx, bz);
                if (h <= 0) continue;
                data.setColor(px, pz, h > 40 ? high : h > 12 ? mid : low);
            }
    }
}
