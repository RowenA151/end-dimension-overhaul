package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Ingestor's life layer: a heavy body breath, lips that pulse with it, arms swinging loose. */
public final class IngestorLife {
    private IngestorLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("ingestor")
                .breathe("body", 3.2F, 0.04F)
                .breathe("mouth", 3.2F, 0.08F, 0.0F, 0.08F, 0, 0)
                .chain("arm_left").turn(Z, 0.03F, 1).drag(7, 0).feel(2, 0.4F, 1, 20).done()
                .chain("arm_right").turn(Z, 0.03F, 1).drag(7, 0).feel(2, 0.4F, 1, 20).done()
                .twitch("bud_left", X, 8, 4.5F).twitch("bud_right", X, 8, 5)
                .runSpeed(3)
                .build();
    }
}
