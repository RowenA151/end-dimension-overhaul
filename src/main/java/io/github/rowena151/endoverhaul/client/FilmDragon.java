package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev only: films a big dragon through every change of state it has, the same way each time, so two versions of its model
 * and motion can be laid side by side (scripts/film.sh sovereign, or ragwing). The dragon is led along a set path; the
 * phases it is put in are the game's own, so its client picks and blends its poses as it would in a fight.
 */
final class FilmDragon {
    private FilmDragon() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    /** Where it lands, and where the camera stands: far enough to see both wings. */
    private static final Vec3 PERCH = new Vec3(X + 0.5, Y, Z + 14.5);
    /** The path, in ticks: circling, a pass, the way in, down, on the ground (awake, asleep, awake), its voice and breath, up again and off. */
    private static final int CIRCLE = 150, PASS = 240, APPROACH = 330, DOWN = 385, ASLEEP = 640, AWAKE = 800, SIT = 890, ROAR = 940, BREATHE = 1015, SIT_AGAIN = 1100, UP = 1160, END = 1280;

    private static ClusterDragon star;
    private static int t;
    private static boolean registered;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.stream().anyMatch(o -> "film-sovereign-".startsWith(o))) reel(end, "sovereign", false, sink);
        if (onlys.stream().anyMatch(o -> "film-ragwing-".startsWith(o))) reel(end, "ragwing", true, sink);
    }

    private static void reel(ServerLevel end, String name, boolean wild, VisualPassTour.Sink sink) {
        String n = "film-" + name;
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 4) + " " + (Z - 1.5) + " 0 0"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 34, Y - 2, Z - 22, X + 34, Y + 40, Z + 50))
                end.setBlock(p, p.getY() < Y ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        });
        sink.add(n + "-roll", List.of("tick rate 5"), 20, () -> {
            star = (ClusterDragon) FilmTour.bring(end, "endoverhaul:cluster_dragon", ",Cell:" + (wild ? "123456789L,Wild:1" : "987654321L") + ",AgeStep:-1", PERCH.x, PERCH.z, 0);
            star.setSilent(true);
            star.setFightOrigin(BlockPos.containing(PERCH));
            t = 0;
            lead();
            FilmTour.follow(star);
            FilmTour.ease = 0.2;
            if (!registered) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
                if (e.getLevel() == star.level() && !star.isRemoved()) lead();
            });
            registered = true;
        });
        sink.add(n + "-play", List.of(), END - 20, () -> FilmTour.roll(name));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.ease = 0.08;
            FilmTour.cut();
            star.discard();
        });
    }

    /** Puts the dragon where the path has it this tick. */
    private static void lead() {
        t++;
        Vec3 here = path(t), next = path(t + 1);
        Vec3 step = next.subtract(here);
        boolean moves = step.horizontalDistance() > 0.03 && t < APPROACH || t > SIT_AGAIN + 25;
        // the dragon flies toward (sin yaw, -cos yaw); on the ground it faces a little past the camera
        float yaw = moves ? (float) (Mth.atan2(step.x, -step.z) * Mth.RAD_TO_DEG) : 48;
        float now = star.getYRot();
        star.setYRot(t < 3 ? yaw : now + Mth.clamp(Mth.wrapDegrees(yaw - now), -6, 6));
        star.setDeltaMovement(Vec3.ZERO);
        star.setPos(here);
        var phases = star.getPhaseManager();
        EnderDragonPhase<?> want = t < CIRCLE ? EnderDragonPhase.HOLDING_PATTERN : t < PASS ? EnderDragonPhase.STRAFE_PLAYER : t < APPROACH ? EnderDragonPhase.LANDING_APPROACH
                : t < DOWN ? EnderDragonPhase.LANDING : t < SIT ? EnderDragonPhase.SITTING_SCANNING : t < ROAR ? EnderDragonPhase.SITTING_ATTACKING
                : t < BREATHE ? EnderDragonPhase.SITTING_FLAMING : t < SIT_AGAIN ? EnderDragonPhase.SITTING_SCANNING : t < UP ? EnderDragonPhase.TAKEOFF : EnderDragonPhase.HOLDING_PATTERN;
        if (phases.getCurrentPhase().getPhase() != want) phases.setPhase(want);
        if (t > APPROACH && t < SIT_AGAIN) {
            if (t == ASLEEP) star.restNow();
            else if (t < ASLEEP || t >= AWAKE) star.stirNow(40);
        }
        switch (t) {
            case CIRCLE - 40, BREATHE + 10 -> star.playAction("hurt");
            case PASS - 50 -> star.playAction("spit");
            case DOWN + 70 -> star.playAction("notice");
            case DOWN + 120 -> star.playAction("yawn");
            case BREATHE + 25 -> star.playAction("stagger");
            default -> {}
        }
    }

    private static Vec3 path(int at) {
        double r = 20, w = 0.036;
        if (at < CIRCLE) return PERCH.add(r * Math.cos(w * at), 15 + 3 * Math.sin(at * 0.05), r * Math.sin(w * at));
        Vec3 left = PERCH.add(r * Math.cos(w * CIRCLE), 15 + 3 * Math.sin(CIRCLE * 0.05), r * Math.sin(w * CIRCLE));
        double u;
        if (at < PASS) { // down and across, low in front of the camera, and up again at the far side
            u = (at - CIRCLE) / (double) (PASS - CIRCLE);
            return curve(left, left.add(6, -4, 28), new Vec3(X - 34, Y + 7, Z + 30), new Vec3(X - 26, Y + 13, Z + 24), u);
        }
        Vec3 far = new Vec3(X - 26, Y + 13, Z + 24), over = PERCH.add(0, 9, 0);
        if (at < APPROACH) return curve(far, far.add(3, 4, -12), over.add(-10, 5, 6), over, 1 - Math.pow(1 - (at - PASS) / (double) (APPROACH - PASS), 1.6));
        if (at < DOWN) {
            u = Math.min(1, (at - APPROACH) / 24.0);
            return over.lerp(PERCH, u * u * (3 - 2 * u));
        }
        if (at < SIT_AGAIN + 11) return PERCH;
        u = (at - SIT_AGAIN - 11) / (double) (END - SIT_AGAIN - 11);
        return curve(PERCH, PERCH.add(2, 16, -10), PERCH.add(26, 18, -14), PERCH.add(30, 22, 34), Math.pow(u, 1.25));
    }

    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double u) {
        double v = 1 - u;
        return a.scale(v * v * v).add(b.scale(3 * v * v * u)).add(c.scale(3 * v * u * u)).add(d.scale(u * u * u));
    }
}
