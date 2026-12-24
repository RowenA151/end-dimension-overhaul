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
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The Trial Core's and Trial Vault's few drawn parts (scripts/trial-visuals.py makes the models): solid ones in the world's
 * light, lights in the state's colour, full-bright while they glow, and a small soft halo round those.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class TrialModels {
    private TrialModels() {}

    static final ModelResourceLocation CRYSTAL = id("trial_crystal"), SHELL = id("trial_crystal_shell"), CORE_LIGHTS = id("trial_core_lights"), CORE_HALO = id("trial_core_halo"), WAVE_CRYSTAL = id("trial_core_crystal"), WAVE_STUB = id("trial_core_stub"), CHARGE = id("trial_core_charge"),
            SHUTTER = id("trial_core_shutter"), SEAL = id("trial_core_seal"), VAULT_LIGHTS = id("trial_vault_lights"),
            VAULT_HALO = id("trial_vault_halo"), DOOR_LEFT = id("trial_vault_door_left"), DOOR_RIGHT = id("trial_vault_door_right"),
            LOCK_LEFT = id("trial_vault_lock_left"), LOCK_RIGHT = id("trial_vault_lock_right");
    static final float PX = 1F / 16F;

    private static ModelResourceLocation id(String name) {
        return ModelResourceLocation.standalone(EndOverhaul.id("block/" + name));
    }

    @SubscribeEvent
    static void register(ModelEvent.RegisterAdditional e) {
        for (ModelResourceLocation m : List.of(CRYSTAL, SHELL, CORE_LIGHTS, CORE_HALO, WAVE_CRYSTAL, WAVE_STUB, CHARGE, SHUTTER, SEAL, VAULT_LIGHTS, VAULT_HALO, DOOR_LEFT, DOOR_RIGHT, LOCK_LEFT, LOCK_RIGHT)) e.register(m);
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

    /** The crystal in the middle of the block, an End Crystal in small in its glass, turning like the creature in a spawner. */
    static void crystal(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float k, int light) {
        crystal(buffers, pose, s, k, light, 1F);
    }

    /** One of a vault's prizes in the crystal's place, {@code size} of its full size, bright and in a soft light of the state's colour: most of them are dark things. */
    static void prize(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, ItemStack item, float size, int light, Level level) {
        if (size * s.prize < 0.02F) return;
        pose.pushPose();
        pose.translate(0.5F, 7.7F * PX, 5.6F * PX); // near the window and low in it: from eye height the roof hides what stands higher or farther in
        pose.pushPose();
        pose.translate(0F, 0F, 2.4F * PX); // the light stays in the middle, or its corners sweep out through the shut door
        tilt(pose, s.spin);
        halo(buffers, pose, s, 1.5F, 0.16F * s.glow);
        halo(buffers, pose, s, 2.1F, 0.1F * s.glow);
        pose.popPose();
        pose.mulPose(Axis.YP.rotation(s.spin));
        pose.scale(PRIZE * s.prize * size, PRIZE * s.prize * size, PRIZE * s.prize * size);
        Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, LightTexture.pack(Math.max(LightTexture.block(light), PRIZE_LIGHT), LightTexture.sky(light)),
                OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }

    /** A prize's width in the cage, blocks, and the least light it stands in. */
    private static final float PRIZE = 0.46F;
    private static final int PRIZE_LIGHT = 15;

    /** As above, {@code heart} of its size. */
    static void crystal(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float k, int light, float heart) {
        if (s.prize * heart < 0.02F) return;
        pose.pushPose();
        pose.translate(0.5F, 8F * PX, 0.5F);
        pose.scale(s.prize * heart, s.prize * heart, s.prize * heart);
        pose.pushPose();
        tilt(pose, s.spin);
        lamp(buffers, pose, CRYSTAL, s, k, light);
        halo(buffers, pose, s, 1.35F, 0.3F * k);
        halo(buffers, pose, s, 1.9F, 0.16F * k);
        pose.popPose();
        tilt(pose, 0.5F - s.spin * 0.6F);
        lamp(buffers, pose, SHELL, s, k, light);
        pose.popPose();
    }

    /** Stands a part modelled round (8, 8, 8) on its corner at the origin, turned by {@code spin}. */
    private static void tilt(PoseStack pose, float spin) {
        pose.mulPose(Axis.YP.rotation(spin));
        pose.mulPose(Axis.XP.rotationDegrees(35.26F));
        pose.mulPose(Axis.ZP.rotationDegrees(45F));
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    private static void halo(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float size, float k) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(size, size, size);
        pose.translate(-0.5F, -0.5F, -0.5F);
        glow(buffers, pose, CRYSTAL, s, k);
        pose.popPose();
    }

    /**
     * Light: the part's shape in the state's colour, added over what is behind it, never shaded. Under a pack its strength is its
     * alpha, not a darker colour: Iris adds such light by alpha, packs take its colour to a power, and Photon lays it over what
     * is behind, where a dark colour covered the crystal. Where a pack covers with any of it ({@link PackGlow#covers}) the halos
     * are left out, and the time in the cage is drawn strong enough to shine.
     */
    static void glow(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, TrialPose.State s, float k) {
        if (PackGlow.covers()) k = model == CHARGE ? 2F * k : 0F;
        if (k <= 0.004F) return;
        VertexConsumer c = buffers.getBuffer(GlowTypes.added(InventoryMenu.BLOCK_ATLAS));
        boolean pack = PackGlow.world() && DeckMesh.shaderPackInUse();
        float lit = pack ? 1F : k, alpha = pack ? Math.min(1F, k) : 1F;
        for (BakedQuad q : Minecraft.getInstance().getModelManager().getModel(model).getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null))
            c.putBulkData(pose.last(), q, s.r * lit, s.g * lit, s.b * lit, alpha, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
