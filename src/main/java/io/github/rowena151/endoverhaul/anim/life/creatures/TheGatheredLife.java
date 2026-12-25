package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Gathered's life layer: only what hangs from it moves by itself. Its faces look where its clips turn them: it does not see. */
public final class TheGatheredLife {
    private TheGatheredLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("the_gathered")
                .chain("veil_0", "veil_0_tip").drag(4, 3).feel(4.2F, 0.3F, 1.2F, 10).done()
                .chain("veil_1", "veil_1_tip").drag(4, 3).feel(4.7F, 0.3F, 1.2F, 10).done()
                .chain("veil_4", "veil_4_tip").drag(3, 2).feel(4.4F, 0.3F, 1.2F, 8).done()
                .runSpeed(5)
                .build();
    }
}
