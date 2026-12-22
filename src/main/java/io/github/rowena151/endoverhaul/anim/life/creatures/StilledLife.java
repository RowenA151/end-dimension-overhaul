package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Stilled's life layer: a slow, small gaze, deep breath, a chain and rags that swing after it. */
public final class StilledLife {
    private StilledLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("stilled")
                .look("neck", 0.3F, 0.3F).look("head", 0.6F, 0.5F).lookLimits(45, 25, 2)
                .breathe("chest", 4.2F, 0.025F)
                .chain("chain_1", "chain_2").drag(16, 4).sway(X, 2, 2.6F, 0.25F).feel(1.6F, 0.2F, 0.7F, 40).done()
                .chain("rag_front").drag(14, 0).sway(X, 2, 3.1F, 0).feel(2.2F, 0.3F, 1, 30).done()
                .chain("rag_back").drag(14, 0).sway(X, 2, 3.4F, 0).feel(2.2F, 0.3F, 1, 30).done()
                .twitch("hand_left", X, 7, 9).twitch("hand_right", X, 7, 11)
                .runSpeed(2.4F)
                .build();
    }
}
