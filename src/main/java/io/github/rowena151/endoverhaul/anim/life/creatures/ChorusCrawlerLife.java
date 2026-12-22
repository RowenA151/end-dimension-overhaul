package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Chorus Crawler's life layer: a pulse in its middle, antennae that trail and flick, the head turning to what it
 * notices, and its tail trailing out behind a turn and swinging back, segment after segment. Kept small: the legs are
 * planted by the clips, and anything that moves a segment moves its hips.
 */
public final class ChorusCrawlerLife {
    private ChorusCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chorus_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(40, 25, 6)
                .blink(6F, 0.15F, "eye_left", "eye_right")
                .breathe("husk_tail_1", 2.2F, 0.03F)
                .chain("antenna_left").turn(Y, 0.04F, 1).drag(-5, 0).sway(X, 4, 1.7F, 0).feel(3, 0.35F, 1, 20).done()
                .chain("antenna_right").turn(Y, 0.04F, 1).drag(-5, 0).sway(X, 4, 1.9F, 0).feel(3, 0.35F, 1, 20).done()
                .chain("tail_2", "tail_3", "tail_4").turn(Y, 0.02F, 1).feel(2.6F, 0.4F, 1, 7).done()
                .lean("body", 0.005F, 0.3F, 0, 3)
                .twitch("antenna_left", X, 10, 3.5F).twitch("antenna_right", X, 10, 4.1F)
                .twitch("mandible_left", Y, -6, 5).twitch("mandible_right", Y, 6, 5.5F)
                .runSpeed(2.75F)
                .build();
    }
}
