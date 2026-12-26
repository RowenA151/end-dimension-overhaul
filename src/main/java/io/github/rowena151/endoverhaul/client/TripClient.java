package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enchant.SightGlass;
import io.github.rowena151.endoverhaul.firstsight.FirstSightTrip;
import io.github.rowena151.endoverhaul.firstsight.TripSky;
import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import io.github.rowena151.endoverhaul.sky.ConstellationShape;
import io.github.rowena151.endoverhaul.sky.SkyNames;
import io.github.rowena151.endoverhaul.sky.SkySync;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The First-sight trip on the client (first-sight-trip notes): through a raised First-sight glass in the End, the
 * standing wells (teal) and gates and Eyries (violet; named ones gold) the server sent show as figures low on the
 * horizon in the Lattice sky's art ({@link TripSky}); held on one for the scan time it is locked. In either sky, once a
 * light is locked, keeping the glass on it tells the server so ({@link FirstSightTrip.Hold}) and the charge runs. The
 * HUD shows the price as a ghost section on the XP bar and a ring of eight marks round the view: gold when locked,
 * dashed lilac-grey when the levels fall short, grey while the glass rests, filling cyan as it charges. No screen.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TripClient {
    private TripClient() {}

    private static final float[] WELL = {0.25F, 0.9F, 0.82F}, GATE = {0.72F, 0.5F, 1.0F}, GOLD = {0.91F, 0.87F, 0.68F}, PALE = {0.78F, 1.0F, 0.96F};
    private static long spied, aimed;
    private static int spyTicks, sinceHold;

    @SubscribeEvent
    static void layers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, EndOverhaul.id("trip_price"), TripClient::hud);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(TripClient::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            FirstSightTrip.clientTargets = new FirstSightTrip.Targets(List.of());
            FirstSightTrip.clientState = FirstSightTrip.State.NONE;
            spied = 0;
            io.github.rowena151.endoverhaul.gravity.Push.forget();
        });
    }

    private static boolean sight(Minecraft mc) {
        return mc.player != null && mc.level != null && SightGlass.reads(mc.player);
    }

    private static List<LatticeSky.Constellation> figures(Minecraft mc, List<FirstSightTrip.Target> ts) {
        List<LatticeSky.Constellation> out = new ArrayList<>(ts.size());
        var cam = mc.gameRenderer.getMainCamera().getPosition();
        for (FirstSightTrip.Target t : ts) out.add(TripSky.figure(cam.x, cam.z, t));
        return out;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        aimed = 0;
        if (!sight(mc)) {
            spied = 0;
            spyTicks = 0;
            return;
        }
        boolean hotkey = mc.player.isScoping() && !mc.player.isUsingItem();
        long locked = FirstSightTrip.clientState.id();
        long held = 0;
        if (mc.level.dimension() == Level.END) {
            List<FirstSightTrip.Target> ts = FirstSightTrip.clientTargets.targets();
            List<LatticeSky.Constellation> figs = figures(mc, ts);
            var look = mc.player.getViewVector(1.0F);
            double best = Double.MAX_VALUE;
            long id = 0;
            for (int i = 0; i < figs.size(); i++) {
                double a = TripSky.angle(look.x, look.y, look.z, figs.get(i).centre());
                double reach = Math.max(Math.toRadians(EndOverhaulConfig.skySpyglassDegrees()), Math.toRadians(figs.get(i).radiusDegrees()));
                if (a < reach && a < best) {
                    best = a;
                    id = ts.get(i).id();
                }
            }
            if (id != spied) {
                spied = id;
                spyTicks = 0;
            }
            if (spied != 0 && ++spyTicks == EndOverhaulConfig.firstSightScanTicks()) send(new FirstSightTrip.Scan(spied, hotkey));
            if (spied != 0 && spyTicks >= EndOverhaulConfig.firstSightScanTicks()) held = spied;
        } else if (mc.level.dimension() == Level.OVERWORLD) {
            held = SkyRenderer.heldId();
        }
        aimed = held;
        // On the locked light: keep telling the server, a few times a second (it cancels if the pings stop).
        if (held != 0 && held == locked && ++sinceHold >= 5) {
            sinceHold = 0;
            send(new FirstSightTrip.Hold(held, hotkey));
        }
    }

    private static void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload p) {
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null && conn.hasChannel(p.type())) net.neoforged.neoforge.network.PacketDistributor.sendToServer(p);
    }

    /** The End's targets as horizon figures, while a First-sight glass is raised there. */
    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (!sight(mc) || mc.level.dimension() != Level.END) return;
        List<FirstSightTrip.Target> ts = FirstSightTrip.clientTargets.targets();
        if (ts.isEmpty()) return;
        List<LatticeSky.Constellation> figs = figures(mc, ts);
        long locked = FirstSightTrip.clientState.id();
        double time = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Matrix4f pose = e.getModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        LatticeSky.Constellation named = null;
        FirstSightTrip.Target namedT = null;
        for (int f = 0; f < figs.size(); f++) {
            LatticeSky.Constellation c = figs.get(f);
            FirstSightTrip.Target t = ts.get(f);
            boolean own = SkySync.clientKnown.names().containsKey(t.id());
            float[] col = own ? GOLD : t.kind() == FirstSightTrip.Kind.WELL ? WELL : t.kind() == FirstSightTrip.Kind.WAYPOST ? PALE : GATE;
            boolean on = t.id() == spied || t.id() == locked;
            float boost = on ? 1.4F : 0.6F;
            float size = (float) Math.max(0.3, Math.min(0.9, c.radiusDegrees() / 4.0));
            if (on && (named == null || t.id() == locked)) {
                named = c;
                namedT = t;
            }
            if (t.id() == locked) {
                // The lock: a gold ring of eight marks round the figure; filling cyan while it charges.
                FirstSightTrip.State s = FirstSightTrip.clientState;
                float fill = s.chargeTick() >= 0 ? Math.min(1F, s.chargeTick() / (float) Math.max(1, s.chargeTicks())) : 0F;
                SkyDraw.arcs(b, pose, c.centre().x(), c.centre().y(), c.centre().z(), c.radiusDegrees() * 1.6 + 0.8, 0.12F, 8, 0.5F, time * 0.003, GOLD, 0.7F);
                if (fill > 0) SkyDraw.arcs(b, pose, c.centre().x(), c.centre().y(), c.centre().z(), c.radiusDegrees() * 1.6 + 1.3, 0.16F,
                        Math.max(1, Math.round(fill * 8)), 0.9F, 0, WELL, 0.9F);
            }
            List<LatticeSky.Star> stars = c.stars();
            double[] x = new double[stars.size()], y = new double[stars.size()], z = new double[stars.size()];
            for (int i = 0; i < stars.size(); i++) {
                x[i] = stars.get(i).dir().x();
                y[i] = stars.get(i).dir().y();
                z[i] = stars.get(i).dir().z();
            }
            int[] link = ConstellationShape.tree(x, y, z);
            for (int i = 0; i < stars.size(); i++) {
                LatticeSky.Star s = stars.get(i);
                float tw = 0.85F + 0.15F * (float) Math.sin(time * 0.07 + i * 1.3 + s.dir().x() * 40);
                SkyDraw.glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), size * 2.6F, col, 0.35F * boost * s.bright(), 10);
                SkyDraw.glow(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), size * 0.6F, col, Math.min(1F, boost * s.bright() * tw), 8);
                if (link[i] >= 0) {
                    LatticeSky.Dir d = stars.get(link[i]).dir();
                    SkyDraw.line(b, pose, s.dir().x(), s.dir().y(), s.dir().z(), d.x(), d.y(), d.z(), size * 0.1F, col, Math.min(1F, 0.35F * boost));
                }
            }
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        if (named != null) {
            var buffers = mc.renderBuffers().bufferSource();
            String own = SkySync.clientKnown.names().get(namedT.id());
            Component name = Component.literal(own != null ? own : SkyNames.generate(SkySync.clientGraph.nameSeed(), namedT.id()));
            SkyDraw.name(pose, e.getCamera(), buffers, named.centre().x(), named.centre().y(), named.centre().z(), named.radiusDegrees() * 1.6 + 1.5,
                    name, 0.9F, 0xF3EBC6, 0.85F);
            buffers.endBatch();
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * The price on the XP bar (a pale ghost section: the share of your levels the trip takes; lilac-grey when it is more
     * than you have) and the glass's ring of eight marks round the view.
     */
    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        FirstSightTrip.State s = FirstSightTrip.clientState;
        // Only while the glass rests on the locked light.
        if (!sight(mc) || s.id() == 0 || s.id() != aimed || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight();
        boolean poor = s.price() > s.have() && s.chargeTick() < 0;
        boolean cooling = s.cooling() > 0 && s.chargeTick() < 0;
        if (s.price() > 0 && !mc.player.getAbilities().instabuild) {
            float share = Math.min(1F, s.price() / (float) Math.max(1, s.have()));
            int x0 = w / 2 - 91, y = h - 32 + 3, x1 = x0 + 182, gx = x1 - Math.round(182 * share);
            g.fill(gx, y, x1, y + 5, poor ? 0x90B4A6C8 : 0x90C8FFF6);
            // Beside the bar's end: hearts, level and food fill the row over it.
            g.drawString(mc.font, "-" + s.price(), x1 + 4, y - 1, poor ? 0xFFB4A6C8 : 0xFFC8FFF6, true);
        }
        // The ring round the view.
        int cx = w / 2, cy = h / 2;
        float fill = s.chargeTick() >= 0 ? Math.min(1F, s.chargeTick() / (float) Math.max(1, s.chargeTicks())) : 0F;
        for (int k = 0; k < 8; k++) {
            if (poor && k % 2 == 1) continue; // dashed: it cannot be paid
            double a = -Math.PI / 2 + k * Math.PI / 4;
            int px = cx + (int) Math.round(Math.cos(a) * 11), py = cy + (int) Math.round(Math.sin(a) * 11);
            int colour = cooling ? 0xC0808080 : poor ? 0xC0B4A6C8 : k < Math.round(fill * 8) ? 0xFF3FE6D2 : 0xE0E8DFAE;
            g.fill(px - 1, py - 1, px + 1, py + 1, colour);
        }
    }
}
