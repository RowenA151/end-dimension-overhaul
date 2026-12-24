package io.github.rowena151.endspeed;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Dev tool, never shipped (scripts/speed.sh): the same measurements in any game, with or without the End Dimension Overhaul, so the two can be compared.
 * It uses nothing of the mod's. On a client it makes a new world from the title screen; on a dedicated server a player with nobody behind it takes the walk.
 */
@Mod("endspeed")
public final class EndSpeed {
    public EndSpeed(IEventBus bus) {
        if (FMLEnvironment.dist.isClient()) {
            SpeedClient.register();
            return;
        }
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            SpeedRun run = new SpeedRun(e.getServer(), new SpeedRun.Eyes() {});
            run.note("start", "seconds", SpeedRun.uptime());
            run.start();
        });
    }
}
