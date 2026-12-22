package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GrowthConfig;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The Void Kelp Forest's air (docs/11): motes of cyan light drifting up through it like plankton. The forest is always alive, so they never stop. */
public final class KelpAmbience {
    private KelpAmbience() {}

    private static final ResourceKey<Biome> FOREST = ResourceKey.create(Registries.BIOME, EndOverhaul.id("void_kelp_forest"));

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.END || mc.player == null || mc.isPaused()) return;
        var r = level.random;
        double n = GrowthConfig.kelpMotes();
        int range = GrowthConfig.kelpRange(), count = (int) n + (r.nextDouble() < n % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.5) * 2 * range, y = mc.player.getY() + (r.nextDouble() - 0.5) * range, z = mc.player.getZ() + (r.nextDouble() - 0.5) * 2 * range;
            BlockPos at = BlockPos.containing(x, y, z);
            if (!level.getBlockState(at).isAir() || !level.getBiome(at).is(FOREST)) continue;
            level.addParticle(ModGrowth.mote(ModGrowth.CYAN), x, y, z, 0, 0.012, 0);
        }
    }
}
