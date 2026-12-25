package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.effect.DazzledEffect;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.life.LifeInput;
import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import io.github.rowena151.endoverhaul.anim.life.LifeState;
import io.github.rowena151.endoverhaul.anim.life.Lives;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Applies a creature's life layer (anim/life) on top of whatever its clips posed this frame: look, breath, blinks,
 * trailing chains, lean and twitches. Called from each creature model's setCustomAnimations, after the clips; GeckoLib
 * sets every bone afresh each frame (as long as the bone's change markers are cleared), so these offsets never pile up.
 */
public final class LifeLayer {
    private LifeLayer() {}

    private static final DataTicket<LifeState> STATE = new DataTicket<>("endoverhaul_life", LifeState.class);

    public static <T extends GeoAnimatable> void apply(GeoModel<T> model, T animatable, long instanceId, AnimationState<T> state, String name) {
        if (!(animatable instanceof Entity e)) return;
        io.github.rowena151.endoverhaul.sound.MotionSounds.pose(e, (bone, axis) -> model.getBone(bone)
                .map(b -> (axis == 0 ? b.getRotX() : axis == 1 ? b.getRotY() : b.getRotZ()) * Mth.RAD_TO_DEG).orElse(Float.NaN));
        ClipSounds.pose(e, animatable.getAnimatableInstanceCache().getManagerForId(instanceId), state.getPartialTick());
        LifeProfile profile = Lives.get(name);
        if (profile == null) return;
        boolean on = EndOverhaulConfig.animLife();
        if (!on && profile.spins.isEmpty()) return; // with the layer off, only spins (part of how it looks) still run
        AnimatableManager<T> manager = animatable.getAnimatableInstanceCache().getManagerForId(instanceId);
        LifeState life = manager.getData(STATE);
        if (life == null || life.profile() != profile) {
            life = new LifeState(profile);
            manager.setData(STATE, life);
        }
        float pt = state.getPartialTick();
        float yaw = e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : e.getViewYRot(pt);
        // per-tick displacement as speed (deltaMovement is not synced for most mobs on the client)
        double vx = (e.getX() - e.xo) * 20, vy = (e.getY() - e.yo) * 20, vz = (e.getZ() - e.zo) * 20;
        float rad = yaw * Mth.DEG_TO_RAD;
        float fwd = (float) (-Mth.sin(rad) * vx + Mth.cos(rad) * vz);
        float side = (float) (Mth.cos(rad) * vx + Mth.sin(rad) * vz);
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        float headYaw = data == null ? 0 : data.netHeadYaw(), headPitch = data == null ? 0 : data.headPitch();
        LivingEntity living = e instanceof LivingEntity l ? l : null;
        // A creature several times its own size sways and trails as much slower as a longer pendulum does.
        float slow = living != null && living.getScale() >= 2 ? Mth.sqrt(living.getScale()) : 1;
        // wrapped so a float keeps millisecond steps on long-lived mobs (the state restarts its springs at the wrap)
        LifeInput in = new LifeInput(((e.tickCount % 24000) + pt) / 20F / slow, e.getUUID().hashCode(), yaw, fwd / slow, side / slow, (float) vy / slow, headYaw, headPitch,
                living == null || !living.isDeadOrDying(), living != null && living.hurtTime > 0, e.onGround(),
                Anims.cowering(manager) ? LifeInput.COWERING : e.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING ? LifeInput.DOZING
                        : living != null && DazzledEffect.shows(living) ? LifeInput.DAZED
                        : e.getPose() == io.github.rowena151.endoverhaul.alive.Mind.ALERT ? LifeInput.ALERT : LifeInput.PLAIN);
        Map<String, float[]> offsets = on ? life.update(in, (float) EndOverhaulConfig.animLifeStrength()) : life.updateSpins(in);
        if (on) SmallSounds.drawn(e, life);
        for (Map.Entry<String, float[]> en : offsets.entrySet()) {
            float[] o = en.getValue();
            model.getBone(en.getKey()).ifPresent(b -> {
                if (o[0] != 0 || o[1] != 0 || o[2] != 0)
                    b.updateRotation(b.getRotX() + o[0] * Mth.DEG_TO_RAD, b.getRotY() + o[1] * Mth.DEG_TO_RAD, b.getRotZ() + o[2] * Mth.DEG_TO_RAD);
                if (o[3] != 0 || o[4] != 0 || o[5] != 0) b.updatePosition(b.getPosX() + o[3], b.getPosY() + o[4], b.getPosZ() + o[5]);
                if (o[6] != 1 || o[7] != 1 || o[8] != 1) b.updateScale(b.getScaleX() * o[6], b.getScaleY() * o[7], b.getScaleZ() * o[8]);
                // The setters mark the bone as animated; left marked, GeckoLib would skip resetting it next frame and
                // these offsets would pile up on a bone no clip moves.
                b.resetStateChanges();
            });
        }
    }
}
