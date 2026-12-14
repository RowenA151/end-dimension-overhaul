package io.github.rowena151.endoverhaul.relay;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Ender Bundle (docs/10): a carried Relay on its owner's personal pool, the vanilla ender chest inventory, in the
 * same one-in, one-out order as a personal Relay. Crouch + use puts in the stack held in the other hand; use takes the
 * latest out (best held in the main hand: vanilla tries the main hand first). It starts new stacks only while the pool is below {@code relay.bundleStacks}, and never reaches a
 * domain's communal pool. No screen.
 */
public class EnderBundleItem extends TooltipItem {
    public EnderBundleItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack bundle = p.getItemInHand(hand);
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        // A machine's fake player has an ender chest that is never saved: what went in would be lost.
        if (p instanceof net.neoforged.neoforge.common.util.FakePlayer) return InteractionResultHolder.pass(bundle);
        if (level.isClientSide) {
            return p.isSecondaryUseActive() && p.getItemInHand(other).isEmpty() ? InteractionResultHolder.pass(bundle) : InteractionResultHolder.success(bundle);
        }
        boolean acted = p.isSecondaryUseActive() ? deposit(p, other) > 0 : retrieve(p, other) > 0;
        if (acted && EndOverhaulConfig.bundleCooldown() > 0) p.getCooldowns().addCooldown(this, EndOverhaulConfig.bundleCooldown());
        return InteractionResultHolder.consume(bundle);
    }

    /** Puts the stack in {@code from} into the owner's pool. Returns how many went in. */
    public static int deposit(Player p, InteractionHand from) {
        ItemStack stack = p.getItemInHand(from);
        if (stack.isEmpty()) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.bundle.nothing"), true);
            return 0;
        }
        Container c = p.getEnderChestInventory();
        int size = c.getContainerSize(), cap = Math.min(size, EndOverhaulConfig.bundleStacks());
        int moved = RelayPool.deposit(c, stack, size, p.getData(ModRelay.PERSONAL_ORDER), cap);
        String key = moved == 0 ? "full" : stack.isEmpty() ? "in" : "partly";
        p.displayClientMessage(Component.translatable("message.endoverhaul.bundle." + key, RelayPool.used(c, size), cap), true);
        if (moved > 0) p.level().playSound(null, p.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 0.6F);
        return moved;
    }

    /** Hands the latest stack of the owner's pool back, into {@code into} if that hand is empty. Returns how many items. */
    public static int retrieve(Player p, InteractionHand into) {
        Container c = p.getEnderChestInventory();
        List<Integer> order = p.getData(ModRelay.PERSONAL_ORDER);
        int size = c.getContainerSize(), slot = RelayPool.latest(c, size, order);
        if (slot < 0) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.bundle.empty"), true);
            return 0;
        }
        int given = EnderRelays.handOver(p, c, slot, order, into);
        if (given == 0) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.relay.hands"), true);
            return 0;
        }
        p.displayClientMessage(Component.translatable("message.endoverhaul.bundle.out", RelayPool.used(c, size), Math.min(size, EndOverhaulConfig.bundleStacks())), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.8F, 0.6F);
        return given;
    }
}
