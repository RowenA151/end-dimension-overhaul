package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.motion.BodyMotion;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import io.github.rowena151.endoverhaul.anim.motion.MotionClip;
import io.github.rowena151.endoverhaul.anim.motion.MotionRig;
import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion;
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
 * Poses a dragon's or a Wyrm's GeckoLib model by a {@link BodyMotion} instead of by animation controllers: reads the clips GeckoLib
 * loaded, keeps one motion per dragon, and sets every bone each frame. One for each model; called from its
 * setCustomAnimations, before {@link LifeLayer}.
 */
public final class DragonPoser<N> {
    @SuppressWarnings("rawtypes")
    private static final DataTicket<BodyMotion> MOTION = new DataTicket<>("endoverhaul_dragon_motion", BodyMotion.class);

    /** Makes one creature's motion. */
    private interface Maker<N> {
        BodyMotion<N> make(MotionRig rig, java.util.function.Function<String, MotionClip> clips);
    }

    private final String model;
    private final ResourceLocation animations;
    private final Maker<N> maker;
    private final float trunk;
    private final List<MotionRig.Feel> feel;
    /** What {@link #rig} and {@link #clips} were read from: a resource reload brings another. */
    private BakedAnimations loaded;
    private BakedGeoModel shape;
    private MotionRig rig;
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, MotionClip> clips = new HashMap<>();

    private DragonPoser(String model, ResourceLocation animations, float trunk, List<MotionRig.Feel> feel, Maker<N> maker) {
        this.model = model;
        this.animations = animations;
        this.maker = maker;
        this.trunk = trunk;
        this.feel = feel;
    }

    /** {@code trunk}: seconds a change of mind takes it; {@code quick}: how many times faster than a grown dragon's its loose parts answer. */
    public static DragonPoser<DragonMotion.Now> dragon(String model, ResourceLocation animations, DragonMotion.Nature nature, float trunk, float quick) {
        return new DragonPoser<>(model, animations, trunk, DragonMotion.feel(quick), (rig, clips) -> new DragonMotion(rig, clips, nature));
    }

    public static DragonPoser<SerpentMotion.Now> serpent(String model, ResourceLocation animations, SerpentMotion.Nature nature, float trunk) {
        return new DragonPoser<>(model, animations, trunk, SerpentMotion.feel(nature), (rig, clips) -> new SerpentMotion(rig, clips, nature));
    }

    /** Poses {@code dragon} for this frame, first laying on the one-shots in {@code calls} (emptied). */
    @SuppressWarnings("unchecked")
    public <T extends GeoAnimatable> void pose(GeoModel<T> geo, T dragon, long instanceId, N now, java.util.Queue<String> calls) {
        BakedGeoModel body = geo.getAnimationProcessor().getRegisteredBones().isEmpty() ? null : geo.getBakedModel(geo.getModelResource(dragon));
        BakedAnimations file = GeckoLibCache.getBakedAnimations().get(animations);
        if (body == null || file == null) return;
        if (file != loaded || body != shape) read(file, body, geo);
        var manager = dragon.getAnimatableInstanceCache().getManagerForId(instanceId);
        BodyMotion<N> motion = manager.getData(MOTION);
        if (motion == null || motion.rig() != rig) {
            motion = maker.make(rig, clips::get);
            manager.setData(MOTION, motion);
        }
        for (String c; (c = calls.poll()) != null; ) motion.call(c);
        motion.update(now);
        List<BodyMotion.Begun> begun = motion.begun();
        if (dragon instanceof net.minecraft.world.entity.Entity e && now instanceof DragonMotion.Now at) for (BodyMotion.Begun b : begun) ClipFalls.begun(e, b.clip(), b.from(), at.time());
        for (BodyMotion.Begun b : begun) ClipSounds.begun(manager, file.animations().get("animation." + model + "." + b.clip()), b.from());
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
