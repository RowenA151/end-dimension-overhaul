package io.github.rowena151.endoverhaul.material;

import io.github.rowena151.endoverhaul.registry.ModMaterials;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Floating (brewed from Breath Gel): you weigh less, so you drift down gently and a fall never hurts, and you hover
 * steady: Levitation can't take hold while it lasts (a Floating potion also ends one). The lift is in its attribute
 * modifiers (see ModMaterials), so the client predicts it like vanilla's Slow Falling.
 */
public class FloatingEffect extends MobEffect {
    public FloatingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF2A6E8);
    }

    /** No Levitation while Floating. */
    public static void onApplicable(MobEffectEvent.Applicable e) {
        if (e.getEffectInstance().getEffect().is(MobEffects.LEVITATION) && e.getEntity().hasEffect(ModMaterials.FLOATING))
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Floating ends any Levitation it finds. */
    public static void onAdded(MobEffectEvent.Added e) {
        if (e.getEffectInstance().getEffect().is(ModMaterials.FLOATING) && e.getEntity().hasEffect(MobEffects.LEVITATION)) {
            var entity = e.getEntity();
            // Never change the effect map while it may be being walked: the next server tick does it.
            if (entity.level().getServer() != null)
                entity.level().getServer().tell(new net.minecraft.server.TickTask(entity.level().getServer().getTickCount() + 1,
                        () -> entity.removeEffect(MobEffects.LEVITATION)));
        }
    }
}
