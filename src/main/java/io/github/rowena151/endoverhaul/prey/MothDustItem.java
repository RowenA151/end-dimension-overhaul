package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.enhance.Charged;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusFlowerBlock;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Moth Dust (2026-12-17), the Chorus Moth's drop: works on everything bone meal does (Rowen 2026-12-23), by hand, from a
 * dispenser and out of a slingshot, and is the only one that grows a chorus flower (vanilla, Stabilised or Unstable): one
 * step, as a moth's rest may. Where it would do nothing it is kept.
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
        return s.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(level, pos, s);
    }

    /** Dusts the block at {@code pos}: one chorus growth step, or bone meal's work. Returns whether it took the dust. Public for tests. */
    public static boolean apply(ServerLevel level, BlockPos pos, RandomSource r) {
        BlockState s = level.getBlockState(pos);
        // Not a chorus flower: bone meal's own way, so other mods' plants and rules count too.
        if (!(s.getBlock() instanceof ChorusFlowerBlock)) return BoneMealItem.applyBonemeal(new ItemStack(ModPrey.MOTH_DUST.get()), level, pos, null);
        if (!takes(level, pos, s)) return false;
        if (s.getBlock() instanceof StabilisedChorusFlowerBlock) StabilisedChorusFlowerBlock.dustStep(level, pos, s.getValue(ChorusFlowerBlock.AGE));
        else if (s.getBlock() instanceof UnstableChorusFlowerBlock u) u.dustStep(s, level, pos, r);
        else ChorusMoth.growFlower(level, pos, r); // the moth's own step
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (Charged.is(ctx.getItemInHand())) return InteractionResult.PASS; // meant for gear
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof ChorusFlowerBlock)) return Items.BONE_MEAL.useOn(ctx);
        if (!takes(level, pos, level.getBlockState(pos))) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl && apply(sl, pos, sl.getRandom())) {
            ctx.getItemInHand().consume(1, ctx.getPlayer());
            level.levelEvent(1505, pos, 15); // bone meal's sparkles and sound
            level.gameEvent(ctx.getPlayer(), GameEvent.ITEM_INTERACT_FINISH, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** From a dispenser it does what it does by hand. */
    public static void registerDispensing() {
        DispenserBlock.registerBehavior(ModPrey.MOTH_DUST.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                ServerLevel level = source.level();
                BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                if (Charged.is(stack)) {
                    setSuccess(false);
                    return stack;
                }
                boolean chorus = level.getBlockState(pos).getBlock() instanceof ChorusFlowerBlock;
                setSuccess(chorus ? apply(level, pos, level.getRandom()) : BoneMealItem.applyBonemeal(stack, level, pos, null) || BoneMealItem.growWaterPlant(stack, level, pos, null));
                if (!isSuccess()) return stack;
                if (chorus) stack.shrink(1);
                level.levelEvent(1505, pos, 15);
                return stack;
            }
        });
    }
}
