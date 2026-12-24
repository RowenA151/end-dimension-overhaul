package io.github.rowena151.endoverhaul.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The pictures of the enhancements ({@code scripts/enhancements.py}, {@code textures/enhancement/gear.png}) as small solid
 * shapes: each pixel stands off the gear by the depth written in its alpha, so what is flat in the bag has relief in the hand.
 */
final class EnhanceArt {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/enhancement/gear.png");
    /** What the shapes are drawn with: the colour is in their corners. */
    static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final ResourceLocation INDEX = EndOverhaul.id("enhancement/gear.json");
    static final List<String> KINDS = List.of("sword", "pickaxe", "axe", "shovel", "hoe", "bow", "bow_drawn", "bow_full", "crossbow", "crossbow_loaded", "mace", "trident", "trident_held",
            "slingshot", "slingshot_held", "shield", "helmet", "chestplate", "leggings", "boots", "elytra");
    /** Where the loose specks and the outlines begin on the sheet. */
    private static final int LOOSE = 336, OUTLINE = 672, CELL = 16;

    /** A part of worn armor: its shape, the bone it is on, where its foot is, how it is turned, and how it moves. */
    record Part(Shape shape, String bone, float x, float y, float z, float turnX, float turnY, float turnZ, boolean both, String motion) {}

    /** A drawing on an item: what is fixed to it and the specks that hang beside it. */
    record Drawing(Shape fixed, Shape loose) {}

    private record Fit(ResourceLocation icon, List<String> from) {}

    private record Lined(ResourceLocation icon, Enhancement e, int zone) {}

    private record Kind(int y, int height) {}

    private final Map<String, Kind> kinds = new HashMap<>();
    private final Map<Enhancement, Map<EquipmentSlot, List<Part>>> worn = new EnumMap<>(Enhancement.class);
    private final Map<Enhancement, int[]> shades = new EnumMap<>(Enhancement.class);
    private final Set<String> lit = new HashSet<>();
    private final int[][] pixels;
    /** Each kind's drawings: enhancement by zone. */
    private final Map<String, Drawing[][]> drawings = new HashMap<>();
    private final Map<Lined, Shape> lined = new HashMap<>();
    private final Map<Fit, String> fits = new HashMap<>();

    EnhanceArt(ResourceManager from) throws IOException {
        try (var in = from.open(TEXTURE); NativeImage im = NativeImage.read(in)) {
            pixels = new int[im.getHeight()][im.getWidth()];
            for (int y = 0; y < pixels.length; y++) for (int x = 0; x < pixels[y].length; x++) pixels[y][x] = im.getPixelRGBA(x, y);
        }
        JsonObject index;
        try (var in = from.openAsReader(INDEX)) {
            index = JsonParser.parseReader(in).getAsJsonObject();
        }
        JsonArray size = index.getAsJsonArray("size");
        if (pixels.length != size.get(1).getAsInt() || pixels[0].length != size.get(0).getAsInt()) throw new IOException(TEXTURE + " is not " + size + " pixels");
        index.getAsJsonObject("kinds").entrySet().forEach(k -> kinds.put(k.getKey(), new Kind(k.getValue().getAsJsonArray().get(0).getAsInt(), k.getValue().getAsJsonArray().get(1).getAsInt())));
        // everything is made here, where a broken resource pack can still be caught
        for (String kind : KINDS) {
            Kind k = kinds.get(kind);
            if (k == null) throw new IOException(INDEX + " has no " + kind);
            Drawing[][] all = new Drawing[Enhancement.values().length][3];
            for (int e = 0; e < all.length; e++) for (int zone = 0; zone < 3; zone++) {
                int x = (e * 3 + zone) * CELL;
                float sheen = k.height > CELL ? 1 / 6F : 1 / 64F; // as much of the glint as the item's own model shows
                all[e][zone] = new Drawing(new Shape(cut(x, k.y, CELL, k.height), 0, k.height, sheen), new Shape(cut(x + LOOSE, k.y, CELL, k.height), 0, k.height, sheen));
            }
            drawings.put(kind, all);
        }
        for (Enhancement e : Enhancement.values()) {
            String id = e.getSerializedName();
            JsonArray ramp = index.getAsJsonObject("shades").getAsJsonArray(id);
            shades.put(e, new int[] {hex(ramp, 0), hex(ramp, 1), hex(ramp, 2), hex(ramp, 3), hex(ramp, 4)});
            Map<String, Shape> parts = new HashMap<>();
            index.getAsJsonObject("parts").getAsJsonObject(id).entrySet().forEach(p -> {
                JsonArray a = p.getValue().getAsJsonArray();
                int w = a.get(2).getAsInt(), h = a.get(3).getAsInt();
                parts.put(p.getKey(), new Shape(cut(a.get(0).getAsInt(), a.get(1).getAsInt(), w, h), w / 2F, h, 0));
            });
            Map<EquipmentSlot, List<Part>> slots = new EnumMap<>(EquipmentSlot.class);
            index.getAsJsonObject("worn").getAsJsonObject(id).entrySet().forEach(s -> {
                List<Part> on = new ArrayList<>();
                s.getValue().getAsJsonArray().forEach(j -> {
                    JsonObject p = j.getAsJsonObject();
                    JsonArray at = p.getAsJsonArray("at"), turn = p.getAsJsonArray("turn");
                    on.add(new Part(Objects.requireNonNull(parts.get(p.get("part").getAsString()), p.toString()), p.get("bone").getAsString(), at.get(0).getAsFloat(), at.get(1).getAsFloat(), at.get(2).getAsFloat(),
                            turn.get(0).getAsFloat(), turn.get(1).getAsFloat(), turn.get(2).getAsFloat(), p.get("both").getAsBoolean(), p.get("motion").getAsString()));
                });
                slots.put(EquipmentSlot.byName(s.getKey()), on);
            });
            worn.put(e, slots);
            for (String on : new String[] {"_outer", "_inner", "_outer_trim", "_inner_trim", "_wings"}) if (from.getResource(sheet(id + on + "_lit")).isPresent()) lit.add(id + on);
        }
    }

