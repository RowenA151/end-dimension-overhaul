package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** A sticky potion clump from an End Brewer: eaten, it works as the potion does; with a glass bottle, it keeps longer. */
public class PotionClumpItem extends Item {
    public PotionClumpItem(Properties p) {
        super(p);
    }

    /** {@code n} clumps of {@code potion}. */
    public static ItemStack of(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> potion, int n) {
        ItemStack s = new ItemStack(io.github.rowena151.endoverhaul.registry.ModBrewer.POTION_CLUMP.get(), n);
        s.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
        return s;
    }

    /** Only a potion's base (an empty Brewer's Awkward clump): good for a bottle, not for eating. */
    public static boolean plain(ItemStack stack) {
        PotionContents c = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        return c.potion().isPresent() && !c.hasEffects();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (plain(player.getItemInHand(hand))) return InteractionResultHolder.pass(player.getItemInHand(hand));
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 16;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (!level.isClientSide) {
            contents.forEachEffect(e -> {
                if (e.getEffect().value().isInstantenous()) e.getEffect().value().applyInstantenousEffect(eater, eater, eater, e.getAmplifier(), 1.0);
                else eater.addEffect(e);
            });
        }
        level.playSound(null, eater.getX(), eater.getY(), eater.getZ(), ModSounds.SPORE_CLUMP_SQUASH.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.0F);
        eater.gameEvent(GameEvent.EAT);
        if (eater instanceof net.minecraft.server.level.ServerPlayer sp) {
            net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(sp, stack);
            sp.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        }
        stack.consume(1, eater);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        // Named for its first effect ("Swiftness Clump"); a clump of nothing is a plain Potion Clump.
        if (stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(net.minecraft.world.item.alchemy.Potions.AWKWARD))
            return Component.translatable("item.endoverhaul.potion_clump.awkward");
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        var first = contents.getAllEffects().iterator();
        return first.hasNext() ? Component.translatable("item.endoverhaul.potion_clump.of", first.next().getEffect().value().getDisplayName())
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        if (plain(stack)) {
            lines.add(Component.translatable("tooltip.endoverhaul.potion_clump.plain").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable("tooltip.endoverhaul.potion_clump").withStyle(ChatFormatting.GRAY));
        stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).addPotionTooltip(lines::add, 1.0F, ctx.tickRate());
    }
}
