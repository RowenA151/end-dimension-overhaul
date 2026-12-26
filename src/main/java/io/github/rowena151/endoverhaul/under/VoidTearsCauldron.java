package io.github.rowena151.endoverhaul.under;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A Cauldron of Void Tears (plan Dec 21, Weeping Grotto): filled a level at a time by a Weeping Stone dripping above it
 * in the End. A glass bottle takes one of its three levels as a Bottle of Void Tears: the End's renewable tear tap.
 * Nothing pours tears in by hand, so tears are still never placed outside the End.
 */
public class VoidTearsCauldron extends LayeredCauldronBlock {
    public static final CauldronInteraction.InteractionMap INTERACTIONS = CauldronInteraction.newInteractionMap("endoverhaul_void_tears");

    static {
        INTERACTIONS.map().put(Items.GLASS_BOTTLE, (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.VOID_TEARS_BOTTLE.get())));
                LayeredCauldronBlock.lowerFillLevel(state, level, pos);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.7F); // as from a pool
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    public VoidTearsCauldron(BlockBehaviour.Properties props) {
        super(Biome.Precipitation.NONE, INTERACTIONS, props);
    }

    /** A plain cauldron, as for water in one: it has no item of its own. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.CAULDRON);
    }
}
