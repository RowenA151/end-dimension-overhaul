package io.github.rowena151.endoverhaul.skylayer;
import io.github.rowena151.endoverhaul.lattice.*;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/**
 * Draws a sky build from its shapes in a few seconds, without the game: scripts/sky-preview.sh runs it. Colours and light are
 * rough and slabs, walls and vines are drawn as blocks; the tour ({@code scripts/tour.sh skyx-...}) shows the real thing.
 */
public final class SkyPreview {
    private static final String TEX = System.getProperty("tex"), OUT = System.getProperty("out");
    static final int N = 128, H = 200;
    static byte[] w = new byte[N * N * H]; static int ox, oy, oz;
    static Mat[] M = Mat.values();
    static int[][][] tex = new int[M.length][3][]; static boolean[] thin = new boolean[M.length], glow = new boolean[M.length];
    static int at(int x, int y, int z) { return x < 0 || y < 0 || z < 0 || x >= N || z >= N || y >= H ? 0 : w[(y * N + z) * N + x]; }
    static int[] img(String n) throws Exception {
        BufferedImage b = ImageIO.read(new File(TEX, n + ".png")); int[] o = new int[256];
        for (int i = 0; i < 256; i++) o[i] = b.getRGB((i & 15) * Math.min(b.getWidth(), 16) / 16, (i >> 4) * Math.min(b.getHeight(),16) / 16); return o;
    }
    static String base(Mat m) {
        String s = m.name();
        if (s.contains("CRACKED_VAULT") || s.contains("CITY_VAULT") || s.contains("SHIP_VAULT")) return "cracked_vault_front_on";
        if (s.contains("TRIAL_VAULT")) return "vault_front_on";
        if (s.startsWith("HEAD")) return "obsidian";
        if (s.startsWith("HUSK")) return "moth_cocoon_husk";
        if (s.contains("PANE")) return s.startsWith("PINK") ? "pink_stained_glass" : "magenta_stained_glass";
        if (s.contains("URN")) return "first_urn_front";
        return switch (s) {
            case "BONE", "BONE_X", "BONE_Z" -> "bone_block_side";
            case "BRICK_POST" -> "end_stone_bricks"; case "PURPUR_BEAM_X", "PURPUR_BEAM_Z" -> "purpur_pillar"; case "PURPUR" , "PURPUR_SLAB" -> "purpur_block";
            case "CRACKED_BRICKS" -> "cracked_end_stone_bricks"; case "END_COBBLE" -> "end_cobblestone"; case "CHISELED_BRICKS" -> "chiseled_end_stone_bricks";
            case "SLOUGH" -> "dragon_slough"; case "TATTERS" -> "slough_tatters"; case "TATTERS_TIP" -> "slough_tatters_tip";
            case "SCORCHED" -> "scorched_end_stone"; case "HOARD" -> "hoard_crystal"; case "VINE", "VINE_RIPE" -> "driftvine"; case "VINE_TIP" -> "driftvine_tip";
            case "WYRM_EGG" -> "wyrm_egg_not_cracked_north"; case "SCALE_PILE", "SCALE_HEAP" -> "scale_pile"; case "TRIAL_CORE", "OBSERVATORY_CORE" -> "trial_spawner_side_active";
            case "MAGENTA_GLASS" -> "magenta_stained_glass"; case "TEARS" -> "warped_wart_block"; case "STORMGLASS", "STORMGLASS_TIP" -> "stormglass"; case "CHORUS" -> "chorus_plant";
            case "SHULKER", "YOKED", "STILLED", "WICK", "MENDER" -> "magenta_concrete"; case "FIXED_STAR" -> "sea_lantern"; case "CRYSTAL_CLUSTER_DOWN" -> "shelf_crystal_cluster"; case "BREATHBLOOM" -> "warped_fungus"; case "SPORE_PUFF" -> "mushroom_stem";
            default -> s.toLowerCase();
        };
    }
    public static void main(String[] a) throws Exception {
        for (Mat m : M) {
            int[] t = null; try { t = img(base(m)); } catch (Exception e) { t = new int[256]; Arrays.fill(t, 0xffff00ff); System.err.println("tex " + m); }
            for (int f = 0; f < 3; f++) tex[m.ordinal()][f] = t;
            int[] end = m == Mat.BONE || m == Mat.BONE_X || m == Mat.BONE_Z ? img("bone_block_top") : m == Mat.PURPUR_PILLAR ? img("purpur_pillar_top") : m == Mat.VOID_SLATE ? img("void_slate_top") : null;
            if (end != null) tex[m.ordinal()][m == Mat.BONE_X ? 0 : m == Mat.BONE_Z ? 2 : 1] = end;
            String s = m.name(); glow[m.ordinal()] = s.contains("GLASS") || s.contains("CRYSTAL") || s.contains("ROD") || s.contains("CORE") || s.contains("STAR") && !s.contains("URN");
            thin[m.ordinal()] = m == Mat.VINE || m == Mat.VINE_TIP || m == Mat.VINE_RIPE || m == Mat.CHAIN || m == Mat.END_ROD || m == Mat.BRICK_POST || m == Mat.TATTERS || m == Mat.TATTERS_TIP || m == Mat.PURPUR_SLAB || m == Mat.SCALE_PILE;
        }
        String kind = a[0]; int idx = Integer.parseInt(a[1]), found = 0; SkyLayout.Params P = SkyLayout.Params.DEFAULT;
        double toward = 0; int bx = 0, by = 0, bz = 0; ClusterLattice l = null; boolean ok = false;
        search:
        for (long seed : new long[] {20261214L, 5, 42}) {
            l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            if (kind.startsWith("aerie")) { for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { var q = SkyLayout.roost(l, P, l.cluster(i, j)).aerie();
                if (q != null && kind.endsWith(q.form().name()) && found++ == idx) { bx = q.x(); by = q.base(); bz = q.z(); toward = q.toward(); ok = true; System.out.println(q); break search; } } }
            else if (kind.equals("obs")) { for (int i = -8; i <= 8; i++) for (int j = -8; j <= 8; j++) { var h = SkyLayout.halo(l, P, i, j); if (h == null) continue; var o = SkyObservatory.at(P.observatory(), h);
                if (o != null && found++ == idx) { bx = o.x(); by = o.y(); bz = o.z(); toward = o.spoke(); ok = true; System.out.println(o); break search; } } }
            else for (int i = -30; i <= 30; i++) for (int j = -30; j <= 30; j++) { var q = SkyRuins.ruin(l, P, i, j);
                if (q != null && kind.equals(q.kind().name()) && found++ == idx) { bx = q.x(); by = q.ground(); bz = q.z(); toward = q.toward(); ok = true; System.out.println(q); break search; } }
        }
        if (!ok) throw new RuntimeException("none");
        ox = bx - N / 2; oz = bz - N / 2; oy = by - 120;
        for (int cx = ox >> 4; cx <= (ox + N) >> 4; cx++) for (int cz = oz >> 4; cz <= (oz + N) >> 4; cz++) for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, cx << 4, cz << 4))
            s.fill(cx << 4, cz << 4, (x, y, z, m) -> { x -= ox; y -= oy; z -= oz; if (x >= 0 && z >= 0 && y >= 0 && x < N && z < N && y < H) w[(y * N + z) * N + x] = (byte) (m == null ? 0 : m.ordinal() + 1); });
        for (int k = 2; k < a.length; k++) {
            String[] q = a[k].split(":"); double[] v = new double[7]; for (int i = 1; i < 7; i++) v[i] = Double.parseDouble(q[i]);
            double b = toward + Math.toRadians(v[1]), c = toward + Math.toRadians(v[4]);
            double[] e = {N / 2 + 0.5 + Math.cos(b) * v[2], 120 + v[3], N / 2 + 0.5 + Math.sin(b) * v[2]}, t = {N / 2 + 0.5 + Math.cos(c) * v[5], 120 + v[6], N / 2 + 0.5 + Math.sin(c) * v[5]};
            shot(e, t, OUT + "/" + q[0] + ".png");
        }
    }
    static void shot(double[] e, double[] t, String out) throws Exception {
        int W = 800, Hh = 450; double fx = t[0] - e[0], fy = t[1] - e[1], fz = t[2] - e[2], l = Math.sqrt(fx * fx + fy * fy + fz * fz); fx /= l; fy /= l; fz /= l;
        double rl = Math.hypot(fx, fz), rx = -fz / rl, rz = fx / rl, ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy, tan = Math.tan(Math.toRadians(37));
        if (uy < 0) { ux = -ux; uy = -uy; uz = -uz; }
        final double FX = fx, FY = fy, FZ = fz, UX = ux, UY = uy, UZ = uz, RX = rx, RZ = rz; BufferedImage im = new BufferedImage(W, Hh, BufferedImage.TYPE_INT_RGB);
        IntStream.range(0, Hh).parallel().forEach(py -> { for (int px = 0; px < W; px++) {
            double sx = (px + 0.5 - W / 2.0) / (Hh / 2.0) * tan, sy = -(py + 0.5 - Hh / 2.0) / (Hh / 2.0) * tan;
            im.setRGB(px, py, ray(e, FX + RX * sx + UX * sy, FY + UY * sy, FZ + RZ * sx + UZ * sy)); } });
        ImageIO.write(im, "png", new File(out));
    }
    static double ao(int x, int y, int z) { int n = 0; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) { int m = at(x + i, y + j, z + k); if (m != 0 && !thin[m - 1]) n++; } return n; }
    static int ray(double[] e, double dx, double dy, double dz) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= l; dy /= l; dz /= l; double x = e[0], y = e[1], z = e[2]; double t = 0; int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1; double ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
        double tx = (dx > 0 ? ix + 1 - x : x - ix) * ax, ty = (dy > 0 ? iy + 1 - y : y - iy) * ay, tz = (dz > 0 ? iz + 1 - z : z - iz) * az; int face = 1;
        while (t < 200) { int m = at(ix, iy, iz);
            if (m != 0 && t > 0) { m--; double hx = x + dx * t, hy = y + dy * t, hz = z + dz * t; int u, v;
                if (face == 1) { u = (int) ((hx - Math.floor(hx)) * 16) & 15; v = (int) ((hz - Math.floor(hz)) * 16) & 15; } else { u = (int) (((face == 0 ? hz : hx) - Math.floor(face == 0 ? hz : hx)) * 16) & 15; v = 15 - (int) ((hy - Math.floor(hy)) * 16) & 15; }
                boolean hit = true; if (thin[m]) { Mat q = M[m]; if (q == Mat.PURPUR_SLAB || q == Mat.SCALE_PILE) hit = face == 1 ? dy < 0 || true : v >= 8; else hit = face != 1 ? u >= 5 && u <= 10 : u >= 5 && u <= 10 && v >= 5 && v <= 10; }
                int c = tex[m][face][v * 16 + u]; if (M[m] == Mat.END_ROD || M[m] == Mat.CHAIN) c = M[m] == Mat.END_ROD ? 0xffffffff : 0xff404860; else if ((c >>> 24) < 100) hit = false;
                if (hit) { double s = glow[m] ? 1.05 : (face == 1 ? dy < 0 ? 1 : 0.5 : face == 0 ? 0.72 : 0.85) * (0.55 + 0.45 * Math.min(1, (30 - ao(face == 0 ? ix - sx : ix, face == 1 ? iy - sy : iy, face == 2 ? iz - sz : iz)) / 21.0)); double f = Math.min(1, t / 190) * 0.5;
                    int r = (int) ((c >> 16 & 255) * s * (1 - f) + 30 * f), g = (int) ((c >> 8 & 255) * s * (1 - f) + 80 * f), b = (int) ((c & 255) * s * (1 - f) + 95 * f); return Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b); } }
            if (tx < ty && tx < tz) { t = tx; tx += ax; ix += sx; face = 0; } else if (ty < tz) { t = ty; ty += ay; iy += sy; face = 1; } else { t = tz; tz += az; iz += sz; face = 2; } }
        return dy < -0.1 ? 0x4a3a66 : 0x143844; }
}
