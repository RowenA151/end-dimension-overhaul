package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;

/** The Overfull End Brewer's life layer: too full to turn its head far, it watches you sidelong and never stops heaving. */
public final class OverfullLife {
    private OverfullLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("overfull")
                .look("head", 1F, 0.8F).lookLimits(35, 25, 5F)
                .blink(4F, 0.15F, "eye_left", "eye_right")
                .breathe("body", 1.6F, 0.02F)
                // the brew slops behind the bulb when it starts, stops or turns
                .chain("liquid").drag(4, 0).feel(2.6F, 0.3F, 1, 10).done()
                .chain("tie_l").drag(8, 0).feel(2.4F, 0.35F, 1, 25).done()
                .chain("tie_r").drag(8, 0).feel(2.4F, 0.35F, 1, 25).done()
                .runSpeed(4)
                .build();
    }
}
