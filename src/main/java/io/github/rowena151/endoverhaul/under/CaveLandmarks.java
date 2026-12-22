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
import net.minecraft.world.level.levelgen.Heightmap;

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

    /** Farthest a landmark stands or leans from the way in's rim, blocks. */
    private static final double REACH = 14;

    static int height(SplittableRandom r) {
        int lo = UnderConfig.landmarkHeightMin();
        return lo + r.nextInt(UnderConfig.landmarkHeightMax() - lo + 1);
    }

    static boolean place(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        if (UnderConfig.landmarkHeightMax() <= 0) return false;
        boolean breach = s.kind().breach() != null;
        double[] a = CaveSites.axis(s, breach ? s.kind().breach().mouthFromY() + 10 : s.top() + 20);
        double far = s.kind().mouthR() * 1.3 + REACH;
        if (x0 + 16 < a[0] - far || x0 > a[0] + far || z0 + 16 < a[1] - far || z0 > a[1] + far) return false;
        Pen pen = new Pen(level, s, x0, z0);
        SplittableRandom r = new SplittableRandom(s.seed() ^ 0x4C414E444D41524BL);
        double rim = s.kind().mouthR() * 1.3;
        if (breach) fangs(pen, a, rim, r);
        else switch (s.kind().form()) {
            case PLAIN -> horn(pen, a, rim, r);
            case SHARDS -> crystals(pen, a, rim, r);
            case LOBES -> arch(pen, a, rim, r);
            case BOWL -> { } // HeartHollowFeature.arches
        }
        return pen.any;
    }

    /** One hooked horn of Void Slate, streaked with Weeping Stone and all Weeping Stone at the tip that hangs at the hole's edge. */
    private static void horn(Pen pen, double[] a, double rim, SplittableRandom r) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), weeping = ModUnder.WEEPING_STONE.get().defaultBlockState();
        double t = r.nextDouble() * Math.PI * 2, out = rim + 4;
        int h = height(r);
        double[] foot = pen.foot(a[0] + Math.cos(t) * out, a[1] + Math.sin(t) * out);
        if (foot == null) return;
        // up and back a little, then over toward the way in: it is about h tall where the bend turns
        double[] b = {foot[0] + Math.cos(t) * 5, foot[1] + h * 1.45, foot[2] + Math.sin(t) * 5}, c = {a[0] + Math.cos(t) * rim * 0.6, foot[1] + h * 0.7, a[1] + Math.sin(t) * rim * 0.6};
        double thick = UnderConfig.landmarkThickness();
        pen.clear = foot[1] + 6;
        CaveShapes.limb(foot, b, c, u -> 0.8 + thick * 0.95 * Math.pow(1 - u, 1.2), pen.x0, pen.z0, (x, y, z, u, d) ->
                pen.put(x, y, z, u > 0.62 + 0.15 * CaveWalls.n(pen.s, x, y / 6, z, 2.4, 8) ? weeping : slate));
    }

    /** Two or three giant crystals leaning out from the vent, one much the tallest. */
    private static void crystals(Pen pen, double[] a, double rim, SplittableRandom r) {
        double t0 = r.nextDouble() * Math.PI * 2;
        int n = 2 + r.nextInt(2), h = height(r);
        for (int i = 0; i < n; i++) {
            double t = t0 + i * (1.1 + 0.5 * r.nextDouble()), lean = 0.12 + 0.2 * r.nextDouble(), share = i == 0 ? 1 : 0.4 + 0.25 * r.nextDouble();
            double length = (h + 3) * share, radius = Math.max(1, UnderConfig.landmarkThickness() * (i == 0 ? 0.85 : 0.6)), spin = r.nextDouble() * Math.PI;
            double[] foot = pen.foot(a[0] + Math.cos(t) * (rim + radius + 1.5), a[1] + Math.sin(t) * (rim + radius + 1.5));
            if (foot == null) continue;
            double up = Math.cos(lean), side = Math.sin(lean);
            new CaveShapes.Crystal(foot[0], foot[1] - 2, foot[2], Math.cos(t) * side, up, Math.sin(t) * side, length, radius, spin).visit(0, pen.x0, pen.z0,
                    (x, y, z, u, d) -> pen.put(x, y, z, (u < 0.3 && CaveWalls.n(pen.s, x, y, z, 2.5, 9) > u * 4 - 0.5 ? Blocks.CALCITE : Blocks.AMETHYST_BLOCK).defaultBlockState()));
        }
    }

    /** Two thick roots of Chorus Wood that rise on either side of the flue and grow together over its edge. */
    private static void arch(Pen pen, double[] a, double rim, SplittableRandom r) {
        BlockState wood = ModChorusWood.CHORUS_WOOD.get().defaultBlockState();
        double t = r.nextDouble() * Math.PI * 2, aside = rim * 0.9;
        int h = height(r);
        double mx = a[0] + Math.cos(t + Math.PI / 2) * aside, mz = a[1] + Math.sin(t + Math.PI / 2) * aside;
        // the crown's height comes from the plan, not from the world: the far foot may stand in a chunk out of reach
        ClusterLattice l = EndLattice.activeOrNull();
        double ground = l == null ? Double.NaN : CaveBiomeDensity.ground(l, (int) Math.floor(mx), (int) Math.floor(mz));
        if (Double.isNaN(ground)) return;
        double thick = UnderConfig.landmarkThickness();
        for (int side = -1; side <= 1; side += 2) {
            double out = rim + 1.5 + 2 * r.nextDouble();
            double[] foot = pen.foot(mx + Math.cos(t) * out * side, mz + Math.sin(t) * out * side);
            if (foot == null) continue;
            double[] c = {mx - Math.cos(t) * 1.5 * side, ground + h, mz - Math.sin(t) * 1.5 * side}, b = {foot[0] + Math.cos(t) * 2 * side, ground + h * 0.95, foot[2] + Math.sin(t) * 2 * side};
            CaveShapes.limb(foot, b, c, u -> thick * (0.85 - 0.4 * u), pen.x0, pen.z0, (x, y, z, u, d) -> pen.put(x, y, z, wood));
        }
    }

    /** Five to seven fangs of Void Slate round the mouth, leaning out from it, no two alike. */
    private static void fangs(Pen pen, double[] a, double rim, SplittableRandom r) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        int n = 5 + r.nextInt(3), tallest = r.nextInt(n);
        double t0 = r.nextDouble() * Math.PI * 2, thick = UnderConfig.landmarkThickness();
        for (int i = 0; i < n; i++) {
            double t = t0 + (i + 0.5 * r.nextDouble()) * Math.PI * 2 / n, h = height(r) * (i == tallest ? 1 : 0.45 + 0.35 * r.nextDouble()), out = rim + thick + 1.5;
            double[] foot = pen.foot(a[0] + Math.cos(t) * out, a[1] + Math.sin(t) * out);
            if (foot == null) continue;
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

        Pen(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
            this.level = level;
            this.s = s;
            this.x0 = x0;
            this.z0 = z0;
        }

        /** Where a shape that stands at (x, z) is rooted, one block into the ground; null over the void, in the way in, or past the chunks this one may read. */
        double[] foot(double x, double z) {
            int fx = (int) Math.floor(x), fz = (int) Math.floor(z);
            if (Math.abs((fx >> 4) - (x0 >> 4)) > 1 || Math.abs((fz >> 4) - (z0 >> 4)) > 1) return null;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, fx, fz);
            if (y <= s.top() + 4 || CaveSites.inShaft(s, fx, y - 1, fz, 0)) return null;
            return new double[] {fx + 0.5, y - 1, fz + 0.5};
        }

        void put(int x, int y, int z, BlockState b) {
            if (y < clear && CaveSites.inShaft(s, x, y, z, 1) || !level.getBlockState(m.set(x, y, z)).canBeReplaced() || !level.getFluidState(m).isEmpty()) return;
            level.setBlock(m, b, Block.UPDATE_CLIENTS);
            any = true;
        }
    }
}
