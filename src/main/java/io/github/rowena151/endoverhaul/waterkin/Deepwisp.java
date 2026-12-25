package io.github.rowena151.endoverhaul.waterkin;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Deepwisp, the Puffwisp's sister in the water: a wide bell that sinks, open, and clenches to rise. As a giant Puffwisp
 * throws up what lands on it, a Deepwisp throws up what swims over its bell, hard enough to clear the surface (sneak and
 * it lets you be). Under the bell hang five long threads that sting, and Bellfish shelter among them.
 */
public class Deepwisp extends WaterKin {
    private static final String MODEL = "deepwisp";
    private static final RawAnimation DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles SINK = Anims.idles(MODEL, "sink", "sink_gather", "sink_shimmer", "sink_ripple", "sink_stretch");
    /** Entity event: it throws up what is over it; a player's own client moves them. */
    private static final byte THROW = 71;

    private int strokeAt, throwAt, stingAt, rise;
    private double keepY = Double.NaN, course;

    public Deepwisp(EntityType<? extends Deepwisp> type, Level level) {
        super(type, level, MODEL);
        course = random.nextDouble() * Math.PI * 2;
    }

    @Override
    protected double grip() {
        return rise > 0 ? 0.3 : 0.07;
    }

    @Override
    protected Vec3 drive(ServerLevel level) {
        if (!isBaby() && tickCount >= throwAt && tickCount % 2 == 0 && !over().isEmpty()) toss(level);
        if (!isBaby() && tickCount >= stingAt && tickCount % 5 == 0) sting(level);
        if (Double.isNaN(keepY) || random.nextInt(500) == 0) keepY = depth();
        if (random.nextInt(160) == 0) course += random.nextGaussian();
        if (horizontalCollision) course += 1.5;
        // a stroke whenever it has sunk under the height it keeps; frightened, one after the other
        if (tickCount >= strokeAt && (getY() < keepY || scared())) stroke();
        double along = WaterKinConfig.deepwispSpeed();
        Vec3 flat = scared() ? bolt(along * 3).multiply(1, 0, 1) : new Vec3(Math.cos(course) * along, 0, Math.sin(course) * along);
        if (rise > 0) {
            rise--;
            return flat.add(0, WaterKinConfig.deepwispRise(), 0);
        }
        return flat.add(0, -WaterKinConfig.deepwispSink(), 0);
    }

    /** One soft clench of the bell, and up it goes. */
    private void stroke() {
        strokeAt = tickCount + WaterKinConfig.strokeEvery();
        rise = 12;
        triggerAnim(Anims.ACTION, "swim");
    }

    /** A height to keep: its bell under the surface and its threads clear of the rock. */
    private double depth() {
        double top = surface(48), floor = floor(position(), 24);
        double hi = (top < -900 ? getY() + 1 : top) - getBbHeight() - 0.8, lo = Double.isNaN(floor) ? Math.max(hi - 7, bottom() + 1) : floor + 0.6;
        return hi <= lo ? hi : lo + (hi - lo) * (0.35 + 0.6 * random.nextDouble());
    }

    /** Where a lake that hangs over the void ends under it, at most 24 blocks down. */
    private double bottom() {
        var p = blockPosition().mutable();
        for (int i = 0; i < 24 && wet(level(), p); i++) p.move(0, -1, 0);
        return p.getY() + 1;
    }

    /** The water just over its bell. */
    private AABB crown() {
        AABB b = getBoundingBox();
        return new AABB(b.minX - 0.15, b.maxY - 0.35, b.minZ - 0.15, b.maxX + 0.15, b.maxY + 0.7 * getScale(), b.maxZ + 0.15);
    }

    /** Where its threads hang. */
    private AABB threads() {
        AABB b = getBoundingBox();
        return new AABB(b.minX + 0.1, b.minY - 0.1, b.minZ + 0.1, b.maxX - 0.1, b.minY + b.getYsize() * 0.55, b.maxZ - 0.1);
    }

    /** The spot among its threads where a Bellfish hides. */
    Vec3 shelter() {
        return position().add(0, getBbHeight() * 0.2, 0);
    }

    /** Whether it throws {@code e}: something living over its bell, in the water, that isn't sneaking (nor its kin, who know it and could be thrown clear out of the lake). */
    private boolean throwsUp(Entity e) {
        return e instanceof LivingEntity && !(e instanceof WaterKin) && e.isAlive() && e.isInWater() && !e.isSpectator() && !e.isShiftKeyDown() && !e.isPassenger()
                && !(e instanceof Player p && p.getAbilities().flying) && e.getBbWidth() < 1.6F && e.getBoundingBox().minY > getBoundingBox().maxY - 0.5;
    }

