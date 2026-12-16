package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Lith's life layer: a slow stone breath and kelp tendrils that trail its drift like weed in a current. */
public final class LithLife {
    private LithLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("lith")
                .breathe("body", 8, 0.015F)
                .chain("tendril_1_1", "tendril_1_2", "tendril_1_3", "tendril_1_4", "tendril_1_5", "tendril_1_6").turn(Z, 0.03F, 1).drag(3, -3).sway(X, 2.5F, 5, 0.6F).feel(0.9F, 0.5F, 1.05F, 10).done()
                .chain("tendril_2_1", "tendril_2_2", "tendril_2_3", "tendril_2_4", "tendril_2_5", "tendril_2_6", "tendril_2_7").turn(Z, 0.03F, 1).drag(3, -3).sway(X, 2.5F, 5.6F, 0.6F).feel(0.9F, 0.5F, 1.05F, 10).done()
                .chain("tendril_3_1", "tendril_3_2", "tendril_3_3", "tendril_3_4", "tendril_3_5").turn(Z, 0.03F, 1).drag(3, -3).sway(Z, 2.5F, 4.7F, 0.6F).feel(0.9F, 0.5F, 1.05F, 10).done()
                .chain("tendril_4_1", "tendril_4_2", "tendril_4_3", "tendril_4_4", "tendril_4_5", "tendril_4_6").turn(Z, 0.03F, 1).drag(3, -3).sway(Z, 2.5F, 5.3F, 0.6F).feel(0.9F, 0.5F, 1.05F, 10).done()
                .chain("tendril_5_1", "tendril_5_2", "tendril_5_3", "tendril_5_4").turn(Z, 0.03F, 1).drag(3, -3).sway(X, 2.5F, 6.1F, 0.6F).feel(0.9F, 0.5F, 1.05F, 10).done()
                .runSpeed(3)
                .build();
    }
}
