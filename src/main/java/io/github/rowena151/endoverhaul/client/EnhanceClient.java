package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.EnhanceNet;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The two things armor does with the jump key: a jump in the air (Upfall), and a slow fall while it is held (Drift). A player's own client moves them. */
@EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
final class EnhanceClient {
    private EnhanceClient() {}

    /** Whether jump was down a tick ago, whether they had the ground under them then, and jumps since. */
    private static boolean held, grounded;
    private static int jumped;

    @SubscribeEvent
    static void tick(PlayerTickEvent.Pre e) {
        if (!(e.getEntity() instanceof LocalPlayer p)) return;
        boolean jump = p.input.jumping, pressed = jump && !held, on = p.onGround();
        held = jump;
        if (on || p.isInWater() || p.isInLava() || p.onClimbable() || p.isPassenger() || p.getAbilities().flying || p.isSpectator()) {
            jumped = 0;
            grounded = on;
            return;
        }
        boolean left = grounded; // the jump off the ground itself
        grounded = false;
        if (pressed && !left && jumped < EnhanceConfig.JUMPS.ticks(Enhancements.worn(p, Enhancement.UPFALL)) && !opensWings(p)) {
            jumped++;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.max(v.y, 0) * 0.3 + EnhanceConfig.JUMP.get(), v.z);
            p.hasImpulse = true;
            p.resetFallDistance();
            PacketDistributor.sendToServer(EnhanceNet.AirJump.INSTANCE);
            return;
        }
        int drift = jump && !p.isFallFlying() ? Enhancements.worn(p, Enhancement.DRIFT) : 0;
        if (drift <= 0) return;
        Vec3 v = p.getDeltaMovement();
        double most = EnhanceConfig.FLOAT.at(drift);
        if (v.y < -most) p.setDeltaMovement(v.x, Math.max(-most, v.y * 0.7), v.z);
    }

    /** With wings on, jump in the air opens them, as ever. */
    private static boolean opensWings(LocalPlayer p) {
        return !p.isFallFlying() && p.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(p);
    }
}
