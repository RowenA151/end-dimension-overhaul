package io.github.rowena151.endoverhaul.puffwisp;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Puffwisp (T20, Rowen's "balloon mob"): a translucent pale-violet gas sac with trailing tendrils that drifts slowly
 * in the Wastes' and the Shelf's skies and over the Grove's edge. Passive. Everything living within
 * {@code puffwisp.auraRadius} gets Floating (the T9 effect: lower gravity, no fall damage), and whoever holds its lead
 * (a vanilla Lead or a Tether Lead) gets the stronger {@code leashAmplifier}: a steady slow fall while held. Every
 * {@code pulseTicks} it pulses, giving small creatures under it a little lift. It breeds and is fed on Breath Gel, and
 * pops when it dies, dropping a little Breath Gel (loot table).
 * In the sky biomes (docs/22) groups of them drift in a patch of air of their own, most with a giant or two: whatever
 * comes down on a giant's sac is thrown back up ({@link #bounces}), and it pops into much more gel.
 */
public class Puffwisp extends Animal implements FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    /** How long the pop plays before the body is gone (the death clip is 0.3 s). */
    static final int POP_TICKS = 6;

    public Puffwisp(EntityType<? extends Puffwisp> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 6, true) {
            @Override
            public void tick() {
                float was = getYRot();
                super.tick();
                // Vanilla lets a flyer spin round in two ticks. A small one comes about in under a second, a giant in three.
                setYRot(Mth.approachDegrees(was, getYRot(), giant() ? 3 : 12));
            }
        };
        setNoGravity(true);
        var speed = getAttribute(Attributes.FLYING_SPEED);
        if (speed != null) speed.setBaseValue(EndOverhaulConfig.puffwispFlyingSpeed());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.05)
                .add(Attributes.FLYING_SPEED, 0.07).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        // A giant only drifts: a path for a body that size takes the server tens of milliseconds to find.
        goalSelector.addGoal(1, new PanicGoal(this, 2.0) {
            @Override
            public boolean canUse() {
                return !giant() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        // Those that keep no mind of their own (alive/Nature): the sky's giants and shoals.
        goalSelector.addGoal(3, new io.github.rowena151.endoverhaul.alive.antic.SideWatch(this, () -> giant() ? io.github.rowena151.endoverhaul.alive.antic.BrewAntics.GIANT
                : skyHome != null ? io.github.rowena151.endoverhaul.alive.antic.BrewAntics.SMALL : java.util.List.of(), (clip, ticks) -> io.github.rowena151.endoverhaul.alive.antic.Antics.play(this, clip, ticks)));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, this::isFood, false) {
            @Override
            public boolean canUse() {
                return !giant() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new DriftGoal());
    }

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    /** It moves as an Allay does: its move control's speed straight into the air, with air drag (vanilla's flying speed for mobs is a fixed crawl). */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && !isInWater() && !isInLava()) {
            moveRelative(getSpeed(), input);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.91F));
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---- the sky's drifts and giants (docs/22) ----

    @Nullable
    private io.github.rowena151.endoverhaul.skylife.SkyHome skyHome;

    /** Keeps its drifting inside {@code home}, a patch of open sky. */
    public void setSkyHome(io.github.rowena151.endoverhaul.skylife.SkyHome home) {
        skyHome = home;
    }

    @Nullable
    public io.github.rowena151.endoverhaul.skylife.SkyHome skyHome() {
        return skyHome;
    }

    /** Makes it a giant, {@code scale} times a plain one's size. */
    public void makeGiant(double scale) {
        var size = getAttribute(Attributes.SCALE);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (size == null || hp == null) return;
        size.setBaseValue(scale);
        hp.setBaseValue(io.github.rowena151.endoverhaul.config.SkyFlyersConfig.giantHealth());
        setHealth(getMaxHealth());
        refreshDimensions();
    }

    /** Whether it is one of the sky's giants (both sides: its size is a synced attribute). */
    public boolean giant() {
        return getScale() >= 2.0F;
    }

    /** A giant's tendrils trail far below its hit box: they stay in sight when the rest of it is above the view. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        var box = super.getBoundingBoxForCulling();
        return giant() ? box.inflate(0.3 * getScale()).expandTowards(0, -0.4 * getScale(), 0) : box;
    }

    /** Whether {@code e} is coming down on this giant's sac: over its middle, falling or still, and not sneaking to sink through; or gliding into it, from any side. */
    public boolean bounces(Entity e) {
        if (!giant() || !isAlive() || e == this || isFlyer(e) || e.isPassenger() || e.noPhysics || e.isSpectator() || e.isShiftKeyDown()) return false;
        if (e instanceof Player p && p.getAbilities().flying) return false;
        net.minecraft.world.phys.AABB b = getBoundingBox(), o = e.getBoundingBox();
        // The server does not simulate a player: what it knows of their speed is how they last moved.
        double up = e instanceof net.minecraft.server.level.ServerPlayer p ? p.getKnownMovement().y : e.getDeltaMovement().y;
        if (gliding(e)) return io.github.rowena151.endoverhaul.config.SkyFlyersConfig.glideBounce() > 0 && up < io.github.rowena151.endoverhaul.config.SkyFlyersConfig.glideBounce() * 0.5
                && b.setMinY(b.minY + b.getYsize() * 0.35).intersects(o);
        if (up > 0.05 || io.github.rowena151.endoverhaul.config.SkyFlyersConfig.bounce() <= 0) return false;
        return o.minY <= b.maxY + 0.1 && o.minY >= b.maxY - Math.max(1.5, b.getYsize() * 0.4) && o.maxX > b.minX && o.minX < b.maxX && o.maxZ > b.minZ && o.minZ < b.maxZ;
    }

    /** What holds itself up in the air is not thrown. */
    private static boolean isFlyer(Entity e) {
        return e.isNoGravity() || e instanceof FlyingAnimal || e instanceof io.github.rowena151.endoverhaul.entity.Wyrm
                || e instanceof net.minecraft.world.entity.FlyingMob || e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon;
    }

    private static boolean gliding(Entity e) {
        return e instanceof net.minecraft.world.entity.LivingEntity l && l.isFallFlying();
    }

    /** The throw {@code e} gets off its sac: up, keeping its way on; a glider at a good speed the way they look, so they fly on from it. */
    public static Vec3 thrown(Entity e) {
        Vec3 v = e.getDeltaMovement();
        if (gliding(e)) {
            double speed = Math.max(v.horizontalDistance(), io.github.rowena151.endoverhaul.config.SkyFlyersConfig.glideBounceSpeed());
            Vec3 way = Vec3.directionFromRotation(0, e.getYRot()).scale(speed);
            return new Vec3(way.x, io.github.rowena151.endoverhaul.config.SkyFlyersConfig.glideBounce(), way.z);
        }
        return new Vec3(v.x, io.github.rowena151.endoverhaul.config.SkyFlyersConfig.bounce(), v.z);
    }

    /**
     * Server: throws every other thing that lands on it and spares them all the fall. A player with the mod is thrown by
     * their own client (skylife/Slipstream), which moves them. Public for tests.
     */
    public void bounceAll() {
        if (!giant()) return;
        for (Entity e : level().getEntities(this, getBoundingBox().inflate(0.2), this::bounces)) {
            e.resetFallDistance();
            if (!(e instanceof Player)) {
                e.setDeltaMovement(thrown(e));
                e.hasImpulse = true;
            }
            if (tickCount - lastBounce < 8) continue;
            lastBounce = tickCount;
            triggerAnim(Anims.ACTION, "giant_bounce");
            playSound(ModSounds.PUFFWISP_PULSE.get(), 1.4F, 0.6F);
        }
    }

    private int lastBounce;

    /** A dragon came at what hides among its tendrils: it swells and lights. */
    public void stirred() {
        triggerAnim(Anims.ACTION, "giant_flare");
        playSound(ModSounds.PUFFWISP_PULSE.get(), 2.0F, 0.5F);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        int gel = io.github.rowena151.endoverhaul.config.SkyFlyersConfig.giantGel();
        if (giant() && gel > 0) spawnAtLocation(new ItemStack(ModMaterials.BREATH_GEL.get(), gel));
    }

    /** What a giant pops into hangs in the air where it was: it lives over the open sky. */
    @Nullable
    @Override
    public ItemEntity spawnAtLocation(ItemStack stack, float up) {
        ItemEntity item = super.spawnAtLocation(stack, up);
        if (item != null && giant()) {
            item.setNoGravity(true);
            item.setDeltaMovement(item.getDeltaMovement().multiply(0.6, 0, 0.6));
        }
        return item;
    }

    @Override
    public boolean canBeLeashed() {
        return super.canBeLeashed() && !giant();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (skyHome != null) tag.put("SkyHome", skyHome.save());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SkyHome")) skyHome = io.github.rowena151.endoverhaul.skylife.SkyHome.load(tag.getCompound("SkyHome"));
    }

    // ---- what it does ----

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        if ((tickCount + getId()) % 10 == 0) aura();
        if (giant()) bounceAll();
        int pulse = EndOverhaulConfig.puffwispPulseTicks();
        if ((tickCount + getId()) % pulse == 0) pulse();
        // On a player's lead it rides a little above its holder's head, so the line pulls upward.
        if (getLeashHolder() instanceof Player p && !isNoAi()) {
            Vec3 want = p.position().add(0, p.getBbHeight() + 1.5, 0);
            if (want.distanceToSqr(position()) > 1.0) moveControl.setWantedPosition(want.x, want.y, want.z, 1.6);
        }
    }

    /** Floating for every living thing in range, and the stronger one for whoever holds its lead. Public for tests. */
    public void aura() {
        double r = EndOverhaulConfig.puffwispAuraRadius() + (giant() ? getBbWidth() / 2 : 0);
        int ticks = EndOverhaulConfig.puffwispAuraTicks();
        Entity holder = getLeashHolder();
        if (r > 0) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e != this && !(e instanceof Puffwisp) && e.isAlive()
                    && !e.isSpectator() && (giant() || e.distanceToSqr(this) <= r * r))) {
                if (e == holder) continue;
                e.addEffect(new MobEffectInstance(ModMaterials.FLOATING, ticks, EndOverhaulConfig.puffwispAuraAmplifier(), true, false, true));
            }
        }
        if (holder instanceof net.minecraft.server.level.ServerPlayer sp) io.github.rowena151.endoverhaul.ModAdvancements.moment(sp, io.github.rowena151.endoverhaul.advancement.Moment.LIGHTER_THAN_AIR);
        if (holder instanceof LivingEntity l && l.isAlive())
            l.addEffect(new MobEffectInstance(ModMaterials.FLOATING, ticks, EndOverhaulConfig.puffwispLeashAmplifier(), true, false, true));
    }

    /** Small creatures in range (not players) get a little lift. Returns how many. Public for tests. */
    public int pulse() {
        double r = EndOverhaulConfig.puffwispAuraRadius(), w = EndOverhaulConfig.puffwispLiftMaxWidth(), lift = EndOverhaulConfig.puffwispLiftSpeed();
        int n = 0;
        // Creatures only (Mob): not players, armour stands or markers.
        for (Mob e : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r), e -> e != this && !(e instanceof Puffwisp) && e.isAlive() && e.getBbWidth() <= w && e.distanceToSqr(this) <= r * r && !e.isPassenger())) {
            e.push(0, lift, 0);
            e.hurtMarked = true;
            e.resetFallDistance();
            n++;
        }
        if (n > 0) {
            triggerAnim(Anims.ACTION, "pulse");
            playSound(ModSounds.PUFFWISP_PULSE.get(), 0.6F, 0.9F + random.nextFloat() * 0.3F);
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 6, 0.4, 0.2, 0.4, 0.01);
        }
        return n;
    }

    /** The End Rod it roosts about (2026-12-16): its drifts stay near the rod's light. Not saved: found again on its next drift. */
    @Nullable
    private BlockPos roost;

    @Nullable
    public BlockPos roost() {
        return roost;
    }

    private long lastRoostLook = Long.MIN_VALUE;

    /**
     * Keeps its rod while it stands, else (at most every {@code puffwispRoostCheckTicks}) looks for one within
     * {@code endRods.puffwispLureRange} sideways and {@code puffwispLureDepth} below (it cruises well over the ground).
     * Public for tests.
     */
    public void checkRoost() {
        int range = EndOverhaulConfig.rodPuffwispLureRange();
        if (range <= 0 || giant()) { // a giant would lie on whatever the rod stands on
            roost = null;
            return;
        }
        if (roost != null && level().getBlockState(roost).is(net.minecraft.world.level.block.Blocks.END_ROD)) return;
        roost = null;
        long now = level().getGameTime();
        if (lastRoostLook != Long.MIN_VALUE && now - lastRoostLook < EndOverhaulConfig.rodPuffwispRoostCheckTicks()) return;
        lastRoostLook = now;
        roost = io.github.rowena151.endoverhaul.lift.EndRodUses.nearestRod(level(), blockPosition(), range, EndOverhaulConfig.rodPuffwispLureDepth(), range / 2 + 1);
    }

    /** A drift target about its roost: within {@code puffwispRoostRadius} sideways, 1.5 to {@code puffwispRoostHeight} over the rod. */
    public Vec3 roostTarget(BlockPos rod) {
        double r = EndOverhaulConfig.rodPuffwispRoostRadius(), hMax = Math.max(1.5, EndOverhaulConfig.rodPuffwispRoostHeight());
        return new Vec3(rod.getX() + 0.5 + (random.nextDouble() * 2 - 1) * r, rod.getY() + 1.5 + random.nextDouble() * (hMax - 1.5),
                rod.getZ() + 0.5 + (random.nextDouble() * 2 - 1) * r);
    }

    /** A slow wander through the sky, keeping between cruiseMin and cruiseMax above whatever ground is under it. */
    private class DriftGoal extends Goal {
        private int ticks;
        private Vec3 target = Vec3.ZERO;

        DriftGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !isLeashed() && !isVehicle() && random.nextInt(40) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !isLeashed() && !isVehicle() && target.distanceToSqr(position()) > 1.0;
        }

        @Override
        public void start() {
            ticks = 400;
            checkRoost();
            if (roost != null) {
                target = roostTarget(roost);
                return;
            }
            if (skyHome != null) {
                double a = random.nextDouble() * Math.PI * 2, out = Math.sqrt(random.nextDouble()) * skyHome.radius();
                target = new Vec3(skyHome.x() + Math.cos(a) * out, skyHome.y() + (random.nextDouble() * 2 - 1) * skyHome.height(), skyHome.z() + Math.sin(a) * out);
                return;
            }
            int roam = EndOverhaulConfig.puffwispRoam();
            double x = getX() + (random.nextDouble() * 2 - 1) * roam, z = getZ() + (random.nextDouble() * 2 - 1) * roam;
            double y = cruiseY(level(), Mth.floor(x), Mth.floor(z), getY(), random.nextDouble());
            target = new Vec3(x, y, z);
            ticks = 400;
        }

        @Override
        public void tick() {
            ticks--;
            // The flying move control drops its wanted spot after each step, so it is set again every tick.
            moveControl.setWantedPosition(target.x, target.y, target.z, 1.0);
        }
    }

    /**
     * A drifting height at (x, z): between cruiseMin and cruiseMax over the ground there (u picks where), or, over open
     * void or tears with nothing below, within a few blocks of {@code now}.
     */
    public static double cruiseY(Level level, int x, int z, double now, double u) {
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        // Up in the sky layer (a calf born there, one from an egg) it keeps its height: the ground is far below.
        if (level.dimension() == Level.END && now > io.github.rowena151.endoverhaul.config.SkyConfig.veilBottom() + 40) return now + (u * 2 - 1) * 3;
        int lo = EndOverhaulConfig.puffwispCruiseMin(), hi = Math.max(lo, EndOverhaulConfig.puffwispCruiseMax());
        // Over the void, or over the void-tear sea (or any fluid), it keeps near its own height.
        if (ground <= level.getMinBuildHeight() + 1 || !level.getFluidState(new BlockPos(x, ground - 1, z)).isEmpty()) return now + (u * 2 - 1) * 3;
        return Math.min(level.getMaxBuildHeight() - 2, ground + lo + u * (hi - lo));
    }

    // ---- breeding and feeding ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModMaterials.BREATH_GEL.get());
    }

    @Override
    public boolean canFallInLove() {
        return !giant() && super.canFallInLove() && level().getEntitiesOfClass(Puffwisp.class, getBoundingBox().inflate(48)).size() < EndOverhaulConfig.puffwispBreedCap();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Puffwisp child = ModPuffwisps.PUFFWISP.get().create(level);
        if (child != null) {
            child.setPersistenceRequired();
            child.skyHome = skyHome;
        }
        return child;
    }

    @Override
    public void setInLove(@Nullable Player player) {
        super.setInLove(player);
        if (!level().isClientSide) triggerAnim(Anims.ACTION, "breed");
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true; // it drifts in the open sky: no light or ground rule
    }

    /** Up in the sky it is far above the players below: no chance despawn within 128 blocks, only past it. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 128 * 128;
    }

    /** One a player has fed stays. */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        boolean food = isFood(player.getItemInHand(hand));
        var r = super.mobInteract(player, hand);
        if (food && r.consumesAction() && !level().isClientSide) setPersistenceRequired();
        return r;
    }

    /** On a lead it keeps its own place above the holder's head, not the leash's spot by their feet. */
    @Override
    protected boolean shouldStayCloseToLeashHolder() {
        return false;
    }

    // ---- body ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) triggerAnim(Anims.ACTION, "hurt");
        return hit;
    }

    /** It pops: the body goes after the short pop clip, not vanilla's 20-tick topple. */
    @Override
    protected void tickDeath() {
        ++deathTime;
        if (deathTime == 1 && level() instanceof ServerLevel sl) {
            double w = 0.3 * getScale();
            int n = giant() ? 8 : 1;
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.6), getZ(), 12 * n, w, w, w, 0.05 * n);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.6), getZ(), 8 * n, w, w, w, 0.08);
        }
        if (deathTime >= POP_TICKS && !level().isClientSide() && !isRemoved()) remove(RemovalReason.KILLED);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.PUFFWISP_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.PUFFWISP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.PUFFWISP_POP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "puffwisp";
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_pulse", "idle_curl", "idle_twirl", "idle_stretch", "idle_sink", "idle_shake", "idle_twitch");
    private static final RawAnimation DRIFT = Anims.loop(MODEL, "drift");
    /** A giant is five to nine times the size, and everything about it as much slower: clips of its own. */
    private static final Anims.Idles GIANT_IDLES = Anims.idles(MODEL, "giant_idle", "giant_unfurl", "giant_roll", "giant_flare", "giant_gather", "giant_lie_over");
    private static final RawAnimation GIANT_DRIFT = Anims.loop(MODEL, "giant_drift");
    private static final RawAnimation TETHERED = Anims.loop(MODEL, "tethered");
    private static final RawAnimation POP = Anims.hold(MODEL, "pop");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Resting: one of its idles. Active: on a lead it is pulled taut; moving, it swims like a jellyfish, a stroke of
        // the sac at a time, as fast as it goes (the drift made for ~1.5 blocks/s).
        controllers.add(Anims.gaitController(this, "base", 6, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(pose == DRIFT ? Anims.gait(this, 1.5, 0.6F, 1.6F) : pose == GIANT_DRIFT ? Anims.gait(this, 1.5, 0.8F, 1.3F) : 1.0F);
            state.getController().transitionLength(giant() ? 20 : 6);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.moods(this, MODEL, true, Puffwisp::isLeashed));
        controllers.add(Anims.actions(this, MODEL, "pulse", "hurt", "breed", "giant_bounce", "giant_flare"));
    }

    /** Client: the tick it last went faster than 0.5 blocks/s. Its speed comes in steps (a still tick or two between), so it counts as swimming for a while after. */
    private int lastFast = -100;

    private RawAnimation basePose() {
        if (isDeadOrDying()) return POP;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        if (isLeashed()) return TETHERED;
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo, sp = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (sp > 0.025) lastFast = tickCount;
        boolean swimming = tickCount - lastFast < (giant() ? 30 : 10);
        if (giant()) return swimming ? GIANT_DRIFT : GIANT_IDLES.pick(this);
        return swimming ? DRIFT : IDLES.pick(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
