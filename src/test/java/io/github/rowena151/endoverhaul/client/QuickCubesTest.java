package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.renderer.GeoRenderer;

class QuickCubesTest {
    /** Every face of every model comes out as GeckoLib itself draws it. */
    @Test
    void drawsWhatGeckoLibDraws() throws IOException {
        if (!RenderSystem.isOnRenderThread()) RenderSystem.initRenderThread(); // GeckoLib asks it which way the camera looks
        List<Path> models;
        try (var files = Files.walk(root().resolve("src/main/resources/assets/endoverhaul/geo"))) {
            models = files.filter(p -> p.toString().endsWith(".geo.json")).toList();
        }
        assertTrue(models.size() > 20);
        GeoRenderer<?> theirs = (GeoRenderer<?>) Proxy.newProxyInstance(GeoRenderer.class.getClassLoader(), new Class<?>[] {GeoRenderer.class},
                InvocationHandler::invokeDefault); // a renderer with nothing but its default methods
        for (Path file : models) {
            Model raw = KeyFramesAdapter.GEO_GSON.fromJson(Files.readString(file), Model.class);
            var model = BakedModelFactory.DEFAULT_FACTORY.constructGeoModel(GeometryTree.fromModel(raw));
            for (GeoBone bone : model.topLevelBones()) compare(file + " ", bone, theirs);
        }
    }

    private static void compare(String where, GeoBone bone, GeoRenderer<?> theirs) {
        PoseStack pose = new PoseStack();
        pose.translate(3.0F, -2.0F, -9.0F);
        pose.mulPose(Axis.YP.rotationDegrees(37.0F));
        pose.mulPose(Axis.XP.rotationDegrees(-21.0F));
        pose.scale(1.4F, 0.7F, 1.1F);
        Sink a = new Sink(), b = new Sink();
        theirs.renderCubesOfBone(pose, bone, a, 0xF000F0, 0xA0000, 0xFF80C0E0);
        QuickCubes.Baked.of(bone).draw(pose.last(), b, 0xF000F0, 0xA0000, 0xFF80C0E0, null);
        assertEquals(a.rows.size(), b.rows.size(), where + bone.getName());
        for (int i = 0; i < a.rows.size(); i++) assertArrayEquals(a.rows.get(i), b.rows.get(i), 1.0E-4F, where + bone.getName() + " corner " + i);
        for (GeoBone child : bone.getChildBones()) compare(where, child, theirs);
    }

    /** Only a side with a lit texel of its own counts, not one lit just past its edge. */
    @Test
    void readsTheTexture() {
        int[] rgb = new int[16 * 8];
        Arrays.fill(rgb, 0xFF000000);
        rgb[3 * 16 + 4] = 0xFF000001;
        var t = new QuickCubes.Texels(16, 8, rgb, 0xFFFFFF);
        assertTrue(t.lit(side(2, 2, 5, 4), 0));
        assertFalse(t.lit(side(2, 2, 4, 4), 0));
        assertFalse(t.lit(side(2, 4, 5, 6), 0));
        assertTrue(t.lit(side(2, 2, 2, 4), 0), "no width: it can't be judged, so it is drawn");
        assertTrue(new QuickCubes.Texels(0, 0, null, -1).lit(side(0, 0, 1, 1), 0));
    }

    /** A mask's black texels hide what is behind them, so their sides are drawn; one see-through texel and it is sorted. */
    @Test
    void readsAMask() {
        int[] rgb = new int[16 * 8];
        rgb[3 * 16 + 4] = 0xFF000000;
        var t = new QuickCubes.Texels(16, 8, rgb, -1);
        assertTrue(t.lit(side(2, 2, 5, 4), 0));
        assertFalse(t.lit(side(2, 2, 4, 4), 0));
        assertTrue(t.solid());
        rgb[0] = 0x80FFFFFF;
        assertFalse(t.solid());
    }

    /** A side on these texels of a 16 by 8 texture. */
    private static float[] side(float u0, float v0, float u1, float v1) {
        float a = u0 / 16, b = v0 / 8, c = u1 / 16, d = v1 / 8;
        return new float[] {0, 0, 0, c, b, 0, 0, 0, a, b, 0, 0, 0, a, d, 0, 0, 0, c, d};
    }

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        if (p == null) throw new IllegalStateException("no build.gradle above " + Path.of("").toAbsolutePath());
        return p;
    }

    private static final class Sink implements VertexConsumer {
        final List<float[]> rows = new ArrayList<>();

        @Override
        public void addVertex(float x, float y, float z, int colour, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            rows.add(new float[] {x, y, z, u, v, nx, ny, nz, colour >>> 16, colour & 0xFFFF, overlay, light});
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }
    }
}
