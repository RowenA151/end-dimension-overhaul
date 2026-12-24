package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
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
import software.bernie.geckolib.event.GeoRenderEvent;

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
        // Last of all, so that whatever is turned here is really drawn, and first of all turned back.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, UpfallClient::preRender);
        NeoForge.EVENT_BUS.addListener(UpfallClient::nameTag);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, UpfallClient::postRender);
        NeoForge.EVENT_BUS.addListener(UpfallClient::geckoRender);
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
        return Upfall.headDown(le) && (le instanceof Player || le.isVehicle() || le.isPassenger());
    }

    /** Who {@link #preRender} has turned and {@link #postRender} not yet turned back; null between creatures. */
    private static LivingEntity turned;
    /** The head as it was: yaw, last tick's yaw, pitch, last tick's pitch. */
    private static final float[] HEAD = new float[4];

    /**
     * Turns the body half round about the way it faces, so somebody on the ceiling still faces the way they look. That
     * turn swaps the head's left and right and its up and down, so the head is drawn with both the other way round.
     */
    private static void preRender(RenderLivingEvent.Pre<?, ?> e) {
        LivingEntity le = e.getEntity();
        if (!drawnFlipped(le)) return;
        LivingEntity b = facing(le);
        turned = le;
        HEAD[0] = le.yHeadRot;
        HEAD[1] = le.yHeadRotO;
        HEAD[2] = le.getXRot();
        HEAD[3] = le.xRotO;
        var pose = e.getPoseStack();
        pose.pushPose();
        turn(pose, le, e.getPartialTick());
        le.yHeadRot = 2 * b.yBodyRot - HEAD[0];
        le.yHeadRotO = 2 * b.yBodyRotO - HEAD[1];
        le.setXRot(-HEAD[2]);
        le.xRotO = -HEAD[3];
    }

    /** Half round about the way {@code le} faces, and back to where it was if done twice. */
    private static void turn(PoseStack pose, LivingEntity le, float partialTick) {
        LivingEntity b = facing(le);
        float body = Mth.rotLerp(partialTick, b.yBodyRotO, b.yBodyRot);
        pose.translate(0.0F, le.getBbHeight(), 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.mulPose(Axis.YP.rotationDegrees(body));
    }

    /** Whose body tells which way {@code le} is drawn: a sitting rider's is the mount's, as in the game's own renderer. */
    private static LivingEntity facing(LivingEntity le) {
        return le.getVehicle() instanceof LivingEntity v && v.shouldRiderSit() ? v : le;
    }

    /** The name stands the right way up under a head that hangs down. It is the last thing drawn before postRender. */
    private static void nameTag(RenderNameTagEvent e) {
        if (turned == null || e.getEntity() != turned) return;
        turn(e.getPoseStack(), turned, e.getPartialTick());
        e.getPoseStack().translate(0.0F, -turned.getBbHeight() - 1.0F, 0.0F);
    }

    private static void postRender(RenderLivingEvent.Post<?, ?> e) {
        LivingEntity le = e.getEntity();
        if (turned == null || turned != le) return;
        turned = null;
        e.getPoseStack().popPose();
        le.yHeadRot = HEAD[0];
        le.yHeadRotO = HEAD[1];
        le.setXRot(HEAD[2]);
        le.xRotO = HEAD[3];
    }

    /** GeckoLib's creatures post none of the events above. It drops this turn by itself once the creature is drawn. */
    private static void geckoRender(GeoRenderEvent.Entity.Pre e) {
        if (e.getEntity() instanceof LivingEntity le && drawnFlipped(le)) turn(e.getPoseStack(), le, e.getPartialTick());
    }
}
