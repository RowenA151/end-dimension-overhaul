package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sky.Spyglasses;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A First Trinket handed to any of the First (2026-12-18): the trinket is taken and the First gives back one good item
 * from {@code first.trinketGifts}, then won't take another for {@code first.trinketGiftCooldownTicks} (a visitor to the
 * Overworld never takes another). With a spyglass (plain or Amethyst) in the player's other hand it enchants that
 * spyglass with First-sight instead (docs/20): the only way to get it.
 */
public final class TrinketOffer {
    private TrinketOffer() {}

    /** A player used something on one of the First: PASS unless it is a First Trinket. */
    public static InteractionResult offer(TheFirst f, Player player, InteractionHand hand) {
        var gifts = EndOverhaulConfig.trinketGifts();
        int total = TrinketGifts.totalWeight(gifts);
        return offer(f, player, hand, total > 0 ? f.getRandom().nextInt(total) : 0);
    }

    /** {@link #offer(TheFirst, Player, InteractionHand)} with the roll given (in [0, total weight)), for tests. */
    public static InteractionResult offer(TheFirst f, Player player, InteractionHand hand, int roll) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModFirst.FIRST_TRINKET.get())) {
            // A spyglass in the main hand and the trinket in the off hand: the main hand is asked first, and a spyglass
            // there would be raised instead, so the offer is the off hand's trinket (docs/20).
            InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (!Spyglasses.isGlass(stack) || !player.getItemInHand(other).is(ModFirst.FIRST_TRINKET.get())) return InteractionResult.PASS;
            hand = other;
            stack = player.getItemInHand(hand);
        }
        if (f.mourning()) return InteractionResult.FAIL;
        if (!(f.level() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        long now = sl.getGameTime();
        if (now < f.trinketReadyAt()) {
            f.playAction("flicker");
            return InteractionResult.FAIL;
        }
        // A spyglass held in the other hand (docs/20): the First enchant it with First-sight instead of giving a gift.
        ItemStack glass = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        boolean sight = EndOverhaulConfig.firstSightFromTrinket() && Spyglasses.isGlass(glass) && !Spyglasses.firstSight(player, glass);
        ItemStack gift = ItemStack.EMPTY;
        if (!sight) {
            TrinketGifts.Gift g = TrinketGifts.pick(EndOverhaulConfig.trinketGifts(), roll);
            gift = g == null ? ItemStack.EMPTY : giftStack(g);
            if (gift.isEmpty()) return InteractionResult.FAIL;
        }
        stack.consume(1, player);
        if (f.heart() != null) f.heart().pleased(player, now, io.github.rowena151.endoverhaul.config.FirstDaysConfig.trinketRegard());
        // A visitor to the Overworld gives only once.
        f.setTrinketReadyAt(f.pilgrim() ? Long.MAX_VALUE : now + EndOverhaulConfig.trinketGiftCooldownTicks());
        if (sight) {
            glass.enchant(sl.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(RareVoidEnchants.FIRST_SIGHT), 1);
            player.displayClientMessage(Component.translatable("message.endoverhaul.first_sight.given"), true);
            sl.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.4, 0.4, 0.4, 0.6);
        } else if (!player.getInventory().add(gift)) player.drop(gift, false);
        f.getNavigation().stop();
        f.getLookControl().setLookAt(player);
        f.playAction("offering");
        f.speak();
        sl.sendParticles(ParticleTypes.SCULK_SOUL, f.getX(), f.getY() + 1.4, f.getZ(), 8, 0.3, 0.2, 0.3, 0.02);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, 0.4, 0.4, 0.0);
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.3, 0.3, 0.3, 0.02);
        sl.playSound(null, f.blockPosition(), ModSounds.FIRST_BLESS.get(), SoundSource.NEUTRAL, 1.2F, 1.0F);
        sl.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    /** The stack a gift line names; empty for an unknown id. */
    public static ItemStack giftStack(TrinketGifts.Gift g) {
        ResourceLocation id = ResourceLocation.tryParse(g.id());
        if (id == null) return ItemStack.EMPTY;
        var item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, Math.min(g.count(), item.getDefaultMaxStackSize()));
    }
}
