package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.first.WaymastLamps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * Draws each Waymast lamp as the server says it is for this player ({@link WaymastLamps}): a star-gold glow with today's
 * asked item turning over it (an ask is open for you), an abyss-cyan glow (you answered here today), or a few cold ash
 * flecks (the well is dry or its First are gone). A plain lamp is left as it is.
 */
public final class WaymastLampsClient {
    private WaymastLampsClient() {}

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0xE8 / 255F, 0xDF / 255F, 0xAE / 255F), 1.6F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F), 1.6F);

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WaymastLampsClient::tick);
        NeoForge.EVENT_BUS.addListener(WaymastLampsClient::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> WaymastLamps.clientLamps = new WaymastLamps.Lamps(java.util.List.of()));
    }

    private static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || mc.level.dimension() != Level.END) return;
        if (mc.level.getGameTime() % 4 != 0) return;
        var r = mc.level.random;
        for (WaymastLamps.Lamp l : WaymastLamps.clientLamps.lamps()) {
            double x = l.pos().getX() + 0.5, y = l.pos().getY() + 0.5, z = l.pos().getZ() + 0.5;
            switch (l.state()) {
                case WaymastLamps.OPEN, WaymastLamps.ANSWERED -> {
                    var dust = l.state() == WaymastLamps.OPEN ? GOLD : CYAN;
                    for (int i = 0; i < 3; i++) {
                        double a = r.nextDouble() * Math.PI * 2;
                        mc.level.addParticle(dust, x + Math.cos(a) * 0.9, y + (r.nextDouble() - 0.5) * 1.2, z + Math.sin(a) * 0.9, 0, 0.01, 0);
                    }
                }
                case WaymastLamps.DARK -> {
                    if (r.nextInt(4) == 0) mc.level.addParticle(ParticleTypes.WHITE_ASH, x + (r.nextDouble() - 0.5), y, z + (r.nextDouble() - 0.5), 0, -0.02, 0);
                }
                default -> {}
            }
        }
    }

    /** Today's asked item, turning slowly a block and a half over each open lamp. */
    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        var lamps = WaymastLamps.clientLamps.lamps();
        if (lamps.isEmpty()) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float spin = (mc.level.getGameTime() % 360 + partial) * 2F;
        for (WaymastLamps.Lamp l : lamps) {
            if (l.state() != WaymastLamps.OPEN || l.item() == net.minecraft.world.item.Items.AIR) continue;
            pose.pushPose();
            pose.translate(l.pos().getX() + 0.5 - cam.x, l.pos().getY() + 2.1 - cam.y, l.pos().getZ() + 0.5 - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(spin));
            pose.scale(1.2F, 1.2F, 1.2F);
            mc.getItemRenderer().renderStatic(new ItemStack(l.item()), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    pose, buffers, mc.level, 0);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
