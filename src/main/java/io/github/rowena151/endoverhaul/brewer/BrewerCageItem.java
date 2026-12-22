package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * A Brewer's Cage as an item (T17). Empty, it is used on a calm End Brewer to catch it: the Brewer goes into the item
 * (its brew, clumps and growth with it). Placed, the cage stands with its Brewer inside, kept, fed and brewed through
 * the bars as a city's is. Breaking a whole cage gives the empty cage back and frees its Brewer.
 */
public class BrewerCageItem extends BlockItem {
    private static final String KEY = "Brewer";

    public BrewerCageItem(Block block, Properties props) {
        super(block, props);
    }

    /** Holding a Brewer. */
    public static boolean filled(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d != null && d.contains(KEY);
    }

    /** A cage holding {@code b}, saved whole but for where it stood and who it was (a placed one is a new entity). */
    public static ItemStack holding(EndBrewer b) {
        CompoundTag t = new CompoundTag();
        b.saveWithoutId(t);
        for (String k : new String[] {"UUID", "Pos", "Motion", "Leash", "Passengers", "FallDistance"}) t.remove(k);
        ItemStack s = new ItemStack(ModBrewer.BREWER_CAGE_ITEM.get());
        CompoundTag root = new CompoundTag();
        root.put(KEY, t);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return s;
    }

    @Nullable
    private static CompoundTag brewer(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null || !d.contains(KEY) ? null : d.copyTag().getCompound(KEY);
    }

    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        // Read before placing: placing uses up the stack.
        CompoundTag held = brewer(ctx.getItemInHand());
        BlockPos at = ctx.getClickedPos();
        InteractionResult r = super.place(ctx);
        if (held != null && r.consumesAction() && ctx.getLevel() instanceof ServerLevel sl && sl.getBlockState(at).is(ModBrewer.BREWER_CAGE.get())) {
            EndBrewer b = ModBrewer.END_BREWER.get().create(sl);
            if (b != null) {
                b.load(held);
                // On the cage's purpur base, facing the one who set it down.
                float yaw = ctx.getPlayer() != null ? ctx.getPlayer().getYRot() + 180.0F : 0.0F;
                b.moveTo(at.getX() + 0.5, at.getY() + 2 / 16.0, at.getZ() + 0.5, yaw, 0.0F);
                b.setYHeadRot(yaw);
                b.yBodyRot = yaw;
                sl.addFreshEntity(b);
                sl.playSound(null, at, ModSounds.CHAIN_RATTLE.get(), SoundSource.BLOCKS, 0.8F, 1.2F);
            }
        }
        return r;
    }

    @Override
    public Component getName(ItemStack stack) {
        return filled(stack) ? Component.translatable("block.endoverhaul.brewer_cage.filled") : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(filled(stack) ? "tooltip.endoverhaul.brewer_cage.filled" : "tooltip.endoverhaul.brewer_cage")
                .withStyle(ChatFormatting.GRAY));
    }
}
