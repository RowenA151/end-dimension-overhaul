package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The amethyst-enhanced spyglass (docs/06): held, it reads the sky's lights further out and sharper (distant links lift
 * off the horizon, merged lights separate) and shows only the kind it is set to. Sneak and use to change
 * the kind (all, satellite links, Eyrie links, Lattice Gates, Sift links); no GUI.
 */
public class AmethystSpyglassItem extends SpyglassItem {
    public AmethystSpyglassItem(Properties props) {
        super(props);
    }

    /** The kind of light it shows, or null for all. */
    @Nullable
    public static SkyGraph.Kind filter(ItemStack stack) {
        int i = stack.getOrDefault(ModItems.SKY_FILTER.get(), -1);
        SkyGraph.Kind[] kinds = SkyGraph.Kind.values();
        return i >= 0 && i < kinds.length ? kinds[i] : null;
    }

    /** The next setting after the current one: all, then each kind in turn, then all again. */
    public static void cycle(ItemStack stack) {
        int i = stack.getOrDefault(ModItems.SKY_FILTER.get(), -1) + 1;
        if (i >= SkyGraph.Kind.values().length) stack.remove(ModItems.SKY_FILTER.get());
        else stack.set(ModItems.SKY_FILTER.get(), i);
    }

    public static Component filterName(@Nullable SkyGraph.Kind kind) {
        return Component.translatable(kind == null ? "sky.endoverhaul.filter.all" : "sky.endoverhaul." + kind.name().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                cycle(stack);
                player.displayClientMessage(Component.translatable("sky.endoverhaul.filter", filterName(filter(stack))), true);
            }
            player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.4F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.amethyst_spyglass", filterName(filter(stack))).withStyle(ChatFormatting.GRAY));
    }
}