    static ResourceLocation sheet(String name) {
        return EndOverhaul.id("textures/enhancement/" + name + ".png");
    }

    /** Whether something painted on {@code sheet} shines, and so is on a sheet of its own. */
    boolean shines(String sheet) {
        return lit.contains(sheet);
    }

    private static int hex(JsonArray ramp, int i) {
        int c = Integer.parseInt(ramp.get(i).getAsString(), 16);
        return 0xFF000000 | (c & 0xFF) << 16 | c & 0xFF00 | c >> 16 & 0xFF; // the order an image keeps them in
    }

    private int[][] cut(int x0, int y0, int w, int h) {
        int[][] out = new int[h][w];
        for (int y = 0; y < h; y++) System.arraycopy(pixels[y0 + y], x0, out[y], 0, w);
        return out;
    }

    List<Part> parts(Enhancement e, EquipmentSlot slot) {
        return worn.get(e).getOrDefault(slot, List.of());
    }

    /** {@code e} as drawn for {@code kind}, in the place of slot {@code zone}. Its corner is the lower left one of the item's picture. */
    Drawing drawing(String kind, Enhancement e, int zone) {
        return drawings.get(kind)[e.ordinal()][zone];
    }

    /** Whether the icon has something at this one of 16 by 16 places. */
    private static boolean solid(TextureAtlasSprite icon, int x, int y) {
        var c = icon.contents();
        return x >= 0 && y >= 0 && x < CELL && y < CELL && !c.isTransparent(0, Math.min(c.width() - 1, (x * 2 + 1) * c.width() / 32), Math.min(c.height() - 1, (y * 2 + 1) * c.height() / 32));
    }

