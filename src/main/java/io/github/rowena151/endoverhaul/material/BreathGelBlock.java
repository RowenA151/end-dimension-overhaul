package io.github.rowena151.endoverhaul.material;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Breath Gel Block (Rowen's decision: "a bouncy light-giving pad that cancels fall damage"): nine Breath Gel set into a
 * glowing jelly. A fall onto it never hurts, and it bounces you back up more softly than slime
 * ({@code materials.gelBlockBounce} of your landing speed). Sneaking lands you without a bounce.
 */
public class BreathGelBlock extends HalfTransparentBlock {
    public BreathGelBlock(Properties p) {
        super(p);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        if (entity.isSuppressingBounce()) {
            super.updateEntityAfterFallOn(level, entity);
            return;
        }
        Vec3 v = entity.getDeltaMovement();
        if (v.y < 0) {
            double k = EndOverhaulConfig.gelBlockBounce() * (entity instanceof LivingEntity ? 1.0 : 0.8);
            entity.setDeltaMovement(v.x, -v.y * k, v.z);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.breath_gel_block").withStyle(ChatFormatting.GRAY));
    }
}
