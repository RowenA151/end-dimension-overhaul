package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.chorus.GroveSproutBlock;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusFlowerBlock;
import io.github.rowena151.endoverhaul.ground.BreathMossBlock;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Moth Dust (2026-12-17), the Chorus Moth's drop: a bone meal for chorus things only. On a chorus flower (vanilla,
 * Stabilised or Unstable) it grows the flower one step, as a moth's rest may; on Breath Moss and Grove Sprouts it does
 * what bone meal does. On anything else it does nothing and is kept.
 */
public class MothDustItem extends TooltipItem {
    public MothDustItem(Properties props) {
        super(props);
    }

    /** Whether dust on the block at {@code pos} would do anything (so is used up). Reads only: safe on the client. */
    public static boolean takes(LevelReader level, BlockPos pos, BlockState s) {
        if (s.getBlock() instanceof StabilisedChorusFlowerBlock) return s.getValue(ChorusFlowerBlock.AGE) < StabilisedChorusFlowerBlock.RIPE;
        // Vanilla and Unstable flowers grow only while not dead and with air above, as on a random tick.
        if (s.getBlock() instanceof ChorusFlowerBlock)
            return s.getValue(ChorusFlowerBlock.AGE) < ChorusFlowerBlock.DEAD_AGE && level.isEmptyBlock(pos.above()) && pos.getY() + 1 < level.getMaxBuildHeight();
        if (s.getBlock() instanceof BreathMossBlock || s.getBlock() instanceof GroveSproutBlock)
            return ((BonemealableBlock) s.getBlock()).isValidBonemealTarget(level, pos, s);
        return false;
    }

    /** Dusts the block at {@code pos}: one chorus growth step, or bone meal's work. Returns whether it took the dust. Public for tests. */
    public static boolean apply(ServerLevel level, BlockPos pos, RandomSource r) {
        BlockState s = level.getBlockState(pos);
        if (!takes(level, pos, s)) return false;
        if (s.getBlock() instanceof StabilisedChorusFlowerBlock) StabilisedChorusFlowerBlock.dustStep(level, pos, s.getValue(ChorusFlowerBlock.AGE));
        else if (s.getBlock() instanceof UnstableChorusFlowerBlock u) u.dustStep(s, level, pos, r);
        else if (s.getBlock() instanceof ChorusFlowerBlock) ChorusMoth.growFlower(level, pos, r); // the moth's own step
        else if (s.getBlock() instanceof BonemealableBlock b && b.isBonemealSuccess(level, r, pos, s)) b.performBonemeal(level, r, pos, s);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!takes(level, pos, level.getBlockState(pos))) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl && apply(sl, pos, sl.getRandom())) {
            ctx.getItemInHand().consume(1, ctx.getPlayer());
            level.levelEvent(1505, pos, 15); // bone meal's sparkles and sound
            level.gameEvent(ctx.getPlayer(), GameEvent.ITEM_INTERACT_FINISH, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
