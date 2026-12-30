package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TravelConfig;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Sealed First Liquid. Drunk (Rowen, 2026-12-18), it carries you through the Lattice the way the First travel, to a First well you
 * have never been to, the way you face: the only teleport that goes somewhere new (2026-12-30). The Lattice runs under the End only,
 * so it is drunk only there; anywhere else (or with nowhere to go) a hint shows and nothing is spent. Sneak-used, it unseals into
 * {@code first.sealedLiquidYield} bottles of First Liquid. Used on an End Respawn Anchor it charges the anchor fully
 * instead (handled by the anchor).
 */
public class SealedFirstLiquidItem extends TooltipItem {
    public SealedFirstLiquidItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) return unseal(level, player, held);
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            Optional<int[]> to = target(sl, sp);
            if (to.isEmpty()) {
                sp.displayClientMessage(Component.translatable(level.dimension() == Level.END ? "message.endoverhaul.sealed_liquid.nowhere"
                        : "message.endoverhaul.sealed_liquid.not_end").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(held);
            }
            // Said as they begin to drink: a line sent on the way in is lost behind the loading screen, and a ride shows no chat.
            sp.displayClientMessage(boundLine(sp.getX(), sp.getZ(), to.get()).withStyle(ChatFormatting.DARK_AQUA), true);
        }
        if (level.isClientSide && level.dimension() != Level.END) return InteractionResultHolder.fail(held);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    private static InteractionResultHolder<ItemStack> unseal(Level level, Player player, ItemStack held) {
        if (level instanceof ServerLevel sl) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 0.7F);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.WELL_ANSWER.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getEyeY() - 0.3, player.getZ(), 6, 0.25, 0.2, 0.25, 0.02);
        }
        ItemStack out = new ItemStack(ModFirst.FIRST_LIQUID.get(), EndOverhaulConfig.sealedLiquidYield());
        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(held, player, out, false), level.isClientSide);
    }

    /**
     * Where a drink now would carry {@code p}: always a standing well they have never been to (docs/07: the one leap to somewhere new), a far one
     * the way they face ({@link Wells#road}; with {@code firstWells.roadForSealed} off the nearest), else, deep in a domain, the nearest
     * out to {@code firstWells.locateFar}. Empty outside the End.
     */
    public static Optional<int[]> target(ServerLevel level, ServerPlayer p) {
        if (level.dimension() != Level.END) return Optional.empty();
        KnownWells known = TravelConfig.onlyKnown() ? KnownWells.of(p) : KnownWells.NONE;
        java.util.function.Predicate<io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site> fresh = s -> !known.knows(s.x(), s.z());
        double ignore = EndOverhaulConfig.sealedDrinkIgnoreWithin();
        Optional<int[]> to = WellEntryConfig.roadForSealed() && WellEntryConfig.road()
                ? Wells.road(level, p.getX(), p.getZ(), p.getYRot(), WellSink.lastFrom(p), ignore, fresh).map(s -> new int[] {s.x(), s.z()}) : Optional.empty();
        return to.isPresent() ? to : Wells.locateFar(level, p.getX(), p.getZ(), ignore, fresh).map(s -> new int[] {s.x(), s.z()});
    }

    /** The drink's action-bar line: the compass word from End (x, z) to {@code to} and the distance rounded to tens. */
    public static net.minecraft.network.chat.MutableComponent boundLine(double x, double z, int[] to) {
        double dx = to[0] - x, dz = to[1] - z;
        return Component.translatable("message.endoverhaul.sealed_liquid.bound",
                Component.translatable("message.endoverhaul.well_entry.dir." + io.github.rowena151.endoverhaul.lattice.WellRoute.COMPASS[io.github.rowena151.endoverhaul.lattice.WellRoute.compass(dx, dz)]),
                String.format(java.util.Locale.ROOT, "%,d", Math.round(Math.sqrt(dx * dx + dz * dz) / 10.0) * 10));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel sl) || !(entity instanceof ServerPlayer p)) return stack;
        Optional<int[]> to = target(sl, p);
        if (to.isEmpty()) return stack;
        sl.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.WELL_ANSWER.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getEyeY() - 0.3, p.getZ(), 12, 0.3, 0.4, 0.3, 0.03);
        if (!LatticeTravel.enterGuided(p, to.get()[0], to.get()[1])) return stack;
        p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        if (p.getAbilities().instabuild) return stack;
        stack.shrink(1);
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (stack.isEmpty()) return bottle;
        if (!p.getInventory().add(bottle)) p.drop(bottle, false);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
