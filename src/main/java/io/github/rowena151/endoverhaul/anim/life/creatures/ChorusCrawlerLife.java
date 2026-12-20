package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Chorus Crawler's life layer: a slow abdomen pulse, antennae that trail and flick, the head turning to what it
 * notices, the abdomen swinging out behind a turn and the body leaning a little into its scurry. Kept small: the legs
 * are planted by the clips, and anything that moves the body moves their hips.
 */
public final class ChorusCrawlerLife {
    private ChorusCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chorus_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(40, 25, 6)
                .breathe("abdomen", 2.2F, 0.05F)
                .chain("antenna_left").turn(Y, 0.04F, 1).drag(-5, 0).sway(X, 4, 1.7F, 0).feel(3, 0.35F, 1, 20).done()
                .chain("antenna_right").turn(Y, 0.04F, 1).drag(-5, 0).sway(X, 4, 1.9F, 0).feel(3, 0.35F, 1, 20).done()
                .chain("abdomen").turn(Y, 0.035F, 1).sway(Y, 1.5F, 3.1F, 0).feel(2.6F, 0.4F, 1, 10).done()
                .lean("body", 0.008F, 0.5F, 0, 5)
                .twitch("antenna_left", X, 10, 3.5F).twitch("antenna_right", X, 10, 4.1F)
                .twitch("mandible_left", Y, 6, 5).twitch("mandible_right", Y, -6, 5.5F)
                .runSpeed(2.75F)
                .build();
    }
}
