package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Shardmole's life layer: a slow breath, its head turning toward you, its snout and whiskers twitching, a two-bone
 * tail that trails its waddle and its turns, and the tallest crystal ringing faintly after a jolt.
 */
public final class ShardmoleLife {
    private ShardmoleLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("shardmole")
                .look("head", 0.6F, 0.3F).lookLimits(30, 15, 4)
                .breathe("body", 3.0F, 0.03F)
                .twitch("snout", X, -6, 2.5F)
                .twitch("whisker_l", Y, -10, 3.2F).twitch("whisker_r", Y, 10, 3.7F)
                .chain("tail", "tail_tip").turn(Y, 0.03F, 1).drag(4, 2).feel(2.5F, 0.3F, 1.3F, 16).done()
                .chain("crystal_0").drag(1, -1).feel(6.0F, 0.15F, 1, 4).done()
                .runSpeed(1.4F)
                .build();
    }
}
