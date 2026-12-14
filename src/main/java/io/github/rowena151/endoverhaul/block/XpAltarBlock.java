package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftHalfData;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * XP Altar: use a Broken Rift Gate (or a worn loose half) on it and it absorbs nearby sculk (#endoverhaul:altar_fuel)
 * to clear the half's wear. Spent sculk turns to sculk-scarred deepslate. No GUI; the altar says what it lacks.
 */
public class XpAltarBlock extends Block {
    public static final TagKey<Block> FUEL = TagKey.create(Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("altar_fuel"));

    public XpAltarBlock(Properties props) {
        super(props);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        RiftHalfData d = stack.get(ModRift.RIFT_HALF.get());
        if (d == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level instanceof ServerLevel sl)) return ItemInteractionResult.SUCCESS;
        if (!d.broken() && d.moves() == 0) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.altar.unworn"), true);
            return ItemInteractionResult.FAIL;
        }
        List<BlockPos> fuel = fuelAround(sl, pos);
        int cost = EndOverhaulConfig.altarSculkCost();
        if (fuel.size() < cost) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.altar.hungry", fuel.size(), cost), true);
            return ItemInteractionResult.FAIL;
        }
        var r = RiftRegistry.edit(sl.getServer(), n -> n.repair(d.loose()));
        if (!r.ok()) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.rift.refused." + r.refusal().name().toLowerCase()), true);
            return ItemInteractionResult.FAIL;
        }
        for (int i = 0; i < cost; i++) {
            BlockPos f = fuel.get(i);
            sl.setBlock(f, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, f.getX() + 0.5, f.getY() + 1, f.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.02);
        }
        player.setItemInHand(hand, RiftGates.looseStack(r.value(), d.tuning()));
        sl.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 1.5F, 1.0F);
        sl.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
        return ItemInteractionResult.SUCCESS;
    }

    /** Fuel blocks within the configured radius, nearest first. */
    public static List<BlockPos> fuelAround(ServerLevel level, BlockPos center) {
        int r = EndOverhaulConfig.altarRadius();
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r)))
            if (level.getBlockState(p).is(FUEL)) out.add(p.immutable());
        out.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(center)));
        return out;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext ctx,
            java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.xp_altar").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
