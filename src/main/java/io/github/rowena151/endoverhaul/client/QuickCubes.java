package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Draws a model's cubes as GeckoLib does, corner for corner, in about half the time (the Eyrie Sovereign has 733 cubes,
 * drawn again for every strength of its glow): a cube's own turn never changes, so it is worked out once per model and
 * not again every frame, and a bone's sides lie in one array. A {@link GlowLayer} or {@link MaskGlowLayer} pass
 * also leaves out the sides its texture has nothing on. (It reads our texture: a variant that ETF puts in its place must be empty on the same sides.)
 *
 * <p>Leaving out the sides that face away from the camera was tried too: it saved no time, as finding them costs as much.
 *
 * <p>Every creature's renderer implements this. Render thread only; {@link #forget} runs when resources load again.
 */
public interface QuickCubes<T extends GeoAnimatable> extends GeoRenderer<T> {
    @Override
    default void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, int colour) {
        if (bone.isHidden() || bone.getCubes().isEmpty()) return;
        Baked b = Baked.of(bone);
        if (DragonShade.taking()) b.shade(pose.last().pose());
        b.draw(pose.last(), buffer, light, overlay, colour, Baked.glow);
    }

    /** Drops what was worked out for the models and glow textures of before. */
    static void forget() {
        Baked.BONES.clear();
        Texels.READ.clear();
    }

    /** From here until {@link #everySide}, only the sides that {@code texture} has any light on are drawn. */
    static void onlyLit(ResourceLocation texture) {
        Baked.glow = Texels.READ.computeIfAbsent(texture, t -> Texels.read(t, 0xFFFFFF));
    }

    /** From here until {@link #everySide}, only the sides that a GeckoLib glow mask has something on are drawn. */
    static void onlyMasked(ResourceLocation mask) {
        Baked.glow = Texels.READ.computeIfAbsent(mask, Texels::readMask);
    }

    /** Whether no texel of a GeckoLib glow mask is see-through: each is drawn whole or not at all. */
    static boolean solidMask(ResourceLocation mask) {
        return Texels.READ.computeIfAbsent(mask, Texels::readMask).solid();
    }

    static void everySide() {
        Baked.glow = null;
    }

    /** The sides of one bone's cubes, in the bone's own space. */
    final class Baked {
        private static final Map<GeoBone, Baked> BONES = new IdentityHashMap<>();
        @Nullable private static Texels glow;
        /** Floats a side takes: its normal, whether its cube is flat there (1: the normal is turned to the camera), and x y z u v of each corner. */
        private static final int FLAT = 3, CORNERS = 4, CORNER = 5, SIDE = CORNERS + 4 * CORNER;
        private final float[] sides;
        /** By glow texture: only the sides with any light on them. */
        private final Map<Texels, float[]> lit = new IdentityHashMap<>();
        private final Vector3f at = new Vector3f(), normal = new Vector3f();

        private Baked(GeoBone bone) {
            float[] all = new float[bone.getCubes().size() * 6 * SIDE];
            int s = 0;
            for (GeoCube cube : bone.getCubes()) {
                PoseStack own = new PoseStack();
                RenderUtil.translateToPivotPoint(own, cube);
                RenderUtil.rotateMatrixAroundCube(own, cube);
                RenderUtil.translateAwayFromPivotPoint(own, cube);
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) continue;
                    put(all, s, own.last().normal().transform(quad.normal(), at));
                    all[s + FLAT] = cube.size().get(quad.direction().getAxis()) == 0 ? 1 : 0;
                    for (int i = 0; i < 4; i++) {
                        int c = s + CORNERS + i * CORNER;
                        put(all, c, own.last().pose().transformPosition(quad.vertices()[i].position(), at));
                        all[c + 3] = quad.vertices()[i].texU();
                        all[c + 4] = quad.vertices()[i].texV();
                    }
                    s += SIDE;
                }
            }
            sides = Arrays.copyOf(all, s);
        }

        private static void put(float[] to, int i, Vector3f v) {
            to[i] = v.x;
            to[i + 1] = v.y;
            to[i + 2] = v.z;
        }

        static Baked of(GeoBone bone) {
            Baked b = BONES.get(bone);
            if (b == null) BONES.put(bone, b = new Baked(bone));
            return b;
        }

        /** Hands its sides to {@link DragonShade}. */
        private void shade(Matrix4f place) {
            float[] x = new float[4], z = new float[4];
            for (int s = 0; s < sides.length; s += SIDE) {
                for (int i = 0; i < 4; i++) {
                    int c = s + CORNERS + i * CORNER;
                    place.transformPosition(sides[c], sides[c + 1], sides[c + 2], at);
                    x[i] = DragonShade.x(at.x, at.y);
                    z[i] = DragonShade.z(at.z, at.y);
                }
                // a box turned to the light with one half of its sides is turned away with the other: they lie on the same place
                if ((x[2] - x[0]) * (z[3] - z[1]) - (z[2] - z[0]) * (x[3] - x[1]) < 0) continue;
                DragonShade.side(x[0], z[0], x[1], z[1], x[2], z[2], x[3], z[3]);
            }
        }

        private float[] lit(Texels by) {
            float[] some = lit.get(by);
            if (some == null) {
                some = new float[sides.length];
                int n = 0;
                for (int s = 0; s < sides.length; s += SIDE) {
                    if (!by.lit(sides, s + CORNERS)) continue;
                    System.arraycopy(sides, s, some, n, SIDE);
                    n += SIDE;
                }
                lit.put(by, some = Arrays.copyOf(some, n));
            }
            return some;
        }

        /** {@code glow}: draw only the sides it has light on (null: all). */
        void draw(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour, @Nullable Texels glow) {
            float[] f = glow == null ? sides : lit(glow);
            if (f.length == 0) return;
            long to = BulkVertices.room(buffer, f.length / SIDE * 4);
            if (to != 0) write(pose, to, light, overlay, colour, f);
            else hand(pose, buffer, light, overlay, colour, f);
        }

        /** Corner by corner through the buffer's own method: for a buffer {@link BulkVertices} can't write into. */
        void hand(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour, float[] f) {
            Matrix4f place = pose.pose();
            float xx = place.m00(), xy = place.m01(), xz = place.m02(), yx = place.m10(), yy = place.m11(), yz = place.m12(),
                    zx = place.m20(), zy = place.m21(), zz = place.m22(), x0 = place.m30(), y0 = place.m31(), z0 = place.m32();
            for (int s = 0; s < f.length; s += SIDE) {
                turnNormal(pose, f, s);
                float nx = normal.x, ny = normal.y, nz = normal.z;
                for (int c = s + CORNERS; c < s + SIDE; c += CORNER) {
                    float x = f[c], y = f[c + 1], z = f[c + 2];
                    buffer.addVertex(xx * x + yx * y + zx * z + x0, xy * x + yy * y + zy * z + y0, xz * x + yz * y + zz * z + z0, colour, f[c + 3], f[c + 4],
                            overlay, light, nx, ny, nz);
                }
            }
        }

        /** The same corners straight into the buffer's memory, each side's colour, light and normal packed only once. */
        void write(PoseStack.Pose pose, long to, int light, int overlay, int colour, float[] f) {
            int abgr = FastColor.ABGR32.fromArgb32(colour);
            Matrix4f place = pose.pose();
            float xx = place.m00(), xy = place.m01(), xz = place.m02(), yx = place.m10(), yy = place.m11(), yz = place.m12(),
                    zx = place.m20(), zy = place.m21(), zz = place.m22(), x0 = place.m30(), y0 = place.m31(), z0 = place.m32();
            for (int s = 0; s < f.length; s += SIDE) {
                turnNormal(pose, f, s);
                int n = BulkVertices.normal(normal.x, normal.y, normal.z);
                for (int c = s + CORNERS; c < s + SIDE; c += CORNER, to += BulkVertices.SIZE) {
                    float x = f[c], y = f[c + 1], z = f[c + 2];
                    BulkVertices.put(to, xx * x + yx * y + zx * z + x0, xy * x + yy * y + zy * z + y0, xz * x + yz * y + zz * z + z0, abgr, f[c + 3], f[c + 4],
                            overlay, light, n);
                }
            }
        }

        float[] sides() {
            return sides;
        }

        /** Leaves in {@link #normal} which way the side at {@code s} looks. */
        private void turnNormal(PoseStack.Pose pose, float[] f, int s) {
            pose.normal().transform(f[s], f[s + 1], f[s + 2], normal);
            int c = s + CORNERS;
            if (f[s + FLAT] != 0 && !facesCamera(normal, pose.pose().transformPosition(f[c], f[c + 1], f[c + 2], at))) normal.negate();
        }
    }

    /** Whether a side at {@code at} shows its front: GeckoLib's own rule, which it has as a method only from 4.9.4 on. */
    private static boolean facesCamera(Vector3f normal, Vector3f at) {
        return RenderSystem.getVertexSorting() == VertexSorting.ORTHOGRAPHIC_Z ? normal.z() >= 0 : normal.dot(at) <= 0;
    }

    /** A glow texture's texels, and which of their bits count as light. {@code rgb} null: it could not be read, so any side may be lit. */
    record Texels(int width, int height, @Nullable int[] rgb, int counts) {
        private static final Map<ResourceLocation, Texels> READ = new HashMap<>();

        /** In a mask any texel that is not all zero counts, a black one too: it hides what is behind it. */
        private static Texels readMask(ResourceLocation mask) {
            ResourceLocation base = mask.withPath(p -> p.replace("_glowmask.png", ".png")); // GeckoLib animates the mask as it does the base
            if (Minecraft.getInstance().getResourceManager().getResource(base.withSuffix(".mcmeta")).isPresent()) return new Texels(0, 0, null, -1);
            return read(mask, -1);
        }

        private static Texels read(ResourceLocation texture, int counts) {
            var resource = Minecraft.getInstance().getResourceManager().getResource(texture);
            // an animated one shows a part of its file at a time: its texels are not where a side's corners say
            if (resource.isEmpty() || Minecraft.getInstance().getResourceManager().getResource(texture.withSuffix(".mcmeta")).isPresent()) return new Texels(0, 0, null, counts);
            try (var in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                return new Texels(image.getWidth(), image.getHeight(), image.getPixelsRGBA(), counts);
            } catch (IOException e) {
                return new Texels(0, 0, null, counts);
            }
        }

        boolean solid() {
            if (rgb == null) return false;
            for (int texel : rgb) if (texel != 0 && texel >>> 24 != 0xFF) return false;
            return true;
        }

        /** Whether the part of the texture between a side's corners ({@code x y z u v} each, from {@code from}) has any light on it. */
        boolean lit(float[] side, int from) {
            if (rgb == null) return true;
            float u0 = side[from + 3], u1 = u0, v0 = side[from + 4], v1 = v0;
            for (int c = from + Baked.CORNER; c < from + 4 * Baked.CORNER; c += Baked.CORNER) {
                u0 = Math.min(u0, side[c + 3]);
                u1 = Math.max(u1, side[c + 3]);
                v0 = Math.min(v0, side[c + 4]);
                v1 = Math.max(v1, side[c + 4]);
            }
            if (u0 < 0 || v0 < 0 || u1 > 1 || v1 > 1) return true; // it repeats: rare enough to just draw
            // a hair inside its edges, so that rounding does not bring in the next side's texels
            int x0 = Mth.floor(u0 * width + 0.01F), y0 = Mth.floor(v0 * height + 0.01F),
                    x1 = Math.min(width, Mth.ceil(u1 * width - 0.01F)), y1 = Math.min(height, Mth.ceil(v1 * height - 0.01F));
            if (x1 <= x0 || y1 <= y0) return true; // a side stretched from the edge of one texel
            for (int y = y0; y < y1; y++)
                for (int x = x0; x < x1; x++) if ((rgb[y * width + x] & counts) != 0) return true;
            return false;
        }
    }
}
