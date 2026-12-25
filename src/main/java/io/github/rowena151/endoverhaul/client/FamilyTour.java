package io.github.rowena151.endoverhaul.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

/** {@code scripts/tour.sh family}: every young one beside a grown one of its kind (family/), and the Eyas of a Ragwing and of a Veilwing. */
final class FamilyTour {
    private FamilyTour() {}

    private static final int X = 40, Y = 150, Z = 440;
    private static final String END = "execute in minecraft:the_end run ";

    static void stops(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("family-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect give @s night_vision infinite 0 true", at(0, 3)), 80, () -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true);
            for (BlockPos p : BlockPos.betweenClosed(X - 12, Y - 2, Z - 6, X + 12, Y - 1, Z + 10)) end.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2);
        });
        row(end, sink, "small", 2.9, 2.0, 0, "shardmole", "storm_shardmole", "knucklebone");
        row(end, sink, "small2", 2.9, 2.0, 0, "eggshell_knucklebone", "rasp", "chorus_moth");
        row(end, sink, "sky", 3.4, 1.9, 0.3, "skyray", "moonfish", "skylance", "gloamfish");
        row(end, sink, "water", 4.6, 2.6, 0.3, "tideray", "bellfish", "deepwisp", "reedlance");
        sink.add("family-eyas", List.of(at(0, 4.5)), 60, () -> {
            clear(end);
            put(end, "young_dragon", "", -1.6, 0);
            put(end, "young_dragon", ",Veil:1b", 1.6, 0);
        });
    }

    private static String at(double dx, double dist) {
        return END + "tp @s " + (X + 0.5 + dx) + " " + (Y - 0.2) + " " + (Z + 0.5 - dist) + " 0 16";
    }

    /** The kinds side by side, a grown one of each and a young one to its left, {@code up} blocks over the ground. */
    private static void row(ServerLevel end, VisualPassTour.Sink sink, String name, double dist, double gap, double up, String... kinds) {
        sink.add("family-" + name, List.of(at(0, dist)), 60, () -> {
            clear(end);
            for (int i = 0; i < kinds.length; i++) {
                double x = (i - (kinds.length - 1) / 2.0) * gap;
                put(end, kinds[i], "", x + 0.45, up);
                put(end, kinds[i], ",FamilyAge:-24000", x - 0.6, up);
            }
        });
    }

    private static void clear(ServerLevel end) {
        for (Entity e : end.getEntities((Entity) null, new net.minecraft.world.phys.AABB(X - 20, Y - 8, Z - 20, X + 20, Y + 20, Z + 20), e -> e instanceof Mob)) e.discard();
    }

    private static void put(ServerLevel end, String type, String nbt, double dx, double up) {
        Mob m = FilmTour.bring(end, "endoverhaul:" + type, ",NoAI:1b,NoGravity:1b" + nbt, X + 0.5 + dx, Z + 0.5, 150);
        m.moveTo(X + 0.5 + dx, Y + up, Z + 0.5, 150, 0);
        m.setYBodyRot(150);
        m.setYHeadRot(150);
    }
}
