package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Moths lead whoever carries a light (docs/21, Lantern Hollow). Once {@code leadMoths} of them have circled a light in a
 * hand for {@code leadAfter} ticks they stream ahead of it, shedding sparks, and wait whenever they get too far: inside a
 * Lantern Hollow to its sealed niche, then up the flue and over the land to the nearest cave of a kind the bearer has not
 * been in (the advancement "every dark room" keeps count); wild moths lead to the nearest Lantern Hollow first. Put the
 * light away and they stop.
 *
 * <p>Asked by each circling moth, tick by tick ({@code alive/MothLight}): a moth that has nowhere to lead goes on circling.
 * Server thread only.
 */
public final class MothLead {
    private MothLead() {}

    private static final ResourceLocation ROOMS = EndOverhaul.id("every_dark_room");
    /** Ticks after which a moth not heard from no longer counts. */
    private static final int LOST = 10;
    /** Blocks the flue's last point hangs over the feet of one who has climbed out, and one more. */
    private static final int OVER = 5;
    /** Blocks round a cave's middle that count as being at it. */
    private static final int AT = 40;

    /** Where they lead: point after point to the last, which is a cache to show or the way into a cave. */
    private record Way(List<Vec3> points, @Nullable CaveSites.Site cave, @Nullable BlockPos niche) {}

    private static final class Lead {
        /** The moths round this light, by entity id, and when each last asked. */
        final Map<Integer, Long> moths = new LinkedHashMap<>();
        long since, looked, tick;
        @Nullable Way way;
        int next;
    }

    private static final Map<ServerPlayer, Lead> LEADS = new WeakHashMap<>();

    /** Where {@code moth} should fly to lead {@code p}, or null while it only circles. */
    @Nullable
    public static Vec3 spot(ServerPlayer p, ChorusMoth moth) {
        if (UnderConfig.leadMoths() <= 0 || moth.fed() || moth.isLeashed()) return null; // it would snap its lead
        long now = p.level().getGameTime();
        Lead l = LEADS.computeIfAbsent(p, k -> new Lead());
        if (l.tick != now) {
            forget(l, now);
            l.tick = now;
            update(p, l, now);
        }
        l.moths.put(moth.getId(), now);
        if (l.way == null) return null;
        int j = 0;
        for (int id : l.moths.keySet()) {
            if (id == moth.getId()) break;
            j++;
        }
        return place(p, l, j, now);
    }

    /** Drops the moths not heard from; with none left, nobody leads. */
    private static void forget(Lead l, long now) {
        l.moths.values().removeIf(t -> now - t > LOST || t > now);
        if (!l.moths.isEmpty()) return;
        l.since = Math.max(l.since, now);
        l.way = null;
    }

    /** What leads {@code p} now, or null. Asked by moths that are not of the stream too, so it forgets those that left. */
    @Nullable
    private static Lead leading(ServerPlayer p) {
        Lead l = LEADS.get(p);
        if (l != null) forget(l, p.level().getGameTime());
        return l == null || l.way == null ? null : l;
    }

    /** Whether one more moth may join the light of {@code p}: while they lead, more than would circle it. */
    public static boolean joins(ServerPlayer p) {
        Lead l = leading(p);
        return l != null && l.moths.size() < UnderConfig.leadMost();
    }

    /** Whether moths are leading {@code p}, and to where; null if not. For tests and the tour. */
    @Nullable
    public static Vec3 leadsTo(ServerPlayer p) {
        Lead l = leading(p);
        return l == null ? null : l.way.points.getLast();
    }

    /** Leads {@code p} along {@code points}, whatever is there. For tests. */
    public static void lead(ServerPlayer p, List<Vec3> points) {
        Lead l = LEADS.computeIfAbsent(p, k -> new Lead());
        l.way = new Way(List.copyOf(points), null, null);
        l.next = 0;
    }

