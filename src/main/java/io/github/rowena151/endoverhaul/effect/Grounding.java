package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModSling;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;

/**
 * What the End's two gravity potions do to a mob they are thrown at. With Weight on it a flyer comes down like a stone, is hurt by
 * the landing and can't take off again; with Floating a mob weighs next to nothing, so a blow or a blast sends it three times as far.
 */
public final class Grounding {
    private Grounding() {}

    /** The height each falling flyer is coming down from (server thread only). */
    private static final Map<Mob, Double> FROM = new WeakHashMap<>();

    /** The big ones, which none of this moves. */
    public static boolean boss(Entity e) {
        return e.getType().is(ModSling.UNMOVED);
    }

    /** In the air and kept there by its own wings or its own leap: not falling off something, not swimming, not carried. */
    public static boolean aloft(Mob m) {
        return !m.onGround() && !m.isInFluidType() && !m.isPassenger() && !m.isNoAi() && !boss(m) && !m.getType().is(ModSling.STAYS_UP);
    }

    static boolean flies(Mob m) {
        return m instanceof FlyingMob || m instanceof FlyingAnimal || m.isNoGravity() || m.getMoveControl() instanceof FlyingMoveControl || m.getType().is(ModSling.HOVERS);
    }

    /** Each tick of Weight on a mob: what flies is dragged down faster than it can climb. */
    static void drag(Mob m, int amplifier) {
        double sink = SlingConfig.weightSink();
        if (sink <= 0 || !flies(m) || boss(m) || m.getType().is(ModSling.STAYS_UP) || m.isInFluidType() || m.isPassenger() || m.getControllingPassenger() instanceof Player) {
            FROM.remove(m);
            return;
        }
        double from = FROM.merge(m, m.getY(), Math::max);
        boolean ghost = m.noPhysics; // a Vex passes through walls, but not this way through the floor and out of the world
        m.noPhysics = false;
        m.move(MoverType.SELF, new Vec3(0, -sink * (1 + amplifier * 0.5), 0));
        m.noPhysics = ghost;
        Vec3 v = m.getDeltaMovement();
        if (!m.verticalCollisionBelow) {
            m.setDeltaMovement(v.x, Math.min(0, v.y), v.z);
            return;
        }
        // Down. It still beats its wings, and is pulled back each time: only the first landing has a fall behind it.
        m.setDeltaMovement(v.x * 0.6, Math.min(0, v.y), v.z * 0.6);
        FROM.remove(m);
        double hard = from - m.getY() - SlingConfig.weightCrashFree();
        if (hard > 0) m.hurt(m.damageSources().flyIntoWall(), (float) (hard * SlingConfig.weightCrashDamage())); // not fall damage: most flyers are immune to that
    }

    private static boolean floats(Entity e) {
        return e instanceof Mob m && m.hasEffect(ModMaterials.FLOATING) && !boss(m);
    }

    public static void onKnockBack(LivingKnockBackEvent e) {
        if (floats(e.getEntity())) e.setStrength((float) (e.getStrength() * SlingConfig.floatingKnockback()));
    }

    public static void onBlast(ExplosionKnockbackEvent e) {
        if (floats(e.getAffectedEntity())) e.setKnockbackVelocity(e.getKnockbackVelocity().scale(SlingConfig.floatingKnockback()));
    }
}
