package io.github.rowena151.endoverhaul.rasp;

import io.github.rowena151.endoverhaul.config.RaspConfig;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Where Rasps come from, and how one on a back goes where its friend goes and is fed there. */
public final class RaspEvents {
    private RaspEvents() {}

    public static void register() {
        SkySpawner.register(SkySpawner.kind("rasp", ModMoult.RASP).in(SkyLayout.Biome.MOULT, RaspConfig::cap).every(RaspConfig::interval, RaspConfig::chance)
                .distance(RaspConfig::spawnMin, RaspConfig::spawnMax, false).count(RaspConfig::groupMin, RaspConfig::groupMax).air(() -> 0.6, () -> 0.6)
                .counting(m -> m instanceof Rasp r && r.friend() == null).placedBy((level, near, at, n) -> place(level, at, n)));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Rasp.stow(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> Rasp.unstow(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (EntityTravelToDimensionEvent e) -> {
            // a portal back into the same dimension is only a teleport: it follows by itself
            if (e.getEntity() instanceof Player p && !p.level().isClientSide && e.getDimension() != p.level().dimension()) Rasp.stow(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> Rasp.unstow(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> Rasp.handOver(e.getOriginal(), e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> Rasp.unstow(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(RaspEvents::feed);
    }

    /** Up to {@code n} on the nearest faces of rock or skin round {@code at}. Public for tests. */
    public static List<Mob> place(ServerLevel level, Vec3 at, int n) {
        List<Mob> out = new ArrayList<>();
        for (int i = 0; i < n * 10 && out.size() < n; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            Vec3 way = new Vec3(Math.cos(a) * 40, level.random.nextDouble() * 24 - 16, Math.sin(a) * 40);
            Rasp probe = ModMoult.RASP.get().create(level);
            if (probe == null) return out;
            probe.setPos(at.x, at.y, at.z);
            if (!probe.cling(at, way) || !level.isPositionEntityTicking(probe.blockPosition())) continue;
            var pos = level.getCurrentDifficultyAt(probe.blockPosition());
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(probe, level, pos, net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            if (!probe.isSpawnCancelled() && level.addFreshEntity(probe)) out.add(probe);
        }
        return out;
    }

    /** Its food, used on nothing, goes to the Rasp on your back. */
    private static void feed(PlayerInteractEvent.RightClickItem e) {
        Player p = e.getEntity();
        if (!e.getItemStack().is(Rasp.FOOD) || !(Rasp.carriedBy(p) instanceof Rasp r) || !r.hungry()) return;
        if (!p.level().isClientSide) r.feed(p, e.getItemStack());
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide));
    }
}
