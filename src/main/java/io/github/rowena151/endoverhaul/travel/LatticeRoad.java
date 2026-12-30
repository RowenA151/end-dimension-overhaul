package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LatticeSkyConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.TravelConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.firstsight.FirstSightTrip;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.LatticeGlimpse;
import io.github.rowena151.endoverhaul.lattice.LatticeNav;
import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import io.github.rowena151.endoverhaul.skylayer.KnownStars;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure;
import io.github.rowena151.endoverhaul.worldgen.FirstSites;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * The Lattice shows the road (w5 B, docs/07), on the server: the standing wells a traveller passes (seeded sites only,
 * looked for every {@code latticeSky.wellRefreshTicks}), the glimpse of a trip's far end (its biome and, confirmed by
 * structure starts, an End City, a Keeper's hold or a quarry near it, or a living domain), and turning aside to a passing
 * well or to a Fixed Star (docs/22): the gaze held on its figure for {@code divertLookTicks}, then a jump. Runs on the server thread only, outside
 * world generation; nothing here loads or generates a chunk except what {@code checkStructurePresence} reads.
 */
public final class LatticeRoad {
    private LatticeRoad() {}

    /** The far end's glimpse: sign kinds (LatticeGlimpse.Sign ordinals, nearest first), its biome id and whether it is a well. */
    public record Glimpse(int x, int z, byte[] signs, String place, boolean toWell) {
        static final Glimpse NONE = new Glimpse(Integer.MIN_VALUE, Integer.MIN_VALUE, new byte[0], "", false);
    }

    private record Passing(long at, int[] wells) {}

    /** Where a trip turns aside to: End (x, z), a Fixed Star's landing or a well. */
    public record Aside(int x, int z, boolean star) {}

    /** Whether a traveller may come out at a Fixed Star: they have never touched it, they may, or it lies past what a First-sight trip paid for. */
    public static final int SHUT = 0, OPEN = 1, TOO_FAR = 2;

    private record Stars(int tx, int tz, int known, List<int[]> at) {}

    private record Look(int x, int z, int ticks, long seen) {}

    private static final Map<UUID, Passing> PASSING = new ConcurrentHashMap<>();
    private static final Map<UUID, Glimpse> GLIMPSE = new ConcurrentHashMap<>();
    private static final Map<UUID, Stars> STARS = new ConcurrentHashMap<>();
    private static final Map<UUID, Look> LOOK = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> LAST_Y = new ConcurrentHashMap<>();

    static void forget(UUID id) {
        PASSING.remove(id);
        GLIMPSE.remove(id);
        STARS.remove(id);
        LOOK.remove(id);
        LAST_Y.remove(id);
    }

    /** The End, where the trip's sites and structures are. */
    private static ServerLevel end(ServerPlayer p) {
        return p.server.getLevel(Level.END);
    }

    /** The standing wells {@code p} has been to (docs/07) and passes at virtual (x, z) (End x, z pairs, nearest first), refreshed every wellRefreshTicks. */
    static int[] passing(ServerPlayer p, LatticeTrip trip, double x, double z) {
        Passing was = PASSING.get(p.getUUID());
        long now = p.serverLevel().getGameTime();
        if (was != null && now - was.at() < LatticeSkyConfig.wellRefreshTicks() && now >= was.at()) return was.wells();
        int[] wells = look(p, trip, x, z);
        PASSING.put(p.getUUID(), new Passing(now, wells));
        return wells;
    }

