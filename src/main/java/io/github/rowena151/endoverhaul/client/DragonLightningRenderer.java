package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.weather.DragonLightning;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

/** A Dragon Storm's bolt: vanilla's lightning shape (LightningBoltRenderer), drawn dragon's-breath purple. */
public class DragonLightningRenderer extends EntityRenderer<DragonLightning> {
    private static final float R = 0.62F, G = 0.30F, B = 0.92F;

    public DragonLightningRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(DragonLightning bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float[] xs = new float[8], zs = new float[8];
        float x = 0, z = 0;
        RandomSource r = RandomSource.create(bolt.seed);
        for (int i = 7; i >= 0; i--) {
            xs[i] = x;
            zs[i] = z;
            x += r.nextInt(11) - 5;
            z += r.nextInt(11) - 5;
        }
        // Drawn at once with the fog pushed out: a storm's bolt is seen through the deck's violet haze, as lightning
        // is through a thunderstorm (the batched lightning type would fade it to the fog's colour).
        com.mojang.blaze3d.vertex.BufferBuilder vc = com.mojang.blaze3d.vertex.Tesselator.getInstance()
                .begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = pose.last().pose();
        for (int layer = 0; layer < 4; layer++) {
            RandomSource r1 = RandomSource.create(bolt.seed);
            for (int branch = 0; branch < 3; branch++) {
                int top = branch > 0 ? 7 - branch : 7, bottom = branch > 0 ? top - 2 : 0;
                float px = xs[top] - x, pz = zs[top] - z;
                for (int seg = top; seg >= bottom; seg--) {
                    float ox = px, oz = pz;
                    if (branch == 0) {
                        px += r1.nextInt(11) - 5;
                        pz += r1.nextInt(11) - 5;
                    } else {
                        px += r1.nextInt(31) - 15;
                        pz += r1.nextInt(31) - 15;
                    }
                    float w1 = 0.1F + layer * 0.2F, w2 = 0.1F + layer * 0.2F;
                    if (branch == 0) {
                        w1 *= seg * 0.1F + 1.0F;
                        w2 *= (seg - 1.0F) * 0.1F + 1.0F;
                    }
                    quad(m, vc, px, pz, seg, ox, oz, w1, w2, false, false, true, false);
                    quad(m, vc, px, pz, seg, ox, oz, w1, w2, true, false, true, true);
                    quad(m, vc, px, pz, seg, ox, oz, w1, w2, true, true, false, true);
                    quad(m, vc, px, pz, seg, ox, oz, w1, w2, false, true, false, false);
                }
            }
        }
        com.mojang.blaze3d.vertex.MeshData mesh = vc.build();
        if (mesh == null) return;
        float fogStart = com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(), fogEnd = com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(Float.MAX_VALUE);
        RenderType.lightning().draw(mesh);
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(fogStart);
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd);
    }

    private static void quad(Matrix4f m, VertexConsumer c, float x1, float z1, int i, float x2, float z2, float w1, float w2, boolean a, boolean b, boolean cc,
            boolean d) {
        c.addVertex(m, x1 + (a ? w2 : -w2), i * 16, z1 + (b ? w2 : -w2)).setColor(R, G, B, 0.3F);
        c.addVertex(m, x2 + (a ? w1 : -w1), (i + 1) * 16, z2 + (b ? w1 : -w1)).setColor(R, G, B, 0.3F);
        c.addVertex(m, x2 + (cc ? w1 : -w1), (i + 1) * 16, z2 + (d ? w1 : -w1)).setColor(R, G, B, 0.3F);
        c.addVertex(m, x1 + (cc ? w2 : -w2), i * 16, z1 + (d ? w2 : -w2)).setColor(R, G, B, 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(DragonLightning bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
