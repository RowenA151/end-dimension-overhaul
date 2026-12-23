package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.GrowthConfig;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The light in a Void Kelp Forest's air (docs/11): cyan motes that the Void Tendrils and Tendril Mats let go, drifting up like plankton. Cut the kelp and they stop. */
public final class KelpAmbience {
    private KelpAmbience() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.END || mc.player == null || mc.isPaused()) return;
        var r = level.random;
        double n = GrowthConfig.kelpMotes() * BlockAir.Kind.KELP.here();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0, count = (int) n + (r.nextDouble() < n % 1 ? 1 : 0); i < count; i++) {
            if (!BlockAir.Kind.KELP.pick(level, r, mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(), GrowthConfig.kelpRange(), m)) continue;
            double x = m.getX() + 0.5 + (r.nextDouble() - 0.5) * 8, y = m.getY() + 0.5 + (r.nextDouble() - 0.5) * 5, z = m.getZ() + 0.5 + (r.nextDouble() - 0.5) * 8;
            if (level.getBlockState(m.set(x, y, z)).isAir()) level.addParticle(ModGrowth.mote(ModGrowth.CYAN), x, y, z, 0, 0.012, 0);
        }
    }
}
