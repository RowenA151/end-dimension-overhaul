package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * Unstable Chorus Fruit (accepted with range 3x): eaten, it throws you three times as far as plain chorus fruit, in a
 * random direction, then leaves you Unstable (the next hit you take blinks you away instead of knocking you back).
 */
public class UnstableChorusFruitItem extends TooltipItem {
    private final boolean charged;

    /** {@code charged}: the fruit of a bud Crawlers charged, eaten faster and with (by default) no cooldown. */
    public UnstableChorusFruitItem(Properties props, boolean charged) {
        super(props);
        this.charged = charged;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity eater) {
        int ticks = super.getUseDuration(stack, eater);
        return charged ? Math.max(1, (int) Math.round(ticks * EndOverhaulConfig.chargedEatShare())) : ticks;
    }

    private void coolDown(Player p) {
        int ticks = charged ? EndOverhaulConfig.chargedCooldownTicks() : 20;
        if (ticks > 0) p.getCooldowns().addCooldown(this, ticks);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        ItemStack rest = super.finishUsingItem(stack, level, eater);
        if (level instanceof ServerLevel sl) {
            teleport(sl, eater, EndOverhaulConfig.unstableFruitReach(), EndOverhaulConfig.unstableFruitReachMin());
            eater.addEffect(new MobEffectInstance(ModChorus.UNSTABLE, EndOverhaulConfig.unstableEffectTicks(), 0));
            if (eater instanceof Player p) {
                p.resetCurrentImpulseContext();
                coolDown(p);
            }
        }
        return rest;
    }

    /**
     * Vanilla's chorus teleport, but the target lies {@code minFrac..1} of {@code reach} blocks away horizontally in a
     * random direction (vanilla reaches 8 per axis), up to 8 up or down. Sixteen tries, like vanilla. Returns whether it moved.
     */
    public static boolean teleport(ServerLevel level, LivingEntity e, double reach, double minFrac) {
        for (int i = 0; i < 16; i++) {
            double angle = e.getRandom().nextDouble() * Math.PI * 2;
            double dist = reach * Mth.lerp(e.getRandom().nextDouble(), Math.max(0, Math.min(1, minFrac)), 1.0);
            double x = e.getX() + Math.cos(angle) * dist, z = e.getZ() + Math.sin(angle) * dist;
            double y = Mth.clamp(e.getY() + (e.getRandom().nextInt(16) - 8), level.getMinBuildHeight(), level.getMinBuildHeight() + level.getLogicalHeight() - 1);
            if (e.isPassenger()) e.stopRiding();
            Vec3 from = e.position();
            var event = net.neoforged.neoforge.event.EventHooks.onChorusFruitTeleport(e, x, y, z);
            if (event.isCanceled()) return false;
            if (e.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
                level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(e));
                level.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.85F);
                e.resetFallDistance();
                return true;
            }
        }
        return false;
    }
}
