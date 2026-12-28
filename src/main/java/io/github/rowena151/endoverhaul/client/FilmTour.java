package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev-only films of living mobs (real AI, real walking, real hits), for judging animation as a player sees it: from
 * eye height some blocks off, on an End Stone floor under the End's own light. The game runs at half speed while
 * one JPEG is kept for every 1/30 s of game time, so the film plays smoothly however slowly this machine draws.
 * Run with {@code scripts/film.sh <mob> ...} (tour stops {@code film-<mob>}); frames land in {@code run-tour/film/<mob>/}.
 */
final class FilmTour {
    private FilmTour() {}

    /** Where a mob is filmed: on the bare floor, or with a wall to climb, or with chorus to work. */
    enum Set { FLOOR, WALL, CHORUS, TEARS }

    /** One mob's film: what it hunts (null: nothing), camera distance in blocks and its height over the floor. */
    private record Film(String mob, String type, Set set, String prey, double dist, double eye, String nbt) {}

    private static final List<Film> FILMS = List.of(
            new Film("spider", "minecraft:spider", Set.WALL, "minecraft:pig", 6, 1.6, ""),
            new Film("seam", "endoverhaul:seam_crawler", Set.WALL, "minecraft:pig", 6, 1.6, ""),
            new Film("chorus", "endoverhaul:chorus_crawler", Set.CHORUS, null, 4, 1.6, ""),
            new Film("nymph", "endoverhaul:chorus_crawler", Set.CHORUS, null, 4, 1.6, ",Age:-24000"),
            new Film("hatchling", "endoverhaul:seam_crawler", Set.WALL, null, 5, 1.6, ",attributes:[{id:\"minecraft:generic.scale\",base:0.5}]"),
            new Film("chainbound", "endoverhaul:chainbound_crawler", Set.WALL, "minecraft:pig", 6, 1.6, ""),
            new Film("chime", "endoverhaul:chime_crawler", Set.WALL, "minecraft:pig", 6, 1.6, ""),
            new Film("scutter", "endoverhaul:scutter", Set.FLOOR, null, 4, 1.6, ""),
            new Film("shardmole", "endoverhaul:shardmole", Set.FLOOR, null, 4, 1.6, ""),
            new Film("moth", "endoverhaul:chorus_moth", Set.CHORUS, null, 4, 1.6, ""),
            new Film("shellward", "endoverhaul:shellward", Set.FLOOR, "minecraft:pig", 6, 1.6, ",Awake:1b"),
            new Film("shellless", "endoverhaul:shellless_shulker", Set.FLOOR, null, 4, 1.6, ""),
            new Film("keeper", "endoverhaul:threshold_keeper", Set.FLOOR, "minecraft:iron_golem", 9, 1.6, ",Phase:1"),
            new Film("grazer", "endoverhaul:breath_grazer", Set.FLOOR, null, 8, 1.6, ""),
            new Film("brewer", "endoverhaul:end_brewer", Set.FLOOR, null, 5, 1.6, ""),
            new Film("ingestor", "endoverhaul:ingestor", Set.FLOOR, null, 9, 1.6, ""),
            new Film("frog", "endoverhaul:tear_frog", Set.FLOOR, null, 4, 1.6, ""),
            new Film("cube", "endoverhaul:tear_cube", Set.FLOOR, "minecraft:pig", 5, 1.6, ",Size:1"),
            new Film("bigcube", "endoverhaul:tear_cube", Set.FLOOR, "minecraft:pig", 7, 1.6, ",Size:3,MergeCooldown:9999,DrinkCooldown:9999"),
            new Film("elder", "endoverhaul:elder_wyrm", Set.FLOOR, null, 13, 1.6, ""),
            new Film("wyrm", "endoverhaul:wyrm", Set.FLOOR, "minecraft:pig", 10, 1.6, ""),
            new Film("shadow", "endoverhaul:wyrm_shadow", Set.FLOOR, "minecraft:pig", 11, 1.6, ""),
            // No Lith: it lives only on a lane LithManager laid, and leaves at once anywhere else (tour: anim-lith).
            new Film("first", "endoverhaul:the_first", Set.FLOOR, null, 8, 1.6, ""),
            new Film("hollow", "endoverhaul:hollow", Set.FLOOR, null, 8, 1.6, ""),
            new Film("peeled", "endoverhaul:peeled", Set.FLOOR, "minecraft:pig", 7, 1.6, ""),
            new Film("knucklebone", "endoverhaul:knucklebone", Set.FLOOR, "minecraft:pig", 4, 1.4, ""),
            new Film("galescutter", "endoverhaul:gale_scutter", Set.FLOOR, null, 4, 1.6, ""),
            new Film("hushedscutter", "endoverhaul:hushed_scutter", Set.FLOOR, null, 4, 1.6, ""),
            new Film("stormmole", "endoverhaul:storm_shardmole", Set.FLOOR, null, 4, 1.6, ""),
            new Film("eggcrab", "endoverhaul:eggshell_knucklebone", Set.FLOOR, "minecraft:pig", 4, 1.4, ""),
            new Film("hushedpeeled", "endoverhaul:hushed_peeled", Set.FLOOR, "minecraft:pig", 7, 1.6, ""),
            new Film("wick", "endoverhaul:wick", Set.FLOOR, null, 5, 1.6, ""),
            new Film("aberrant", "endoverhaul:aberrant_enderman", Set.FLOOR, "minecraft:pig", 7, 1.6, ""),
            new Film("vaulter", "endoverhaul:vaulter", Set.FLOOR, null, 7, 1.6, ""),
            new Film("stilled", "endoverhaul:stilled", Set.FLOOR, "minecraft:pig", 7, 1.6, ",Domain:1L") /* held: film land is no dragon's */,
            new Film("vaulter-ride", "endoverhaul:vaulter", Set.FLOOR, null, 4.5, 1.6, ",Passengers:[{id:\"minecraft:armor_stand\",ShowArms:1b,ArmorItems:[{id:\"minecraft:leather_boots\",count:1},{id:\"minecraft:leather_leggings\",count:1},{id:\"minecraft:leather_chestplate\",count:1},{}]}]"),
            new Film("yoked", "endoverhaul:yoked", Set.FLOOR, null, 7, 2.0, ""),
            new Film("custodian", "endoverhaul:custodian", Set.FLOOR, "minecraft:pig", 8, 1.6, ""),
            new Film("puffwisp", "endoverhaul:puffwisp", Set.FLOOR, null, 5, 1.6, ""),
            new Film("giantwisp", "endoverhaul:puffwisp", Set.FLOOR, null, 16, 3.0, ",attributes:[{id:\"minecraft:generic.scale\",base:5.0}]"),
            new Film("mote", "endoverhaul:void_mote", Set.FLOOR, null, 3, 1.6, ""));

    /** Filmed up and over a wall as edge-NAME; every other walker by {@link FilmGround}. */
    private static final java.util.Set<String> CLIMBERS = java.util.Set.of("spider", "seam", "chime", "chainbound", "chorus", "nymph", "hatchling");

    static final int FPS = 30, X = 1400, Y = 100, Z = 300;
    static final String END = "execute in minecraft:the_end run ";
    private static boolean registered;

