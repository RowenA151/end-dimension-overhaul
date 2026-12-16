package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Dev-only stops for the fliers' animation pass (Grazer, Void Drifter, Wyrm, Wyrm-shadow, Void Mote, Puffwisp), high in
 * the Overworld sky: a row of each creature in its idles, and one flown round a tight circle by hand (each server tick)
 * with the camera chasing it, to see its flight cycle and which way it banks. Run with {@code scripts/tour.sh anim-fly}
 * (or a narrower prefix such as {@code anim-fly-grazer}).
 */
final class AnimFlyTour {
    private AnimFlyTour() {}

    private static final String OW = "execute in minecraft:overworld run ";
    /** The creature flown round a circle now (null: none), its circle and where the camera watches it from. */
    private static volatile Entity circler;
    private static volatile double cx, cy, cz, radius, speed;
    private static volatile int dir;
    private static volatile float flyYaw;
    /** A hop out of the tears every 40 ticks to this height (0: level flight), and the ticks into the current path. */
    private static volatile double hop;
    private static int flyTicks;
    private static volatile boolean chase;
    private static boolean registered;

    static void stops(MinecraftServer server, int x0, int z0, VisualPassTour.Sink sink) {
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> fly(e.getServer()));
        }
        int y = 190;
        grazer(server, x0, y, z0, sink);
        drifter(server, x0 + 40, y, z0, sink);
    }

    /** Void Drifters in a pool of void tears on a deck in the sky: each idle in turn, then one swum round, turning, hopping. */
    private static void drifter(MinecraftServer server, int x, int y, int z, VisualPassTour.Sink sink) {
        String sum = OW + "summon endoverhaul:void_drifter ";
        var type = io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get();
        int ty = y - 2; // the tears' top block
        List<String> pool = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "kill @e[type=endoverhaul:void_drifter]",
                OW + "fill " + (x - 14) + " " + (ty - 2) + " " + (z - 6) + " " + (x + 14) + " " + (ty + 1) + " " + (z + 30) + " minecraft:end_stone",
                OW + "fill " + (x - 13) + " " + (ty - 1) + " " + (z - 5) + " " + (x + 13) + " " + ty + " " + (z + 29) + " endoverhaul:void_tears",
                OW + "fill " + (x - 13) + " " + (ty + 1) + " " + (z - 5) + " " + (x + 13) + " " + (ty + 1) + " " + (z + 29) + " minecraft:air"));
        pool.add(sum + (x - 4.5) + " " + ty + " " + (z + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[150f,0f]}");
        pool.add(sum + (x + 0.5) + " " + ty + " " + (z + 1.5) + " {PersistenceRequired:1b,NoAI:1b,Large:1b,Rotation:[180f,0f]}");
        pool.add(sum + (x + 5.5) + " " + ty + " " + (z + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[215f,0f]}");
        String view = tp(x + 0.5, ty + 4.5, z - 8, 0, 25);
        pool.add(view);
        sink.add("anim-fly-drifter-go", List.of("gamemode spectator @s", view), 100, null);
        sink.add("anim-fly-drifter-idle-0", pool, 80, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0);
        String[] names = {"roll", "yawn", "filaments", "dip"};
        for (int i = 0; i < names.length; i++) {
            int k = i + 1;
            // each variation's gesture peaks 3-5 s in
            sink.add("anim-fly-drifter-" + names[i], List.of(), 80, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k);
        }
        sink.add("anim-fly-drifter-swim", List.of("kill @e[type=endoverhaul:void_drifter,tag=!anim_circle]"), 80,
                () -> { io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1; circle(server, type, x, ty - 0.3, z + 12, 7, 3, 1, false, 0); });
        sink.add("anim-fly-drifter-swim-2", List.of(), 11, null);
        sink.add("anim-fly-drifter-turn", List.of(), 60, () -> circle(server, type, x, ty - 0.3, z + 12, 0, 4, -1, false, 0));
        sink.add("anim-fly-drifter-turn-2", List.of(), 20, null);
        // Hops out of the tears (one every 2 s, 1.5 s in the air), shot every 4 ticks through one: rising, the top, falling.
        sink.add("anim-fly-drifter-hop-0", List.of(), 80, () -> circle(server, type, x, ty - 0.3, z + 12, 7, 5, 1, false, 4));
        for (int i = 1; i <= 8; i++) sink.add("anim-fly-drifter-hop-" + i, List.of(), 4, null);
        sink.add("anim-fly-drifter-done", List.of("kill @e[type=endoverhaul:void_drifter]"), 5, () -> circler = null);
    }

    private static void grazer(MinecraftServer server, int x, int y, int z, VisualPassTour.Sink sink) {
        String sum = OW + "summon endoverhaul:breath_grazer ";
        List<String> row = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "kill @e[type=endoverhaul:breath_grazer]"));
        for (int i = 0; i < 5; i++) row.add(sum + (x + i * 4.5) + " " + y + " " + z + " {PersistenceRequired:1b,NoAI:1b,Rotation:[" + (160 + i * 10) + "f,0f]}");
        row.add(sum + x + " " + (y + 12) + " " + (z + 20) + " {PersistenceRequired:1b,Tags:[\"anim_circle\"]}");
        row.add(tp(x + 9, y + 1.5, z - 11, 0, 5));
        sink.add("anim-fly-grazer-go", List.of("gamemode spectator @s", tp(x + 9, y + 1.5, z - 11, 0, 5)), 100, null);
        sink.add("anim-fly-grazer-idles", row, 80, null);
        sink.add("anim-fly-grazer-idles-2", List.of(), 70, null);
        sink.add("anim-fly-grazer-idles-3", List.of(), 90, null);
        sink.add("anim-fly-grazer-close", List.of(tp(x + 4.5, y + 1.2, z - 4.2, 0, 8)), 40, null);
        sink.add("anim-fly-grazer-exhale", List.of(), 26, () -> trigger(server, "exhale"));
        sink.add("anim-fly-grazer-peek", List.of(), 30, () -> trigger(server, "idle_peek"));
        // Flown round a 3-block circle at 5 blocks/s (95 degrees/s): turning right, then left, the camera behind it.
        sink.add("anim-fly-grazer-bank-right", List.of(), 90,
                () -> circle(server, x, y + 12, z + 20, 3, 5, 1, true));
        sink.add("anim-fly-grazer-bank-right-2", List.of(), 13, null);
        sink.add("anim-fly-grazer-bank-left", List.of(), 90, () -> circle(server, x, y + 12, z + 20, 3, 5, -1, true));
        sink.add("anim-fly-grazer-bank-left-2", List.of(), 13, null);
        // Cruising round a wide circle, watched from the circle's middle (side on).
        sink.add("anim-fly-grazer-cruise", List.of(), 60, () -> circle(server, x, y + 12, z + 20, 7, 3.5, 1, false));
        sink.add("anim-fly-grazer-cruise-2", List.of(), 9, null);
        // Turning on the spot (5 degrees a tick), watched from in front and a little below: its turn clip.
        sink.add("anim-fly-grazer-turn", List.of(), 50, () -> circle(server, x, y + 12, z + 20, 0, 5, 1, false));
        sink.add("anim-fly-grazer-turn-2", List.of(), 30, null);
        sink.add("anim-fly-grazer-done", List.of("kill @e[type=endoverhaul:breath_grazer]"), 5, () -> circler = null);
    }

    private static String tp(double x, double y, double z, float yaw, float pitch) {
        return OW + "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }

    /** Fires a one-shot clip on every Grazer of the idle row (server thread). */
    private static void trigger(MinecraftServer server, String anim) {
        ServerLevel ow = server.overworld();
        for (var g : ow.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(io.github.rowena151.endoverhaul.entity.BreathGrazer.class), g -> g.isNoAi()))
            g.triggerAnim("action", anim);
    }

    private static void circle(MinecraftServer server, double x, double y, double z, double r, double blocksPerSec, int turn, boolean behind) {
        circle(server, io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get(), x, y, z, r, blocksPerSec, turn, behind, 0);
    }

    /** Flies (or swims) a creature of {@code type} round a circle from now on, bringing one if none is tagged yet. */
    private static void circle(MinecraftServer server, net.minecraft.world.entity.EntityType<?> type, double x, double y, double z, double r,
            double blocksPerSec, int turn, boolean behind, double hopHeight) {
        Entity found = null;
        for (Entity en : server.overworld().getAllEntities())
            if (en.getTags().contains("anim_circle") && en.getType() == type) found = en;
        hop = hopHeight;
        flyTicks = 0;
        if (found == null) { // run on its own (a narrower tour prefix): bring one
            found = type.create(server.overworld());
            found.moveTo(x, y, z, 0, 0);
            found.addTag("anim_circle");
            ((net.minecraft.world.entity.Mob) found).setPersistenceRequired();
            server.overworld().addFreshEntity(found);
        }
        circler = found;
        cx = x;
        cy = y;
        cz = z;
        radius = r;
        speed = blocksPerSec;
        dir = turn;
        chase = behind;
        if (found != null) flyYaw = found.getYRot();
        EndOverhaul.LOGGER.info("TOUR anim circle {} r {} at {} b/s, turning {}", found, r, blocksPerSec, turn > 0 ? "right" : "left");
    }

    /** Each server tick: the circler a step further round its circle (yaw rising for a right turn), the camera after it. */
    private static void fly(MinecraftServer server) {
        Entity en = circler;
        if (en == null || en.isRemoved()) return;
        double omega = radius <= 0 ? speed : speed / radius * 180 / Math.PI / 20; // degrees per tick (radius 0: turning on the spot at `speed` degrees a tick)
        float yaw = flyYaw += (float) (dir * omega);
        double rad = Math.toRadians(yaw);
        // The circle's centre lies to its right in a right turn (left in a left turn): pos = centre + r * dir * (cos, sin).
        double px = cx + radius * dir * Math.cos(rad), pz = cz + radius * dir * Math.sin(rad);
        Vec3 fwd = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        en.setYRot(yaw);
        en.setYHeadRot(yaw);
        if (en instanceof net.minecraft.world.entity.LivingEntity l) l.yBodyRot = yaw;
        double u = (flyTicks++ % 40) / 30.0, py = cy + (hop > 0 && u < 1 ? hop * Math.sin(Math.PI * u) : 0);
        en.setDeltaMovement(fwd.scale(speed / 20));
        en.moveTo(px, py, pz, yaw, 0);
        var p = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
        if (p == null) return;
        Vec3 eye = chase ? new Vec3(px, cy + 1.0, pz).subtract(fwd.scale(5)) : radius <= 0 ? new Vec3(cx, cy, cz - 6) : new Vec3(cx, cy + 1.0, cz);
        double lx = px - eye.x, ly = py + 0.6 - eye.y, lz = pz - eye.z;
        float vyaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), vpitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        p.teleportTo(server.overworld(), eye.x, eye.y, eye.z, vyaw, vpitch);
    }
}
