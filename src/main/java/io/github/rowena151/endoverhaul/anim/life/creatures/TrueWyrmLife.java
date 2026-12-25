package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;

/** The True Wyrm's life layer: the ends of what streams from its head lag behind it. Where it looks and how it lies is {@code client/TrueWyrmRenderer}'s. */
public final class TrueWyrmLife {
    private TrueWyrmLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("true_wyrm")
                .chain("whisker_left_2", "whisker_left_3").drag(5, 3).feel(3.6F, 0.35F, 1.2F, 14).done()
                .chain("whisker_right_2", "whisker_right_3").drag(5, 3).feel(3.8F, 0.35F, 1.2F, 14).done()
                .chain("barbel_left_2", "barbel_left_3").drag(4, 3).feel(4.4F, 0.3F, 1.2F, 12).done()
                .chain("barbel_right_2", "barbel_right_3").drag(4, 3).feel(4.6F, 0.3F, 1.2F, 12).done()
                .runSpeed(12)
                .build();
    }
}
