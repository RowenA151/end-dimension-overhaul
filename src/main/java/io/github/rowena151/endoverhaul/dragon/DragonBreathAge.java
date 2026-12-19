package io.github.rowena151.endoverhaul.dragon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Dragon variants by age (docs/20): a cluster or wild dragon's breath clouds (its perched breath and its fireballs'
 * pools) spread as wide as its age gives them ({@code dragonAge.*BreathSize}), and a fireball's pool lasts as long
 * ({@code dragonAge.*BreathLength}; the perched breath's length is {@code mixin.DragonBreathAgeMixin}'s). Each cloud is
 * changed once, when it first enters the world.
 */
public final class DragonBreathAge {
    private DragonBreathAge() {}

    /** Marks a cloud already sized for its dragon's age, so a reload does not size it again. */
    public static final String TAG = "endoverhaul_aged_breath";

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide && e.getEntity() instanceof AreaEffectCloud cloud) age(cloud);
        });
    }

    /** Sizes a dragon's breath cloud for its dragon's age; returns whether it was one. */
    public static boolean age(AreaEffectCloud cloud) {
        if (!(cloud.getOwner() instanceof ClusterDragon d) || cloud.getTags().contains(TAG) || cloud.getParticle().getType() != ParticleTypes.DRAGON_BREATH)
            return false;
        cloud.addTag(TAG);
        DragonAge.Params p = d.ageParams();
        float grow = cloud.getRadiusPerTick();
        cloud.setRadius((float) (cloud.getRadius() * p.breathSize()));
        if (grow != 0) {
            // a fireball's pool: it lasts as long as the dragon's age gives it and still swells to its (aged) full size
            int was = cloud.getDuration();
            float full = cloud.getRadius() / (float) p.breathSize() + grow * was;
            int length = Math.max(20, (int) Math.round(was * p.breathLength()));
            cloud.setDuration(length);
            cloud.setRadiusPerTick((float) ((full * p.breathSize() - cloud.getRadius()) / length));
        }
        return true;
    }
}
