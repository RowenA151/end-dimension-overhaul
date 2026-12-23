package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.mixin.LastHurtByPlayerAccessor;
import io.github.rowena151.endoverhaul.registry.ModSling;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * An Endermite (or Silverfish) shot onto a mob holds on to its side and bites. Every Enderman about goes for an Endermite on
 * sight, and here its blows land on the one that wears it, with the Enderman as the attacker. The host can't reach its own back:
 * after {@code clingShakeOffTicks} it shakes the creature off, alive.
 */
public final class Clinging {
    private Clinging() {}

    private static final String UNTIL = "endoverhaul_clings_until", THROWER = "endoverhaul_clings_for";

    /** {@code m} takes hold of {@code host}. Never of a player, or of a mob too big to notice. */
    public static boolean hold(Mob m, LivingEntity host, @Nullable Entity thrower) {
        if (SlingConfig.clingShakeOffTicks() <= 0 || host instanceof Player || io.github.rowena151.endoverhaul.effect.Grounding.boss(host) || !host.getPassengers().isEmpty()) return false;
        if (!m.startRiding(host, true)) return false;
        m.getPersistentData().putLong(UNTIL, m.level().getGameTime() + SlingConfig.clingShakeOffTicks());
        if (thrower instanceof Player p) m.getPersistentData().putUUID(THROWER, p.getUUID());
        return true;
    }

    public static boolean clings(Entity e) {
        return e instanceof Mob && e.getVehicle() instanceof LivingEntity && e.getPersistentData().contains(UNTIL);
    }

    /** What dies of it in the next five seconds counts as {@code by}'s, as after a blow of theirs. */
    static void credit(LivingEntity victim, @Nullable Entity by) {
        if (!(by instanceof Player p) || victim == p) return;
        io.github.rowena151.endoverhaul.fray.Frays.stir(victim, p);
        victim.setLastHurtByPlayer(p);
        ((LastHurtByPlayerAccessor) victim).endoverhaul$setLastHurtByPlayerTime(100);
    }

    public static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity mite = e.getEntity();
        if (!clings(mite) || !(mite.getVehicle() instanceof LivingEntity host)) return;
        if (e.getSource().getEntity() == host) {
            e.setCanceled(true); // out of its reach, whatever it swings or spits
            return;
        }
        if (!(e.getSource().getEntity() instanceof EnderMan man)) return;
        e.setCanceled(true);
        if (mite.getPersistentData().hasUUID(THROWER)) {
            UUID by = mite.getPersistentData().getUUID(THROWER);
            credit(host, mite.level().getPlayerByUUID(by));
        }
        host.hurt(man.damageSources().mobAttack(man), (float) (e.getAmount() * SlingConfig.clingEndermanDamage()));
    }

    /** The host shakes it off in the end: it lands a step behind it, unhurt. */
    public static void onTick(EntityTickEvent.Post e) {
        if (e.getEntity().level().isClientSide || !e.getEntity().isVehicle() || !(e.getEntity().getFirstPassenger() instanceof Mob m) || !clings(m)) return;
        if (m.level().getGameTime() < m.getPersistentData().getLong(UNTIL)) return;
        m.getPersistentData().remove(UNTIL);
        Entity host = e.getEntity();
        Vec3 off = m.position().subtract(host.position()).multiply(1, 0, 1).normalize();
        m.stopRiding();
        Vec3 back = place(host, m);
        boolean room = back != null && m.level().noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(back));
        m.setPos(room ? back : host.position()); // its back to a wall: down between its feet, where there is room for sure
        m.setDeltaMovement(room ? new Vec3(off.x * 0.35, 0.3, off.z * 0.35) : Vec3.ZERO);
        m.hasImpulse = true;
        m.playAmbientSound();
    }

    /** Where it holds on: the host's back at half its height, in reach of whoever comes for it, not on top of its head ({@code ClingPlaceMixin}). */
    @Nullable
    public static Vec3 place(Entity host, Entity m) {
        if (!(host instanceof LivingEntity h) || host instanceof Player || !m.getType().is(ModSling.CLINGS)) return null;
        double yaw = Math.toRadians(h.yBodyRot), out = h.getBbWidth() * 0.5;
        return new Vec3(h.getX() + Math.sin(yaw) * out, h.getY() + Math.max(0, h.getBbHeight() * 0.6 - m.getBbHeight() / 2), h.getZ() - Math.cos(yaw) * out);
    }
}
