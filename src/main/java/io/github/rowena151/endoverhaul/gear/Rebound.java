package io.github.rowena151.endoverhaul.gear;

import io.github.rowena151.endoverhaul.config.GearConfig;
import io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor;
import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.enhance.GearKind;
import io.github.rowena151.endoverhaul.enhance.HeldEffects;
import io.github.rowena151.endoverhaul.registry.ModGear;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Rebound (Rowen, 2026-12-22; an enhancement since 2026-12-23): a shot that meets a shield just as it goes up, or a blade
 * swung at it just in time, flies back to whoever fired it. Only the shots in {@code #endoverhaul:rebounds}: no tridents,
 * no bottles, no dragon's breath.
 */
public final class Rebound {
    private Rebound() {}

    /** On a shot that has been sent back: a Blaze's own fire does nothing to it, so its fireball lands as a plain blow. */
    private static final String SENT_BACK = "endoverhaul:sent_back";

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Rebound::impact);
        NeoForge.EVENT_BUS.addListener(Rebound::raise);
        NeoForge.EVENT_BUS.addListener(Rebound::hold);
    }

    /** When each blocker last had a shield up, and whether it had rested before the raise it is in. Server thread only. */
    private static final Map<LivingEntity, Raise> RAISES = new WeakHashMap<>();

    private static final class Raise {
        long up = Long.MIN_VALUE / 2;
        boolean rested;
    }

    /** A raise counts only from rest, or tapping the shield blindly would send back as much as timing it does. */
    private static void raise(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity().level().isClientSide || !e.getItem().canPerformAction(ItemAbilities.SHIELD_BLOCK)) return;
        Raise old = RAISES.remove(e.getEntity()), r = old == null ? new Raise() : old;
        RAISES.put(e.getEntity(), r); // keyed anew: a respawned player equals the old one, which is about to be forgotten
        long now = e.getEntity().level().getGameTime();
        r.rested = GearMath.rested(r.up, now, GearConfig.reboundRest());
        r.up = now;
    }

    private static void hold(LivingEntityUseItemEvent.Tick e) {
        if (e.getEntity().level().isClientSide || !e.getItem().canPerformAction(ItemAbilities.SHIELD_BLOCK)) return;
        Raise r = RAISES.get(e.getEntity());
        if (r != null) r.up = e.getEntity().level().getGameTime();
    }

    /** Ticks from the start of the raise in which {@code shield} sends a shot back; 0 if it never does. */
    public static int window(ItemStack shield) {
        return EnhanceConfig.SHIELD_WINDOW.ticks(Enhancements.level(shield, Enhancement.REBOUND, GearKind.SHIELD));
    }

    private static void impact(ProjectileImpactEvent e) {
        Projectile shot = e.getProjectile();
        if (!(shot.level() instanceof ServerLevel level) || !shot.getType().is(ModGear.REBOUNDS)) return;
        if (!(e.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity who)) return;
        if (!metInTime(e, level, shot, who) && shot instanceof SmallFireball && shot.getPersistentData().getBoolean(SENT_BACK) && who.fireImmune())
            who.hurt(level.damageSources().mobProjectile(shot, shot.getOwner() instanceof LivingEntity by ? by : null), (float) GearConfig.reboundFireball());
    }

    private static boolean metInTime(ProjectileImpactEvent e, ServerLevel level, Projectile shot, LivingEntity who) {
        if (shot.getOwner() == who) return false;
        ItemStack blade = who.getMainHandItem();
        int swing = EnhanceConfig.SWING_WINDOW.ticks(Enhancements.level(blade, Enhancement.REBOUND, GearKind.MELEE));
        if (swing > 0 && HeldEffects.sinceSwing(who) <= swing && faces(who, shot)) {
            e.setCanceled(true);
            sendBack(level, shot, who);
            blade.hurtAndBreak(GearConfig.reboundWear(), who, EquipmentSlot.MAINHAND);
            return true;
        }
        if (!who.isUsingItem()) return false;
        if (shot instanceof AbstractArrow a && a.getPierceLevel() > 0) return false; // Piercing goes through a shield
        ItemStack shield = who.getUseItem();
        int window = window(shield);
        Raise raise = RAISES.get(who);
        if (window <= 0 || raise == null || !raise.rested || !GearMath.inTime(who.getTicksUsingItem(), window) || !faces(who, shot)) return false;
        e.setCanceled(true);
        sendBack(level, shot, who);
        shield.hurtAndBreak(GearConfig.reboundWear(), who, LivingEntity.getSlotForHand(who.getUsedItemHand()));
        return true;
    }

    /** As a shield blocks: from the front, whatever the height. */
    private static boolean faces(LivingEntity who, Entity shot) {
        Vec3 look = who.calculateViewVector(0.0F, who.getYHeadRot());
        Vec3 from = shot.position().subtract(who.position());
        return from.x * look.x + from.z * look.z > 0;
    }

    /** After a shot was turned round: an arrow nobody could keep still can't be kept, and a Shulker's bullet seeks nobody. */
    public static void nobodys(Projectile shot, @Nullable AbstractArrow.Pickup pickup) {
        if (pickup != null) ((AbstractArrow) shot).pickup = pickup;
        if (shot instanceof ShulkerBullet bullet) {
            ((ShulkerBulletAccessor) bullet).endoverhaul$setTargetId(null);
            ((ShulkerBulletAccessor) bullet).endoverhaul$setTarget(null);
        }
    }

    private static void sendBack(ServerLevel level, Projectile shot, LivingEntity who) {
        Entity shooter = shot.getOwner();
        Vec3 v = shot.getDeltaMovement();
        double speed = Math.max(v.length(), GearConfig.reboundSpeed());
        Vec3 back;
        if (shooter != null && shooter.isAlive() && shooter.level() == level) {
            Vec3 to = shooter.getBoundingBox().getCenter().subtract(shot.position());
            double[] lob = GearMath.lob(to.x, to.y, to.z, speed, shot.getGravity());
            back = new Vec3(lob[0], lob[1], lob[2]);
        } else back = v.normalize().scale(-speed);
        AbstractArrow.Pickup pickup = shot instanceof AbstractArrow a ? a.pickup : null;
        shot.deflect((p, by, random) -> {
            p.setDeltaMovement(back);
            p.hasImpulse = true;
        }, who, who, true);
        shot.getPersistentData().putBoolean(SENT_BACK, true);
        nobodys(shot, pickup);
        level.playSound(null, who.getX(), who.getY(), who.getZ(), ModSounds.SHIELD_REBOUND.get(), who.getSoundSource(), 1.0F, 0.95F + level.random.nextFloat() * 0.1F);
        level.sendParticles(ModWeather.VOID_SPARK.get(), shot.getX(), shot.getY(), shot.getZ(), 8, 0.1, 0.1, 0.1, 0.08);
    }
}
