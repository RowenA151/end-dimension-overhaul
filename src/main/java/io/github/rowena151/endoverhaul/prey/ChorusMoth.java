package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.CocoonConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.family.FamilyGoal;
import io.github.rowena151.endoverhaul.family.Member;
import io.github.rowena151.endoverhaul.moth.MothCocoonBlock;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Chorus Moth (2026-12-17): a pale moth with dusky-violet wings that flutters low through the Chorus Grove. It
 * settles on chorus flowers to rest (or on an End Rod's tip, drawn to its light), and a rest on a chorus flower may
 * make the flower grow a step. The First catch it while it rests. Two hits kill it; it leaves a little XP and now and
 * then a pinch of Moth Dust ({@link MothDustItem}).
 *
 * <p>Fed {@code cocoon.meals} Stabilised Chorus Fruit by hand (tag {@link #FOOD}) it swells, finds a wall and turns into a
 * {@link MothCocoonBlock Moth Cocoon}, which opens on an Elytra (Rowen 2026-12-22).
 *
 * <p>Clips (scripts/models/chorus_moth_anims.py): fly, drift and hover in the air by its speed, take_off and land
 * around a rest, rest with five idle variations, and one-shots on the action controller: startle (a player comes
 * close while it rests), dust_puff (a rest grew the flower), hurt; death as it spirals down.
 */
public class ChorusMoth extends PathfinderMob implements FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity, EndPrey, Member {
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(ChorusMoth.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MEALS = SynchedEntityData.defineId(ChorusMoth.class, EntityDataSerializers.INT);
    /** What it eats from a hand on its way to a cocoon. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FOOD = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("moth_food"));

    public ChorusMoth(EntityType<? extends ChorusMoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.16)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(RESTING, false);
        b.define(MEALS, 0);
        b.define(BABY, false);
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
        goalSelector.addGoal(0, new PanicGoal(this, 1.6));
        goalSelector.addGoal(1, new CocoonGoal()); // before MothLight's 2, so a full one can be led to a wall
        goalSelector.addGoal(1, new FamilyGoal(this, 1.2) {
            @Override
            public void start() {
                setResting(false);
                super.start();
            }
        });
        goalSelector.addGoal(2, new io.github.rowena151.endoverhaul.under.MothFlights.FlightGoal(this));
        goalSelector.addGoal(3, new SettleGoal());
        goalSelector.addGoal(5, new FlutterGoal());
    }

    /** It flies (constructor setup is lost to /summon NBT, so the getter says so). */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    /** It moves as the Puffwisp does: its move control's speed straight into the air, with air drag. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && !isInWater() && !isInLava()) {
            if (isDeadOrDying()) setDeltaMovement(getDeltaMovement().add(0, -0.03, 0)); // a dead moth spirals down
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85F));
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    /** It has no walk to swing, and drifting about must not count as walking off from what it plays ({@link Anims#moods}). */
    @Override
    protected void updateWalkAnimation(float partialTick) {}

    @Override
    public boolean isFlying() {
        return !resting();
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---- young ones ----

    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(ChorusMoth.class, EntityDataSerializers.BOOLEAN);
    /** What two of them are fed to have a young one; {@link #FOOD} is for a cocoon. */
    public static final TagKey<Item> BREEDS_ON = TagKey.create(Registries.ITEM, EndOverhaul.id("chorus_moth_breeding_food"));
    private final Family family = new Family(this, BABY, BREEDS_ON);

    @Override
    public Family family() {
        return family;
    }

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean young) {
        family.setBaby(young);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BABY.equals(key)) refreshDimensions();
    }

    /** One that is on its way to a cocoon has other things on its mind. */
    @Override
    public boolean courts() {
        return !full();
    }

    @Override
    public String unwilling() {
        return "full";
    }

    // ---- resting on flowers ----

    public boolean resting() {
        return entityData.get(RESTING);
    }

    /** It weighs nothing: at rest on somebody it doesn't push them along, nor they it. */
    @Override
    public boolean isPushable() {
        return !resting() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (!resting()) super.pushEntities();
    }

    public void setResting(boolean r) {
        entityData.set(RESTING, r);
        if (r) setDeltaMovement(Vec3.ZERO);
    }

    /** Asleep on its perch. */
    public boolean sleeping() {
        return getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING;
    }

    /** Which tick of its visit to somebody it got there, or -1 ({@code alive.antic}). */
    public int cameAt = -1;

    /** In the air it goes to {@code spot} and hangs there, its face to {@code to}; whether it is there. Asked every tick, after its own goals. */
    public boolean hangAt(Vec3 spot, double speed, Vec3 to) {
        if (resting()) return false;
        Vec3 off = spot.subtract(position());
        if (off.lengthSqr() > 0.5) {
            moveControl.setWantedPosition(spot.x, spot.y, spot.z, speed);
            return false;
        }
        moveControl.setWantedPosition(getX(), getY(), getZ(), 0); // or it would turn about at every breath of air
        setDeltaMovement(getDeltaMovement().scale(0.6).add(off.scale(0.12)));
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 25));
        yBodyRot = yHeadRot = getYRot();
        return true;
    }

    private int frightAt = -FRIGHT;
    /** Ticks a frightened one stays off every perch. */
    private static final int FRIGHT = 100;

    /** Off its perch and up, away from {@code from}. */
    public void takeFright(Vec3 from) {
        frightAt = tickCount;
        setResting(false);
        Vec3 away = position().subtract(from).multiply(1, 0, 1).normalize();
        setDeltaMovement(away.x * 0.25, 0.4, away.z * 0.25);
        triggerAnim(Anims.ACTION, "startle");
    }

    @Override
    public boolean huntable() {
        return resting() && !fed(); // the First leave a moth someone is tending alone
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide) {
            setResting(false);
            if (isAlive()) triggerAnim(Anims.ACTION, "hurt");
        }
        return hit;
    }

    /** A bloom a moth rests on: a plain chorus flower, or a pith tree's plain fronds in bloom (which it cannot pollinate). */
    private static boolean flower(BlockState s) {
        return s.is(Blocks.CHORUS_FLOWER) || s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock
                && s.getValue(io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock.BLOOM)
                && s.getValue(io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock.TYPE) == io.github.rowena151.endoverhaul.chorus.ChorusType.PLAIN;
    }

    /** Crops, stems and berry bushes a moth looks after by night, as bees do by day. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> TENDS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("moth_tends"));

    /** What {@code s} grows into next under a moth, or null if it is no crop of the {@link #TENDS} tag or is full grown. */
    @Nullable
    private static BlockState grown(BlockState s) {
        if (!s.is(TENDS)) return null;
        if (s.getBlock() instanceof net.minecraft.world.level.block.CropBlock c) return c.isMaxAge(s) ? null : c.getStateForAge(c.getAge(s) + 1);
        if (!(s.getBlock() instanceof net.minecraft.world.level.block.StemBlock || s.getBlock() instanceof net.minecraft.world.level.block.SweetBerryBushBlock
                || s.getBlock() instanceof net.minecraft.world.level.block.NetherWartBlock)) return null; // a Pitcher Crop is two blocks high: a step is more than its age
        for (var p : s.getProperties()) if (p.getName().equals("age") && p instanceof net.minecraft.world.level.block.state.properties.IntegerProperty age) {
            int most = java.util.Collections.max(age.getPossibleValues()), now = s.getValue(age);
            return now < most ? s.setValue(age, now + 1) : null;
        }
        return null;
    }

    /** Whether a moth would settle on {@code s} to tend it now: a crop still growing, by night (or where there is no day). */
    private static boolean tends(Level level, BlockState s) {
        return io.github.rowena151.endoverhaul.config.MobUsesConfig.mothCropChance() > 0 && s.is(TENDS) && !level.isDay() && grown(s) != null;
    }

    /** Where a moth rests: a chorus flower or blooming fronds near {@code from}, else an End Rod near it, else null. Public for tests. */
    @Nullable
    public static BlockPos perchNear(Level level, BlockPos from) {
        return perchNear(level, from, p -> true);
    }

    /** {@link #perchNear(Level, BlockPos)}, only of the perches {@code open} takes. */
    @Nullable
    private static BlockPos perchNear(Level level, BlockPos from, java.util.function.Predicate<BlockPos> open) {
        int r = EndOverhaulConfig.mothFlowerRange();
        if (r <= 0) return null;
        var flower = BlockPos.findClosestMatch(from, r, Math.max(2, r / 2), p -> flower(level.getBlockState(p))
                && level.getBlockState(p.above()).isAir() && open.test(p));
        if (flower.isPresent()) return flower.get().immutable();
        if (!level.isDay()) {
            var crop = BlockPos.findClosestMatch(from, r, Math.max(2, r / 2), p -> tends(level, level.getBlockState(p)) && level.getBlockState(p.above()).isAir() && open.test(p));
            if (crop.isPresent()) return crop.get().immutable();
        }
        return io.github.rowena151.endoverhaul.lift.EndRodUses.nearestRod(level, from, r, r / 2 + 1, r / 2 + 1, open);
    }

    /** Where it stands on a perch. */
    private Vec3 spotOn(BlockPos perch) {
        BlockState s = level().getBlockState(perch);
        double top = s.is(TENDS) ? s.getShape(level(), perch).max(Direction.Axis.Y) : 1; // on the leaves of a young crop, not over them
        return Vec3.atBottomCenterOf(perch).add(0, (top > 0 ? top : 1) + 0.02, 0);
    }

    /** Whether it can fly straight to {@code to}: it steers in a line, and would press against whatever is between. */
    private boolean straightTo(Vec3 to) {
        return lineTo(to).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    private net.minecraft.world.phys.BlockHitResult lineTo(Vec3 to) {
        return level().clip(new net.minecraft.world.level.ClipContext(position().add(0, 0.2, 0), to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this));
    }

    /**
     * Whether it can fly to the top of {@code perch}. From lower down the line meets the perch's own side first: that is
     * open too, since it climbs as it steers and slides up over the edge. From right under it, it could not get round.
     * Public for tests.
     */
    public boolean reaches(BlockPos perch) {
        var hit = lineTo(spotOn(perch));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(perch) && hit.getDirection() != net.minecraft.core.Direction.DOWN;
    }

    /** Whether another moth sits on {@code perch}. */
    private boolean taken(BlockPos perch) {
        return !level().getEntitiesOfClass(ChorusMoth.class, new net.minecraft.world.phys.AABB(perch).expandTowards(0, 1, 0).deflate(0.3, 0, 0.3), m -> m != this && m.resting()).isEmpty();
    }

    /** The perch it would settle on from here: the nearest it can fly to, or null. Public for tests. */
    @Nullable
    public BlockPos perchInReach() {
        return perchNear(level(), blockPosition(), p -> reaches(p) && !taken(p));
    }

    /**
     * Its rest on the flower at {@code flower} begins: now and then the flower grows a step, as a random tick would grow
     * it. Returns whether it did. Public for tests.
     */
    public boolean pollinate(BlockPos flower) {
        if (!(level() instanceof ServerLevel sl)) return false;
        BlockState s = sl.getBlockState(flower);
        if (tends(sl, s)) {
            if (random.nextDouble() >= io.github.rowena151.endoverhaul.config.MobUsesConfig.mothCropChance()) return false;
            sl.setBlockAndUpdate(flower, grown(s));
            sl.levelEvent(2011, flower, 15); // the sparkle of a bee's work
            puffIn = EndOverhaulConfig.mothPuffDelay();
            return true;
        }
        if (!s.is(Blocks.CHORUS_FLOWER) || random.nextDouble() >= EndOverhaulConfig.mothPollinateChance()) return false;
        growFlower(sl, flower, random);
        io.github.rowena151.endoverhaul.under.MothFlights.giveDust(this);
        puffIn = EndOverhaulConfig.mothPuffDelay();
        return true;
    }

    /** One growth step of the chorus flower at {@code pos}, as a random tick would grow it (a moth's rest, Moth Dust). */
    public static void growFlower(ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource r) {
        level.getBlockState(pos).randomTick(level, pos, r);
    }

    /** Flies to a flower (or a rod) and rests on it for a while. */
    private class SettleGoal extends Goal {
        private BlockPos perch;
        private Vec3 spot = Vec3.ZERO;
        private int ticks, rest;

        SettleGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(60) != 0 || tickCount - frightAt < FRIGHT || io.github.rowena151.endoverhaul.alive.Encounters.busy(ChorusMoth.this)
                    || io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(ChorusMoth.this) != null) return false;
            int less = EndOverhaulConfig.mothCaveSettle();
            if (less > 1 && random.nextInt(less) != 0 && io.github.rowena151.endoverhaul.under.MothFlights.hollowAt(level(), blockPosition()) != null) return false;
            perch = perchInReach();
            return perch != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (tickCount - frightAt < FRIGHT || getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 100) return false;
            BlockState s = level().getBlockState(perch);
            if (!flower(s) && !s.is(Blocks.END_ROD) && !s.is(TENDS)) return false;
            return resting() ? rest > 0 : ticks > 0;
        }

        @Override
        public void start() {
            ticks = 200;
            rest = 0;
            spot = spotOn(perch);
        }

        @Override
        public void stop() {
            if (sleeping()) setPose(net.minecraft.world.entity.Pose.STANDING);
            setResting(false);
        }

        @Override
        public void tick() {
            if (resting()) {
                rest--;
                sleep();
                setDeltaMovement(Vec3.ZERO);
                if (spot.distanceToSqr(position()) > 0.01) setPos(spot);
                return;
            }
            ticks--;
            moveControl.setWantedPosition(spot.x, spot.y, spot.z, 1.0);
            if (spot.distanceToSqr(position()) < 0.3) {
                if (taken(perch)) { // another was there first
                    ticks = 0;
                    return;
                }
                setPos(spot);
                int lo = EndOverhaulConfig.mothPerchMin(), hi = Math.max(lo, EndOverhaulConfig.mothPerchMax());
                boolean work = tends(level(), level().getBlockState(perch)); // on to the next crop soon, and no nap till the field is done
                rest = work ? io.github.rowena151.endoverhaul.config.MobUsesConfig.mothCropRest() / 2 : lo + random.nextInt(hi - lo + 1);
                setResting(true);
                pollinate(perch);
                var mind = io.github.rowena151.endoverhaul.alive.Minds.of(ChorusMoth.this);
                sleepIn = !work && mind != null && !mind.disturbed()
                        && (mind.nodsOff() || random.nextDouble() < MobLifeConfig.mothDozeChance() * (company() ? 2 : 1)) ? NOD : 0;
            }
        }

        /** Ticks it sits before it nods off, and how long it sits on once it has slept its fill. */
        private static final int NOD = 70, WAKING = 25;
        private int sleepIn;

        private boolean company() {
            return !level().getEntitiesOfClass(ChorusMoth.class, getBoundingBox().inflate(8), m -> m != ChorusMoth.this && m.sleeping()).isEmpty();
        }

        /** Nods off on its perch; a noise or somebody coming sends it up. */
        private void sleep() {
            var mind = io.github.rowena151.endoverhaul.alive.Minds.of(ChorusMoth.this);
            if (sleepIn > 0) {
                rest = Math.max(rest, 2);
                if (mind == null || mind.disturbed()) sleepIn = 0;
                else if ((sleepIn -= 2) <= 0) {
                    int most = MobLifeConfig.mothDozeTicks();
                    rest = WAKING + (most / 3 + random.nextInt(most * 2 / 3 + 1)) / 2; // a goal ticks every other tick
                    setPose(io.github.rowena151.endoverhaul.alive.Mind.DOZING);
                }
            } else if (sleeping()) {
                boolean woken = mind == null || mind.disturbed();
                if (!woken && rest > WAKING) return;
                setPose(net.minecraft.world.entity.Pose.STANDING);
                if (woken) {
                    rest = ticks = 0;
                    takeFright(mind != null && mind.disturbance() != null ? mind.disturbance() : position().add(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5));
                } else triggerAnim(Anims.MOOD, "wake");
            }
        }
    }

    /** A low flutter about: a few blocks at a time, one to five blocks over the ground. */
    private class FlutterGoal extends Goal {
        private int ticks;
        private Vec3 target = Vec3.ZERO;

        FlutterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !resting() && random.nextInt(10) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !resting() && target.distanceToSqr(position()) > 0.5;
        }

        @Override
        public void start() {
            ticks = 100;
            Vec3 in = underRoof();
            if (in != null) {
                target = in;
                return;
            }
            double x = getX() + (random.nextDouble() * 2 - 1) * 6, z = getZ() + (random.nextDouble() * 2 - 1) * 6;
            int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            // Over the void it keeps near its own height.
            double y = ground <= level().getMinBuildHeight() + 1 ? getY() + random.nextDouble() * 2 - 1 : ground + 1 + random.nextDouble() * 4;
            target = new Vec3(x, y, z);
        }

        /**
         * Under a roof (a Lantern Hollow, a cave), a spot in open air over the floor it can fly straight to (inside a
         * hollow its own spot when there is none); null in the open or with no floor near. By the surface's height alone it would press up against the ceiling.
         */
        @Nullable
        private Vec3 underRoof() {
            var site = io.github.rowena151.endoverhaul.under.MothFlights.hollowAt(level(), blockPosition());
            boolean hollow = site != null && getBlockY() <= site.top() + 2; // in the dome, not up its flue
            if (!hollow && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) <= getBlockY() + 1) return null;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 8; i++) {
                double reach = 8 * (7 - i) / 7.0; // nearer each try, its own column last
                double x = getX() + (random.nextDouble() * 2 - 1) * reach, z = getZ() + (random.nextDouble() * 2 - 1) * reach;
                int y = getBlockY(), low = y - EndOverhaulConfig.mothFloorSearch();
                if (!level().getBlockState(m.set(Mth.floor(x), y, Mth.floor(z))).isAir()) continue;
                while (y > low && level().getBlockState(m.set(Mth.floor(x), y - 1, Mth.floor(z))).isAir()) y--;
                if (y <= low) continue; // no floor near: out over a drop
                Vec3 to = new Vec3(x, y + 1 + random.nextDouble() * EndOverhaulConfig.mothCaveHeight(), z);
                if (straightTo(to)) return to;
            }
            return hollow ? position() : null;
        }

        @Override
        public void tick() {
            ticks--;
            moveControl.setWantedPosition(target.x, target.y, target.z, 1.0);
        }
    }

    // ---- the visible side of a rest (server: triggers synced by GeckoLib) ----

    /**
     * Ticks until a pollinating rest's dust puff plays ({@code mothPuffDelay}, at least the landing clip's 17, so its
     * wings are folded by then), and until it may be startled again ({@code mothStartleCooldown}).
     */
    private int puffIn, startleCooldown;

    @Override
    public void aiStep() {
        super.aiStep();
        family.tick();
        if (level() instanceof ServerLevel sl) {
            if (puffIn > 0 && --puffIn == 0 && isAlive()) {
                triggerAnim(Anims.ACTION, "dust_puff");
                sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.86F, 0.78F, 0.96F), 0.7F),
                        getX(), getY() + 0.3, getZ(), 14, 0.3, 0.15, 0.3, 0.02);
            }
            if (startleCooldown > 0) startleCooldown--;
            else if (resting() && puffIn == 0 && io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) == null && isAlive() && EndOverhaulConfig.mothStartleRange() > 0) {
                var p = sl.getNearestPlayer(this, EndOverhaulConfig.mothStartleRange());
                if (p != null && !p.isSpectator()) {
                    triggerAnim(Anims.ACTION, "startle");
                    startleCooldown = EndOverhaulConfig.mothStartleCooldown();
                }
            }
        }
    }

    // ---- fed, and turning into a cocoon ----

    /** Game time before which it takes no more food. */
    private long nextMeal;

    public int meals() {
        return entityData.get(MEALS);
    }

    public void setMeals(int meals) {
        entityData.set(MEALS, Math.max(0, meals));
    }

    /** Whether someone has fed it. */
    public boolean fed() {
        return meals() > 0;
    }

    /** Whether it has eaten all it needs and looks for a wall to hang from. */
    public boolean full() {
        return fed() && meals() >= CocoonConfig.meals();
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        var held = player.getItemInHand(hand);
        var ate = family.interact(player, hand, ModSounds.CHORUS_MOTH_EAT.get());
        if (ate != null) return ate;
        if (!held.is(FOOD) || !isAlive() || isBaby() || meals() >= CocoonConfig.meals()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel sl) {
            if (sl.getGameTime() < nextMeal) return net.minecraft.world.InteractionResult.CONSUME; // still at the last one
            sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, held.copyWithCount(1)),
                    getX(), getY() + 0.2, getZ(), 6, 0.1, 0.1, 0.1, 0.03);
            held.consume(1, player);
            nextMeal = sl.getGameTime() + CocoonConfig.mealRest();
            setMeals(meals() + 1);
            setPersistenceRequired();
            playSound(ModSounds.CHORUS_MOTH_EAT.get(), 0.8F, 1.0F);
            gameEvent(net.minecraft.world.level.gameevent.GameEvent.EAT, player);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A spot for a cocoon near {@code from}, and which way it faces: open air with a wall behind it, nothing under it. */
    private record Hook(BlockPos pos, Direction facing) {}

    /** How far from its holder a leashed moth can hang itself: past this the lead pulls it back. */
    private static final double LEAD_REACH = 6;
    /** The last spot it could not get to; it tries another next. */
    @Nullable
    private BlockPos missed;

    @Nullable
    private Hook hookInReach() {
        int r = CocoonConfig.wallSearch();
        for (BlockPos p : BlockPos.withinManhattan(blockPosition(), r, r / 2, r)) {
            if (!level().getBlockState(p).isAir() || !level().getBlockState(p.below()).isAir()) continue;
            if (p.equals(missed) || isLeashed() && getLeashHolder() != null && getLeashHolder().distanceToSqr(Vec3.atCenterOf(p)) > LEAD_REACH * LEAD_REACH) continue;
            for (Direction d : Direction.Plane.HORIZONTAL)
                if (MothCocoonBlock.hangs(level(), p, d) && straightTo(Vec3.atCenterOf(p))) return new Hook(p.immutable(), d);
        }
        return null;
    }

    /** Full, it flies to a wall, hangs there spinning a while and becomes the cocoon. */
    private class CocoonGoal extends Goal {
        /** Ticks it may take to get to the wall before it looks for another. */
        private static final int PATIENCE = 200;
        private Hook hook;
        private int ticks, spun, wait;

        CocoonGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!full() || resting() || --wait > 0) return false;
            wait = 10 + random.nextInt(20);
            hook = hookInReach();
            if (hook != null) return true;
            missed = null;
            wait = 60 + random.nextInt(40); // no wall about: the search is a cube of blocks, so not again at once
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && full() && level().getBlockState(hook.pos).isAir() && MothCocoonBlock.hangs(level(), hook.pos, hook.facing);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = PATIENCE;
            spun = 0;
        }

        @Override
        public void tick() {
            Vec3 to = Vec3.atCenterOf(hook.pos).subtract(hook.facing.getStepX() * 0.2, 0.1, hook.facing.getStepZ() * 0.2);
            if (spun == 0 && position().distanceToSqr(to) > 0.4) {
                if (--ticks <= 0) missed = hook.pos;
                moveControl.setWantedPosition(to.x, to.y, to.z, 1.0);
                return;
            }
            // On the wall: it holds still there, dust and thread coming off it.
            setDeltaMovement(to.subtract(position()).scale(0.3));
            setYRot(hook.facing.getOpposite().toYRot());
            setYBodyRot(getYRot());
            if (!(level() instanceof ServerLevel sl)) return;
            if (spun % 20 == 0) sl.playSound(null, hook.pos, ModSounds.MOTH_COCOON_SPIN.get(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, 1.0F);
            if (spun % 4 == 0) sl.sendParticles(MothCocoonBlock.DUST, getX(), getY() + 0.3, getZ(), 2, 0.25, 0.25, 0.25, 0.01);
            if (++spun >= CocoonConfig.spinTicks()) cocoon(sl, hook.pos, hook.facing);
        }
    }

    /** It turns into the cocoon at {@code pos}, unless another took the spot meanwhile. Public for tests. */
    public void cocoon(ServerLevel level, BlockPos pos, Direction facing) {
        if (!level.getBlockState(pos).isAir() || !MothCocoonBlock.hangs(level, pos, facing)) return;
        level.setBlockAndUpdate(pos, io.github.rowena151.endoverhaul.registry.ModUnder.MOTH_COCOON.get().defaultBlockState()
                .setValue(MothCocoonBlock.FACING, facing).setValue(MothCocoonBlock.LIT, MothCocoonBlock.lively(level, pos)));
        level.gameEvent(this, net.minecraft.world.level.gameevent.GameEvent.BLOCK_PLACE, pos);
        dropLeash(true, true);
        discard();
    }

    // ---- spawning and keeping ----

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true;
    }

    /** Fed, named or led away, it is somebody's: its roost has lost it. */
    @Override
    public void setPersistenceRequired() {
        // Not one that world gen is still making (a Lantern Hollow's): nobody took it, and reading the world from there waits for ever.
        if (!isPersistenceRequired() && isAddedToLevel() && level() instanceof ServerLevel sl) io.github.rowena151.endoverhaul.under.MothFlights.taken(sl, this);
        super.setPersistenceRequired();
    }

    @Override
    public void setLeashedTo(net.minecraft.world.entity.Entity holder, boolean broadcast) {
        super.setLeashedTo(holder, broadcast);
        if (level() instanceof ServerLevel sl) io.github.rowena151.endoverhaul.under.MothFlights.taken(sl, this);
    }

    /** Killed by anything but another creature's hunting, its roost has lost it. */
    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (!dead && !isPersistenceRequired() && level() instanceof ServerLevel sl && (getKillCredit() instanceof net.minecraft.world.entity.player.Player || !(source.getEntity() instanceof net.minecraft.world.entity.Mob)))
            io.github.rowena151.endoverhaul.under.MothFlights.taken(sl, this);
        super.die(source);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 96 * 96;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setResting(false);
        setMeals(tag.getInt("Meals"));
        family.load(tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (fed()) tag.putInt("Meals", meals());
        family.save(tag);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHORUS_MOTH_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CHORUS_MOTH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CHORUS_MOTH_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "chorus_moth";
    private static final RawAnimation FLY = Anims.loop(MODEL, "fly"), DRIFT = Anims.loop(MODEL, "drift"), HOVER = Anims.loop(MODEL, "hover"),
            DEATH = Anims.hold(MODEL, "death");
    private static final RawAnimation TAKE_OFF = RawAnimation.begin().thenPlay(Anims.name(MODEL, "take_off")).thenLoop(Anims.name(MODEL, "fly"));
    private static final RawAnimation LAND = RawAnimation.begin().thenPlay(Anims.name(MODEL, "land")).thenLoop(Anims.name(MODEL, "rest"));
    private static final Anims.Idles RESTS = Anims.idles(MODEL, "rest", "rest_fan", "rest_groom", "rest_sniff", "rest_shiver", "rest_sip", "rest_turn", "rest_nod", "rest_unfold");
    private static final RawAnimation REST = RESTS.clips().get(0);
    /** Ticks the take_off (0.6 s) and land (0.85 s) clips are kept as the base pose after the rest starts or ends. */
    private static final int TAKE_OFF_TICKS = 12, LAND_TICKS = 17;
    /** The fly clip's beat matches this speed (blocks/s) at controller speed 1. */
    private static final double FLY_BPS = 3.0;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    // client side only: what the base controller plays
    /** Whether it is still in the rest loop LAND runs on into (so that is kept, not swapped for REST, which would restart it). */
    private boolean wasResting, landed;
    private int takeOffTicks, landTicks;
    private double airSpeed, climb;
    private RawAnimation flight = DRIFT;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        boolean r = resting();
        if (r != wasResting && tickCount > 1) {
            if (r) {
                landTicks = LAND_TICKS;
                landed = true;
            }
            else takeOffTicks = TAKE_OFF_TICKS;
        }
        wasResting = r;
        if (takeOffTicks > 0) takeOffTicks--;
        if (landTicks > 0) landTicks--;
        // speeds smoothed over a few ticks, so a jittery path does not flick between clips
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        airSpeed += (Math.sqrt(dx * dx + dy * dy + dz * dz) * 20 - airSpeed) * 0.25;
        climb += (dy * 20 - climb) * 0.25;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 5, state -> {
            String pose = Anims.tourPose(this);
            if (pose != null) return state.setAndContinue(Anims.loopOrHold(MODEL, pose));
            RawAnimation a = basePose();
            state.setControllerSpeed(a == FLY ? Anims.gaitFor(airSpeed, FLY_BPS, 0.85F, 1.5F) : 1);
            return state.setAndContinue(a);
        }));
        software.bernie.geckolib.animation.AnimationController<?>[] mood = new software.bernie.geckolib.animation.AnimationController<?>[1];
        var moods = Anims.moods(this, MODEL, true, m -> m.misplaced(mood[0]));
        mood[0] = moods;
        controllers.add(moods);
        controllers.add(Anims.actions(this, MODEL, "startle", "dust_puff", "hurt"));
    }

    /** What it does in the air ("air_...") is not gone on with on a perch, nor what it does on a perch in the air. Asked on the client. */
    private boolean misplaced(@Nullable software.bernie.geckolib.animation.AnimationController<?> mood) {
        var now = mood == null ? null : mood.getCurrentAnimation();
        return now != null && now.animation().name().contains(".air_") == resting();
    }

    /** Dead, resting (landing first), taking off, or in the air: hovering when nearly still, flapping hard when fast or
     * climbing, else drifting (beats and glides), with some hysteresis. */
    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (resting()) {
            if (landTicks > 0) return LAND;
            RawAnimation rest = RESTS.pick(this);
            if (landed && rest == REST) return LAND; // LAND has gone on into the rest loop already
            landed = false;
            return rest;
        }
        if (takeOffTicks > 0) return TAKE_OFF;
        if (airSpeed < (flight == HOVER ? 0.7 : 0.4)) flight = HOVER;
        else if (airSpeed > (flight == FLY ? 3.0 : 3.6) || climb > (flight == FLY ? 0.6 : 0.9)) flight = FLY;
        else if (flight != FLY || (airSpeed < 2.6 && climb < 0.4)) flight = DRIFT;
        return flight;
    }

    /** Its death clip (1.8 s, after a 5-tick blend) plays out as it spirals down before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 42 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
