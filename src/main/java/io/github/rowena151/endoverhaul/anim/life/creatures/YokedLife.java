package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Yoked's life layer: a slow, low gaze, deep breath, and two baskets, a leash and a rag that swing after all that weight. */
public final class YokedLife {
    private YokedLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("yoked")
                .look("neck", 0.45F, 0.35F).look("head", 0.55F, 0.5F).lookLimits(45, 25, 8)
                .breathe("chest", 4.5F, 0.015F)
                .chain("basket_left").drag(12, 6).feel(1.2F, 0.2F, 0.6F, 30).done()
                .chain("basket_right").drag(12, 6).feel(1.2F, 0.2F, 0.6F, 30).done()
                .chain("leash_1", "leash_2").drag(14, 8).sway(Z, 1, 2.9F, 0.25F).feel(1.5F, 0.3F, 0.6F, 40).done()
                .chain("rag").drag(12, 0).sway(X, 2, 3.0F, 0).feel(1.8F, 0.3F, 1, 30).done()
                .runSpeed(3.6F)
                .build();
    }
}
