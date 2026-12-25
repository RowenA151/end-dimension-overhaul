package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import io.github.rowena151.endoverhaul.config.SkyMeetingsConfig;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One school of skyfish: a point that swims a loop of its own patch of air, which every member keeps station on. It
 * turns away from islands ahead, hurries along its own way for a few seconds beside a player who glides with it, and scatters from what skyfish
 * flee. Server only and never saved: it is made again from its members' homes. Moved once a tick by whichever member
 * ticks first.
 */
final class School {
    /** Directions tried, in turn, when something solid is ahead: straight on, over, then round and under. */
    private static final double[][] TURNS = {{0, 0}, {0, 0.9}, {0.9, 0.3}, {-0.9, 0.3}, {1.7, 0.4}, {-1.7, 0.4}, {0, -0.9}, {Math.PI, 0.3}};

    /** Seconds ahead on its loop that a school aims. */
    private static final double LEAD = 4;

    private SkyHome home;
    final Skyfish.Species species;
    private final double phase;
    private final List<Skyfish> members = new ArrayList<>();
    private Vec3 point, heading;
    private long ticked = Long.MIN_VALUE, scaredUntil = Long.MIN_VALUE, daresAt = Long.MIN_VALUE;
    @Nullable
    private Vec3 threat;
    @Nullable
    private ServerPlayer glider;
    /** Skylances that turned on whoever struck one of them; null while they are at peace. */
    @Nullable
    private Lances lances;
    private double speed;
    private int nextSlot;
    /** Seconds of its loop swum so far: it goes by faster while it hurries. */
    private double swum;
    /** Since when it has had company (in ticks of the world), and when it next takes an interest in any. */
    private long companySince = Long.MIN_VALUE, companyFrom = Long.MIN_VALUE;
    /** Its migration (null: it has none and keeps to its patch): the route, the leg it is on, how far it is (legs, then share of this one) and its own pace. */
    @Nullable
    private Migrations.Track track;
    private MigrationRoute leg;
    private double gone, pace;
    /** How far off its route's middle it swims, beside a glider there. */
    private Vec3 aside = Vec3.ZERO;
    /** Where its point has been, a spot every {@link #STEP} blocks, the newest at {@link #head}: its fish follow it, so a turn runs through them from the front to the tips. */
    private final Vec3[] trail = new Vec3[(int) (TRAIL / STEP)];
    private int head = -1, trailed;
    private static final double STEP = 0.5, TRAIL = 40;
    /** How wide its wedge is spread: 1, or down to {@link #CLOSED} where the way between islands is too narrow for it. */
    private double open = 1;
    private boolean narrow;
    private static final double CLOSED = 0.4;

    /** The giant Puffwisp it hides under, and until when; the Lith before whose bow it plays, and from when it would again. */
    @Nullable
    private Puffwisp shelter;
    private long shelterUntil = Long.MIN_VALUE, shelterSince, shelterFrom = Long.MIN_VALUE, bowFrom = Long.MIN_VALUE;
    @Nullable
    private BowPlay bow;
    /** Whether what it last scattered from is worth hiding from. */
    private boolean hides;

    School(SkyHome home, Skyfish.Species species, Vec3 at, double phase) {
        this.home = home;
        this.species = species;
        this.point = at;
        this.phase = phase;
        this.swum = phase * 100;
        this.heading = new Vec3(Math.cos(phase), 0, Math.sin(phase));
        this.speed = species.speed();
    }

    /** A school on its migration, {@code at} along {@code track}; null if that leg is not known yet. */
    @Nullable
    static School migrating(Skyfish.Species species, Migrations.Track track, double at, double pace) {
        MigrationRoute leg = track.leg((long) Math.floor(at));
        if (leg == null) return null;
        Vec3 p = Migrations.vec(leg.point(at - Math.floor(at)));
        School s = new School(patch(p), species, p, 0);
        s.track = track;
        s.leg = leg;
        s.gone = at;
        s.pace = s.speed = pace;
        s.heading = Migrations.vec(leg.heading(at - Math.floor(at)));
        return s;
    }

    /** What a migrating school keeps to when it scatters: the air right round it. */
    private static SkyHome patch(Vec3 p) {
        return SkyHome.at(p, 16, 10);
    }

    boolean migrates() {
        return track != null;
    }

    /** The patch of air it keeps to; a migrating school's goes along with it. */
    SkyHome home() {
        return home;
    }

    /** The spot {@code off} the school's point: x back along the way it came, y up, z to the side of the way it swam there. */
    Vec3 place(Vec3 off) {
        Vec3 way = way(off.x), at = past(off.x);
        double flat = Math.max(1e-4, way.horizontalDistance()), side = off.z * open / flat;
        return at.add(-way.z * side, off.y, way.x * side);
    }

