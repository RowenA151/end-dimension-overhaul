package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.client.PlayTour.Bot;
import io.github.rowena151.endoverhaul.config.CrystalTowerConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.gametest.TourRoute;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.worldgen.EyriePillars;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: the {@link PlayTour} scene {@code fightwhole}, a dragon's whole fight as a player on foot goes about it. Every
 * crystal that can be seen from the ground is shot; for each other one the bot walks to its tower, rides the lift, breaks
 * the crystal from the landing and climbs down again; with the last one gone it kills the dragon. Wherever it finds no way
 * it says so in the log and is set down past the spot.
 */
final class PlayWhole {
    private PlayWhole() {}

    private enum Step { OFF, PICK, SHOOT, WALK, RIDE, BREAK, DOWN, DROP, CENTRE, FIGHT, CLOSE, OVER }

    /** One lift: the cluster at its foot, the middle of its landing, and how high the feet are there. */
    private record Lift(BlockPos cluster, Vec3 landing) {}

    private record Tower(int index, CrystalTowers.Kind kind, List<Lift> lifts) {}

    private static final int SIGHT = 70;
    private static Step step = Step.OFF;
    private static int[] perch;
    private static Cluster cluster;
    private static long begun, since;
    private static Tower tower;
    private static int lift, tries, deaths, hops, hung, ledges, stood;
    /** What the bot shoots at, and what lift it rides; read by the client. */
    private static volatile Vec3 mark;
    private static volatile Lift ride;
    /** Crystals it could not shoot from the ground, and towers whose crystal it could not break at the top either. */
    private static final List<BlockPos> passed = new ArrayList<>();
    private static final List<Integer> given = new ArrayList<>();
    private static int gone;

    static void reset() {
        step = Step.OFF;
        passed.clear();
        given.clear();
        gone = 0;
        mark = null;
        ride = null;
        tower = null;
        deaths = hops = tries = hung = ledges = stood = 0;
    }

    static boolean on() {
        return step != Step.OFF;
    }

    static void start(int[] at, Cluster c) {
        perch = at;
        cluster = c;
        PlayTour.arena(at);
        step = Step.PICK;
        begun = 0;
    }

    /** After a death the bot goes on from the last ground it stood on. */
    static void back() {
        deaths++;
        PlayTour.route = null;
        PlayTour.sights.clear();
        PlayTour.stand(PlayTour.home.x, PlayTour.home.z);
        if (step == Step.CLOSE) to(Step.FIGHT, Bot.FIGHT);
        else if (step != Step.FIGHT && step != Step.OVER) to(Step.PICK, Bot.TREK);
    }

    private static void to(Step s, Bot b) {
        step = s;
        since = PlayTour.end.getGameTime();
        PlayTour.route = null;
        PlayTour.sights.clear();
        PlayTour.bot = b;
    }

    private static void say(String what) {
        PlayTour.note("WHOLE", String.format("%d s: %s", (PlayTour.end.getGameTime() - begun) / 20, what));
    }

