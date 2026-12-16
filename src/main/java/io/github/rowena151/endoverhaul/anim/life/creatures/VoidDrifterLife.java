package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Void Drifter's life layer: gill-like breath, a body wave down to the tail fan, filaments that stream behind (low, on the tears), fins that flutter, and a roll into its turns. */
public final class VoidDrifterLife {
    private VoidDrifterLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("void_drifter")
                .look("head", 0.6F, 0.4F).lookLimits(30, 20, 3)
                .breathe("body_1", 2.5F, 0.03F)
                .chain("body_2", "body_3", "body_4", "tail_fan").turn(Y, 0.035F, 1).sway(Y, 3, 2.2F, 0.7F).feel(1.6F, 0.5F, 1.15F, 14).done()
                .chain("filament_1_a", "filament_1_b").turn(Y, 0.05F, 1).drag(2, -4).sway(X, 4, 2.6F, 0.8F).feel(1.2F, 0.35F, 1.2F, 25).done()
                .chain("filament_2_a", "filament_2_b").turn(Y, 0.05F, 1).drag(2, -4).sway(X, 4, 2.9F, 0.8F).feel(1.2F, 0.35F, 1.2F, 25).done()
                .chain("filament_3_a", "filament_3_b").turn(Y, 0.05F, 1).drag(2, -4).sway(X, 4, 2.4F, 0.8F).feel(1.2F, 0.35F, 1.2F, 25).done()
                .twitch("fin_left_1", Z, 12, 3).twitch("fin_right_1", Z, -12, 3.4F)
                .lean("root", 0.02F, 1, 3, 14)
                .runSpeed(6)
                .build();
    }
}
