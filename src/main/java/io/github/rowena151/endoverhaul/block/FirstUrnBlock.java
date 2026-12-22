package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The First's urn: a decorated pot in every way (one stack inside, shot or struck it breaks and spills it) but its look.
 * End ruins held vanilla's pot, whose terracotta is orange, the Nether's colour (docs/THEME.md); this one is pale End
 * Stone with a purpur band. A plain block model, so a hall of them costs no block-entity rendering. Texture and data:
 * scripts/end-urn.py.
 */
public class FirstUrnBlock extends DecoratedPotBlock {
    private static final MapCodec<DecoratedPotBlock> CODEC = simpleCodec(FirstUrnBlock::new);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public FirstUrnBlock(Properties p) {
        super(p);
    }

    @Override
    public MapCodec<DecoratedPotBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** A pot answers with vanilla's pot sounds, whatever its properties say. */
    @Override
    protected SoundType getSoundType(BlockState s) {
        return ModSounds.CRUMBLED_PURPUR;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new FirstUrnBlockEntity(pos, s);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState s) {
        return new ItemStack(ModEndStone.FIRST_URN.get());
    }
}
