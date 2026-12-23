package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Peaceful creatures that strike back (combat/FightBack), with a villager who hits them in the player's place:
 * {@code scripts/film.sh back-vaulter back-dodge back-calf back-lances back-stuck back-reed back-ray back-elder back-pod}.
 */
final class FilmFightBack {
    private FilmFightBack() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static final String YOU = ",Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]";

    /** @param wet in a glass tank  @param cast puts the creatures there: the first is struck  @param you where "you" stand  @param dodge steps aside once it is about to come */
    private record Scene(String name, boolean wet, double dist, double eye, Consumer<List<Mob>> cast, Vec3 you, boolean dodge, int ticks) {}

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        List<Scene> scenes = List.of(
                new Scene("vaulter", false, 13, 2.4, m -> m.add(at(end, "vaulter", "", -2.5, 0, 0, -90)), new Vec3(1.5, 0, 0), false, 200),
                new Scene("dodge", false, 11, 2.2, m -> m.add(at(end, "vaulter", "", -2.5, 0, 0, -90)), new Vec3(1.5, 0, 0), true, 200),
                new Scene("calf", false, 11, 2.4, m -> {
                    m.add(at(end, "vaulter", ",Age:-24000", 0, 0, 0, -90));
                    m.add(at(end, "vaulter", "", -4, 0, 1, -90));
                }, new Vec3(1.8, 0, 0), false, 220),
                new Scene("lances", false, 13, 3.5, m -> m.addAll(school(end)), new Vec3(0, 0, 0), false, 460),
                new Scene("stuck", false, 9, 2.6, m -> {
                    for (BlockPos p : BlockPos.betweenClosed(X - 4, Y, Z + 5, X + 4, Y + 3, Z + 5)) end.setBlock(p, Blocks.END_STONE_BRICKS.defaultBlockState(), 2);
                    m.addAll(school(end));
                }, new Vec3(0, 0, 1), true, 460),
                new Scene("reed", true, 6.3, 1.4, m -> m.add(at(end, "reedlance", "", 0, 2, 0, -90)), new Vec3(3.0, 1.6, 0), false, 200),
                new Scene("ray", true, 5.8, 1.4, m -> m.add(at(end, "tideray", "", -1.2, 2, 0, -90)), new Vec3(1.2, 1.4, 0), false, 200),
                new Scene("elder", false, 15, 3.4, m -> m.add(at(end, "elder_wyrm", "", -7, 3, 1, -90)), new Vec3(3, 0, 0), false, 330),
                new Scene("pod", false, 16, 4.5, m -> {
                    m.add(at(end, "void_drifter", "", 0, -0.6, 4, -90));
                    m.add(at(end, "void_drifter", ",PersistenceRequired:0b", -9, -0.6, 1, -90));
                    m.add(at(end, "void_drifter", ",Age:-24000", -3, -0.6, 7, -90));
                    ((io.github.rowena151.endoverhaul.entity.VoidDrifter) m.get(1)).setLarge(true);
                }, new Vec3(4.5, 0, 0), false, 300));
        for (Scene s : scenes) if (onlys.stream().anyMatch(o -> ("film-back-" + s.name() + "-").startsWith(o))) scene(end, s, sink);
    }

    private static List<Skyfish> school(ServerLevel end) {
        return Skyfish.place(end, Skyfish.type(Skyfish.Species.SKYLANCE), Skyfish.Species.SKYLANCE, new Vec3(X + 0.5, Y + 5, Z + 6), 5);
    }

    private static Mob at(ServerLevel end, String name, String nbt, double dx, double dy, double dz, float yaw) {
        Mob m = FilmTour.bring(end, (name.equals("villager") ? "minecraft:" : "endoverhaul:") + name, nbt, X + 0.5 + dx, Z + 2.5 + dz, yaw);
        m.moveTo(X + 0.5 + dx, Y + dy, Z + 2.5 + dz, yaw, 0);
        return m;
    }

    private static void scene(ServerLevel end, Scene s, VisualPassTour.Sink sink) {
        String n = "film-back-" + s.name() + "-";
        List<Mob> cast = new ArrayList<>();
        Mob[] you = new Mob[1];
        sink.add(n + "set", List.of("tick rate 20", "difficulty normal", "effect give @s night_vision infinite 0 true",
                FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + s.eye() - 1.62 + (s.wet() ? 1.6 : 1)) + " " + (Z + 2.5 - s.dist()) + " 0 0"), 30, () -> {
            if (s.wet()) FilmFish.tank(end);
            else FilmHerds.stage(end, s.name().equals("elder") ? 16 : 9);
            if (s.name().equals("pod")) for (BlockPos p : BlockPos.betweenClosed(X - 18, Y - 3, Z - 3, X + 18, Y + 6, Z + 18)) { // a pool, and a jetty "you" stand on
                boolean rim = Math.abs(p.getX() - X) == 18 || p.getZ() == Z - 3 || p.getZ() == Z + 18 || p.getX() >= X + 4 && Math.abs(p.getZ() - Z - 2) <= 2;
                end.setBlock(p, p.getY() >= Y ? Blocks.AIR.defaultBlockState() : rim || p.getY() < Y - 2 ? Blocks.END_STONE.defaultBlockState()
                        : io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
            }
        });
        sink.add(n + "roll", List.of("tick rate 10"), 12, () -> {
            cast.clear();
            FilmTour.fixed = new Vec3(X + 0.5 + (s.name().equals("vaulter") ? 2 : 0), Y + (s.wet() ? 2.2 : s.name().equals("lances") ? 2 : 1), Z + 2.5);
            s.cast().accept(cast);
            you[0] = at(end, "villager", YOU, s.you().x, s.you().y, s.you().z, 90);
            ((Villager) you[0]).getBrain().removeAllBehaviors();
            you[0].setNoGravity(s.wet());
            FilmTour.roll("back-" + s.name());
        });
        sink.add(n + "hit", List.of(), 1, () -> {
            you[0].swing(InteractionHand.MAIN_HAND);
            cast.get(0).hurt(end.damageSources().mobAttack(you[0]), 1);
        });
        int[] wound = {0}, side = {1};
        if (!s.dodge()) sink.add(n + "act", List.of(), s.ticks(), () -> {});
        else for (int i = 0; i < s.ticks(); i++) sink.add(n + "act" + i, List.of(), 1, () -> {
            boolean up = cast.stream().anyMatch(m -> m instanceof WindUp w && w.windingUp() || WindUp.of(m));
            wound[0] = up ? wound[0] + 1 : 0;
            if (wound[0] != (cast.size() > 1 ? 21 : 23)) return;
            side[0] = -side[0];
            if (cast.size() > 1) you[0].moveTo(X + 0.5 + side[0] * 1.5, Y, Z + 3.5, 180, 0);
            else you[0].moveTo(X + 2.0, Y, Z + 5.0, 135, 0);
        });
        FilmHerds.end(n, sink);
    }
}
