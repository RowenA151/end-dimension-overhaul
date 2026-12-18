package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Dragon Egg re-seeds a slain domain (docs/04): a vanilla Dragon Egg on top of a placed Dragon Heart inside a slain
 * (or abandoned) domain brings that domain's life back, from what is left of its fade up to a living domain's full
 * strength over {@code life.seedDays}, with no dragon and no fight. The progress lives in the domain registry (saved,
 * and sent to clients with the life sources as any strength is), so taking the egg or the Heart away stops it and
 * keeps what was won. A living (or resummoned) domain is not seeded: the resummon is the other road, and they do not
 * stack. Only the server counts it; the egg and Heart must be loaded.
 */
public final class DomainSeeding {
    private DomainSeeding() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            ServerLevel end = e.getServer().getLevel(Level.END);
            if (end == null) return;
            int interval = EndOverhaulConfig.lifeSeedInterval();
            if (end.getGameTime() % interval == 0) tick(end, interval);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e) -> {
            if (e.getItemStack().is(net.minecraft.world.item.Items.DRAGON_EGG))
                e.getToolTip().add(Math.min(1, e.getToolTip().size()), net.minecraft.network.chat.Component
                        .translatable("tooltip.endoverhaul.dragon_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
        });
    }

    /** Whether a Heart at {@code heart} carries an egg and stands in a domain that is not alive, so the egg seeds it. */
    public static Domain seeding(ServerLevel end, BlockPos heart) {
        if (end.dimension() != Level.END || !end.isLoaded(heart) || !end.isLoaded(heart.above())) return null;
        if (!end.getBlockState(heart).is(ModDomain.DRAGON_HEART.get()) || !end.getBlockState(heart.above()).is(Blocks.DRAGON_EGG)) return null;
        Domain d = Domains.at(end, heart.getX() + 0.5, heart.getZ() + 0.5);
        if (d == null) return null;
        DomainRegistry.Entry entry = DomainRegistry.get(end.getServer()).peek(d);
        return entry == null || entry.state() == DomainState.ACTIVE ? null : d;
    }

    /**
     * Advances every egg on a Heart in the End by {@code ticks} ticks (one domain once, however many eggs it holds).
     * Returns how many domains were seeded. Game tests call it to drive time.
     */
    public static int tick(ServerLevel end, long ticks) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        long now = end.getGameTime(), full = EndOverhaulConfig.lifeSeedTicks();
        Set<Long> done = new HashSet<>();
        for (BlockPos heart : HeartRegistry.get(end.getServer()).in(end.dimension().location().toString())) {
            Domain d = seeding(end, heart);
            if (d == null) continue;
            BlockPos egg = heart.above();
            end.sendParticles(ParticleTypes.PORTAL, egg.getX() + 0.5, egg.getY() + 0.5, egg.getZ() + 0.5, 6, 0.3, 0.4, 0.3, 0.4);
            end.sendParticles(ParticleTypes.DRAGON_BREATH, egg.getX() + 0.5, egg.getY() + 1.0, egg.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
            if (!done.add(d.key())) continue;
            DomainRegistry.Entry entry = reg.peek(d);
            double seed = DomainLife.seedAdvance(entry.seed(), Domains.strength(entry, now), ticks, full);
            reg.setSeed(d.key(), seed, now);
        }
        return done.size();
    }

    /** The life (0..1) seeded into the domain covering End (x, z) so far; 0 if none or the domain lives. */
    public static double progress(ServerLevel end, double x, double z) {
        Domain d = Domains.at(end, x, z);
        if (d == null) return 0;
        DomainRegistry.Entry entry = DomainRegistry.get(end.getServer()).peek(d);
        return entry == null || entry.state() == DomainState.ACTIVE ? 0 : entry.seed();
    }
}
