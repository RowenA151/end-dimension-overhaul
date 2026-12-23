package io.github.rowena151.endoverhaul.boneshoals;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3f;

/**
 * A dragon's bone with its marrow showing. Dim between breaths, lit as the breath in the bones passes ({@link BoneBreath}), and now and then
 * swollen full: then a hand scoops a Dragon Marrow out of it. A bottle of Dragon's Breath fills one anywhere.
 */
public class MarrowBoneBlock extends RotatedPillarBlock {
    public static final MapCodec<MarrowBoneBlock> CODEC = simpleCodec(MarrowBoneBlock::new);
    public static final int DIM = 0, LIT = 1, FULL = 2;
    public static final IntegerProperty MARROW = IntegerProperty.create("marrow", DIM, FULL);
    /** Pale star-gold. */
    public static final Vector3f GLOW = new Vector3f(0.96F, 0.91F, 0.66F);

    public MarrowBoneBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(MARROW, DIM));
    }

    @Override
    public MapCodec<? extends MarrowBoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(MARROW);
    }

    public static int light(BlockState s) {
        return switch (s.getValue(MARROW)) {
            case FULL -> BoneShoalsConfig.fullLight();
            case LIT -> BoneShoalsConfig.litLight();
            default -> BoneShoalsConfig.dimLight();
        };
    }

    /** Lit by a Breath Bone set down somewhere: it goes dim again by itself. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (state.getValue(MARROW) == LIT) level.setBlock(pos, state.setValue(MARROW, DIM), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.DRAGON_BREATH) || state.getValue(MARROW) == FULL) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            level.setBlock(pos, state.setValue(MARROW, FULL), Block.UPDATE_ALL);
            level.playSound(null, pos, ModSounds.MARROW_FILL.get(), SoundSource.BLOCKS, 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(MARROW) != FULL) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModBoneShoals.DRAGON_MARROW.get()));
            level.setBlock(pos, state.setValue(MARROW, DIM), Block.UPDATE_ALL);
            level.playSound(null, pos, ModSounds.MARROW_SCOOP.get(), SoundSource.BLOCKS, 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        int m = state.getValue(MARROW);
        if (m == DIM || r.nextInt(m == FULL ? 2 : 6) != 0) return;
        var d = net.minecraft.core.Direction.getRandom(r);
        if (level.getBlockState(pos.relative(d)).isSolidRender(level, pos.relative(d))) return;
        double x = pos.getX() + 0.5 + d.getStepX() * 0.56 + (d.getStepX() == 0 ? r.nextDouble() - 0.5 : 0), y = pos.getY() + 0.5 + d.getStepY() * 0.56 + (d.getStepY() == 0 ? r.nextDouble() - 0.5 : 0),
                z = pos.getZ() + 0.5 + d.getStepZ() * 0.56 + (d.getStepZ() == 0 ? r.nextDouble() - 0.5 : 0);
        level.addParticle(new DustParticleOptions(GLOW, m == FULL ? 0.9F : 0.6F), x, y, z, 0, 0.02, 0);
    }
}
