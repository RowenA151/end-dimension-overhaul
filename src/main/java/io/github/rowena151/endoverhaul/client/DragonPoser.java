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

    /** Where in the body each looseness sits (bone name prefixes, first match): shared by every dragon on this skeleton. */
    public static final List<MotionRig.Feel> FEEL = List.of(
            new MotionRig.Feel("neck_1", 0.13F, 0, 1), new MotionRig.Feel("neck_2", 0.14F, 9, 0.75F), new MotionRig.Feel("neck_3", 0.155F, 8.5F, 0.7F),
            new MotionRig.Feel("neck_4", 0.17F, 8, 0.7F), new MotionRig.Feel("head", 0.18F, 8, 0.65F), new MotionRig.Feel("jaw", 0.09F, 0, 1),
            new MotionRig.Feel("brow", 0.08F, 0, 1), new MotionRig.Feel("lip", 0.08F, 0, 1), new MotionRig.Feel("eye", 0.05F, 0, 1),
            new MotionRig.Feel("tongue", 0.12F, 3.2F, 0.35F), new MotionRig.Feel("throat", 0.16F, 4, 0.4F), new MotionRig.Feel("frill", 0.10F, 4.2F, 0.38F),
            new MotionRig.Feel("wing_arm", 0.17F, 0, 1), new MotionRig.Feel("wing_fore", 0.19F, 6.5F, 0.7F), new MotionRig.Feel("wing_tip", 0.21F, 5, 0.6F),
            new MotionRig.Feel("finger", 0.23F, 4.6F, 0.55F), new MotionRig.Feel("thumb", 0.2F, 5, 0.4F), new MotionRig.Feel("web", 0.21F, 6, 0.42F),
            new MotionRig.Feel("tail_1", 0.17F, 5.5F, 0.7F), new MotionRig.Feel("tail_2", 0.19F, 5, 0.65F), new MotionRig.Feel("tail_3", 0.21F, 4.4F, 0.6F),
            new MotionRig.Feel("tail_4", 0.23F, 3.9F, 0.58F), new MotionRig.Feel("tail_5", 0.26F, 3.4F, 0.55F), new MotionRig.Feel("tail_6", 0.29F, 3.0F, 0.52F),
            new MotionRig.Feel("tail_7", 0.32F, 2.7F, 0.5F), new MotionRig.Feel("tail", 0.35F, 2.4F, 0.48F), new MotionRig.Feel("mace", 0.35F, 2.4F, 0.45F),
            new MotionRig.Feel("spine", 0.14F, 5, 0.36F), new MotionRig.Feel("toe", 0.08F, 7, 0.55F));

    private final String model;
    private final ResourceLocation animations;
    private final DragonMotion.Nature nature;
    private final float trunk;
    /** What {@link #rig} and {@link #clips} were read from: a resource reload brings another. */
    private BakedAnimations loaded;
    private BakedGeoModel shape;
    private MotionRig rig;
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, MotionClip> clips = new HashMap<>();

    public DragonPoser(String model, ResourceLocation animations, DragonMotion.Nature nature, float trunk) {
        this.model = model;
        this.animations = animations;
        this.nature = nature;
        this.trunk = trunk;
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
        rig = new MotionRig(names, trunk, FEEL);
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
