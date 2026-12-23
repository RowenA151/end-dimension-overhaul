package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * The light in the air round an End Crystal, as in the mod's films: a soft halo that breathes with it, wherever one stands, so
 * the ones still alight on the dragon's towers show from across the island. It goes with the crystal.
 */
final class CrystalHalo {
    private CrystalHalo() {}

    private static final float[] VIOLET = {0.72F, 0.5F, 1.0F}, PALE = {1.0F, 0.86F, 1.0F};

    /** How many blocks nearer to the eye than the crystal it is drawn: clear of it, by about as much as the light needs to fade. */
    private static final double PULL = 2.2;

    static void register() {
        NeoForge.EVENT_BUS.addListener(CrystalHalo::draw);
        PackPass.replay(CrystalHalo::draw);
        SoftLight.register();
    }

    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        var level = Minecraft.getInstance().level;
        float strength = LookConfig.HALO.f() * (PackPass.afterPack() ? LookConfig.HALO_PACK.f() : 1);
        if (level == null || strength <= 0) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        FogReach fog = FogReach.now();
        Vector3f right = null, up = null;
        BufferBuilder b = null;
        for (Entity n : level.entitiesForRendering()) {
            if (!(n instanceof EndCrystal c) || c.isInvisible()) continue;
            Vec3 at = c.getPosition(partial).add(0, EndCrystalRenderer.getY(c, partial) + 2, 0).subtract(cam);
            double far = at.length();
            float clear = 1 - (float) Mth.clamp((far - fog.start()) / (fog.end() - fog.start()), 0, 1);
            if (clear <= 0 || far < 0.5) continue;
            if (b == null) {
                b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                right = new Vector3f(e.getCamera().getLeftVector()).negate();
                up = new Vector3f(e.getCamera().getUpVector());
            }
            float breath = 0.88F + 0.12F * Mth.sin((c.time + partial) * 0.09F);
            at = at.scale(Math.max(0.2, 1 - PULL / Math.max(PULL, far))); // before the crystal and its cage, not cut by them
            double size = LookConfig.HALO_SIZE.get() * (0.94 + 0.06 * breath) + far * 0.012; // never lost in the distance
            float a = strength * clear * breath * (float) Mth.clamp((far - 0.5) / 4, 0, 1); // not in the face of who stands at it
            StarfallView.glow(b, at, right, up, size, VIOLET, 0.42F * a);
            StarfallView.glow(b, at, right, up, size * 0.55, VIOLET, 0.4F * a);
            StarfallView.glow(b, at, right, up, size * 0.26, PALE, 0.5F * a);
        }
        var mesh = b == null ? null : b.build();
        if (mesh == null) return;
        SoftLight.light(LookConfig.HALO_SOFT.f());
        RenderSystem.enableDepthTest();
        BufferUploader.drawWithShader(mesh);
        StarfallView.done();
    }
}
