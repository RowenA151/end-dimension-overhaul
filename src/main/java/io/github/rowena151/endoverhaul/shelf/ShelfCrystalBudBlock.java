package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.ShelfHomeConfig;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

/**
 * A Shelf Crystal Bud (Crystal Shelf): small, medium, large, then a full cluster, shaped like amethyst buds and placed
 * on any face. It grows one stage at a time, but only inside a Drift Crystal's field: the field does the job of a
 * budding block. A grown crystal's field grows it at {@code shelf.budGrowthChance}; a working placed one's at
 * {@code shelfHome.placedBudGrowth} of that, and only while the crystal can pay {@code shelfHome.budXp} from its store. A full cluster mined without Silk Touch drops {@code shelf.clusterDrops} Shelf Crystal.
 */
public class ShelfCrystalBudBlock extends AmethystClusterBlock {
    /** The next stage, or null for the full cluster. */
    @Nullable
    private final Supplier<? extends Block> next;

    public ShelfCrystalBudBlock(float height, float offset, @Nullable Supplier<? extends Block> next, Properties p) {
        super(height, offset, p);
        this.next = next;
    }

    /** Whether this stage can still grow. */
    public boolean grows() {
        return next != null;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return next != null;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (next == null) return;
        double roll = r.nextDouble(), chance = EndOverhaulConfig.shelfBudGrowth();
        if (roll >= chance) return;
        if (DriftFields.inNaturalField(level, pos)) {
            grow(level, pos, state);
            return;
        }
        // A working placed field grows it at a share of the chance, and its crystal pays the stage from its XP store.
        if (roll >= chance * ShelfHomeConfig.placedBudGrowth()) return;
        int cost = ShelfHomeConfig.budXp();
        DriftFields.payingFieldAt(level, pos, cost).ifPresent(be -> {
            be.spend(cost);
            grow(level, pos, state);
            // Whoever stands in the home field saw it pay for the growth.
            BlockPos c = be.getBlockPos();
            double rad = DriftFields.radius(be.getBlockState());
            for (var p : level.players())
                if (p.distanceToSqr(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5) <= rad * rad)
                    io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.HOME_FIELD_BUD);
        });
    }

    /** Grows this bud one stage in place, keeping its facing and water. */
    public void grow(ServerLevel level, BlockPos pos, BlockState state) {
        if (next == null) return;
        level.setBlock(pos, next.get().defaultBlockState().setValue(FACING, state.getValue(FACING)).setValue(WATERLOGGED, state.getValue(WATERLOGGED)), Block.UPDATE_ALL);
    }

    /** The loot table gives the cluster one Shelf Crystal without Silk Touch; the count comes from the config. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (next == null) for (ItemStack s : drops) if (s.is(ModShelf.SHELF_CRYSTAL_ITEM.get())) s.setCount(EndOverhaulConfig.shelfClusterDrops());
        drops.removeIf(ItemStack::isEmpty);
        return drops;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul." + BuiltInRegistries.BLOCK.getKey(this).getPath()).withStyle(ChatFormatting.GRAY));
    }
}
