package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Chorus Crawler's life layer: a slow abdomen pulse, antennae that trail and flick, the head turning to what it notices. */
public final class ChorusCrawlerLife {
    private ChorusCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chorus_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(40, 25, 6)
                .breathe("abdomen", 2.2F, 0.05F)
                .chain("antenna_left").turn(Y, 0.04F, 1).drag(-5, 0).sway(X, 4, 1.7F, 0).feel(3, 0.35F, 1, 20).done()
                .chain("antenna_right").turn(Y, 0.04F, 1).drag(-5, 0).sway(X, 4, 1.9F, 0).feel(3, 0.35F, 1, 20).done()
                .twitch("antenna_left", X, 10, 3.5F).twitch("antenna_right", X, 10, 4.1F)
                .twitch("mandible_left", Y, 6, 5).twitch("mandible_right", Y, -6, 5.5F)
                .runSpeed(4)
                .build();
    }
}
