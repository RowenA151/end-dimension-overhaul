package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.TrialPose;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The Trial Core's and Trial Vault's few drawn parts (scripts/trial-visuals.py makes the models): solid ones in the world's
 * light, and lights in the state's colour, full-bright while they glow. Nothing is blended over the world, as in vanilla.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class TrialModels {
    private TrialModels() {}

    static final ModelResourceLocation CRYSTAL = id("trial_crystal"), CORE_LIGHTS = id("trial_core_lights"), LAMP = id("trial_core_lamp"),
            SHUTTER = id("trial_core_shutter"), SEAL = id("trial_core_seal"), VAULT_LIGHTS = id("trial_vault_lights"), DOOR = id("trial_vault_door"),
            LOCK = id("trial_vault_lock");
    static final float PX = 1F / 16F;

    private static ModelResourceLocation id(String name) {
        return ModelResourceLocation.standalone(EndOverhaul.id("block/" + name));
    }

    @SubscribeEvent
    static void register(ModelEvent.RegisterAdditional e) {
        for (ModelResourceLocation m : List.of(CRYSTAL, CORE_LIGHTS, LAMP, SHUTTER, SEAL, VAULT_LIGHTS, DOOR, LOCK)) e.register(m);
    }

    private static void draw(VertexConsumer c, PoseStack pose, ModelResourceLocation model, float r, float g, float b, int light) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), c, null, mc.getModelManager().getModel(model), r, g, b, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }

    /** Any part goes through here: the doors and shutters are seen from both sides. */
    private static VertexConsumer buffer(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
    }

    /** A solid part in the world's light. */
    static void solid(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, int light) {
        draw(buffer(buffers), pose, model, 1F, 1F, 1F, light);
    }

    /** A light in the state's colour: full-bright and {@code k} strong (0 to 1), or an unlit lamp in the world's light at 0. */
    static void lamp(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, TrialPose.State s, float k, int light) {
        k = Math.max(0F, Math.min(1F, k));
        int lit = Math.round(15 * k), l = LightTexture.pack(Math.max(LightTexture.block(light), lit), Math.max(LightTexture.sky(light), lit));
        draw(buffer(buffers), pose, model, mix(TrialPose.ASH >> 16, s.r, k), mix(TrialPose.ASH >> 8, s.g, k), mix(TrialPose.ASH, s.b, k), l);
    }

    private static float mix(int ash, float lit, float k) {
        float a = (ash & 255) / 255F;
        return a + (lit - a) * k;
    }

    /** The crystal in the middle of the block, standing on its corner and turning, like the creature in a spawner. */
    static void crystal(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float k, int light) {
        if (s.prize < 0.02F) return;
        pose.pushPose();
        pose.translate(0.5F, 8F * PX, 0.5F);
        pose.scale(s.prize, s.prize, s.prize);
        pose.mulPose(Axis.YP.rotation(s.spin));
        pose.mulPose(Axis.XP.rotationDegrees(35.26F));
        pose.mulPose(Axis.ZP.rotationDegrees(45F));
        pose.translate(-0.5F, -0.5F, -0.5F);
        lamp(buffers, pose, CRYSTAL, s, k, light);
        pose.popPose();
    }
}
