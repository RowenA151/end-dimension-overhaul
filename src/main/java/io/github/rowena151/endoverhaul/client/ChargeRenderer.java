package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.enhance.Charge;
import io.github.rowena151.endoverhaul.enhance.Charged;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.variant.HushedScutter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The material a creature is at work on, where it holds it; halfway through it begins to glint. An Enderman carries its block by itself, and dust is only dust. */
@EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
final class ChargeRenderer {
    private ChargeRenderer() {}

    @SubscribeEvent
    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 eye = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        boolean any = false;
        for (Entity x : mc.level.entitiesForRendering()) {
            if (!(x instanceof Mob m) || !m.hasData(ModEnhance.CHARGE) || m instanceof EnderMan || m instanceof HushedScutter || !m.isAlive()) continue;
            Charge c = Charging.of(m);
            if (c.of().isEmpty()) continue;
            float done = c.done(mc.level.getGameTime() + partial), now = m.tickCount + partial;
            Vec3 at = Charging.at(m, partial).subtract(eye);
            ItemStack shown = done > 0.5F ? Charged.charge(c.of()) : c.of();
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot)));
            if (m instanceof Knucklebone) { // a house: over all of it, and it jumps when knocked on
                int knock = (int) (done * (c.until() - c.from())) % 34;
                pose.translate(0, knock < 13 && knock % 5 < 2 ? 0.04 : 0, 0);
                pose.scale(1.5F, 1.5F, 1.5F);
            } else if (m instanceof Skyfish) {
                pose.mulPose(Axis.YP.rotationDegrees(now * 5));
                pose.scale(0.45F, 0.45F, 0.45F);
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(now * 0.12F) * 35));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(now * 0.17F) * 15));
                pose.scale(0.5F, 0.5F, 0.5F);
            }
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(Charging.at(m, partial)));
            mc.getItemRenderer().renderStatic(shown, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, m.getId());
            pose.popPose();
            any = true;
        }
        if (any) buffers.endBatch();
    }
}
