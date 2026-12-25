package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Minds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Films of creatures among their own kind (alive/), on {@link FilmTour}'s set: {@code scripts/film.sh herd-scutter ...}. A herd
 * goes about, greets, plays, hears a noise, holds still under a dragon, sleeps, wakes and bolts. {@code pov-vaulter} and
 * {@code pov-moth} film what comes to the player instead.
 */
final class FilmHerds {
    private FilmHerds() {}

    private record Herd(String name, String type, int size, double dist, double eye) {}

    private static final List<Herd> HERDS = List.of(
            new Herd("scutter", "endoverhaul:scutter", 5, 6, 1.9),
            new Herd("shardmole", "endoverhaul:shardmole", 4, 6, 1.9),
            new Herd("vaulter", "endoverhaul:vaulter", 4, 9, 2.4),
            new Herd("brewer", "endoverhaul:end_brewer", 3, 7, 1.9),
            new Herd("crawler", "endoverhaul:chorus_crawler", 4, 6, 1.9),
            new Herd("seam", "endoverhaul:seam_crawler", 3, 5, 1.7),
            new Herd("grazer", "endoverhaul:breath_grazer", 3, 10, 2.4),
            new Herd("puffwisp", "endoverhaul:puffwisp", 3, 8, 1.9));

    private static final List<PathfinderMob> cast = new ArrayList<>();

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (Herd h : HERDS) if (wanted(onlys, "film-herd-" + h.name() + "-")) herd(end, h, sink);
        FilmChimes.add(end, onlys, sink);
        if (wanted(onlys, "film-pod-")) pod(end, sink);
        if (wanted(onlys, "film-anticdrifter-")) anticDrifter(end, sink);
        if (wanted(onlys, "film-anticvaulters-")) anticFresh(end, "anticvaulters", "endoverhaul:vaulter", 3.4, sink, "dash_play", "topple_play", "after_wonder", "arch_glad");
        if (wanted(onlys, "film-anticgrazer-")) anticFresh(end, "anticgrazer", "endoverhaul:breath_grazer", 5, sink, "sail_display", "loop_play", "guard_ruffle", "bow_gust", "gape_taste", "roll_wonder", "bank_sail");
        if (wanted(onlys, "film-podmeet-")) podMeet(end, sink);
        if (wanted(onlys, "film-burst-")) burst(end, sink);
        if (wanted(onlys, "film-moths-")) moths(end, sink);
        if (wanted(onlys, "film-frogs-")) frogs(end, sink);
        if (wanted(onlys, "film-cubelife-")) cubeLife(end, sink);
        if (wanted(onlys, "film-wyrmlife-")) wyrmLife(end, sink);
        if (wanted(onlys, "film-lithlife-")) lithLife(end, sink);
        meet(end, onlys, "lift", "minecraft:enderman", "", "endoverhaul:scutter", "", 5, 290, sink);
        meet(end, onlys, "stroke", "minecraft:enderman", "", "endoverhaul:breath_grazer", "", 6, 240, sink);
        meet(end, onlys, "vault", "endoverhaul:vaulter", "", "endoverhaul:breath_grazer", "", 8, 300, sink);
        meet(end, onlys, "pounce", "endoverhaul:vaulter", ",Age:-24000", "endoverhaul:tear_cube", ",Size:0", 5, 330, sink);
        meet(end, onlys, "regard", "endoverhaul:peeled", "", "minecraft:enderman", "", 6, 340, sink);
        meet(end, onlys, "remember", "endoverhaul:custodian", "", "endoverhaul:peeled", "", 6, 300, sink);
        meet(end, onlys, "shell", "endoverhaul:shellless_shulker", "", "minecraft:shulker", "", 5, 300, sink);
        meet(end, onlys, "wake", "endoverhaul:scutter", "", "endoverhaul:breath_grazer", "", 6, 330, sink);
        meet(end, onlys, "orbs", "endoverhaul:chorus_moth", "", "endoverhaul:breath_grazer", "", 7, 260, sink);
        meet(end, onlys, "prod", "endoverhaul:seam_crawler", "", "endoverhaul:knucklebone", "", 5, 330, sink);
        meet(end, onlys, "teach", "endoverhaul:seam_crawler", "", "endoverhaul:seam_crawler", "", 4, 350, sink);
        meet(end, onlys, "comb", "endoverhaul:chorus_crawler", "", "endoverhaul:chorus_crawler", ",Age:-24000", 3.6, 260, sink);
        meet(end, onlys, "creep", "endoverhaul:chorus_crawler", "", "endoverhaul:chorus_moth", "", 4.2, 460, sink);
        meet(end, onlys, "ferry", "endoverhaul:tear_frog", "", "endoverhaul:knucklebone", "", 5, 400, sink);
        meet(end, onlys, "lead", "endoverhaul:hushed_peeled", "", "endoverhaul:peeled", "", 8, 800, sink);
        meet(end, onlys, "reach", "endoverhaul:peeled", "", "endoverhaul:void_mote", "", 6, 660, sink);
        meet(end, onlys, "snap", "endoverhaul:chorus_moth", "", "endoverhaul:tear_frog", "", 4, 420, sink);
        meet(end, onlys, "settle", "endoverhaul:chorus_moth", "", "endoverhaul:stilled", ",Free:1b,Worn:0b", 6, 480, sink);
        meet(end, onlys, "lamp", "endoverhaul:chorus_moth", "", "endoverhaul:wick", ",Open:1b", 5, 300, sink);
        meet(end, onlys, "waltz", "minecraft:bee", "", "endoverhaul:chorus_moth", "", 5, 300, sink);
        meet(end, onlys, "fetch", "minecraft:wolf", "", "endoverhaul:knucklebone", "", 5, 400, sink);
        meet(end, onlys, "brood", "minecraft:chicken", "", "endoverhaul:scutter", "", 4, 480, sink);
        meet(end, onlys, "mirror", "minecraft:armadillo", "", "endoverhaul:scutter", "", 4, 480, sink);
        meet(end, onlys, "hearth", "minecraft:cat", "", "endoverhaul:wick", ",Open:1b", 5, 300, sink);
        meet(end, onlys, "flower", "minecraft:iron_golem", "", "endoverhaul:stilled", ",Free:1b,Worn:0b", 7, 320, sink);
        meet(end, onlys, "kin", "endoverhaul:the_first", "", "endoverhaul:stilled", ",Free:1b,Worn:0b", 8, 330, sink);
        meet(end, onlys, "kin_lamp", "endoverhaul:the_first", "", "endoverhaul:wick", ",Open:1b", 8, 330, sink);
        meet(end, onlys, "bob", "endoverhaul:scutter", "", "endoverhaul:puffwisp", "", 6, 360, sink);
        meet(end, onlys, "lean", "endoverhaul:scutter", "", "endoverhaul:yoked", ",Open:1b,Loaded:0b,Kneeling:1b", 7, 360, sink);
        meet(end, onlys, "whack", "endoverhaul:vaulter", ",Age:-24000", "endoverhaul:shardmole", "", 6, 480, sink);
        meet(end, onlys, "duet", "endoverhaul:tear_frog", "", "minecraft:frog", "", 4, 420, sink);
        meet(end, onlys, "house", "endoverhaul:shellless_shulker", "", "endoverhaul:knucklebone", "", 5, 300, sink);
        meet(end, onlys, "brew", "endoverhaul:chorus_moth", "", "endoverhaul:end_brewer", ",BrewState:1,BrewTicks:2000,Potion:\"minecraft:swiftness\"", 5, 560, sink);
        meet(end, onlys, "wrestle", "endoverhaul:vaulter", "", "endoverhaul:vaulter", "", 6, 320, sink);
        meet(end, onlys, "hoops", "endoverhaul:vaulter", "", "endoverhaul:vaulter", ",Age:-24000", 6, 420, sink);
        meet(end, onlys, "brows", "endoverhaul:breath_grazer", "", "endoverhaul:breath_grazer", "", 6, 420, sink);
        meet(end, onlys, "under", "endoverhaul:shellless_shulker", "", "endoverhaul:shellless_shulker", "", 3, 260, sink);
        meet(end, onlys, "lodger", "endoverhaul:shellless_shulker", "", "endoverhaul:shellward", "", 4, 300, sink);
        meet(end, onlys, "porter", "endoverhaul:wick", ",Open:1b", "endoverhaul:yoked", ",Open:1b,Loaded:0b", 6, 280, sink);
        meet(end, onlys, "palms", "endoverhaul:stilled", ",Free:1b,Worn:0b", "endoverhaul:stilled", ",Free:1b,Worn:0b", 5, 280, sink);
        meet(end, onlys, "inspect", "endoverhaul:custodian", ",Domain:" + io.github.rowena151.endoverhaul.city.EndCities.NO_DOMAIN + "L", "endoverhaul:stilled", "", 6, 300, sink);
        meet(end, onlys, "fence", "endoverhaul:scutter", "", "endoverhaul:scutter", "", 4, 380, sink);
        meet(end, onlys, "clamber", "endoverhaul:scutter", "", "endoverhaul:scutter", "", 4, 260, sink);
        meet(end, onlys, "tussle", "endoverhaul:shardmole", "", "endoverhaul:shardmole", "", 4, 280, sink);
        meet(end, onlys, "spiral", "endoverhaul:chorus_moth", "", "endoverhaul:chorus_moth", "", 4, 330, sink);
        meet(end, onlys, "nose", "minecraft:fox", "", "endoverhaul:scutter", "", 5, 330, sink);
        if (wanted(onlys, "film-uses-")) uses(end, sink);
        // by role, and awake: an "antic-" film brings a creature as it is made
        antics(end, onlys, "wellkeeper", "endoverhaul:the_first", ",Role:\"wellkeeper\"", sink, "vessel_heed", "stoop");
        antics(end, onlys, "mender", "endoverhaul:the_first", ",Role:\"mender\"", sink, "mend_look", "shard_shy");
        antics(end, onlys, "gatherer", "endoverhaul:the_first", ",Role:\"gatherer\"", sink, "glean", "reach_near");
        antics(end, onlys, "wayfinder", "endoverhaul:the_first", ",Role:\"wayfinder\"", sink, "lantern_lift");
        antics(end, onlys, "mourner", "endoverhaul:the_first", ",Role:\"mourner\"", sink, "veil_lift");
        antics(end, onlys, "elder", "endoverhaul:the_first", ",Role:\"elder\"", sink, "elder_halo");
        antics(end, onlys, "keeper", "endoverhaul:threshold_keeper", ",Phase:1", sink, "bar_way", "visor_open", "slack_arm");
        antics(end, onlys, "peeled", "endoverhaul:peeled", "", sink, "want_block", "shy_back");
        // of no domain: the film's ground may lie in a dead one, and there it falls apart
        antics(end, onlys, "custodian", "endoverhaul:custodian", ",Domain:" + io.github.rowena151.endoverhaul.city.EndCities.NO_DOMAIN + "L", sink, "bar_way", "knee_salute", "stoop_look");
        antics(end, onlys, "yoked-free", "endoverhaul:yoked", ",Open:1b,Loaded:0b", sink, "heave_up", "deep_bow", "basket_dip");
        antics(end, onlys, "wick-free", "endoverhaul:wick", ",Open:1b", sink, "lead_on", "flame_dip", "cap_hop");
        antics(end, onlys, "stilled-free", "endoverhaul:stilled", ",Free:1b,Worn:0b", sink, "arms_wide", "knee_down", "free_stare_shield");
        if (wanted(onlys, "film-ward-")) ward(end, sink);
        if (wanted(onlys, "film-led-")) led(end, sink);
        for (String id : List.of("tideray", "bellfish", "deepwisp", "reedlance")) if (wanted(onlys, "film-school-" + id + "-")) shoal(end, id, true, sink);
        for (String id : List.of("moonfish", "skylance", "skyray", "gloamfish")) if (wanted(onlys, "film-school-" + id + "-")) shoal(end, id, false, sink);
        if (wanted(onlys, "film-meet-race-")) race(end, sink);
        if (wanted(onlys, "film-crabantics-")) crab(end, sink);
        if (wanted(onlys, "film-crabvisit-")) crabVisit(end, sink);
        if (wanted(onlys, "film-crabmeet-")) crabMeet(end, sink);
        if (wanted(onlys, "film-crabdread-")) crabDread(end, sink);
        if (wanted(onlys, "film-raspantics-")) rasp(end, sink);
        if (wanted(onlys, "film-own-")) own(end, sink);
        if (wanted(onlys, "film-work-")) work(end, sink);
        if (wanted(onlys, "film-gather-")) gather(end, sink);
        if (wanted(onlys, "film-wildbrewers-")) wildBrewers(end, sink);
        if (wanted(onlys, "film-brewerday-")) brewerDay(end, sink);
        side(end, onlys, "overfull", "end_brewer", ",BrewState:2,Clumps:1,Potion:\"minecraft:swiftness\",Overfull:1b", 0, 4.2, io.github.rowena151.endoverhaul.alive.antic.BrewAntics.OVERFULL, sink);
        side(end, onlys, "ready", "end_brewer", ",BrewState:2,Clumps:3,Potion:\"minecraft:night_vision\"", 0, 3.6, io.github.rowena151.endoverhaul.alive.antic.BrewAntics.READY, sink);
        side(end, onlys, "giant", "puffwisp", "", 5, 15, io.github.rowena151.endoverhaul.alive.antic.BrewAntics.GIANT, sink);
        if (wanted(onlys, "film-callover-")) callOver(end, sink);
        if (wanted(onlys, "film-crabs-")) crabs(end, sink);
        if (wanted(onlys, "film-rasps-")) rasps(end, sink);
        if (wanted(onlys, "film-raspride-")) raspRide(end, sink);
        if (wanted(onlys, "film-pov-vaulter-")) pov(end, "vaulter", "endoverhaul:vaulter", 2, null, sink);
        if (wanted(onlys, "film-pov-moth-")) pov(end, "moth", "endoverhaul:chorus_moth", 4, "minecraft:lantern", sink);
    }

    private static boolean wanted(List<String> onlys, String name) {
        return onlys.stream().anyMatch(name::startsWith);
    }

    private static void herd(ServerLevel end, Herd h, VisualPassTour.Sink sink) {
        String n = "film-herd-" + h.name() + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + h.eye() - 1.62) + " " + (z + 0.5 - h.dist()) + " 0 8"), 30,
                () -> stage(end, 6));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.8, z + 2.0);
            cast.clear();
            for (int i = 0; i < h.size(); i++) {
                boolean young = i == h.size() - 1;
                cast.add((PathfinderMob) FilmTour.bring(end, h.type(), young ? ",Age:-24000" : "", x + 0.5 + (i - h.size() / 2.0) * 1.8, z + 1.0 + i % 2 * 2.5, i * 70));
            }
        });
        sink.add(n + "about", List.of(), 100, () -> FilmTour.roll("herd-" + h.name()));
        sink.add(n + "greet", List.of(), 140, () -> say("greet [" + Minds.of(cast.get(0)).about() + "] [" + Minds.of(cast.get(1)).about() + "]", Minds.of(cast.get(0)).meet(cast.get(1))));
        sink.add(n + "play", List.of(), 160, () -> say("play [" + Minds.of(cast.getLast()).about() + "] [" + Minds.of(cast.get(Math.min(2, cast.size() - 1))).about() + "]", cast.size() > 2 && Minds.of(cast.getLast()).romp(cast.get(2))));
        sink.add(n + "noise", List.of(), 100, () -> {
            end.playSound(null, x, y + 1, z + 7, net.minecraft.sounds.SoundEvents.STONE_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            say("noise", Minds.hear(end, new Vec3(x - 7, y + 1, z + 3), 16) > 0);
        });
        sink.add(n + "sleep", List.of(), 260, () -> cast.forEach(m -> Minds.of(m).settle()));
        sink.add(n + "dragon", List.of(), 160, () -> {
            Entity d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 22, z + 4, 90, 0);
            ((net.minecraft.world.entity.Mob) d).setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 80, () -> FilmTour.strikeDragons(end));
        sink.add(n + "bolt", List.of(), 90, () -> cast.get(1).hurt(end.damageSources().explosion(null, null), 0.5F));
        sink.add(n + "alarm", List.of(), 90, () -> Minds.of(cast.get(1)).spread(new Vec3(x + 0.5, y, z - 1)));
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    private static void water(ServerLevel end, String n, double eye, double back, VisualPassTour.Sink sink, Runnable cast) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + eye - 1.62) + " " + (z + back) + " 0 8"), 30, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.TEARS);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.0, z + 2.0);
            FilmHerds.cast.clear();
            cast.run();
        });
    }

    static void end(String n, VisualPassTour.Sink sink) {
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    /** Void Drifters swim together, breach one after another, and make off when one is hurt. */
    private static void pod(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-pod-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.entity.VoidDrifter> pod = new ArrayList<>();
        water(end, n, 6, -20, sink, () -> {
            pod.clear();
            for (BlockPos p : BlockPos.betweenClosed(x - 26, y - 3, z - 7, x + 26, y + 12, z + 30)) { // room to swim and to leap
                boolean rim = Math.abs(p.getX() - x) == 26 || p.getZ() == z - 7 || p.getZ() == z + 30;
                end.setBlock(p, p.getY() >= y ? Blocks.AIR.defaultBlockState() : rim || p.getY() < y - 2 ? Blocks.END_STONE.defaultBlockState()
                        : io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
            }
            for (int i = 0; i < 4; i++) {
                var d = (io.github.rowena151.endoverhaul.entity.VoidDrifter) FilmTour.bring(end, "endoverhaul:void_drifter", i == 3 ? ",Age:-24000" : "", x - 7 - i % 2 * 3, z + 3 + i * 5, -90);
                d.setLarge(i == 0);
                d.swimTo(-90, 100);
                pod.add(d);
            }
        });
        sink.add(n + "swim", List.of(), 40, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 5, z + 8);
            FilmTour.roll("pod");
        });
        sink.add(n + "breach", List.of(), 260, () -> {
            boolean up = false;
            for (var d : pod) if (!up && (up = d.breach())) d.pod().follow();
            say("breach", up);
        });
        sink.add(n + "bolt", List.of(), 120, () -> pod.get(1).pod().bolt(pod.get(1).position().add(0, 0, -3)));
        end(n, sink);
    }

    /** What a Void Drifter does about a player, on the tears ({@code antic-void_drifter} films it on dry land, where it does none of it). */
    private static void anticDrifter(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-anticdrifter-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        var it = new io.github.rowena151.endoverhaul.entity.VoidDrifter[1];
        // it takes no notice of a spectator: the player stands on a block nobody sees
        water(end, n, 3.6, -8, sink, () -> {
            for (BlockPos p : BlockPos.betweenClosed(x - 26, y - 3, z - 7, x + 26, y + 12, z + 30)) {
                boolean rim = Math.abs(p.getX() - x) == 26 || p.getZ() == z - 7 || p.getZ() == z + 30;
                end.setBlock(p, p.getY() >= y ? Blocks.AIR.defaultBlockState() : rim || p.getY() < y - 2 ? Blocks.END_STONE.defaultBlockState()
                        : io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
            }
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) end.setBlock(new BlockPos(x + dx, y + 1, z - 8 + dz), Blocks.BARRIER.defaultBlockState(), 2);
            it[0] = (io.github.rowena151.endoverhaul.entity.VoidDrifter) FilmTour.bring(end, "endoverhaul:void_drifter", ",Large:1b", x + 3, z + 3, 100);
        });
        sink.add(n + "set2", List.of("gamemode creative @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2) + " " + (z - 7.5) + " 0 12"), 30, () -> {
            FilmTour.follow(it[0]);
            FilmTour.roll("anticdrifter");
        });
        for (var a : io.github.rowena151.endoverhaul.alive.antic.Antics.of(io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get())) sink.add(n + a.clip(), List.of(), a.ticks() + (a.clip().startsWith("gather") ? 90 : 40), () -> {
            it[0].setDeltaMovement(Vec3.ZERO);
            it[0].moveTo(x + 3, it[0].getY(), z + 3, 110, 0);
            it[0].swimTo(110, 60);
            say("drifter " + a.clip() + " (" + a.cue() + ")", io.github.rowena151.endoverhaul.alive.antic.Antics.ask(it[0], a.clip()));
        });
        sink.add(n + "back", List.of("gamemode spectator @s"), 2, () -> {});
        end(n, sink);
    }

    /** What young and tamed Vaulters, and Grazers, do about a player; a new one for each, so none has wandered off ({@code antic-vaulter} has a wild grown one). */
    private static void anticFresh(ServerLevel end, String name, String type, double back, VisualPassTour.Sink sink, String... clips) {
        String n = "film-" + name + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 1.5 - back) + " 0 8"), 30, () -> stage(end, 14));
        for (String clip : clips) {
            boolean own = clip.equals("arch_glad"), grown = own || type.endsWith("grazer");
            sink.add(n + clip, List.of("tick rate 10"), 105, () -> {
                cast.forEach(Entity::discard);
                cast.clear();
                var m = (PathfinderMob) FilmTour.bring(end, type, grown ? "" : ",Age:-24000", x + 0.5, z + 1.5, 200);
                cast.add(m);
                if (own) ((io.github.rowena151.endoverhaul.entity.Vaulter) m).tame(end.players().getFirst());
                FilmTour.follow(m);
                if (clip.equals(clips[0])) FilmTour.roll(name);
                say(name + " " + clip, io.github.rowena151.endoverhaul.alive.antic.Antics.ask(m, clip));
            });
        }
        sink.add(n + "back", List.of("gamemode spectator @s"), 2, () -> {});
        end(n, sink);
    }

    /** Two Void Drifters greet, two young ones play, and all lie low under a dragon. */
    private static void podMeet(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-podmeet-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.entity.VoidDrifter> pod = new ArrayList<>();
        water(end, n, 5, -9, sink, () -> {
            pod.clear();
            for (BlockPos p : BlockPos.betweenClosed(x - 26, y - 3, z - 7, x + 26, y + 12, z + 30)) {
                boolean rim = Math.abs(p.getX() - x) == 26 || p.getZ() == z - 7 || p.getZ() == z + 30;
                end.setBlock(p, p.getY() >= y ? Blocks.AIR.defaultBlockState() : rim || p.getY() < y - 2 ? Blocks.END_STONE.defaultBlockState()
                        : io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
            }
            for (int i = 0; i < 4; i++) {
                boolean young = i > 1;
                var d = (io.github.rowena151.endoverhaul.entity.VoidDrifter) FilmTour.bring(end, "endoverhaul:void_drifter", young ? ",Age:-24000" : "", x + (i % 2 == 0 ? -5 : 5), z + (young ? 0 : 7), i % 2 == 0 ? -90 : 90);
                d.setLarge(!young);
                pod.add(d);
            }
        });
        sink.add(n + "greet", List.of(), 320, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.5, z + 5);
            FilmTour.roll("podmeet");
            say("greet", pod.get(0).pod().meet(pod.get(1)));
            say("play", pod.get(2).pod().meet(pod.get(3)));
        });
        sink.add(n + "low", List.of(), 170, () -> {
            Entity d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 22, z + 4, 90, 0);
            ((net.minecraft.world.entity.Mob) d).setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 60, () -> FilmTour.strikeDragons(end));
        end(n, sink);
    }

    /** An End Brewer bursts out as an Ingestor beside three others, and shrinks back. */
    private static void burst(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-burst-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 0.6) + " " + (z - 5.5) + " 0 8"), 30, () -> stage(end, 6));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.0, z + 2.0);
            cast.clear();
            for (int i = 0; i < 3; i++) cast.add((PathfinderMob) FilmTour.bring(end, "endoverhaul:end_brewer", "", x - 2.5 + i * 2.6, z + i % 2 * -1.2, i * 80));
        });
        sink.add(n + "swell", List.of(), 220, () -> {
            FilmTour.roll("burst");
            FilmTour.bring(end, "endoverhaul:end_brewer", ",Swell:7,Changing:1b", x + 0.5, z + 3.5, 180);
        });
        sink.add(n + "shrink", List.of(), 300, () -> end.getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.Ingestor.class, cast.get(0).getBoundingBox().inflate(16)).forEach(io.github.rowena151.endoverhaul.brewer.Ingestor::shrink));
        sink.add(n + "hurt", List.of(), 80, () -> cast.get(2).hurt(end.damageSources().generic(), 0.5F));
        end(n, sink);
    }

    /** Chorus Moths settle on their perches and sleep, till a noise sends them up. */
    private static void moths(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-moths-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 0.6) + " " + (z - 4.0) + " 0 8"), 30, () -> {
            stage(end, 6);
            for (int i = 0; i < 3; i++) end.setBlock(new BlockPos(x - 2 + i * 2, y, z + i % 2), Blocks.END_ROD.defaultBlockState(), 2);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.3, z + 0.5);
            cast.clear();
            for (int i = 0; i < 3; i++) cast.add((PathfinderMob) FilmTour.bring(end, "endoverhaul:chorus_moth", "", x - 2 + i * 2.2, z + 2.5, i * 100));
            cast.forEach(m -> Minds.of(m).settle());
        });
        sink.add(n + "sleep", List.of(), 620, () -> FilmTour.roll("moths"));
        sink.add(n + "noise", List.of(), 80, () -> {
            say("asleep", cast.stream().anyMatch(m -> ((io.github.rowena151.endoverhaul.prey.ChorusMoth) m).sleeping()));
            say("noise", Minds.hear(end, new Vec3(x - 6, y + 1, z + 3), 16) > 0);
        });
        end(n, sink);
    }

    /** Tear Cubes play, one climbs up on a big one, they sleep, a noise wakes them, and they lie flat under a dragon. */
    private static void cubeLife(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-cubelife-", nbt = ",MergeCooldown:99999,DrinkCooldown:99999,Size:";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.pond.TearCube> cubes = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.0) + " " + (z - 6.0) + " 0 8"), 30, () -> stage(end, 6));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.0, z + 2.0);
            cubes.clear();
            int[][] at = {{-3, 0, 1}, {-1, 3, 1}, {1, -1, 0}, {4, 3, 3}};
            for (int[] a : at) cubes.add((io.github.rowena151.endoverhaul.pond.TearCube) FilmTour.bring(end, "endoverhaul:tear_cube", nbt + a[2], x + a[0], z + a[1], 180));
        });
        sink.add(n + "meet", List.of(), 460, () -> {
            FilmTour.roll("cubelife");
            say("play", cubes.get(0).company().meet(cubes.get(1), io.github.rowena151.endoverhaul.alive.CubeCompany.Way.PLAY));
            say("climb", cubes.get(2).company().meet(cubes.get(3), io.github.rowena151.endoverhaul.alive.CubeCompany.Way.CLIMB));
        });
        sink.add(n + "sleep", List.of(), 200, () -> {
            cubes.get(2).stopRiding();
            cubes.forEach(c -> {
                EndOverhaul.LOGGER.info("FILM cube {}", c.company().about());
                c.company().settle();
            });
        });
        sink.add(n + "noise", List.of(), 140, () -> {
            cubes.forEach(c -> EndOverhaul.LOGGER.info("FILM cube {}", c.company().about()));
            say("noise", Minds.hear(end, new Vec3(x - 5, y + 1, z + 1), 16) > 0);
        });
        sink.add(n + "dragon", List.of(), 160, () -> {
            Entity d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 22, z + 4, 90, 0);
            ((net.minecraft.world.entity.Mob) d).setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 60, () -> FilmTour.strikeDragons(end));
        end(n, sink);
    }

    /** A Wyrm curled in a hollow lifts its head at a noise and makes off at the next; then two spiral up round each other. */
    private static void wyrmLife(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-wyrmlife-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.entity.Wyrm> wyrms = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.6) + " " + (z - 2.6) + " 0 8"), 30, () -> {
            stage(end, 10);
            for (int i = -1; i <= 1; i++) end.setBlock(new BlockPos(x + i, y, z + 2), Blocks.END_STONE.defaultBlockState(), 2);
            for (int i = -1; i <= 1; i += 2) end.setBlock(new BlockPos(x + i, y, z + 1), Blocks.END_STONE.defaultBlockState(), 2);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.5, z + 1.5);
            wyrms.clear();
            var w = (io.github.rowena151.endoverhaul.entity.Wyrm) FilmTour.bring(end, "endoverhaul:wyrm", "", x + 0.5, z + 1.5, 160);
            w.curlUp(new BlockPos(x, y, z + 1), 9999);
            wyrms.add(w);
        });
        sink.add(n + "rest", List.of(), 100, () -> FilmTour.roll("wyrmlife"));
        sink.add(n + "stir", List.of(), 60, () -> say("stir", wyrms.get(0).hear(new Vec3(x - 5, y + 1.5, z - 3))));
        sink.add(n + "wake", List.of(), 80, () -> {
            wyrms.get(0).hear(new Vec3(x - 5, y + 1.5, z - 3));
            say("wake", wyrms.get(0).hear(new Vec3(x - 1, y + 1.5, z)) || !wyrms.get(0).isCurled());
        });
        sink.add(n + "dance", List.of(FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 3.5) + " " + (z - 11.0) + " 0 0"), 420, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 5.0, z + 2.0);
            wyrms.forEach(Entity::discard);
            wyrms.clear();
            for (int i = 0; i < 2; i++) {
                var w = (io.github.rowena151.endoverhaul.entity.Wyrm) FilmTour.bring(end, "endoverhaul:wyrm", "", x - 3 + i * 7, z + 2, i * 180);
                w.setPos(w.getX(), y + 2.5, w.getZ());
                wyrms.add(w);
            }
            say("dance", io.github.rowena151.endoverhaul.alive.WyrmRounds.begin(wyrms.get(0), wyrms.get(1)));
        });
        end(n, sink);
    }

    /** Two Liths bow to each other in passing, one gives under a weight, and both play dead under a dragon. */
    private static void lithLife(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-lithlife-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.lith.Lith> liths = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 3.5) + " " + (z - 8.0) + " 0 8"), 30, () -> stage(end, 24));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 2.0, z + 3.0);
            liths.clear();
            for (int i = 0; i < 2; i++) {
                int way = i == 0 ? 1 : -1;
                var lanes = io.github.rowena151.endoverhaul.lith.LithLanes.get(end);
                var lane = lanes.add(new Vec3(x + 0.5 - 30 * way, y + 1.5, z + i * 7), new Vec3(x + 0.5 + 30 * way, y + 1.5, z + i * 7),
                        i == 0 ? io.github.rowena151.endoverhaul.lith.LithVariant.BARE : io.github.rowena151.endoverhaul.lith.LithVariant.SHELF, 100, end.getGameTime() - 30000);
                along(end, lane, 0.42);
                var l = io.github.rowena151.endoverhaul.lith.LithManager.spawn(end, lane, end.getGameTime(), false);
                l.addTag("film");
                liths.add(l);
            }
        });
        sink.add(n + "greet", List.of(), 130, () -> {
            FilmTour.roll("lithlife");
            liths.forEach(l -> l.manners().sociable());
            say("greet", liths.get(0).manners().greet(liths.get(1)));
        });
        sink.add(n + "settle", List.of(), 50, () -> liths.get(0).triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "settle"));
        sink.add(n + "dragon", List.of(), 100, () -> {
            liths.forEach(l -> along(end, io.github.rowena151.endoverhaul.lith.LithLanes.get(end).lane(l.laneId()), 0.48));
            Entity d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 24, z + 4, 90, 0);
            ((net.minecraft.world.entity.Mob) d).setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 90, () -> {
            say("dead", liths.stream().allMatch(l -> l.mode() == io.github.rowena151.endoverhaul.lith.Lith.STILL));
            FilmTour.strikeDragons(end);
        });
        sink.add(n + "leave", List.of(), 2, () -> liths.forEach(l -> {
            io.github.rowena151.endoverhaul.lith.LithLanes.get(end).removeLane(l.laneId());
            l.discard();
        }));
        end(n, sink);
    }

    /** Sets a lane's Lith {@code part} of the way over, on its way out. */
    private static void along(ServerLevel end, io.github.rowena151.endoverhaul.lith.LithLanes.Lane lane, double part) {
        lane.held = end.getGameTime() - io.github.rowena151.endoverhaul.lith.LithPath.clockFor(lane.length(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lithSpeed(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lithPause(), part, true);
    }

    /** Two that meet (alive/Encounters). */
    private static void meet(ServerLevel end, List<String> onlys, String name, String who, String whoNbt, String whom, String whomNbt, double dist, int ticks, VisualPassTour.Sink sink) {
        String n = "film-meet-" + name + "-";
        if (!wanted(onlys, n)) return;
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 0.4) + " " + (z + 0.5 - dist) + " 0 8"), 30, () -> {
            stage(end, 10);
            if (who.endsWith("the_first")) still(end);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.3, z + 1.0);
            cast.clear();
            cast.add((PathfinderMob) FilmTour.bring(end, who, whoNbt, x - 3.5, z + 1, -90));
            other = FilmTour.bring(end, whom, whomNbt, x + 2.5, z + 1, 90);
            if (List.of("vault", "pounce", "whack", "regard", "lead", "reach", "kin", "kin_lamp").contains(name)) FilmTour.follow(name.equals("vault") ? other : cast.get(0)); // these go about
            if (name.equals("teach")) ((io.github.rowena151.endoverhaul.crawler.SeamCrawler) other).setHatchling(true);
            if (name.equals("creep")) ((io.github.rowena151.endoverhaul.prey.ChorusMoth) other).setResting(true);
        });
        sink.add(n + "meet", List.of(), ticks, () -> {
            FilmTour.roll("meet-" + name);
            say(name, io.github.rowena151.endoverhaul.alive.Encounters.ask(cast.get(0), name, other));
        });
        end(n, sink);
    }

    /** The domain over the set is given up: from a living one a First phases out, or is caught and turns. */
    private static void still(ServerLevel end) {
        var d = io.github.rowena151.endoverhaul.domain.Domains.livingAt(end, FilmTour.X, FilmTour.Z);
        if (d != null) io.github.rowena151.endoverhaul.domain.DomainRegistry.get(end.getServer()).setState(d, io.github.rowena151.endoverhaul.domain.DomainState.ABANDONED, end.getGameTime());
    }

    /** What {@code who} does about a player, one after the other, done to the camera: {@code show-<name>}. */
    private static void antics(ServerLevel end, List<String> onlys, String name, String who, String nbt, VisualPassTour.Sink sink, String... clips) {
        String n = "film-show-" + name + "-";
        if (!wanted(onlys, n)) return;
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        double back = who.endsWith("keeper") ? 8 : 7.5;
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 1.0 - back) + " 0 8"), 30, () -> {
            stage(end, 14);
            still(end);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 30, () -> {
            other = FilmTour.bring(end, who, nbt, x + 0.5, z + 1.5, 160);
            FilmTour.fixed = null;
            FilmTour.follow(other);
            FilmTour.roll("show-" + name);
        });
        for (String clip : clips) sink.add(n + clip, List.of(), 130, () -> say(name + " " + clip, io.github.rowena151.endoverhaul.alive.antic.Antics.ask(other, clip)));
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, FilmTour::cut);
    }

    /** A Shellward awake, then shut at its post: peeking, caught at it, bowed to. */
    private static void ward(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-ward-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 3.0) + " 0 8"), 30, () -> stage(end, 14));
        sink.add(n + "roll", List.of("tick rate 10"), 45, () -> {
            other = FilmTour.bring(end, "endoverhaul:shellward", "", x + 0.5, z + 1.5, 160);
            FilmTour.fixed = null;
            FilmTour.follow(other);
            FilmTour.roll("ward");
        });
        for (String clip : List.of("dormant_bow", "dormant_peek")) sink.add(n + clip, List.of(), clip.endsWith("peek") ? 175 : 85, () -> say(clip, ((io.github.rowena151.endoverhaul.entity.Shellward) other).showAtPost(clip)));
        sink.add(n + "peek2", List.of(), 70, () -> say("peek, to be caught", ((io.github.rowena151.endoverhaul.entity.Shellward) other).showAtPost("dormant_peek")));
        sink.add(n + "caught", List.of(), 50, () -> io.github.rowena151.endoverhaul.alive.antic.Antics.play(other, "dormant_caught", 34));
        sink.add(n + "wake", List.of(), 70, () -> ((io.github.rowena151.endoverhaul.entity.Shellward) other).wake(null));
        for (String clip : List.of("rear_up", "lid_bow", "stare_back")) sink.add(n + clip, List.of(), 100, () -> say(clip, io.github.rowena151.endoverhaul.alive.antic.Antics.ask(other, clip)));
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, FilmTour::cut);
    }

    private static net.minecraft.world.entity.Mob other;

    /** The top block of the floor at x, z. */
    private static BlockPos ground(ServerLevel end, int x, int z) {
        BlockPos p = new BlockPos(x, FilmTour.Y + 2, z);
        while (end.getBlockState(p).isAir() || end.getBlockState(p).is(Blocks.LIGHT)) p = p.below();
        return p;
    }

    /** A Shardmole finds ore; moths in a wheat field; a Shellless pulls a shell on. */
    private static void uses(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-uses-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        var mole = new io.github.rowena151.endoverhaul.prey.Shardmole[1];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z - 3) + " 0 15"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.6, z + 1);
            mole[0] = (io.github.rowena151.endoverhaul.prey.Shardmole) FilmTour.bring(end, "endoverhaul:shardmole", "", x - 2.5, z + 1, -90);
        });
        sink.add(n + "ore", List.of(), 330, () -> {
            FilmTour.roll("uses");
            BlockPos ore = ground(end, x + 2, z + 1).below(2);
            end.setBlockAndUpdate(ore, Blocks.DIAMOND_ORE.defaultBlockState());
            mole[0].seek(ore);
        });
        sink.add(n + "light", List.of(), 20, () -> {
            for (int i = -3; i <= 3; i += 2) end.setBlockAndUpdate(ground(end, x + i, z + 1).above(4), Blocks.LIGHT.defaultBlockState()); // wheat won't stand in the dark
        });
        sink.add(n + "field", List.of(FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2.2) + " " + (z - 5) + " 0 25"), 5, () -> {
            mole[0].discard();
            for (int i = -3; i <= 3; i++) for (int j = 0; j < 4; j++) {
                BlockPos p = ground(end, x + i, z + j);
                end.setBlock(p, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                end.setBlock(p.above(), Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 2 + (i + j + 9) % 4), 2);
            }
            for (int i = 0; i < 4; i++) FilmTour.bring(end, "endoverhaul:chorus_moth", "", x - 2.5 + i * 1.6, z + 1.5, 0);
        });
        sink.add(n + "moths", List.of(), 500, () -> {});
        sink.add(n + "clear", List.of(), 5, () -> {
            for (Entity m : end.getEntitiesOfClass(io.github.rowena151.endoverhaul.prey.ChorusMoth.class, new net.minecraft.world.phys.AABB(x - 20, y - 5, z - 20, x + 20, y + 20, z + 20))) m.discard();
            for (int i = -3; i <= 3; i++) for (int j = 0; j < 4; j++) {
                BlockPos p = ground(end, x + i, z + j);
                if (end.getBlockState(p).is(Blocks.WHEAT)) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                end.setBlock(ground(end, x + i, z + j), Blocks.PURPUR_BLOCK.defaultBlockState(), 2);
            }
            ((io.github.rowena151.endoverhaul.shellless.ShelllessShulker) FilmTour.bring(end, "endoverhaul:shellless_shulker", "", x + 0.5, z + 1, 180)).don();
        });
        sink.add(n + "shell", List.of(), 130, () -> {});
        end(n, sink);
    }

    /** Three Moonfish led by a walker, then let go to school there; and a Dolphin racing a Tideray in a tank. */
    private static void led(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-led-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<Mob> fish = new ArrayList<>();
        Mob[] who = new Mob[1];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2) + " " + (z - 4) + " 0 0"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 30, () -> {
            FilmTour.fixed = new Vec3(x - 2, y + 2.4, z + 1);
            fish.clear();
            who[0] = FilmTour.bring(end, "minecraft:villager", "", x - 4.5, z + 1, -90);
            for (int i = 0; i < 3; i++) {
                Mob m = FilmTour.bring(end, "endoverhaul:moonfish", "", x - 5.5 + i, z + 1, -90);
                m.moveTo(m.getX(), y + 3, m.getZ());
                m.setLeashedTo(who[0], true);
                fish.add(m);
            }
        });
        sink.add(n + "walk", List.of(), 170, () -> {
            FilmTour.roll("led");
            FilmTour.follow(fish.get(0));
            who[0].getNavigation().moveTo(x + 4.5, y, z + 1, 0.5);
        });
        sink.add(n + "go", List.of(), 160, () -> {
            for (Mob m : fish) m.dropLeash(true, false);
        });
        sink.add(n + "tank", List.of(FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 3) + " " + (z - 3) + " 0 0"), 20, () -> {
            for (Mob m : fish) m.discard();
            who[0].discard();
            for (BlockPos p : BlockPos.betweenClosed(x - 9, y, z - 5, x + 9, y + 7, z + 11)) {
                boolean wall = p.getX() == x - 9 || p.getX() == x + 9 || p.getZ() == z - 5 || p.getZ() == z + 11;
                end.setBlock(p, (wall ? Blocks.GLASS : p.getY() < y + 6 ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
            }
            Mob ray = FilmTour.bring(end, "endoverhaul:tideray", "", x + 1.5, z + 3, 90), dolphin = FilmTour.bring(end, "minecraft:dolphin", "", x - 2.5, z + 3, 90);
            ray.moveTo(ray.getX(), y + 3, ray.getZ());
            dolphin.moveTo(dolphin.getX(), y + 3, dolphin.getZ());
            who[0] = dolphin;
            fish.set(0, ray);
            FilmTour.follow(ray);
        });
        sink.add(n + "race", List.of(), 340, () -> io.github.rowena151.endoverhaul.alive.Encounters.ask((net.minecraft.world.entity.PathfinderMob) who[0], "race", fish.get(0)));
        end(n, sink);
    }

    /** Water {@code deep} blocks deep behind glass, or none of it. */
    private static void tank(ServerLevel end, int deep) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        for (BlockPos p : BlockPos.betweenClosed(x - 9, y, z - 7, x + 9, y + 9, z + 11)) {
            boolean wall = p.getX() == x - 9 || p.getX() == x + 9 || p.getZ() == z - 7 || p.getZ() == z + 11;
            end.setBlock(p, (deep == 0 || !wall && p.getY() >= y + deep ? Blocks.AIR : wall ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), 2);
        }
    }

    /** What swims, five of them, and all that one of them does about a player, done to the camera; what a shoal does as one runs through the rest. */
    private static void shoal(ServerLevel end, String id, boolean wet, VisualPassTour.Sink sink) {
        String n = "film-school-" + id + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<Mob> fish = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 3.5) + " 0 8", "effect give @s minecraft:water_breathing infinite 0 true", "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> {
            stage(end, 14);
            if (wet) tank(end, 7);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 30, () -> {
            fish.clear();
            for (int i = 0; i < 5; i++) {
                Mob m = FilmTour.bring(end, "endoverhaul:" + id, "", x + 0.5 + (i + 1) / 2 * (i % 2 == 0 ? 1.7 : -1.7), z + 1 + i * 0.8, 180);
                m.moveTo(m.getX(), y + 2.2 + i % 3 * 0.6, m.getZ(), 180, 0);
                fish.add(m);
            }
            FilmTour.fixed = null;
            FilmTour.follow(fish.get(0));
            FilmTour.roll("school-" + id);
        });
        var type = EntityType.byString("endoverhaul:" + id).orElseThrow();
        for (var a : io.github.rowena151.endoverhaul.alive.antic.Antics.of(type)) sink.add(n + a.clip(), List.of(), a.ticks() + 50, () -> {
            Mob m = fish.get(0);
            m.moveTo(x + 0.5, y + 2.2, z + 1, 180, 0);
            m.setDeltaMovement(Vec3.ZERO);
            say(id + " " + a.clip(), io.github.rowena151.endoverhaul.alive.antic.Antics.ask(m, a.clip()));
        });
        sink.add(n + "clear", List.of("effect clear @s", "gamemode spectator @s"), 5, () -> {
            fish.forEach(Entity::discard);
            if (wet) tank(end, 0);
        });
        end(n, sink);
    }

    /** What a Knucklebone does about a player who sneaks, and then, shut in, about one who does not. */
    private static void crab(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-crabantics-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        io.github.rowena151.endoverhaul.boneshoals.Knucklebone[] k = new io.github.rowena151.endoverhaul.boneshoals.Knucklebone[1];
        java.util.function.Consumer<Boolean> low = b -> end.players().forEach(p -> p.setShiftKeyDown(b));
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 2.2) + " 0 8"), 30, () -> stage(end, 14));
        sink.add(n + "roll", List.of("tick rate 10"), 20, () -> {
            low.accept(true);
            k[0] = (io.github.rowena151.endoverhaul.boneshoals.Knucklebone) FilmTour.bring(end, "endoverhaul:knucklebone", "", x + 0.5, z + 1.5, 160);
            FilmTour.fixed = null;
            FilmTour.follow(k[0]);
            FilmTour.roll("crabantics");
        });
        for (String clip : List.of("seen_rear", "bow_claws", "treat_measure")) sink.add(n + clip, List.of(), 95, () -> {
            low.accept(true);
            k[0].moveTo(x + 0.5, y, z + 1.5, 160, 0);
            say("knucklebone " + clip, io.github.rowena151.endoverhaul.alive.antic.Antics.ask(k[0], clip));
        });
        for (String clip : io.github.rowena151.endoverhaul.boneshoals.BoneTricks.CLIPS) sink.add(n + clip, List.of(), 95, () -> {
            low.accept(false);
            say("knucklebone " + clip, k[0].tricks().ask(clip));
        });
        end(n, sink);
    }

    /** A Knucklebone comes to look at the camera, which keeps low, stirs once, and stands up in the end. */
    private static void crabVisit(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-crabvisit-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        var k = new io.github.rowena151.endoverhaul.boneshoals.Knucklebone[1];
        java.util.function.Consumer<Boolean> low = b -> end.players().forEach(p -> p.setShiftKeyDown(b));
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 2) + " 0 12"), 30, () -> stage(end, 14));
        sink.add(n + "roll", List.of("tick rate 10"), 90, () -> {
            low.accept(true);
            k[0] = (io.github.rowena151.endoverhaul.boneshoals.Knucklebone) FilmTour.bring(end, "endoverhaul:knucklebone", "", x + 0.8, z + 2.2, 180);
            FilmTour.follow(k[0]);
            FilmTour.roll("crabvisit");
        });
        sink.add(n + "come", List.of(), 45, () -> say("crabvisit", k[0].company().visit(end.players().getFirst())));
        sink.add(n + "stir", List.of(), 330, () -> end.players().getFirst().swing(net.minecraft.world.InteractionHand.MAIN_HAND, true));
        sink.add(n + "again", List.of(), 170, () -> {
            k[0].moveTo(x + 0.6, y, z + 0.6, 180, 0);
            say("crabvisit again", k[0].company().visit(end.players().getFirst()));
        });
        sink.add(n + "stand", List.of(), 80, () -> low.accept(false));
        end(n, sink);
    }

    /** Two Knucklebones size each other up and trade houses. */
    private static void crabMeet(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-crabmeet-";
        var two = crabPair(end, n, 2.2, sink);
        sink.add(n + "trade", List.of(), 330, () -> {
            FilmTour.roll("crabmeet");
            say("crabmeet", two.get(0).company().meetToTrade(two.get(1)));
        });
        end(n, sink);
    }

    /** They knock as the breath goes by; a dragon goes over, and they are bones; one eye, and it is gone. */
    private static void crabDread(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-crabdread-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        var two = crabPair(end, n, 1.3, sink);
        sink.add(n + "knock", List.of(), 90, () -> {
            FilmTour.roll("crabdread");
            two.get(0).company().breathPasses(5);
            two.get(1).company().breathPasses(14);
        });
        sink.add(n + "over", List.of(), 150, () -> {
            Mob d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 16, z + 5, 90, 0);
            d.setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 170, () -> FilmTour.strikeDragons(end));
        end(n, sink);
    }

    /** Two in houses of different kinds, {@code apart} to each side of the middle, and the camera low before them. */
    private static List<io.github.rowena151.endoverhaul.boneshoals.Knucklebone> crabPair(ServerLevel end, String n, double apart, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.boneshoals.Knucklebone> two = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y - 0.4) + " " + (z - 2.4) + " 0 12"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.45, z + 1);
            two.clear();
            for (int i = 0; i < 2; i++) {
                var k = (io.github.rowena151.endoverhaul.boneshoals.Knucklebone) FilmTour.bring(end, "endoverhaul:knucklebone", ",House:" + i * 2 + "b", x + 0.5 + (2 * i - 1) * apart, z + 1, i == 0 ? -90 : 90);
                k.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
                two.add(k);
            }
        });
        return two;
    }

    /** A Rasp and somebody it knows. It is put back between the two, for it soon glides off. */
    private static void rasp(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-raspantics-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] r = new Mob[1];
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 2.2) + " 0 8"), 30, () -> stage(end, 14));
        for (String clip : List.of("treat_taste", "friend_rub")) {
            sink.add(n + clip + "-set", List.of("tick rate 10"), 80, () -> { // it has seen them first
                if (r[0] != null) r[0].discard();
                int[] who = net.minecraft.core.UUIDUtil.uuidToIntArray(end.players().getFirst().getUUID());
                r[0] = FilmTour.bring(end, "endoverhaul:rasp", clip.equals("friend_rub") ? ",Friend:[I;" + who[0] + "," + who[1] + "," + who[2] + "," + who[3] + "]" : "", x + 0.5, z + 1.5, 130);
                ((io.github.rowena151.endoverhaul.rasp.Rasp) r[0]).hold(170);
                FilmTour.fixed = null;
                FilmTour.follow(r[0]);
                if (clip.equals("treat_taste")) FilmTour.roll("raspantics");
            });
            sink.add(n + clip, List.of(), 85, () -> say("rasp " + clip, io.github.rowena151.endoverhaul.alive.antic.Antics.ask(r[0], clip)));
        }
        end(n, sink);
    }

    /** A Dolphin races a Tideray, seen from the water beside them. */
    private static void race(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-meet-race-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] two = new Mob[2];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2) + " " + (z - 5) + " 0 0"), 30, () -> {
            stage(end, 14);
            tank(end, 6);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 20, () -> {
            two[0] = FilmTour.bring(end, "minecraft:dolphin", "", x - 2.5, z + 3, 90);
            two[1] = FilmTour.bring(end, "endoverhaul:tideray", "", x + 1.5, z + 3, 90);
            for (Mob m : two) m.moveTo(m.getX(), y + 3, m.getZ());
            FilmTour.fixed = null;
            FilmTour.follow(two[1]);
            FilmTour.roll("meet-race");
        });
        sink.add(n + "race", List.of(), 350, () -> say("race", io.github.rowena151.endoverhaul.alive.Encounters.ask((PathfinderMob) two[0], "race", two[1])));
        sink.add(n + "clear", List.of("effect clear @s"), 5, () -> {
            for (Mob m : two) m.discard();
            tank(end, 0);
        });
        end(n, sink);
    }

    /** A Chime Crawler is tuned and rings at a Zombie; a tended Wyrm's shadow hunts one; a small Lith is fed breath till it is grown. */
    private static void own(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-own-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] m = new Mob[3];
        io.github.rowena151.endoverhaul.lith.Lith[] lith = new io.github.rowena151.endoverhaul.lith.Lith[1];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.2) + " " + (z - 4) + " 0 12"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.6, z + 1.5);
            m[0] = FilmTour.bring(end, "endoverhaul:chime_crawler", "", x - 1.5, z + 1, -90);
            ((io.github.rowena151.endoverhaul.under.ChimeCrawler) m[0]).tune();
        });
        sink.add(n + "watch", List.of(), 60, () -> FilmTour.roll("own"));
        sink.add(n + "zombie", List.of(), 170, () -> {
            m[1] = EntityType.ZOMBIE.create(end);
            m[1].moveTo(x + 6, y + 0.1, z + 3, 90, 0);
            end.addFreshEntity(m[1]);
            m[1].getNavigation().moveTo(x + 1.5, y, z + 1.5, 0.8);
        });
        sink.add(n + "wyrm", List.of(FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2.6) + " " + (z - 9) + " 0 0"), 100, () -> {
            m[0].discard();
            m[1].discard();
            FilmTour.fixed = new Vec3(x + 0.5, y + 2.6, z + 2);
            m[0] = FilmTour.bring(end, "endoverhaul:wyrm", "", x + 0.5, z + 2, 90);
            m[0].moveTo(x + 0.5, y + 4, z + 2, 90, 0);
            ((io.github.rowena151.endoverhaul.entity.Wyrm) m[0]).setTended(m[0].blockPosition());
            m[0].setNoAi(true);
            var s = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get().create(end);
            s.moveTo(x + 4, y + 8, z + 2, 0, 0);
            end.addFreshEntity(s);
            io.github.rowena151.endoverhaul.entity.WyrmShadows.shade(s);
            s.castBy((io.github.rowena151.endoverhaul.entity.Wyrm) m[0]);
            m[2] = s;
        });
        sink.add(n + "hunt", List.of(), 260, () -> {
            m[1] = FilmTour.bring(end, "minecraft:zombie", "", x - 3, z + 2, 0);
            m[2].setTarget(m[1]);
        });
        sink.add(n + "lith", List.of(FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 4) + " " + (z - 8) + " 0 25"), 40, () -> {
            for (Mob e : m) e.discard();
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.5, z + 2);
            var lanes = io.github.rowena151.endoverhaul.lith.LithLanes.get(end);
            var lane = lanes.add(new Vec3(x - 1.5, y + 0.5, z + 2), new Vec3(x + 30, y + 0.5, z + 2), io.github.rowena151.endoverhaul.lith.LithVariant.SHELF, 100, end.getGameTime());
            lane.held = end.getGameTime();
            lith[0] = io.github.rowena151.endoverhaul.lith.LithManager.spawn(end, lane, end.getGameTime(), false);
        });
        for (int i = 0; i < 4; i++) sink.add(n + "breath" + i, List.of(), 45, () -> {
            var p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DRAGON_BREATH));
            lith[0].interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            say("own", p.getMainHandItem().is(net.minecraft.world.item.Items.GLASS_BOTTLE));
        });
        sink.add(n + "brush", List.of(), 70, () -> lith[0].brush(end, io.github.rowena151.endoverhaul.lith.LithLanes.get(end).lane(lith[0].laneId())));
        sink.add(n + "gone", List.of(), 2, () -> {
            io.github.rowena151.endoverhaul.lith.LithLanes.get(end).removeLane(lith[0].laneId());
            lith[0].discard();
        });
        end(n, sink);
    }

    /** A free Stilled builds up what a Creeper blew out of a wall. */
    private static void work(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-work-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] m = new Mob[2];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2.2) + " " + (z - 5) + " 0 14"), 30, () -> {
            stage(end, 10);
            for (int i = -2; i <= 3; i++) for (int j = 1; j <= 3; j++) end.setBlockAndUpdate(ground(end, x + i, z + 3).above(), (j == 2 && i % 2 == 0 ? Blocks.GLASS : i == -2 || i == 3 ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS).defaultBlockState());
        });
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.6, z + 2);
            m[0] = FilmTour.bring(end, "endoverhaul:stilled", ",Free:1b,Worn:0b,Settled:1b", x - 3.5, z + 1, -60);
            m[1] = FilmTour.bring(end, "minecraft:creeper", ",NoAI:1b", x + 1, z + 1.8, 180);
        });
        sink.add(n + "fuse", List.of(), 50, () -> {
            FilmTour.roll("work");
            ((net.minecraft.world.entity.monster.Creeper) m[1]).ignite();
        });
        sink.add(n + "blast", List.of(), 1, () -> {
            end.explode(m[1], m[1].getX(), m[1].getY() + 1, m[1].getZ(), 2.4F, net.minecraft.world.level.Level.ExplosionInteraction.MOB);
            m[1].discard();
            say("work", ((io.github.rowena151.endoverhaul.stilled.Stilled) m[0]).remembered() > 5);
        });
        sink.add(n + "mend", List.of(), 2000, () -> {});
        sink.add(n + "whole", List.of(), 5, () -> say("work: the wall is whole", ((io.github.rowena151.endoverhaul.stilled.Stilled) m[0]).remembered() == 0));
        end(n, sink);
    }

    /** A hive's Crawlers cut Sugar Cane into a Barrel; a Rasp scrapes copper, and an Armadillo. */
    private static void gather(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-gather-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] m = new Mob[2];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.8) + " " + (z - 3) + " 0 18"), 30, () -> {
            stage(end, 10);
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.9, z + 1.5);
            BlockPos hive = ground(end, x - 2, z + 2).above(2);
            end.setBlockAndUpdate(hive.below(), Blocks.BARREL.defaultBlockState());
            end.setBlockAndUpdate(hive, io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_HIVE.get().defaultBlockState());
            for (int i = 1; i <= 3; i++) {
                BlockPos g = ground(end, x + i, z + 2);
                end.setBlockAndUpdate(g, Blocks.GRASS_BLOCK.defaultBlockState());
                end.setBlockAndUpdate(g.south(), Blocks.WATER.defaultBlockState());
                for (int j = 1; i != 2 && j <= 3; j++) end.setBlockAndUpdate(g.above(j), Blocks.SUGAR_CANE.defaultBlockState());
            }
            for (int i = 0; i < 2; i++) {
                m[i] = FilmTour.bring(end, "endoverhaul:chorus_crawler", "", x - 0.5 + i, z + 0.5 + i * 0.6, -90);
                ((io.github.rowena151.endoverhaul.crawler.ChorusCrawler) m[i]).setHive(hive, true);
            }
        });
        sink.add(n + "cane", List.of("tick rate 10"), 260, () -> FilmTour.roll("gather"));
        sink.add(n + "copper", List.of(FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.8) + " " + (z - 3) + " 0 14"), 420, () -> {
            m[0].discard();
            m[1].discard();
            for (int i = -2; i <= 3; i++) for (int j = 4; j > 0; j--) for (int k = 2; k <= 3; k++) end.setBlock(new BlockPos(x + i, y + j - 1, z + k), Blocks.AIR.defaultBlockState(), 2);
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.2, z + 2);
            for (int i = -1; i <= 2; i++) for (int j = 1; j <= 3; j++) end.setBlockAndUpdate(ground(end, x + i, z + 3).above(), (j == 3 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : Blocks.OXIDIZED_COPPER).defaultBlockState());
            m[0] = FilmTour.bring(end, "endoverhaul:rasp", ",Friend:[I;1,2,3,4]", x - 1.5, z + 0.8, 0);
        });
        sink.add(n + "armadillo", List.of(), 260, () -> {
            m[1] = FilmTour.bring(end, "minecraft:armadillo", "", x + 1.5, z + 0.6, 90);
            say("work: to the Armadillo", ((io.github.rowena151.endoverhaul.rasp.Rasp) m[0]).toArmadillo(end));
        });
        end(n, sink);
    }

    /** Wild End Brewers, each with a clump of its own colour, and what two of them leave when struck down. */
    private static void wildBrewers(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-wildbrewers-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] m = new Mob[4];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.2) + " " + (z - 4) + " 0 12"), 30, () -> {
            stage(end, 6);
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.6, z + 1.5);
            String[] potions = {"minecraft:healing", "minecraft:slow_falling", "endoverhaul:drifting"};
            for (int i = 0; i < m.length; i++)
                m[i] = FilmTour.bring(end, "endoverhaul:end_brewer", ",Feral:1b" + (i < 3 ? ",BrewState:2,Clumps:1,Potion:\"" + potions[i] + "\"" : ""), x - 2 + i * 1.6, z + 1.5, 180);
        });
        sink.add(n + "wander", List.of("tick rate 10"), 160, () -> FilmTour.roll("wildbrewers"));
        sink.add(n + "struck", List.of(), 160, () -> {
            end.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT).set(true, end.getServer()); // films go without
            for (int i : new int[] {1, 3}) m[i].hurt(end.damageSources().genericKill(), 100);
        });
        sink.add(n + "rule", List.of("gamerule doMobLoot false"), 5, () -> {});
        end(n, sink);
    }

    /** What a creature does about a player in a state of its own ({@code alive/antic/SideWatch}), to the camera; {@code giant}: its size, or 0. */
    private static void side(ServerLevel end, List<String> onlys, String name, String who, String nbt, double giant, double back, List<io.github.rowena151.endoverhaul.alive.antic.Antic> rows, VisualPassTour.Sink sink) {
        String n = "film-side-" + name + "-";
        if (!wanted(onlys, n)) return;
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        net.minecraft.world.entity.Mob[] m = {null};
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 1.0 - back) + " 0 8"), 30, () -> stage(end, 20));
        sink.add(n + "roll", List.of("tick rate 10"), 30, () -> {
            m[0] = FilmTour.bring(end, "endoverhaul:" + who, nbt, x + 0.5, z + 1.5, 160);
            if (giant > 0 && m[0] instanceof io.github.rowena151.endoverhaul.puffwisp.Puffwisp p) {
                p.makeGiant(giant);
                p.moveTo(p.getX(), y + 3.5, p.getZ(), 180, 0);
            }
            FilmTour.follow(m[0]);
            FilmTour.roll("side-" + name);
        });
        for (var a : rows) sink.add(n + a.clip(), List.of(), a.ticks() + 45, () -> {
            m[0].getNavigation().stop();
            m[0].moveTo(x + 0.5, giant > 0 ? y + 3.5 : y, z + 1.5, 180, 0);
            say(name + " " + a.clip(), io.github.rowena151.endoverhaul.alive.antic.SideWatch.ask(m[0], a.clip()));
        });
        end(n, sink);
    }

    /** An Ingestor with something to pour calls an empty Brewer over. */
    private static void callOver(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-callover-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.4) + " " + (z - 7.0) + " 0 10"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 330, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.9, z + 1.5);
            FilmTour.bring(end, "endoverhaul:ingestor", ",Stock:3,Seed:{id:\"minecraft:phantom_membrane\",count:1}", x - 3, z + 2, -120);
            FilmTour.bring(end, "endoverhaul:end_brewer", "", x + 4, z + 1, 150);
            FilmTour.roll("callover");
        });
        end(n, sink);
    }

    /** A wild one's day: it picks at a sprout, brews that, carries it and drinks it. */
    private static void brewerDay(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-brewerday-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        io.github.rowena151.endoverhaul.brewer.EndBrewer[] b = {null};
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 1.0) + " " + (z - 2.5) + " 0 12"), 30, () -> {
            stage(end, 6);
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.6, z + 1.5);
            for (int i : new int[] {0, 2, 3}) end.setBlock(new net.minecraft.core.BlockPos(x + 2 - i % 2, y, z + i), io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_SPROUTS.get().defaultBlockState(), 2);
            b[0] = (io.github.rowena151.endoverhaul.brewer.EndBrewer) FilmTour.bring(end, "endoverhaul:end_brewer", ",Feral:1b,Loose:1b", x - 2, z + 1.5, 180);
        });
        sink.add(n + "pick", List.of("tick rate 10"), 200, () -> {
            FilmTour.roll("brewerday");
            say("brewerday pick", b[0].brewsNow());
        });
        sink.add(n + "brewed", List.of(), 60, () -> b[0].hurry(1));
        sink.add(n + "drink", List.of(), 100, () -> say("brewerday drink", b[0].brewsNow()));
        end(n, sink);
    }

    /** Two Knucklebones greet and trade houses; they knock as the breath goes by; and a dragon goes over. */
    private static void crabs(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-crabs-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.boneshoals.Knucklebone> two = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 0.3) + " " + (z - 3) + " 0 12"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.4, z + 1);
            two.clear();
            for (int i = 0; i < 2; i++) {
                var k = (io.github.rowena151.endoverhaul.boneshoals.Knucklebone) FilmTour.bring(end, "endoverhaul:knucklebone", ",House:" + i * 2 + "b", x - 1.5 + i * 4, z + 1, i == 0 ? -90 : 90);
                k.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
                two.add(k);
            }
        });
        sink.add(n + "trade", List.of(), 330, () -> {
            FilmTour.roll("crabs");
            say("crabs", two.get(0).company().meetToTrade(two.get(1)));
        });
        sink.add(n + "drum", List.of(), 80, () -> {
            two.get(0).company().breathPasses(5);
            two.get(1).company().breathPasses(14);
        });
        sink.add(n + "dragon", List.of(), 130, () -> {
            Entity d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 22, z + 4, 90, 0);
            ((net.minecraft.world.entity.Mob) d).setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 5, () -> FilmTour.strikeDragons(end));
        end(n, sink);
    }

    /** Two Rasps show off, play tag, and doze side by side. */
    private static void rasps(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-rasps-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.rasp.Rasp> two = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 2.6) + " " + (z - 7) + " 0 12"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.2, z + 1);
            two.clear();
            for (int i = 0; i < 2; i++) {
                var r = (io.github.rowena151.endoverhaul.rasp.Rasp) FilmTour.bring(end, "endoverhaul:rasp", "", x - 1.2 + i * 3, z + 1 + i, 0);
                r.cling(new Vec3(x - 1.2 + i * 3, y + 1, z + 1 + i), new Vec3(0, -4, 0));
                two.add(r);
            }
        });
        sink.add(n + "show", List.of(), 170, () -> {
            FilmTour.roll("rasps");
            say("rasps", two.get(0).company().show(two.get(1)));
        });
        sink.add(n + "chase", List.of(), 260, () -> FilmTour.follow(two.get(1)));
        sink.add(n + "nap", List.of(), 260, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.2, z + 1);
            for (int i = 0; i < 2; i++) {
                two.get(i).company().stop();
                two.get(i).cling(new Vec3(x - 1 + i * 2.5, y + 1, z + 1), new Vec3(0, -4, 0));
            }
            say("nap", two.get(0).company().nap(two.get(1)));
        });
        end(n, sink);
    }

    /** A Rasp along for the ride on a Skyray. */
    private static void raspRide(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-raspride-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 11) + " " + (z - 4) + " 0 30"), 30, () -> stage(end, 10));
        sink.add(n + "roll", List.of("tick rate 10"), 260, () -> {
            var ray = io.github.rowena151.endoverhaul.skylife.Skyfish.place(end, io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get(),
                    io.github.rowena151.endoverhaul.skylife.Skyfish.Species.SKYRAY, new Vec3(x, y + 5, z + 3), 3).get(0);
            ray.addTag("film");
            ray.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(1.35);
            FilmTour.fixed = null;
            var r = (io.github.rowena151.endoverhaul.rasp.Rasp) FilmTour.bring(end, "endoverhaul:rasp", "", x, z + 3, 0);
            r.board(ray);
            FilmTour.follow(r);
            FilmTour.roll("raspride");
        });
        end(n, sink);
    }

    /** Tear Frogs round a pool: one croaks and the others answer; then somebody comes. */
    private static void frogs(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-frogs-";
        int x = FilmTour.X, z = FilmTour.Z;
        List<io.github.rowena151.endoverhaul.pond.TearFrog> frogs = new ArrayList<>();
        water(end, n, 1.4, -9.5, sink, () -> {
            frogs.clear();
            for (int i = 0; i < 5; i++) frogs.add((io.github.rowena151.endoverhaul.pond.TearFrog) FilmTour.bring(end, "endoverhaul:tear_frog", "", x - 2.5 + i * 1.4, z - 6.8 + i % 2 * 0.4, 150 + i * 20));
        });
        sink.add(n + "croak", List.of(), 160, () -> {
            FilmTour.roll("frogs");
            FilmTour.fixed = new Vec3(x + 0.5, FilmTour.Y + 0.4, z - 6);
            frogs.get(0).playAmbientSound();
        });
        sink.add(n + "hush", List.of(), 120, () -> frogs.forEach(f -> f.chorus().hush()));
        end(n, sink);
    }

    /** From a player's own eyes, standing still (with {@code held} in hand), while creatures come over. */
    private static void pov(ServerLevel end, String name, String type, int count, String held, VisualPassTour.Sink sink) {
        String n = "film-pov-" + name + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", held == null ? "clear @s" : "item replace entity @s weapon.mainhand with " + held,
                FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 0.5) + " 0 8"), 30, () -> stage(end, 9));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.0, z + 4.0);
            cast.clear();
            for (int i = 0; i < count; i++) cast.add((PathfinderMob) FilmTour.bring(end, type, "", x - 3 + i * 2, z + 7, 180));
        });
        sink.add(n + "come", List.of(), 560, () -> FilmTour.roll("pov-" + name));
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    static void say(String what, boolean worked) {
        EndOverhaul.LOGGER.info("FILM {}: {}", what, worked ? "began" : "DID NOT BEGIN");
    }

    /** The bare floor inside unseen walls {@code r} blocks out. */
    static void stage(ServerLevel end, int r) {
        FilmTour.cut();
        FilmTour.strike(end);
        FilmTour.build(end, FilmTour.Set.FLOOR);
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z + 2;
        for (BlockPos p : BlockPos.betweenClosed(x - r, y, z - r, x + r, y + 10, z + r))
            if (p.getX() == x - r || p.getX() == x + r || p.getZ() == z - r || p.getZ() == z + r) end.setBlock(p, Blocks.BARRIER.defaultBlockState(), 2);
    }
}
