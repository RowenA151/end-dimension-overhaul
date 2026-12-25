package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The great ones' pastimes, which want more room than the {@link PastimeYard} and somebody to hold them there:
 * {@code scripts/film.sh great-eyas} and so on ({@link #stops}); {@code great-eyas+mote_bat} films only that one.
 */
final class FilmGreatPastimes {
    private FilmGreatPastimes() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static Mob actor;
    /** Where the camera hangs from what it films, or null: it keeps its place. */
    private static volatile Vec3 beside;
    /** Whether it goes round to its face once it is at it: for what it walks to a place for. */
    private static volatile boolean round;
    private static boolean carried;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (!carried) NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> carry());
        carried = true;
        if (wanted(onlys, "eyas")) eyas(end, sink);
        if (wanted(onlys, "eyasyard")) eyasYard(end, sink);
        for (Big b : BIG) if (wanted(onlys, b.name)) big(end, b, sink);
        if (wanted(onlys, "tail")) tail(end, sink);
        if (wanted(onlys, "bows")) bows(end, sink);
        for (Swimmer w : SWIMMERS) if (wanted(onlys, w.name)) swimmer(end, w, sink);
    }

    /** Client: the camera goes along with it, but does not turn with it. */
    private static void carry() {
        var mc = Minecraft.getInstance();
        if (round && actor != null && Pastimes.doing(actor) != null) { // it has come to its place: from in front of its shoulder
            round = false;
            beside = Vec3.directionFromRotation(0, actor.yBodyRot + 62).scale(2.7).add(0, -0.1, 0);
        }
        Vec3 off = beside;
        if (off == null || actor == null || mc.level == null || mc.player == null || mc.level.getEntity(actor.getId()) == null) return;
        Vec3 want = mc.level.getEntity(actor.getId()).position().add(off), at = mc.player.position();
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(want.distanceTo(at) > 12 ? want : at.lerp(want, 0.35));
    }

    private static void cut() {
        beside = null;
        FilmTour.fixed = null;
        FilmTour.cut();
    }

    private static boolean wanted(List<String> onlys, String name) {
        return onlys.stream().anyMatch(o -> o.startsWith("film-great-" + name + "-"));
    }

    private static void yard(ServerLevel end) {
        FilmTour.cut();
        FilmTour.strike(end);
        PastimeYard.lay((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
    }

    private static YoungDragon young(ServerLevel end, double x, double z, float yaw) {
        var d = (YoungDragon) FilmTour.bring(end, "endoverhaul:young_dragon", ",CalmUntil:999999999L", x, z, yaw);
        d.settle(BlockPos.containing(X, Y, Z), 0);
        d.sit(9000);
        return d;
    }

    private static List<Pastime> all(String id) {
        return Pastimes.of(BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id)));
    }

    private static void say(String what) {
        EndOverhaul.LOGGER.info("FILM great {}: is at {}, {}, facing {}", what, Pastimes.at(actor), actor.position(), actor.getYRot());
    }

    private static void eyas(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-great-eyas-";
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X - 1.2) + " " + (Y + 0.1) + " " + (Z - 2.6) + " 0 0"), 40, () -> yard(end));
        boolean first = true;
        for (Pastime p : all("young_dragon")) {
            boolean roll = first, two = p.clip().equals("box_play");
            if (p.clip().equals("ambush_play")) continue; // with a grown one: great-tail
            first = false;
            sink.add(n + p.clip(), List.of("tick rate 10"), 45, () -> {
                beside = p.clip().contains("brink") || p.clip().contains("leap") ? new Vec3(0.9, -0.3, -3) : new Vec3(-0.9, -0.3, -2.5);
                round = java.util.Set.of("brink_peek", "bough_gnaw", "leap_practise").contains(p.clip());
                FilmTour.strike(end);
                actor = young(end, X + 0.5, Z + 1.5, 160);
                if (two) young(end, X + 2.8, Z + 2.2, 100);
                FilmTour.follow(actor);
                if (roll) FilmTour.roll("great-eyas");
            });
            sink.add(n + p.clip() + "-ask", List.of(), 60, () -> Pastimes.ask(actor, p.clip()));
            sink.add(n + p.clip() + "-2", List.of(), p.ticks() + (p.clip().equals("leap_practise") ? 160 : 40), () -> {
                say("eyas " + p.clip());
                if (Pastimes.at(actor) == null) Pastimes.ask(actor, p.clip());
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmGreatPastimes::cut);
    }

    /** Two of them left to themselves for a minute and a half. */
    private static void eyasYard(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-great-eyasyard-";
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 0.1) + " " + (Z - 4.5) + " 0 6"), 40, () -> yard(end));
        sink.add(n + "roll", List.of("tick rate 10"), 200, () -> {
            actor = young(end, X - 1.5, Z + 2, 160);
            young(end, X + 2, Z + 3, 220);
            FilmTour.follow(actor);
            FilmTour.fixed = new Vec3(X + 0.5, Y + 0.6, Z + 2.5);
            FilmTour.roll("great-eyasyard");
        });
        for (int i = 0; i < 30; i++) sink.add(n + "look-" + i, List.of(), 50, () -> say("eyas yard"));
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, FilmGreatPastimes::cut);
    }

    // ---- the grown ones: held where they stand, or they are off ----

    /** Who, how far off the camera is, how much of its size, and what it does. */
    private record Big(String name, String type, String nbt, double far, double size, List<String> clips) {}

    private static final List<Big> BIG = List.of(
            new Big("sovereign", "cluster_dragon", ",Cell:987654321L,AgeStep:-1", 17, 1, List.of("web_preen", "jaw_rub", "cat_stretch", "breath_yawn", "mote_watch", "nest_tread", "low_peek")),
            new Big("ragwing", "cluster_dragon", ",Cell:123456789L,Wild:1,AgeStep:-1", 9, 0.6, List.of("shoulder_rub", "dig_sniff", "flea_gnaw", "claw_scratch", "nothing_bristle", "rag_tend", "rim_peek")),
            new Big("veilwing", "sky_dragon", "", 17, 1, List.of("stilt_nod", "sun_bask", "still_strike", "down_toss", "wind_sail", "mist_sip")));

    /** Those that are held, and where. */
    private static final java.util.Map<Mob, Vec3> HELD = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Mob, Float> FACING = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean holding;

    private static Mob hold(ServerLevel end, String type, String nbt, double x, double z, float yaw) {
        if (!holding) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
            if (!e.getLevel().isClientSide) HELD.forEach(FilmGreatPastimes::keep);
        });
        holding = true;
        Mob m = FilmTour.bring(end, "endoverhaul:" + type, nbt, x, z, yaw);
        Vec3 spot = new Vec3(x, Y, z);
        if (m instanceof io.github.rowena151.endoverhaul.dragon.ClusterDragon d) d.setFightOrigin(BlockPos.containing(spot));
        if (m instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d) {
            d.keepTo(BlockPos.containing(spot), 0);
            d.sitForTests();
        }
        FACING.put(m, m instanceof io.github.rowena151.endoverhaul.dragon.ClusterDragon ? yaw + 180 : yaw);
        HELD.put(m, spot);
        return m;
    }

    private static void keep(Mob m, Vec3 at) {
        if (m.isRemoved()) {
            HELD.remove(m);
            FACING.remove(m);
            return;
        }
        if (m instanceof io.github.rowena151.endoverhaul.dragon.ClusterDragon d) {
            var sits = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING;
            if (d.getPhaseManager().getCurrentPhase().getPhase() != sits) d.getPhaseManager().setPhase(sits);
            d.stirNow(100);
        }
        m.setDeltaMovement(Vec3.ZERO);
        m.setPos(at);
        m.setYRot(FACING.getOrDefault(m, 0F));
        m.yBodyRot = m.getYRot();
    }

    /** Open ground of end stone, and none of it before {@code brink} (z): what falls away there falls away deep. */
    private static void ground(ServerLevel end, double brink) {
        for (BlockPos p : BlockPos.betweenClosed(X - 26, Y - 9, Z - 24, X + 26, Y + 22, Z + 26))
            end.setBlock(p, p.getY() < Y && p.getZ() >= brink ? net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
    }

    private static void big(ServerLevel end, Big b, VisualPassTour.Sink sink) {
        String n = "film-great-" + b.name + "-";
        double z = Z + 4.5;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + b.far * 0.72) + " " + (Y + 2.2 * b.size) + " " + (z - b.far * 0.62) + " 0 0"), 40, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            HELD.clear();
            ground(end, -9999);
        });
        sink.add(n + "roll", List.of(), 150, () -> {
            actor = hold(end, b.type, b.nbt, X + 0.5, z, 180);
            FilmTour.follow(actor);
            FilmTour.fixed = new Vec3(X + 0.5, Y + 2.6 * b.size, z - 1.8 * b.size);
        });
        boolean first = true;
        for (String clip : b.clips) {
            boolean roll = first, brink = clip.endsWith("_peek") || clip.equals("mist_sip");
            first = false;
            int ticks = all(b.type).stream().filter(p -> p.clip().equals(clip)).mapToInt(Pastime::ticks).max().orElse(100);
            sink.add(n + clip, List.of("tick rate 10"), 12, () -> {
                if (brink) ground(end, z - 3.6 * b.size);
                Pastimes.ask(actor, clip);
                if (roll) FilmTour.roll("great-" + b.name);
            });
            sink.add(n + clip + "-2", List.of(), ticks + (clip.equals("nest_tread") ? 40 : 8), () -> {
                say(clip);
                if (Pastimes.at(actor) == null) Pastimes.ask(actor, clip);
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            cut();
            HELD.keySet().forEach(Mob::discard);
            HELD.clear();
        });
    }

    /** An Eyas after the tail of a grown one that knows it is there: a Sovereign's, a Ragwing's, a Veilwing's. */
    private static void tail(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-great-tail-";
        for (int i = 0; i < BIG.size(); i++) {
            Big b = BIG.get(i);
            boolean roll = i == 0;
            double z = Z + 4.5, tip = z + 6.5 * b.size;
            sink.add(n + b.name, List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 6) + " " + (Y + 0.6) + " " + (tip + 2.6) + " 0 0"), 120, () -> {
                if (roll) FilmTour.cut();
                FilmTour.strike(end);
                HELD.clear();
                ground(end, -9999);
                hold(end, b.type, b.nbt, X + 0.5, z, 180);
                actor = young(end, X + 1.5, tip + 3, 180);
                FilmTour.follow(actor);
                FilmTour.fixed = new Vec3(X + 0.7, Y + 0.8, tip + 0.4);
            });
            sink.add(n + b.name + "-ask", List.of("tick rate 10"), 50, () -> {
                Pastimes.ask(actor, "ambush_play");
                if (roll) FilmTour.roll("great-tail");
            });
            boolean[] was = {false};
            for (int k = 0; k < 12; k++) sink.add(n + b.name + "-on-" + k, List.of(), 20, () -> {
                say("ambush");
                was[0] |= Pastimes.doing(actor) != null;
                if (!was[0] && Pastimes.at(actor) == null) Pastimes.ask(actor, "ambush_play");
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmGreatPastimes::cut);
    }

    /** Two Veilwings, face to face. */
    private static void bows(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-great-bows-";
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 2.4) + " " + (Z - 15) + " 0 0"), 140, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            HELD.clear();
            ground(end, -9999);
            actor = hold(end, "sky_dragon", "", X - 8, Z + 4.5, -90);
            hold(end, "sky_dragon", "", X + 9, Z + 4.5, 90);
            FilmTour.follow(actor);
            FilmTour.fixed = new Vec3(X + 0.5, Y + 3.4, Z + 4.5);
        });
        boolean[] was = {false};
        for (int i = 0; i < 14; i++) {
            boolean roll = i == 0;
            sink.add(n + "ask" + i, List.of("tick rate 10"), 20, () -> {
                was[0] |= Pastimes.at(actor) != null;
                if (!was[0]) Pastimes.ask(actor, "bow_greet");
                if (roll) FilmTour.roll("great-bows");
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmGreatPastimes::cut);
    }

    // ---- those that swim ----

    /** Who, where the camera hangs from it, and what it does. */
    private record Swimmer(String name, String type, Vec3 off, List<String> clips) {}

    private static final List<Swimmer> SWIMMERS = List.of(
            new Swimmer("wyrm", "wyrm", new Vec3(-3.2, 1.2, -5.4), List.of("hoop_play", "grip_round", "leap_plunge", "belly_float", "lip_doze", "tag_play")),
            new Swimmer("elder", "elder_wyrm", new Vec3(-4.6, 1.8, -7.6), List.of("bark_rub", "plume_gust", "ring_nod", "slow_belly", "feeler_sift", "brow_rub")),
            new Swimmer("shadow", "wyrm_shadow", new Vec3(-2.2, 1.6, -4.2), List.of("leaf_fall", "ground_sprawl", "rag_spin", "lamp_wonder", "over_pair_sail")));

    /** A floor, and over it a pillar by itself, a shelf that hangs out over nothing, a wall and a lamp on a post, far enough apart. */
    private static void reef(ServerLevel end) {
        ground(end, -9999);
        var stone = net.minecraft.world.level.block.Blocks.END_STONE_BRICKS.defaultBlockState();
        for (int y = 0; y < 8; y++) end.setBlock(new BlockPos(X + 10, Y + y, Z + 8), net.minecraft.world.level.block.Blocks.PURPUR_PILLAR.defaultBlockState(), 2);
        for (int x = -14; x <= -9; x++) for (int z = 6; z <= 10; z++) end.setBlock(new BlockPos(X + x, Y + 9, Z + z), stone, 2);
        for (int x = -4; x <= 4; x++) for (int y = 0; y < 8; y++) end.setBlock(new BlockPos(X + x, Y + y, Z + 17), stone, 2);
        for (int y = 0; y < 2; y++) end.setBlock(new BlockPos(X - 11, Y + y, Z - 7), net.minecraft.world.level.block.Blocks.END_STONE_BRICK_WALL.defaultBlockState(), 2);
        end.setBlock(new BlockPos(X - 11, Y + 2, Z - 7), net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 2);
    }

    private static void swimmer(ServerLevel end, Swimmer w, VisualPassTour.Sink sink) {
        String n = "film-great-" + w.name + "-";
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + X + " " + (Y + 4) + " " + (Z - 6) + " 0 0"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            HELD.clear();
            reef(end);
        });
        boolean first = true;
        for (String clip : w.clips) {
            boolean roll = first, pair = clip.equals("tag_play") || clip.equals("brow_rub") || clip.equals("over_pair_sail");
            first = false;
            Vec3 at = switch (clip) {
                case "grip_round" -> new Vec3(6, 2.5, 5);
                case "lip_doze" -> new Vec3(-6, 6, 5);
                case "bark_rub" -> new Vec3(0, 3, 12);
                case "lamp_wonder" -> new Vec3(-7, 3, -4);
                case "leaf_fall" -> new Vec3(0, 13, 3);
                case "feeler_sift", "ground_sprawl" -> new Vec3(0, 3, 0);
                default -> new Vec3(0, 7, 3);
            };
            int ticks = all(w.type).stream().filter(p -> p.clip().equals(clip)).mapToInt(Pastime::ticks).max().orElse(100);
            sink.add(n + clip, List.of("tick rate 10"), 30, () -> {
                beside = null;
                FilmTour.strike(end);
                actor = afloat(end, w.type, at, 200);
                if (pair) afloat(end, w.type, at.add(7, 0, 2), 250);
                beside = clip.equals("lip_doze") ? new Vec3(w.off.x * 0.6, 0.2, -4.4) : pair ? w.off.scale(1.2).add(0, 2.2, 0) : w.off;
                FilmTour.follow(actor);
                if (roll) FilmTour.roll("great-" + w.name);
            });
            sink.add(n + clip + "-ask", List.of(), 5, () -> Pastimes.ask(actor, clip));
            boolean far = java.util.Set.of("grip_round", "lip_doze", "tag_play", "bark_rub", "feeler_sift", "brow_rub", "ground_sprawl", "lamp_wonder").contains(clip); // it swims there first
            boolean[] was = {false};
            for (int i = 0; i < (far ? 8 : 3); i++) sink.add(n + clip + "-on-" + i, List.of(), 20, () -> {
                say(clip);
                was[0] |= clip.equals(Pastimes.at(actor));
                if (!was[0]) Pastimes.ask(actor, clip);
            });
            sink.add(n + clip + "-2", List.of(), Math.max(20, ticks - (far ? 60 : 40)), () -> say(clip));
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmGreatPastimes::cut);
    }

    private static Mob afloat(ServerLevel end, String type, Vec3 at, float yaw) {
        Mob m = FilmTour.bring(end, "endoverhaul:" + type, "", X + at.x + 0.5, Z + at.z + 0.5, yaw);
        m.moveTo(X + at.x + 0.5, Y + at.y, Z + at.z + 0.5, yaw, 0);
        m.yBodyRot = m.yHeadRot = yaw;
        return m;
    }
}
