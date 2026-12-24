package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.bloom.GroveFloorBlock;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An open Breathbloom an Ingestor has poured a dose of its culture into (Rowen 2026-12-22: it "also needs to pour into
 * some end item that spawns naturally"). A glass bottle takes the dose ({@link Cultures#bottled}) and leaves the bloom as
 * it was, its own breath still in it. Any XP the bloom held drops as the liquid goes in.
 */
public class CultureBloomBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

    public CultureBloomBlock(Properties props) {
        super(props);
    }

    /** Whether the block at {@code pos} is a bloom that can hold a dose: an open one, with nothing poured in it. */
    public static boolean takes(LevelReader level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.is(ModBloom.BREATHBLOOM.get()) && s.getValue(BreathbloomBlock.OPEN);
    }

    /** Pours one dose in; false (and nothing changes) if the bloom is shut, full or gone. */
    public static boolean pourInto(ServerLevel level, BlockPos pos, ItemStack culture) {
        if (culture.isEmpty() || !takes(level, pos)) return false;
        level.setBlockAndUpdate(pos, ModBrewer.CULTURE_BLOOM.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof CultureCauldronBlockEntity be) be.setCulture(culture);
        level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(Items.GLASS_BOTTLE) || !(level.getBlockEntity(pos) instanceof CultureCauldronBlockEntity be) || be.culture().isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, Cultures.bottled(be.culture())));
            // Open again; it reads its domain on the next tick and shuts if that has died meanwhile.
            // A check left over from before the pour would hold that one off, so it goes first.
            ((ServerLevel) level).getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos));
            level.setBlockAndUpdate(pos, ModBloom.BREATHBLOOM.get().defaultBlockState().setValue(BreathbloomBlock.OPEN, true));
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(ModBloom.BREATHBLOOM_SOIL);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) && !GroveFloorBlock.greyed(other) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CultureCauldronBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBloom.BREATHBLOOM_ITEM.get());
    }
}
