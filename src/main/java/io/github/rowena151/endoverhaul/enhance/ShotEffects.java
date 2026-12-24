package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** What enhancements do to a shot: on its way, on a wall and on whoever it hits. The drops of what it kills are {@link HeldEffects}'. */
public final class ShotEffects {
    private ShotEffects() {}

    /** On a hanging shot: how fast it was going, and when it was left there. */
    private static final String SPEED = "endoverhaul:hung_speed", SINCE = "endoverhaul:hung_since";
    /** On a shot whose weight Drift took: since when it has flown straight. */
    private static final String STRAIGHT = "endoverhaul:straight_since";
    /** On every arrow of a volley that went together: they land in the same moment, and each of them counts. */
    private static final String VOLLEY = "endoverhaul:volley";

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ShotEffects::leaves);
        NeoForge.EVENT_BUS.addListener(ShotEffects::ticks);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ShotEffects::lands); // whatever sends it back or stops it comes first
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ShotEffects::volleyLands); // only a hit nobody has called off
        NeoForge.EVENT_BUS.addListener(ShotEffects::hits);
    }

    public static Shot of(net.minecraft.world.entity.Entity e) {
        return e instanceof Projectile ? e.getExistingData(ModEnhance.SHOT).orElse(Shot.NONE) : Shot.NONE;
    }

    /** For a weapon whose shots don't know it (the slingshots): call before the shot goes into the world. */
    public static void mark(Projectile shot, ItemStack weapon, boolean full) {
        Enhancements on = Enhancements.on(weapon);
        if (!on.all().isEmpty() && GearKind.of(weapon) == GearKind.RANGED) set(shot, on, full);
    }

    private static void set(Projectile shot, Enhancements on, boolean full) {
        shot.setData(ModEnhance.SHOT, new Shot(on, full, EnhanceConfig.BOUNCES.ticks(on.level(Enhancement.REBOUND)), false));
    }

    private static void leaves(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || e.loadedFromDisk() || !(e.getEntity() instanceof Projectile shot)) return;
        if (shot instanceof AbstractArrow arrow && !shot.hasData(ModEnhance.SHOT)) {
            ItemStack weapon = arrow.getWeaponItem();
            if (weapon != null && !Enhancements.on(weapon).all().isEmpty() && (arrow instanceof ThrownTrident || GearKind.of(weapon) == GearKind.RANGED))
                set(arrow, Enhancements.on(weapon), arrow.isCritArrow() || arrow instanceof ThrownTrident);
        }
        Shot s = of(shot);
        if (s.on().all().isEmpty() || !(shot.getOwner() instanceof LivingEntity by)) return;
        if (s.on().level(Enhancement.HUSHED) > 0) shot.setSilent(true);
        if (s.on().level(Enhancement.CHAINED) > 0) GearChain.shoot(level, by, shot, EnhanceConfig.REEL.at(s.on().level(Enhancement.CHAINED)));
        int drift = s.on().level(Enhancement.DRIFT);
        if (drift <= 0) return;
        if (EnhanceConfig.STRAIGHT.i() > 0 && !shot.isNoGravity()) {
            shot.setNoGravity(true);
            shot.getPersistentData().putLong(STRAIGHT, level.getGameTime());
        }
        if (!(shot instanceof AbstractArrow arrow) || arrow instanceof ThrownTrident) return;
        if (by.isCrouching()) hang(level, arrow, by, drift);
        else loose(level, by, arrow);
    }

    // ---- Drift: arrows that hang

    private static List<AbstractArrow> hanging(ServerLevel level, LivingEntity by) {
        return level.getEntitiesOfClass(AbstractArrow.class, by.getBoundingBox().inflate(EnhanceConfig.ARROWS_REACH.get()), a -> a.getOwner() == by && of(a).hung()).stream()
                .sorted(Comparator.comparingLong(a -> a.getPersistentData().getLong(SINCE))).toList();
    }

    private static void hang(ServerLevel level, AbstractArrow arrow, LivingEntity by, int drift) {
        List<AbstractArrow> up = hanging(level, by);
        for (int i = 0; i <= up.size() - EnhanceConfig.ARROWS.ticks(drift); i++) drop(up.get(i)); // the oldest makes room
        Vec3 v = arrow.getDeltaMovement(), ahead = v.normalize();
        // a little off to the side of the last, or they would all hang in one spot
        double turn = up.size() * 2.4;
        Vec3 side = ahead.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 to = arrow.position().add(ahead.scale(1.6)).add(side.scale(Math.cos(turn) * 0.16 * up.size())).add(0, Math.abs(Math.sin(turn)) * 0.14 * up.size(), 0);
        var wall = level.clip(new ClipContext(arrow.position(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow));
        if (wall.getType() == HitResult.Type.MISS) arrow.setPos(to);
        arrow.getPersistentData().putDouble(SPEED, v.length());
        arrow.getPersistentData().putLong(SINCE, level.getGameTime());
        point(arrow, ahead);
        arrow.setDeltaMovement(Vec3.ZERO);
        arrow.setData(ModEnhance.SHOT, of(arrow).hang(true));
        level.sendParticles(ModWeather.VOID_SPARK.get(), arrow.getX(), arrow.getY(), arrow.getZ(), 4, 0.1, 0.1, 0.1, 0.01);
        level.playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(), ModSounds.ENHANCE_HANG.get(), SoundSource.PLAYERS, 0.6F, 1.0F + up.size() * 0.08F);
    }

    private static void point(Projectile p, Vec3 dir) {
        p.setYRot((float) (Mth.atan2(dir.x, dir.z) * Mth.RAD_TO_DEG));
        p.setXRot((float) (Mth.atan2(dir.y, dir.horizontalDistance()) * Mth.RAD_TO_DEG));
        p.yRotO = p.getYRot();
        p.xRotO = p.getXRot();
    }

    /** Every arrow {@code by} left hanging goes to what they are looking at, along with {@code shot}. */
    private static void loose(ServerLevel level, LivingEntity by, AbstractArrow shot) {
        Vec3 way = shot.getDeltaMovement();
        List<AbstractArrow> up = hanging(level, by);
        if (up.isEmpty()) return;
        shot.getPersistentData().putBoolean(VOLLEY, true);
        Vec3 eye = by.getEyePosition(), far = eye.add(way.normalize().scale(EnhanceConfig.ARROWS_REACH.get()));
        HitResult seen = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level, by, eye, far, by.getBoundingBox().expandTowards(far.subtract(eye)).inflate(1),
                t -> t instanceof LivingEntity && t.isPickable() && !t.isSpectator(), 0.5F);
        if (seen == null) seen = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        // the middle of a creature, not the point of its skin the eye met
        Vec3 aim = seen instanceof net.minecraft.world.phys.EntityHitResult t ? t.getEntity().getBoundingBox().getCenter() : seen.getLocation();
        for (AbstractArrow a : up) {
            Vec3 to = aim.subtract(a.position());
            Vec3 dir = to.lengthSqr() < 1 ? way.normalize() : to.normalize();
            a.setData(ModEnhance.SHOT, of(a).hang(false));
            a.getPersistentData().putBoolean(VOLLEY, true);
            a.setDeltaMovement(dir.scale(Math.max(0.5, a.getPersistentData().getDouble(SPEED))));
            point(a, dir);
            a.hasImpulse = true;
            a.getPersistentData().putLong(STRAIGHT, level.getGameTime());
        }
        level.playSound(null, by.getX(), by.getY(), by.getZ(), ModSounds.ENHANCE_LOOSE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    private static void drop(AbstractArrow a) {
        a.setData(ModEnhance.SHOT, of(a).hang(false));
        a.setNoGravity(false);
    }

    private static void ticks(EntityTickEvent.Pre e) {
        if (!(e.getEntity() instanceof Projectile shot)) return;
        Shot s = of(shot);
        if (s.on().all().isEmpty()) return;
        if (s.hung()) {
            shot.setOldPosAndRot();
            e.setCanceled(true);
            if (shot.level() instanceof ServerLevel level) {
                if (level.getGameTime() - shot.getPersistentData().getLong(SINCE) > EnhanceConfig.ARROW_HANGS.i()) drop((AbstractArrow) shot);
            } else if (shot.level().random.nextInt(6) == 0)
                shot.level().addParticle(ModWeather.VOID_SPARK.get(), shot.getRandomX(0.4), shot.getRandomY(), shot.getRandomZ(0.4), 0, 0.01, 0);
            return;
        }
        if (!(shot.level() instanceof ServerLevel level)) return;
        if (shot.isNoGravity() && shot.getPersistentData().contains(STRAIGHT) && level.getGameTime() - shot.getPersistentData().getLong(STRAIGHT) > EnhanceConfig.STRAIGHT.i())
            shot.setNoGravity(false);
        if (s.on().level(Enhancement.ANCHORED) > 0 && shot instanceof AbstractArrow arrow && !(arrow instanceof ThrownTrident)) comeBack(level, arrow);
    }

    // ---- Anchored: an arrow that missed

    /** Lying in the ground a while, it is back with whoever shot it. */
    private static void comeBack(ServerLevel level, AbstractArrow arrow) {
        if (((io.github.rowena151.endoverhaul.mixin.ArrowGroundAccessor) arrow).endoverhaul$inGroundTime() < EnhanceConfig.RETURN_AFTER.i() || arrow.pickup != AbstractArrow.Pickup.ALLOWED
                || !(arrow.getOwner() instanceof Player p) || p.level() != level || !p.isAlive() || p.distanceTo(arrow) > EnhanceConfig.RETURN_RANGE.get()) return;
        level.sendParticles(ModWeather.VOID_SPARK.get(), arrow.getX(), arrow.getY(), arrow.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
        HeldEffects.give(p, arrow.getPickupItemStackOrigin().copy());
        arrow.discard();
    }

    // ---- on a wall, on somebody

    private static void lands(ProjectileImpactEvent e) {
        if (e.isCanceled() || !(e.getRayTraceResult() instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
        Projectile shot = e.getProjectile();
        Shot s = of(shot);
        if (s.bounces() <= 0) return;
        Vec3 v = shot.getDeltaMovement();
        double keeps = EnhanceConfig.BOUNCE_KEEPS.get();
        if (v.length() * keeps < 0.4) return; // spent: it stays there
        e.setCanceled(true);
        Direction.Axis a = hit.getDirection().getAxis();
        Vec3 out = new Vec3(a == Direction.Axis.X ? -v.x : v.x, a == Direction.Axis.Y ? -v.y : v.y, a == Direction.Axis.Z ? -v.z : v.z).scale(keeps);
        // a shot moves by its whole new speed after this, looking at nothing: put it so that it ends short of the next wall
        Vec3 at = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.08)), to = at.add(out);
        var next = shot.level().clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot));
        if (next.getType() != HitResult.Type.MISS) to = next.getLocation().subtract(out.normalize().scale(Math.min(0.1, at.distanceTo(next.getLocation()))));
        shot.setPos(to.subtract(out));
        shot.setDeltaMovement(out);
        if (!(shot.level() instanceof ServerLevel level)) return;
        shot.setData(ModEnhance.SHOT, s.bounced());
        shot.hasImpulse = true;
        level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), ModSounds.SHIELD_REBOUND.get(), SoundSource.PLAYERS, 0.5F, 1.5F);
    }

    /** The half second after a hit would let only the first of a volley through. */
    private static void volleyLands(LivingIncomingDamageEvent e) {
        if (volley(e.getSource())) e.getEntity().invulnerableTime = 0;
    }

    /** Whether this hit counts even right after another. */
    public static boolean volley(DamageSource source) {
        return source.getDirectEntity() instanceof AbstractArrow a && a.getPersistentData().getBoolean(VOLLEY);
    }

    private static void hits(LivingDamageEvent.Post e) {
        if (e.getNewDamage() <= 0 || !(e.getSource().getDirectEntity() instanceof Projectile shot) || !(shot.level() instanceof ServerLevel level)) return;
        Shot s = of(shot);
        if (s.on().all().isEmpty()) return;
        LivingEntity hit = e.getEntity();
        if (s.on().level(Enhancement.CHAINED) > 0) GearChain.hook(level, shot, hit);
        if (hit == shot.getOwner()) return;
        int pin = s.on().level(Enhancement.PINNED), up = s.on().level(Enhancement.UPFALL), quiet = s.on().level(Enhancement.HUSHED), drift = s.on().level(Enhancement.DRIFT);
        if (pin > 0) Blows.pin(hit, pin);
        if (up > 0 && s.full()) Blows.throwUp(level, hit, EnhanceConfig.THROW_AXE.get(), up);
        else if (drift > 0 && shot instanceof ThrownTrident) Blows.hang(level, hit, drift);
        if (quiet > 0 && shot.getOwner() instanceof LivingEntity by) Unseen.lose(hit, by, EnhanceConfig.UNSEEN_SHOT.ticks(quiet));
    }
}
