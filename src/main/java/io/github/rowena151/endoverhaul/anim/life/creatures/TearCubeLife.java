package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Tear Cube's life layer: a jelly wobble in its shell and a lazily orbiting core. */
public final class TearCubeLife {
    private TearCubeLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("tear_cube")
                .breathe("shell", 3, 0.03F, 0.04F, 0.03F, 0, 0)
                .breathe("inner", 3, 0.05F, 0.05F, 0.05F, 0, 0)
                .chain("core").turn(Y, 0.08F, 0).drag(5, -5).sway(Y, 5, 4, 0).feel(1.2F, 0.3F, 1, 20).done()
                .runSpeed(4)
                .build();
    }
}
