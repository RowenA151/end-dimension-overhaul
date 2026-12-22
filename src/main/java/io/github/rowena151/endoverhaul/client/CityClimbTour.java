package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.CityTops;
import io.github.rowena151.endoverhaul.gametest.CityLoadSmoke;
import io.github.rowena151.endoverhaul.gametest.FootPath;
import io.github.rowena151.endoverhaul.gametest.FootPath.Spot;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Dev-only: a real survival player, on real keys, climbs End Cities on foot from the ground floor to beside the altar,
 * along the way {@link FootPath} finds. Each fall, new try and arrival goes to the log. Run with {@code scripts/tour.sh cityclimb}.
 */
final class CityClimbTour {
    private CityClimbTour() {}

    /** Stops of five seconds each a climber gets. */
    private static final int STOPS = 36;

    private static Climber climber;

    static void stops(MinecraftServer server, ClusterLattice l, VisualPassTour.Sink sink) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Pre e) -> {
            if (climber != null) climber.tick();
        });
        ServerLevel end = server.getLevel(Level.END);
        List<StructureStart> all = CityLoadSmoke.laidOut(end, l, l.cluster(2, 1), 144);
        List<StructureStart> some = new ArrayList<>();
        // a small one under a fat tower, one under a slim tower, and one whose altar is a bridge or more away
        for (int kind = 0; kind < 3; kind++)
            for (StructureStart s : all) {
                var top = CityTops.find(s.getPieces());
                if (top == null || some.contains(s) || s.getPieces().stream().anyMatch(p -> p instanceof CityPiece c && c.endoverhaul$cityState() != CityState.DOMAIN)) continue;
                boolean fat = top.top().getXSpan() > 12, far = s.getPieces().size() > 40;
                if (kind == 0 ? fat && s.getPieces().size() < 25 : kind == 1 ? !fat && s.getPieces().size() < 25 : far && s.getPieces().size() < 100) {
                    some.add(s);
                    break;
                }
            }
        sink.add("cityclimb-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s", "time set noon"), 20, null);
        for (int k = 0; k < some.size(); k++) {
            StructureStart s = some.get(k);
            BoundingBox base = s.getPieces().get(0).getBoundingBox();
            BlockPos floor = new BlockPos(base.getCenter().getX(), base.minY() + 1, base.getCenter().getZ()), altar = CityTops.find(s.getPieces()).altar();
            String n = "cityclimb" + (k + 1);
            String look = "execute in minecraft:the_end run tp @s ";
            sink.add(n + "-wide", List.of(look + (altar.getX() + 45) + " " + (altar.getY() - 10) + " " + (altar.getZ() + 45) + " facing " + altar.getX() + " " + (altar.getY() - 25) + " " + altar.getZ()), 500, null);
            // its guards are another matter: this is about the way
            sink.add(n + "-foot", List.of(look + (floor.getX() + 0.5) + " " + floor.getY() + " " + (floor.getZ() + 0.5), "execute in minecraft:the_end run kill @e[type=!player]"), 60, null);
            Climber c = new Climber(n, end, altar);
            sink.add(n + "-00", List.of("execute in minecraft:the_end run kill @e[type=!player,distance=..200]", "gamemode survival @s", "effect give @s minecraft:resistance 1000 4 true"), 20,
                    () -> Minecraft.getInstance().execute(() -> climber = c));
            for (int i = 1; i <= STOPS; i++) sink.add(String.format(Locale.ROOT, "%s-%02d", n, i), List.of(), 100, null);
            sink.add(n + "-done", List.of("gamemode spectator @s"), 5, () -> Minecraft.getInstance().execute(() -> {
                c.report();
                climber = null;
                keys(false, false, false, false);
            }));
        }
    }

    private static void keys(boolean forward, boolean jump, boolean sprint, boolean sneak) {
        var o = Minecraft.getInstance().options;
        o.keyUp.setDown(forward);
        o.keyJump.setDown(jump);
        o.keySprint.setDown(sprint);
        o.keyShift.setDown(sneak);
    }

    private static final class Climber {
        final String name;
        final ServerLevel end;
        final BlockPos altar;
        volatile List<Spot> path;
        volatile boolean planning;
        int at, since, ticks, tries, falls;
        double low;
        boolean there, leapt;

        Climber(String name, ServerLevel end, BlockPos altar) {
            this.name = name;
            this.end = end;
            this.altar = altar;
        }

        void report() {
            EndOverhaul.LOGGER.info("TOUR climb {} {} the altar at {}: {} ticks, {} ways planned, {} falls, at {} of {}", name, there ? "REACHED" : "DID NOT REACH", altar.toShortString(), ticks, tries, falls, at, path == null ? -1 : path.size());
        }

        void plan(net.minecraft.world.entity.player.Player p) {
            planning = true;
            tries++;
            BlockPos from = p.blockPosition();
            end.getServer().execute(() -> {
                FootPath feet = new FootPath(end);
                Spot s = feet.standing(from, 2);
                var way = s == null ? null : feet.find(s, altar, f -> Math.abs(f.y() - altar.getY()) < 1.1 && altar.closerThan(f.block(), 2.5), 300_000);
                EndOverhaul.LOGGER.info("TOUR climb {} plans from {}: {}", name, s, way == null ? "no footing" : way.path() == null ? "no way, best " + way.best() : way.path().size() + " moves");
                path = way == null ? null : way.path();
                at = 0;
                since = 0;
                leapt = false;
                planning = false;
            });
        }

        void tick() {
            var p = Minecraft.getInstance().player;
            if (p == null || there || planning) {
                keys(false, false, false, false);
                return;
            }
            ticks++;
            if (path == null) {
                keys(false, false, false, false);
                if (p.onGround() && ticks % 40 == 1) plan(p);
                return;
            }
            Spot to = path.get(at), was = at > 0 ? path.get(at - 1) : to;
            double dx = to.x() + 0.5 - p.getX(), dz = to.z() + 0.5 - p.getZ(), off = Math.hypot(dx, dz), up = to.y() - p.getY();
            boolean still = p.getDeltaMovement().horizontalDistance() < 0.04;
            boolean ladderTop = !to.ladder() && was.ladder() && was.x() == to.x() && was.z() == to.z();
            boolean next = to.ladder() ? off < 0.45 && Math.abs(up) < 0.25 && (p.onClimbable() || p.onGround())
                    : ladderTop ? Math.abs(up) < 0.3 && off < 0.6 : p.onGround() && Math.abs(up) < 0.3 && off < 0.3;
            if (next) {
                leapt = false;
                since = 0;
                if (++at >= path.size()) {
                    there = true;
                    keys(false, false, false, false);
                    EndOverhaul.LOGGER.info("TOUR climb {} is beside the altar at {} after {} ticks", name, altar.toShortString(), ticks);
                }
                return;
            }
            if (++since > 100 || p.getY() < Math.min(was.y(), to.y()) - 1.5 && p.onGround()) {
                falls++;
                EndOverhaul.LOGGER.info("TOUR climb {} off the way at move {}: {} to {}, is at {} {} {}", name, at, was, to, String.format(Locale.ROOT, "%.2f", p.getX()), String.format(Locale.ROOT, "%.2f", p.getY()), String.format(Locale.ROOT, "%.2f", p.getZ()));
                path = null;
                ticks = ticks / 40 * 40;
                return;
            }
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            var on = p.level().getBlockState(p.blockPosition());
            boolean hangs = p.onClimbable() && on.hasProperty(LadderBlock.FACING);
            p.setXRot(up > 0.5 ? -25 : 10);
            if ((to.ladder() || ladderTop) && was.ladder() || to.ladder() && off < 0.45) { // up or down the ladder, against its wall
                if (hangs) {
                    Direction wall = on.getValue(LadderBlock.FACING).getOpposite();
                    yaw = wall.toYRot();
                } else if (to.ladder() && up > 0.2 && p.onGround()) { // its first rung is over a step
                    keys(false, true, false, false);
                    return;
                } else if (ladderTop) yaw = p.getYRot();
                p.setYRot(yaw);
                keys(up > 0 || ladderTop, false, false, up > -0.2 && up <= 0);
                return;
            }
            p.setYRot(yaw);
            double wasOff = Math.hypot(to.x() - was.x(), to.z() - was.z()), gone = wasOff - off;
            boolean leap = wasOff > 1.5, down = to.y() < was.y() - 0.4;
            if (was.ladder() && hangs) { // off a ladder's side: kept up until clear of it
                keys(true, up > -0.15, false, false);
                return;
            }
            if (p.onGround()) {
                if (leap && !leapt && gone < 0.1 && !still) { // stand first, then go
                    keys(false, false, false, true);
                    return;
                }
                boolean jump = leap ? !down && gone > 0.3 : up > 0.6 && off < 1.6;
                if (jump) leapt = true;
                keys(off > 0.12, jump, leap && wasOff > 2.3, false);
            } else keys(off > (leap ? 0.35 : 0.2), false, leap && wasOff > 2.3, false);
        }
    }
}
