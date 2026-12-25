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
        if (onlys.stream().anyMatch(o -> "film-dragonkin-".startsWith(o))) kin(end, sink);
        if (onlys.stream().anyMatch(o -> "film-wyrmkin-".startsWith(o))) wyrms(end, sink);
        for (String take : List.of("hunt", "meal", "pair", "glide")) if (onlys.stream().anyMatch(o -> ("film-veil-" + take + "-").startsWith(o))) veil(end, take, sink);
        for (Guest g : GUESTS) if (onlys.stream().anyMatch(o -> ("film-manners-" + g.name() + "-").startsWith(o))) manners(end, g, sink);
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

    /** One that stands for {@link #manners}: how far off the camera is, and how far round it stands; what it does on its feet, and in the air. */
    private record Guest(String name, String type, String nbt, double far, float round, double rings, List<String> stands, List<String> flies) {}

    private static final List<Guest> GUESTS = List.of(
            new Guest("sovereign", "cluster_dragon", ",Cell:987654321L,AgeStep:-1", 23, 24, 17, List.of("loom_heed", "eye_peek", "old_greet", "outstare_snort"), List.of("left_peek", "right_peek")),
            new Guest("ragwing", "cluster_dragon", ",Cell:123456789L,Wild:1,AgeStep:-1", 16.5, 24, 17, List.of("slink_heed", "snatch_scent", "scrape_greet", "broadside_rattle", "nestle_groom"), List.of("left_perk", "right_perk")),
            new Guest("veilwing", "sky_dragon", "", 23, 20, 15, List.of("crest_perk", "veil_peek", "curtain_display", "one_wing_unfurl"), List.of("left_sail", "right_sail")),
            new Guest("eyas", "young_dragon", ",CalmUntil:999999999L", 4.2, 20, 6, List.of("flat_perk", "bow_play", "spring_play", "creep_scent", "left_wonder", "small_greet"), List.of("tumble_left_play", "tumble_right_play")));

    private static net.minecraft.world.entity.Mob guest;
    private static boolean aloft, held;
    private static float turn;
    private static double ring;

    /** Everything a dragon does about somebody (scripts/film.sh manners-sovereign, manners-ragwing, manners-veilwing, manners-eyas): on its feet before the camera, then circling it. */
    private static void manners(ServerLevel end, Guest g, VisualPassTour.Sink sink) {
        String n = "film-manners-" + g.name();
        Vec3 spot = new Vec3(X + 0.5, Y, Z + 4.5);
        sink.add(n + "-set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + spot.x + " " + Y + " " + (spot.z - g.far()) + " 0 0"), 40, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 30, Y - 2, Z - 24, X + 30, Y + 30, Z + 34))
                end.setBlock(p, p.getY() < Y ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 100, () -> {
            guest = FilmTour.bring(end, "endoverhaul:" + g.type(), g.nbt(), spot.x, spot.z, 180);
            aloft = false;
            turn = g.round();
            ring = g.rings();
            if (guest instanceof ClusterDragon d) d.setFightOrigin(BlockPos.containing(spot));
            if (guest instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d) {
                d.keepTo(BlockPos.containing(spot), 0); // with no island of its own it is off to find one
                d.sitForTests();
            }
            if (guest instanceof io.github.rowena151.endoverhaul.young.YoungDragon d) {
                d.settle(d.blockPosition(), 0);
                d.sit(9000);
            }
            t = 0;
            hold(spot);
            FilmTour.follow(guest);
            if (!held) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
                if (guest != null && e.getLevel() == guest.level() && !guest.isRemoved()) hold(spot);
            });
            held = true;
        });
        sink.add(n + "-play", List.of(), 10, () -> FilmTour.roll("manners-" + g.name()));
        for (String clip : g.stands()) show(g, clip, n, sink);
        sink.add(n + "-up", List.of(), 60, () -> {
            aloft = true;
            t = 0;
            if (guest instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d) d.soar();
            if (guest instanceof io.github.rowena151.endoverhaul.young.YoungDragon d) d.sit(1); // and off
        });
        for (String clip : g.flies()) { // it goes by with the side the clip is for toward the camera
            sink.add(n + "-by-" + clip, List.of(), 25, () -> t = (int) (clip.contains("left") ? -55 : Math.PI * ring / 0.45 - 55));
            show(g, clip, n, sink);
        }
        sink.add(n + "-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            FilmTour.cut();
            guest.discard();
        });
    }

    /** High in the open air, and where the camera hangs from what it follows (null: it keeps its place). */
    private static final Vec3 AIR = new Vec3(X, 380, Z);
    private static volatile Vec3 beside;
    private static volatile int[] cast = {};
    private static boolean carried;
    private static volatile boolean gliding;
    private static final List<io.github.rowena151.endoverhaul.skylife.SkyDragon> VEILS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /**
     * What a Veilwing does on the wing, all of it by itself once it is asked (scripts/film.sh veil-hunt, veil-meal (the same from
     * near its head), veil-pair), and what it does about somebody who really glides by it (veil-glide: nobody asks it, and the
     * log says what it did).
     */
    private static void veil(ServerLevel end, String take, VisualPassTour.Sink sink) {
        String n = "film-veil-" + take;
        boolean glide = take.equals("glide"), pair = take.equals("pair");
        var all = VEILS;
        sink.add(n + "-set", List.of("tick rate 20", "gamemode spectator @s", "effect clear @s", FilmTour.END + "tp @s " + (AIR.x - 24) + " " + AIR.y + " " + (AIR.z - 20) + " 0 0"), 80, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            all.clear();
            if (!carried) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> carry());
            if (!carried) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
                if (e.getLevel() == end) for (var d : all) said(end, d);
            });
            carried = true;
        });
        sink.add(n + "-roll", glide ? List.of("item replace entity @s armor.chest with minecraft:elytra", "gamemode creative @s") : List.of("tick rate 10"), 14, () -> {
            for (int i = 0; i < (pair ? 2 : 1); i++) {
                Vec3 at = pair ? AIR.add(i * 30, 60 + i * 4, -60 - i * 12) : glide ? AIR.add(30, 63, 10) : AIR.add(0, 0, -55);
                var d = (io.github.rowena151.endoverhaul.skylife.SkyDragon) FilmTour.bring(end, "endoverhaul:sky_dragon", "", at.x, at.z, 0);
                d.moveTo(at.x, at.y, at.z, 0, 0);
                d.setDeltaMovement(0, 0, 0.55);
                d.keepTo(BlockPos.containing(AIR.add(glide ? 60 : -50, pair || glide ? 40 : -26, glide ? 40 : 30)), 0);
                d.soar();
                all.add(d);
            }
            FilmTour.follow(all.getFirst());
            cast = all.stream().mapToInt(net.minecraft.world.entity.Entity::getId).toArray();
            beside = glide ? null : pair ? new Vec3(0, 7, 44) : take.equals("meal") ? new Vec3(-12, 3, 15) : new Vec3(-18, 2, 10);
            FilmTour.ease = 0.5;
            if (glide) {
                var p = end.players().getFirst();
                p.moveTo(AIR.x + 54, AIR.y + 63, AIR.z, 0, 0);
                p.connection.teleport(AIR.x + 54, AIR.y + 63, AIR.z, 0, -3);
                p.setNoGravity(true);
            } else if (!pair) for (var f : io.github.rowena151.endoverhaul.skylife.Skyfish.place(end, io.github.rowena151.endoverhaul.skylife.Skyfish.type(io.github.rowena151.endoverhaul.skylife.Skyfish.Species.SKYRAY),
                    io.github.rowena151.endoverhaul.skylife.Skyfish.Species.SKYRAY, AIR.add(0, -20, 10), 7)) f.addTag("film");
        });
        sink.add(n + "-play", glide ? List.of("tick rate 10") : List.of(), 12, () -> FilmTour.roll("veil-" + take));
        if (glide) {
            for (int i = 0; i < 2; i++) sink.add(n + "-by-" + i, List.of(), 210, () -> {
                var p = end.players().getFirst();
                p.setNoGravity(false);
                gliding = true;
            });
        } else sink.add(n + "-go", List.of(), pair ? 560 : 300, () -> {
            boolean went = pair ? all.getLast().pairUp(end) : all.getFirst().goFeed(end);
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("FILM veil {}: {} {}", take, went, all);
        });
        sink.add(n + "-cut", List.of("tick rate 20", "gamemode spectator @s", "effect clear @s"), 5, () -> {
            beside = null;
            gliding = false;
            FilmTour.fixed = null;
            cast = new int[0];
            FilmTour.cut();
            FilmTour.ease = 0.08;
            all.forEach(net.minecraft.world.entity.Entity::discard);
            all.clear();
        });
    }

    private static String saidLast = "";

    private static void said(ServerLevel end, io.github.rowena151.endoverhaul.skylife.SkyDragon d) {
        String at = io.github.rowena151.endoverhaul.alive.antic.Antics.at(d);
        var p = end.players().isEmpty() ? null : end.players().getFirst();
        String now = d.getId() + " mode " + d.mode() + " antic " + at + " tossing " + (d.tossing() >= 0) + " vehicle " + d.isVehicle();
        if (now.equals(saidLast) || cast.length > 1 && d.getId() != cast[1]) return;
        saidLast = now;
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("FILM veil at {}: {}, player {} off at {}, gliding {}, {}", end.getGameTime(), now, p == null ? "?" : String.format("%.0f", d.distanceTo(p)), p == null ? "" : p.position(), p != null && p.isFallFlying(), p == null ? "" : p.gameMode.getGameModeForPlayer());
    }

    /** Client: the camera goes along with what it films. */
    private static void carry() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        Vec3 off = beside;
        if (gliding && mc.player != null && !mc.player.isFallFlying()) { // as the jump key does
            mc.player.startFallFlying();
            mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
        }
        if (gliding && mc.player != null && cast.length == 1 && mc.level.getEntity(cast[0]) instanceof net.minecraft.world.entity.Entity d) {
            // a glider who keeps to its left side, a little ahead, wherever the camera looks
            Vec3 way = Vec3.directionFromRotation(0, d.getYRot()), to = d.position().add(new Vec3(way.z, 0, -way.x).scale(19)).add(way.scale(9)).subtract(mc.player.position());
            mc.player.setDeltaMovement(d.getDeltaMovement().add(to.scale(0.08)));
        }
        if (off == null || mc.level == null || mc.player == null || cast.length == 0) return;
        Vec3 mid = Vec3.ZERO;
        int n = 0;
        for (int id : cast) if (mc.level.getEntity(id) instanceof net.minecraft.world.entity.Entity e) {
            mid = mid.add(e.position());
            n++;
        }
        if (n < cast.length) return;
        mid = mid.scale(1.0 / n);
        if (n > 1) FilmTour.fixed = FilmTour.fixed == null ? mid : FilmTour.fixed.lerp(mid.add(0, 4, 0), 0.4);
        float yaw = mc.level.getEntity(cast[0]).getYRot() * Mth.DEG_TO_RAD;
        double c = Mth.cos(yaw), s = Mth.sin(yaw);
        Vec3 want = mid.add(off.x * c - off.z * s, off.y, off.x * s + off.z * c), at = mc.player.position();
        want = want.distanceTo(at) > 60 ? want : at.lerp(want, 0.3).add(n > 1 ? Vec3.ZERO : mc.level.getEntity(cast[0]).getDeltaMovement().scale(0.5));
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(want);
    }

    /** An Eyas set down before a Ragwing at rest, then before a Veilwing (scripts/film.sh dragonkin): it makes itself small, and is answered. */
    private static void kin(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-dragonkin";
        Vec3 spot = new Vec3(X + 0.5, Y, Z + 7.5);
        var small = new io.github.rowena151.endoverhaul.young.YoungDragon[1];
        sink.add(n + "-set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X - 9.5) + " " + (Y + 2.5) + " " + (Z - 9.5) + " 0 0"), 40, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 26, Y - 2, Z - 24, X + 26, Y + 24, Z + 30))
                end.setBlock(p, p.getY() < Y ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        });
        for (String type : List.of("cluster_dragon", "sky_dragon")) {
            sink.add(n + "-roll-" + type, List.of("tick rate 10"), 110, () -> {
                if (guest != null) guest.discard();
                if (small[0] != null) small[0].discard();
                small[0] = null;
                boolean rag = type.equals("cluster_dragon");
                guest = FilmTour.bring(end, "endoverhaul:" + type, rag ? ",Cell:123456789L,Wild:1,AgeStep:-1" : "", spot.x, spot.z, 180);
                aloft = false;
                turn = 0;
                if (guest instanceof ClusterDragon d) d.setFightOrigin(BlockPos.containing(spot));
                if (guest instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d) {
                d.keepTo(BlockPos.containing(spot), 0); // with no island of its own it is off to find one
                d.sitForTests();
            }
                hold(spot);
                if (!held) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
                    if (guest != null && e.getLevel() == guest.level() && !guest.isRemoved()) hold(spot);
                });
                held = true;
                FilmTour.fixed = new Vec3(X + 0.5, Y + 3, Z + 0.5);
            });
            sink.add(n + "-meet-" + type, List.of(), 190, () -> {
                if (type.equals("cluster_dragon")) FilmTour.roll("dragonkin");
                small[0] = (io.github.rowena151.endoverhaul.young.YoungDragon) FilmTour.bring(end, "endoverhaul:young_dragon", ",CalmUntil:999999999L", X + 1.5, Z - (type.equals("cluster_dragon") ? 5.5 : 2.5), 20);
                small[0].settle(small[0].blockPosition(), 0);
                small[0].sit(9000);
            });
        }
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
            guest.discard();
            small[0].discard();
        });
    }

    /** A Wyrm comes upon its elder (scripts/film.sh wyrmkin): it rolls over for it, and is looked over. */
    private static void wyrms(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-wyrmkin";
        sink.add(n + "-set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 1.6) + " " + (Z - 7.5) + " 0 0"), 40, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 260, () -> {
            var elder = FilmTour.bring(end, "endoverhaul:elder_wyrm", "", X + 3.5, Z + 1.5, 90);
            var small = FilmTour.bring(end, "endoverhaul:wyrm", "", X - 3.5, Z + 1.5, -90);
            elder.goalSelector.removeAllGoals(g -> true);
            small.goalSelector.removeAllGoals(g -> true);
            elder.setPos(X + 3.5, Y + 2, Z + 1.5);
            small.setPos(X - 3.5, Y + 1.4, Z + 1.5);
            FilmTour.fixed = new Vec3(X + 0.5, Y + 2, Z + 1.5);
            FilmTour.roll("wyrmkin");
        });
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    private static void show(Guest g, String clip, String n, VisualPassTour.Sink sink) {
        int lasts = io.github.rowena151.endoverhaul.alive.antic.Antics.of(guestType(g)).stream().filter(a -> a.clip().equals(clip)).mapToInt(io.github.rowena151.endoverhaul.alive.antic.Antic::ticks).findFirst().orElse(80);
        sink.add(n + "-" + clip, List.of(), lasts + 30, () -> {
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("FILM manners {}: {}, {}", g.name(), clip, guest.position());
            if (!io.github.rowena151.endoverhaul.alive.antic.Antics.ask(guest, clip)) io.github.rowena151.endoverhaul.alive.antic.Antics.play(guest, clip, lasts);
        });
    }

    private static net.minecraft.world.entity.EntityType<?> guestType(Guest g) {
        return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(io.github.rowena151.endoverhaul.EndOverhaul.id(g.type()));
    }

    /** Keeps it on its spot facing a little past the camera, or on its round in the air. */
    private static void hold(Vec3 spot) {
        t++;
        boolean end = guest instanceof ClusterDragon;
        Vec3 at = spot;
        float faces = 180 + turn;
        if (aloft) {
            double a = -Math.PI / 2 + t * 0.45 / ring;
            at = spot.add(ring * Math.cos(a), ring * 0.45, 6 + ring * Math.sin(a));
            faces = (float) (a * Mth.RAD_TO_DEG); // along the ring, its left to the middle
        }
        guest.setPos(at);
        guest.setYRot(end ? faces + 180 : faces);
        guest.yBodyRot = guest.getYRot();
        if (aloft) guest.setDeltaMovement(Vec3.directionFromRotation(0, faces).scale(0.45));
        if (guest instanceof ClusterDragon d) {
            var want = aloft ? EnderDragonPhase.HOLDING_PATTERN : EnderDragonPhase.SITTING_SCANNING;
            if (d.getPhaseManager().getCurrentPhase().getPhase() != want) d.getPhaseManager().setPhase(want);
            d.setDeltaMovement(Vec3.ZERO);
            if (!aloft) d.stirNow(100);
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