    private static void update(ServerPlayer p, Lead l, long now) {
        ServerLevel level = p.serverLevel();
        if (l.way == null) {
            if (l.moths.size() < UnderConfig.leadMoths()) l.since = Math.max(l.since, now);
            if (l.moths.size() < UnderConfig.leadMoths() || now - l.since < UnderConfig.leadAfter() || now - l.looked < 100) return;
            l.looked = now;
            l.way = plan(level, p);
            l.next = 0;
            if (l.way != null) level.playSound(null, p.blockPosition(), ModSounds.CHORUS_MOTH_LEAD.get(), SoundSource.NEUTRAL, 1, 1);
            return;
        }
        Way w = l.way;
        Vec3 at = p.position();
        CaveSites.Site in = now % 10 == 0 ? MothFlights.hollowAt(level, p.blockPosition()) : null;
        if (w.niche != null) {
            // opened, or its bearer goes for the way out instead: on to the next thing they know
            if (!marked(level, w.niche) || now % 10 == 0 && (in == null || at.y > in.top() + 1)) again(l, now);
            return;
        }
        // out on the land, by the flue (its last point hangs over the ground round its mouth) or whatever way
        if (w.cave != null && l.next < w.points.size() - 1 && (at.y > w.points.get(w.points.size() - 2).y - OVER || now % 10 == 0 && in == null)) l.next = w.points.size() - 1;
        while (l.next < w.points.size() - 1) {
            Vec3 q = w.points.get(l.next);
            if (at.y < q.y - 1.5 || Math.hypot(at.x - q.x, at.z - q.z) > 4) break;
            l.next++;
        }
        if (w.cave == null || l.next < w.points.size() - 1) return;
        double off = Math.hypot(at.x - w.cave.sx(), at.z - w.cave.sz());
        if (at.y < w.cave.top() || off > Math.max(w.cave.kind().shaftR(), w.cave.kind().mouthR()) + UnderConfig.leadThere()) return; // not from under its island
        ModAdvancements.moment(p, Moment.MOTHS_FOLLOWED);
        level.playSound(null, p.blockPosition(), ModSounds.CHORUS_MOTH_LEAD.get(), SoundSource.NEUTRAL, 1, 1.15F);
        again(l, now);
        l.since = now + UnderConfig.leadRest();
    }

    private static void again(Lead l, long now) {
        l.way = null;
        l.since = now;
        l.looked = 0;
    }

    /** What the moths know from where {@code p} stands, or null. */
    @Nullable
    private static Way plan(ServerLevel level, ServerPlayer p) {
        var lattice = EndLattice.activeOrNull();
        if (lattice == null || level.dimension() != Level.END) return null;
        CaveSites sites = CaveBiomeDensity.sites(lattice);
        BlockPos at = p.blockPosition();
        CaveSites.Site in = MothFlights.hollowAt(level, at);
        List<Vec3> points = new ArrayList<>();
        if (in != null) {
            BlockPos niche = at.getY() <= in.top() ? niche(level, in) : null;
            if (niche != null) return new Way(List.of(Vec3.atCenterOf(niche).add(Vec3.atLowerCornerOf(urn(level, niche).getOpposite().getNormal()).scale(1.7))), null, niche); // before it, not in the wall
            for (Vec3 q : MothFlights.outward(in, MothFlights.rim(level, in))) if (q.y > at.getY() + 1) points.add(q);
        }
        CaveSites.Site to = next(sites, at.getX(), at.getZ(), in, kind -> unseen(p, kind));
        if (to == null) return null;
        points.add(new Vec3(to.sx() + 0.5, to.top() + 8, to.sz() + 0.5));
        return new Way(points, to, null);
    }

