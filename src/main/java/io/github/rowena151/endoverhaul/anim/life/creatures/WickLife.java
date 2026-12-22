package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Wick's life layer: a quick, open gaze, light breath, and a lamp, a chain and rags that swing after it. */
public final class WickLife {
    private WickLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("wick")
                .look("neck", 0.3F, 0.3F).look("head", 0.7F, 0.6F).lookLimits(60, 35, 4)
                .breathe("chest", 3.0F, 0.02F)
                .chain("lamp_1", "lamp_2").drag(14, 5).sway(X, 2, 2.2F, 0.25F).feel(1.4F, 0.15F, 0.8F, 45).done()
                .chain("chain_1", "chain_2").drag(10, 10).sway(Z, 1, 2.9F, 0.25F).feel(1.6F, 0.3F, 0.6F, 35).done()
                .chain("rag_front").drag(14, 0).sway(X, 2, 2.7F, 0).feel(2.2F, 0.3F, 1, 30).done()
                .chain("rag_back").drag(14, 0).sway(X, 2, 3.0F, 0).feel(2.2F, 0.3F, 1, 30).done()
                .twitch("hand_left", X, 9, 6)
                .runSpeed(2.6F)
                .build();
    }
}
