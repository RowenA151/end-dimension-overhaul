package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.endfolk.EndermanArts;
import io.github.rowena151.endoverhaul.endfolk.EndermanCompany;
import io.github.rowena151.endoverhaul.endfolk.HurlGoal;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What vanilla's Endermen and Shulkers do more in the End ({@code endfolk/}), a villager in the player's place:
 * {@code scripts/film.sh folk-hurl folk-bow folk-swap folk-cower folk-greet folk-pass folk-gaze folk-snap folk-shelter folk-shell folk-knock folk-tend folk-window folk-peek folk-tryblink folk-crew folk-crewlast folk-crewfall}. With
 * {@code TOUR_GRADLE_ARGS=-PwithEmf} and Fresh Animations in run-tour/resourcepacks (and options.txt): the same over its animations.
 */
final class FilmEndFolk {
    private FilmEndFolk() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static final String YOU = ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]";

    /** @param roll puts the creatures there  @param beat ticks later  @param act this happens  @param ticks how long it films from there */
    private record Scene(String name, double dist, double eye, Consumer<Mob[]> roll, int beat, Consumer<Mob[]> act, int ticks) {}

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        List<Scene> scenes = List.of(
                new Scene("hurl", 11, 2.4, m -> {
                    for (int y = 0; y < 4; y++) end.setBlock(new BlockPos(X + 5, Y + y, Z + 2), ModEndStone.END_COBBLESTONE.get().defaultBlockState(), 3);
                    m[0] = FilmTour.bring(end, "minecraft:enderman", "", X - 3.5, Z + 2.5, -90);
                    m[1] = FilmTour.bring(end, "minecraft:villager", YOU, X + 5.5, Z + 2.5, 90);
                    m[1].moveTo(X + 5.5, Y + 4, Z + 2.5, 90, 0);
                }, 16, m -> {
                    m[0].setTarget(m[1]);
                    m[0].goalSelector.getAvailableGoals().forEach(g -> {
                        if (g.getGoal() instanceof HurlGoal h) h.ready();
                    });
                }, 300),
                new Scene("bow", 7, 2.2, m -> m[0] = FilmTour.bring(end, "minecraft:enderman", "", X + 0.5, Z + 2.5, 180), 20, m -> EndermanArts.bow((EnderMan) m[0], you(end)), 130),
                new Scene("swap", 7, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:enderman", "", X + 0.5, Z + 2.5, 180);
                    ((EnderMan) m[0]).setCarriedBlock(Blocks.GRASS_BLOCK.defaultBlockState());
                }, 20, m -> FilmHerds.say("swap", swap(end, (EnderMan) m[0])), 130),
                new Scene("cower", 8, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:enderman", "", X - 1.0, Z + 2.0, -160);
                    m[1] = FilmTour.bring(end, "minecraft:enderman", "", X + 2.2, Z + 3.5, 150);
                }, 20, m -> {
                    Mob d = EntityType.ENDER_DRAGON.create(end);
                    d.moveTo(X + 0.5, Y + 22, Z + 4, 90, 0);
                    d.setNoAi(true);
                    end.addFreshEntity(d);
                }, 180),
                new Scene("greet", 9, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:enderman", "", X - 4.0, Z + 2.5, -90);
                    m[1] = FilmTour.bring(end, "minecraft:enderman", "", X + 2.5, Z + 3.0, 150);
                }, 20, m -> FilmHerds.say("greet", EndermanCompany.gather((EnderMan) m[0], EndermanCompany.Act.BOW) != null), 220),
                new Scene("pass", 9, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:enderman", "", X - 3.0, Z + 2.5, -90);
                    m[1] = FilmTour.bring(end, "minecraft:enderman", "", X + 2.0, Z + 3.0, 150);
                    ((EnderMan) m[0]).setCarriedBlock(Blocks.GRASS_BLOCK.defaultBlockState());
                }, 20, m -> FilmHerds.say("pass", EndermanCompany.gather((EnderMan) m[0], EndermanCompany.Act.PASS) != null), 180),
                new Scene("gaze", 11, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:enderman", "", X + 0.5, Z + 3.0, 120);
                    FilmTour.bring(end, "minecraft:enderman", "", X - 3.0, Z + 4.0, -100);
                    FilmTour.bring(end, "minecraft:enderman", "", X + 3.5, Z + 2.0, 30);
                    FilmTour.bring(end, "minecraft:enderman", "", X + 2.0, Z + 6.0, 170);
                }, 20, m -> FilmHerds.say("gaze", EndermanCompany.gather((EnderMan) m[0], EndermanCompany.Act.GAZE) != null), 260),
                new Scene("snap", 6, 2.0, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:shulker", "", X + 0.5, Z + 2.5, 0);
                    m[1] = FilmTour.bring(end, "minecraft:villager", YOU, X + 1.85, Z + 2.5, 90);
                }, 20, m -> m[0].setTarget(m[1]), 130),
                new Scene("shelter", 8, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:shulker", "", X + 2.5, Z + 2.5, 0);
                    m[1] = FilmTour.bring(end, "endoverhaul:shellless_shulker", "", X - 4.0, Z + 2.5, -90);
                }, 20, m -> m[1].setHealth(4), 460),
                new Scene("shell", 7, 2.0, m -> m[0] = FilmTour.bring(end, "endoverhaul:shellless_shulker", "", X - 3.0, Z + 2.5, -90), 16, m -> {
                    ItemEntity i = new ItemEntity(end, X + 0.5, Y + 1.5, Z - 1.0, new ItemStack(Items.SHULKER_SHELL), 0.02, 0.2, 0.14);
                    i.setThrower(you(end));
                    end.addFreshEntity(i);
                }, 220),
                new Scene("knock", 6, 1.9, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:shellward", "", X + 1.5, Z + 3.0, 180);
                    m[1] = FilmTour.bring(end, "endoverhaul:shellless_shulker", "", X - 2.0, Z + 1.8, -90);
                }, 10, m -> {}, 420),
                // what the city's own do by themselves
                new Scene("tend", 7, 2.2, m -> {
                    for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) end.setBlock(new BlockPos(X + 2, Y + y, Z + 1 + x), Blocks.PURPUR_BLOCK.defaultBlockState(), 3);
                    m[0] = FilmTour.bring(end, "endoverhaul:custodian", "", X + 0.5, Z + 2.5, -90);
                }, 30, m -> FilmHerds.say("tend", ((io.github.rowena151.endoverhaul.custodian.Custodian) m[0]).stopAt("idle_tend", new BlockPos(X + 2, Y + 2, Z + 2))), 160),
                new Scene("window", 7, 2.2, m -> {
                    for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) end.setBlock(new BlockPos(X + 2, Y + y, Z + 1 + x), (x == 1 && y > 0 ? Blocks.MAGENTA_STAINED_GLASS : Blocks.PURPUR_BLOCK).defaultBlockState(), 3);
                    m[0] = FilmTour.bring(end, "endoverhaul:custodian", "", X + 0.5, Z + 2.5, -90);
                }, 30, m -> FilmHerds.say("window", ((io.github.rowena151.endoverhaul.custodian.Custodian) m[0]).stopAt("idle_window", new BlockPos(X + 2, Y + 1, Z + 2))), 170),
                new Scene("peek", 4, 1.4, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:shellward", "", X + 0.5, Z + 2.5, 180);
                    m[1] = FilmTour.bring(end, "minecraft:villager", YOU, X - 1.5, Z - 5.5, 180);
                }, 30, m -> FilmHerds.say("peek", ((io.github.rowena151.endoverhaul.entity.Shellward) m[0]).peekAt(m[1])), 170),
                new Scene("tryblink", 6, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:stilled", ",Domain:1L", X + 0.5, Z + 2.5, 200);
                    m[0].goalSelector.removeAllGoals(g -> true); // or it is off to work before the other goes
                    m[1] = FilmTour.bring(end, "minecraft:enderman", "", X + 3.0, Z + 4.5, 180);
                }, 215, m -> {
                    Vec3 to = new Vec3(X - 1.8, Y, Z + 0.5);
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity(m[1], to.x, to.y, to.z));
                    m[1].teleportTo(to.x, to.y, to.z);
                }, 110),
                // the Threshold Keeper's crew: idle, then each phase, one out of each arm and off to the Shellward
                new Scene("crew", 8, 2.4, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:threshold_keeper", ",Phase:1", X + 0.5, Z + 2.5, 180);
                    m[1] = FilmTour.bring(end, "endoverhaul:shellward", "", X + 5.5, Z + 5.0, 180);
                }, 160, m -> {
                    strike(m[0], 0.61F);
                }, 200),
                new Scene("crewlast", 8, 2.4, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:threshold_keeper", ",Phase:2,Crew:3", X + 0.5, Z + 2.5, 180);
                    m[0].setHealth(m[0].getMaxHealth() * 0.5F);
                }, 60, m -> strike(m[0], 0.26F), 200),
                new Scene("crewfall", 8, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:threshold_keeper", ",Phase:3,Crew:2", X + 0.5, Z + 2.5, 180);
                    m[0].setHealth(m[0].getMaxHealth() * 0.2F);
                    m[1] = FilmTour.bring(end, "minecraft:shulker", "", X + 5.5, Z + 4.5, 0);
                }, 40, m -> m[0].kill(), 340));
        for (Scene s : scenes) if (onlys.stream().anyMatch(o -> ("film-folk-" + s.name() + "-").startsWith(o))) scene(end, s, sink);
    }

    /** Down to {@code share} of its health, and one more blow. */
    private static void strike(Mob m, float share) {
        m.moveTo(m.getX(), m.getY(), m.getZ(), 180, 0); // facing the camera, and staying so
        m.setYBodyRot(180);
        m.setYHeadRot(180);
        m.setNoAi(true);
        m.setHealth(m.getMaxHealth() * share);
        m.invulnerableTime = 0;
        m.hurt(m.damageSources().generic(), m.getMaxHealth() * 0.05F);
    }

    private static ServerPlayer you(ServerLevel end) {
        return end.players().getFirst();
    }

    /** The one behind the camera is a spectator, whom it would take nothing from: for a moment they aren't. */
    private static boolean swap(ServerLevel end, EnderMan man) {
        ServerPlayer p = you(end);
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        return EndermanArts.offer(man, p, new ItemStack(Items.MELON));
    }

    private static void scene(ServerLevel end, Scene s, VisualPassTour.Sink sink) {
        String n = "film-folk-" + s.name() + "-";
        Mob[] m = new Mob[2];
        sink.add(n + "set", List.of("tick rate 20", "difficulty normal", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + s.eye() - 1.62 + 1) + " " + (Z + 2.5 - s.dist()) + " 0 8"), 30, () -> FilmHerds.stage(end, 9));
        sink.add(n + "roll", List.of("tick rate 10"), s.beat(), () -> {
            FilmTour.fixed = new Vec3(X + 0.5, Y + (s.name().equals("hurl") ? 2.0 : 1.0), Z + 2.5);
            s.roll().accept(m);
            FilmTour.roll("folk-" + s.name());
        });
        sink.add(n + "act", List.of(), s.ticks(), () -> s.act().accept(m));
        FilmHerds.end(n, sink);
    }
}
