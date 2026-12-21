package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import io.github.rowena151.endoverhaul.registry.ModSwingline;
import io.github.rowena151.endoverhaul.swing.SwingHook;
import io.github.rowena151.endoverhaul.swing.SwingNet;
import io.github.rowena151.endoverhaul.swing.SwingPhysics;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Swingline on the client: moves the local player on their rope after vanilla's movement each tick, keeps a fling's
 * speed after letting go, and tells the server whether jump (climb) or crouch (lower) is held.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
public final class SwinglineClient {
    private SwinglineClient() {}

    private static double preVy;
    private static int fling;
    private static boolean wasLatched;
    private static byte sentReel;
    private static int sentHook = -1;

    @SubscribeEvent
    static void pre(PlayerTickEvent.Pre e) {
        if (e.getEntity() == Minecraft.getInstance().player) preVy = e.getEntity().getDeltaMovement().y;
    }

    @SubscribeEvent
    static void post(PlayerTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        Player p = e.getEntity();
        if (p != mc.player) return;
        SwingHook hook = SwingHook.latchedOf(p);
        if (hook != null && hook.length() > 0) {
            SwingPhysics.hang(p, hook.position(), hook.length(), preVy);
            fling = 0;
            wasLatched = true;
        } else {
            if (wasLatched && !p.onGround()) fling = SwinglineConfig.flingTicks();
            wasLatched = false;
            if (fling > 0) {
                if (p.onGround() || p.isFallFlying() || p.isInWater()) fling = 0;
                else {
                    SwingPhysics.fling(p);
                    fling--;
                }
            }
        }
        byte reel = hook == null ? 0 : mc.options.keyJump.isDown() ? (byte) -1 : mc.options.keyShift.isDown() ? (byte) 1 : 0;
        // Sent when the input changes, and again when a new hook bites (hand over hand: the new rope starts at "hold"
        // on the server). Only to a server that has the channel.
        int hookId = hook == null ? -1 : hook.getId();
        if ((reel != sentReel || (hookId != sentHook && reel != 0)) && mc.getConnection() != null
                && mc.getConnection().hasChannel(SwingNet.Reel.TYPE)) {
            PacketDistributor.sendToServer(new SwingNet.Reel(reel));
            sentReel = reel;
        }
        sentHook = hookId;
    }

    @EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Renderers {
        private Renderers() {}

        @SubscribeEvent
        static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(ModSwingline.HOOK.get(), SwingHookRenderer::new);
        }
    }
}
