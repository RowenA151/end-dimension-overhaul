package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Tear Cube's life layer: a jelly wobble in its shell, a core that turns and motes that orbit it on its own clock
 * (so no clip has to unwind a turn), and the whole inside sloshing on a loose spring as it turns and moves (the clips
 * do the hop's squash, anticipation and landing ring).
 */
public final class TearCubeLife {
    private TearCubeLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("tear_cube")
                .breathe("shell", 3, 0.03F, 0.04F, 0.03F, 0, 0)
                .breathe("inner", 3, 0.05F, 0.05F, 0.05F, 0, 0)
                .chain("core").turn(Y, 0.08F, 0).drag(5, -5).sway(Y, 5, 4, 0).feel(1.2F, 0.3F, 1, 20).done()
                .spin("core", Y, 60).spin("mote_1", Y, 60).spin("mote_2", Y, -60).spin("mote_3", Y, 120)
                .chain("inner").turn(Z, 0.03F, 2).drag(4, 0).feel(1.8F, 0.25F, 1, 12).done()
                .runSpeed(4)
                .build();
    }
}