    /** The way its point swam {@code back} blocks ago, one long. */
    Vec3 way(double back) {
        if (back <= 0 || trailed == 0) return heading;
        Vec3 way = past(back - 1.5).subtract(past(back + 1.5));
        return way.lengthSqr() < 1e-4 ? heading : way.normalize();
    }

    /** Where its point was {@code back} blocks ago (less than none: where it is going). */
    private Vec3 past(double back) {
        if (back <= 0 || trailed == 0) return point.subtract(heading.scale(back));
        double since = point.distanceTo(trail[head]);
        if (back <= since) return point.lerp(trail[head], back / since);
        double at = (back - since) / STEP;
        int i = (int) at;
        if (i + 1 < trailed) return spot(i).lerp(spot(i + 1), at - i);
        // It has not come that far yet: straight on back.
        Vec3 last = spot(trailed - 1), way = trailed > 1 ? spot(trailed - 2).subtract(last).normalize() : heading;
        return last.subtract(way.scale((at - (trailed - 1)) * STEP));
    }

    private Vec3 spot(int i) {
        return trail[Math.floorMod(head - i, trail.length)];
    }

    /** Remembers where the point has come. */
    private void leaveTrail() {
        if (trailed == 0) mark(point);
        for (double d = point.distanceTo(trail[head]); d >= STEP; d -= STEP) mark(trail[head].lerp(point, STEP / d));
        if (species == Skyfish.Species.SKYRAY) open = Mth.lerp(0.06, open, narrow ? CLOSED : 1);
    }

    private void mark(Vec3 p) {
        head = (head + 1) % trail.length;
        trail[head] = p;
        trailed = Math.min(trailed + 1, trail.length);
    }

    /** Takes {@code f} in; returns its place in the school. */
    int join(Skyfish f) {
        members.add(f);
        return nextSlot++;
    }

    void leave(Skyfish f) {
        members.remove(f);
    }

    /** Closes up over the places of those it lost, so its wedge has no holes. */
    private void closeUp() {
        if (nextSlot == members.size()) return;
        nextSlot = 0;
        for (Skyfish f : members) f.takePlace(nextSlot++);
    }

    /** Whether two of it are at a game now. */
    boolean plays() {
        for (Skyfish f : members) if (f.company().along()) return true;
        return false;
    }

    int size() {
        return members.size();
    }

    Vec3 point() {
        return point;
    }

    /** The way it swims, one long. */
    Vec3 heading() {
        return heading;
    }

    double speed() {
        return speed;
    }

    boolean scared(long now) {
        return now < scaredUntil;
    }

    /** What it last scattered from; null if nothing yet. */
    @Nullable
    Vec3 threat() {
        return threat;
    }

    @Nullable
    Puffwisp shelter() {
        return shelter;
    }

    String hideForTests(long now) {
        return "scared for " + (scaredUntil - now) + " from " + threat + ", its point " + point + ", hides for " + (shelterUntil - now) + " at " + (shelter == null ? null : shelter.position());
    }

    /** Whether it plays before a Lith's bow now. */
    boolean atBow() {
        return bow != null;
    }

    /** Moonfish with something after them make for a giant Puffwisp, and stay under it until it is quiet again. */
    private void seekShelter(ServerLevel level, long now) {
        if (scared(now)) shelterUntil = scaredUntil + SkyMeetingsConfig.shelterTicks();
        if (shelter != null) {
            if (now < shelterUntil && now - shelterSince < SkyMeetingsConfig.shelterMost() && shelter.isAlive()) return;
            shelterFrom = now + SkyMeetingsConfig.shelterRest();
            shelter = null;
            // it forms up again where they are, and swims home from there
            point = members.stream().map(Skyfish::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / Math.max(1, members.size()));
            trailed = 0;
            return;
        }
        double r = SkyMeetingsConfig.shelterRange();
        if (r <= 0 || species != Skyfish.Species.MOONFISH || track != null || !hides || !scared(now) || now < shelterFrom) return;
        for (Puffwisp w : level.getEntitiesOfClass(Puffwisp.class, AABB.ofSize(point, r * 2, r * 2, r * 2), w -> w.isAlive() && w.giant() && w.distanceToSqr(point) <= r * r))
            if (shelter == null || w.distanceToSqr(point) < shelter.distanceToSqr(point)) shelter = w;
        shelterSince = now;
    }