    /** The film being shot: its folder (null: camera off), the mob's entity id, and the game time of its first frame. */
    private static volatile File folder;
    private static volatile int star = -1;
    private static volatile Mob actor;
    private static double firstFrame = Double.NaN;
    static int frames;
    private static Vec3 aim;
    /** A spot the camera looks at instead of the mob (a film of several); null: it follows the mob. */
    static volatile Vec3 fixed;
    /** How much of the way to the mob the camera turns each frame. */
    static volatile double ease = 0.08;
    private static ExecutorService writer;

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        if (!registered) {
            registered = true;
            ownCamera();
            NeoForge.EVENT_BUS.addListener(FilmTour::look);
            // The middle of the usual 70 degrees, so a window half as wide shows the mob at the size a player sees it.
            NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> e.setFOV(38.6));
        }
        ServerLevel end = server.getLevel(Level.END);
        sink.add("film-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doMobLoot false", "gamemode spectator @s",
                END + "tp @s " + (X + 0.5) + " " + (Y + 1) + " " + (Z - 8) + " 0 0"), 160, () -> onClient(() -> Minecraft.getInstance().options.hideGui = true));
        for (Film f : FILMS)
            if (onlys.stream().anyMatch(o -> ("film-" + f.mob() + "-").startsWith(o))) shoot(server, end, f, sink);
        FilmCity.stops(end, onlys, sink);
        FilmCityFights.stops(end, onlys, sink);
        FilmVariants.stops(end, onlys, sink);
        FilmGoods.stops(end, onlys, sink);
        FilmPost.stops(end, onlys, sink);
        if (onlys.stream().anyMatch(o -> "film-cubes-".startsWith(o))) cubes(end, sink);
        if (onlys.stream().anyMatch(o -> "film-grazerpack-".startsWith(o))) grazerPack(end, sink);
        if (onlys.stream().anyMatch(o -> "film-blink-".startsWith(o))) blink(end, sink);
        if (onlys.stream().anyMatch(o -> "film-jaws-".startsWith(o))) jaws(end, sink);
        if (onlys.stream().anyMatch(o -> "film-pour-".startsWith(o))) pour(end, sink);
        if (onlys.stream().anyMatch(o -> "film-overfull-".startsWith(o))) overfull(end, sink);
        if (onlys.stream().anyMatch(o -> "film-change-".startsWith(o))) change(end, sink);
        for (Film f : FILMS)
            if (CLIMBERS.contains(f.mob()) && onlys.stream().anyMatch(o -> ("film-edge-" + f.mob() + "-").startsWith(o))) edges(end, f, sink);
        FilmGround.stops(end, onlys, sink);
        FilmHerds.stops(end, onlys, sink);
        FilmAntics.stops(end, onlys, sink);
        FilmPastimes.stops(end, onlys, sink);
        FilmBrewers.stops(end, onlys, sink);
        FilmFish.stops(end, onlys, sink);
        FilmSky.stops(end, onlys, sink);
        FilmFrays.stops(end, onlys, sink);
        FilmEndFolk.stops(end, onlys, sink);
        FilmFightBack.stops(end, onlys, sink);
        FilmFooting.stops(end, onlys, sink);
        FilmDragon.stops(end, onlys, sink);
        FilmBlows.stops(end, onlys, sink);
        if (onlys.stream().anyMatch(o -> "film-moonfish-".startsWith(o))) moonfish(end, sink);
        if (onlys.stream().anyMatch(o -> "film-well-".startsWith(o))) well(end, sink);
        if (onlys.stream().anyMatch(o -> "film-skydragon-".startsWith(o))) stoop(end, sink);
        if (onlys.stream().anyMatch(o -> "film-veilwing-".startsWith(o))) perch(end, sink);
        if (onlys.stream().anyMatch(o -> "film-keeperfar-".startsWith(o))) far(end, sink);
        if (onlys.stream().anyMatch(o -> "film-skyvisit-".startsWith(o))) visit(end, sink);
        if (onlys.stream().anyMatch(o -> "film-eyasmourns-".startsWith(o))) mourn(end, sink);
        if (onlys.stream().anyMatch(o -> "film-eyasplays-".startsWith(o))) play(end, sink);
        if (onlys.stream().anyMatch(o -> "film-wyrmswims-".startsWith(o))) swims(end, sink);
        if (onlys.stream().anyMatch(o -> "film-elderrides-".startsWith(o))) elder(end, sink);
        if (onlys.stream().anyMatch(o -> "film-dragonvisit-".startsWith(o))) company(end, sink);
        if (onlys.stream().anyMatch(o -> "film-dragonbeats-".startsWith(o))) beats(end, sink);
        for (Film f : FILMS)
            if (onlys.stream().anyMatch(o -> ("film-fight-" + f.mob() + "-").startsWith(o))) fight(end, f, sink);
        sink.add("film-done", List.of("tick rate 20"), 20, FilmTour::cut);
    }

    private static void onClient(Runnable r) {
        Minecraft.getInstance().execute(r);
    }

    /** One film: standing about, walking a loop, climbing or working if it can, hunting, then hit twice and killed. */
    private static void shoot(MinecraftServer server, ServerLevel end, Film f, VisualPassTour.Sink sink) {
        String n = "film-" + f.mob();
        sink.add(n + "-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + f.eye() - 1.62) + " " + (Z + 0.5 - f.dist()) + " 0 8"), 30, () -> {
            cut();
            strike(end);
            build(end, f.set());
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            actor = bring(end, f.type(), f.nbt(), X + 0.5, Z + 1.5, 200);
            fixed = null;
            star = actor.getId();
        });
        sink.add(n + "-idle", List.of(), 140, () -> {
            EndOverhaul.LOGGER.info("FILM {}: {} at {} ({})", f.mob(), actor, actor.position(), actor.getRemovalReason());
            roll(f.mob());
        });
        // A loop of the floor, side on to the camera and toward and away from it.
        double[][] way = {{4, 1}, {-4, 1.5}, {-3, 5}, {3, 4}, {0, -0.5}};
        for (int i = 0; i < way.length; i++) {
            double[] w = way[i];
            sink.add(n + "-walk-" + i, List.of(), i == 1 ? 60 : 45, () -> go(w[0], w[1], 1.0));
        }
        if (f.set() != Set.FLOOR) sink.add(n + "-work", List.of(), 120, () -> {
            if (f.set() == Set.WALL) {
                actor.moveTo(X + 0.5, Y, Z + 6.2, 0, 0);
                go(0, 9, 1.0);
            }
        });
        if (f.prey() != null) {
            sink.add(n + "-hunt", List.of(), 200, () -> {
                actor.moveTo(X - 3.5, Y, Z + 1.5, -90, 0);
                Mob prey = bring(end, f.prey(), ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]", X + 3.5, Z + 1.5, 90);
                actor.setTarget(prey);
            });
            sink.add(n + "-hunt-2", List.of(), 60, () -> actor.setTarget(end.getEntities(actor, actor.getBoundingBox().inflate(16), e -> e.getTags().contains("film")).stream()
                    .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).findFirst().orElse(null)));
        }
        sink.add(n + "-hurt", List.of(), 30, () -> actor.hurt(end.damageSources().generic(), 1));
        sink.add(n + "-death", List.of(), f.type().endsWith("wyrm") || f.type().endsWith("custodian") ? 110 : 50, () -> actor.hurt(end.damageSources().genericKill(), 1.0E6F));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            EndOverhaul.LOGGER.info("FILM {}: {} ended {} ({})", f.mob(), actor, actor.position(), actor.getRemovalReason());
            cut();
        });
    }

    /**
     * Corners (scripts/film.sh edge-seam): it goes up, over and down a wall three high, stands on the brink, comes back over
     * a stair of single blocks and slabs, and climbs a lone pillar.
     */
    private static void edges(ServerLevel end, Film f, VisualPassTour.Sink sink) {
        String n = "film-edge-" + f.mob();
        double near = Math.min(6, f.dist() + 1);
        sink.add(n + "-set", List.of("tick rate 20", END + "tp @s " + (X - 1.5 - near * 0.7) + " " + (Y + 1.4) + " " + (Z + 0.5 - near * 0.7) + " 0 8"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
            BlockState stone = Blocks.END_STONE.defaultBlockState();
            for (BlockPos p : BlockPos.betweenClosed(X - 1, Y, Z, X + 1, Y + 2, Z + 11)) end.setBlock(p, stone, 2);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            actor = bring(end, f.type(), f.nbt(), X - 3.5, Z + 1.0, -90);
            actor.goalSelector.removeAllGoals(g -> true);
            course = null;
            // straight on, whatever stands in the way: its own paths would go round
            Mob walker = actor;
            walker.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.Goal() {
                @Override
                public boolean canUse() {
                    return course != null;
                }

                @Override
                public boolean requiresUpdateEveryTick() {
                    return true;
                }

                @Override
                public void tick() {
                    if (course != null) walker.getMoveControl().setWantedPosition(course.x, walker.getY(), course.z, 1.0);
                }
            });
            fixed = null;
            star = actor.getId();
        });
        for (int i = 0; i < 7; i++) {
            int step = i;
            sink.add(n + "-over-" + i, i != 2 ? List.of() : List.of(END + "tp @s " + (X + 2.5 + near * 0.7) + " " + (Y + 1.6) + " " + (Z + 0.5 - near * 0.7) + " 0 8"), 25, () -> {
                if (step == 0) roll("edge-" + f.mob());
                course = new Vec3(X + 4.5, Y, Z + 1);
            });
        }
        sink.add(n + "-brink", List.of(), 60, () -> perch(X + 1.95, Y + 3, Z + 1.0, -90));
        sink.add(n + "-corner", List.of(), 60, () -> perch(X + 1.9, Y + 3, Z + 0.1, -135));
        sink.add(n + "-tail", List.of(), 60, () -> perch(X - 0.9, Y + 3, Z + 1.0, -90));
        sink.add(n + "-stair", List.of(), 5, () -> {
            for (BlockPos p : BlockPos.betweenClosed(X - 4, Y, Z, X + 4, Y + 2, Z + 11)) {
                int high = 2 - (Math.abs(p.getX() - X) + 1) / 2;
                end.setBlock(p, (p.getY() - Y < high ? Blocks.END_STONE : p.getY() - Y == high && (p.getX() & 1) == 0 ? Blocks.PURPUR_SLAB : Blocks.AIR).defaultBlockState(), 2);
            }
            perch(X + 5.5, Y, Z + 1.0, 90);
        });
        for (int i = 0; i < 5; i++) sink.add(n + "-stair-" + i, List.of(), 25, () -> course = new Vec3(X - 5.5, Y, Z + 1));
        sink.add(n + "-pillar", List.of(), 5, () -> {
            for (BlockPos p : BlockPos.betweenClosed(X - 4, Y, Z, X + 4, Y + 2, Z + 11)) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            for (int y = 0; y < 3; y++) end.setBlock(new BlockPos(X, Y + y, Z + 1), Blocks.END_STONE_BRICK_WALL.defaultBlockState(), 2);
            perch(X - 2.5, Y, Z + 1.5, -90);
        });
        for (int i = 0; i < 4; i++) sink.add(n + "-pillar-" + i, List.of(), 25, () -> course = new Vec3(X + 3.5, Y, Z + 1.5));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** Where the mob in {@link #edges} heads, or null to stand. */
    @javax.annotation.Nullable
    private static Vec3 course;

    private static void perch(double x, double y, double z, float yaw) {
        course = null;
        actor.getNavigation().stop();
        actor.setDeltaMovement(Vec3.ZERO);
        actor.moveTo(x, y, z, yaw, 0);
        actor.setYBodyRot(yaw);
        actor.setYHeadRot(yaw);
    }

    /**
     * A fight (scripts/film.sh fight-seam): one of {@code f} on a villager that stands still, then on one that keeps
     * stepping aside (so its blows miss), then three at once: do the blows read, and do they take turns?
     */
    private static void fight(ServerLevel end, Film f, VisualPassTour.Sink sink) {
        String n = "film-fight-" + f.mob();
        Mob[] prey = new Mob[1];
        List<Mob> pack = new ArrayList<>();
        sink.add(n + "-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 0.9) + " " + (Z + 1.5 - Math.max(6, f.dist())) + " 0 12"), 30, () -> {
            cut();
            strike(end);
            pack.clear();
            build(end, Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + (f.dist() > 8 ? 2.6 : 0.9), Z + 2.5); // the flyers need sky
            prey[0] = bring(end, "minecraft:villager", ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]", X + 0.5, Z + 2.5, 90);
            pack.add(bring(end, f.type(), f.nbt(), X - 3.5, Z + 2.5, -90));
            if (pack.getFirst() instanceof io.github.rowena151.endoverhaul.crawler.SeamCrawler c) c.setPounceCooldown(0); // else it is on its prey, and biting, before it may
            pack.forEach(m -> hunt(m, prey[0]));
        });
        sink.add(n + "-stand", List.of(), 220, () -> roll("fight-" + f.mob()));
        for (int i = 0; i < 9; i++) {
            int step = i;
            sink.add(n + "-dodge-" + i, List.of(), 22, () -> step(prey[0], step, pack));
        }
        sink.add(n + "-pack", List.of(), 20, () -> {
            step(prey[0], -1, pack);
            pack.add(bring(end, f.type(), f.nbt(), X + 4.5, Z + 4.5, 90));
            pack.add(bring(end, f.type(), f.nbt(), X + 3.5, Z - 0.5, 45));
        });
        for (int i = 0; i < 18; i++) sink.add(n + "-pack-" + i, List.of(), 20, () -> pack.forEach(m -> {
            hunt(m, prey[0]);
        }));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** The villager's sidestep: two blocks to one side of where it stood, then back ({@code i} < 0: to the middle). */
    private static void step(Mob prey, int i, List<Mob> pack) {
        prey.moveTo(X + 0.5, Y, Z + 2.5 + (i < 0 ? 0 : i % 2 == 0 ? 2.2 : -0.6), prey.getYRot(), 0);
        pack.forEach(m -> hunt(m, prey));
    }

    private static void hunt(Mob m, Mob prey) {
        if (!m.isAlive() || m.getTarget() != null) return;
        if (m instanceof io.github.rowena151.endoverhaul.entity.Wyrm w) w.provoke(prey); // it hunts no one who left it alone
        else m.setTarget(prey);
    }

    /** A Wyrm's lit jaws as it breathes in (scripts/film.sh jaws), from beside, then from above and ahead. It hangs still. */
    private static void jaws(ServerLevel end, VisualPassTour.Sink sink) {
        Mob[] m = new Mob[1];
        String[] from = {END + "tp @s " + (X + 0.5) + " " + (Y + 1) + " " + (Z - 1) + " 0 0", END + "tp @s " + (X + 3) + " " + (Y + 3.5) + " " + (Z + 1) + " 60 40"};
        sink.add("film-jaws-set", List.of("tick rate 20", from[0]), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-jaws-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 2, Z + 2.5);
            m[0] = bring(end, "endoverhaul:wyrm", ",NoAI:1b,NoGravity:1b", X - 0.5, Z + 2.5, -90);
            m[0].moveTo(X - 0.5, Y + 1.5, Z + 2.5, -90, 0);
            roll("jaws");
        });
        for (int i = 0; i < 2; i++) {
            sink.add("film-jaws-" + i, List.of(from[i]), 36, () -> ((io.github.rowena151.endoverhaul.entity.Wyrm) m[0]).rear(true));
            sink.add("film-jaws-shut-" + i, List.of(), 24, () -> ((io.github.rowena151.endoverhaul.entity.Wyrm) m[0]).rear(false));
        }
        sink.add("film-jaws-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** The Aberrant's blink-strike (scripts/film.sh blink), three times, and its shriek. */
    private static void blink(ServerLevel end, VisualPassTour.Sink sink) {
        Mob[] m = new Mob[2];
        sink.add("film-blink-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 0.9) + " " + (Z - 6.5) + " 0 6"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-blink-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 1.2, Z + 2.5);
            m[0] = bring(end, "minecraft:villager", ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]", X + 2.5, Z + 2.5, 90);
            m[1] = bring(end, "endoverhaul:aberrant_enderman", ",attributes:[{id:\"minecraft:generic.movement_speed\",base:0}]", X - 2.5, Z + 2.5, -90);
            roll("blink");
        });
        for (int i = 0; i < 3; i++) sink.add("film-blink-" + i, List.of(), 90, () -> {
            var a = (io.github.rowena151.endoverhaul.aberrant.Aberrant) m[1];
            a.moveTo(X - 3.5, Y, Z + 2.5, -90, 0);
            a.beginBlink(m[0]); // on its own it blinks only at players
        });
        // then its shriek, from as near as a player would stand
        sink.add("film-blink-shriek", List.of(END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 1.5) + " 0 0"), 110, () -> {
            var a = (io.github.rowena151.endoverhaul.aberrant.Aberrant) m[1];
            a.moveTo(X + 0.5, Y, Z + 2.5, 180, 0);
            a.beginShriek();
        });
        sink.add("film-blink-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /**
     * Provoked Grazers (scripts/film.sh grazerpack): three on a villager that lets itself be dragged in and gulped, then on one
     * that steps out of the rush of air, then one of them struck in mid-breath.
     */
    private static void grazerPack(ServerLevel end, VisualPassTour.Sink sink) {
        Mob[] prey = new Mob[1];
        List<io.github.rowena151.endoverhaul.entity.BreathGrazer> herd = new ArrayList<>();
        int[] seen = {0, 0, 0}; // breaths begun, the pose last tick, ticks swelling
        sink.add("film-grazerpack-set", List.of("tick rate 20", END + "tp @s " + (X + 7.5) + " " + (Y + 1.4) + " " + (Z - 3.5) + " 50 6"), 30, () -> {
            cut();
            strike(end);
            herd.clear();
            build(end, Set.FLOOR);
        });
        sink.add("film-grazerpack-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.8, Y + 1.5, Z + 2.5);
            // it does not walk, but whatever pushes it moves it
            prey[0] = bring(end, "minecraft:villager", ",Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000},{id:\"minecraft:generic.movement_speed\",base:0}]", X + 4.5, Z + 2.5, 90);
            for (int i = 0; i < 3; i++) herd.add((io.github.rowena151.endoverhaul.entity.BreathGrazer) bring(end, "endoverhaul:breath_grazer", "", X - 4.5 + i, Z + 0.5 + 2 * i, -90));
        });
        sink.add("film-grazerpack-calm", List.of(), 40, () -> roll("grazerpack"));
        sink.add("film-grazerpack-fight", List.of(), 700, () -> {
            packFilm = true;
            herd.get(0).provoke(prey[0]);
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Pre e) -> {
                if (packFilm && e.getLevel() == end) direct(prey[0], herd, seen);
            });
        });
        // Then through the eyes of the one they drag: the player's own client has to move them.
        sink.add("film-grazerpack-you", List.of("gamemode survival @s", "effect give @s minecraft:resistance 60 1 true", END + "tp @s " + (X + 4.5) + " " + Y + " " + (Z + 2.5) + " 90 -5"), 320, () -> {
            packFilm = false;
            fixed = null;
            prey[0].discard();
            star = -1; // the player's own view
            var me = end.players().get(0);
            for (int i = 0; i < herd.size(); i++) {
                herd.get(i).discard();
                herd.set(i, (io.github.rowena151.endoverhaul.entity.BreathGrazer) bring(end, "endoverhaul:breath_grazer", "", X - 4.5 + i, Z + 0.5 + 2 * i, -90));
            }
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Pre e) -> {
                if (e.getLevel() != end || end.getGameTime() % 10 != 0 || !herd.get(0).isAlive()) return;
                if (herd.get(0).packPose() == 0) herd.get(0).provoke(me); // once the game mode has changed
                EndOverhaul.LOGGER.info("FILM grazerpack you: pose {}, player at {} health {}", herd.get(0).packPose(), me.position(), me.getHealth());
            });
        });
        sink.add("film-grazerpack-end", List.of("gamemode spectator @s"), 5, () -> {});
        sink.add("film-grazerpack-cut", List.of("tick rate 20"), 5, () -> {
            packFilm = false;
            fixed = null;
            cut();
        });
    }

    private static boolean packFilm;

    /** The villager's part in {@link #grazerPack}, each tick: {@code seen} holds the breaths begun and the herd's last pose. */
    private static void direct(Mob prey, List<io.github.rowena151.endoverhaul.entity.BreathGrazer> herd, int[] seen) {
        int pose = herd.get(0).packPose(), inhale = io.github.rowena151.endoverhaul.entity.GrazerPack.INHALE;
        if (pose != seen[1]) EndOverhaul.LOGGER.info("FILM grazerpack: pose {} after {}, breath {}, prey at {}", pose, seen[1], seen[0], prey.position());
        if (pose == inhale && seen[1] != inhale) seen[0]++;
        if (pose == io.github.rowena151.endoverhaul.entity.GrazerPack.GATHER && seen[1] == io.github.rowena151.endoverhaul.entity.GrazerPack.WINDED) prey.moveTo(X + 4.5, Y, Z + 2.5, 90, 0);
        seen[2] = pose == io.github.rowena151.endoverhaul.entity.GrazerPack.SWELL ? seen[2] + 1 : 0;
        boolean marked = seen[0] == 1 && seen[2] > io.github.rowena151.endoverhaul.config.GrazerPackConfig.swellTicks() + 6 || seen[0] == 2 && pose == inhale;
        if (marked && prey.getZ() < Z + 6.5) prey.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, 0.2)); // out of the rush at a walk
        if (pose == inhale && seen[0] == 3 && prey.distanceTo(herd.get(0)) < 5) for (var g : herd.subList(1, 3)) g.provoke(prey);
        seen[1] = pose;
    }

    /** A Sky Dragon hunting a villager who never moves (scripts/film.sh skydragon): its breaths, its rearing up and its stoop. */
    private static void stoop(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-skydragon-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 1) + " " + (Z - 14.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-skydragon-roll", List.of("tick rate 10"), 10, () -> {
            Mob prey = bring(end, "minecraft:villager", ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]", X + 0.5, Z + 0.5, 180);
            var d = (io.github.rowena151.endoverhaul.skylife.SkyDragon) bring(end, "endoverhaul:sky_dragon", "", X + 0.5, Z + 28.5, 180);
            d.moveTo(X + 0.5, Y + 14, Z + 28.5, 180, 0);
            d.keepTo(new BlockPos(X, Y, Z), 0);
            d.hunt(prey);
            fixed = new Vec3(X + 0.5, Y + 4, Z + 0.5);
        });
        sink.add("film-skydragon-hunt", List.of(), 420, () -> roll("skydragon"));
        sink.add("film-skydragon-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** A Sky Dragon comes down on its perch, folds its wings, sleeps, and is walked up to (scripts/film.sh veilwing). */
    private static void perch(ServerLevel end, VisualPassTour.Sink sink) {
        io.github.rowena151.endoverhaul.skylife.SkyDragon[] d = {null};
        String at = FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 3) + " ";
        sink.add("film-veilwing-set", List.of("tick rate 20", "gamemode spectator @s", at + (Z - 23.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-veilwing-roll", List.of("tick rate 10"), 5, () -> {
            d[0] = (io.github.rowena151.endoverhaul.skylife.SkyDragon) bring(end, "endoverhaul:sky_dragon", "", X - 20.5, Z + 46.5, 200);
            d[0].moveTo(X - 20.5, Y + 20, Z + 46.5, 200, 0);
            d[0].keepTo(new BlockPos(X, Y - 1, Z), io.github.rowena151.endoverhaul.skylayer.SkyLayout.NEST);
            d[0].comeDown(end);
            fixed = null;
            star = d[0].getId();
        });
        sink.add("film-veilwing-land", List.of(), 460, () -> roll("veilwing"));
        sink.add("film-veilwing-sleep", List.of(), 170, () -> d[0].curlUp());
        sink.add("film-veilwing-near", List.of("gamemode creative @s", at + (Z - 19.5) + " 0 0"), 80, () -> {});
        sink.add("film-veilwing-nearer", List.of(at + (Z - 13.5) + " 0 0"), 110, () -> {});
        sink.add("film-veilwing-off", List.of(at + (Z - 23.5) + " 0 0"), 140, () -> {});
        sink.add("film-veilwing-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> cut());
    }

    /** A Sky Dragon circling the player, who stands still until it has come down and sniffed at them (scripts/film.sh skyvisit). */
    private static void visit(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-skyvisit-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z + 0.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-skyvisit-roll", List.of("tick rate 10", "gamemode survival @s", END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z + 0.5) + " 0 0"), 10, () -> {
            var me = end.getServer().getPlayerList().getPlayers().get(0);
            var d = (io.github.rowena151.endoverhaul.skylife.SkyDragon) bring(end, "endoverhaul:sky_dragon", "", X + 0.5, Z + 22.5, 180);
            d.moveTo(X + 0.5, Y + 14, Z + 22.5, 180, 0);
            d.keepTo(new BlockPos(X, Y, Z), 0);
            d.lookOver(me);
            fixed = null;
            star = d.getId();
        });
        sink.add("film-skyvisit-play", List.of(), 540, () -> roll("skyvisit"));
        sink.add("film-skyvisit-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> cut());
    }

    /** A visitor walks round a sleeping Eyrie dragon, comes close and backs off (scripts/film.sh dragonvisit): it gets up, follows them with its head, warns them. */
    private static void company(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-dragonvisit-set", List.of("tick rate 20", "gamemode creative @s", END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 27.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-dragonvisit-roll", List.of("tick rate 10"), 10, () -> {
            var d = (io.github.rowena151.endoverhaul.dragon.ClusterDragon) BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id("cluster_dragon")).create(end);
            d.setCell(new io.github.rowena151.endoverhaul.lattice.CellPos(9999, 9999)); // a domain of its own
            d.setFightOrigin(new BlockPos(X, Y, Z));
            d.moveTo(X + 0.5, Y, Z + 0.5, 0, 0); // a dragon's heading points out behind it: it faces the camera
            d.restNow();
            end.addFreshEntity(d);
            fixed = null;
            star = d.getId();
        });
        for (int i = 0; i <= 44; i++) {
            double r = i < 30 ? 28 : i < 38 ? 28 - (i - 29) * 1.9 : 13, a = Math.PI / 2 * Math.sin(i * Math.PI / 15);
            String tp = END + "tp @s " + (X + 0.5 + Math.sin(a) * r) + " " + Y + " " + (Z + 0.5 - Math.cos(a) * r);
            sink.add("film-dragonvisit-play", List.of(tp), 10, i == 0 ? () -> roll("dragonvisit") : () -> {});
        }
        sink.add("film-dragonvisit-cut", List.of("tick rate 20", "gamemode spectator @s", "kill @e[type=endoverhaul:cluster_dragon,distance=..64]"), 5, () -> cut());
    }

    /** What an Eyrie dragon does between its attacks (scripts/film.sh dragonbeats): sizes the camera up, is thrown by a blow, roars over a kill. */
    private static void beats(ServerLevel end, VisualPassTour.Sink sink) {
        io.github.rowena151.endoverhaul.dragon.ClusterDragon[] d = {null};
        sink.add("film-dragonbeats-set", List.of("tick rate 20", "gamemode creative @s", "effect give @s minecraft:resistance infinite 255 true",
                END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 27.5) + " 0 -12"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        var beat = io.github.rowena151.endoverhaul.dragon.DragonAttacks.Beat.values();
        for (int i = 2; i < beat.length; i++) {
            var b = beat[i];
            boolean first = i == 2;
            sink.add("film-dragonbeats-play", List.of("tick rate 10", END + "fill " + (X - 1) + " " + (Y - 1) + " " + (Z - 29) + " " + (X + 1) + " " + (Y - 1) + " " + (Z - 27) + " barrier",
                    "gamemode survival @s") /* on foot: one in creative is no foe */, b == io.github.rowena151.endoverhaul.dragon.DragonAttacks.Beat.GLOAT ? 260 : 130, () -> {
                if (first) {
                    d[0] = (io.github.rowena151.endoverhaul.dragon.ClusterDragon) BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id("cluster_dragon")).create(end);
                    d[0].setCell(new io.github.rowena151.endoverhaul.lattice.CellPos(9999, 9999)); // a domain of its own
                    d[0].setFightOrigin(new BlockPos(X, Y, Z));
                    end.addFreshEntity(d[0]);
                    fixed = null;
                    star = d[0].getId();
                    roll("dragonbeats");
                }
                d[0].moveTo(X + 0.5, Y + 14, Z + 4.5, 0, 0); // a dragon's heading points out behind it: it faces the camera
                d[0].provoke();
                d[0].attacks().beatForTests(b, end.getServer().getPlayerList().getPlayers().get(0));
            });
        }
        sink.add("film-dragonbeats-cut", List.of("tick rate 20", "gamemode spectator @s", "effect clear @s", "kill @e[type=endoverhaul:cluster_dragon,distance=..128]"), 5, () -> cut());
    }

    /** A young dragon whose parent has just fallen: it calls to it, then flies off (scripts/film.sh eyasmourns). */
    private static void mourn(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-eyasmourns-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 1.5) + " " + (Z - 7.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-eyasmourns-roll", List.of("tick rate 10"), 10, () -> {
            var d = (io.github.rowena151.endoverhaul.young.YoungDragon) bring(end, "endoverhaul:young_dragon", "", X + 0.5, Z + 0.5, 180);
            d.moveTo(X + 0.5, Y + 3, Z + 0.5, 180, 0);
            d.leave(new Vec3(X + 14.5, Y, Z - 4.5));
            fixed = null;
            star = d.getId();
        });
        sink.add("film-eyasmourns-play", List.of(), 340, () -> roll("eyasmourns"));
        sink.add("film-eyasmourns-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** A Wyrm hanging about, close by, then swimming to and fro and round (scripts/film.sh wyrmswims). */
    private static void swims(ServerLevel end, VisualPassTour.Sink sink) {
        io.github.rowena151.endoverhaul.entity.Wyrm[] w = new io.github.rowena151.endoverhaul.entity.Wyrm[1];
        sink.add("film-wyrmswims-set", List.of("tick rate 20", "gamemode spectator @s", END + "tp @s " + (X + 0.5) + " " + (Y + 1.6) + " " + (Z - 4.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-wyrmswims-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 2, Z + 2.5);
            w[0] = (io.github.rowena151.endoverhaul.entity.Wyrm) bring(end, "endoverhaul:wyrm", ",NoAI:1b,NoGravity:1b", X - 1, Z + 2.5, 70);
            w[0].moveTo(X - 1, Y + 1.8, Z + 2.5, 70, 0);
        });
        sink.add("film-wyrmswims-hang", List.of(), 280, () -> roll("wyrmswims"));
        double[][] way = {{-7, 3, 6}, {-3, 4, 9}, {5, 2.5, 7}, {7, 3.5, 2}, {1, 2, 2}, {-6, 4, 3}, {-6, 2.5, 8}, {2, 6, 9}, {7, 3, 5}, {0, 2.5, 1.5}, {-7, 3, 3}};
        for (int i = 0; i < way.length; i++) {
            double[] at = way[i];
            sink.add("film-wyrmswims-" + i, i == 0 ? List.of(END + "tp @s " + (X + 0.5) + " " + (Y + 2.5) + " " + (Z - 7.5) + " 0 0") : List.of(), 32, () -> {
                fixed = new Vec3(X + 0.5, Y + 3, Z + 3);
                w[0].setNoAi(false);
                w[0].getNavigation().moveTo(X + at[0], Y + at[1], Z + at[2], 2.2);
            });
        }
        sink.add("film-wyrmswims-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** An Elder Wyrm hanging about, swimming round, carrying somebody, then told to rest and to get up again (scripts/film.sh elderrides). */
    private static void elder(ServerLevel end, VisualPassTour.Sink sink) {
        var w = new io.github.rowena151.endoverhaul.elder.ElderWyrm[1];
        sink.add("film-elderrides-set", List.of("tick rate 20", "gamemode spectator @s", END + "tp @s " + (X + 0.5) + " " + (Y + 1.8) + " " + (Z - 5.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-elderrides-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 2.6, Z + 2.5);
            w[0] = (io.github.rowena151.endoverhaul.elder.ElderWyrm) bring(end, "endoverhaul:elder_wyrm", "", X - 1.5, Z + 2.5, 70);
            w[0].goalSelector.removeAllGoals(g -> true);
            w[0].moveTo(X - 1.5, Y + 2, Z + 2.5, 70, 0);
        });
        sink.add("film-elderrides-hang", List.of(), 340, () -> roll("elderrides"));
        double[][] way = {{-7, 3, 6}, {-3, 4, 9}, {5, 2.5, 7}, {7, 3.5, 2}, {1, 2.5, 2}, {-6, 4, 3}, {-6, 2.5, 8}, {2, 6, 9}, {7, 3, 5}, {0, 1.5, 2.5}};
        for (int lap = 0; lap < 2; lap++) for (int i = 0; i < way.length; i++) {
            double[] at = way[i];
            boolean mount = lap == 1 && i == 0;
            sink.add("film-elderrides-" + lap + "-" + i, i + lap == 0 ? List.of(END + "tp @s " + (X + 0.5) + " " + (Y + 2.8) + " " + (Z - 7) + " 0 0") : List.of(), 40, () -> {
                follow(w[0]);
                if (mount) bring(end, "minecraft:husk", ",NoAI:1b,Silent:1b", X, Z, 0).startRiding(w[0], true);
                w[0].getNavigation().moveTo(X + at[0], Y + at[1], Z + at[2], 2.5);
            });
        }
        sink.add("film-elderrides-down", List.of(), 260, () -> {
            w[0].getPassengers().forEach(Entity::discard);
            w[0].getNavigation().stop();
            w[0].setOrderedToSit(true);
        });
        sink.add("film-elderrides-up", List.of(), 140, () -> {
            w[0].setOrderedToSit(false);
            bring(end, "minecraft:husk", ",NoAI:1b,Silent:1b", X, Z, 0).startRiding(w[0], true);
            w[0].getNavigation().moveTo(X - 6, Y + 5, Z + 7, 2.5);
        });
        sink.add("film-elderrides-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** A young dragon at play (scripts/film.sh eyasplays): it fidgets, pounces at a Scutter, naps, then wakes to the camera, freezes and bolts. */
    private static void play(ServerLevel end, VisualPassTour.Sink sink) {
        var d = new io.github.rowena151.endoverhaul.young.YoungDragon[1];
        sink.add("film-eyasplays-set", List.of("tick rate 20", "gamemode spectator @s", END + "tp @s " + (X + 0.5) + " " + (Y + 1.5) + " " + (Z - 6.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-eyasplays-roll", List.of("tick rate 10"), 10, () -> {
            d[0] = (io.github.rowena151.endoverhaul.young.YoungDragon) bring(end, "endoverhaul:young_dragon", "", X - 1.5, Z + 0.5, 235);
            d[0].settle(d[0].blockPosition(), 0);
            d[0].sit(4000);
            fixed = null;
            star = d[0].getId();
            roll("eyasplays");
        });
        sink.add("film-eyasplays-play", List.of(), 220, () -> {});
        sink.add("film-eyasplays-pounce", List.of(), 170, () -> d[0].pounceAt((net.minecraft.world.entity.LivingEntity) bring(end, "endoverhaul:scutter", "", X + 3.5, Z + 1.5, 90)));
        sink.add("film-eyasplays-nap", List.of(), 170, () -> d[0].napNow());
        sink.add("film-eyasplays-bolt", List.of("gamemode creative @s"), 200, () -> {}); // one it can see
        sink.add("film-eyasplays-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** The Threshold Keeper at range (scripts/film.sh keeperfar), over the shoulder of a villager who never moves: its Glare, then its chain pull. */
    private static void far(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-keeperfar-set", List.of("tick rate 20", END + "tp @s " + (X + 3.5) + " " + (Y + 0.9) + " " + (Z - 3.5) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-keeperfar-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 1.8, Z + 6.5);
            Mob prey = bring(end, "minecraft:villager", ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]", X + 0.5, Z + 0.5, 0);
            hunt(bring(end, "endoverhaul:threshold_keeper", ",Phase:3", X + 0.5, Z + 12.5, 180), prey);
        });
        sink.add("film-keeperfar-fight", List.of(), 200, () -> roll("keeperfar"));
        sink.add("film-keeperfar-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** Tear Cubes together (scripts/film.sh cubes): they gather and join, drink a pool of tears and a block of water, and burst. */
    private static void cubes(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-cubes-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 2.4) + " " + (Z - 5.5) + " 0 12"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
            for (int x = -4; x <= -2; x++) for (int z = 3; z <= 4; z++) pit(end, X + x, Z + z, io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            pit(end, X + 3, Z + 3, Blocks.WATER.defaultBlockState());
            // unseen walls: a slime that wanders would hop off the set
            for (BlockPos p : BlockPos.betweenClosed(X - 6, Y, Z - 2, X + 6, Y + 8, Z + 8))
                if (p.getX() == X - 6 || p.getX() == X + 6 || p.getZ() == Z - 2 || p.getZ() == Z + 8) end.setBlock(p, Blocks.BARRIER.defaultBlockState(), 2);
        });
        sink.add("film-cubes-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 0.9, Z + 2.5);
            bring(end, "endoverhaul:tear_cube", ",Size:0,DrinkCooldown:60", X - 1.5, Z + 1.5, 0);
            bring(end, "endoverhaul:tear_cube", ",Size:0,DrinkCooldown:60,MergeCooldown:400", X + 2.5, Z + 1.5, 0);
        });
        sink.add("film-cubes-drink", List.of(), 360, () -> roll("cubes"));
        sink.add("film-cubes-join", List.of(), 300, () -> {
            int[][] at = {{-4, 7}, {4, 7}, {0, 0}};
            for (int[] xz : at) bring(end, "endoverhaul:tear_cube", ",Size:0,MergeCooldown:20,DrinkCooldown:9999", X + 0.5 + xz[0], Z + 0.5 + xz[1], 0);
        });
        sink.add("film-cubes-burst", List.of(), 400, () -> {
            for (Entity e : List.copyOf(end.getEntities((Entity) null, new net.minecraft.world.phys.AABB(X - 20, Y - 4, Z - 20, X + 20, Y + 10, Z + 20), e -> e instanceof io.github.rowena151.endoverhaul.pond.TearCube))) {
                var c = (io.github.rowena151.endoverhaul.pond.TearCube) e;
                EndOverhaul.LOGGER.info("FILM cubes: size {} holding {} tears, {} water at {}", c.getSize(), c.heldTears(), c.heldWater(), c.position());
                c.hurt(end.damageSources().genericKill(), 1.0E6F);
            }
        });
        sink.add("film-cubes-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /**
     * The First about their well (scripts/film.sh well): the Wellkeeper's round, two meeting, a Mender at hurt kin, the
     * vigil, an offering, and one that dies mourned.
     */
    private static void well(ServerLevel end, VisualPassTour.Sink sink) {
        BlockPos[] at = new BlockPos[1]; // a generated well out in the Wastes: in a domain they would turn Aberrant
        var roles = io.github.rowena151.endoverhaul.first.FirstRole.values();
        var kin = new java.util.EnumMap<io.github.rowena151.endoverhaul.first.FirstRole, io.github.rowena151.endoverhaul.entity.TheFirst>(io.github.rowena151.endoverhaul.first.FirstRole.class);
        sink.add("film-well-set", List.of("tick rate 20"), 300, () -> {
            cut();
            at[0] = StructTourWell.locate(end, 3000, 0);
            BlockPos w = at[0];
            fixed = new Vec3(w.getX() + 0.5, w.getY() + 1.4, w.getZ() + 0.5);
            end.getServer().getPlayerList().getPlayers().get(0).teleportTo(end, w.getX() + 0.5, w.getY() + 3.2, w.getZ() - 9.5, 0, 14);
            io.github.rowena151.endoverhaul.first.FirstDays.forced = io.github.rowena151.endoverhaul.first.FirstDay.Phase.WORK;
        });
        sink.add("film-well-roll", List.of("tick rate 10"), 10, () -> {
            strike(end);
            BlockPos w = at[0];
            var be = (io.github.rowena151.endoverhaul.block.WellHeartBlockEntity) end.getBlockEntity(w);
            // The well's own First are gone with the rest: past its mourning them, so the new Wellkeeper is its keeper.
            be.count(end);
            be.rewind(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperQuietTicks());
            for (int i = 1; i < roles.length; i++) {
                double a = i * Math.PI / 3;
                int x = w.getX() + (int) Math.round(Math.cos(a) * 5), z = w.getZ() + (int) Math.round(Math.sin(a) * 5);
                var f = (io.github.rowena151.endoverhaul.entity.TheFirst) bring(end, "endoverhaul:the_first", "", x + 0.5, z + 0.5, (float) Math.toDegrees(a));
                f.moveTo(x + 0.5, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
                be.adopt(f);
                if (i == 1) be.promote(end); // the Wellkeeper
                else f.setRole(roles[i]);
                kin.put(roles[i], f);
            }
        });
        sink.add("film-well-work", List.of(), 260, () -> {
            roll("well");
            kin.get(io.github.rowena151.endoverhaul.first.FirstRole.WELLKEEPER).hurry(io.github.rowena151.endoverhaul.first.FirstDays.RimGoal.class);
            kin.get(io.github.rowena151.endoverhaul.first.FirstRole.GATHERER).hurry(io.github.rowena151.endoverhaul.first.FirstDays.MeetGoal.class);
            kin.get(io.github.rowena151.endoverhaul.first.FirstRole.MOURNER).setHealth(12);
            kin.get(io.github.rowena151.endoverhaul.first.FirstRole.MENDER).hurry(io.github.rowena151.endoverhaul.first.FirstDays.MendKinGoal.class);
        });
        sink.add("film-well-vigil", List.of(), 520, () -> {
            kin.values().forEach(f -> f.hurry(io.github.rowena151.endoverhaul.first.FirstDays.VigilGoal.class));
            io.github.rowena151.endoverhaul.first.FirstDays.forced = io.github.rowena151.endoverhaul.first.FirstDay.Phase.VIGIL;
        });
        sink.add("film-well-offering", List.of(), 200, () -> {
            var star = new net.minecraft.world.entity.item.ItemEntity(end, at[0].getX() + 1.5, at[0].getY() + 1, at[0].getZ() + 0.5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHER_STAR));
            star.setDeltaMovement(Vec3.ZERO);
            star.setThrower(end.getServer().getPlayerList().getPlayers().get(0));
            end.addFreshEntity(star);
        });
        sink.add("film-well-mote", List.of(), 110, () -> {
            var mote = io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get().create(end);
            mote.moveTo(at[0].getX() + 0.5, at[0].getY() + 2.2, at[0].getZ() - 2.5, 0, 0);
            mote.markReleased();
            mote.setHome(mote.blockPosition());
            mote.addTag("film");
            end.addFreshEntity(mote);
            io.github.rowena151.endoverhaul.first.FirstDays.moteFreed(end, (io.github.rowena151.endoverhaul.block.WellHeartBlockEntity) end.getBlockEntity(at[0]), mote);
        });
        sink.add("film-well-mole", List.of(), 330, () -> {
            var f = kin.get(io.github.rowena151.endoverhaul.first.FirstRole.GATHERER);
            BlockPos w = at[0];
            int x = w.getX() + 1, z = w.getZ() - 5;
            var mole = bring(end, "endoverhaul:shardmole", "", x + 0.5, z + 0.5, 90);
            mole.moveTo(x + 0.5, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
            f.hurry(io.github.rowena151.endoverhaul.first.FirstDays.SearchGoal.class);
            f.setTarget(mole);
        });
        sink.add("film-well-death", List.of(), 200, () -> kin.get(io.github.rowena151.endoverhaul.first.FirstRole.GATHERER).hurt(end.damageSources().genericKill(), 1.0E6F));
        sink.add("film-well-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            io.github.rowena151.endoverhaul.first.FirstDays.forced = null;
            cut();
        });
    }

    /** The change of shape close up (scripts/film.sh change): a Brewer beside one that brews, grown into an Ingestor with a full sac, and shrunk back. */
    private static void change(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-change-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 0.9) + " " + (Z - 6.2) + " 0 2"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-change-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 1.6, Z + 1.5);
            actor = bring(end, "endoverhaul:end_brewer", ",BreathFed:7,NoAI:1b", X + 0.5, Z + 1.5, 190);
            bring(end, "endoverhaul:end_brewer", ",BrewState:1,BrewTicks:9999,Potion:\"minecraft:healing\",NoAI:1b", X + 3.2, Z + 2.5, 160);
        });
        sink.add("film-change-stand", List.of(), 70, () -> roll("change"));
        sink.add("film-change-grow", List.of(), 130, () -> {
            actor.discard();
            bring(end, "endoverhaul:end_brewer", ",BreathFed:8,Changing:1b", X + 0.5, Z + 1.5, 190);
        });
        sink.add("film-change-shrink", List.of(), 130, () -> end.getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.Ingestor.class,
                new net.minecraft.world.phys.AABB(X - 8, Y - 4, Z - 8, X + 8, Y + 8, Z + 8)).forEach(io.github.rowena151.endoverhaul.brewer.Ingestor::shrink));
        sink.add("film-change-full", List.of(), 70, () -> {
            strike(end);
            bring(end, "endoverhaul:ingestor", ",Stock:8,Seed:{id:\"minecraft:ghast_tear\",count:1},NoAI:1b", X - 1.2, Z + 2.5, 190);
            bring(end, "endoverhaul:ingestor", ",NoAI:1b", X + 3.2, Z + 3.5, 170);
        });
        sink.add("film-change-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** An Ingestor and two Brewers (scripts/film.sh pour): it calls them over and fills them, fills a cauldron, shrinks back into a Brewer, and that one grows again. */
    private static void pour(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-pour-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 1.2) + " " + (Z - 6.5) + " 0 8"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-pour-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.2, Y + 1.4, Z + 1.5);
            actor = bring(end, "endoverhaul:ingestor", ",Stock:4,Seed:{id:\"minecraft:ghast_tear\",count:1}", X - 1.8, Z + 1.5, 200);
            bring(end, "endoverhaul:end_brewer", "", X + 0.6, Z + 1.5, 120);
            bring(end, "endoverhaul:end_brewer", "", X - 3.0, Z + 8.0, 60);
        });
        sink.add("film-pour-fill", List.of(), 210, () -> roll("pour"));
        sink.add("film-pour-again", List.of(), 230, () -> ((io.github.rowena151.endoverhaul.brewer.Ingestor) actor).restDone());
        sink.add("film-pour-pot", List.of(END + "setblock " + (X + 1) + " " + Y + " " + (Z - 1) + " minecraft:cauldron"), 150, () -> ((io.github.rowena151.endoverhaul.brewer.Ingestor) actor).restDone());
        sink.add("film-pour-shrink", List.of(), 130, () -> ((io.github.rowena151.endoverhaul.brewer.Ingestor) actor).shrink());
        sink.add("film-pour-grow", List.of(END + "setblock " + (X + 1) + " " + Y + " " + (Z - 1) + " minecraft:air"), 130, () -> {
            strike(end);
            bring(end, "endoverhaul:end_brewer", ",BreathFed:8,Changing:1b", X - 0.5, Z + 1.5, 200);
        });
        sink.add("film-pour-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** A Brewer overfilled (scripts/film.sh overfull): a player puts in the last two gunpowder, it stands and strains, runs at a Spider and bursts; then a wild one is shot. */
    private static void overfull(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-overfull-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 0.6) + " " + (Z - 5.0) + " 0 6"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-overfull-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 1.1, Z + 1.5);
            actor = bring(end, "endoverhaul:end_brewer", ",BrewState:2,Clumps:3,Gunpowder:2,Potion:\"minecraft:slowness\"", X + 0.5, Z + 1.5, 190);
        });
        Runnable gunpowder = () -> {
            var p = end.getServer().getPlayerList().getPlayers().getFirst();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GUNPOWDER));
            actor.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND); // not interactOn: whoever films may be a spectator
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        };
        sink.add("film-overfull-look", List.of(), 60, () -> roll("overfull"));
        sink.add("film-overfull-third", List.of(), 60, gunpowder);
        sink.add("film-overfull-fourth", List.of(), 220, gunpowder);
        sink.add("film-overfull-chase", List.of(), 170, () -> {
            fixed = new Vec3(X + 3, Y + 1.0, Z + 3);
            bring(end, "minecraft:spider", ",NoAI:1b", X + 7, Z + 5, 90);
        });
        sink.add("film-overfull-wild", List.of(), 90, () -> {
            strike(end);
            fixed = new Vec3(X + 0.5, Y + 1.0, Z + 1.5);
            actor = bring(end, "endoverhaul:end_brewer", ",BrewState:2,Clumps:3,Gunpowder:4,Overfull:1b,Feral:1b,Potion:\"minecraft:harming\"", X + 0.5, Z + 1.5, 170);
            bring(end, "minecraft:pig", "", X + 2.4, Z + 2.0, 90);
        });
        sink.add("film-overfull-shot", List.of(), 60, () -> actor.hurt(end.damageSources().generic(), 40));
        sink.add("film-overfull-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** A Moonfish close by (scripts/film.sh moonfish): hanging in the air, each of its antics, and how it dies. */
    private static void moonfish(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-moonfish-set", List.of("tick rate 20", END + "tp @s " + (X + 0.5) + " " + (Y + 0.6) + " " + (Z - 2.6) + " 0 0"), 30, () -> {
            cut();
            strike(end);
            build(end, Set.FLOOR);
        });
        sink.add("film-moonfish-roll", List.of("tick rate 10"), 10, () -> {
            fixed = new Vec3(X + 0.5, Y + 2.35, Z + 1.5);
            actor = bring(end, "endoverhaul:moonfish", ",NoAI:1b", X + 0.5, Z + 1.5, 140);
            actor.moveTo(X + 0.5, Y + 1.75, Z + 1.5);
        });
        String[] clips = {"glide", "blow", "tumble", "lap", "dizzy", "puff"};
        int[] ticks = {80, 108, 86, 80, 84, 44};
        for (int i = 0; i < clips.length; i++) {
            String clip = clips[i];
            boolean first = i == 0;
            sink.add("film-moonfish-" + clip, List.of(), ticks[i], () -> {
                if (first) roll("moonfish");
                actor.setCustomName(net.minecraft.network.chat.Component.literal("anim:" + clip)); // Anims.tourPose
            });
        }
        sink.add("film-moonfish-death", List.of(), 70, () -> {
            fixed = new Vec3(X + 0.5, Y + 2.8, Z + 1.5); // it goes up
            actor.hurt(end.damageSources().genericKill(), 1.0E6F);
        });
        sink.add("film-moonfish-cut", List.of("tick rate 20"), 5, () -> {
            fixed = null;
            cut();
        });
    }

    /** One block of liquid let into the floor, on ground of its own. */
    private static void pit(ServerLevel end, int x, int z, BlockState liquid) {
        end.setBlock(new BlockPos(x, Y - 2, z), Blocks.END_STONE.defaultBlockState(), 2);
        end.setBlock(new BlockPos(x, Y - 1, z), liquid, 2);
    }

    static Mob bring(ServerLevel end, String type, String nbt, double x, double z, float yaw) {
        EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type));
        Mob m = (Mob) t.create(end);
        net.minecraft.nbt.ListTag riders;
        try {
            var tag = m.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            tag.merge(net.minecraft.nbt.TagParser.parseTag("{PersistenceRequired:1b" + nbt + "}"));
            m.load(tag);
            riders = tag.getList("Passengers", net.minecraft.nbt.Tag.TAG_COMPOUND);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
        m.moveTo(x, Y, z, yaw, 0);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
        m.addTag("film");
        end.addFreshEntity(m);
        for (int i = 0; i < riders.size(); i++)
            EntityType.create(riders.getCompound(i), end).ifPresent(r -> {
                r.moveTo(x, Y, z, yaw, 0);
                r.addTag("film");
                end.addFreshEntity(r);
                r.startRiding(m, true);
            });
        return m;
    }

    static void go(double dx, double dz, double speed) {
        actor.getNavigation().stop();
        actor.getNavigation().moveTo(X + 0.5 + dx, Y, Z + 0.5 + dz, speed);
    }

    static void strike(ServerLevel end) {
        List<Entity> all = new ArrayList<>();
        for (Entity e : end.getAllEntities()) if (!(e instanceof net.minecraft.world.entity.player.Player)) all.add(e);
        all.forEach(Entity::discard);
    }

    /** Has the camera follow {@code m}. */
    static void follow(Mob m) {
        actor = m;
        fixed = null;
        star = m.getId();
    }

    static void strikeDragons(ServerLevel end) {
        List<Entity> all = new ArrayList<>();
        for (Entity e : end.getAllEntities()) if (e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) all.add(e);
        all.forEach(Entity::discard);
    }

    static void build(ServerLevel end, Set set) {
        BlockState floor = Blocks.END_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(X - 12, Y - 3, Z - 16, X + 12, Y + 14, Z + 12)) {
            boolean wall = set == Set.WALL && p.getZ() >= Z + 7 && p.getY() < Y + 5;
            end.setBlock(p, p.getY() < Y || wall ? floor : air, 2);
        }
        if (set == Set.TEARS) for (BlockPos p : BlockPos.betweenClosed(X - 11, Y - 2, Z - 6, X + 11, Y - 1, Z + 11)) end.setBlock(p, io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
        if (set == Set.CHORUS)
            for (int[] at : new int[][] {{-3, 3}, {2, 4}}) net.minecraft.world.level.block.ChorusFlowerBlock.generatePlant(end, new BlockPos(X + at[0], Y, Z + at[1]), net.minecraft.util.RandomSource.create(7), 6);
    }

    // ---- camera (render thread) ----

    private static boolean loaded;

    /** For a tour that films by itself, with {@link #roll} and {@link #cut} and its own camera. */
    static void ownCamera() {
        if (loaded) return;
        loaded = true;
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> frame(e.getPartialTick().getGameTimeDeltaPartialTick(false)));
    }

    static void roll(String name) {
        File dir = new File(Minecraft.getInstance().gameDirectory, "film/" + name);
        dir.mkdirs();
        File[] old = dir.listFiles((d, s) -> s.endsWith(".jpg"));
        if (old != null) for (File o : old) o.delete();
        onClient(() -> {
            frames = 0;
            firstFrame = Double.NaN;
            aim = null;
            writer = Executors.newFixedThreadPool(2);
            folder = dir;
        });
    }

    static void cut() {
        onClient(() -> {
            if (folder == null) return;
            EndOverhaul.LOGGER.info("FILM {}: {} frames", folder.getName(), frames);
            folder = null;
            writer.shutdown();
            try {
                writer.awaitTermination(60, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** The camera stays where it stands and turns after the mob, a little late, as a person watching it would. */
    private static void look(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (star < 0 && fixed == null || mc.level == null) return;
        Entity m = mc.level.getEntity(star);
        if (m != null) {
            Vec3 at = m.getPosition((float) e.getPartialTick()).add(0, m.getBbHeight() * 0.5, 0);
            aim = aim == null ? at : aim.lerp(at, ease);
        }
        if (fixed != null) aim = fixed;
        if (aim == null) return;
        Vec3 d = aim.subtract(e.getCamera().getPosition());
        e.setYaw((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
        e.setPitch((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static void frame(float partial) {
        File dir = folder;
        Minecraft mc = Minecraft.getInstance();
        if (dir == null || mc.level == null) return;
        double now = (mc.level.getGameTime() + partial) / 20.0;
        if (Double.isNaN(firstFrame)) firstFrame = now;
        int due = (int) Math.floor((now - firstFrame) * FPS);
        if (due < frames) return;
        NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        int from = frames, to = due;
        frames = due + 1;
        writer.execute(() -> write(dir, shot, from, to));
    }

    /** Saves a frame, repeated for any the machine was too slow to draw. */
    private static void write(File dir, NativeImage shot, int from, int to) {
        try (shot) {
            int w = shot.getWidth(), h = shot.getHeight();
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            int[] px = shot.getPixelsRGBA();
            for (int i = 0; i < px.length; i++) px[i] = (px[i] & 0xFF) << 16 | px[i] & 0xFF00 | px[i] >> 16 & 0xFF;
            img.setRGB(0, 0, w, h, px, 0, w);
            for (int i = from; i <= to; i++) javax.imageio.ImageIO.write(img, "jpg", new File(dir, String.format("%05d.jpg", i)));
        } catch (IOException e) {
            EndOverhaul.LOGGER.warn("FILM frame {} not saved", from, e);
        }
    }
}