    /** Whether the icon is a picture of a thing, not a full square: a solid model may name any block's texture, or none. */
    static boolean pictured(TextureAtlasSprite icon) {
        for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) if (!solid(icon, x, y)) return true;
        return false;
    }

    /** Which of {@code kinds} has the outline of {@code icon}, or null if it looks like none of them. */
    @Nullable
    String fit(TextureAtlasSprite icon, List<String> from, float least) {
        String found = fits.computeIfAbsent(new Fit(icon.contents().name(), from), key -> {
            String best = "";
            float most = least;
            for (String kind : from) {
                Kind k = kinds.get(kind);
                int both = 0, either = 0;
                for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) {
                    boolean a = pixels[k.y + y][OUTLINE + x] != 0, b = solid(icon, x, y);
                    if (a && b) both++;
                    if (a || b) either++;
                }
                if (either > 0 && both / (float) either > most) {
                    most = both / (float) either;
                    best = kind;
                }
            }
            return best;
        });
        return found.isEmpty() ? null : found;
    }

    /** For gear of a shape nothing was drawn for: its edge lined in the enhancement's colours, the far third for the first slot, then the middle, then the grip. */
    Shape lined(TextureAtlasSprite icon, Enhancement e, int zone) {
        return lined.computeIfAbsent(new Lined(icon.contents().name(), e, zone), key -> {
            int[][] out = new int[CELL][CELL]; // in vanilla's grain, whatever the resource pack's
            int[] ramp = shades.get(e);
            for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) {
                if (!solid(icon, x, y) || solid(icon, x - 1, y) && solid(icon, x + 1, y) && solid(icon, x, y - 1) && solid(icon, x, y + 1)) continue;
                int along = x + CELL - 1 - y;
                if ((along > 18 ? 0 : along > 11 ? 1 : 2) != zone) continue;
                int shade = 1 + Math.floorMod(x - y, 4);
                out[y][x] = ramp[shade] & 0xFFFFFF | 255 - shade << 24;
            }
            return new Shape(out, 0, CELL, 1 / 64F);
        });
    }

    /** Pixels made solid. The origin is {@code left}, {@code foot} pixels from the upper left corner; a unit is a sixteenth of a block; up is +y. */
    static final class Shape {
        /** For each face: four corners of x, y, which side of z and how much the pixel stands out; then red, green, blue, whether it shines, and the way it faces. */
        private final List<float[]> faces = new ArrayList<>();

        /** How much of the glint's texture a sixteenth of a block covers. */
        private final float sheen;

        Shape(int[][] p, float left, float foot, float sheen) {
            this.sheen = sheen / 16;
            for (int y = 0; y < p.length; y++) for (int x = 0; x < p[y].length; x++) {
                int c = p[y][x], a = c >>> 24;
                if (a == 0) continue;
                int code = 255 - a;
                float deep = (code & 15) / 8F, in = 0.03F;
                float x0 = x - left, x1 = x0 + 1, y1 = foot - y, y0 = y1 - 1;
                float l = depth(p, x - 1, y), r = depth(p, x + 1, y), u = depth(p, x, y - 1), d = depth(p, x, y + 1);
                float fx0 = l < 0 ? x0 - in : x0, fx1 = r < 0 ? x1 + in : x1, fy1 = u < 0 ? y1 + in : y1, fy0 = d < 0 ? y0 - in : y0;
                for (int s = 1; s >= -1; s -= 2) face(c, code, Direction.fromAxisAndDirection(Direction.Axis.Z, s > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE),
                        s > 0 ? fx0 : fx1, fy0, s, deep, s > 0 ? fx1 : fx0, fy0, s, deep, s > 0 ? fx1 : fx0, fy1, s, deep, s > 0 ? fx0 : fx1, fy1, s, deep);
                wall(c, code, Direction.WEST, fx0, fy0, fx0, fy1, deep, l);
                wall(c, code, Direction.EAST, fx1, fy1, fx1, fy0, deep, r);
                wall(c, code, Direction.UP, fx0, fy1, fx1, fy1, deep, u);
                wall(c, code, Direction.DOWN, fx1, fy0, fx0, fy0, deep, d);
            }
        }

        private static float depth(int[][] p, int x, int y) {
            if (y < 0 || y >= p.length || x < 0 || x >= p[y].length || p[y][x] >>> 24 == 0) return -1;
            return (255 - (p[y][x] >>> 24) & 15) / 8F;
        }

        /** The side of a pixel, as far as its neighbour doesn't hide it. */
        private void wall(int c, int code, Direction to, float xa, float ya, float xb, float yb, float deep, float beside) {
            if (beside >= deep) return;
            if (beside < 0) face(c, code, to, xa, ya, -1, deep, xa, ya, 1, deep, xb, yb, 1, deep, xb, yb, -1, deep);
            else {
                face(c, code, to, xa, ya, 1, beside, xa, ya, 1, deep, xb, yb, 1, deep, xb, yb, 1, beside);
                face(c, code, to, xa, ya, -1, deep, xa, ya, -1, beside, xb, yb, -1, beside, xb, yb, -1, deep);
            }
        }

        private void face(int c, int code, Direction to, float... corners) {
            float[] f = new float[23];
            System.arraycopy(corners, 0, f, 0, 16);
            f[16] = (c & 255) / 255F;
            f[17] = (c >> 8 & 255) / 255F;
            f[18] = (c >> 16 & 255) / 255F;
            f[19] = code >= 16 ? 1 : 0;
            f[20] = to.getStepX();
            f[21] = to.getStepY();
            f[22] = to.getStepZ();
            faces.add(f);
        }

        boolean isEmpty() {
            return faces.isEmpty();
        }

        /** Draws it round a thing that is {@code half} pixels thick to each side of z = 0; {@code front} leaves its back out. */
        void draw(PoseStack.Pose pose, VertexConsumer to, float half, boolean front, int light, int overlay) {
            int lit = LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light));
            for (float[] f : faces) {
                if (front && f[2] < 0 && f[6] < 0 && f[10] < 0 && f[14] < 0) continue;
                for (int i = 0; i < 16; i += 4)
                    to.addVertex(pose, f[i] / 16, f[i + 1] / 16, (front && f[i + 2] < 0 ? half : f[i + 2] * (half + f[i + 3])) / 16).setColor(f[16], f[17], f[18], 1).setUv(f[i] * sheen, -f[i + 1] * sheen)
                            .setOverlay(overlay).setLight(f[19] > 0 ? lit : light).setNormal(pose, f[20], f[21], f[22]);
            }
        }
    }
}
