package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Chime Crawler's life layer: the head tracking its prey, a heavy abdomen that breathes slowly and swings out late
 * and wide on a turn, and crystals that give a small shiver now and then.
 */
public final class ChimeCrawlerLife {
    private ChimeCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chime_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(35, 25, 6)
                .breathe("abdomen", 2.6F, 0.025F)
                .chain("abdomen").turn(Y, 0.035F, 1).feel(1.6F, 0.3F, 1, 14).done()
                .lean("body", 0.005F, 0.3F, 0, 3)
                .twitch("fang_left", Y, 8, 3).twitch("fang_right", Y, -8, 3.3F).twitch("crystals", Z, 3, 6)
                .runSpeed(4)
                .build();
    }
}
