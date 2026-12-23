package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.CaveShapes;
import io.github.rowena151.endoverhaul.under.CaveWalls;
import io.github.rowena151.endoverhaul.under.CrystalHollowFeature;
import io.github.rowena151.endoverhaul.under.WeepingGrottoFeature;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which caves hold a stray doorway, and where it stands: a pure function of the cave's {@link CaveSites.Site}. The whole
 * of it lies in one chunk, so that chunk alone reads its ground and builds it (thread safe, no neighbour touched).
 */
public final class StrayDoors {
    private StrayDoors() {}

    /** Doorways built so far (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> BUILT = new java.util.concurrent.ConcurrentLinkedDeque<>();

    /** Steps the footprint reaches: to each side of the opening's middle, behind the frame, and in front of it. */
    private static final int SIDE = 3, BEHIND = 2, FRONT = 4;

    /** How much worse a spot under a giant crystal is than an uneven one: more than any unevenness let through. */
    private static final int CROSSED = 10;

    /** Blocks over a planned foot up to which raised ground is still ground; rock that reaches higher fills the room. */
    private static final int OVERHEAD = 4;

    /** A planned doorway: its opening's middle column, the way it faces, and about how high its foot lies. */
    public record Door(int x, int z, Direction face, int y) {
        public BlockPos about() {
            return new BlockPos(x, y, z);
        }
    }

    /** Blocks before a doorway that no crystal field may reach. */
    private static final int STEPS = 6;

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** Whether the site's roll gives it a doorway, wherever that may fit. */
    static boolean rolled(CaveSites.Site s) {
        return StrayHallConfig.on() && (mix(s.seed() ^ 0x57A7ED00L) >>> 11) * 0x1.0p-53 < StrayHallConfig.chance() && StraySkin.of(s.kind().id()) != null;
    }

