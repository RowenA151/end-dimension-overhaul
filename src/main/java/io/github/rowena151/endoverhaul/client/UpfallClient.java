package io.github.rowena151.endoverhaul.client;

import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.gravity.FlipMath;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Upfall on the client: when your gravity flips the camera rolls a full 180 degrees over {@code gravity.cameraRollTicks},
 * and while it is over, the mouse and sideways keys turn with the picture (UpfallMouseMixin). Flipped players and
 * mounts are drawn head-down. Your eye drops to the bottom of your box (Upfall's size event), so you look out from
 * your head, hanging under the ceiling. Gliding through a field the view stays upright; it rolls when you land on the ceiling.
 */
public final class UpfallClient {
    private UpfallClient() {}

    private static float roll, rollO;
    private static boolean eyeFlipped;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(UpfallClient::tick);
        NeoForge.EVENT_BUS.addListener(UpfallClient::angles);
        NeoForge.EVENT_BUS.addListener(UpfallClient::input);
        // Last of all, so that whatever is turned here is really drawn, and postRender turns it back.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, UpfallClient::preRender);
        NeoForge.EVENT_BUS.addListener(UpfallClient::nameTag);
        NeoForge.EVENT_BUS.addListener(UpfallClient::postRender);
    }

    /** Whether the view is more than half rolled over (controls follow the picture). */
    public static boolean viewRolled() {
        return roll > 90F;
    }

    private static void tick(ClientTickEvent.Post e) {
        var p = Minecraft.getInstance().player;
        rollO = roll;
        boolean flipped = p != null && Upfall.headDown(p);
        roll = FlipMath.roll(roll, flipped, GravityConfig.cameraRollTicks());
        // The eye follows the flip as soon as the server's gravity arrives.
        if (p != null && flipped != eyeFlipped) {
            eyeFlipped = flipped;
            p.refreshDimensions();
        }
    }

    private static void angles(ViewportEvent.ComputeCameraAngles e) {
        if (roll == 0F && rollO == 0F) return;
        e.setRoll(e.getRoll() + Mth.lerp((float) e.getPartialTick(), rollO, roll));
    }

    private static void input(MovementInputUpdateEvent e) {
        if (viewRolled()) e.getInput().leftImpulse = -e.getInput().leftImpulse;
    }

    private static boolean drawnFlipped(LivingEntity le) {
        return Upfall.headDown(le) && (le instanceof Player || le.isVehicle());
    }

    /**
     * Turns the body half round about the way it faces, so somebody on the ceiling still faces the way they look. That
     * turn swaps the head's left and right and its up and down, so the head is drawn with both the other way round.
     */
    private static void preRender(RenderLivingEvent.Pre<?, ?> e) {
        LivingEntity le = e.getEntity();
        if (!drawnFlipped(le)) return;
        float body = Mth.rotLerp(e.getPartialTick(), le.yBodyRotO, le.yBodyRot);
        var pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(0.0F, le.getBbHeight(), 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.mulPose(Axis.YP.rotationDegrees(body));
        mirrorHead(le);
    }

    /** Swaps the head's left and right and its up and down; done twice, it is as before. */
    private static void mirrorHead(LivingEntity le) {
        le.yHeadRot = 2 * le.yBodyRot - le.yHeadRot;
        le.yHeadRotO = 2 * le.yBodyRotO - le.yHeadRotO;
        le.setXRot(-le.getXRot());
        le.xRotO = -le.xRotO;
    }

    /** The name stands the right way up under a head that hangs down. It is the last thing drawn before postRender. */
    private static void nameTag(RenderNameTagEvent e) {
        if (!(e.getEntity() instanceof LivingEntity le) || !drawnFlipped(le)) return;
        float body = Mth.rotLerp(e.getPartialTick(), le.yBodyRotO, le.yBodyRot);
        var pose = e.getPoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.mulPose(Axis.YP.rotationDegrees(body));
        pose.translate(0.0F, -2 * le.getBbHeight() - 1.0F, 0.0F);
    }

    private static void postRender(RenderLivingEvent.Post<?, ?> e) {
        if (!drawnFlipped(e.getEntity())) return;
        e.getPoseStack().popPose();
        mirrorHead(e.getEntity());
    }
}
