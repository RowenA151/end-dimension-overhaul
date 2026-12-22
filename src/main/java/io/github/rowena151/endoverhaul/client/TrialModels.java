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
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The Trial Core's and Trial Vault's moving and glowing parts (scripts/trial-visuals.py makes the models) and the few ways
 * they are drawn: lit by the world, as a full-bright crystal, or as light added over whatever is behind.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class TrialModels {
    private TrialModels() {}

    static final ModelResourceLocation CORE_GLOW = id("trial_core_glow"), CLAW = id("trial_core_claw"), CLAW_GLOW = id("trial_core_claw_glow"),
            LAMP_SOCKET = id("trial_lamp_socket"), LAMP = id("trial_lamp"), MOTE = id("trial_mote"), CRYSTAL = id("trial_crystal"), SHELL = id("trial_crystal_shell"),
            VAULT_GLOW = id("trial_vault_glow"), VAULT_INSIDE = id("trial_vault_inside"), LOOT = id("trial_vault_loot"),
            DOOR_LEFT = id("trial_vault_door_left"), DOOR_RIGHT = id("trial_vault_door_right"), LOCK_LEFT = id("trial_vault_lock_left"), LOCK_RIGHT = id("trial_vault_lock_right");
    static final float PX = 1F / 16F;

    private static ModelResourceLocation id(String name) {
        return ModelResourceLocation.standalone(EndOverhaul.id("block/" + name));
    }

    @SubscribeEvent
    static void register(ModelEvent.RegisterAdditional e) {
        for (ModelResourceLocation m : List.of(CORE_GLOW, CLAW, CLAW_GLOW, LAMP_SOCKET, LAMP, MOTE, CRYSTAL, SHELL, VAULT_GLOW, VAULT_INSIDE, LOOT,
                DOOR_LEFT, DOOR_RIGHT, LOCK_LEFT, LOCK_RIGHT)) e.register(m);
    }

    private static void draw(VertexConsumer c, PoseStack pose, ModelResourceLocation model, float r, float g, float b, int light) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), c, null, mc.getModelManager().getModel(model), r, g, b, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }

    /** A solid part in the world's light. */
    static void solid(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, int light) {
        draw(buffers.getBuffer(opaque()), pose, model, 1F, 1F, 1F, light);
    }

    /**
     * Not {@code entityCutout}: with the block atlas that is one of the level renderer's fixed buffers, drawn after every
     * block entity, so the crystal would paint over its own glow.
     */
    private static RenderType opaque() {
        return RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    }

    /** A solid part of the state's colour, full-bright once it glows ({@code bright} 0 to 1), its facets still shaded. */
    static void crystal(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, TrialPose.State s, float bright, int light) {
        int lit = Math.round(15 * Math.min(1F, bright));
        int l = LightTexture.pack(Math.max(LightTexture.block(light), lit), Math.max(LightTexture.sky(light), lit));
        draw(buffers.getBuffer(opaque()), pose, model, s.r, s.g, s.b, l);
    }

    /** Light: the part's shape in a colour, added over what is behind it, never shaded. */
    static void glow(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, float r, float g, float b, float k) {
        if (k <= 0.004F) return;
        draw(buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS)), pose, model, r * k, g * k, b * k, LightTexture.FULL_BRIGHT);
    }

    static void glow(MultiBufferSource buffers, PoseStack pose, ModelResourceLocation model, TrialPose.State s, float k) {
        glow(buffers, pose, model, s.r, s.g, s.b, k);
    }

    /** An End Crystal in small: a bright cube on its corner in a glass shell turning the other way, with a halo of light. */
    static void crystalCage(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float x, float y, float z, float scale, float beat, int light) {
        pose.pushPose();
        pose.translate(x * PX, y * PX, z * PX);
        pose.scale(scale, scale, scale);
        pose.pushPose();
        tilt(pose, s.spin);
        crystal(buffers, pose, CRYSTAL, s, s.glow, light);
        glow(buffers, pose, CRYSTAL, 1F, 1F, 1F, 0.35F * s.glow * beat);
        halo(buffers, pose, s, 1.5F, 0.22F * s.glow * beat);
        halo(buffers, pose, s, 2.1F, 0.10F * s.glow * beat);
        pose.popPose();
        tilt(pose, -s.spin * 0.6F + 0.5F);
        crystal(buffers, pose, SHELL, s, s.glow, light);
        pose.popPose();
    }

    private static void halo(MultiBufferSource buffers, PoseStack pose, TrialPose.State s, float size, float k) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(size, size, size);
        pose.translate(-0.5F, -0.5F, -0.5F);
        glow(buffers, pose, CRYSTAL, s, k);
        pose.popPose();
    }

    /** Stands a part modelled round (8, 8, 8) on its corner at the origin, turned by {@code spin}. */
    private static void tilt(PoseStack pose, float spin) {
        pose.mulPose(Axis.YP.rotation(spin));
        pose.mulPose(Axis.XP.rotationDegrees(35.26F));
        pose.mulPose(Axis.ZP.rotationDegrees(45F));
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    /**
     * Vertices of plain added light, in model pixels. Drawn like the glow parts (a white texel of their sheet), never as
     * lightning: that writes depth, and a sheet of it through the crystal would cut the crystal in half.
     */
    private record Light(VertexConsumer c, PoseStack.Pose pose, float u, float v) {
        Light(MultiBufferSource buffers, PoseStack pose) {
            this(buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS)), pose.last(), sheetSprite().getU(127F / 128F), sheetSprite().getV(127F / 128F));
        }

        private static TextureAtlasSprite sheetSprite() {
            return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(EndOverhaul.id("block/trial_glow"));
        }

        void add(float x, float y, float z, TrialPose.State s, float k) {
            c.addVertex(pose, x * PX, y * PX, z * PX).setColor(s.r * k, s.g * k, s.b * k, 1F).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0F, 1F, 0F);
        }
    }

    /** An upright blade of light through the block's middle, turned to {@code angle}: brightest at its foot and along its middle, fading to nothing at the sides and top. */
    static void blade(MultiBufferSource buffers, PoseStack pose, float angle, float half, float from, float to, TrialPose.State s, float k) {
        Light v = new Light(buffers, pose);
        float dx = (float) Math.cos(angle) * half, dz = (float) Math.sin(angle) * half;
        for (int way = -1; way <= 1; way += 2)
            for (int side = 0; side < 2; side++)
                for (int i = 0; i < 4; i++) {
                    int c = side == 0 ? i : 3 - i; // corners: foot middle, foot edge, top edge, top middle; both windings
                    boolean edge = c == 1 || c == 2, top = c >= 2;
                    v.add(8 + (edge ? dx * way : 0F), top ? to : from, 8 + (edge ? dz * way : 0F), s, edge || top ? 0F : k);
                }
    }

    /** One sheet of light, seen from both sides: {@code a}-{@code b} its bright edge, {@code c}-{@code d} the edge it fades out at. */
    static void sheet(MultiBufferSource buffers, PoseStack pose, float[] a, float[] b, float[] c, float[] d, TrialPose.State s, float k) {
        Light v = new Light(buffers, pose);
        for (int side = 0; side < 2; side++) {
            float[][] q = side == 0 ? new float[][] {a, b, c, d} : new float[][] {b, a, d, c};
            for (int i = 0; i < 4; i++) v.add(q[i][0], q[i][1], q[i][2], s, i < 2 ? k : 0F);
        }
    }
}
