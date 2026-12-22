package io.github.rowena151.endoverhaul.anim;

import java.util.ArrayDeque;
import java.util.Queue;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The one-shots of a creature that {@code client/DragonPoser} poses: the server's come over GeckoLib's triggers, its own
 * client adds more, and they wait here until its next frame lays them over what it is doing.
 */
public final class MotionCalls {
    private final Queue<String> calls = new ArrayDeque<>();
    /** Ticks they have waited to be drawn. */
    private int waiting;

    /** Client: does {@code move} over what it is doing. A wound also throws it to one side or the other. */
    public void add(String move, boolean left) {
        while (calls.size() >= 6) calls.poll();
        calls.add(move);
        if (move.equals("hurt")) calls.add(left ? "flinch_left" : "flinch_right");
    }

    /** Client, each tick: what nobody was looking at is forgotten. */
    public void tick() {
        waiting = calls.isEmpty() ? 0 : waiting + 1;
        if (waiting > 5) calls.clear();
    }

    /** Those not drawn yet; whoever draws them takes them out. */
    public Queue<String> waiting() {
        return calls;
    }

    /** A controller that poses nothing: it carries {@code actions}, triggered on the server, to {@code heard} on each client. */
    public static <T extends net.minecraft.world.entity.Entity & GeoAnimatable> AnimationController<T> carrier(T owner, String model, java.util.function.Consumer<String> heard, String... actions) {
        AnimationController<T> c = new AnimationController<>(owner, Anims.ACTION, 3, state -> PlayState.STOP) {
            @Override
            public boolean tryTriggerAnimation(String anim) {
                if (owner.level().isClientSide) heard.accept(anim);
                return true;
            }
        };
        for (String a : actions) c.triggerableAnim(a, RawAnimation.begin().thenPlay(Anims.name(model, a)));
        return c;
    }
}
