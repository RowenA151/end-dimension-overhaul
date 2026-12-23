package io.github.rowena151.endoverhaul.compat.workstations;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/**
 * Other mods' upgrades for a plain furnace (tag {@code endoverhaul:furnace_upgrades}: Iron Furnaces, Better Furnaces)
 * also work on a placed End Furnace. They ask for vanilla's own block, so the End Furnace stands in as one, contents and
 * fire included, while the item does its work. If the item leaves it alone, the End Furnace comes back with all it held.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID)
public final class FurnaceUpgrades {
    public static final TagKey<Item> UPGRADES = TagKey.create(Registries.ITEM, EndOverhaul.id("furnace_upgrades"));
    /** Tells the clients, but no neighbours: the stand-in is gone again within the click. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private FurnaceUpgrades() {}

    @SubscribeEvent
    static void onUse(UseItemOnBlockEvent e) {
        if (e.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK || !(e.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = e.getPos();
        if (!e.getItemStack().is(UPGRADES) || !level.getBlockState(pos).is(ModEndStone.END_FURNACE.get())) return;
        // Adventure mode asks what an item may be used on: that would be answered for the stand-in.
        if (e.getPlayer() != null && !e.getPlayer().mayBuild()) return;
        InteractionResult did = asFurnace(level, pos, () -> e.getItemStack().useOn(e.getUseOnContext()));
        e.cancelWithResult(switch (did) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL;
            case PASS -> ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> ItemInteractionResult.FAIL;
        });
    }

    /** Does {@code work} while a plain furnace stands in for the End Furnace at {@code pos}. Public for tests. */
    public static InteractionResult asFurnace(ServerLevel level, BlockPos pos, Supplier<InteractionResult> work) {
        swap(level, pos, Blocks.FURNACE);
        try {
            return work.get();
        } finally {
            if (level.getBlockState(pos).is(Blocks.FURNACE)) swap(level, pos, ModEndStone.END_FURNACE.get());
        }
    }

    /** One furnace for another in place, nothing dropped: facing, fire, items, progress and stored XP go along. */
    private static void swap(ServerLevel level, BlockPos pos, Block to) {
        BlockState old = level.getBlockState(pos);
        var from = level.getBlockEntity(pos);
        var data = from == null ? null : from.saveCustomOnly(level.registryAccess());
        var parts = from == null ? null : from.components();
        level.removeBlockEntity(pos); // before the block goes, or it spills its items
        level.setBlock(pos, to.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, old.getValue(AbstractFurnaceBlock.FACING))
                .setValue(AbstractFurnaceBlock.LIT, old.getValue(AbstractFurnaceBlock.LIT)), QUIET);
        var now = level.getBlockEntity(pos);
        if (now == null || data == null) return;
        now.loadCustomOnly(data, level.registryAccess());
        now.setComponents(parts);
        now.setChanged();
    }
}
