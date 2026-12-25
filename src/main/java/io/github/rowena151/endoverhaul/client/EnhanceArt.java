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
import java.util.Arrays;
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
 * shapes: what lies on the gear stands off it by the depth written in its alpha, a hair for most, and what is beside it is thinner
 * than the gear itself (Rowen, 2026-12-25, on thick ones: "significantly too thick").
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

    /** Half the thickness of what is beside the gear, in pixels: half of a flat item's own. */
    private static final float THIN = 0.25F;

    /** How many pixels wide a band is at most: across a whole big head it would be a stripe. */
    private static final int WIDEST = 5;

    private record Banded(ResourceLocation icon, Enhancement e, int zone) {}

    private record Laid(ResourceLocation icon, String kind, Enhancement e, int zone) {}

    private record Kind(int y, int height) {}

    private final Map<String, Kind> kinds = new HashMap<>();
    private final Map<Enhancement, Map<EquipmentSlot, List<Part>>> worn = new EnumMap<>(Enhancement.class);
    private final Map<Enhancement, int[]> shades = new EnumMap<>(Enhancement.class);
    private final Set<String> lit = new HashSet<>();
    private final int[][] pixels;
    /** Each kind's drawings: enhancement by zone. */
    private final Map<String, Drawing[][]> drawings = new HashMap<>();
    private final Map<Banded, Shape> banded = new HashMap<>();
    private final Map<Laid, Drawing> laid = new HashMap<>();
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

    /** The same on an item whose own outline may differ a little: what would lie in the empty air beside it is left out. */
    Drawing drawing(TextureAtlasSprite icon, String kind, Enhancement e, int zone) {
        return laid.computeIfAbsent(new Laid(icon.contents().name(), kind, e, zone), key -> {
            int[][] p = cut((e.ordinal() * 3 + zone) * CELL, kinds.get(kind).y, CELL, CELL);
            int[][] all = p.clone();
            p = new int[CELL][CELL];
            for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) if (!beside(all[y][x]) && solid(icon, x, y)) p[y][x] = all[y][x];
            // a claw stays where it still touches the item, and a second link where the first does
            for (int link = 0; link < 2; link++) {
                int[][] before = Arrays.stream(p).map(int[]::clone).toArray(int[][]::new);
                for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) if (all[y][x] >>> 24 != 0 && beside(all[y][x]) && holds(icon, before, x, y)) p[y][x] = all[y][x];
            }
            boolean changed = !Arrays.deepEquals(all, p);
            Drawing drawn = drawing(kind, e, zone);
            return changed ? new Drawing(new Shape(p, 0, CELL, 1 / 64F), drawn.loose()) : drawn;
        });
    }

    /** Whether the item, or something already beside it, is next to this place, corners too. */
    private static boolean holds(TextureAtlasSprite icon, int[][] kept, int x, int y) {
        for (int v = Math.max(0, y - 1); v <= Math.min(CELL - 1, y + 1); v++) for (int u = Math.max(0, x - 1); u <= Math.min(CELL - 1, x + 1); u++) {
            if (solid(icon, u, v) || kept[v][u] >>> 24 != 0) return true;
        }
        return false;
    }

    /** Whether a pixel is one outside the gear. */
    private static boolean beside(int c) {
        return (255 - (c >>> 24) & 32) != 0;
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

    /**
     * For gear of a shape nothing was drawn for: thin bands across it, two at the far end for the first slot, one in the middle and
     * one at the grip, brightest where they cross its middle.
     */
    Shape banded(TextureAtlasSprite icon, Enhancement e, int zone) {
        return banded.computeIfAbsent(new Banded(icon.contents().name(), e, zone), key -> {
            int[][] out = new int[CELL][CELL]; // in vanilla's grain, whatever the resource pack's
            int least = 30, most = 0;
            for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) if (solid(icon, x, y)) {
                least = Math.min(least, x + CELL - 1 - y);
                most = Math.max(most, x + CELL - 1 - y);
            }
            int[] ramp = shades.get(e);
            for (float at : zone == 0 ? new float[] {0.82F, 0.7F} : new float[] {zone == 1 ? 0.45F : 0.15F}) {
                int along = Math.round(least + (most - least) * at);
                List<int[]> band = across(icon, along);
                for (int i = 1; band.isEmpty() && i < 4; i++) { // a thin staff lies on every second one only
                    band = across(icon, along - i);
                    if (band.isEmpty()) band = across(icon, along + i);
                }
                for (int i = Math.max(0, (band.size() - WIDEST) / 2); i < Math.min(band.size(), (band.size() + WIDEST) / 2); i++) out[band.get(i)[1]][band.get(i)[0]] = ramp[Math.max(1, 4 - Math.abs(2 * i + 1 - band.size()) / 2)] & 0xFFFFFF | 254 << 24;
            }
            return new Shape(out, 0, CELL, 1 / 64F);
        });
    }

    /** The icon's own pixels on one line across it, {@code along} from the lower left corner. */
    private static List<int[]> across(TextureAtlasSprite icon, int along) {
        List<int[]> out = new ArrayList<>();
        for (int x = 0; x < CELL; x++) if (solid(icon, x, x + CELL - 1 - along)) out.add(new int[] {x, x + CELL - 1 - along});
        return out;
    }

    /** Pixels made solid. The origin is {@code left}, {@code foot} pixels from the upper left corner; a unit is a sixteenth of a block; up is +y. */
    static final class Shape {
        /** For each face: four corners of x, y, which side of z and how much the pixel stands out; then red, green, blue, whether it shines, the way it faces, and whether it is beside the gear. */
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
                float l = depth(p, x - 1, y, c), r = depth(p, x + 1, y, c), u = depth(p, x, y - 1, c), d = depth(p, x, y + 1, c);
                float fx0 = l < 0 ? x0 - in : x0, fx1 = r < 0 ? x1 + in : x1, fy1 = u < 0 ? y1 + in : y1, fy0 = d < 0 ? y0 - in : y0;
                for (int s = 1; s >= -1; s -= 2) face(c, code, Direction.fromAxisAndDirection(Direction.Axis.Z, s > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE),
                        s > 0 ? fx0 : fx1, fy0, s, deep, s > 0 ? fx1 : fx0, fy0, s, deep, s > 0 ? fx1 : fx0, fy1, s, deep, s > 0 ? fx0 : fx1, fy1, s, deep);
                wall(c, code, Direction.WEST, fx0, fy0, fx0, fy1, deep, l);
                wall(c, code, Direction.EAST, fx1, fy1, fx1, fy0, deep, r);
                wall(c, code, Direction.UP, fx0, fy1, fx1, fy1, deep, u);
                wall(c, code, Direction.DOWN, fx1, fy0, fx0, fy0, deep, d);
            }
        }

        /** How far the pixel at x, y stands out; -1 where there is none next to {@code c} that is as thick at its foot. */
        private static float depth(int[][] p, int x, int y, int c) {
            if (y < 0 || y >= p.length || x < 0 || x >= p[y].length || p[y][x] >>> 24 == 0 || beside(p[y][x]) != beside(c)) return -1;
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
            float[] f = new float[24];
            System.arraycopy(corners, 0, f, 0, 16);
            f[16] = (c & 255) / 255F;
            f[17] = (c >> 8 & 255) / 255F;
            f[18] = (c >> 16 & 255) / 255F;
            f[19] = code & 16;
            f[20] = to.getStepX();
            f[21] = to.getStepY();
            f[22] = to.getStepZ();
            f[23] = code & 32;
            faces.add(f);
        }

        boolean isEmpty() {
            return faces.isEmpty();
        }

        /** Draws it round a thing that is {@code half} pixels thick to each side of z = 0; {@code front} leaves its back out. */
        void draw(PoseStack.Pose pose, VertexConsumer to, float half, boolean front, int light, int overlay) {
            int lit = LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light));
            for (float[] f : faces) {
                boolean beside = f[23] > 0, cut = front && !beside; // what is beside the gear is seen from behind too
                if (cut && f[2] < 0 && f[6] < 0 && f[10] < 0 && f[14] < 0) continue;
                float foot = beside ? Math.min(THIN, half) : half;
                for (int i = 0; i < 16; i += 4)
                    to.addVertex(pose, f[i] / 16, f[i + 1] / 16, (cut && f[i + 2] < 0 ? half : f[i + 2] * (foot + f[i + 3])) / 16).setColor(f[16], f[17], f[18], 1).setUv(f[i] * sheen, -f[i + 1] * sheen)
                            .setOverlay(overlay).setLight(f[19] > 0 ? lit : light).setNormal(pose, f[20], f[21], f[22]);
            }
        }
    }
}
