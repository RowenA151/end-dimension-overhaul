package io.github.rowena151.endoverhaul.client;

import com.google.common.collect.MapMaker;
import io.github.rowena151.endoverhaul.anim.motion.Landfall;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.fx.StirParticle;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.sound.DragonVoice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;

/** The thud and the dust where a big dragon's tail or feet come down in its own moves ({@link Landfall}), where the model as drawn has them. */
final class ClipFalls {
    private ClipFalls() {}

    /** Seconds after its moment that a fall may still show: longer than a slow frame. */
    private static final float LATE = 0.25F;

    /** One to come: {@code due} by the dragon's own clock, seconds. */
    private record Coming(Landfall.Fall fall, String clip, float due) {}

    /** By the very object, as in MotionSounds. */
    private static final Map<Entity, List<Coming>> COMING = new MapMaker().weakKeys().makeMap();

    static void register() {
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Entity.Post e) -> drawn(e));
    }

    /** {@code clip} starts {@code from} seconds in at {@code now}; below zero it is broken off. */
    static void begun(Entity e, String clip, float from, float now) {
        List<Landfall.Fall> falls = Landfall.of(clip);
        if (falls.isEmpty() || !(e instanceof ClusterDragon || e instanceof SkyDragon) || e.level().getEntity(e.getId()) != e) return; // a picture of one (the guide)
        List<Coming> all = COMING.computeIfAbsent(e, k -> new ArrayList<>());
        all.removeIf(c -> c.clip.equals(clip));
        if (from >= 0) for (Landfall.Fall f : falls) if (f.at() >= from) all.add(new Coming(f, clip, now + f.at() - from));
        if (all.isEmpty()) COMING.remove(e);
    }

    /** The model has just been drawn: what is due falls now, from where its bones are. */
    private static void drawn(GeoRenderEvent.Entity.Post event) {
        Entity e = event.getEntity();
        List<Coming> all = e == null ? null : COMING.get(e);
        if (all == null) return;
        float now = clock(e, event.getPartialTick());
        for (Coming c : List.copyOf(all)) {
            boolean ready = true;
            for (String bone : c.fall.bones()) {
                GeoBone b = event.getModel().getBone(bone).orElse(null);
                if (b != null && !b.isTrackingMatrices()) { // it says where it is from the next frame on
                    b.setTrackingMatrices(true);
                    ready = false;
                }
            }
            if (now < c.due && c.due - now < 60) continue;
            if (!ready) continue;
            all.remove(c);
            if (Math.abs(now - c.due) < LATE) fall(event, e, c.fall);
        }
        if (all.isEmpty()) COMING.remove(e);
    }

    /** The same clock as its motion's ({@code DragonMotion.Now.time}). */
    static float clock(Entity e, float partialTick) {
        return (e.tickCount % 96000 + partialTick) / 20F;
    }

    private static void fall(GeoRenderEvent.Entity.Post event, Entity e, Landfall.Fall f) {
        float size = e instanceof ClusterDragon d ? d.renderScale() : ((SkyDragon) e).renderScale();
        Vec3 middle = Vec3.ZERO;
        int n = 0;
        for (String bone : f.bones()) {
            GeoBone b = event.getModel().getBone(bone).orElse(null);
            if (b == null) continue;
            Vec3 at = e.getPosition(event.getPartialTick()).add(new Vec3(b.getLocalSpaceMatrix().getTranslation(new Vector3f())));
            middle = middle.add(at);
            n++;
            e.level().addParticle(new StirParticle(StirParticle.Kind.BURST, 0, f.radius() * size, f.power(), 0, 0, 0), true, at.x, at.y, at.z, 0, 0, 0);
            e.level().addParticle(new StirParticle(StirParticle.Kind.BLOW, 0, f.radius() * size, f.power() * 0.6F, 0, 0, 0), true, at.x, at.y, at.z, 0, 0, 0);
        }
        if (n == 0 || e.isSilent()) return;
        middle = middle.scale(1.0 / n);
        e.level().playLocalSound(middle.x, middle.y, middle.z, e instanceof SkyDragon ? ModSounds.SKY_DRAGON_SLAM.get() : DragonVoice.of(e, ModSounds.CLUSTER_DRAGON_SLAM.get()), e.getSoundSource(),
                f.volume(), 0.95F + e.level().random.nextFloat() * 0.1F, false);
    }
}
