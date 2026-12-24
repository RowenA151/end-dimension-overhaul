package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.boneshoals.BoneBreath;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boneshoals.KnuckleboneSpawner;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.gametest.BoneShoalsSmoke;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Screenshot stops for the Bone Shoals (2026-12-22): from the air, along the spine, inside the ribs, before and inside the skull, from below, its Knucklebones, and
 * the breath as it passes and as it leaves the jaws. Run with {@code scripts/tour.sh bones}.
 */
final class BoneShoalsTour {
    private BoneShoalsTour() {}

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        DragonBones[] at = new DragonBones[1];
        sink.add("bones-go", List.of("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("bones-wide", List.of(), 500, () -> {
            var l = EndLattice.get(server);
            at[0] = DragonfallSource.bones(l, BoneShoalsSmoke.nearest(l));
            look(server, end, at[0], 5, 62, 26, 0, 0, 0);
        });
        sink.add("bones-long", List.of(), 120, () -> look(server, end, at[0], -88, 16, 12, 20, 2, 0));
        sink.add("bones-ribs", List.of(), 120, () -> look(server, end, at[0], -22, 2.5, 0, 30, 4, 0));
        sink.add("bones-lungs", List.of(), 120, () -> look(server, end, at[0], 14, 3, 5, 9, -1, 0));
        sink.add("bones-throat", List.of(), 120, () -> face(server, end, at[0], 7, 2.5, 2, -2, -2));
        sink.add("bones-ribs-out", List.of(), 120, () -> look(server, end, at[0], -14, 5, 30, 4, 3, 0));
        sink.add("bones-skull", List.of(), 120, () -> face(server, end, at[0], 16, 4, 7, -5, 1));
        sink.add("bones-skull-side", List.of(), 120, () -> face(server, end, at[0], -2, 5, 17, -6, 2));
        sink.add("bones-skull-in", List.of(), 120, () -> face(server, end, at[0], 2, 0.6, 0, -12, 0));
        sink.add("bones-skull-urns", List.of(), 120, () -> {
            int[] r = at[0].room();
            double[] f = at[0].facing();
            go(server, end, new Vec3(r[0] + 0.5 + f[0] * 3.6, r[1] + 1.7, r[2] + 0.5 + f[1] * 3.6), new Vec3(r[0] + 0.5 - f[0], r[1] + 0.4, r[2] + 0.5 - f[1]));
        });
        sink.add("bones-plumes", List.of(), 120, () -> look(server, end, at[0], 6, 3.5, 12, 14, 0, 4));
        sink.add("bones-under", List.of(), 120, () -> look(server, end, at[0], -30, -16, 45, 0, -2, 0));
        // the rib ends in the outer ground: from its edge toward the body, along both sides, and from over it
        double[][] from = {{0, 9, 62, 0, 0}, {-50, 8, 46, 20, 40}, {50, 8, -46, -20, -40}, {0, 34, -80, 0, -20}};
        for (int i = 0; i < from.length; i++) {
            double[] f = from[i];
            sink.add("bones-splinter-" + i, List.of(), i == 0 ? 500 : 160, () -> {
                var l = EndLattice.get(server);
                if (at[0] == null) at[0] = DragonfallSource.bones(l, BoneShoalsSmoke.nearest(l));
                look(server, end, at[0], f[0], f[1], f[2], f[3], 3, f[4]);
            });
        }
        Knucklebone[] crabs = new Knucklebone[3];
        sink.add("bones-knucklebones", List.of(), 160, () -> crabs(server, end, at[0], crabs));
        sink.add("bones-knucklebone-leaves", List.of(), 26, () -> {
            for (Knucklebone k : crabs) if (k != null && !k.shut()) k.startMoving(Knucklebone.House.SKULL, null);
        });
        sink.add("bones-knucklebone-enters", List.of(), 30, () -> {});
        sink.add("bones-knucklebone-skull", List.of(), 60, () -> {});
        sink.add("bones-breath", List.of(), 90, () -> {
            look(server, end, at[0], -20, 14, 26, 14, 2, 0);
            // the clock is moved on so that the light is most of the way up
            shift(end, at[0], BoneShoalsConfig.travelTicks() - 130);
        });
        sink.add("bones-inhale", List.of(), 40, () -> {
            face(server, end, at[0], 20, 3, 9, 0, 0);
            shift(end, at[0], BoneShoalsConfig.travelTicks() - 50);
        });
        for (int i = 0; i < 4; i++) sink.add("bones-exhale-" + i, List.of(), 20, () -> {});
    }

    /** Two Knucklebones out and one shut in, on open ground beside the spine, seen from as far as they let a player come. */
    private static void crabs(MinecraftServer server, ServerLevel end, DragonBones b, Knucklebone[] out) {
        Dragonfall.Site s = b.site();
        var l = EndLattice.get(server);
        for (int i = 0; i < 400; i++) {
            double u = -40 + (i % 20) * 3, v = 10 + (i / 20) * 1.5;
            BlockPos[] spots = new BlockPos[4];
            boolean flat = true;
            for (int k = 0; k < 4 && flat; k++) {
                double du = k == 3 ? 0 : (k - 1) * 1.8, dv = k == 3 ? 4.5 : 0;
                spots[k] = KnuckleboneSpawner.floor(end, l, s, (int) Math.floor(s.wx(u + du, v + dv)), (int) Math.floor(s.wz(u + du, v + dv)));
                flat = spots[k] != null && Math.abs(spots[k].getY() - spots[0].getY()) <= 1;
            }
            if (!flat) continue;
            Vec3 eye = spots[3].getBottomCenter().add(0, 1.7, 0);
            for (int k = 0; k < 3; k++) {
                Knucklebone crab = ModBoneShoals.KNUCKLEBONE.get().create(end);
                Vec3 at = spots[k].getBottomCenter();
                float yaw = (float) Math.toDegrees(Math.atan2(at.x - eye.x, eye.z - at.z)) + (k - 1) * 30;
                crab.moveTo(at.x, at.y, at.z, yaw, 0);
                crab.setYBodyRot(yaw);
                crab.setYHeadRot(yaw);
                crab.setHouse(k == 2 ? Knucklebone.House.BLOCK : Knucklebone.House.KNUCKLE);
                crab.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                crab.setPersistenceRequired();
                end.addFreshEntity(crab);
                if (k == 1) crab.hide(100000);
                out[k] = crab;
            }
            go(server, end, eye, spots[1].getBottomCenter().add(0, 0.4, 0));
            return;
        }
        throw new IllegalStateException("no flat ground for the Knucklebones");
    }

    private static void shift(ServerLevel end, DragonBones bones, int phase) {
        if (!(end.getServer().getWorldData().overworldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)) return;
        long now = data.getGameTime(), by = Math.floorMod(phase - BoneBreath.phase(bones.site(), now), (long) BoneShoalsConfig.breathTicks());
        data.setGameTime(now + by);
    }

    /** Looks from one spot of the skeleton's frame to another: along the spine to the skull, up from the ground, across. */
    private static void look(MinecraftServer server, ServerLevel end, DragonBones b, double u, double up, double v, double tu, double tup, double tv) {
        Dragonfall.Site s = b.site();
        double top = Dragonfall.Settings.DEFAULT.top();
        go(server, end, new Vec3(s.wx(u, v), top + up, s.wz(u, v)), new Vec3(s.wx(tu, tv), top + tup, s.wz(tu, tv)));
    }

    /** Looks from before the jaws ({@code out} along the way it faces, {@code side} across) to a spot measured the same way. */
    private static void face(MinecraftServer server, ServerLevel end, DragonBones b, double out, double up, double side, double to, double toUp) {
        double[] m = b.mouth(), f = b.facing();
        go(server, end, new Vec3(m[0] + f[0] * out - f[1] * side, m[1] + up, m[2] + f[1] * out + f[0] * side), new Vec3(m[0] + f[0] * to, m[1] + toUp, m[2] + f[1] * to));
    }

    private static void go(MinecraftServer server, ServerLevel end, Vec3 from, Vec3 to) {
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        Vec3 d = to.subtract(from);
        p.teleportTo(end, from.x, from.y - 1.62, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }
}
