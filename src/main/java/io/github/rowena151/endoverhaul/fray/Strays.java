package io.github.rowena151.endoverhaul.fray;

import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.config.FrayConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Who else a creature's attack meets: the one that stands in its way, the one behind the player who stepped aside. Only the
 * End's own creatures, never the attacker's kind, a player's own (tame, named, on a lead, ridden) or a boss.
 */
public final class Strays {
    private Strays() {}

    /** Could a blow of {@code by}'s that wasn't meant for {@code e} hurt it? */
    public static boolean fair(Mob by, @Nullable Entity e) {
        return FrayConfig.strayBlows() && other(by, e) && !Frays.kin(by, e) && by.canAttack((LivingEntity) e)
                && (!Feuds.feuding(by) || Frays.foe(by) == e); // a quarrel is between two
    }

    private static boolean other(Mob by, @Nullable Entity e) {
        return e instanceof Mob m && m != by && m.isAlive() && Frays.known(m) && !Frays.apart(m) && !Frays.apart(by) && !by.isAlliedTo(m) && !m.isPassengerOfSameVehicle(by) && !kept(m);
    }

    /** Does a player look after it? */
    public static boolean kept(Mob m) {
        return m.hasCustomName() || m.isLeashed() || m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame() || m instanceof OwnableEntity o && o.getOwnerUUID() != null || m.hasPassenger(p -> p instanceof Player)
                || m instanceof Wyrm w && w.isTended() || m instanceof WyrmShadow s && s.isGuard();
    }

    /** Everyone but {@code aim} whom a blow of {@code by}'s within {@code box} could hurt, nearest first. */
    public static List<LivingEntity> in(Mob by, @Nullable LivingEntity aim, AABB box) {
        if (!FrayConfig.strayBlows()) return List.of();
        return by.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != aim && fair(by, e) && by.getSensing().hasLineOfSight(e)).stream()
                .sorted(Comparator.comparingDouble(by::distanceToSqr)).toList();
    }

    /** Whoever {@code by}, moving {@code way}, runs into within {@code box}, or null. {@code kin}: its own kind counts too. */
    @Nullable
    public static LivingEntity touched(Mob by, @Nullable LivingEntity aim, AABB box, Vec3 way, boolean kin) {
        Vec3 mid = by.getBoundingBox().getCenter();
        return by.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != aim && (kin ? other(by, e) : fair(by, e)) && e.getBoundingBox().getCenter().subtract(mid).dot(way) > 0).stream()
                .min(Comparator.comparingDouble(by::distanceToSqr)).orElse(null);
    }

    /** Whoever stands on the line from {@code from} to the middle of {@code aim}, the first of them, or null. */
    @Nullable
    public static LivingEntity between(Mob by, Vec3 from, LivingEntity aim) {
        if (!FrayConfig.strayBlows()) return null;
        Vec3 to = aim.getBoundingBox().getCenter(), way = to.subtract(from);
        double far = way.length();
        return by.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), e -> {
            if (e == aim || !fair(by, e)) return false;
            Vec3 off = e.getBoundingBox().getCenter().subtract(from);
            // ahead of it, nearer than its mark, and not merely the two pressed together
            return off.dot(way) > 0 && off.length() < far && (e.getBoundingBox().contains(from) || e.getBoundingBox().clip(from, to).isPresent()) && SwingGoal.gap(by, e) <= SwingGoal.gap(by, aim);
        }).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }
}
