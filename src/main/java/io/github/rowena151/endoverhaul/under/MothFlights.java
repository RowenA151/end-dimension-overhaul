package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.weather.WeatherMath;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayDeque;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Chorus Moths and their roosts (plan Dec 21, Lantern Hollow): a moth remembers its home roost and whether it carries a
 * dust (it made a flower grow). At night, moths let out of a hollow's roost fly up the flue and out of its mouth (the
 * plume you find a hollow by); by day a moth flies home (down the flue when its roost is in a hollow) and goes in.
 */
public final class MothFlights {
    private MothFlights() {}

    private static final String HOME = "endoverhaul:roost", DUST = "endoverhaul:roost_dust", PLUME = "endoverhaul:plume",
            LEAVING = "endoverhaul:leaving", STAY = "endoverhaul:stay_out";

    /** Blocks a moth keeps from the flue's axis, away from the ledge at its height. */
    private static final double FLUE_OFF_LEDGE = 0.6;

    public static void setHome(ChorusMoth m, BlockPos roost) {
        m.getPersistentData().put(HOME, NbtUtils.writeBlockPos(roost));
    }

    @Nullable
    public static BlockPos home(ChorusMoth m) {
        return NbtUtils.readBlockPos(m.getPersistentData(), HOME).orElse(null);
    }

    /** It won't be back at its roost (killed, or somebody's now): a wild roost makes up for it slowly. */
    public static void taken(ServerLevel level, ChorusMoth m) {
        BlockPos home = home(m);
        if (home == null || level.isLoaded(home) && Nests.kept(level.getBlockState(home))) return;
        m.getPersistentData().remove(HOME); // lost once, whatever becomes of it
        RoostLosses.get(level).lose(home, level.getGameTime());
    }

    /** A rest made a flower grow: the moth carries a dust home. */
    public static void giveDust(ChorusMoth m) {
        m.getPersistentData().putBoolean(DUST, true);
    }

    static boolean takeDust(ChorusMoth m) {
        CompoundTag t = m.getPersistentData();
        boolean d = t.getBoolean(DUST);
        t.remove(DUST);
        return d;
    }

    static void startPlume(ServerLevel level, ChorusMoth m, BlockPos roost) {
        m.getPersistentData().putBoolean(PLUME, true);
        m.getPersistentData().putBoolean(LEAVING, true);
    }

    /** Whether it is on its way out of its hollow for the night. */
    static boolean leaving(ChorusMoth m) {
        return m.getPersistentData().getBoolean(LEAVING);
    }

    /** It does not go home before game time {@code until}. */
    static void stayOut(ChorusMoth m, long until) {
        m.getPersistentData().putLong(STAY, until);
    }

    /** Blocks from its roost a moth still finds the way home. */
    static int homeRange() {
        return UnderConfig.roostSearch() * 4;
    }

    /** {@link #hollowAt(BlockPos)} in the End, else null. */
    @Nullable
    public static CaveSites.Site hollowAt(Level level, BlockPos pos) {
        return level.dimension() == Level.END ? hollowAt(pos) : null;
    }

