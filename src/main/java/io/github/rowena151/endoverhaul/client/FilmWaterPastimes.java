package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.CubeCompany;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The pastimes of those that live in the tears, the water and the sky, the camera close by them:
 * {@code scripts/film.sh dip-<entity id>} (everything it does alone; {@code dip-giant} a giant Puffwisp), {@code pair-<entity id>} (what two of them do).
 */
final class FilmWaterPastimes {
    private FilmWaterPastimes() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static final List<String> SWIM = List.of("tideray", "bellfish", "deepwisp", "reedlance", "moonfish", "skylance", "skyray", "gloamfish");
    private static final List<String> ALL = List.of("tear_frog", "tear_cube", "tideray", "bellfish", "deepwisp", "reedlance", "moonfish", "skylance", "skyray", "gloamfish", "puffwisp", "void_mote", "lith");

    private static Mob actor, other;
    private static Vec3 begun;
    /** Where the camera hangs from what it films, or null: it keeps its place. */
    private static volatile Vec3 beside;
    private static boolean carried;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (!carried) NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> carry());
        carried = true;
        for (String id : ALL) {
            if (wanted(onlys, "dip-" + id)) dip(end, id, sink);
            if (wanted(onlys, "pair-" + id)) pair(end, id, sink);
            if (type(id) == ModSkyfish.MOONFISH.get() || type(id) == ModSkyfish.SKYRAY.get() || type(id) == ModSkyfish.SKYLANCE.get()) if (wanted(onlys, "school-" + id)) school(end, id, sink);
        }
        if (wanted(onlys, "dip-giant")) giant(end, sink);
    }

    private static boolean wanted(List<String> onlys, String name) {
        return onlys.stream().anyMatch(o -> ("film-" + name + "-").startsWith(o) || o.startsWith("film-" + name + "-"));
    }

    private static EntityType<?> type(String id) {
        return BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id));
    }

    private static Vec3 middle() {
        return new Vec3(X + 0.5, Y, Z + 0.5);
    }

    /** Client: the camera goes along with it (with the middle of the two), but does not turn with it. */
    private static void carry() {
        var mc = Minecraft.getInstance();
        Vec3 off = beside;
        if (off == null || actor == null || mc.level == null || mc.player == null || mc.level.getEntity(actor.getId()) == null) return;
        Vec3 of = mc.level.getEntity(actor.getId()).position();
        if (other != null && mc.level.getEntity(other.getId()) != null) {
            of = of.add(mc.level.getEntity(other.getId()).position()).scale(0.5);
            FilmTour.fixed = of.add(0, 0.3, 0);
        }
        Vec3 want = of.add(off), at = mc.player.position();
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(want.distanceTo(at) > 12 ? want : at.lerp(want, SWIM.contains(net.minecraft.world.entity.EntityType.getKey(actor.getType()).getPath()) ? 0.6 : 0.25));
    }

    private static void cut() {
        beside = null;
        other = null;
        FilmTour.fixed = null;
        FilmTour.cut();
    }

    private static void set(ServerLevel end, String id) {
        cut();
        FilmTour.strike(end);
        if (SWIM.contains(id)) PastimeYard.tank(type(id).create(end) instanceof WaterKin, (p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
        else PastimeYard.lay((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
    }

    private static List<String> open(double back) {
        return List.of("tick rate 20", "gamemode spectator @s", "effect give @s night_vision infinite 0 true", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 1) + " " + (Z + 0.5 - back) + " 0 0");
    }

    private static void dip(ServerLevel end, String id, VisualPassTour.Sink sink) {
        String n = "film-dip-" + id + "-";
        EntityType<?> type = type(id);
        double back = id.equals("lith") ? 11 : id.equals("void_mote") ? 2.2 : id.equals("tear_frog") || id.equals("tear_cube") ? 2.4 : 3.2;
        sink.add(n + "set", open(back), 40, () -> set(end, id));
        boolean first = true;
        for (Pastime p : Pastimes.of(type)) {
            boolean roll = first;
            first = false;
            sink.add(n + p.clip(), List.of("tick rate 10"), 45, () -> {
                if (actor != null) PastimeYard.remove(end, actor);
                other = null;
                FilmTour.fixed = null;
                actor = PastimeYard.actor(end, type, p.clip(), middle());
                begun = actor.position();
                boolean side = p.clip().startsWith("brink") || p.clip().startsWith("lip") || p.clip().startsWith("wall");
                beside = side ? new Vec3(0.35 * back, 0.1, -back) : new Vec3(-0.3 * back, id.equals("deepwisp") ? 1.2 : 0.1, -back);
                if (p.clip().equals("rim_taste")) beside = new Vec3(4.5, 1.5, -2.5); // a big one
                FilmTour.follow(actor);
                if (roll) FilmTour.roll("dip-" + id);
                Pastimes.ask(actor, p.clip());
            });
            for (int i = 0; i < 2; i++) sink.add(n + p.clip() + "-ask" + i, List.of(), 50, () -> {
                if (Pastimes.at(actor) != null) return;
                if (actor instanceof TearCube) actor.moveTo(begun.x, begun.y, begun.z, actor.getYRot(), 0); // it hops off as soon as it is there
                Pastimes.ask(actor, p.clip());
            });
            sink.add(n + p.clip() + "-2", List.of(), Math.max(20, p.ticks() - 50), () -> EndOverhaul.LOGGER.info("FILM {} {}: is at {}, {}, facing {}", id, p.clip(), Pastimes.at(actor), actor.position(), actor.getYRot()));
        }
        sink.add(n + "cut", List.of("tick rate 20", "effect clear @s"), 5, FilmWaterPastimes::cut);
    }

    /** A giant's own long idles, one after the other. */
    private static void giant(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-dip-giant-";
        sink.add(n + "set", open(15), 40, () -> set(end, "puffwisp"));
        sink.add(n + "roll", List.of("tick rate 10"), 30, () -> {
            var p = (io.github.rowena151.endoverhaul.puffwisp.Puffwisp) FilmTour.bring(end, "endoverhaul:puffwisp", ",NoAI:1b", X + 0.5, Z + 0.5, 160);
            p.makeGiant(7);
            p.moveTo(X + 0.5, Y + 5, Z + 0.5, 160, 0);
            actor = p;
            beside = new Vec3(-4, -1, -17);
            FilmTour.follow(p);
            FilmTour.roll("dip-giant");
        });
        for (String clip : List.of("giant_gather", "giant_lie_over")) sink.add(n + clip, List.of(), 340, () -> actor.setCustomName(net.minecraft.network.chat.Component.literal("anim:" + clip))); // Anims.tourPose
        sink.add(n + "cut", List.of("tick rate 20", "effect clear @s"), 5, FilmWaterPastimes::cut);
    }

    /** Two of a whole school that swims on have their game on the way. */
    @SuppressWarnings("unchecked")
    private static void school(ServerLevel end, String id, VisualPassTour.Sink sink) {
        String n = "film-school-" + id + "-";
        List<Skyfish> all = new java.util.ArrayList<>();
        sink.add(n + "set", open(7), 40, () -> {
            cut();
            FilmTour.strike(end);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 100, () -> {
            var type = (EntityType<Skyfish>) type(id);
            var species = type.create(end).species();
            all.addAll(Skyfish.place(end, type, species, middle().add(0, 30, 0), 8));
            all.forEach(Mob::setPersistenceRequired);
            actor = all.get(1);
            other = all.get(3);
            beside = new Vec3(-1, 2.2, -6);
            FilmTour.follow(actor);
            FilmTour.roll("school-" + id);
        });
        for (int i = 0; i < 7; i++) sink.add(n + "ask" + i, List.of(), 45, () -> {
            if (!Encounters.busy((PathfinderMob) actor)) Encounters.ask((PathfinderMob) actor, "trail", other);
            EndOverhaul.LOGGER.info("FILM school {}: {} apart, {} and {} from their places", id, actor.distanceTo(other), ((Skyfish) actor).astray(), ((Skyfish) other).astray());
        });
        sink.add(n + "cut", List.of("tick rate 20", "effect clear @s"), 5, () -> {
            cut();
            all.forEach(net.minecraft.world.entity.Entity::discard);
        });
    }

    private static void pair(ServerLevel end, String id, VisualPassTour.Sink sink) {
        String n = "film-pair-" + id + "-";
        List<String> games = switch (id) {
            case "tear_frog" -> List.of("wrestle", "bench");
            case "tear_cube" -> List.of("press");
            case "puffwisp" -> List.of("round");
            case "deepwisp" -> List.of("beats");
            case "void_mote", "lith" -> List.of();
            default -> List.of("trail");
        };
        if (games.isEmpty()) return;
        boolean swims = SWIM.contains(id);
        double back = swims || id.equals("puffwisp") ? 5 : 2.8;
        sink.add(n + "set", open(back), 40, () -> set(end, id));
        for (String game : games) {
            sink.add(n + game, List.of("tick rate 10"), 30, () -> {
                FilmTour.strike(end);
                actor = PastimeYard.actor(end, type(id), "", middle().add(-1.2, 0, 0));
                other = PastimeYard.actor(end, type(id), "", middle().add(1.4, 0, id.equals("tear_cube") ? 0 : 1));
                beside = new Vec3(0, swims ? 1.6 : 0.4, -back);
                FilmTour.follow(actor);
                if (game.equals(games.getFirst())) FilmTour.roll("pair-" + id);
            });
            for (int i = 0; i < 8; i++) sink.add(n + game + "-ask" + i, List.of(), 45, () -> {
                if (actor instanceof TearCube c) {
                    if (!c.company().busy()) c.company().meet((TearCube) other, CubeCompany.Way.PRESS);
                } else if (!Encounters.busy((PathfinderMob) actor)) Encounters.ask((PathfinderMob) actor, game, (net.minecraft.world.entity.LivingEntity) other);
                EndOverhaul.LOGGER.info("FILM pair {} {}: {} {}, {} {}", id, game, actor.position(), actor.getYRot(), other.position(), other.getYRot());
            });
        }
        sink.add(n + "cut", List.of("tick rate 20", "effect clear @s"), 5, FilmWaterPastimes::cut);
    }
}
