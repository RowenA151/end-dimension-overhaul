package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.registry.ModSwingline;
import io.github.rowena151.endoverhaul.swing.SwingHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The Swingline's hook (a tripwire hook) and its rope: a line from the owner's hand to the hook, straight when taut and
 * sagging by the slack when not. Navy, from the End palette.
 */
public class SwingHookRenderer extends EntityRenderer<SwingHook> {
    private static final int ROPE = 0xFF0E2A3A;
    private static final int SEGMENTS = 16;
    private final ItemRenderer items;
    private final ItemStack hookStack = new ItemStack(Items.TRIPWIRE_HOOK);

    public SwingHookRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
    }

    @Override
    public void render(SwingHook hook, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.scale(0.6F, 0.6F, 0.6F);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        items.renderStatic(hookStack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, hook.level(), hook.getId());
        pose.popPose();
        if (hook.getOwner() instanceof Player p) {
            Vec3 hand = handPos(p, partial);
            Vec3 at = hook.getPosition(partial);
            float dx = (float) (hand.x - at.x), dy = (float) (hand.y - at.y), dz = (float) (hand.z - at.z);
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float sag = hook.latched() ? (float) Math.max(0.0, hook.length() - dist) * 0.5F : 0.15F * (float) dist / 8.0F;
            VertexConsumer line = buffers.getBuffer(RenderType.lineStrip());
            PoseStack.Pose last = pose.last();
            for (int i = 0; i <= SEGMENTS; i++) {
                float t = i / (float) SEGMENTS, t2 = (i + 1) / (float) SEGMENTS;
                float x = dx * t, y = dy * t - sag * 4 * t * (1 - t), z = dz * t;
                float nx = dx * t2 - x, ny = dy * t2 - sag * 4 * t2 * (1 - t2) - y, nz = dz * t2 - z;
                float n = Mth.sqrt(nx * nx + ny * ny + nz * nz);
                if (n < 1.0E-5F) n = 1;
                line.addVertex(last, x, y, z).setColor(ROPE).setNormal(last, nx / n, ny / n, nz / n);
            }
        }
        super.render(hook, yaw, partial, pose, buffers, light);
    }

    /** The owner's hand that holds the Swingline. In first person the line goes in behind the held coil, lower and further out than a rod's tip. */
    private Vec3 handPos(Player p, float partial) {
        int side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!p.getMainHandItem().is(ModSwingline.SWINGLINE.get())) side = -side;
        if (entityRenderDispatcher.options.getCameraType().isFirstPerson() && p == Minecraft.getInstance().player) {
            double fov = 960.0 / entityRenderDispatcher.options.fov().get().intValue();
            Vec3 v = entityRenderDispatcher.camera.getNearPlane().getPointOnPlane(side * 0.8F, -0.4F).scale(fov);
            return p.getEyePosition(partial).add(v);
        }
        float body = Mth.lerp(partial, p.yBodyRotO, p.yBodyRot) * (float) (Math.PI / 180.0);
        double s = Mth.sin(body), c = Mth.cos(body);
        float scale = p.getScale();
        double across = side * 0.35 * scale, ahead = 0.8 * scale;
        float crouch = p.isCrouching() ? -0.1875F : 0.0F;
        return p.getEyePosition(partial).add(-c * across - s * ahead, crouch - 0.45 * scale, -s * across + c * ahead);
    }

    @Override
    public ResourceLocation getTextureLocation(SwingHook hook) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