    /** The wells {@link #passing} finds, looked for now. */
    public static int[] look(ServerPlayer p, LatticeTrip trip, double x, double z) {
        ServerLevel end = end(p);
        double range = LatticeSkyConfig.wellRange();
        int max = LatticeSkyConfig.maxWells();
        if (end == null || range <= 0 || max <= 0) return new int[0];
        ClusterLattice l = EndLattice.get(p.server);
        List<int[]> sites = new ArrayList<>();
        var known = TravelConfig.onlyKnown() ? io.github.rowena151.endoverhaul.first.KnownWells.of(p) : null;
        for (FirstWellSites.Site s : FirstSites.wells(l).near(x, z, range))
            if ((known == null || known.knows(s.x(), s.z())) && FirstSites.standing(l, s.ri(), s.rj()).isPresent()) sites.add(new int[] {s.x(), s.z()});
        List<int[]> out = LatticeGlimpse.passing(sites, x, z, range, Math.min(max, LatticeView.MAX_WELLS), LatticeSkyConfig.divertClear(),
                List.of(new int[] {trip.entryX(), trip.entryZ()}, new int[] {trip.targetX(), trip.targetZ()}));
        int[] flat = new int[out.size() * 2];
        for (int i = 0; i < out.size(); i++) {
            flat[2 * i] = out.get(i)[0];
            flat[2 * i + 1] = out.get(i)[1];
        }
        return flat;
    }

    /**
     * The Fixed Stars of {@code p}'s sky, three ints each (End x, z, then {@link #SHUT}, {@link #OPEN} or {@link #TOO_FAR}): the nearest to the way
     * being flown, and every one they have touched however far. The same ones the whole way: picked once per leg. Left out:
     * the one the trip is bound for, and any past the End's border. A First-sight trip is priced by its way, so it turns
     * only to a star nearer than where it is bound, as to a well. A star can be come out at once touched.
     */
    public static int[] stars(ServerPlayer p, LatticeTrip trip) {
        KnownStars known = KnownStars.of(p);
        Stars was = STARS.get(p.getUUID());
        if (was == null || was.tx() != trip.targetX() || was.tz() != trip.targetZ() || was.known() != known.stars().size()) {
            was = new Stars(trip.targetX(), trip.targetZ(), known.stars().size(), lookStars(p, trip, known));
            STARS.put(p.getUUID(), was);
        }
        boolean open = !TravelConfig.onlyKnown() && SkyRuntime.skyOpen(p), priced = FirstSightTrip.onTrip(p);
        double left = Math.hypot(trip.targetX() + 0.5 - trip.x(), trip.targetZ() + 0.5 - trip.z());
        int[] flat = new int[was.at().size() * 3];
        for (int i = 0; i < was.at().size(); i++) {
            int[] s = was.at().get(i);
            flat[3 * i] = s[0];
            flat[3 * i + 1] = s[1];
            flat[3 * i + 2] = !open && !known.knows(s[0], s[1]) ? SHUT
                    : priced && Math.hypot(s[0] + 0.5 - trip.x(), s[1] + 0.5 - trip.z()) >= left ? TOO_FAR : OPEN;
        }
        return flat;
    }

    private static List<int[]> lookStars(ServerPlayer p, LatticeTrip trip, KnownStars known) {
        double ax = trip.x(), az = trip.z();
        List<int[]> mine = new ArrayList<>(known.places());
        mine.sort(java.util.Comparator.comparingDouble(s -> Math.hypot(s[0] - ax, s[1] - az)));
        if (mine.size() > LatticeSkyConfig.maxKnownStars()) mine = new ArrayList<>(mine.subList(0, LatticeSkyConfig.maxKnownStars()));
        for (SkyLayout.Halo h : SkyLayout.halosAlong(EndLattice.get(p.server), SkyConfig.layout(), ax, az, trip.targetX(), trip.targetZ(),
                LatticeSkyConfig.starRange(), LatticeSkyConfig.maxStars()))
            if (mine.stream().noneMatch(s -> s[0] == h.x() && s[1] == h.z())) mine.add(new int[] {h.x(), h.z()});
        ServerLevel end = end(p);
        mine.removeIf(s -> {
            int[] land = KnownStars.landing(p.server, s[0], s[1]);
            return land[0] == trip.targetX() && land[1] == trip.targetZ() || end != null && !end.getWorldBorder().isWithinBounds(land[0], land[1]);
        });
        return mine.size() > LatticeView.MAX_STARS ? new ArrayList<>(mine.subList(0, LatticeView.MAX_STARS)) : mine;
    }

