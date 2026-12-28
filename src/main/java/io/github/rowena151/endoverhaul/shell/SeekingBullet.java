package io.github.rowena151.endoverhaul.shell;

import io.github.rowena151.endoverhaul.config.ShellConfig;
import io.github.rowena151.endoverhaul.effect.Grounding;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModShells;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Shulker Bullet shot from a slingshot: it goes after whatever is nearest to where it was aimed, round corners and all, and
 * lifts what it hits. An Enderman steps out of its way as it does for any shot, but this one turns round and comes again.
 * It never goes after its owner, their pets or their team, and passes them by, and it lifts no boss.
 */
public class SeekingBullet extends Projectile {
    @Nullable private LivingEntity aim;
    /** Its speed as it was let go, and how far the sling was drawn. */
    private double speed;
    private float draw = 1;
    private int age;

    public SeekingBullet(EntityType<? extends SeekingBullet> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public SeekingBullet(Level level, float draw) {
        this(ModShells.BULLET.get(), level);
        this.draw = draw;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (age++ == 0) speed = getDeltaMovement().length();
            if (age > ShellConfig.bulletLife()) {
                goOut(level);
                return;
            }
            seek();
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !net.neoforged.neoforge.event.EventHooks.onProjectileImpact(this, hit)) hitTargetOrDeflectSelf(hit);
        if (isRemoved()) return;
        checkInsideBlocks();
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.5F);
        if (level().isClientSide && tickCount > 1) level().addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX() - v.x, getY() - v.y + 0.15, getZ() - v.z, 0, 0, 0);
    }

    private void seek() {
        if (aim != null && !(wanted(aim) && aim.distanceToSqr(this) < net.minecraft.util.Mth.square(ShellConfig.bulletSeekRange() * 1.5))) aim = null;
        if (aim == null && age % 2 == 1) {
            aim = nearestTheAim();
            if (aim != null) playSound(ModSounds.SHULKER_BULLET_SEEK.get(), 0.7F, 1);
        }
        if (aim == null) return;
        Vec3 v = getDeltaMovement(), to = aim.getBoundingBox().getCenter().subtract(position());
        double[] n = Seek.turn(v.x, v.y, v.z, to.x, to.y, to.z, Math.toRadians(ShellConfig.bulletTurn()), speed);
        setDeltaMovement(n[0], n[1], n[2]);
        hasImpulse = true;
    }

    /** Of those in front of it that it can see, the one nearest to its way; one that is no foe must be aimed straight at. */
    @Nullable
    private LivingEntity nearestTheAim() {
        double range = ShellConfig.bulletSeekRange(), cone = Math.toRadians(ShellConfig.bulletSeekAngle()), best = Double.MAX_VALUE;
        if (range <= 0) return null;
        Vec3 v = getDeltaMovement();
        LivingEntity found = null;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), this::wanted)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(position());
            double off = Seek.angle(v.x, v.y, v.z, to.x, to.y, to.z);
            if (to.lengthSqr() > range * range || off > (foe(e) ? cone : Math.min(cone, Math.toRadians(ShellConfig.bulletPeacefulAngle())))) continue;
            double score = (off + 0.02) * (1 + to.length() / range);
            if (score < best && sees(e)) {
                best = score;
                found = e;
            }
        }
        return found;
    }

    /** Whom it goes after without being aimed at: monsters, players, and whatever is after its shooter. A creature somebody named or leads is none. */
    private boolean foe(LivingEntity e) {
        if (e instanceof Mob m && io.github.rowena151.endoverhaul.fray.Strays.kept(m)) return false;
        return e instanceof Enemy || e instanceof Player || e instanceof Mob m && getOwner() != null && m.getTarget() == getOwner();
    }

    private boolean sees(Entity e) {
        return level().clip(new ClipContext(position(), e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean wanted(LivingEntity e) {
        if (!e.isAlive() || e.isInvulnerable() || !e.canBeHitByProjectile() || e instanceof ArmorStand || friend(e)) return false;
        return !(e instanceof Player p) || getOwner() == null || getOwner() instanceof Player shooter && !p.isCreative() && shooter.canHarmPlayer(p);
    }

    /** Its shooter, their pets, their mount, their team: it neither seeks nor hits them. */
    private boolean friend(Entity e) {
        Entity by = getOwner();
        return by != null && (e == by || by.isAlliedTo(e) || by.isPassengerOfSameVehicle(e) || e instanceof OwnableEntity o && by.getUUID().equals(o.getOwnerUUID())
                || e instanceof io.github.rowena151.endoverhaul.city.CityKin k && by.getUUID().equals(k.friend()) || e instanceof io.github.rowena151.endoverhaul.rasp.Rasp r && by.getUUID().equals(r.friend()));
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !friend(e);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Entity e = hit.getEntity();
        Vec3 was = e.position();
        boolean hurt = e.hurt(damageSources().thrown(this, getOwner()), (float) (ShellConfig.bulletDamage() * draw));
        if (!hurt && e instanceof EnderMan m && !(m instanceof Peeled) && m.position().distanceToSqr(was) > 1) {
            aim = m;
            return;
        }
        if (e instanceof LivingEntity l && !Grounding.boss(l) && (hurt || ShellConfig.bulletDamage() <= 0) && ShellConfig.bulletLiftTicks() > 0)
            l.addEffect(new MobEffectInstance(MobEffects.LEVITATION, ShellConfig.bulletLiftTicks(), ShellConfig.bulletLiftLevel() - 1), getEffectSource());
        playSound(ModSounds.SHULKER_BULLET_HIT.get(), 1, 0.95F + random.nextFloat() * 0.1F);
        burst(level);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) goOut(level);
    }

    private void goOut(ServerLevel level) {
        playSound(ModSounds.SHULKER_BULLET_BREAK.get(), 0.8F, 0.95F + random.nextFloat() * 0.1F);
        burst(level);
    }

    private void burst(ServerLevel level) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModShells.SHULKER_BULLET.get())), getX(), getY() + 0.15, getZ(), 8, 0.1, 0.1, 0.1, 0.08);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.15, getZ(), 6, 0.1, 0.1, 0.1, 0.06);
        discard();
    }

    /** As a Shulker's own, it can be knocked out of the air. */
    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (level() instanceof ServerLevel level && !isRemoved() && source.getEntity() != getOwner()) goOut(level);
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384;
    }

    @Override
    public float getLightLevelDependentMagicValue() {
        return 1;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Draw", draw);
        tag.putDouble("Speed", speed);
        tag.putInt("Age", age);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Draw")) draw = tag.getFloat("Draw");
        speed = tag.getDouble("Speed");
        age = tag.getInt("Age");
    }
}
