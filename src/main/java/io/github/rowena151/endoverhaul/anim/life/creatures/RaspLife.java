package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Rasp's life layer: breath, a tail that follows its turns and a throat flag that twitches. Its head keeps to its clips: it turns by the face it lies on. */
public final class RaspLife {
    private RaspLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("rasp")
                .breathe("body", 1.6F, 0.02F)
                .chain("tail_1", "tail_2", "tail_3", "tail_4").sway(Y, 2.5F, 3.4F, 0.6F).feel(1.8F, 0.35F, 1.1F, 25).done()
                .twitch("jaw", X, 6, 5)
                .twitch("tail_4", Y, 14, 4)
                .runSpeed(4.4F)
                .build();
    }
}
