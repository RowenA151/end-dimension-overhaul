package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyStormConfig;
import io.github.rowena151.endoverhaul.domain.BreathDeck;
import io.github.rowena151.endoverhaul.domain.SkyBanks;
import io.github.rowena151.endoverhaul.domain.StormFogCurve;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The storm banks that drift through the sky layer ({@link SkyBanks}, docs/22), in the look of the storm deck over a
 * dragon's domain ({@link StormBoxes} makes their boxes, {@link BreathSky} lends its layer), and the storm sea under the islands, made of the same banks. Unlike the deck, which is worked out again
 * several times a second, a bank keeps its shape for its whole life: its boxes are sent to the graphics card once and
 * only moved, and are made again (at most {@link #BAKES} banks a frame) when the eye has gone far enough round it that
 * they would be drawn in the wrong order. Only from over the Starveil; drawn after its sheet, which lies under them.
 */
public final class SkyStorms {
    private SkyStorms() {}

    /** A bank's boxes as last made: for an eye with the bank's middle at (x, y, z) from it. */
    private static final class Baked {
        /** Null while the boxes are drawn without the cached mesh (then {@link #boxes} holds them). */
        @Nullable
        VertexBuffer buffer;
        @Nullable
        float[] boxes;
        /** The bank's shape at its level of detail, which its boxes are sorted from again as the eye moves. */
        float[] form = new float[0];
        double x, y, z;
        boolean any;
        int detail = -1;
        long seen;
        /** When it was first made, or began to turn to this level of detail: a bank gathers in over {@link #GATHER} from then, so none pops into view. */
        long born = System.nanoTime();
        int count;
        /** The boxes of the last level of detail, which thin away as this one's gather. */
        @Nullable
        Baked before;

        void close() {
            if (buffer != null) buffer.close();
            buffer = null;
            if (before != null) before.close();
            before = null;
        }
    }

    /** Makes the banks' boxes, on the render thread. */
    private static final StormBoxes BOXES = new StormBoxes();
    private static final Map<Long, Baked> BAKED = new HashMap<>();
    /** Banks made or made again in one frame, at most, the nearest first: coming up through the veil never makes them all at once. */
    private static final int BAKES = 2;
    /** Nanoseconds a newly made bank takes to show in full. */
    private static final float GATHER = 1.5E9F;
    /** Nanoseconds a bank takes to turn from one level of detail to the next. */
    private static final float TURN_OVER = 0.6E9F;
    /** A bank is made again once the eye has moved this share of its distance (never under {@link #MOVE} blocks). */
    private static final double TURN = 0.25, MOVE = 8;
    /** Nanoseconds a bank out of sight keeps its boxes. */
    private static final long KEEP = 10_000_000_000L;
    /** A move (blocks) no eye makes: every face of a bank's boxes goes in, since they may be looked at from any side before they are made again. */
    private static final float EVERY_FACE = 1.0E6F;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SkyStorms::render);
        PackPass.replay(SkyStorms::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            if (RenderSystem.isOnRenderThread()) clear();
            else RenderSystem.recordRenderCall(SkyStorms::clear);
        });
    }

    private static void clear() {
        BAKED.values().forEach(Baked::close);
        BAKED.clear();
    }

    /** How much of the banks shows to an eye at {@code y}: none from under the veil, all from over it. */
    private static float show(Minecraft mc, double y) {
        if (mc.level == null || mc.level.dimension() != Level.END || !SkyStormConfig.banks() && !SkyStormConfig.sea() || BreathSky.clouds(mc) == CloudStatus.OFF) return 0;
        return SkyConfig.veil() ? Starveil.over(y) : 1;
    }

    private static double time(Minecraft mc, float partial) {
        return mc.level.getGameTime() + (double) partial;
    }

    /** 0..1: how deep in a bank the eye is; {@link StormFog} closes in by it. */
    static float haze(Vec3 eye) {
        Minecraft mc = Minecraft.getInstance();
        float show = SkyStormConfig.fogDistance() > 0 ? show(mc, eye.y) : 0;
        if (show <= 0) return 0;
        double time = time(mc, 0), in = SkyStormConfig.banks() ? SkyBanks.density(eye.x, eye.y, eye.z, time, SkyStormConfig.params()) : 0;
        if (SkyStormConfig.sea()) in = Math.max(in, SkyBanks.density(eye.x, eye.y, eye.z, time, SkyStormConfig.seaParams()));
        return show * (float) in;
    }

    /** A bank in view: how far off, where sight of its kind ends, how far a bank of its kind may reach, how tall its kind stands, and its level of detail. */
    private record Seen(SkyBanks.Bank bank, float distance, float sight, float reach, double tall, int detail) {}

    /** Where sight of one kind of bank ends (0: not looked yet), and when that was last worked out. */
    private static final class Sight {
        float end;
        long at;

        /** Goes over to {@code to}: where one bank more or less comes or goes the far ones would all jump with it. */
        float ease(float to, long now) {
            double dt = (now - at) / 1.0E9;
            end = end == 0 || dt > 1 ? to : StormFogCurve.ease(end, to, dt, SIGHT_EASE);
            at = now;
            return end;
        }
    }

    private static final Sight BANK_SIGHT = new Sight(), SEA_SIGHT = new Sight();
    /** Seconds in which the end of sight makes most of its way to where it belongs. */
    private static final double SIGHT_EASE = 0.5;

    /** Adds the banks of {@code p} in view to {@code out}: about the {@code most} nearest. */
    private static void look(List<Seen> out, RenderLevelStageEvent e, Vec3 cam, float limit, double time, SkyBanks.Params p, int most, double finer, Sight sight, long now) {
        if (most <= 0) return;
        List<SkyBanks.Bank> banks = SkyBanks.near(cam.x, cam.z, limit, time, p);
        banks.sort(Comparator.comparingDouble(b -> cam.distanceToSqr(b.x(), b.y(), b.z())));
        // Past the most that are drawn, sight ends at the first bank left out, so the cut is a soft fade, never a pop.
        float to = limit;
        if (banks.size() > most) {
            SkyBanks.Bank past = banks.get(most);
            to = Math.min(limit, (float) Math.sqrt(cam.distanceToSqr(past.x(), past.y(), past.z())));
        }
        float end = Math.min(limit, sight.ease(to, now));
        double reach = SkyBanks.reach(p);
        // Out of sight: not drawn (they keep their boxes a while).
        for (SkyBanks.Bank b : banks)
            if (e.getFrustum().isVisible(new net.minecraft.world.phys.AABB(b.x() - reach, b.y() - 50, b.z() - reach, b.x() + reach, b.y() + 150, b.z() + reach)))
            {
                double d = Math.sqrt(cam.distanceToSqr(b.x(), b.y(), b.z()));
                if (d >= end) break; // the rest are farther still
                out.add(new Seen(b, (float) d, end, (float) reach, p.tall(), StormBoxes.detail(d, finer)));
            }
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        float show = show(mc, cam.y);
        if (show <= 0.004F) {
            if (!BAKED.isEmpty()) clear();
            return;
        }
        long now = System.nanoTime();
        double time = time(mc, e.getPartialTick().getGameTimeDeltaPartialTick(false));
        float limit = (float) Math.min(SkyStormConfig.drawDistance(), Math.max(128, mc.gameRenderer.getDepthFar() * 0.9));
        long start = System.nanoTime();
        boolean fast = BreathSky.clouds(mc) == CloudStatus.FAST;
        List<Seen> banks = new ArrayList<>();
        if (SkyStormConfig.banks()) look(banks, e, cam, limit, time, SkyStormConfig.params(), SkyStormConfig.drawMax(), fast ? 0.6 : 1, BANK_SIGHT, now);
        if (SkyStormConfig.sea()) look(banks, e, cam, limit, time, SkyStormConfig.seaParams(), SkyStormConfig.seaDrawMax(), SkyStormConfig.seaDetail() * (fast ? 0.6 : 1), SEA_SIGHT, now);
        banks.sort(Comparator.comparingDouble(Seen::distance));
        BAKED.values().removeIf(b -> {
            if (now - b.seen <= KEEP) return false;
            b.close();
            return true;
        });
        if (banks.isEmpty()) return;
        boolean direct = DeckMesh.shaderPackInUse() && !PackPass.replaying(); // as BreathSky: a pack's own target can't take the layer
        boolean mesh = EndOverhaulConfig.deckCachedMesh() && DeckMesh.available();
        int left = BAKES;
        for (Seen b : banks) if (bake(b.bank(), b.tall(), cam, b.detail(), mesh, left > 0, now)) left--;

        float opacity = (float) SkyStormConfig.opacity() * show, inside = haze(cam), clear = SkyStormConfig.clearing();
        float heave = (float) ((time * 0.04) % (Math.PI * 2)), swell = (float) ((time * 0.052) % (Math.PI * 2));
        int target = 0;
        if (direct) {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, BreathSky.PLAIN);
        } else target = BreathSky.beginLayer(mc);
        // Far to near: a nearer bank goes over a farther one. Then, once all their colours are in, the banks' depth.
        for (int pass = 0; pass < (mesh && !direct ? 2 : 1); pass++) {
            for (int k = banks.size() - 1; k >= 0; k--) {
                Seen one = banks.get(k);
                SkyBanks.Bank b = one.bank();
                float sight = one.sight(), reach = one.reach();
                Baked m = BAKED.get(b.shape());
                if (m == null) continue;
                float x = (float) (b.x() - cam.x), y = (float) (b.y() - cam.y), z = (float) (b.z() - cam.z);
                // It melts into the air at the end of sight, as it does at the ends of its life.
                float d = Mth.sqrt(x * x + y * y + z * z);
                float a = (float) b.weight() * smooth((sight - d) / (sight * 0.35F));
                // From inside a bank its fog hides the others.
                a *= 1 - inside * smooth((d - reach) / reach);
                float glow = 1 + 0.7F * (float) BreathDeck.flash(b.shape(), 0, time, b.strength(), EndOverhaulConfig.deckFlashChance());
                float in = smooth((now - m.born) / (m.before != null ? TURN_OVER : GATHER));
                if (m.before != null && in >= 1) {
                    m.before.close();
                    m.before = null;
                    m.born = now - (long) GATHER; // it is all there: it doesn't gather in again
                }
                // (Two levels of detail of one bank lie in each other, so the old one goes only once the new one is there.)
                if (m.before != null) draw(m.before, x, y, z, a * smooth(2 - 2 * in), glow, churn(b), heave, swell, clear, direct, opacity, pass == 1);
                draw(m, x, y, z, m.before != null ? a * smooth(2 * in) : a * in, glow, churn(b), heave, swell, clear, direct, opacity, pass == 1);
            }
            DeckMesh.done();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (direct) {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        } else BreathSky.layLayer(mc, target, opacity, SkyStormConfig.landShows() * show, (float) SkyStormConfig.landLeft());
        if (EndOverhaulConfig.deckTimingLog()) timing(banks.size(), System.nanoTime() - start);
    }

    /** One bank's boxes at {@code a} of their opacity; {@code depth}: only their depth. */
    private static void draw(Baked m, float x, float y, float z, float a, float glow, float churn, float heave, float swell, float clear, boolean direct, float opacity, boolean depth) {
        if (!m.any || a < 0.01F) return;
        if (m.buffer != null) {
            if (!DeckMesh.drawingMany()) DeckMesh.many(heave, swell, clear, depth);
            DeckMesh.one(m.buffer, x, y, z, churn, glow, direct ? 1 : a);
            return;
        }
        if (m.boxes == null || depth) return;
        DeckMesh.done();
        RenderSystem.setShaderColor(glow, glow, glow, direct ? 1 : a);
        BreathSky.drawBank(m.boxes, x, y, z, churn, heave, swell, direct ? a * opacity : 1, clear);
    }

    private static int timed, bakes;
    private static long drawNanos, bakeNanos;

    /** Debug ({@code deckTimingLog}): what the banks cost, logged every 200 frames. */
    private static void timing(int banks, long nanos) {
        drawNanos += nanos;
        if (++timed < 200) return;
        int boxes = 0;
        for (Baked b : BAKED.values()) boxes += b.count;
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("Sky storm timing: {} banks in view, {} boxes in {} banks kept, {} ms a frame, {} banks made again averaging {} ms", banks, boxes, BAKED.size(),
                String.format(java.util.Locale.ROOT, "%.3f", drawNanos / 1e6 / timed), bakes, String.format(java.util.Locale.ROOT, "%.2f", bakes == 0 ? 0.0 : bakeNanos / 1e6 / bakes));
        timed = bakes = 0;
        drawNanos = bakeNanos = 0;
    }

    private static float churn(SkyBanks.Bank b) {
        return (float) (EndOverhaulConfig.deckChurn() * (0.15 + 0.85 * b.strength()));
    }

    /** With {@code may}, makes the bank's boxes if they are missing, at another level of detail or the eye has gone too far round them. True if it did. */
    private static boolean bake(SkyBanks.Bank b, double tall, Vec3 cam, int detail, boolean mesh, boolean may, long now) {
        Baked m = BAKED.get(b.shape());
        double x = b.x() - cam.x, y = b.y() - cam.y, z = b.z() - cam.z;
        // While it gathers in, or turns from one level of detail to another, it doesn't turn: the old boxes would show in full at once.
        boolean turns = m != null && m.detail != detail && m.before == null && now - m.born >= GATHER;
        if (m != null) {
            m.seen = now;
            boolean usable = (m.buffer != null) == mesh || !m.any;
            double moved = Mth.lengthSquared(x - m.x, y - m.y, z - m.z), far = move(m.x, m.y, m.z);
            if (usable && !turns && moved < far * far) return false;
            if (usable && !may) return false;
        } else if (!may) return false;
        long start = System.nanoTime();
        if (m == null || turns) {
            Baked old = m;
            m = new Baked();
            m.seen = now;
            m.before = old != null && old.any ? old : null;
            if (old != null && m.before == null) old.close();
            m.detail = detail;
            m.form = BOXES.bankForm(b, tall, detail);
            BAKED.put(b.shape(), m);
        }
        float[] boxes = BOXES.bankBoxes(b, m.form, tall, x, y, z);
        m.x = x;
        m.y = y;
        m.z = z;
        m.any = boxes.length > 0;
        if (mesh && m.any) {
            if (m.buffer == null) m.buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            m.boxes = null;
            m.any = DeckMesh.fill(m.buffer, boxes, BreathSky.F, boxes.length / BreathSky.F, EVERY_FACE, churn(b), BreathSky::faceColour);
        } else {
            if (m.buffer != null) m.buffer.close();
            m.buffer = null;
            m.boxes = boxes;
        }
        m.count = boxes.length / BreathSky.F;
        bakes++;
        bakeNanos += System.nanoTime() - start;
        return true;
    }

    /** How far the eye may move against a bank at (x, y, z) from it before its boxes are made again. */
    private static double move(double x, double y, double z) {
        return Math.max(MOVE, TURN * Math.sqrt(x * x + y * y + z * z));
    }

    private static float smooth(float v) {
        float t = Mth.clamp(v, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
