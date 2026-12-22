package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The cave biomes' air, on the client, from the live life value (docs/21): in a Lantern Hollow light motes lift off the
 * garden toward the vent; in a Crystal Hollow glints run over the amethyst; in a Deep Breach the draft out of the void
 * carries pale flecks up the shaft (it blows whether or not anything lives). The Weeping Grotto's drips are its biome's
 * own, and a Heart Hollow's are the beat ({@link HeartPulse}).
 */
public final class CaveAir {
    private CaveAir() {}

    private static final int RANGE = 14;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Level.END) return;
        BlockPos at = mc.player.blockPosition();
        String here = level.getBiome(at).unwrapKey().map(k -> k.location().toString()).orElse("");
        double rate = switch (here) {
            case UnderBiomes.LANTERN_HOLLOW -> UnderConfig.airMotes();
            case UnderBiomes.CRYSTAL_HOLLOW -> UnderConfig.airGlints();
            case UnderBiomes.DEEP_BREACH -> UnderConfig.airDraft();
            default -> 0;
        };
        if (rate <= 0) return;
        if (!here.equals(UnderBiomes.DEEP_BREACH)) rate *= DomainSync.clientLife(level.dimension(), at.getX(), at.getZ());
        RandomSource r = level.random;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int n = (int) rate + (r.nextDouble() < rate % 1 ? 1 : 0); n > 0; n--) {
            double x = at.getX() + (r.nextDouble() - 0.5) * 2 * RANGE, y = at.getY() + (r.nextDouble() - 0.4) * RANGE, z = at.getZ() + (r.nextDouble() - 0.5) * 2 * RANGE;
            m.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
            if (here.equals(UnderBiomes.CRYSTAL_HOLLOW)) glint(level, m, r);
            else if (level.getBlockState(m).isAir() && level.getBiome(m).is(net.minecraft.resources.ResourceLocation.parse(here))) {
                if (here.equals(UnderBiomes.LANTERN_HOLLOW)) level.addParticle(ModWeather.SWARM_MOTE.get(), x, y, z, 0, 0, 0);
                else level.addParticle(ParticleTypes.END_ROD, x, y, z, (r.nextDouble() - 0.5) * 0.02, 0.12 + 0.1 * r.nextDouble(), (r.nextDouble() - 0.5) * 0.02);
            }
        }
    }

    /** A sparkle on an open face of amethyst: looks along a short line from the spot for one, so most tries find a crystal. */
    private static void glint(ClientLevel level, BlockPos.MutableBlockPos m, RandomSource r) {
        if (!level.getBlockState(m).isAir()) return;
        Direction d = Direction.getRandom(r);
        for (int k = 0; k < 10; k++) {
            m.move(d);
            var b = level.getBlockState(m);
            if (b.isAir()) continue;
            if (b.is(Blocks.AMETHYST_BLOCK)) {
                double x = m.getX() + 0.5 + (d.getStepX() != 0 ? -0.56 * d.getStepX() : r.nextDouble() - 0.5), y = m.getY() + 0.5 + (d.getStepY() != 0 ? -0.56 * d.getStepY() : r.nextDouble() - 0.5);
                double z = m.getZ() + 0.5 + (d.getStepZ() != 0 ? -0.56 * d.getStepZ() : r.nextDouble() - 0.5);
                level.addParticle(ParticleTypes.WAX_OFF, x, y, z, 0, 0, 0);
            }
            return;
        }
    }
}
