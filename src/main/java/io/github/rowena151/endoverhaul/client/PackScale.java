package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.opengl.GL11;

/**
 * Some shader packs draw the world small, into the lower left of the frame, and enlarge the picture themselves (Nostalgia
 * by default, Photon and Bliss by a setting). The world's depth stays small, so whatever {@link PackPass} draws after the pack
 * met the land somewhere else than the picture shows it: veils and clouds stood askew, cut off by land that was not there.
 * This stretches the depth over the frame first, as the picture was. The scale is one of the pack's own options, which only
 * Iris's inner classes tell; if they are not as we know them, the scale is taken for 1, as in most packs.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class PackScale {
    private PackScale() {}

    /** A pack option that holds the scale, and the switches that must be on for it to count. */
    private record Option(String scale, String... switches) {}

    private static final Option[] KNOWN = {
            new Option("ResolutionScale"), // Nostalgia
            new Option("TAAU_RENDER_SCALE", "TAA", "TAAU"), // Photon
            new Option("SCALE_FACTOR", "TAA", "TAA_UPSCALING")}; // Bliss

    @Nullable
    private static ShaderInstance shader;
    /** The small depth, copied: it can't be read while it is written. */
    @Nullable
    private static RenderTarget small;
    /** The pack {@link #scale} was read from: Iris makes a new one when a pack or its options change. */
    @Nullable
    private static java.lang.ref.WeakReference<Object> read = new java.lang.ref.WeakReference<>(null);
    private static float scale = 1;
    private static boolean broken;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        shader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("pack_scale"), DefaultVertexFormat.POSITION), s -> shader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The shader that fits a shader pack's depth to its picture did not load", ex);
        }
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> RenderSystem.recordRenderCall(() -> {
            if (small != null) small.destroyBuffers();
            small = null;
        }));
    }

    /** How big the pack in use draws the world, as a share of the frame (1: its full size). */
    private static float scale() {
        if (broken) return 1;
        try {
            Object pack = ((java.util.Optional<?>) iris("getCurrentPack")).orElse(null);
            if (pack == null) return 1;
            if (pack != read.get()) {
                read = new java.lang.ref.WeakReference<>(pack);
                scale = of(pack);
                if (scale != 1) EndOverhaul.LOGGER.info("This shader pack draws the world at {} of the frame's size", scale);
            }
            return scale;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            broken = true;
            EndOverhaul.LOGGER.warn("Iris does not tell this shader pack's options: effects may sit askew under packs that draw the world small", ex);
            return 1;
        }
    }

    private static final Map<String, java.lang.reflect.Method> METHODS = new java.util.HashMap<>();

    private static Object iris(String method) throws ReflectiveOperationException {
        java.lang.reflect.Method m = METHODS.get(method);
        if (m == null) METHODS.put(method, m = Class.forName("net.irisshaders.iris.Iris").getMethod(method));
        return m.invoke(null);
    }

    /** The name of the pack in use, as its file is called; empty if Iris does not tell. */
    static String packName() {
        if (nameless) return "";
        try {
            return String.valueOf(iris("getCurrentPackName"));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            nameless = true;
            EndOverhaul.LOGGER.warn("Iris does not tell this shader pack's name: creatures' lights may be too strong under BSL, Solas and Bliss", ex);
            return "";
        }
    }

    private static boolean nameless;

    private static java.lang.ref.WeakReference<Object> modeOf = new java.lang.ref.WeakReference<>(null);
    @Nullable
    private static String mode;
    private static boolean untold;

    /** Where the pack in use takes materials from ({@code RP_MODE} in Complementary and its kin, "1": its own); null if it has no such option or Iris does not tell. */
    @Nullable
    static String materials() {
        try {
            Object pack = ((java.util.Optional<?>) iris("getCurrentPack")).orElse(null);
            if (pack == null) return null;
            if (pack == modeOf.get()) return mode;
            modeOf = new java.lang.ref.WeakReference<>(pack);
            mode = null;
            Object options = call(pack, "getShaderPackOptions");
            return mode = ((Map<?, ?>) call(call(options, "getOptionSet"), "getStringOptions")).containsKey("RP_MODE")
                    ? (String) named(call(options, "getOptionValues"), "getStringValueOrDefault", "RP_MODE") : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            if (!untold) EndOverhaul.LOGGER.info("Can't read the shader pack's RP_MODE from Iris: a Duskcap's lamps only share there ({})", ex.toString());
            untold = true;
            return null;
        }
    }

    private static float of(Object pack) throws ReflectiveOperationException {
        Object options = call(pack, "getShaderPackOptions"), values = call(options, "getOptionValues"), all = call(options, "getOptionSet");
        Map<?, ?> numbers = (Map<?, ?>) call(all, "getStringOptions"), switches = (Map<?, ?>) call(all, "getBooleanOptions");
        next:
        for (Option o : KNOWN) {
            if (!numbers.containsKey(o.scale())) continue;
            for (String s : o.switches())
                if (switches.containsKey(s) && !(Boolean) named(values, "getBooleanValueOrDefault", s)) continue next;
            float f = Float.parseFloat((String) named(values, "getStringValueOrDefault", o.scale()));
            return f > 0.05F && f < 1 ? f : 1;
        }
        return 1;
    }

    private static Object call(Object on, String method) throws ReflectiveOperationException {
        return on.getClass().getMethod(method).invoke(on);
    }

    private static Object named(Object values, String method, String option) throws ReflectiveOperationException {
        return values.getClass().getMethod(method, String.class).invoke(values, option);
    }

    /** After a pack's last pass: fits the main target's depth to the picture, if the pack drew the world small. The main target is bound after. */
    static void fit() {
        ShaderInstance s = shader;
        float f = s == null ? 1 : scale();
        if (f == 1) return;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (small == null || small.isStencilEnabled() != main.isStencilEnabled()) {
            if (small != null) small.destroyBuffers();
            small = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) small.enableStencil(); // a blit of depth needs matching formats
        } else if (small.width != main.width || small.height != main.height) small.resize(main.width, main.height, Minecraft.ON_OSX);
        small.copyDepthFrom(main);
        main.bindWrite(true);
        s.setSampler("Small", small.getDepthTextureId());
        s.safeGetUniform("Scale").set(f);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> s);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(0, 0, 0);
        b.addVertex(1, 0, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(0, 1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.colorMask(true, true, true, true);
    }
}
