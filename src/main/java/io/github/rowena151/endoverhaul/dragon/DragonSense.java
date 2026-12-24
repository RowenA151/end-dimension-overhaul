package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellRoute;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The egg and the compass (docs/05): both find the nearest living dragon. A cluster's dragon lives while its domain is
 * active; it is where it flies if it is loaded, and over its perch if not. Only in the End: elsewhere the compass spins
 * and the egg is still.
 */
public final class DragonSense {
    private DragonSense() {}

    private static final Map<UUID, Long> NEXT_PULSE = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) tickEgg(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> NEXT_PULSE.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> NEXT_PULSE.clear());
    }

    /** The nearest living dragon to End (x, z), within {@code senseCells} cells; null if none or not in the End. */
    public static BlockPos nearestLiving(ServerLevel level, double x, double y, double z) {
        Found f = nearest(level, x, z, false);
        return f == null ? null : f.at;
    }

    /** A living dragon: where it is (y 0), whose cluster's, and itself if it is loaded. */
    private record Found(BlockPos at, Cluster cluster, ClusterDragon dragon) {}

    /**
     * What a used Draconic Compass says of the nearest living dragon, which its needle and a plain compass can't: the way, about
     * how far, how old it is (an old one is slower, with a heavier breath) and, once near enough, whether it rests.
     */
    public static Component tell(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return Component.translatable("message.endoverhaul.draconic_compass.elsewhere");
        Found f = nearest(level, x, z, false);
        if (f == null) return Component.translatable("message.endoverhaul.draconic_compass.none");
        double dx = f.at.getX() + 0.5 - x, dz = f.at.getZ() + 0.5 - z;
        long far = Math.round(Math.sqrt(dx * dx + dz * dz) / 10.0) * 10;
        String mood = f.dragon == null ? "far" : f.dragon.isResting() ? "resting" : "awake";
        return Component.translatable("message.endoverhaul.draconic_compass." + mood,
                Component.translatable("message.endoverhaul.well_entry.dir." + WellRoute.COMPASS[WellRoute.compass(dx, dz)]),
                String.format(java.util.Locale.ROOT, "%,d", far), 1 + (long) io.github.rowena151.endoverhaul.weather.DomainWeather.ageDays(level, f.cluster));
    }

    /**
     * The perch of the nearest Eyrie whose dragon lives (the vanilla compass's End target), at y 0; null if none or not
     * in the End. Unlike {@link #nearestLiving} it never follows a flying dragon, so it stays put.
     */
    public static BlockPos nearestLivingEyrie(ServerLevel level, double x, double z) {
        Found f = nearest(level, x, z, true);
        return f == null ? null : f.at;
    }

    private static Found nearest(ServerLevel level, double x, double z, boolean perchOnly) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        DomainRegistry domains = DomainRegistry.get(level.getServer());
        Found best = null;
        double bestD = Double.MAX_VALUE;
        // A dragon flies within its Roost of its perch, which sits perchOffset from its cluster's centre.
        double slack = EndOverhaulConfig.perchOffset() + EndOverhaulConfig.roostRadius();
        for (Cluster c : l.clustersAround(x / e, z / e, EndOverhaulConfig.senseCells())) {
            double reach = c.distance(x / e, z / e) * e - slack; // nearest first: nothing further can beat the best
            if (reach > 0 && reach * reach > bestD) break;
            DomainRegistry.Entry entry = domains.peek(c.cell());
            if (entry != null && entry.state() != DomainState.ACTIVE) continue; // never touched = untouched, its dragon lives
            ClusterDragon d = ClusterFights.find(level, c.cell());
            BlockPos at;
            if (d != null && d.dragonDeathTime > 0) continue; // dying: its domain falls in a moment
            // The y is the dragon's or 0: the compass reads only x and z, and a target that does not move with the
            // holder is not rewritten (and the held compass not re-equipped) every second.
            if (!perchOnly && d != null && d.isAlive()) at = new BlockPos(d.getBlockX(), 0, d.getBlockZ());
            else {
                int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
                at = new BlockPos(perch[0], 0, perch[1]);
            }
            double dx = at.getX() + 0.5 - x, dz = at.getZ() + 0.5 - z, dist = dx * dx + dz * dz;
            if (dist < bestD) {
                bestD = dist;
                best = new Found(at, c, d);
            }
        }
        return best;
    }

    /** How far a target must move before a compass is rewritten. */
    private static final int COMPASS_SLACK = 8;

    /** Points a Draconic Compass at the nearest living dragon, or lets it spin. Returns whether the stack changed. */
    public static boolean point(ItemStack compass, ServerLevel level, double x, double y, double z) {
        BlockPos target = nearestLiving(level, x, y, z);
        LodestoneTracker had = compass.get(DataComponents.LODESTONE_TRACKER);
        if (target == null) {
            if (had == null) return false;
            compass.remove(DataComponents.LODESTONE_TRACKER);
            return true;
        }
        if (had != null && had.target().isPresent() && had.target().get().dimension() == Level.END
                && had.target().get().pos().distManhattan(target) <= COMPASS_SLACK) return false;
        compass.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(java.util.Optional.of(GlobalPos.of(Level.END, target)), false));
        return true;
    }

    public static void tickEgg(ServerPlayer p) {
        if (!p.getOffhandItem().is(Items.DRAGON_EGG) || !(p.level() instanceof ServerLevel level) || level.dimension() != Level.END) {
            NEXT_PULSE.remove(p.getUUID());
            return;
        }
        long now = level.getGameTime();
        Long next = NEXT_PULSE.get(p.getUUID());
        if (next != null && now < next) return;
        BlockPos target = nearestLiving(level, p.getX(), p.getY(), p.getZ());
        double dist = target == null ? -1 : Math.hypot(target.getX() + 0.5 - p.getX(), target.getZ() + 0.5 - p.getZ());
        int interval = EggPulse.interval(dist, EndOverhaulConfig.pulseNear(), EndOverhaulConfig.pulseFar(), EndOverhaulConfig.pulseFastest(),
                EndOverhaulConfig.pulseSlowest());
        if (interval < 0) {
            NEXT_PULSE.put(p.getUUID(), now + EndOverhaulConfig.pulseSlowest());
            return;
        }
        NEXT_PULSE.put(p.getUUID(), now + interval);
        pulse(level, p);
    }

    /** One pulse, felt by the one holding the egg. */
    private static void pulse(ServerLevel level, ServerPlayer p) {
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.6F, 1.4F);
        level.sendParticles(p, io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), false, p.getX(), p.getY() + 0.9, p.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
    }

    /** The game tick of this player's next pulse, or -1 (tests). */
    public static long nextPulse(ServerPlayer p) {
        return NEXT_PULSE.getOrDefault(p.getUUID(), -1L);
    }
}
