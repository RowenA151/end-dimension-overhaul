package io.github.rowena151.endoverhaul.shellless;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Outside a domain a shell stops making sense (bestiary sphere 3): a shulker there loses its aim. Some of its bullets
 * lose their lock as they leave it and fall away instead of homing. Inside a living domain, or in a Heart's zone, and
 * anywhere outside the End, shulkers aim as vanilla's do. Named shulkers keep their aim, so a farm or a pet can opt out.
 */
public final class ShulkerAim {
    private ShulkerAim() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ShulkerAim::onJoin);
    }

    private static void onJoin(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof ShulkerBullet bullet) || !(e.getLevel() instanceof ServerLevel level)) return;
        double chance = EndOverhaulConfig.shulkerMissChance();
        if (chance <= 0 || level.random.nextDouble() >= chance) return;
        if (bullet.getOwner() instanceof Shulker shulker && unsteady(level, shulker)) miss(bullet, level.random);
    }

    /** Whether this shulker shoots wild: in the End, unnamed, outside every living domain and every Heart's zone. */
    public static boolean unsteady(ServerLevel level, Shulker shulker) {
        if (level.dimension() != Level.END || shulker.hasCustomName()) return false;
        return !Domains.isActive(level, shulker.getX(), shulker.getZ()) && !Destabilisation.inHeartZone(level, shulker.position());
    }

    /** The bullet loses its lock: it is flung roughly toward its target, wide, and falls instead of homing. */
    public static void miss(ShulkerBullet bullet, net.minecraft.util.RandomSource random) {
        ShulkerBulletAccessor a = (ShulkerBulletAccessor) bullet;
        net.minecraft.world.entity.Entity target = a.endoverhaul$target();
        net.minecraft.world.phys.Vec3 aim = target == null ? net.minecraft.world.phys.Vec3.ZERO
                : target.position().subtract(bullet.position()).multiply(1, 0, 1);
        if (aim.lengthSqr() < 1.0E-4) aim = new net.minecraft.world.phys.Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5);
        double spread = (random.nextDouble() - 0.5) * 1.6; // up to about 45 degrees off, either way
        aim = aim.normalize().yRot((float) spread).scale(0.25);
        bullet.setDeltaMovement(aim.x, 0.15, aim.z);
        a.endoverhaul$setTarget(null);
        a.endoverhaul$setTargetId(null);
    }
}