    /** Skyrays with a Lith going by come and play before its bow. */
    private void seekBow(ServerLevel level, long now) {
        if (bow != null) {
            if (!scared(now) && bow.goesOn(now) && lances == null) return;
            bowFrom = now + (bow.played() ? SkyMeetingsConfig.bowRest() : 100); // one that lay at a shore: it looks again in a while
            bow = null;
        } else if (species == Skyfish.Species.SKYRAY && track == null && lances == null && glider == null && now >= bowFrom && !scared(now) && members.stream().noneMatch(f -> f.isPersistenceRequired() || f.hasCustomName())) {
            bow = BowPlay.find(level, point, now);
            if (bow == null) bowFrom = now + 60;
        }
    }

    void scare(Vec3 from, long now) {
        if (lances != null) {
            lances.end();
            daresAt = now + FightBackConfig.skylanceCooldown();
        }
        lances = null;
        threat = from;
        hides = true;
        scaredUntil = now + SkyFlyersConfig.scatterTicks();
    }

    /** One of them was struck by {@code by}: do they turn on them? They do if they are enough, and at home here. */
    boolean turnOn(Skyfish struck, LivingEntity by, long now) {
        if (lances != null) return lances.struck(struck, by);
        if (track != null || now < daresAt || !Lances.dare(this, struck, by)) return false;
        lances = new Lances(this, by, now);
        scaredUntil = Long.MIN_VALUE;
        return true;
    }

    @Nullable
    Lances lances() {
        return lances;
    }

    List<Skyfish> members() {
        return members;
    }

