package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.nio.file.Path;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Starts the scenes; see {@link PartyTestSupport}. */
public final class PartyTest {
    private PartyTest() {}

    public static void registerIfEnabled() {
        String views = System.getProperty("endoverhaul.party.views", "");
        if (views.isEmpty()) return;
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            PartyTestSupport.server = e.getServer();
            PartyTestSupport.end = e.getServer().getLevel(Level.END);
            PartyTestSupport.views = Path.of(views);
            Thread t = new Thread(PartyTest::play, "party");
            t.setDaemon(true);
            t.start();
        });
    }

    private static void play() {
        for (String scene : System.getProperty("endoverhaul.party.scenes", "join").split(",")) {
            EndOverhaul.LOGGER.info("PARTY SCENE {}", scene);
            try {
                PartyScenes.play(scene);
            } catch (Throwable t) {
                PartyTestSupport.check(scene + " ran to its end", false, t);
                EndOverhaul.LOGGER.error("PARTY scene {} broke", scene, t);
            }
        }
        EndOverhaul.LOGGER.info("PARTY DONE: {} passed, {} failed", PartyTestSupport.passed, PartyTestSupport.failed);
        PartyTestSupport.server.halt(false);
    }
}
