package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.domain.BreathStormMist;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The low violet mist a slain dragon's breath storm leaves on the ground round its perch ({@link BreathStormMist}): puffs a few
 * blocks deep that you see over and through, so the sky it breaks open stays clear. It never closes the view as a fog would.
 */
final class StormMist {
    private StormMist() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> BreathStormMist.clientStorms = java.util.List.of());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        // the player's own config can turn it off for them
        if (level == null || mc.isPaused() || level.dimension() != Level.END || BreathStormMist.clientStorms.isEmpty() || !EndOverhaulConfig.breathStormMist()) return;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (BreathStormMist.ClientStorm s : BreathStormMist.clientStorms) puffs(mc, level, eye, s);
    }

    private static void puffs(Minecraft mc, ClientLevel level, Vec3 eye, BreathStormMist.ClientStorm s) {
        float now = s.strength(level.getGameTime());
        double seen = LookConfig.MIST_SEEN.get(), reach = s.radius() + s.band();
        if (now <= 0.01F || Math.hypot(eye.x - s.x(), eye.z - s.z()) > reach + seen) return;
        RandomSource r = level.random;
        int most = switch (mc.options.particles().get()) { // it is laid by hand, so it asks the game's Particles setting itself
            case ALL -> LookConfig.MIST_PUFFS.i();
            case DECREASED -> (LookConfig.MIST_PUFFS.i() + 1) / 2;
            case MINIMAL -> (LookConfig.MIST_PUFFS.i() + 3) / 4;
        };
        for (int i = 0; i < most; i++) {
            // Drawn over the whole mist: standing at its edge you see as much of it as there is there.
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * reach, x = s.x() + 0.5 + Math.cos(a) * d, z = s.z() + 0.5 + Math.sin(a) * d;
            float here = now * s.edge(d);
            if (r.nextFloat() >= here || Math.hypot(x - eye.x, z - eye.z) > seen || !level.hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) continue;
            int ground = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(ground - s.y()) > LookConfig.MIST_STEP.get()) continue; // neither on a tower's top nor down in the void
            // Slowly outward, as if it had fallen on the perch and ran off it.
            double out = LookConfig.MIST_DRIFT.get();
            mc.particleEngine.add(Haze.mist(level, x, ground + 0.4 + r.nextDouble() * r.nextDouble() * s.depth(), z, Math.cos(a) * out, Math.sin(a) * out, 0.4 + 0.6 * here));
        }
    }
}
