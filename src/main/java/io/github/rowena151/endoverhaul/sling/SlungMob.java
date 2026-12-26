package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.effect.Grounding;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.variant.GaleScutter;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A small creature on its way out of a Pith Slingshot. This is only what carries it: the creature itself rides along, so it
 * looks, sounds and is saved as it always is, and is let off where it hits. A Scutter comes as a ball, bouncing off walls
 * until it bowls somebody over; an Endermite or Silverfish holds on to what it hits ({@link Clinging}); a tiny Tear Cube
 * bursts and soaks; a tiny Slime sticks and slows, a tiny Magma Cube burns; anything else bites its way on from there.
 */
public class SlungMob extends ThrowableProjectile {
    private int bounces;
    /** Where it came off a wall this tick. */
    @Nullable
    private Vec3 bounced;

    public SlungMob(EntityType<? extends SlungMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    // ---- in and out of the pouch ----

    /** Whether {@code p} may put {@code m} in the pouch: small enough, nobody else's, not on a lead, not part of a trial. */
    public static boolean fits(Mob m, Player p) {
        if (!m.isAlive() || !m.getType().is(ModSling.FITS) || m.isLeashed() || m.isPassenger() || m.isVehicle() || m.getTags().contains(TrialCoreBlockEntity.MOB_TAG)
                || m instanceof TearCube c && c.ofDungeon()) return false;
        if (m instanceof OwnableEntity o && o.getOwnerUUID() != null && !o.getOwnerUUID().equals(p.getUUID())) return false;
        return !(m instanceof Slime s) || s.isTiny();
    }

    /** The creature as an item keeps it: all it is, but not where, and not under the same id twice. */
    static CustomData pocket(Mob m) {
        CompoundTag tag = new CompoundTag();
        m.saveAsPassenger(tag);
        for (String k : new String[] {"UUID", "Pos", "Motion", "Rotation", "FallDistance", "OnGround", "PortalCooldown", "Passengers", "leash"}) tag.remove(k);
        return CustomData.of(tag);
    }

    @Nullable
    static Mob unpocket(ServerLevel level, @Nullable CustomData data) {
        if (data == null) return null;
        return EntityType.loadEntityRecursive(data.copyTag(), level, e -> e) instanceof Mob m ? m : null;
    }

    @Nullable
    public static EntityType<?> typeOf(@Nullable CustomData data) {
        return data == null ? null : EntityType.byString(data.copyTag().getString("id")).orElse(null);
    }

    /** What the one in the pouch is called: its Name Tag's name, or else its kind. */
    static Component name(@Nullable CustomData data, @Nullable HolderLookup.Provider registries) {
        EntityType<?> type = typeOf(data);
        if (type == null) return Component.empty();
        String own = data.copyTag().getString("CustomName");
        Component named = null;
        try {
            if (registries != null && !own.isEmpty()) named = Component.Serializer.fromJson(own, registries);
        } catch (RuntimeException unreadable) {
            // written by hand in a command: its kind will do
        }
        return named != null ? named : type.getDescription();
    }

    @Nullable
    static SlungMob shoot(ServerLevel level, Player p, Mob m, float draw, double reach) {
        SlungMob shot = new SlungMob(ModSling.SLUNG_MOB.get(), level);
        shot.setOwner(p);
        shot.setPos(p.getX(), p.getEyeY() - 0.2, p.getZ());
        shot.shootFromRotation(p, p.getXRot(), p.getYRot(), 0.0F, (float) (SlingConfig.mobSpeed() * reach * draw), (float) SlingConfig.spread());
        m.moveTo(shot.getX(), shot.getY(), shot.getZ(), p.getYRot(), 0);
        if (m instanceof Scutter s) s.curl(200);
        io.github.rowena151.endoverhaul.fray.Frays.stir(m, p); // what comes of it is the shooter's doing
        // One after the other: something (a claim, say) may forbid any of the three, and then neither may be left behind.
        if (level.addFreshEntity(shot)) {
            if (m.startRiding(shot, true) && level.addFreshEntity(m)) return shot;
            m.stopRiding();
            shot.discard();
        }
        return null;
    }

    // ---- flight ----

    @Nullable
    private Mob cargo() {
        return getFirstPassenger() instanceof Mob m ? m : null;
    }

    @Override
    public void tick() {
        bounced = null;
        super.tick();
        // The rest of the tick's way would be flown unchecked, through the next wall: it goes on from here next tick.
        if (bounced != null) setPos(bounced);
        if (!level().isClientSide && isAlive() && cargo() == null) discard(); // it died, or got off
    }

    @Override
    protected double getDefaultGravity() {
        // a Gale Scutter's sails hold it straight on its way for a while
        return tickCount < VariantConfig.GALE_SLING.i() && getFirstPassenger() instanceof GaleScutter ? 0 : SlingConfig.mobGravity();
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !hasIndirectPassenger(e);
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().isEmpty();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Mob m = cargo();
        Vec3 v = getDeltaMovement();
        if (m instanceof Scutter && bounces < SlingConfig.scutterBounces() && v.length() > 0.45) {
            // the ball comes off the wall as steep as it hit it, a little slower
            bounces++;
            Direction f = hit.getDirection();
            Vec3 n = Vec3.atLowerCornerOf(f.getNormal());
            bounced = hit.getLocation().add(n.scale(0.3));
            setDeltaMovement(v.subtract(n.scale(2 * v.dot(n))).scale(SlingConfig.scutterBounceKept()));
            hasImpulse = true;
            m.playSound(ModSounds.SCUTTER_CURL.get(), 0.9F, 1.1F);
            return;
        }
        if (m == null) setPos(hit.getLocation().subtract(v.normalize().scale(0.3)));
        else {
            // clear of the face it hit by its own size, or it would be let off half inside the wall
            Direction f = hit.getDirection();
            double out = f == Direction.UP ? 0.02 : f == Direction.DOWN ? m.getBbHeight() + 0.02 : m.getBbWidth() / 2 + 0.02;
            setPos(hit.getLocation().add(Vec3.atLowerCornerOf(f.getNormal()).scale(out)));
            letOff(m, Vec3.ZERO);
            if (m instanceof TearCube c) burst(level, c);
            else if (m instanceof Scutter s) s.curl(20);
        }
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Mob m = cargo();
        if (m == null) return;
        Vec3 v = getDeltaMovement(), way = v.multiply(1, 0, 1).normalize();
        letOff(m, way.scale(-0.2).add(0, 0.25, 0));
        LivingEntity target = hit.getEntity() instanceof LivingEntity l ? l : null;
        if (m instanceof TearCube c) {
            burst(level, c);
            discard();
            return;
        }
        // A monster's own doing, so what it hits turns on it; harmless ones only carry the blow.
        boolean foe = m instanceof Enemy;
        DamageSource blow = damageSources().mobProjectile(this, foe ? m : getOwner() instanceof LivingEntity by ? by : m);
        if (target != null) Clinging.credit(target, getOwner()); // before the blow, which may be its last
        boolean landed = hit.getEntity().hurt(blow, (float) SlingConfig.mobDamage());
        if (landed && target != null) {
            if (Grounding.boss(target)) {
                // it doesn't notice
            } else if (m instanceof Scutter) target.knockback(SlingConfig.scutterKnockback() * Math.min(1, v.length() / SlingConfig.mobSpeed()), -way.x, -way.z);
            else if (m instanceof MagmaCube) target.igniteForTicks(SlingConfig.magmaCubeBurnTicks());
            else if (m instanceof Slime) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SlingConfig.slimeStuckTicks(), SlingConfig.slimeStuckLevel() - 1), m);
            if (foe && target.isAlive()) {
                if (m.canAttack(target)) m.setTarget(target);
                if (m.getType().is(ModSling.CLINGS) && Clinging.hold(m, target, getOwner())) ModAdvancements.moment(getOwner(), Moment.MITE_SLUNG);
            }
        }
        if (m instanceof Scutter s) s.curl(30);
        playSound(ModSounds.SLINGSHOT_HIT.get(), 1.0F, 0.7F);
        discard();
    }

    /** Off at the point of impact, in open air (the carrier never enters a wall). */
    private void letOff(Mob m, Vec3 speed) {
        Vec3 at = position();
        m.stopRiding();
        m.moveTo(at.x, at.y, at.z, m.getYRot(), 0);
        // In a corner, or under a ledge: the nearest place it fits.
        search:
        for (double out = 0.25; !level().noCollision(m) && out <= 1; out += 0.25)
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 1; y >= -1; y--) {
                m.setPos(at.x + x * out, at.y + y * out, at.z + z * out);
                if (level().noCollision(m)) break search;
                m.setPos(at);
            }
        m.setDeltaMovement(speed);
        m.resetFallDistance();
    }

    /** All over whoever stands there: water hurts Endermen and Blazes, and puts fires out. */
    private void burst(ServerLevel level, TearCube c) {
        double r = SlingConfig.tearCubeSoak();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, r / 2, r), e -> e != c && e.isAlive())) {
            if (e.distanceToSqr(this) > r * r) continue;
            if (e.isSensitiveToWater()) {
                Clinging.credit(e, getOwner());
                e.hurt(damageSources().indirectMagic(this, getOwner()), (float) SlingConfig.tearCubeSoakDamage());
            }
            if (e.isOnFire()) e.extinguishFire();
        }
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.3, getZ(), 60, r / 3, 0.3, r / 3, 0.2);
        level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.3, getZ(), 12, r / 4, 0.2, r / 4, 0.1);
        playSound(ModSounds.SPORE_CLUMP_SQUASH.get(), 1.0F, 0.7F);
        c.kill(); // gives back any liquid it held, and drops what a tiny one drops
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Bounces", bounces);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bounces = tag.getInt("Bounces");
    }
}
