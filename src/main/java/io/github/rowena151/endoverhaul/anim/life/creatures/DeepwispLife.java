package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Deepwisp's life layer: the long threads trail its drift and curl a little by themselves; the bell tips as it speeds up or slows. */
public final class DeepwispLife {
    private DeepwispLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("deepwisp")
                .breathe("heart", 1.6F, 0.08F, 0.08F, 0.08F, 0, 0)
                .chain("thread_1_1", "thread_1_2", "thread_1_3", "thread_1_4").turn(Z, 0.03F, 1.5F).drag(5, -5).sway(Z, 4, 3.7F, 0.8F).feel(1.2F, 0.4F, 1.15F, 20).done()
                .chain("thread_2_1", "thread_2_2", "thread_2_3", "thread_2_4").turn(X, 0.03F, 1.5F).drag(5, -5).sway(X, 4, 4.0F, 0.8F).feel(1.2F, 0.4F, 1.15F, 20).done()
                .chain("thread_3_1", "thread_3_2", "thread_3_3", "thread_3_4").turn(Z, 0.03F, 1.5F).drag(5, -5).sway(Z, 4, 4.3F, 0.8F).feel(1.2F, 0.4F, 1.15F, 20).done()
                .chain("thread_4_1", "thread_4_2", "thread_4_3", "thread_4_4").turn(X, 0.03F, 1.5F).drag(5, -5).sway(X, 4, 4.6F, 0.8F).feel(1.2F, 0.4F, 1.15F, 20).done()
                .chain("thread_5_1", "thread_5_2", "thread_5_3", "thread_5_4").turn(Z, 0.03F, 1.5F).drag(5, -5).sway(Z, 4, 4.9F, 0.8F).feel(1.2F, 0.4F, 1.15F, 20).done()
                .lean("body", 0, 1.5F, 3, 8)
                .runSpeed(3)
                .build();
    }
}
