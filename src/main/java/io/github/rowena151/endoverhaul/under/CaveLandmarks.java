package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What stands over a cave biome's way in so it is seen from across the island (Rowen, Dec 22: "cave biomes are still to
 * rare": there were many by then, but a hole in the ground shows from 30 blocks). Each kind has its own, grown from the
 * stone under it: a hooked horn of slate that weeps over a Weeping Grotto, giant amethyst over a Crystal Hollow, a root
 * arch over a Lantern Hollow, a ring of slate fangs round a Deep Breach. A Heart Hollow has its cage of Heartvein
 * ({@link HeartHollowFeature}). Every one stands {@code landmarkHeightMin..Max} tall and leaves the shaft itself clear.
 *
 * <p>Planned whole from the site's seed; each chunk writes only its own columns. Thread safe.
 */
final class CaveLandmarks {
    private CaveLandmarks() {}

    private static final long SALT = 0x4C414E444D41524BL;

    /** How far round a foot the ground is looked at, and the most it may fall away there, blocks. */
    private static final int BRINK = 5, DROP = 6;

    /** How much higher other ground must lie for the giant crystals to stand there instead, blocks. */
    private static final int HIGHER = 4;

    /** How far a foot is rooted under the planned ground, blocks. */
    static final int ROOT = 9;

    /** Farthest a landmark stands or leans from the way in's rim, blocks: a crystal's lean, or the horn's bend. */
    private static double reach() {
        double thick = UnderConfig.landmarkThickness();
        return Math.max(12, 3 * thick + 2 + 0.32 * (UnderConfig.landmarkHeightMax() + 3));
    }

    static int height(SplittableRandom r) {
        int lo = UnderConfig.landmarkHeightMin();
        return lo + r.nextInt(Math.max(lo, UnderConfig.landmarkHeightMax()) - lo + 1);
    }

    /**
     * Where a shape that stands at (x, z) is rooted, a little into the ground; null over the void in the way in or on a brink. From the
     * plan, never the world: a neighbour that was dressed, saved and loaded again counts its landmark as ground, and the
     * next chunk would draw its share that much higher.
     */
    static double[] foot(CaveSites.Site s, double x, double z) {
        return foot(s, x, z, DROP);
    }

