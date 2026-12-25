package io.github.rowena151.endoverhaul.sound;

import com.google.common.collect.MapMaker;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.SwingWatch;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * Footsteps and wingbeats of the big creatures, on the client, in time with the model: a step sounds as the foot on
 * screen comes down and a wing as it beats, whatever clip plays and at whatever speed ({@link #pose}, each frame drawn).
 * One that isn't being drawn (behind you) has no pose to go by: its steps come by the ground it covers and its wingbeats
 * by the clock ({@link #tick}). Only small, quick feet keep vanilla's step sound.
 */
public final class MotionSounds {
    private MotionSounds() {}

    /** An angle of the model as drawn: a bone's turn about x (0), y (1) or z (2), in degrees; NaN if it has no such bone. */
    @FunctionalInterface
    public interface Pose {
        float degrees(String bone, int axis);
    }

    /** {@code every}: blocks a step covers (feet) or ticks a beat takes (wings) while it isn't drawn; 0 leaves that to the creature. A bone written {@code y:name} is a leg that swings out sideways, as a crab's. */
    record Beat(Supplier<SoundEvent> sound, float volume, boolean feet, float least, float every, String... bones) {}

    private static final class State {
        final SwingWatch[] limbs;
        int drawn = -1000;
        int ticked = -1;
        float gone;

        State(Beat beat) {
            limbs = new SwingWatch[beat.bones.length];
            for (int i = 0; i < limbs.length; i++) limbs[i] = new SwingWatch(beat.least);
        }
    }

    /** Ticks after its last frame that a creature still counts as drawn. */
    private static final int DRAWN = 5;

    /** By entity id path. Feet: the bones that swing forward; a creature on four feet steps in diagonal pairs, so its front two do. */
    static final Map<String, Beat> BEATS = Map.ofEntries(
            Map.entry("yoked", new Beat(ModSounds.YOKED_STEP::get, 0.9F, true, 18, 0.7F, "upper_arm_left", "upper_arm_right")),
            Map.entry("threshold_keeper", new Beat(ModSounds.THRESHOLD_KEEPER_STEP::get, 1.0F, true, 20, 0.9F, "thigh_left", "thigh_right")),
            Map.entry("custodian", new Beat(ModSounds.CUSTODIAN_STEP::get, 0.8F, true, 25, 1.1F, "thigh_left", "thigh_right")),
            Map.entry("the_gathered", new Beat(ModSounds.THE_GATHERED_STEP::get, 1.3F, true, 9, 1.2F, "y:prop_0_l", "y:prop_0_r", "y:prop_1_l", "y:prop_1_r")),
            Map.entry("great_crab", new Beat(ModSounds.GREAT_CRAB_STEP::get, 1.4F, true, 9, 0.8F, "y:leg_0_l", "y:leg_1_r", "y:leg_2_l")),
            Map.entry("peeled", new Beat(ModSounds.PEELED_STEP::get, 0.5F, true, 25, 1.4F, "thigh_left", "thigh_right")),
            Map.entry("hushed_peeled", new Beat(ModSounds.HUSHED_PEELED_STEP::get, 0.5F, true, 25, 1.4F, "thigh_left", "thigh_right")),
            Map.entry("the_first", new Beat(ModSounds.THE_FIRST_STEP::get, 0.5F, true, 20, 1.6F, "thigh_left", "thigh_right")),
            Map.entry("shellward", new Beat(ModSounds.SHELLWARD_STEP::get, 0.4F, true, 30, 0.7F, "leg_fl", "leg_fr")),
            Map.entry("ingestor", new Beat(ModSounds.INGESTOR_STEP::get, 0.4F, true, 8, 0.2F, "leg_front_left", "leg_front_right")),
            Map.entry("cluster_dragon", new Beat(ModSounds.CLUSTER_DRAGON_FLAP::get, 5.0F, false, 22, 0, "wing_arm_left")),
            Map.entry("sky_dragon", new Beat(ModSounds.SKY_DRAGON_FLAP::get, 3.0F, false, 22, 54, "wing_arm_left")),
            Map.entry("young_dragon", new Beat(ModSounds.YOUNG_DRAGON_FLAP::get, 0.8F, false, 22, 13, "wing_arm_left")),
            Map.entry("wyrm_shadow", new Beat(ModSounds.WYRM_SHADOW_FLAP::get, 1.0F, false, 14, 0, "skirt_left_2")));

    /** By the very object: entities are equal by their number alone, which one that comes back, or another world's, has again. */
    private static final Map<Entity, State> STATES = new MapMaker().weakKeys().makeMap();

    static Beat beat(Entity e) {
        ResourceLocation id = EntityType.getKey(e.getType());
        return id.getNamespace().equals(EndOverhaul.MODID) ? BEATS.get(id.getPath()) : null;
    }

    /** The clips have posed {@code e}'s model for this frame. */
    public static void pose(Entity e, Pose pose) {
        Beat b = beat(e);
        if (b == null || e.level().getEntity(e.getId()) != e) return; // a picture of one (the guide, a spawner) makes no sound
        State s = STATES.computeIfAbsent(e, k -> new State(b));
        s.drawn = e.tickCount;
        s.gone = 0;
        for (int i = 0; i < b.bones.length; i++) {
            // GeckoLib turns x the other way round from the clip files: a thigh swung forward and a left wing raised
            boolean sideways = b.bones[i].startsWith("y:");
            float a = sideways ? pose.degrees(b.bones[i].substring(2), 1) : b.feet ? pose.degrees(b.bones[i], 0) : -pose.degrees(b.bones[i], 2);
            if (!Float.isNaN(a) && s.limbs[i].turned(a) && moves(e, b)) play(e, b);
        }
    }

    /** Is its own pose on screen now, sounding its beats? Then what else would time them keeps quiet. */
    public static boolean drawn(Entity e) {
        State s = STATES.get(e);
        return s != null && e.tickCount - s.drawn <= DRAWN;
    }

    /** Once a client tick for each creature: the beats of one that isn't drawn. */
    public static void tick(Entity e) {
        Beat b = beat(e);
        if (b == null || b.every <= 0 || drawn(e) || !moves(e, b)) return;
        State s = STATES.computeIfAbsent(e, k -> new State(b));
        if (e.tickCount == s.ticked) return; // it stands still in time (/tick freeze, a chunk that doesn't tick)
        s.ticked = e.tickCount;
        double way = Math.hypot(e.getX() - e.xo, e.getZ() - e.zo);
        s.gone += b.feet ? (float) way : way > 0.02 ? 1 : 0;
        if (s.gone < b.every) return;
        s.gone = 0;
        play(e, b);
    }

    private static boolean moves(Entity e, Beat b) {
        if (e.isSilent() || e instanceof LivingEntity l && l.isDeadOrDying()) return false;
        if (!b.feet) return !e.onGround();
        return e.onGround() && !e.isInWater() && Math.hypot(e.getX() - e.xo, e.getZ() - e.zo) > 0.005;
    }

    private static void play(Entity e, Beat b) {
        e.level().playLocalSound(e.getX(), e.getY(), e.getZ(), DragonVoice.of(e, b.sound.get()), e.getSoundSource(), b.volume, 0.92F + e.level().random.nextFloat() * 0.16F, false);
    }
}
