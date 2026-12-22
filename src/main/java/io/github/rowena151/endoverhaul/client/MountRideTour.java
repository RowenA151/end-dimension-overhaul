package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev-only: a real client rides a Vaulter and an Elder Wyrm with the real keys and an empty hand, over a platform high
 * above the End, and logs what they do ("TOUR mounts ..."): heights, speeds, the view and the line on the action bar.
 * Run with {@code scripts/tour.sh mounts}. The Void Drifter has its own ({@link DrifterRideTour}).
 */
final class MountRideTour {
    private MountRideTour() {}

    private static final BlockPos PAD = new BlockPos(3000, 200, 3000);
    private static MinecraftServer server;
    private static ServerLevel end;
    private static TamableAnimal mount;
    private static volatile boolean forward, jump, riding;
    private static volatile float yaw, pitch;
    private static volatile int jumpFor;
    private static int ticks;
    private static double startY, peak;

    static void stops(MinecraftServer srv, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> log());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> keys());
        sink.add("mounts-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode survival @s", "effect give @s minecraft:night_vision infinite 0 true",
                "effect give @s minecraft:resistance infinite 4 true"), 100, MountRideTour::pad);
        sink.add("mounts-vaulter-first", List.of(), 90, () -> board(ModVaulters.VAULTER.get().create(end), CameraType.FIRST_PERSON));
        sink.add("mounts-vaulter-run", List.of(), 40, () -> forward = true);
        sink.add("mounts-vaulter-charge", List.of(), 26, () -> { forward = false; jumpFor = 34; });
        sink.add("mounts-vaulter-rise", List.of(), 12, null);
        sink.add("mounts-vaulter-rise-behind", List.of(), 8, () -> camera(CameraType.THIRD_PERSON_BACK));
        // Past the top, look a quarter turn away: the glide should come round.
        sink.add("mounts-vaulter-glide", List.of(), 25, () -> { yaw = 90.0F; camera(CameraType.THIRD_PERSON_BACK); });
        sink.add("mounts-vaulter-land", List.of(), 90, null);
        sink.add("mounts-wyrm-first", List.of(), 90, () -> { yaw = 0.0F; board(ModElderWyrms.ELDER_WYRM.get().create(end), CameraType.FIRST_PERSON); });
        sink.add("mounts-wyrm-fly", List.of(), 60, () -> forward = true);
        sink.add("mounts-wyrm-learnt", List.of(), 40, () -> camera(CameraType.THIRD_PERSON_BACK));
        sink.add("mounts-wyrm-climb", List.of(), 40, () -> { forward = false; jump = true; });
        sink.add("mounts-wyrm-hover", List.of(), 50, () -> jump = false);
        sink.add("mounts-wyrm-down", List.of(), 40, () -> { forward = true; pitch = 45.0F; });
        sink.add("mounts-done", List.of("gamemode creative @s"), 10, () -> { riding = forward = false; pitch = 0.0F; heart(false); mount.discard(); });
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(type));
    }

    private static void heart(boolean on) {
        String dim = end.dimension().location().toString();
        if (on) HeartRegistry.get(server).add(dim, PAD);
        else HeartRegistry.get(server).remove(dim, PAD);
    }

    /** A wide floor with the air over it cleared, in a Heart's zone. */
    private static void pad() {
        for (int x = -40; x <= 40; x++)
            for (int z = -10; z <= 60; z++) {
                end.getChunk((PAD.getX() + x) >> 4, (PAD.getZ() + z) >> 4);
                for (int y = 0; y <= 30; y++) end.setBlock(PAD.offset(x, y, z), (y == 0 ? Blocks.END_STONE : Blocks.AIR).defaultBlockState(), 2);
            }
        heart(true);
        server.getPlayerList().getPlayers().get(0).teleportTo(end, PAD.getX() + 0.5, PAD.getY() + 1.0, PAD.getZ() - 4.5, 0.0F, 0.0F);
    }

    private static void board(TamableAnimal next, CameraType type) {
        riding = false;
        if (mount != null) {
            mount.ejectPassengers();
            mount.discard();
        }
        mount = next;
        mount.moveTo(PAD.getX() + 0.5, PAD.getY() + 1.0, PAD.getZ() + 0.5, 0.0F, 0.0F);
        var p = server.getPlayerList().getPlayers().get(0);
        mount.tame(p);
        mount.setPersistenceRequired();
        end.addFreshEntity(mount);
        aboard();
        ticks = 0;
        riding = true;
        camera(type);
    }

    private static void aboard() {
        var p = server.getPlayerList().getPlayers().get(0);
        p.teleportTo(end, mount.getX(), mount.getY() + 1.0, mount.getZ(), 0.0F, 0.0F);
        p.startRiding(mount, true);
    }

    private static void keys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !riding) return;
        if (mc.player.getVehicle() == null) {
            if (mc.player.tickCount % 20 == 0) server.execute(MountRideTour::aboard);
            return;
        }
        mc.options.keyUp.setDown(forward);
        mc.options.keyJump.setDown(jump || jumpFor > 0);
        if (jumpFor > 0) jumpFor--;
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
    }

    private static void log() {
        Minecraft mc = Minecraft.getInstance();
        if (!riding || mc.player == null || !(mc.player.getVehicle() instanceof TamableAnimal m)) return;
        if (ticks == 0) startY = peak = m.getY();
        peak = Math.max(peak, m.getY());
        if (ticks++ % 5 == 0)
            EndOverhaul.LOGGER.info("TOUR mounts {} tick {}: up {} (peak {}), {} blocks/s along, {} up, going {}, bar {}, steers {}, {}", m.getType().toShortString(), ticks,
                    f(m.getY() - startY), f(peak - startY), f(Math.hypot(m.getX() - m.xo, m.getZ() - m.zo) * 20), f((m.getY() - m.yo) * 20),
                    f(Math.toDegrees(Math.atan2(-(m.getX() - m.xo), m.getZ() - m.zo))), f(mc.player.getJumpRidingScale()), mc.player.getControlledVehicle() == m,
                    m instanceof Vaulter v ? "phase " + v.phase() : m instanceof ElderWyrm w ? "flying " + w.flying() : "");
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
