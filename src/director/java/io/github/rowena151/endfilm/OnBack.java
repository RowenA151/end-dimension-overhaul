package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.rowena151.endoverhaul.boss.TrueWyrm;
import io.github.rowena151.endoverhaul.boss.WyrmRules;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** "back": {actor: [[time, blocks behind its head, blocks aside], ...]}: whoever stands on the True Wyrm's back, there in every picture while it swims, turns and rolls. */
final class OnBack {
    private OnBack() {}

    static void set(JsonObject shot, double t, double start, float partial) {
        if (!shot.has("back")) return;
        TrueWyrm w = TrueWyrm.all(true).stream().filter(o -> !o.isRemoved()).max(java.util.Comparator.comparingInt(net.minecraft.world.entity.Entity::getId)).orElse(null) /* the last to come */;
        if (w == null) return;
        for (var k : shot.getAsJsonObject("back").entrySet()) {
            Actor a = Director.cast.get(k.getKey());
            double[] at = at(k.getValue().getAsJsonArray(), t - start);
            Vec3 feet = w.top(at[0], at[1], a.entity.getBbHeight(), partial);
            Vec3 ahead = at[0] > 8 ? w.top(at[0] - 7, 0, 0, partial).add(0, 1.2, 0) : feet.add(w.flow(at[0]).scale(12)).add(0, 1, 0);
            a.along(feet.subtract(Director.origin), Vec3.ZERO, t, true);
            a.watch(ahead, t);
        }
    }

    private static double[] at(JsonArray keys, double t) {
        JsonArray was = keys.get(0).getAsJsonArray();
        for (var e : keys) {
            JsonArray k = e.getAsJsonArray();
            if (k.get(0).getAsDouble() >= t) {
                double span = k.get(0).getAsDouble() - was.get(0).getAsDouble(), u = span <= 0 ? 0 : Mth.clamp((t - was.get(0).getAsDouble()) / span, 0, 1);
                return new double[] {Mth.clamp(Mth.lerp(u, was.get(1).getAsDouble(), k.get(1).getAsDouble()), 1, WyrmRules.LENGTH - 7), Mth.lerp(u, was.get(2).getAsDouble(), k.get(2).getAsDouble())};
            }
            was = k;
        }
        return new double[] {was.get(1).getAsDouble(), was.get(2).getAsDouble()};
    }
}
