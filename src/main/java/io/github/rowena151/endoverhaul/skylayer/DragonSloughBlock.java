package io.github.rowena151.endoverhaul.skylayer;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.SkyMoultConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Dragon Slough (docs/22, the Moult): the pale skin a dragon leaves behind, thin enough to see through. No fall onto it
 * hurts, it gives a little of the fall back ({@code skyLayer.moult.sloughSpring}), and it muffles what stands on it: steps on
 * it reach no sculk (tags {@code dampens_vibrations} and {@code occludes_vibration_signals}).
 */
public class DragonSloughBlock extends TooltipBlock {
    public static final MapCodec<DragonSloughBlock> CODEC = simpleCodec(DragonSloughBlock::new);

    public DragonSloughBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        Vec3 v = entity.getDeltaMovement();
        double give = SkyMoultConfig.spring() * (entity instanceof LivingEntity ? 1 : 0.8);
        // a step down off a block is no fall: only a real drop is given back
        if (entity.isSuppressingBounce() || v.y > -0.45 || give <= 0) super.updateEntityAfterFallOn(level, entity);
        else entity.setDeltaMovement(v.x, -v.y * give, v.z);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState beside, Direction side) {
        return beside.is(this) || super.skipRendering(state, beside, side);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
