package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftHalfData;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Mender (research/end-ecosystem-blocks-v2-2026-12-15.md, "The First: roles"): a second place to repair a Broken
 * Rift Gate (or a worn half), besides the XP Altar. Hand it the gate with a bottle of First Liquid in your inventory:
 * the bottle is spent, the wear cleared, the same repair the altar makes for its eight sculk.
 */
public final class Mender {
    private Mender() {}

    /** A player used {@code stack} on a Mender: PASS if it isn't a Rift Gate half. */
    public static InteractionResult mend(TheFirst mender, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        RiftHalfData d = stack.get(ModRift.RIFT_HALF.get());
        if (d == null) return InteractionResult.PASS;
        if (mender.mourning()) return InteractionResult.FAIL; // it isn't listening
        if (!(mender.level() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        if (!d.broken() && d.moves() == 0) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.altar.unworn"), true);
            return InteractionResult.FAIL;
        }
        int slot = liquidSlot(player);
        if (slot < 0 && !player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.mender.liquid"), true);
            return InteractionResult.FAIL;
        }
        var r = RiftRegistry.edit(sl.getServer(), n -> n.repair(d.loose()));
        if (!r.ok()) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.rift.refused." + r.refusal().name().toLowerCase()), true);
            return InteractionResult.FAIL;
        }
        if (slot >= 0 && !player.getAbilities().instabuild) {
            player.getInventory().getItem(slot).shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) player.drop(bottle, false);
        }
        player.setItemInHand(hand, RiftGates.looseStack(r.value(), d.tuning()));
        mender.getNavigation().stop();
        mender.getLookControl().setLookAt(player);
        mender.playAction("offering");
        mender.speak();
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), player.getX(), player.getY() + 1.2, player.getZ(), 20, 0.3, 0.3, 0.3, 0.02);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, mender.getX(), mender.getY() + 1.4, mender.getZ(), 6, 0.3, 0.2, 0.3, 0.02);
        sl.playSound(null, mender.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.NEUTRAL, 1.2F, 0.8F);
        sl.playSound(null, mender.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.6F, 1.3F);
        return InteractionResult.SUCCESS;
    }

    private static int liquidSlot(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(ModFirst.FIRST_LIQUID.get())) return i;
        return -1;
    }
}