    /** The Lantern Hollow whose chamber or flue holds {@code pos}, or null. */
    @Nullable
    public static CaveSites.Site hollowAt(BlockPos pos) {
        var l = EndLattice.activeOrNull();
        if (l == null) return null;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.LANTERN_HOLLOW);
        if (k < 0) return null;
        CaveSites.Site s = sites.near(k, pos.getX(), pos.getZ());
        if (s == null) return null;
        return CaveSites.inChamber(s, pos.getX(), pos.getY(), pos.getZ(), 2) || CaveSites.inShaft(s, pos.getX(), pos.getY(), pos.getZ(), 2) ? s : null;
    }

    /** The flue's mouth: over its axis, a few blocks above whatever stands highest round the lip, treetops too. */
    public static Vec3 mouth(Level level, CaveSites.Site s) {
        return over(s, lip(level, s)[7]);
    }

    /** Over the flue's axis, a few blocks above where one on foot steps out of it: the low side of the lip, never a treetop. */
    public static Vec3 rim(Level level, CaveSites.Site s) {
        return over(s, lip(level, s)[1]); // a lone lower column may be a hole
    }

    private static Vec3 over(CaveSites.Site s, int lip) {
        int y = Math.max(s.top() + 6, lip);
        double[] a = CaveSites.axis(s, y);
        return new Vec3(a[0], y + 4, a[1]);
    }

    /** How high the land and what grows on it stand at eight places round the lip, lowest first. */
    private static int[] lip(Level level, CaveSites.Site s) {
        double r = s.kind().mouthR() + 2;
        double[] a = CaveSites.axis(s, s.top() + 20);
        int[] y = new int[8];
        for (int i = 0; i < 8; i++) {
            double t = i * Math.PI / 4;
            y[i] = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, (int) Math.floor(a[0] + Math.cos(t) * r), (int) Math.floor(a[1] + Math.sin(t) * r));
        }
        java.util.Arrays.sort(y);
        return y;
    }

    /** The waypoints from inside a hollow out of its mouth: the flue's foot, a point every 2 blocks up it, clear of its ledges, the mouth. */
    static ArrayDeque<Vec3> outward(Level level, CaveSites.Site s) {
        return outward(s, mouth(level, s));
    }

    /** The same, to {@code mouth}. */
    static ArrayDeque<Vec3> outward(CaveSites.Site s, Vec3 mouth) {
        ArrayDeque<Vec3> path = new ArrayDeque<>();
        for (int y = s.top() - 2; y < mouth.y - 1; y += 2) {
            double[] a = CaveSites.axis(s, y);
            // a ledge every few blocks, on the side its angle gives: pass on the other
            double t = CaveSites.ledgeAngle(s, y + 1), off = s.kind().ledgeStep() > 0 ? FLUE_OFF_LEDGE : 0;
            path.add(new Vec3(a[0] - Math.cos(t) * off, y, a[1] - Math.sin(t) * off));
        }
        path.add(mouth);
        return path;
    }

    /** Flies a moth out of its hollow at night and home by day. Added to every Chorus Moth's goals. */
    public static final class FlightGoal extends Goal {
        private final ChorusMoth moth;
        private final ArrayDeque<Vec3> path = new ArrayDeque<>();
        private BlockPos roost;
        /** The hollow whose flue its path runs through, or null. */
        @Nullable
        private CaveSites.Site flue;
        private int ticks, cooldown, stalled;
        /** How near it has come to the next point, squared. */
        private double nearest;

        public FlightGoal(ChorusMoth moth) {
            this.moth = moth;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!(moth.level() instanceof ServerLevel level) || moth.resting() || moth.fed() || moth.hasCustomName()) return false; // a fed one is on its way to a cocoon, not home; a named one would lose its name inside
            path.clear();
            roost = null;
            flue = null;
            if (moth.getPersistentData().getBoolean(PLUME)) {
                moth.getPersistentData().remove(PLUME);
                CaveSites.Site s = hollowAt(level, moth.blockPosition());
                if (s == null) {
                    moth.getPersistentData().remove(LEAVING);
                    return false;
                }
                path.addAll(outward(level, s));
                flue = s;
                return true;
            }
            if (cooldown-- > 0 || WeatherMath.night(level.getDayTime()) || moth.getPersistentData().getLong(STAY) > level.getGameTime()) return false;
            cooldown = 100 + moth.getRandom().nextInt(100);
            BlockPos home = home(moth);
            CaveSites.Site in = hollowAt(level, moth.blockPosition());
            if (in != null && moth.getY() > in.top() + 2 && moth.getY() < mouth(level, in).y - 5) { // left in the flue: back down it
                for (Vec3 p : outward(level, in)) if (p.y < moth.getY()) path.addFirst(p);
                path.add(new Vec3(path.peekLast() == null ? moth.getX() : path.peekLast().x, in.top() - 6, path.peekLast() == null ? moth.getZ() : path.peekLast().z));
                flue = in;
                return true;
            }
            int search = UnderConfig.roostSearch();
            // a roost-less moth looks only inside a hollow (the search is a cube of blocks, too dear for every wild moth)
            boolean known = home != null && home.closerThan(moth.blockPosition(), homeRange()) && roomAt(level, home);
            if (!known) home = home != null || hollowAt(level, moth.blockPosition()) != null ? find(level, moth.blockPosition(), search) : null;
            if (home == null) return false;
            roost = home;
            CaveSites.Site s = hollowAt(level, home);
            if (s != null && hollowAt(level, moth.blockPosition()) == null) {
                var out = outward(level, s);
                flue = s;
                while (!out.isEmpty()) path.add(out.pollLast());
            }
            path.add(Vec3.atBottomCenterOf(home).add(0, -0.7, 0));
            return true;
        }

        private static boolean roomAt(ServerLevel level, BlockPos p) {
            var s = level.getBlockState(p);
            return s.getBlock() instanceof MothRoostBlock && MothRoostBlock.hasRoom(s) && !Nests.burning(level, p);
        }

        @Nullable
        private static BlockPos find(ServerLevel level, BlockPos from, int r) {
            return BlockPos.findClosestMatch(from, r, r, p -> roomAt(level, p)).map(BlockPos::immutable).orElse(null);
        }

        @Override
        public void start() {
            ticks = 1200;
            stalled = 0;
            nearest = Double.MAX_VALUE;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !path.isEmpty() && moth.isAlive() && (!moth.fed() || flue != null); // fed on its way home it stays out, but not halfway up a flue
        }

        @Override
        public void stop() {
            path.clear();
            moth.noPhysics = false;
            moth.getPersistentData().remove(LEAVING);
        }

        @Override
        public void tick() {
            ticks--;
            Vec3 t = path.peekFirst();
            if (t == null) return;
            double left = moth.position().distanceToSqr(t);
            if (left < nearest - 0.1) {
                nearest = left;
                stalled = 0;
            } else if (++stalled > UnderConfig.mothStallTicks()) {
                ticks = 0; // caught on a stem or a twig: flutter off and try again from elsewhere
                return;
            }
            // In the narrow flue it steers straight at the next point: the move control circles as it climbs, and moths
            // jammed under the first ledge (2026-12-22).
            // The ledges leave gaps hardly wider than a moth, so it slips past their corners there.
            moth.noPhysics = flue != null && moth.getY() >= flue.top() - 3;
            if (moth.noPhysics) {
                Vec3 d = t.subtract(moth.position());
                double far = d.length();
                if (far > 1.0E-3) moth.setDeltaMovement(d.scale(Math.min(far, UnderConfig.mothFlueSpeed()) / far));
                if (d.horizontalDistanceSqr() > 0.01) moth.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            } else moth.getMoveControl().setWantedPosition(t.x, t.y, t.z, 1.2);
            // at the roost from any side: one coming from above would press on the lantern's top, never reaching the way in under it
            boolean atRoost = path.size() == 1 && roost != null && moth.distanceToSqr(Vec3.atCenterOf(roost)) < 3;
            if (!atRoost && moth.position().distanceToSqr(t) > 1.6) return;
            path.pollFirst();
            nearest = Double.MAX_VALUE;
            if (path.isEmpty() && roost != null && moth.level() instanceof ServerLevel level) {
                if (MothRoostBlock.enter(level, roost, moth)) return;
                roost = null;
            }
        }
    }
}
