package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Scutter's life layer: its head turning a little toward you, a faint breath, antennae that trail its scuttle. */
public final class ScutterLife {
    private ScutterLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("scutter")
                .look("head", 0.5F, 0.3F).lookLimits(25, 15, 5)
                .breathe("plate_2", 2.6F, 0.03F)
                .chain("antenna_l").drag(4, 3).feel(3.0F, 0.3F, 1, 12).done()
                .chain("antenna_r").drag(4, 3).feel(3.3F, 0.3F, 1, 12).done()
                .twitch("antenna_l", Y, 8, 3).twitch("antenna_r", Y, -8, 3.5F)
                .runSpeed(2.0F)
                .build();
    }
}