    private List<Entity> over() {
        return WaterKinConfig.toss() <= 0 ? List.of() : level().getEntities(this, crown(), this::throwsUp);
    }

    /** One hard clench that throws up whatever is over it. Returns how many. Public for tests. */
    public int toss(ServerLevel level) {
        var up = over();
        if (up.isEmpty()) return 0;
        throwAt = tickCount + WaterKinConfig.tossEvery();
        strokeAt = tickCount + WaterKinConfig.strokeEvery();
        triggerAnim(Anims.ACTION, "clench");
        playSound(ModSounds.DEEPWISP_CLENCH.get(), 1.0F, (0.95F + random.nextFloat() * 0.1F) / getScale());
        level.broadcastEntityEvent(this, THROW);
        for (Entity e : up) {
            e.resetFallDistance();
            if (!(e instanceof Player)) {
                e.setDeltaMovement(thrown(e));
                e.hasImpulse = true;
            }
        }
        // it pays for the throw: down it goes
        setDeltaMovement(getDeltaMovement().add(0, -0.12, 0));
        AABB c = crown();
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), c.minY + 0.3, getZ(), 26, 0.4 * getScale(), 0.2, 0.4 * getScale(), 0.2);
        return up.size();
    }

    static Vec3 thrown(Entity e) {
        Vec3 v = e.getDeltaMovement();
        return new Vec3(v.x, WaterKinConfig.toss(), v.z);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != THROW) {
            super.handleEntityEvent(id);
            return;
        }
        // a player is moved by their own client; a little leeway, since they see it a moment late
        for (Player p : level().getEntitiesOfClass(Player.class, crown().inflate(0.4), Player::isLocalPlayer)) if (throwsUp(p)) p.setDeltaMovement(thrown(p));
    }

    /** Its threads sting what blunders into them: not its own kind, nor the Bellfish that hide there. Returns how many. Public for tests. */
    public int sting(ServerLevel level) {
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, threads(), e -> e != this && e.isAlive() && !e.isSpectator() && !(e instanceof Deepwisp || e instanceof Bellfish))) {
            if (!e.hurt(damageSources().mobAttack(this), (float) WaterKinConfig.stingDamage())) continue;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WaterKinConfig.stingTicks(), 0), this);
            n++;
        }
        if (n > 0) {
            stingAt = tickCount + WaterKinConfig.stingEvery();
            triggerAnim(Anims.ACTION, "sting");
            playSound(ModSounds.DEEPWISP_STING.get(), 0.8F, 0.95F + random.nextFloat() * 0.1F);
        }
        return n;
    }

    /** It has no front: it only turns slowly as it goes. */
    @Override
    protected void face(Vec3 v) {
        setYRot(getYRot() + 0.3F);
        yBodyRot = yHeadRot = getYRot();
        setXRot(0);
    }

    /** Only a small one fits. */
    @Nullable
    @Override
    protected net.minecraft.world.item.Item bucket() {
        return getScale() <= MobUsesConfig.wispBucketSize() + 1e-4 ? super.bucket() : null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void saveToBucketTag(net.minecraft.world.item.ItemStack stack) {
        super.saveToBucketTag(stack);
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, stack, t -> t.putDouble("Size", getScale()));
    }

    @Override
    public void loadFromBucketTag(net.minecraft.nbt.CompoundTag tag) {
        super.loadFromBucketTag(tag);
        var size = getAttribute(Attributes.SCALE);
        // a bucket nobody filled holds one that fits
        if (size != null) size.setBaseValue(tag.contains("Size") ? tag.getDouble("Size") : Math.min(size.getBaseValue(), Math.max(0.8, MobUsesConfig.wispBucketSize())));
    }

    /** No two the same size. */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        var size = getAttribute(Attributes.SCALE);
        if (size != null) size.setBaseValue(0.8 + random.nextDouble() * (WaterKinConfig.deepwispMaxSize() - 0.8));
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.DEEPWISP_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DEEPWISP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DEEPWISP_DEATH.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 8, state -> state.setAndContinue(basePose())));
        controllers.add(Anims.shoalMoods(this, MODEL, w -> false));
        controllers.add(Anims.actions(this, MODEL, "swim", "clench", "sting", "hurt").atOnce("sting"));
    }

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        return tour != null ? Anims.loopOrHold(MODEL, tour) : SINK.pick(this, COAST, 0.4);
    }
}