    /**
     * The nearest cave to (x, z) of a kind that is {@code unseen}, or with them all seen the nearest of any; from inside the
     * hollow {@code in}, of another kind. From anywhere else an unseen Lantern Hollow comes before the rest.
     */
    @Nullable
    public static CaveSites.Site next(CaveSites sites, int x, int z, @Nullable CaveSites.Site in, Predicate<CaveSites.Kind> unseen) {
        int home = CaveBiomeDensity.kindIndex(sites, UnderBiomes.LANTERN_HOLLOW);
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Site s = sites.nearest(k, x, z, AT);
            if (s == null || s == in) continue;
            if (k != home || unseen.test(s.kind())) return null; // already at a cave: nothing to show
            in = s; // just out of a hollow
        }
        if (in == null && home >= 0 && unseen.test(sites.kinds().get(home))) {
            CaveSites.Site s = sites.nearest(home, x, z, UnderConfig.leadRange());
            if (s != null) return s;
        }
        CaveSites.Site best = null, seen = null;
        for (int k = 0; k < sites.kinds().size(); k++) {
            boolean fresh = unseen.test(sites.kinds().get(k));
            if (!fresh && best != null || in != null && k == home) continue;
            CaveSites.Site least = fresh ? best : seen;
            CaveSites.Site s = sites.nearest(k, x, z, least == null ? UnderConfig.leadRange() : (int) Math.ceil(off(least, x, z)));
            if (s == null || least != null && off(s, x, z) >= off(least, x, z)) continue;
            if (fresh) best = s;
            else seen = s;
        }
        return best != null ? best : seen;
    }

    private static double off(CaveSites.Site s, int x, int z) {
        return Math.hypot(s.x() - x, s.z() - z);
    }

    /** Whether {@code p} has yet to set foot in a cave of this kind. */
    private static boolean unseen(ServerPlayer p, CaveSites.Kind kind) {
        var rooms = p.server.getAdvancements().get(ROOMS);
        var step = rooms == null ? null : p.getAdvancements().getOrStartProgress(rooms).getCriterion(ResourceLocation.parse(kind.id()).getPath());
        return step != null && !step.isDone();
    }

    /** The mark on the hollow's niche while it is still sealed, or null. */
    @Nullable
    public static BlockPos niche(ServerLevel level, CaveSites.Site s) {
        BlockPos c = LanternHollowFeature.nichePoint(s);
        int r = LanternHollowFeature.NICHE_REACH + 1;
        for (BlockPos m : BlockPos.withinManhattan(c.above(2), r, CaveSites.Form.MAX_RISE + 2, r)) if (marked(level, m)) return m.immutable();
        return null;
    }

    /** Whether {@code p} is such a mark, with its urn still behind it. */
    private static boolean marked(ServerLevel level, BlockPos p) {
        return level.isLoaded(p) && level.getBlockState(p).is(ModChorus.PLAIN_LITTER_SET.bricks().get()) && urn(level, p) != null;
    }

    /** Which side of {@code p} an urn stands on, or null. */
    @Nullable
    private static Direction urn(ServerLevel level, BlockPos p) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(p.relative(d)).is(ModEndStone.FIRST_URN.get())) return d;
        return null;
    }

    /** Where the {@code j}th moth of the stream flies now: ahead of the bearer, weaving; round the last point once that is near. */
    private static Vec3 place(ServerPlayer p, Lead l, int j, long now) {
        Way w = l.way;
        boolean inside = l.next < w.points.size() - 1;
        Vec3 to = w.points.get(inside ? Math.min(l.next + 2, w.points.size() - 2) : l.next), from = p.getEyePosition();
        double t = now * 0.13 + j * 1.9, ahead = UnderConfig.leadAhead() * (0.55 + 0.45 * ((j * 0.382) % 1)) + 1.2 * Math.sin(now * 0.05 + j);
        if (inside) return to.add(0.5 * Math.cos(t), 0.6 * Math.sin(t * 0.7), 0.5 * Math.sin(t));
        Vec3 way = to.subtract(from);
        if (w.cave != null) way = way.multiply(1, 0, 1);
        double left = way.length();
        if (left < ahead && w.cave == null) return to.add(1.1 * Math.cos(t), 0.6 * Math.sin(t * 0.7), 1.1 * Math.sin(t));
        Vec3 dir = left < 1.0E-3 ? Vec3.ZERO : way.scale(1 / left), at = from.add(dir.scale(Math.min(ahead, left)));
        double weave = 0.9 * Math.sin(t);
        at = at.add(-dir.z * weave, 0.45 * Math.sin(t * 1.7), dir.x * weave);
        if (w.cave == null) return at;
        // over the ground there, never out of the bearer's sight below; over the void, level with them
        int x = Mth.floor(at.x), z = Mth.floor(at.z);
        int ground = p.level().hasChunk(x >> 4, z >> 4) ? SkyGround.height(p.level(), Heightmap.Types.MOTION_BLOCKING, x, z) : p.level().getMinBuildHeight();
        double y = ground <= p.level().getMinBuildHeight() ? from.y : Mth.clamp(ground + 2.2, from.y - 2, from.y + 9);
        return new Vec3(at.x, y + 0.45 * Math.sin(t * 1.7), at.z);
    }

    /** Flies {@code moth} toward {@code to}, one tick: straight, and through a corner it is caught on. */
    public static void fly(ChorusMoth moth, ServerPlayer p, Vec3 to) {
        Lead l = LEADS.get(p);
        boolean flue = l != null && l.way != null && l.next < l.way.points.size() - 1 && p.getY() > l.way.points.getFirst().y - 6;
        // (isInWall says no while noPhysics is set: asking it would switch this off inside the rock, and the moth would choke)
        moth.noPhysics = flue || !moth.level().noCollision(moth) || !moth.noPhysics && (moth.horizontalCollision || moth.verticalCollision);
        Vec3 d = to.subtract(moth.position());
        double far = d.length();
        if (far > 1.0E-3) moth.setDeltaMovement(d.scale(Math.min(far * 0.2, UnderConfig.leadSpeed() * (far > UnderConfig.leadAhead() * 1.5 ? 1.7 : 1)) / far));
        if (d.horizontalDistanceSqr() > 0.01) moth.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        if (moth.tickCount % 4 == 0 && moth.level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.END_ROD, moth.getX(), moth.getY() + 0.1, moth.getZ(), 1, 0.05, 0.05, 0.05, 0.004);
    }
}