    /** The site's doorway, or null: most have none. */
    public static Door of(CaveSites.Site s) {
        if (!rolled(s)) return null;
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xD00AL));
        boolean breach = s.kind().breach() != null;
        boolean stair = !breach && s.kind().form() == CaveSites.Form.PLAIN; // a grotto's terraces leave little level ground far out
        double turn = r.nextDouble() * Math.PI * 2;
        boolean shards = !breach && s.kind().form() == CaveSites.Form.SHARDS;
        var pods = shards ? CrystalHollowFeature.podsOf(s) : java.util.List.<CrystalHollowFeature.Pod>of();
        var crystals = shards ? CrystalHollowFeature.crystals(s) : java.util.List.<CaveShapes.Crystal>of();
        Door best = null;
        int rough = Integer.MAX_VALUE;
        for (int i = 0; i < 96; i++) {
            double t = turn + i * 2.399963, d = stair ? 0.42 + 0.36 * r.nextDouble() : 0.60 + 0.18 * r.nextDouble();
            double cx = s.x(), cz = s.z(), rx = s.rx(), rz = s.rz();
            if (breach) {
                double[] c = CaveSites.slabCentre(s);
                cx = c[0];
                cz = c[1];
                rx = rz = CaveSites.slabRadius(s);
            }
            int x = (int) Math.floor(cx + Math.cos(t) * rx * d), z = (int) Math.floor(cz + Math.sin(t) * rz * d);
            double wx = cx - x, wz = cz - z;
            Direction face = Math.abs(wx) >= Math.abs(wz) ? (wx > 0 ? Direction.EAST : Direction.WEST) : (wz > 0 ? Direction.SOUTH : Direction.NORTH);
            int lift = breach ? slab(s, x, z, face, t) : room(s, x, z, face);
            if (lift < 0 || onPod(pods, x, z, face)) continue;
            // a giant crystal in the way is cut through only where nothing better is found
            if (shards && !CrystalHollowFeature.clear(crystals, x + face.getStepX(), 1.5 + ground(s, x, z), z + face.getStepZ())) lift += CROSSED;
            if (lift >= rough) continue;
            rough = lift;
            best = new Door(x, z, face, 1 + (breach ? CaveSites.slabTop(s) : ground(s, x, z)));
            if (rough == 0) break;
        }
        return best;
    }

    /**
     * Whether an Upfall Cluster hung at (x, y, z) could take hold of someone on the last steps to a doorway below it: they
     * would fall up past it; or of someone in a Drowned Reliquary, who would be pulled out of its fight through the broken
     * dome. World gen hangs none there.
     */
    public static boolean pulls(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int x, int y, int z, boolean prism) {
        if (io.github.rowena151.endoverhaul.under.DrownedReliquary.near(l, x, y, z, GravityConfig.grownWidth(prism), GravityConfig.grownLength(prism) + OVERHEAD)) return true;
        if (!StrayHallConfig.on()) return false;
        CaveSites sites = io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.sites(l);
        double wide = GravityConfig.grownWidth(prism) + STEPS, deep = GravityConfig.grownLength(prism) + OVERHEAD, up = GravityConfig.ceilingReach() + OVERHEAD;
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Kind kind = sites.kinds().get(k);
            int reach = (int) Math.ceil(kind.reach() * 1.3 + 8 + wide), cell = kind.cell();
            for (int i = Math.floorDiv(x - reach, cell); i <= Math.floorDiv(x + reach, cell); i++)
                for (int j = Math.floorDiv(z - reach, cell); j <= Math.floorDiv(z + reach, cell); j++) {
                    CaveSites.Site s = sites.site(k, i, j);
                    if (s == null || Math.hypot(s.x() - x, s.z() - z) > reach || !rolled(s)) continue;
                    Door d = of(s);
                    if (d != null && Math.hypot(d.x - x, d.z - z) < wide && d.y - y < up && y - d.y < deep) return true;
                }
        }
        return false;
    }

    /** The look of the cave whose doorway stands at {@code foot}, or null for one placed by hand. */
    static StraySkin skinAt(net.minecraft.server.level.ServerLevel level, BlockPos foot) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull();
        if (l == null || level.dimension() != net.minecraft.world.level.Level.END) return null;
        CaveSites sites = io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.sites(l);
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Site s = sites.near(k, foot.getX(), foot.getZ());
            Door d = s == null ? null : of(s);
            if (d != null && d.x == foot.getX() && d.z == foot.getZ()) return StraySkin.of(s.kind().id());
        }
        return null;
    }

    private static int gx(int x, Direction face, int side, int out) {
        return x + face.getClockWise().getStepX() * side + face.getStepX() * out;
    }

    private static int gz(int z, Direction face, int side, int out) {
        return z + face.getClockWise().getStepZ() * side + face.getStepZ() * out;
    }

    /** Whether the footprint, with a step to spare, runs into a nest pod: the doorway would stand on its roof. */
    private static boolean onPod(java.util.List<CrystalHollowFeature.Pod> pods, int x, int z, Direction face) {
        for (int side = -SIDE; side <= SIDE; side++)
            for (int out = -BEHIND; out <= FRONT + 1; out++) if (inPod(pods, gx(x, face, side, out), gz(z, face, side, out))) return true;
        return false;
    }

    private static boolean inPod(java.util.List<CrystalHollowFeature.Pod> pods, int x, int z) {
        for (var p : pods) if (Math.abs(x - p.x()) <= 2 && Math.abs(z - p.z()) <= 2) return true;
        return false;
    }

    /** Whether the footprint lies in one chunk. */
    private static boolean oneChunk(int x, int z, Direction face) {
        int ax = gx(x, face, -SIDE, -BEHIND), az = gz(z, face, -SIDE, -BEHIND), bx = gx(x, face, SIDE, FRONT), bz = gz(z, face, SIDE, FRONT);
        return ax >> 4 == bx >> 4 && az >> 4 == bz >> 4;
    }

    /** The top solid block a domed room plans in a column, or MIN_VALUE outside it. */
    private static int ground(CaveSites.Site s, int x, int z) {
        if (CaveSites.out(s, x, z) >= 0.97) return Integer.MIN_VALUE;
        if (s.kind().form() != CaveSites.Form.PLAIN) return s.floor() + CaveSites.rise(s, x, z) - 1;
        WeepingGrottoFeature.Cell c = WeepingGrottoFeature.base(s, x, z);
        return c.kind() == WeepingGrottoFeature.Kind.ROCK || c.kind() == WeepingGrottoFeature.Kind.OUTSIDE ? Integer.MIN_VALUE : c.top() + 1;
    }

    /** How uneven the ground of a doorway in a domed room would be (0: flat), or -1 where it does not fit. */
    private static int room(CaveSites.Site s, int x, int z, Direction face) {
        if (!oneChunk(x, z, face)) return -1;
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        double roof = Double.MAX_VALUE;
        for (int side = -2; side <= 2; side++)
            for (int out = 0; out <= FRONT; out++) {
                int cx = gx(x, face, side, out), cz = gz(z, face, side, out), g = ground(s, cx, cz);
                if (g == Integer.MIN_VALUE || CaveSites.inShaft(s, cx, s.top() - 2, cz, 1.5)) return -1;
                lo = Math.min(lo, g);
                hi = Math.max(hi, g);
                roof = Math.min(roof, CaveSites.roofAt(s, cx, cz));
            }
        if (s.kind().form() == CaveSites.Form.SHARDS) {
            int[] b = CaveSites.basin(s); // the pool may lie there
            if (Math.hypot(x - b[0], z - b[1]) < 10) return -1;
        }
        return hi - lo > 4 || roof - hi < StrayFrame.HEIGHT + 2 ? -1 : hi - lo;
    }

    /** As {@link #room}, on a Deep Breach's landing slab: clear of the pool in its middle and of the Reliquary's side. */
    private static int slab(CaveSites.Site s, int x, int z, Direction face, double t) {
        double from = t - io.github.rowena151.endoverhaul.under.ReliquaryPlan.bearing(s);
        if (!oneChunk(x, z, face) || Math.cos(from) > 0.1) return -1;
        double[] c = CaveSites.slabCentre(s);
        for (int side = -2; side <= 2; side++)
            for (int out = -1; out <= FRONT; out++) {
                int cx = gx(x, face, side, out), cz = gz(z, face, side, out);
                if (!CaveSites.inSlab(s, cx, CaveSites.slabTop(s) - 1, cz) || Math.hypot(cx + 0.5 - c[0], cz + 0.5 - c[1]) < UnderConfig.breachPoolRadius() + 3) return -1;
            }
        return 0;
    }

    /** World gen, after a cave is dressed whose dressing makes its floor: finds and builds its doorway if it has one in this chunk. */
    public static boolean place(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        return build(level, s, find(level, s, x0, z0));
    }

    /**
     * World gen, every chunk of a cave before it is dressed: where the island's own rock fills the room to over head height, cuts
     * a passage from its doorway toward the middle, three wide and three high over the planned floor. Ground that is only
     * raised is left as it is, and all that grows or is built comes after, so nothing of it is cut.
     */
    public static boolean passage(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        double reach = s.kind().reach() * 1.3 + 8;
        if (Math.abs(x0 + 8 - s.x()) > reach + 8 || Math.abs(z0 + 8 - s.z()) > reach + 8 || !rolled(s)) return false;
        Door d = of(s);
        if (d == null) return false;
        boolean breach = s.kind().breach() != null, any = false;
        if (!breach) CaveWalls.footing(level, s, x0, z0); // first: it would fill the passage again, and a cave under the room would be read as its floor
        double[] mid = breach ? CaveSites.slabCentre(s) : new double[] {s.x(), s.z()};
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int out = FRONT; out <= FRONT + StrayHallConfig.passage(); out++) {
            if (Math.hypot(gx(d.x, d.face, 0, out) - mid[0], gz(d.z, d.face, 0, out) - mid[1]) < 3) break;
            for (int side = -1; side <= 1; side++) {
                int x = gx(d.x, d.face, side, out), z = gz(d.z, d.face, side, out);
                if (x >> 4 != x0 >> 4 || z >> 4 != z0 >> 4) continue;
                int g = !breach ? ground(s, x, z) : CaveSites.inSlab(s, x, CaveSites.slabTop(s) - 1, z) ? CaveSites.slabTop(s) : Integer.MIN_VALUE;
                if (g == Integer.MIN_VALUE || !level.getBlockState(m.set(x, g + 1 + OVERHEAD, z)).isCollisionShapeFullBlock(level, m)) continue;
                for (int y = g + 1; y <= Math.max(g, d.y - 1) + 3; y++) {
                    if (!level.getBlockState(m.set(x, y, z)).isCollisionShapeFullBlock(level, m)) continue;
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    any = true;
                }
            }
        }
        return any;
    }

    /**
     * World gen: the doorway of a site in this chunk with the y its foot stands at on the floor as it is now, or null; {@link #passage} comes first. A cave
     * whose floor the noise cut asks before it is dressed, or the top of a crystal or a root would count as ground.
     */
    public static Door find(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        double reach = s.kind().reach() * 1.3 + 8;
        if (Math.abs(x0 + 8 - s.x()) > reach + 8 || Math.abs(z0 + 8 - s.z()) > reach + 8 || !rolled(s)) return null;
        Door d = of(s);
        if (d == null || d.x >> 4 != x0 >> 4 || d.z >> 4 != z0 >> 4) return null;
        return new Door(d.x, d.z, d.face, foot(level, s, d));
    }

    /** World gen, after the cave is dressed: builds what {@link #find} found, over anything that grew there. */
    public static boolean build(WorldGenLevel level, CaveSites.Site s, Door d) {
        if (d == null) return false;
        StraySkin skin = StraySkin.of(s.kind().id());
        BlockPos foot = d.about();
        BlockState air = Blocks.AIR.defaultBlockState();
        // room for it: nothing in front, no pool that would run in
        for (int side = -SIDE; side <= SIDE; side++)
            for (int out = -1; out <= FRONT; out++) {
                boolean rim = Math.abs(side) == SIDE || out == FRONT;
                for (int up = 0; up < StrayFrame.HEIGHT; up++) {
                    BlockPos p = StrayFrame.at(foot, d.face, side, up, out);
                    BlockState b = level.getBlockState(p);
                    if (rim) {
                        if (!b.getFluidState().isEmpty()) level.setBlock(p, skin.rock(), Block.UPDATE_CLIENTS);
                    } else if (!b.isAir()) level.setBlock(p, air, Block.UPDATE_CLIENTS);
                }
            }
        // its floor: a paved apron, worn at the corners, on rock down to the ground
        RandomSource r = RandomSource.create(mix(s.seed() ^ 0xA9A0L));
        for (int side = -2; side <= 2; side++)
            for (int out = -1; out < FRONT; out++) {
                boolean corner = Math.abs(side) == 2 && out >= 2;
                BlockState top = out <= 0 || out == 1 && Math.abs(side) <= 1 ? skin.accent() : corner || r.nextInt(4) == 0 ? skin.worn() : skin.floor();
                level.setBlock(StrayFrame.at(foot, d.face, side, -1, out), top, Block.UPDATE_CLIENTS);
                for (int up = -2; up >= -9; up--) {
                    BlockPos p = StrayFrame.at(foot, d.face, side, up, out);
                    BlockState b = level.getBlockState(p);
                    if (b.isCollisionShapeFullBlock(level, p)) break;
                    level.setBlock(p, skin.rock(), Block.UPDATE_CLIENTS);
                }
            }
        StrayFrame.build(level, foot, d.face, skin, true);
        // a step down in front where the ground lies lower
        for (int side = -1; side <= 1; side++) {
            BlockPos p = StrayFrame.at(foot, d.face, side, -2, FRONT);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isCollisionShapeFullBlock(level, p.below())) level.setBlock(p, skin.worn(), Block.UPDATE_CLIENTS);
        }
        BUILT.addFirst(foot);
        while (BUILT.size() > 16) BUILT.pollLast();
        return true;
    }

    /** The y a doorway's foot really stands at: one over the commonest high ground of its footprint, or as planned where too little of it is open. */
    private static int foot(WorldGenLevel level, CaveSites.Site s, Door d) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] tops = new int[5 * FRONT];
        int n = 0;
        for (int side = -2; side <= 2; side++)
            for (int out = 0; out < FRONT; out++) {
                int x = gx(d.x, d.face, side, out), z = gz(d.z, d.face, side, out);
                for (int y = d.y + OVERHEAD; y >= d.y - 5; y--) {
                    BlockState b = level.getBlockState(m.set(x, y, z));
                    if (y == d.y + OVERHEAD && b.isCollisionShapeFullBlock(level, m)) break; // rock to over head height, not ground
                    if (b.isAir() || b.getFluidState().isEmpty() && !b.isCollisionShapeFullBlock(level, m)) continue;
                    tops[n++] = y;
                    break;
                }
            }
        if (n < 5 * FRONT / 2) return d.y;
        java.util.Arrays.sort(tops, 0, n);
        return tops[(int) (n * 0.7)] + 1;
    }
}
