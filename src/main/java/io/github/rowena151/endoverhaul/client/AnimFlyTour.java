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
    private static volatile boolean chase;
    private static boolean registered;

    static void stops(MinecraftServer server, int x0, int z0, VisualPassTour.Sink sink) {
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> fly(e.getServer()));
        }
        int y = 190;
        grazer(server, x0, y, z0, sink);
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
        Entity found = null;
        for (Entity en : server.overworld().getAllEntities())
            if (en.getTags().contains("anim_circle")) found = en;
        if (found == null) { // run on its own (a narrower tour prefix): bring one
            found = io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get().create(server.overworld());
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
        en.setDeltaMovement(fwd.scale(speed / 20));
        en.moveTo(px, cy, pz, yaw, 0);
        var p = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
        if (p == null) return;
        Vec3 eye = chase ? new Vec3(px, cy + 1.0, pz).subtract(fwd.scale(5)) : radius <= 0 ? new Vec3(cx, cy, cz - 6) : new Vec3(cx, cy + 1.0, cz);
        double lx = px - eye.x, ly = cy + 0.6 - eye.y, lz = pz - eye.z;
        float vyaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), vpitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        p.teleportTo(server.overworld(), eye.x, eye.y, eye.z, vyaw, vpitch);
    }
}