    static void serverTick(ServerPlayer p) {
        if (!on() || PlayTour.bot == Bot.OFF || p.isDeadOrDying()) return;
        long now = PlayTour.end.getGameTime();
        if (begun == 0) {
            begun = since = now;
            say(PlayTour.near(ClusterDragon.class, perch).size() + " dragon, " + near().size() + " crystals");
        }
        if (now % 600 == 0) p.getFoodData().eat(8, 0.8F); // it carries steak
        long spent = now - since;
        // a beam it only meant to walk by has it, and holds it up there: out on the side away from the tower
        hung = PlayTour.bot == Bot.TREK && PlayTour.route == null && !p.onGround() && !p.onClimbable() && !p.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION) ? hung + 1 : 0;
        if (hung > 60) {
            EndCrystal c = near().stream().min(Comparator.comparingDouble(e -> e.position().subtract(p.position()).horizontalDistanceSqr())).orElse(null);
            Vec3 in = c == null ? new Vec3(perch[0], 0, perch[1]) : c.position();
            Vec3 off = p.position().subtract(in).multiply(1, 0, 1).normalize();
            say("caught in a beam at " + p.blockPosition().toShortString() + ": out of it");
            hung = 0;
            ride = new Lift(p.blockPosition(), p.position().subtract(off.scale(4)));
            to(Step.DROP, Bot.DROP);
            return;
        }
        switch (step) {
            case SHOOT -> {
                boolean there = near().stream().anyMatch(c -> c.position().add(0, 1, 0).equals(mark));
                if (there && spent < 300) return;
                say(there ? "gave up shooting it from the ground" : "shot a crystal from the ground");
                if (there) passed.add(BlockPos.containing(mark));
                to(Step.PICK, Bot.TREK);
            }
            case RIDE -> {
                Vec3 at = ride.landing;
                if (p.onGround() && Math.abs(p.getY() - at.y) < 1.2 && p.position().subtract(at).horizontalDistance() < 3.5) {
                    say(String.format("up lift %d of tower %d in %.1f s", lift + 1, tower.index, spent / 20.0));
                    p.fallDistance = 0;
                    tries = 0;
                    if (++lift < tower.lifts.size()) to(Step.WALK, Bot.TREK);
                    else to(Step.BREAK, Bot.MARK);
                } else if (spent > 300) {
                    say(String.format("lift %d of tower %d left it at %s", lift + 1, tower.index, p.blockPosition().toShortString()));
                    if (++tries > 2) {
                        say("carried up instead");
                        p.teleportTo(PlayTour.end, at.x, at.y, at.z, 0, 0);
                        tries = 0;
                        since = now;
                    } else to(Step.WALK, Bot.TREK);
                }
            }
            case BREAK -> {
                if (p.getY() < ride.landing.y - 6) {
                    say("knocked off tower " + tower.index + " before it broke the crystal");
                    to(Step.PICK, Bot.TREK);
                    return;
                }
                EndCrystal c = near().stream().filter(x -> towerOf(x) instanceof Tower t && t.index == tower.index).findFirst().orElse(null);
                if (c == null) {
                    say(String.format("broke the crystal of tower %d, health %.1f; %d left", tower.index, p.getHealth(), near().size()));
                    hops = 0;
                    to(Step.DOWN, Bot.TREK);
                    return;
                }
                mark = c.position().add(0, 1, 0);
                if (spent > 400) {
                    say("could not break the crystal of tower " + tower.index);
                    given.add(tower.index);
                    to(Step.DOWN, Bot.TREK);
                }
            }
            case DROP -> {
                BlockPos foot = tower == null ? ground(p.getX(), p.getZ()) : tower.lifts.get(0).cluster;
                boolean down = p.onGround() && p.getY() < foot.getY() + 12;
                stood = p.onGround() && !down && past(p.position()) ? stood + 1 : 0;
                if (stood > 20 && tower != null && ledges < 3) { // a ledge caught it on the way: on from there on foot, not over the edge
                    ledges++;
                    hops = stood = 0;
                    say("caught by a ledge at " + p.blockPosition().toShortString());
                    to(Step.DOWN, Bot.TREK);
                    return;
                }
                if (!down && spent < (p.onGround() ? 200 : 1200)) return;
                say(String.format("%s tower %d through its beam in %.1f s, health %.1f", down ? "down from" : "NO WAY down from", tower == null ? -1 : tower.index, spent / 20.0, p.getHealth()));
                if (!down) PlayTour.stand(foot.getX() + 0.5, foot.getZ() + 6.5); // set down beside it
                to(Step.PICK, Bot.TREK);
            }
            case FIGHT -> {
                List<ClusterDragon> ds = new ArrayList<>();
                PlayTour.end.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(ClusterDragon.class), Entity::isAlive, ds, 1);
                if (spent % 600 == 0 && !ds.isEmpty()) say(String.format("the dragon has %.0f of %.0f, %d deaths", ds.get(0).getHealth(), ds.get(0).getMaxHealth(), deaths));
                if (!ds.isEmpty() && spent > 100 && sits(ds.get(0))) { // left alone for a minute it lies down again: up to it
                    say("the dragon has gone back to rest; up to its perch");
                    hops = 0;
                    to(Step.CLOSE, Bot.TREK);
                    return;
                }
                // out of sight is not dead: its chunks may be away while the bot is on its way back
                gone = ds.isEmpty() && p.level() == PlayTour.end && Math.hypot(p.getX() - perch[0], p.getZ() - perch[1]) < 100 ? gone + 1 : 0;
                if (gone < 100) return;
                say("THE DRAGON IS DEAD after " + spent / 20 + " s with the towers down; " + deaths + " deaths in all");
                to(Step.OVER, Bot.WANDER);
            }
            default -> {}
        }
    }

    /** Called when the bot stands on the ground with nowhere to go. */
    static void next(ServerPlayer p) {
        if (step == Step.PICK || step == Step.CENTRE) PlayTour.home = p.position();
        switch (step) {
            case PICK -> pick(p);
            case WALK -> {
                Lift l = tower.lifts.get(lift);
                if (p.position().distanceTo(Vec3.atBottomCenterOf(l.cluster)) < 4.5) {
                    ride = l;
                    to(Step.RIDE, Bot.LIFT);
                } else walk(p, l.cluster, 3.5, lift == 0);
            }
            case DOWN -> {
                BlockPos foot = tower.lifts.get(0).cluster;
                if (p.getY() < foot.getY() + 6) {
                    say("down again from tower " + tower.index);
                    to(Step.PICK, Bot.TREK);
                    next(p);
                } else {
                    BlockPos from = TourRoute.footing(PlayTour.end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
                    var way = from == null ? null : TourRoute.find(PlayTour.end, from, foot, 6, 5);
                    if (way != null && ++hops < 4) {
                        go(way);
                        return;
                    }
                    say("no way down on foot from tower " + tower.index + (way == null && from != null ? ", nearest " + TourRoute.nearest.toShortString() : "") + (ledges > 0 ? ": carried down" : ": off through the beam"));
                    if (ledges > 0) { // no way on from the ledge that caught it: set down beside the tower
                        PlayTour.stand(foot.getX() + 0.5, foot.getZ() + 6.5);
                        to(Step.PICK, Bot.TREK);
                        return;
                    }
                    ride = tower.lifts.get(tower.lifts.size() - 1);
                    to(Step.DROP, Bot.DROP);
                }
            }
            case CLOSE -> {
                ClusterDragon d = PlayTour.near(ClusterDragon.class, perch).stream().findFirst().orElse(null);
                if (d == null || !sits(d) || d.distanceTo(p) < 10) {
                    PlayTour.home = p.position();
                    to(Step.FIGHT, Bot.FIGHT);
                } else walk(p, d.blockPosition(), 8, true);
            }
            case CENTRE -> {
                if (Math.hypot(p.getX() - perch[0], p.getZ() - perch[1]) < 60) {
                    say("the towers are down: now the dragon");
                    PlayTour.arena(perch);
                    to(Step.FIGHT, Bot.FIGHT);
                } else walk(p, ground(perch[0], perch[1]), 45, true);
            }
            default -> {}
        }
    }

    /** Whether the dragon has calmed down and sits at home, asleep or awake. */
    private static boolean sits(ClusterDragon d) {
        return d.isResting() || d.calm() && d.getPhaseManager().getCurrentPhase().isSitting();
    }

    private static void pick(ServerPlayer p) {
        List<EndCrystal> left = near();
        left.removeIf(c -> towerOf(c) instanceof Tower t ? given.contains(t.index) : passed.contains(BlockPos.containing(c.position().add(0, 1, 0))));
        if (left.isEmpty()) {
            say("no crystal left, " + near().size() + " passed over");
            hops = 0;
            to(Step.CENTRE, Bot.TREK);
            return;
        }
        left.sort(Comparator.comparingDouble(c -> c.position().subtract(p.position()).horizontalDistance()));
        for (EndCrystal c : left) {
            Vec3 at = c.position().add(0, 1, 0);
            if (at.distanceTo(p.getEyePosition()) > SIGHT || passed.contains(BlockPos.containing(at)) || !clear(p, at)) continue;
            mark = at;
            to(Step.SHOOT, Bot.MARK);
            return;
        }
        for (EndCrystal c : left) {
            Tower t = towerOf(c);
            if (t == null) {
                say("no lift to the crystal at " + c.blockPosition().toShortString());
                passed.add(BlockPos.containing(c.position().add(0, 1, 0)));
                continue;
            }
            tower = t;
            lift = tries = hops = ledges = 0;
            say(String.format("off to tower %d, a %s, %.0f away; %d crystals left", t.index, t.kind, c.position().subtract(p.position()).horizontalDistance(), near().size()));
            to(Step.WALK, Bot.TREK);
            return;
        }
    }

    /** Sets the bot on its way: straight there if it is near, else a hop nearer. With no way it is carried, and the log says so. */
    private static void walk(ServerPlayer p, BlockPos to, double reach, boolean open) {
        BlockPos from = TourRoute.footing(PlayTour.end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
        double left = Math.hypot(to.getX() + 0.5 - p.getX(), to.getZ() + 0.5 - p.getZ());
        List<Vec3> way = null;
        if (from != null && (left < 50 || !open)) way = TourRoute.find(PlayTour.end, from, to, reach, (int) Math.max(3, reach));
        double line = Math.atan2(to.getZ() - p.getZ(), to.getX() - p.getX());
        if (from != null && way == null && open && left > 20)
            for (int k = 0; k < 7 && way == null; k++) {
                double a = line + (k + 1) / 2 * (k % 2 == 0 ? -1 : 1) * 0.4, d = Math.min(36, left - 10);
                BlockPos hop = ground(p.getX() + Math.cos(a) * d, p.getZ() + Math.sin(a) * d);
                if (hop.getY() > 30) way = TourRoute.find(PlayTour.end, from, hop, 5, 4);
            }
        if (way != null && way.size() > 1 && ++hops < 30) {
            if (open) PlayTour.home = p.position();
            go(way);
            return;
        }
        say(String.format("NO WAY on foot from %s to %s%s", p.blockPosition().toShortString(), to.toShortString(), hops >= 30 ? " (goes round in circles)" : ""));
        hops = 0;
        p.fallDistance = 0;
        if (open && left > 60) PlayTour.stand(p.getX() + Math.cos(line) * 40, p.getZ() + Math.sin(line) * 40);
        else {
            BlockPos by = TourRoute.footing(PlayTour.end, to, 4);
            Vec3 at = by == null ? Vec3.atBottomCenterOf(to.above()) : Vec3.atBottomCenterOf(by);
            p.teleportTo(PlayTour.end, at.x, at.y, at.z, 0, 0);
            if (step == Step.WALK) { // the beam has it already
                ride = tower.lifts.get(lift);
                to(Step.RIDE, Bot.LIFT);
            }
        }
    }

    private static void go(List<Vec3> way) {
        PlayTour.leg = 0;
        PlayTour.sights.add(BlockPos.containing(way.get(way.size() - 1)));
        PlayTour.route = way;
    }

    private static BlockPos ground(double x, double z) {
        PlayTour.end.getChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
        return new BlockPos(Mth.floor(x), SkyGround.height(PlayTour.end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), Mth.floor(z));
    }

    private static List<EndCrystal> near() {
        return new ArrayList<>(PlayTour.near(EndCrystal.class, perch));
    }

    private static boolean clear(ServerPlayer p, Vec3 at) {
        return PlayTour.end.clip(new ClipContext(p.getEyePosition(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    private static Tower towerOf(EndCrystal c) {
        var end = PlayTour.end;
        List<DragonArena.Pillar> ps = EyriePillars.of(end.getSeed(), cluster);
        List<CrystalTowers.Kind> kinds = CrystalTowers.kinds(end.getSeed(), cluster.cell().key(), ps.stream().mapToInt(DragonArena.Pillar::height).toArray(),
                CrystalTowerConfig.keystones(), CrystalTowerConfig.ruinedShare());
        for (int i = 0; i < ps.size(); i++) {
            DragonArena.Pillar p = ps.get(i);
            int x = perch[0] + p.dx(), z = perch[1] + p.dz(), r = p.radius(), top = c.blockPosition().getY() - 1;
            if (Math.abs(c.getX() - x - 0.5) > 2 || Math.abs(c.getZ() - z - 0.5) > 2) continue;
            boolean watch = kinds.get(i) == CrystalTowers.Kind.WATCHTOWER;
            int[] f = CrystalTowers.faceTowardPerch(p.dx(), p.dz()), b = {-f[0], -f[1]};
            List<Lift> lifts = new ArrayList<>();
            Lift first = lift(x, z, f, r, kinds.get(i) == CrystalTowers.Kind.RUINED_STAIR ? r - 2 : r, top, watch);
            if (first == null) return null;
            lifts.add(first);
            if (watch) {
                Lift second = lift(x, z, b, r, r, top, false);
                if (second == null) return null;
                lifts.add(second);
            }
            return new Tower(i, kinds.get(i), lifts);
        }
        return null;
    }

    private static Lift lift(int x, int z, int[] f, int r, int aim, int top, boolean balcony) {
        int out = r + CrystalTowers.LIFT_OUT, cx = x + f[0] * out, cz = z + f[1] * out;
        int foot = TowerTour.clusterIn(PlayTour.end, cx, cz, top);
        if (foot == Integer.MIN_VALUE) return null;
        int feet = balcony ? TowerTour.balcony(PlayTour.end, x, z, f, r, foot, top) : top;
        return new Lift(new BlockPos(cx, foot, cz), new Vec3(x + 0.5 + f[0] * (aim + 1), feet, z + 0.5 + f[1] * (aim + 1)));
    }

    // ---- the client's side ----

    /** Into the beam at its foot, then forward onto the landing once over it. */
    static void ride(Minecraft mc, LocalPlayer me) {
        Lift l = ride;
        if (l == null) return;
        mc.options.keyUse.setDown(false);
        boolean over = me.getY() > l.landing.y + 0.2;
        Vec3 to = over ? l.landing : Vec3.atBottomCenterOf(l.cluster);
        if (to.subtract(me.position()).horizontalDistance() < 0.5) return;
        PlayTour.aim(me, PlayTour.yawTo(me, to), 0, 1);
        PlayTour.forward = true;
        PlayTour.jump = me.horizontalCollision && me.onGround();
    }

    /** Off the landing, through the beam and out on its far side: who leaves a beam falls slowly. */
    static void drop(Minecraft mc, LocalPlayer me) {
        Lift l = ride;
        if (l == null) return;
        mc.options.keyUse.setDown(false);
        Vec3 foot = Vec3.atBottomCenterOf(l.cluster), away = foot.subtract(l.landing).multiply(1, 0, 1).normalize();
        if (me.position().subtract(l.landing).multiply(1, 0, 1).dot(away) > 16 || me.onGround() && past(me.position())) return;
        PlayTour.aim(me, PlayTour.yawTo(me, foot.add(away.scale(20))), 0, 1);
        PlayTour.forward = true;
        PlayTour.jump = me.horizontalCollision && me.onGround();
    }

    /** Whether {@code at} is on the far side of the beam from the landing. */
    private static boolean past(Vec3 at) {
        Vec3 beam = Vec3.atBottomCenterOf(ride.cluster).subtract(ride.landing).multiply(1, 0, 1);
        return at.subtract(ride.landing).multiply(1, 0, 1).dot(beam.normalize()) > beam.length();
    }

    /** Stands and shoots at the mark. */
    static void shoot(Minecraft mc, LocalPlayer me) {
        Vec3 at = mark;
        if (at == null) return;
        for (Entity e : mc.level.entitiesForRendering()) // an arrow let go inside a crystal's box flies through it
            if (e instanceof EndCrystal c && c.distanceTo(me) < 2.8) {
                PlayTour.swing(mc, me, c);
                return;
            }
        PlayTour.shootAt(mc, me, at);
    }
}
