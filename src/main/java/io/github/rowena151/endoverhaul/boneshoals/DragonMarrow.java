package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Dragon Marrow fed to a beast that is somebody's own: it heals, and the first few make it hardier for good. Any pet with an owner and any
 * tamed horse takes it, and whatever is in {@code #endoverhaul:takes_dragon_marrow}.
 */
public final class DragonMarrow {
    private DragonMarrow() {}

    public static final TagKey<EntityType<?>> TAKES = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("takes_dragon_marrow"));
    private static final ResourceLocation HARDIER = EndOverhaul.id("dragon_marrow");

    public static boolean takes(LivingEntity e) {
        return e.isAlive() && !(e instanceof YoungDragon young && young.isLeaving()) && (e.getType().is(TAKES) || e instanceof OwnableEntity o && o.getOwnerUUID() != null || e instanceof AbstractHorse h && h.isTamed());
    }

    /** Health its marrow has added so far. */
    public static double added(LivingEntity e) {
        var health = e.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier m = health == null ? null : health.getModifier(HARDIER);
        return m == null ? 0 : m.amount();
    }

    /** Makes the health its marrow has added {@code amount} in all (a creature let out of its bucket has what it went in with). */
    public static void add(LivingEntity e, double amount) {
        var health = e.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && amount > 0) health.addOrReplacePermanentModifier(new AttributeModifier(HARDIER, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Whether another would do {@code e} any good. */
    public static boolean wants(LivingEntity e) {
        return e.getHealth() < e.getMaxHealth() || added(e) + 1e-6 < BoneShoalsConfig.marrowHealth() * BoneShoalsConfig.marrowMost();
    }

    /** Feeds one to {@code e}. */
    public static void feed(ServerLevel level, LivingEntity e) {
        double had = added(e), most = BoneShoalsConfig.marrowHealth() * BoneShoalsConfig.marrowMost();
        if (had + 1e-6 < most) add(e, Math.min(most, had + BoneShoalsConfig.marrowHealth()));
        if (e instanceof Mob mob) mob.setPersistenceRequired(); // somebody's now
        e.heal((float) BoneShoalsConfig.marrowHeal());
        level.playSound(null, e, ModSounds.MARROW_FED.get(), e.getSoundSource(), 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        level.sendParticles(new DustParticleOptions(MarrowBoneBlock.GLOW, 1.1F), e.getX(), e.getY(0.6), e.getZ(), 14, e.getBbWidth() * 0.4, e.getBbHeight() * 0.25, e.getBbWidth() * 0.4, 0);
    }

    public static void onUse(PlayerInteractEvent.EntityInteract e) {
        if (!e.getItemStack().is(ModBoneShoals.DRAGON_MARROW.get()) || !(e.getTarget() instanceof LivingEntity who) || !takes(who) || !wants(who)) return;
        if (e.getLevel() instanceof ServerLevel level) {
            feed(level, who);
            e.getItemStack().consume(1, e.getEntity());
        }
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        e.setCanceled(true);
    }
}
