package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Shardmole's life layer: a slow breath, its head turning toward you, its snout twitching, its tail trailing its waddle. */
public final class ShardmoleLife {
    private ShardmoleLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("shardmole")
                .look("head", 0.6F, 0.3F).lookLimits(30, 15, 4)
                .breathe("body", 3.0F, 0.03F)
                .twitch("snout", X, -6, 2.5F)
                .chain("tail").drag(4, 2).feel(2.5F, 0.3F, 1, 14).done()
                .runSpeed(1.6F)
                .build();
    }
}
