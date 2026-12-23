package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Draws our see-through sky effects later than their own stage when another mod draws the world: after an Iris shader pack,
 * or after Distant Horizons has laid its far land (below).
 *
 * <p><b>Shader packs.</b> Our see-through sky effects (the storm and breath deck, the void sea's shade, the dome's edge) drawn after an Iris
 * shader pack has finished the frame, instead of inside its pipeline. Inside it a real pack (Complementary, BSL, ...)
 * runs everything drawn with vanilla's programs through its own gbuffers programs: lit by a lightmap our geometry lacks
 * and fogged by the pack's fog, the deck a hundred blocks up came out the colour of the pack's sky, gone, and the void
 * sea's shade was lost under the pack's water and fog. NeoForge's {@code AFTER_LEVEL} stage comes after Iris's final
 * pass, onto the finished picture in the main target, whose depth texture is the one the pack drew the world with
 * (Iris's depthtex0 is the main target's own): there the effects are drawn again as their own stage, with that stage's
 * matrices and fog as captured during it, exactly as without a pack. A renderer skips its stage inside the pack
 * ({@link #deferred}) and is replayed here. Iris is only looked up by reflection ({@link DeckMesh#shaderPackInUse}).
 *
 * <p><b>Distant Horizons.</b> Its far land has a depth of its own, and it fades the loaded chunks' rim into that land right
 * after the translucent stage, over whatever was drawn there. So the effects wait for the next stage, and the far land's
 * depth is written into the game's first ({@link FarLand#merge}): the land then hides them, and they it, as near land does.
 */
public final class PackPass {
    private PackPass() {}

    /** The effects replayed after the pack, each a handler of the stage it normally draws in, in drawing order. */
    private static final List<Consumer<RenderLevelStageEvent>> REPLAYED = new ArrayList<>();
    private static final Matrix4f stageModelView = new Matrix4f(), stageProjection = new Matrix4f();
    private static float fogStart, fogEnd;
    /** The stage's fog colour, and the AFTER_LEVEL one kept across the replay (filled in place: no per-frame garbage). */
    private static final float[] fogColour = new float[4], oldColour = new float[4];
    private static FogShape fogShape = FogShape.SPHERE;
    /** The translucent stage ran this frame and its effects wait (its matrices are captured); the replay is on now; it is the one after a pack; that one ran last frame. */
    private static boolean captured, replaying, packReplay, ranLast;

    /** Adds {@code handler} (a {@code RenderLevelStageEvent} listener of its own) to the effects replayed after a pack. */
    static void replay(Consumer<RenderLevelStageEvent> handler) {
        REPLAYED.add(handler);
    }

    public static void register() {
        PackScale.register();
        // Highest priority: the capture comes before the effects' own handlers at the translucent stage, and the replay
        // before First-sight's grade and lines at AFTER_LEVEL (they draw over the effects, as without a pack).
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PackPass::stage);
    }

    /** Whether a replayed effect skips its stage now: a pack or Distant Horizons draws the world and this is not the replay. */
    static boolean deferred() {
        return !replaying && (on() || overFarLand());
    }

    /** Whether the effects are being drawn later than their own stage, onto the main target. */
    static boolean replaying() {
        return replaying;
    }

    /** Whether a shader pack draws the world and a replay follows it: what the pack would lose can wait for that. */
    static boolean packToCome() {
        return !replaying && on();
    }

    /** Whether they are being drawn after a shader pack, whose own sky and fog they must meet. */
    static boolean afterPack() {
        return replaying && packReplay;
    }

    /**
     * For a sheet that lies on the tears or the water: a pack shakes the picture by part of a pixel every frame (its
     * anti-aliasing), and its depth with it, so at a slant the sheet fell behind what it lies on in ragged patches. Draws it
     * that much nearer after a pack. Not for solid shapes: it drew thin lines through the storm clouds.
     */
    static void lay(boolean on) {
        if (!on) {
            RenderSystem.polygonOffset(0, 0);
            RenderSystem.disablePolygonOffset();
        } else if (afterPack()) {
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-3, -3);
        }
    }

    /**
     * Whether the last level under a shader pack was finished by the replay: the main target then held the pack's frame
     * and the world's depth at {@code AFTER_LEVEL}, so what draws there works as without a pack (First-sight's grade).
     */
    static boolean ranLast() {
        return ranLast && on();
    }

    private static boolean on() {
        return EndOverhaulConfig.packPostEffects() && DeckMesh.shaderPackInUse();
    }

    /** The captured frame's own fog, before {@link CloseFog#met} fits it to what shows. */
    static FogReach ours() {
        return FogReach.of(fogStart, fogEnd, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
    }

    /** Distant Horizons drew far land this frame, and no pack stands between it and the frame. */
    private static boolean overFarLand() {
        return FarLand.wanted() && !DeckMesh.shaderPackInUse();
    }

    private static void stage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            captured = on() || overFarLand();
            if (!captured) return;
            stageModelView.set(RenderSystem.getModelViewMatrix());
            stageProjection.set(RenderSystem.getProjectionMatrix());
            fogStart = RenderSystem.getShaderFogStart();
            fogEnd = RenderSystem.getShaderFogEnd();
            System.arraycopy(RenderSystem.getShaderFogColor(), 0, fogColour, 0, 4);
            fogShape = RenderSystem.getShaderFogShape();
            return;
        }
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) {
            if (!captured || !overFarLand() || Minecraft.getInstance().level == null) return;
            captured = false;
            packReplay = false;
            run(e);
            return;
        }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        ranLast = captured && on() && Minecraft.getInstance().level != null;
        captured = false;
        if (!ranLast) return;
        packReplay = true;
        run(e);
    }

    /** Draws the waiting effects onto the main target, as their own stage would have. */
    private static void run(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (packReplay) PackScale.fit();
        FarLand.merge(stageProjection, stageModelView);
        mc.getMainRenderTarget().bindWrite(true);
        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.set(stageModelView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(stageProjection, VertexSorting.DISTANCE_TO_ORIGIN); // it copies the matrix
        float oldStart = RenderSystem.getShaderFogStart(), oldEnd = RenderSystem.getShaderFogEnd();
        System.arraycopy(RenderSystem.getShaderFogColor(), 0, oldColour, 0, 4);
        FogShape oldShape = RenderSystem.getShaderFogShape();
        float[] planes = packReplay ? CloseFog.met(fogStart, fogEnd) : new float[] {fogStart, fogEnd};
        RenderSystem.setShaderFogStart(planes[0]);
        RenderSystem.setShaderFogEnd(planes[1]);
        RenderSystem.setShaderFogColor(fogColour[0], fogColour[1], fogColour[2], fogColour[3]);
        RenderSystem.setShaderFogShape(fogShape);
        RenderLevelStageEvent translucent = new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS, e.getLevelRenderer(), null,
                e.getModelViewMatrix(), e.getProjectionMatrix(), e.getRenderTick(), e.getPartialTick(), e.getCamera(), e.getFrustum());
        // The pack's final pass may leave its own depth function; the effects expect vanilla's (BreathSky and DomeEdge
        // do not set one), and vanilla's is what the hand and GUI expect after this stage too.
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        replaying = true;
        try {
            for (Consumer<RenderLevelStageEvent> r : REPLAYED) r.accept(translucent);
        } finally {
            replaying = false;
            RenderSystem.setShaderFogStart(oldStart);
            RenderSystem.setShaderFogEnd(oldEnd);
            RenderSystem.setShaderFogColor(oldColour[0], oldColour[1], oldColour[2], oldColour[3]);
            RenderSystem.setShaderFogShape(oldShape);
            RenderSystem.restoreProjectionMatrix();
            mv.popMatrix();
            RenderSystem.applyModelViewMatrix();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }
}
