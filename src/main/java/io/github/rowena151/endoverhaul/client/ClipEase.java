package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.PoseFade;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;

/**
 * Eases every creature out of a greeting, a blow or a flinch ({@link PoseFade}): GeckoLib blends a clip in, but when one
 * that lay over the base pose ends or is cut short, it shows the base again from one frame to the next. Runs after the
 * clips and before the life layer.
 */
final class ClipEase {
    private ClipEase() {}

    private static final DataTicket<Memory> MEMORY = new DataTicket<>("endoverhaul_clip_ease", Memory.class);

    private static final class Memory {
        final PoseFade fade = new PoseFade();
        final Map<AnimationController<?>, RawAnimation> playing = new IdentityHashMap<>();
        float[] pose = new float[0];
    }

    static <T extends GeoAnimatable> void apply(GeoModel<T> model, T animatable, long instanceId, AnimationState<T> state) {
        float length = EndOverhaulConfig.clipEaseTicks() / 20F;
        if (length <= 0 || !(animatable instanceof Entity e)) return;
        AnimatableManager<T> manager = animatable.getAnimatableInstanceCache().getManagerForId(instanceId);
        var controllers = manager.getAnimationControllers().values();
        if (controllers.size() < 2) return; // nothing lies over its base pose
        Memory m = manager.getData(MEMORY);
        if (m == null) manager.setData(MEMORY, m = new Memory());
        boolean dropped = false;
        for (AnimationController<?> c : controllers) {
            RawAnimation now = c.getAnimationState() == AnimationController.State.STOPPED ? null : c.getCurrentRawAnimation();
            RawAnimation was = now == null ? m.playing.remove(c) : m.playing.put(c, now);
            // another clip in its place is blended in only where that one moves: the parts it leaves alone would jump
            dropped |= was != null && was != now;
        }

        var bones = model.getAnimationProcessor().getRegisteredBones();
        if (m.pose.length != bones.size() * 9) m.pose = new float[bones.size() * 9];
        int i = 0;
        for (GeoBone b : bones) {
            m.pose[i++] = b.getRotX();
            m.pose[i++] = b.getRotY();
            m.pose[i++] = b.getRotZ();
            m.pose[i++] = b.getPosX();
            m.pose[i++] = b.getPosY();
            m.pose[i++] = b.getPosZ();
            m.pose[i++] = b.getScaleX();
            m.pose[i++] = b.getScaleY();
            m.pose[i++] = b.getScaleZ();
        }
        m.fade.frame(m.pose, ((e.tickCount % 24000) + state.getPartialTick()) / 20F, dropped, length);
        if (!m.fade.fading()) return;
        i = 0;
        for (GeoBone b : bones) {
            b.updateRotation(m.pose[i], m.pose[i + 1], m.pose[i + 2]);
            b.updatePosition(m.pose[i + 3], m.pose[i + 4], m.pose[i + 5]);
            b.updateScale(m.pose[i + 6], m.pose[i + 7], m.pose[i + 8]);
            b.resetStateChanges(); // as the life layer does, so GeckoLib still resets it next frame
            i += 9;
        }
    }
}
