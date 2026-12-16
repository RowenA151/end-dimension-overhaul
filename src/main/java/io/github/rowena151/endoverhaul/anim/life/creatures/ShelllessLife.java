package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Shellless Shulker's life layer: a soft breathing body, its dome tilting to look, a trailing tail. */
public final class ShelllessLife {
    private ShelllessLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("shellless_shulker")
                .look("dome", 0.5F, 0.4F).lookLimits(40, 25, 3)
                .breathe("body", 2.8F, 0.06F, 0.04F, 0.06F, 0, 0)
                .chain("tail").turn(Y, 0.08F, 2).drag(6, 0).sway(Y, 4, 2.4F, 0).feel(2.2F, 0.35F, 1, 25).done()
                .runSpeed(3)
                .build();
    }
}