    private static double[] foot(CaveSites.Site s, double x, double z, int drop) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return null;
        int fx = (int) Math.floor(x), fz = (int) Math.floor(z);
        double ground = CaveBiomeDensity.ground(l, fx, fz);
        if (Double.isNaN(ground) || ground <= s.top() + 4) return null;
        int y = (int) Math.floor(ground) - 1;
        if (CaveSites.inShaft(s, fx, y, fz, 0)) return null;
        // nor on the brink of a cliff, where the real ground may lie far below the plan
        for (int k = 0; k < 4; k++) {
            double beside = CaveBiomeDensity.ground(l, fx + (k < 2 ? BRINK * (2 * k - 1) : 0), fz + (k < 2 ? 0 : BRINK * (2 * k - 5)));
            if (Double.isNaN(beside) || beside < ground - drop) return null;
        }
        return new double[] {fx + 0.5, y, fz + 0.5};
    }

    /** The first bearing from {@code t} on, in twelfths of a turn, with firm ground {@code out} blocks from the way in; where all round is steep, the first on a steeper slope. */
    private static double firm(Pen pen, double[] a, double out, double t) {
        for (; pen.drop <= DROP * 2; pen.drop += DROP)
            for (int turn = 0; turn < 12; turn++) {
                double u = t + turn * Math.PI / 6;
                if (pen.foot(a[0] + Math.cos(u) * out, a[1] + Math.sin(u) * out) != null) return u;
            }
        return t;
    }

    /** {@code t}, or the bearing whose firm ground lies highest where that is well over the ground at {@code t}: under a hill's side, a cliff left there would hide what stands at its foot. */
    private static double high(Pen pen, double[] a, double out, double t) {
        double[] first = pen.foot(a[0] + Math.cos(t) * out, a[1] + Math.sin(t) * out);
        double best = first == null ? Double.NEGATIVE_INFINITY : first[1] + HIGHER, at = t;
        for (int turn = 1; turn < 12; turn++) {
            double u = t + turn * Math.PI / 6;
            double[] foot = pen.foot(a[0] + Math.cos(u) * out, a[1] + Math.sin(u) * out);
            if (foot == null || foot[1] <= best) continue;
            best = foot[1];
            at = u;
        }
        return at;
    }

    static boolean place(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        if (UnderConfig.landmarkHeightMax() <= 0) return false;
        boolean breach = s.kind().breach() != null;
        double[] a = CaveSites.axis(s, breach ? s.kind().breach().mouthFromY() + 10 : s.top() + 20);
        double far = s.kind().mouthR() * 1.3 + reach();
        if (x0 + 16 < a[0] - far || x0 > a[0] + far || z0 + 16 < a[1] - far || z0 > a[1] + far) return false;
        Pen pen = new Pen(level, s, x0, z0);
        SplittableRandom r = new SplittableRandom(s.seed() ^ SALT);
        double rim = s.kind().mouthR() * 1.3;
        if (breach) fangs(pen, a, rim, r);
        else switch (s.kind().form()) {
            case PLAIN -> horn(pen);
            case SHARDS -> crystals(pen, a, rim, r);
            case LOBES -> arch(pen, a, rim, r);
            case BOWL -> { } // HeartHollowFeature.arches
        }
        return pen.any;
    }

    /** A grotto's horn: its foot, bend and tip, all from the seed. */
    private record Horn(double[] foot, double[] bend, double[] tip) {}

    private static Horn plan(CaveSites.Site s) {
        double[] a = CaveSites.axis(s, s.top() + 20);
        double rim = s.kind().mouthR() * 1.3, out = rim + 4;
        SplittableRandom r = new SplittableRandom(s.seed() ^ SALT);
        Pen pen = new Pen(null, s, 0, 0);
        double t = firm(pen, a, out, r.nextDouble() * Math.PI * 2);
        int h = height(r);
        double[] foot = pen.foot(a[0] + Math.cos(t) * out, a[1] + Math.sin(t) * out);
        if (foot == null) return null;
        int[] weep = WeepingGrottoFeature.weep(s); // the tip hangs over the column its tears fall down
        double tx = weep == null ? a[0] + Math.cos(t) * rim * 0.6 : weep[0] + 0.5, tz = weep == null ? a[1] + Math.sin(t) * rim * 0.6 : weep[1] + 0.5;
        // up and back a little, then over toward the way in: it is about h tall where the bend turns
        return new Horn(foot, new double[] {foot[0] + Math.cos(t) * 5, foot[1] + h * 1.45, foot[2] + Math.sin(t) * 5}, new double[] {tx, Math.floor(foot[1] + h * 0.7) + 0.5, tz});
    }

    /** The block in the tip of a grotto's horn that its tears well out of, or null where no horn stands. Pure. */
    static BlockPos hornTip(CaveSites.Site s) {
        if (UnderConfig.landmarkHeightMax() <= 0) return null;
        Horn horn = plan(s);
        return horn == null ? null : BlockPos.containing(horn.tip()[0], horn.tip()[1], horn.tip()[2]);
    }

    /** One hooked horn of Void Slate, streaked with Weeping Stone and all Weeping Stone at the tip that hangs over the hole. */
    private static void horn(Pen pen) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), weeping = ModUnder.WEEPING_STONE.get().defaultBlockState();
        Horn horn = plan(pen.s);
        if (horn == null) return;
        double[] foot = horn.foot(), b = horn.bend(), c = horn.tip();
        double thick = UnderConfig.landmarkThickness();
        pen.clear = foot[1] + 6;
        pen.root(foot, 0.8 + thick * 0.95, slate);
        CaveShapes.limb(foot, b, c, u -> 0.8 + thick * 0.95 * Math.pow(1 - u, 1.2), pen.x0, pen.z0, (x, y, z, u, d) ->
                pen.put(x, y, z, u > 0.62 + 0.15 * CaveWalls.n(pen.s, x, y / 6, z, 2.4, 8) ? weeping : slate));
    }

    /** Two or three giant crystals leaning out from the vent, one much the tallest. */
    private static void crystals(Pen pen, double[] a, double rim, SplittableRandom r) {
        double out = rim + Math.max(1, UnderConfig.landmarkThickness() * 0.85) + 1.5, t0 = high(pen, a, out, firm(pen, a, out, r.nextDouble() * Math.PI * 2));
        int n = 2 + r.nextInt(2), h = height(r);
        boolean tall = false; // the tallest is the first that finds ground
        for (int i = 0; i < n; i++) {
            double t = t0 + i * (1.1 + 0.5 * r.nextDouble()), lean = 0.12 + 0.2 * r.nextDouble(), share = tall ? 0.4 + 0.25 * r.nextDouble() : 1;
            double length = (h + 3) * share, radius = Math.max(1, UnderConfig.landmarkThickness() * (tall ? 0.6 : 0.85)), spin = r.nextDouble() * Math.PI;
            double[] foot = pen.foot(a[0] + Math.cos(t) * (rim + radius + 1.5), a[1] + Math.sin(t) * (rim + radius + 1.5));
            if (foot == null) continue;
            tall = true;
            pen.root(foot, radius, Blocks.CALCITE.defaultBlockState());
            double up = Math.cos(lean), side = Math.sin(lean);
            new CaveShapes.Crystal(foot[0], foot[1] - 2, foot[2], Math.cos(t) * side, up, Math.sin(t) * side, length, radius, spin).visit(0, pen.x0, pen.z0,
                    (x, y, z, u, d) -> pen.put(x, y, z, (u < 0.3 && CaveWalls.n(pen.s, x, y, z, 2.5, 9) > u * 4 - 0.5 ? Blocks.CALCITE : Blocks.AMETHYST_BLOCK).defaultBlockState()));
        }
    }

    /** Two thick roots of Chorus Wood that rise on either side of the flue and grow together over its edge. */
    private static void arch(Pen pen, double[] a, double rim, SplittableRandom r) {
        BlockState wood = ModChorusWood.CHORUS_WOOD.get().defaultBlockState();
        double t0 = r.nextDouble() * Math.PI * 2, aside = rim * 0.9, thick = UnderConfig.landmarkThickness();
        double[] outs = {rim + 1.5 + 2 * r.nextDouble(), rim + 1.5 + 2 * r.nextDouble()};
        int h = height(r);
        double t = t0, mx = 0, mz = 0;
        double[][] feet = new double[2][];
        // turned until both feet stand on the island, on ground about as high
        for (int turn = 0; turn < 12; turn++) {
            double u = t0 + turn * Math.PI / 6, ux = a[0] + Math.cos(u + Math.PI / 2) * aside, uz = a[1] + Math.sin(u + Math.PI / 2) * aside;
            double[] p = pen.foot(ux - Math.cos(u) * outs[0], uz - Math.sin(u) * outs[0]), q = pen.foot(ux + Math.cos(u) * outs[1], uz + Math.sin(u) * outs[1]);
            if (p == null || q == null || feet[0] != null && Math.abs(p[1] - q[1]) >= Math.abs(feet[0][1] - feet[1][1])) continue;
            t = u;
            mx = ux;
            mz = uz;
            feet = new double[][] {p, q};
            if (Math.abs(p[1] - q[1]) <= h / 4.0) break;
        }
        if (feet[0] == null) return;
        double ground = Math.max(feet[0][1], feet[1][1]) + 1;
        pen.clear = ground + 6; // the crown hangs over the flue's edge
        for (int side = -1; side <= 1; side += 2) {
            double[] foot = feet[(side + 1) / 2];
            pen.root(foot, thick * 0.85, wood);
            double[] c = {mx - Math.cos(t) * 1.5 * side, ground + h, mz - Math.sin(t) * 1.5 * side}, b = {foot[0] + Math.cos(t) * 2 * side, ground + h * 0.95, foot[2] + Math.sin(t) * 2 * side};
            CaveShapes.limb(foot, b, c, u -> thick * (0.85 - 0.4 * u), pen.x0, pen.z0, (x, y, z, u, d) -> pen.put(x, y, z, wood));
        }
    }

    /** Five to seven fangs of Void Slate round the mouth, leaning out from it, no two alike. */
    private static void fangs(Pen pen, double[] a, double rim, SplittableRandom r) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        int n = 5 + r.nextInt(3);
        double thick = UnderConfig.landmarkThickness(), t0 = firm(pen, a, rim + thick + 1.5, r.nextDouble() * Math.PI * 2);
        for (int i = 0; i < n; i++) {
            double t = t0 + (i + (i == 0 ? 0 : 0.5 * r.nextDouble())) * Math.PI * 2 / n, h = height(r) * (i == 0 ? 1 : 0.5 + 0.35 * r.nextDouble()), out = rim + thick + 1.5;
            double[] foot = null;
            // where its own spot is over a brink, a little to the side or farther out, then on a steeper slope: a ring, not three on one side
            for (int drop = DROP; foot == null && drop <= DROP * 3; drop += DROP)
                for (int k = 0; foot == null && k < 9; k++) {
                    double u = t + (k % 3 == 0 ? 0 : k % 3 == 1 ? 0.22 : -0.22), o = out + k / 3 * 2;
                    foot = CaveLandmarks.foot(pen.s, a[0] + Math.cos(u) * o, a[1] + Math.sin(u) * o, drop);
                    if (foot != null) t = u;
                }
            if (foot == null) continue;
            pen.root(foot, thick, slate);
            double[] b = {foot[0] + Math.cos(t) * 3.5, foot[1] + h * 0.5, foot[2] + Math.sin(t) * 3.5}, c = {foot[0] + Math.cos(t) * 2.5, foot[1] + h, foot[2] + Math.sin(t) * 2.5};
            CaveShapes.limb(foot, b, c, u -> thick * (1 - 0.8 * u), pen.x0, pen.z0, (x, y, z, u, d) -> pen.put(x, y, z, slate));
        }
    }

    /** Writes one chunk's share of a landmark, never into the way in. */
    private static final class Pen {
        final WorldGenLevel level;
        final CaveSites.Site s;
        final int x0, z0;
        final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        /** Over this height a shape may hang over the hole's edge: there is room under it to climb in and out. */
        double clear = Double.MAX_VALUE;
        boolean any;
        /** The most the ground may fall away round a foot. */
        int drop = DROP;

        Pen(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
            this.level = level;
            this.s = s;
            this.x0 = x0;
            this.z0 = z0;
        }

        double[] foot(double x, double z) {
            return CaveLandmarks.foot(s, x, z, drop);
        }

        /** What reaches down from a foot to the ground, where a shear or a terrace left that lower than planned; it widens on the way, as a rock's foot does. */
        void root(double[] foot, double radius, BlockState b) {
            double[] end = {foot[0], foot[1] - ROOT, foot[2]}, mid = {foot[0], foot[1] - ROOT / 2.0, foot[2]};
            CaveShapes.limb(foot, mid, end, u -> radius * (1 + 0.35 * u), x0, z0, (x, y, z, u, d) -> put(x, y, z, b));
        }

        void put(int x, int y, int z, BlockState b) {
            if (y < clear && CaveSites.inShaft(s, x, y, z, 1) || !level.getBlockState(m.set(x, y, z)).canBeReplaced() || !level.getFluidState(m).isEmpty()) return;
            level.setBlock(m, b, Block.UPDATE_CLIENTS);
            any = true;
        }
    }
}
