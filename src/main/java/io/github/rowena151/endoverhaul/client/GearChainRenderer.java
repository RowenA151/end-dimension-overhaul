package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.registry.ModGear;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/** A gear chain's links ({@link ChainShotRenderer#links}) between its two ends, taut when it pulls and sagging when it doesn't. */
public class GearChainRenderer extends EntityRenderer<GearChain> {
    /** Thinner than a tower's or a dragon's chain: this one comes off an arrow. */
    private static final float THICK = 0.55F;
    private static final ResourceLocation IRON = EndOverhaul.id("block/gear_chain");
    private static final int BENDS = 10;

    public GearChainRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(GearChain chain, Frustum frustum, double x, double y, double z) {
        return chain.distanceToSqr(x, y, z) < 96 * 96; // either end may be out of view while the links aren't
    }

    @Override
    public void render(GearChain chain, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Entity t = chain.target();
        if (t == null) return;
        Vec3 here = chain.getPosition(partial);
        // an arrow drags it by the tail, a creature by the middle
        Vec3 end = t instanceof AbstractArrow ? t.getPosition(partial).subtract(t.getDeltaMovement().normalize().scale(0.4))
                : t.getPosition(partial).add(0, t.getBbHeight() * 0.5, 0);
        Vec3 from;
        double sag = 0;
        switch (chain.state()) {
            case SHOT, REEL -> {
                if (!(chain.holder() instanceof LivingEntity h)) return;
                from = muzzle(h, partial);
            }
            case STAKE -> {
                from = chain.peg();
                sag = Math.max(0, chain.length() - from.distanceTo(end)) * 0.5;
            }
            default -> from = end.subtract(Math.sin((chain.tickCount + partial) * 0.3) * 0.3, GearChain.hanging(), 0);
        }
        // an arrow just leaving one's own eye would drag its first links across the whole screen
        if (from.distanceToSqr(end) < (chain.state() == GearChain.State.SHOT ? 4 : 0.01)) return;
        List<Vec3> points = new ArrayList<>();
        Vec3 a = from.subtract(here), run = end.subtract(from);
        double lowest = chain.state() == GearChain.State.STAKE ? a.y + 0.04 : Double.NEGATIVE_INFINITY; // slack lies on the ground, not in it
        int n = sag > 0.02 ? BENDS : 1;
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n;
            Vec3 p = a.add(run.scale(f));
            points.add(new Vec3(p.x, Math.max(lowest, p.y - sag * 4 * f * (1 - f)), p.z));
        }
        links(pose, buffers, points, LightTexture.pack(Math.max(LightTexture.block(light), 7), LightTexture.sky(light)));
        super.render(chain, yaw, partial, pose, buffers, light);
    }

    /** Iron links, as on the arrow and the crossbow themselves. */
    static void links(PoseStack pose, MultiBufferSource buffers, List<Vec3> points, int light) {
        ChainShotRenderer.links(pose.last(), buffers, points, THICK, light, IRON, -1);
    }

    /** The front of the crossbow in {@code h}'s hands. */
    private Vec3 muzzle(LivingEntity h, float partial) {
        int side = h.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!h.getMainHandItem().is(ModGear.CHAIN_CROSSBOW.get())) side = -side;
        if (entityRenderDispatcher.options.getCameraType().isFirstPerson() && h == Minecraft.getInstance().player) {
            double fov = 960.0 / entityRenderDispatcher.options.fov().get().intValue();
            return h.getEyePosition(partial).add(entityRenderDispatcher.camera.getNearPlane().getPointOnPlane(side * 0.42F, -0.62F).scale(fov));
        }
        float body = Mth.lerp(partial, h.yBodyRotO, h.yBodyRot) * Mth.DEG_TO_RAD;
        double s = Mth.sin(body), c = Mth.cos(body), across = side * 0.2, ahead = 0.9;
        return h.getEyePosition(partial).add(-c * across - s * ahead, (h.isCrouching() ? -0.1875 : 0) - 0.25, -s * across + c * ahead);
    }

    @Override
    public ResourceLocation getTextureLocation(GearChain chain) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
