package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The void-tear sea as seen from inside the deep layer. From the islands it must read as the void, so
 * {@link VoidSurface} shades it black; down here it is the floor of the place, so it is a dark teal water with a slow,
 * faint glow rippling over it, and it melts into the deep's fog, the same colour as the sky there ({@link AbyssSky}):
 * no black plate and no horizon line. It fades in with {@link DeepVeil#depth} while VoidSurface is still under it.
 */
public final class DeepSea {
    private DeepSea() {}

    private static final ResourceLocation RIPPLE = EndOverhaul.id("textures/environment/deep_ripple.png");
    /** Just over VoidSurface's plane, so the two never fight where both draw. */
    private static final float Y = VoidSurface.Y + 0.01F;
    private static final int RINGS = 24, SPOKES = 48;
    private static final float[] COS = new float[SPOKES + 1], SIN = new float[SPOKES + 1];

    static {
        for (int k = 0; k <= SPOKES; k++) {
            COS[k] = (float) Math.cos(k * Math.PI * 2 / SPOKES);
            SIN[k] = (float) Math.sin(k * Math.PI * 2 / SPOKES);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DeepSea::render);
        PackPass.replay(DeepSea::render);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !UnderConfig.deepSea() || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        float deep = DeepVeil.depth(e.getCamera());
        var cam = e.getCamera().getPosition();
        if (deep <= 0 || cam.y <= Y + 0.05) return;
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = Math.max(fogStart + 1, RenderSystem.getShaderFogEnd());
        float[] fog = RenderSystem.getShaderFogColor();
        float y = (float) (Y - cam.y);
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);

        // the water: rings out to the fog's end, then one flat ring to the far plane
        // the alpha counts too: Fabulous lays this layer over the world by it, and the sea must reach the fog in full
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        int c = UnderConfig.deepSeaColor();
        float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, bl = (c & 255) / 255F, alpha = (float) UnderConfig.deepSeaOpacity();
        float far = Math.max(fogEnd + 16, mc.options.getEffectiveRenderDistance() * 64 - 16);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= RINGS; i++) {
            float r0 = fogEnd * i / RINGS, r1 = i == RINGS ? far : fogEnd * (i + 1) / RINGS;
            for (int k = 0; k < SPOKES; k++)
                for (int v = 0; v < 4; v++) {
                    float d = v == 0 || v == 3 ? r0 : r1;
                    int a = v < 2 ? k : k + 1;
                    float f = Mth.clamp(((float) Math.sqrt(d * d + y * y) - fogStart) / (fogEnd - fogStart), 0, 1);
                    // after a shader pack the far sea is left to the pack's own fog (as VoidSurface does)
                    float al = deep * (PackPass.replaying() ? alpha * (1 - f) : Mth.lerp(f, alpha, 1));
                    b.addVertex(pose, COS[a] * d, y, SIN[a] * d)
                            .setColor(Mth.lerp(f, r, fog[0]), Mth.lerp(f, g, fog[1]), Mth.lerp(f, bl, fog[2]), al);
                }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        // the glow: two layers of ripples drifting across each other, fixed to the world and gone into the fog
        float glow = (float) UnderConfig.deepSeaRipple() * deep;
        if (glow > 0.003F) {
            // the strength goes in the colour, not the alpha: this shader drops every pixel under 0.1 alpha
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO,
                    GlStateManager.DestFactor.ONE);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, RIPPLE);
            double time = (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) * UnderConfig.deepSeaRippleSpeed();
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int layer = 0; layer < 2; layer++) {
                double size = UnderConfig.deepSeaRippleSize() * (layer == 0 ? 1 : 1.7), su = layer == 0 ? time : -time * 0.7, sv = layer == 0 ? time * 0.6 : time;
                // the camera's own offset wrapped to one tile, so the texture stays sharp far from the origin
                double ou = Mth.positiveModulo((cam.x + su) / size, 1.0), ov = Mth.positiveModulo((cam.z + sv) / size, 1.0);
                for (int i = 0; i < RINGS; i++) {
                    float r0 = fogEnd * i / RINGS, r1 = fogEnd * (i + 1) / RINGS;
                    for (int k = 0; k < SPOKES; k++)
                        for (int v = 0; v < 4; v++) {
                            float d = v == 0 || v == 3 ? r0 : r1;
                            int a = v < 2 ? k : k + 1;
                            float x = COS[a] * d, z = SIN[a] * d;
                            float dist = (float) Math.sqrt(d * d + y * y), f = Mth.clamp(dist / fogEnd, 0, 1);
                            // seen almost edge-on the thin lines would only shimmer: fade them there
                            float lit = glow * (1 - f) * (1 - f) * Math.min(1, -y / dist * 5);
                            b.addVertex(pose, x, y + 0.01F, z).setUv((float) (ou + x / size), (float) (ov + z / size))
                                    .setColor(lit, lit, lit, 1);
                        }
                }
            }
            BufferUploader.drawWithShader(b.buildOrThrow());
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }
}