    /** The glimpse of where {@code p}'s trip is bound, worked out once per far end. */
    static Glimpse glimpse(ServerPlayer p, int tx, int tz) {
        Glimpse g = GLIMPSE.get(p.getUUID());
        if (g != null && g.x() == tx && g.z() == tz) return g;
        ServerLevel end = end(p);
        g = end == null ? new Glimpse(tx, tz, new byte[0], "", false) : of(end, tx, tz);
        GLIMPSE.put(p.getUUID(), g);
        return g;
    }

    /** What lies by End (tx, tz): seeded candidates, at most glimpseChecks structure starts confirmed. A miss is left out. */
    public static Glimpse of(ServerLevel end, int tx, int tz) {
        String place = "";
        ClusterLattice l = EndLattice.get(end.getServer());
        SkyLayout.Halo halo = KnownStars.landingOf(end.getServer(), tx, tz); // a trip to a Fixed Star ends on its rings, not on the land below
        try {
            var biome = end.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(tx), QuartPos.fromBlock(halo != null ? halo.y() : 64), QuartPos.fromBlock(tz),
                    end.getChunkSource().randomState().sampler());
            place = biome.unwrapKey().map(k -> k.location().toString()).orElse("");
        } catch (RuntimeException e) {
            EndOverhaul.LOGGER.debug("No biome for the Lattice glimpse at {} {}", tx, tz, e);
        }
        boolean toWell = false;
        for (FirstWellSites.Site s : FirstSites.wells(l).near(tx, tz, 8))
            if (FirstSites.standing(l, s.ri(), s.rj()).isPresent()) toWell = true;
        double range = LatticeSkyConfig.glimpseRange();
        List<LatticeGlimpse.Found> found = new ArrayList<>();
        if (range > 0) {
            if (Domains.livingAt(end, tx, tz) != null) found.add(new LatticeGlimpse.Found(LatticeGlimpse.Sign.DOMAIN, 0));
            else
                for (int k = 0; k < 4; k++) {
                    double a = k * Math.PI / 2;
                    if (Domains.livingAt(end, tx + Math.cos(a) * range, tz + Math.sin(a) * range) != null) {
                        found.add(new LatticeGlimpse.Found(LatticeGlimpse.Sign.DOMAIN, range));
                        break;
                    }
                }
            found.addAll(structures(end, tx, tz, range));
        }
        List<LatticeGlimpse.Found> signs = LatticeGlimpse.signs(found, LatticeView.MAX_SIGNS);
        byte[] out = new byte[signs.size()];
        for (int i = 0; i < out.length; i++) out[i] = (byte) signs.get(i).sign().ordinal();
        return new Glimpse(tx, tz, out, place, toWell);
    }

    private record Cand(LatticeGlimpse.Sign sign, Holder<Structure> structure, StructurePlacement placement, ChunkPos chunk, double distance) {}

    /** End Cities, Keeper's holds and quarries whose start lies within {@code range} of (tx, tz), nearest confirmed of each. */
    private static List<LatticeGlimpse.Found> structures(ServerLevel end, int tx, int tz, double range) {
        var registry = end.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var state = end.getChunkSource().getGeneratorState();
        List<Cand> cands = new ArrayList<>();
        Object[][] kinds = {{LatticeGlimpse.Sign.CITY, BuiltinStructures.END_CITY}, {LatticeGlimpse.Sign.KEEPER, KeeperDungeonStructure.KEY},
                {LatticeGlimpse.Sign.QUARRY, ObsidianQuarryStructure.KEY}};
        for (Object[] k : kinds) {
            @SuppressWarnings("unchecked")
            var holder = registry.getHolder((ResourceKey<Structure>) k[1]).orElse(null);
            if (holder == null) continue;
            for (StructurePlacement pl : state.getPlacementsForStructure(holder)) {
                if (!(pl instanceof RandomSpreadStructurePlacement spread)) continue;
                int spacing = Math.max(1, spread.spacing()), r = (int) Math.ceil(range / (spacing * 16.0)) + 1;
                int ox = tx >> 4, oz = tz >> 4;
                java.util.Set<Long> seen = new java.util.HashSet<>();
                for (int dx = -r; dx <= r; dx++)
                    for (int dz = -r; dz <= r; dz++) {
                        ChunkPos cp = spread.getPotentialStructureChunk(state.getLevelSeed(), ox + spacing * dx, oz + spacing * dz);
                        if (!seen.add(cp.toLong())) continue;
                        var at = spread.getLocatePos(cp);
                        double d = Math.hypot(at.getX() - tx, at.getZ() - tz);
                        if (d <= range && pl.isStructureChunk(state, cp.x, cp.z)) cands.add(new Cand((LatticeGlimpse.Sign) k[0], holder, pl, cp, d));
                    }
            }
        }
        cands.sort(java.util.Comparator.comparingDouble(Cand::distance));
        List<LatticeGlimpse.Found> out = new ArrayList<>();
        boolean[] got = new boolean[LatticeGlimpse.Sign.values().length];
        int checks = LatticeSkyConfig.glimpseChecks();
        for (Cand c : cands) {
            if (checks <= 0) break;
            if (got[c.sign().ordinal()]) continue;
            checks--;
            if (end.structureManager().checkStructurePresence(c.chunk(), c.structure().value(), c.placement(), false) == StructureCheckResult.START_PRESENT) {
                got[c.sign().ordinal()] = true;
                out.add(new LatticeGlimpse.Found(c.sign(), c.distance()));
            }
        }
        return out;
    }

    /**
     * Of the {@code eligible} wells seen from virtual (x, z), the ones whose figure stands clear of the bound figure
     * ({@link LatticeGlimpse#clearOf}), added to {@code out}; returns their figures' centres in the same order.
     */
    public static List<LatticeSky.Dir> pickable(List<int[]> eligible, double x, double z, int tx, int tz, LatticeSky.WellLook look, LatticeSky.Params sky,
            List<int[]> out) {
        LatticeSky.Constellation bound = LatticeSky.constellations(x, z, List.<int[]>of(new int[] {tx, tz}), 0, 0, tx, tz, true, sky).get(0);
        List<LatticeSky.Dir> dirs = new ArrayList<>();
        List<LatticeSky.Constellation> figs = LatticeSky.wells(x, z, eligible, look, sky);
        for (int k = 0; k < figs.size(); k++)
            if (LatticeGlimpse.clearOf(figs.get(k).centre(), bound.centre(), bound.radiusDegrees(), look.cone())) {
                dirs.add(figs.get(k).centre());
                out.add(eligible.get(k));
            }
        return dirs;
    }

    /** Where the Fixed Stars {@code stars} stand in the sky of a trip at virtual (x, z) bound for (tx, tz). */
    public static List<LatticeSky.Dir> starDirs(List<int[]> stars, double x, double z, int tx, int tz) {
        LatticeSky.Constellation bound = LatticeSky.constellations(x, z, List.<int[]>of(new int[] {tx, tz}), 0, 0, tx, tz, true,
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.latticeSky()).get(0);
        return LatticeSky.fixedStars(x, z, stars, bound, LatticeSkyConfig.wellLook().cone(), LatticeSkyConfig.starLook());
    }

    /** Whether {@code p}'s trip may still be turned aside. */
    static boolean canDivert(LatticeTrip trip) {
        return trip.diverts() < LatticeSkyConfig.divertsPerTrip();
    }

    /**
     * One tick of the gaze and the jump on a guided trip in flight at {@code now}: returns the well or Fixed
     * Star to turn aside to, or null. The gaze must hold on the same eligible figure for divertLookTicks (an action-bar line
     * says a jump will stop there), and the jump must be a fresh rise over the cell's floor.
     */
    static Aside divert(ServerPlayer p, LatticeTrip trip, LatticeNav.State now, int[] wells, double floorY) {
        double y = p.getY();
        Double was = LAST_Y.put(p.getUUID(), y);
        double rise = floorY + LatticeSkyConfig.divertRise();
        boolean jumped = was != null && was <= rise && y > rise;
        int[] stars = canDivert(trip) ? stars(p, trip) : new int[0];
        if (!canDivert(trip) || wells.length == 0 && stars.length == 0) {
            LOOK.remove(p.getUUID());
            return null;
        }
        List<int[]> eligible = new ArrayList<>();
        for (int i = 0; i + 1 < wells.length; i += 2)
            if (LatticeGlimpse.divertable(wells[i], wells[i + 1], now.x(), now.z(), trip.targetX(), trip.targetZ(), trip.entryX(), trip.entryZ(),
                    LatticeSkyConfig.divertClear())) eligible.add(new int[] {wells[i], wells[i + 1]});
        LatticeSky.WellLook look = LatticeSkyConfig.wellLook();
        List<int[]> pickable = new ArrayList<>();
        List<LatticeSky.Dir> dirs = pickable(eligible, now.x(), now.z(), trip.targetX(), trip.targetZ(), look,
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.latticeSky(), pickable);
        eligible = pickable;
        int wellCount = eligible.size();
        List<int[]> starAt = new ArrayList<>();
        for (int k = 0; k + 2 < stars.length; k += 3) starAt.add(new int[] {stars[k], stars[k + 1], stars[k + 2]});
        dirs.addAll(starDirs(starAt, now.x(), now.z(), trip.targetX(), trip.targetZ()));
        eligible.addAll(starAt);
        boolean[] open = new boolean[dirs.size()];
        for (int k = 0; k < open.length; k++) open[k] = k < wellCount || eligible.get(k)[2] == OPEN;
        int i = LatticeGlimpse.aimed(dirs, open, LatticeGlimpse.look(p.getYRot(), p.getXRot()), look.cone());
        long now2 = p.serverLevel().getGameTime();
        int need = LatticeSkyConfig.divertLookTicks(), grace = LatticeSkyConfig.divertGraceTicks();
        Look l = LOOK.get(p.getUUID());
        if (l != null && (now2 - l.seen() > grace || now2 < l.seen())) l = null; // the gaze left it too long ago
        if (i >= 0) {
            int[] w = eligible.get(i);
            if (l != null && (l.x() != w[0] || l.z() != w[1])) l = null; // another well: start over
            int ticks = (l == null ? 0 : l.ticks()) + 1;
            l = new Look(w[0], w[1], ticks, now2);
            LOOK.put(p.getUUID(), l);
            if (ticks >= need && (ticks - need) % 40 == 0) {
                long off = Math.round(Math.hypot(w[0] + 0.5 - now.x(), w[1] + 0.5 - now.z()) / 10.0) * 10;
                var line = i < wellCount ? net.minecraft.network.chat.Component.translatable("message.endoverhaul.lattice.divert_hint")
                        : net.minecraft.network.chat.Component.translatable("message.endoverhaul.lattice." + (w[2] == OPEN ? "star_hint" : w[2] == TOO_FAR ? "star_far" : "star_shut"),
                                String.format(java.util.Locale.ROOT, "%,d", off));
                p.displayClientMessage(line.withStyle(net.minecraft.ChatFormatting.DARK_AQUA), true);
            }
        } else if (l == null) LOOK.remove(p.getUUID());
        // A well looked at for divertLookTicks stays picked for divertGraceTicks after the gaze slips (it sweeps past fast).
        if (l != null && l.ticks() >= need && jumped) {
            int at = -1;
            for (int k = 0; k < eligible.size(); k++)
                if (eligible.get(k)[0] == l.x() && eligible.get(k)[1] == l.z() && open[k]) at = k;
            if (at >= 0) {
                LOOK.remove(p.getUUID());
                PASSING.remove(p.getUUID()); // the new far end leaves the passing wells at the next look
                if (at < wellCount) return new Aside(l.x(), l.z(), false);
                int[] land = KnownStars.landing(p.server, l.x(), l.z());
                return new Aside(land[0], land[1], true);
            }
        }
        return null;
    }
}
