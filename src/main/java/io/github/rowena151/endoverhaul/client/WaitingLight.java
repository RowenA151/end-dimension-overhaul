package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * Light in the open air that waits for the shader pack to finish the frame. Inside it a pack paints its sky over such light, or
 * draws faint colour as a dense white screen (the Onlooker's beam under Complementary). Quads, seen from the eye, that only add.
 */
final class WaitingLight {
    private WaitingLight() {}

    /** A corner of light, from the eye. */
    private record Corner(Vector3f at, float r, float g, float b) {}

    private static final List<Corner> WAITING = new ArrayList<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                WAITING.clear();
                BreathSky.noClouds();
            }
        });
        PackPass.replay(WaitingLight::draw);
    }

    /** Whether what is drawn now should wait: a pack draws the world, and not a picture in a screen. */
    static boolean waits() {
        return PackGlow.world() && PackPass.packToCome();
    }

    /** One corner, four to a face, for this frame's end. */
    static void add(Vector3f at, float r, float g, float b) {
        WAITING.add(new Corner(at, r, g, b));
    }

    /** Where to draw light in vanilla's {@link RenderType#lightning}: its own buffer, or what waits; null while a pack draws its shadows. */
    @Nullable
    static VertexConsumer lightning(MultiBufferSource buffers) {
        if (!waits()) return buffers.getBuffer(RenderType.lightning());
        return DeckMesh.shadowPass() ? null : new Waiting();
    }

    /** Takes a corner's place, then its colour. */
    private static final class Waiting implements VertexConsumer {
        private Vector3f at;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            at = new Vector3f(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            float a = alpha / 65025F;
            add(at, red * a, green * a, blue * a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    private static void draw(RenderLevelStageEvent e) {
        if (WAITING.isEmpty() || !PackPass.afterPack()) return;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        for (Corner c : WAITING) {
            // light is added, so it fades to black in the fog, as vanilla's does
            float t = Mth.clamp((c.at().length() - start) / Math.max(0.01F, end - start), 0, 1), left = 1 - t * t * (3 - 2 * t);
            out.addVertex(c.at().x, c.at().y, c.at().z).setColor(c.r() * left, c.g() * left, c.b() * left, 1); // (a corner without any opacity is not drawn)
        }
        WAITING.clear();
        MeshData mesh = out.build();
        if (mesh == null) return;
        BreathSky.lightAmongClouds(() -> draw(mesh));
    }

    private static void draw(MeshData mesh) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