    void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (ticked == now) return;
        ticked = now;
        if (lances != null && !lances.tick(now)) scare(lances.foe.position(), now); // they have had their say
        if (now % 10 == Math.floorMod(hashCode(), 10)) {
            look(level, now);
            seekShelter(level, now);
            seekBow(level, now);
            closeUp();
            // Whether its wings fit through what lies ahead (a wedge is some two dozen blocks wide).
            if (species == Skyfish.Species.SKYRAY) {
                double half = Math.max(1.5, members.size() / 2 * SkyFlyersConfig.skyraySpacing());
                Vec3 ahead = point.add(heading.scale(7));
                AABB wings = AABB.ofSize(ahead, 2 + Math.abs(heading.z) * half * 2, 3, 2 + Math.abs(heading.x) * half * 2);
                narrow = level.hasChunksAt(BlockPos.containing(wings.getMinPosition()), BlockPos.containing(wings.getMaxPosition())) && !SkySpawner.clear(level, wings);
            }
            if (track == null && shelter == null && !clear(level, heading)) turn(level);
        }
        if (track != null) {
            migrate(level);
            leaveTrail();
            return;
        }
        if (shelter != null) { // it is where its fish are, and looks out from there
            point = shelter.position();
            trailed = 0;
            return;
        }
        Vec3 want;
        double fast = species.speed();
        // It keeps to its own way whoever is by (Rowen 2026-12-22): a glider who flies with it only makes it hurry, for a while.
        double hurry = company(now, glider != null) ? Mth.clamp(glider.getKnownMovement().length(), fast, Math.max(fast, SkyFlyersConfig.companySpeed())) / fast : 1;
        fast *= hurry;
        // Where its loop will be in LEAD seconds: it swims just fast enough to be there then.
        swum += hurry / 20;
        want = home.loop(swum + LEAD * Math.sqrt(hurry), species.spawns().lap(), phase).subtract(point);
        if (hurry <= 1) fast *= Mth.clamp(want.length() / (LEAD * 20 * fast), 0.5, 1.6);
        Vec3 spot = bow == null ? null : bow.spot(now);
        if (spot != null) {
            Vec3 to = spot.subtract(point);
            speed = Mth.lerp(0.1, speed, Mth.clamp(to.length() * 0.1, species.speed(), Math.max(species.speed(), SkyMeetingsConfig.bowSpeed())));
            if (to.lengthSqr() > 1) heading = heading.lerp(to.normalize(), 0.12).normalize();
        } else {
            speed = Mth.lerp(0.1, speed, fast);
            if (want.lengthSqr() > 1) heading = heading.lerp(want.normalize(), Math.min(0.2, 0.05 * hurry)).normalize();
        }
        Vec3 next = point.add(heading.scale(speed));
        // It never leads its fish into a wall or out of the loaded sky.
        if (level.isPositionEntityTicking(BlockPos.containing(next)) && SkySpawner.clear(level, AABB.ofSize(next, 1, 1, 1))) point = next;
        else turn(level);
        leaveTrail();
    }

    /** Whether it hurries along with a glider now: for {@code companyTicks}, and then not for {@code companyRest}. */
    boolean company(long now, boolean with) {
        if (!with) {
            companySince = Long.MIN_VALUE; // whoever comes next is new company
            return false;
        }
        if (now < companyFrom) return false;
        if (companySince == Long.MIN_VALUE) companySince = now;
        if (now - companySince < SkyFlyersConfig.companyTicks()) return true;
        companySince = Long.MIN_VALUE;
        companyFrom = now + SkyFlyersConfig.companyRest();
        return false;
    }

    /** On along its route: at its own pace, or beside a player gliding the same way. */
    private void migrate(ServerLevel level) {
        double here = gone - Math.floor(gone), fast = pace;
        Vec3 off = Vec3.ZERO;
        if (glider != null) {
            MigrationRoute.Near n = leg.near(glider.getX(), glider.getY(), glider.getZ());
            double ahead = n.along() - here;
            if (leg.closed()) ahead -= Math.rint(ahead);
            // Its point ahead of them by the depth of the skein behind it, so they fly in its midst and see it.
            fast = Mth.clamp(glider.getKnownMovement().dot(heading) + (ahead * leg.length() + species.lead) * 0.08, pace * 0.6, SkyFlyersConfig.escortSpeed());
            off = glider.position().subtract(Migrations.vec(leg.point(n.along())));
            if (off.length() > 5) off = off.normalize().scale(5);
        }
        speed = Mth.lerp(0.1, speed, fast);
        aside = aside.lerp(off, 0.06);
        double to = gone + speed / leg.length();
        MigrationRoute on = leg;
        if (Math.floor(to) > Math.floor(gone)) {
            long next = (long) Math.floor(to);
            on = track.leg(next);
            if (on == null) {
                speed = 0; // it circles where it is until the way on is known
                if (track.ends(next)) end();
                return;
            }
        }
        double share = to - Math.floor(to);
        Vec3 next = Migrations.vec(on.point(share)).add(aside);
        if (!level.isPositionEntityTicking(BlockPos.containing(next))) {
            end();
            return;
        }
        leg = on;
        gone = to;
        point = next;
        heading = Migrations.vec(on.heading(share));
        home = patch(point);
    }

    /** Its journey is over: the fish are let go. */
    private void end() {
        List<Skyfish> all = List.copyOf(members);
        members.clear();
        all.forEach(Skyfish::letGo);
    }

    /** Whether the way ahead along {@code dir} is open for the whole school. */
    private boolean clear(ServerLevel level, Vec3 dir) {
        for (int i = 3; i <= 9; i += 3) {
            Vec3 at = point.add(dir.scale(i));
            if (!level.isPositionEntityTicking(BlockPos.containing(at))) return false;
            if (!SkySpawner.clear(level, AABB.ofSize(at, 4, 3, 4))) return false;
        }
        return true;
    }

    private void turn(ServerLevel level) {
        double yaw = Math.atan2(heading.z, heading.x);
        for (double[] t : TURNS) {
            double c = Math.cos(t[1]);
            Vec3 dir = new Vec3(Math.cos(yaw + t[0]) * c, Math.sin(t[1]), Math.sin(yaw + t[0]) * c);
            if (!clear(level, dir)) continue;
            heading = dir;
            return;
        }
        heading = heading.scale(-1);
    }

    /** Whether {@code p} is one to swim with: gliding, or for Gloamfish in the air at all. */
    private boolean aloft(ServerPlayer p) {
        return p.isFallFlying() || species == Skyfish.Species.GLOAMFISH && Slipstream.falling(p);
    }

    /** Whether a glider is where this school swims: in its patch, or by its route. */
    private boolean reaches(ServerPlayer p) {
        if (track == null) return home.out(p.position()) <= 1.2 && (p.getKnownMovement().dot(heading) > 0 || species == Skyfish.Species.GLOAMFISH);
        return leg.near(p.getX(), p.getY(), p.getZ()).distance() <= 16 && p.getKnownMovement().dot(heading) > 0;
    }

    private void look(ServerLevel level, long now) {
        members.removeIf(f -> f.isRemoved() || !f.isAlive());
        int flee = SkyFlyersConfig.fleeRange();
        if (flee > 0) {
            LivingEntity from = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(point, flee * 2, flee * 2, flee * 2),
                    e -> e.isAlive() && e.getType().is(Skyfish.FLEE) && e.getBoundingBox().distanceToSqr(point) <= (double) flee * flee)) {
                boolean plays = e instanceof io.github.rowena151.endoverhaul.entity.Wyrm; // a Wyrm only plays at hunting them
                if (from == null || !plays) from = e;
                if (!plays) break;
            }
            if (from != null) {
                scare(from.position(), now);
                hides = !(from instanceof io.github.rowena151.endoverhaul.entity.Wyrm);
            }
        }
        glider = null;
        int range = SkyFlyersConfig.escortRange();
        if (range <= 0 || scared(now)) return;
        double best = (double) range * range;
        for (ServerPlayer p : level.players()) {
            double d = p.position().distanceToSqr(point);
            if (d < best && aloft(p) && !p.isSpectator() && reaches(p)) {
                glider = p;
                best = d;
            }
        }
    }
}
