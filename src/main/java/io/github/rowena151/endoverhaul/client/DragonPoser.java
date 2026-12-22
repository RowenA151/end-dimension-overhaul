package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import io.github.rowena151.endoverhaul.anim.motion.MotionClip;
import io.github.rowena151.endoverhaul.anim.motion.MotionRig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.animation.state.BoneSnapshot;

/**
 * Poses a dragon's GeckoLib model by {@link DragonMotion} instead of by animation controllers: reads the clips GeckoLib
 * loaded, keeps one motion per dragon, and sets every bone each frame. One for each model; called from its
 * setCustomAnimations, before {@link LifeLayer}.
 */
public final class DragonPoser {
    private static final DataTicket<DragonMotion> MOTION = new DataTicket<>("endoverhaul_dragon_motion", DragonMotion.class);

    private final String model;
    private final ResourceLocation animations;
    private final DragonMotion.Nature nature;
    private final float trunk;
    private final List<MotionRig.Feel> feel;
    /** What {@link #rig} and {@link #clips} were read from: a resource reload brings another. */
    private BakedAnimations loaded;
    private BakedGeoModel shape;
    private MotionRig rig;
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, MotionClip> clips = new HashMap<>();

    public DragonPoser(String model, ResourceLocation animations, DragonMotion.Nature nature, float trunk) {
        this(model, animations, nature, trunk, 1);
    }

    /** {@code quick}: how many times faster than a grown dragon's its loose parts answer. */
    public DragonPoser(String model, ResourceLocation animations, DragonMotion.Nature nature, float trunk, float quick) {
        this.model = model;
        this.animations = animations;
        this.nature = nature;
        this.trunk = trunk;
        feel = DragonMotion.feel(quick);
    }

    /** Poses {@code dragon} for this frame, first laying on the one-shots in {@code calls} (emptied). */
    public <T extends GeoAnimatable> void pose(GeoModel<T> geo, T dragon, long instanceId, DragonMotion.Now now, java.util.Queue<String> calls) {
        BakedGeoModel body = geo.getAnimationProcessor().getRegisteredBones().isEmpty() ? null : geo.getBakedModel(geo.getModelResource(dragon));
        BakedAnimations file = GeckoLibCache.getBakedAnimations().get(animations);
        if (body == null || file == null) return;
        if (file != loaded || body != shape) read(file, body, geo);
        var manager = dragon.getAnimatableInstanceCache().getManagerForId(instanceId);
        DragonMotion motion = manager.getData(MOTION);
        if (motion == null || motion.rig() != rig) {
            motion = new DragonMotion(rig, clips::get, nature);
            manager.setData(MOTION, motion);
        }
        for (String c; (c = calls.poll()) != null; ) motion.call(c);
        motion.update(now);
        float[] p = motion.pose();
        for (GeoBone b : geo.getAnimationProcessor().getRegisteredBones()) {
            Integer n = index.get(b.getName());
            if (n == null) continue;
            int i = n * 9;
            BoneSnapshot rest = b.getInitialSnapshot();
            b.updateRotation(rest.getRotX() + p[i], rest.getRotY() + p[i + 1], rest.getRotZ() + p[i + 2]);
            b.updatePosition(rest.getOffsetX() + p[i + 3], rest.getOffsetY() + p[i + 4], rest.getOffsetZ() + p[i + 5]);
            b.updateScale(rest.getScaleX() * (1 + p[i + 6]), rest.getScaleY() * (1 + p[i + 7]), rest.getScaleZ() * (1 + p[i + 8]));
            b.resetStateChanges(); // or GeckoLib would take it for a controller's and ease it back
        }
    }

    private void read(BakedAnimations file, BakedGeoModel body, GeoModel<?> geo) {
        index.clear();
        clips.clear();
        List<String> names = new ArrayList<>();
        for (GeoBone b : geo.getAnimationProcessor().getRegisteredBones()) {
            if (index.putIfAbsent(b.getName(), names.size()) == null) names.add(b.getName());
        }
        String prefix = "animation." + model + ".";
        file.animations().forEach((name, a) -> {
            if (name.startsWith(prefix)) clips.put(name.substring(prefix.length()), clip(name.substring(prefix.length()), a));
        });
        rig = new MotionRig(names, trunk, feel);
        loaded = file;
        shape = body;
    }

    private MotionClip clip(String name, Animation a) {
        List<MotionClip.Track> tracks = new ArrayList<>();
        for (BoneAnimation b : a.boneAnimations()) {
            Integer bone = index.get(b.boneName());
            if (bone == null) continue;
            track(tracks, bone, 0, b.rotationKeyFrames(), 0);
            track(tracks, bone, 3, b.positionKeyFrames(), 0);
            track(tracks, bone, 6, b.scaleKeyFrames(), 1);
        }
        return new MotionClip(name, (float) (a.length() / 20), tracks);
    }

    /** One channel's keys. The dragons' scripts write x, y and z at the same moments, with straight lines between. */
    private static void track(List<MotionClip.Track> to, int bone, int part, KeyframeStack<Keyframe<MathValue>> keys, float rest) {
        int n = keys.xKeyframes().size();
        if (n == 0) return;
        float[] times = new float[n], values = new float[n * 3];
        double t = 0;
        for (int i = 0; i < n; i++) {
            Keyframe<MathValue> k = keys.xKeyframes().get(i);
            t += k.length() / 20;
            times[i] = (float) t;
            values[i * 3] = (float) k.endValue().get() - rest;
            values[i * 3 + 1] = (float) keys.yKeyframes().get(Math.min(i, keys.yKeyframes().size() - 1)).endValue().get() - rest;
            values[i * 3 + 2] = (float) keys.zKeyframes().get(Math.min(i, keys.zKeyframes().size() - 1)).endValue().get() - rest;
        }
        to.add(new MotionClip.Track(bone, part, times, values));
    }
}
