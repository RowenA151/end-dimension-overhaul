package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.fx.Motes;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The caves' air, on the client, from the blocks that make it ({@link BlockAir}, docs/21): light motes lift off a Moth
 * Roost with moths in it, glints run over amethyst (both as the live life there allows), and the draft out of Breathing
 * Slate carries pale flecks up its shaft whether or not anything lives. The Weeping Grotto's drips are its biome's own,
 * and a Heart Hollow's are the beat ({@link HeartPulse}).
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
        double px = mc.player.getX(), py = mc.player.getEyeY(), pz = mc.player.getZ(), life = DomainSync.clientLife(level.dimension(), px, pz);
        RandomSource r = level.random;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int n = count(UnderConfig.airMotes() * life * BlockAir.Kind.ROOST.here(), r); n > 0; n--) {
            if (!BlockAir.Kind.ROOST.pick(level, r, px, py, pz, 2 * RANGE, m)) continue;
            double x = m.getX() + 0.5 + (r.nextDouble() - 0.5) * 12, y = m.getY() + (r.nextDouble() - 0.7) * 10, z = m.getZ() + 0.5 + (r.nextDouble() - 0.5) * 12;
            if (level.getBlockState(m.set(x, y, z)).isAir()) level.addParticle(ModWeather.SWARM_MOTE.get(), x, y, z, 0, 0, 0);
        }
        for (int n = count(UnderConfig.airGlints() * life * BlockAir.Kind.AMETHYST.here(), r); n > 0; n--)
            if (BlockAir.Kind.AMETHYST.pick(level, r, px, py, pz, RANGE, m)) glint(level, m, r);
        for (int n = count(UnderConfig.airDraft() * BlockAir.Kind.SLATE.here(), r); n > 0; n--) {
            if (!BlockAir.Kind.SLATE.pick(level, r, px, py, pz, 2 * RANGE, m)) continue;
            // up the draft itself: as high as it reaches, and none through a block set on the vent
            int up = 0, foot = m.getY(), reach = BreathingSlateBlock.reach(level.getBlockState(m));
            while (up < reach && level.getBlockState(m.move(Direction.UP)).isAir()) up++;
            double x = m.getX() + r.nextDouble(), y = foot + 1 + r.nextDouble() * up, z = m.getZ() + r.nextDouble();
            if (up > 0 && Motes.room(level, x, y, z)) level.addParticle(ParticleTypes.END_ROD, x, y, z,
                    (r.nextDouble() - 0.5) * 0.02, 0.12 + 0.1 * r.nextDouble(), (r.nextDouble() - 0.5) * 0.02);
        }
    }

    private static int count(double rate, RandomSource r) {
        return (int) rate + (r.nextDouble() < rate % 1 ? 1 : 0);
    }

    /** A sparkle on an open face of the crystal at {@code m}, if the face tried is open. */
    private static void glint(ClientLevel level, BlockPos m, RandomSource r) {
        Direction d = Direction.getRandom(r);
        if (!level.getBlockState(m.relative(d)).isAir()) return;
        level.addParticle(ParticleTypes.WAX_OFF, m.getX() + 0.5 + (d.getStepX() != 0 ? 0.56 * d.getStepX() : r.nextDouble() - 0.5),
                m.getY() + 0.5 + (d.getStepY() != 0 ? 0.56 * d.getStepY() : r.nextDouble() - 0.5),
                m.getZ() + 0.5 + (d.getStepZ() != 0 ? 0.56 * d.getStepZ() : r.nextDouble() - 0.5), 0, 0, 0);
    }
}
