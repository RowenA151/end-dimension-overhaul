package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.registry.ModBrewer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** A cauldron an Ingestor has poured its culture into, three bottles deep. A glass bottle takes a level ({@link Cultures#bottled}). */
public class CultureCauldronBlock extends LayeredCauldronBlock implements EntityBlock {
    public static final CauldronInteraction.InteractionMap INTERACTIONS = CauldronInteraction.newInteractionMap("endoverhaul_culture");

    static {
        INTERACTIONS.map().put(Items.GLASS_BOTTLE, (state, level, pos, player, hand, stack) -> {
            if (!(level.getBlockEntity(pos) instanceof CultureCauldronBlockEntity be) || be.culture().isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, Cultures.bottled(be.culture())));
                LayeredCauldronBlock.lowerFillLevel(state, level, pos);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    public CultureCauldronBlock(BlockBehaviour.Properties props) {
        super(Biome.Precipitation.NONE, INTERACTIONS, props);
    }

    /** Whether a dose of {@code culture} fits in the block at {@code pos}: an empty cauldron, or one of the same culture with room. */
    public static boolean takes(LevelReader level, BlockPos pos, ItemStack culture) {
        BlockState s = level.getBlockState(pos);
        if (s.is(Blocks.CAULDRON)) return true;
        return s.is(ModBrewer.CULTURE_CAULDRON.get()) && s.getValue(LEVEL) < MAX_FILL_LEVEL
                && level.getBlockEntity(pos) instanceof CultureCauldronBlockEntity be && ItemStack.isSameItemSameComponents(be.culture(), culture);
    }

    /** Pours one dose in; false (and nothing changes) if it no longer fits. */
    public static boolean pourInto(ServerLevel level, BlockPos pos, ItemStack culture) {
        if (culture.isEmpty() || !takes(level, pos, culture)) return false;
        BlockState s = level.getBlockState(pos);
        if (s.is(Blocks.CAULDRON)) {
            level.setBlockAndUpdate(pos, ModBrewer.CULTURE_CAULDRON.get().defaultBlockState());
            if (level.getBlockEntity(pos) instanceof CultureCauldronBlockEntity be) be.setCulture(culture);
        } else level.setBlockAndUpdate(pos, s.cycle(LEVEL));
        level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CultureCauldronBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.CAULDRON);
    }
}
