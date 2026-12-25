package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.alive.Manners;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Great Crab (Rowen 2026-12-25): build a house of Bone Blocks with a Dragon Head on it, and something far too big for
 * it moves in. A brawl with a creature that is proud of its house and none too bright.
 * <p>
 * The house on its back takes most of a blow from behind, so it is fought from the front, where its claws are. The great
 * one comes down so hard that it sticks in the ground; that is when to hit it. It snaps somebody up and throws them back
 * over its house, sweeps with the small claw, and throws the ground at whoever keeps out of reach. From two thirds of its
 * health on it shuts itself in and spins across the ground from wall to wall, and is dizzy after; and it knocks on its
 * house and small ones come up. The house loses a piece at each sixth of its health.
 */
public class GreatCrab extends SummonedBoss {
    public static final String MODEL = "great_crab";
    /** Pieces of its house as model bones, in the order they break off (scripts/models/great_crab.py). */
    public static final String[] PIECES = {"piece_cheek_l", "piece_horn_l", "piece_cheek_r", "piece_crown", "piece_horn_r"};

    public static final int SLAM = 2, SWEEP = 3, GRAB = 4, TOSS = 5, MISS = 6, HURL = 7, TUCK = 8, SPIN = 9, DIZZY = 10, CALL = 11, CRACK = 12;

    /** Ticks into each act at which it lands, from its clip: a triggered clip is seen three ticks late (Anims.SEEN_AFTER). */
    public static final int SLAM_LANDS = 24, STUCK_UNTIL = 75, SWEEP_LANDS = 14, GRAB_SHUTS = 16, TOSS_LETS_GO = 34, HURL_DIGS = 9, HURL_LETS_GO = 26, TUCK_SHUT = 18, CALL_ANSWERED = 24;
    /** On the Knucklebones it called up. */
    private static final String CALLED = "endoverhaul.called";
    private static final int SLAM_ENDS = 98, SWEEP_ENDS = 33, TOSS_ENDS = 54, MISS_ENDS = 35, HURL_ENDS = 46, CALL_ENDS = 36, CRACK_ENDS = 34, ARRIVE_ENDS = 122, DEATH_TICKS = 154;
    /** How far ahead and to the right its great claw comes down, and closes. */
    private static final double SLAM_AHEAD = 4.8, SLAM_RIGHT = 2.0, GRAB_AHEAD = 5.6, GRAB_RIGHT = 2.05;
    /** Ticks a rush of its spin lasts at most, and those in which it gathers speed again. */
    private static final int RUSH = 30, GATHERS = 7;
    /** Blocks a second its gaits' feet are planted at (great_crab_anims.py prints them). */
    private static final double WALK_SPEED = 2.319, RUN_SPEED = 8.347;

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_wipe", "idle_drum", "idle_hitch");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), RUN = Anims.loop(MODEL, "run"), STANCE = Anims.loop(MODEL, "idle"), SPINNING = Anims.loop(MODEL, "spin"),
            DEATH = Anims.hold(MODEL, "death");

    private int rest = 40, spinAt, callAt, outOfReach, rushes, rushLeft, broken, anger;
    private boolean spinDue;
    private Vec3 heading = Vec3.ZERO;
    private final Set<Integer> bowled = new HashSet<>();
    @Nullable
    private BlockState torn;
    /** Whom it has just thrown, for the one tick between letting go and the throw. */
    @Nullable
    private Entity thrown;

    public GreatCrab(EntityType<? extends GreatCrab> type, Level level) {
        super(type, level);
        xpReward = BossConfig.crabXp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.ATTACK_DAMAGE, 18).add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void measure() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BossConfig.crabHealth());
        getAttribute(Attributes.ARMOR).setBaseValue(BossConfig.crabArmor());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BossConfig.crabSpeed());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BossConfig.slamDamage());
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.YELLOW;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(3, new Manners.Hold(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                return calm() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return calm() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return calm() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Knucklebone.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !((Player) p).getAbilities().instabuild));
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void fight(ServerLevel sl) {
        float share = getHealth() / getMaxHealth();
        house(sl, share);
        int t = actTicks();
        if (act() != TOSS && isVehicle()) letGo();
        if (act() != NONE) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        }
        switch (act()) {
            case ARRIVE -> arriving(sl, t);
            case SLAM -> slam(sl, t);
            case SWEEP -> sweep(sl, t);
            case GRAB -> grab(sl, t);
            case TOSS -> toss(sl, t);
            case MISS -> over(t, MISS_ENDS);
            case HURL -> hurl(sl, t);
            case TUCK -> {
                if (t >= TUCK_SHUT) spinOff(sl);
            }
            case SPIN -> spin(sl);
            case DIZZY -> over(t, BossConfig.dizzyTicks());
            case CALL -> call(sl, t);
            case CRACK -> over(t, CRACK_ENDS);
            default -> {
                LivingEntity foe = getTarget();
                if (foe != null) choose(sl, foe);
                else outOfReach = 0;
            }
        }
    }

    private void over(int t, int at) {
        if (t < at) return;
        rest = Math.round(BossConfig.crabRest() * (1 - anger / 3F));
        done();
    }

    /** What comes next: one thing at a time, and between two it walks. */
    private void choose(ServerLevel sl, LivingEntity foe) {
        double far = Math.hypot(foe.getX() - getX(), foe.getZ() - getZ()), up = foe.getY() - getY();
        boolean near = far < 7.2 && up < 5 && up > -3;
        outOfReach = near ? 0 : outOfReach + 1;
        if (rest > 0) rest--;
        if (rest > 0 || !onGround()) {
            approach(sl, foe, far);
            return;
        }
        if (spinDue || anger > 0 && tickCount >= spinAt) {
            spinDue = false;
            begin(TUCK, "tuck");
            say(ModSounds.GREAT_CRAB_TUCK, 1.6F, 1);
            return;
        }
        if (anger > 0 && tickCount >= callAt && BossConfig.calledKnucklebones() > 0) {
            callAt = tickCount + 900;
            begin(CALL, "call");
            return;
        }
        float off = Mth.abs(Mth.wrapDegrees(yawTo(foe.position()) - getYRot()));
        if (near && off < 60) {
            int roll = random.nextInt(8);
            if (far > 3.2 && up < 2.5 && roll < 2) {
                begin(GRAB, "grab");
                say(ModSounds.GREAT_CRAB_WINDUP, 1.4F, 1.15F);
            } else if (roll < 5) {
                begin(SLAM, "slam");
                say(ModSounds.GREAT_CRAB_WINDUP, 1.8F, 0.95F);
            } else {
                begin(SWEEP, "sweep");
            }
        } else if (outOfReach > BossConfig.boulderAfter() && far < BossConfig.forgetRange() && hasLineOfSight(foe)) {
            outOfReach = 0;
            begin(HURL, "hurl");
            say(ModSounds.GREAT_CRAB_DIG, 1.6F, 1);
        } else {
            approach(sl, foe, far);
        }
    }

    /** At its foe: straight at them where it can walk, round about where it can't. It turns on the spot when they are at its feet. */
    private void approach(ServerLevel sl, LivingEntity foe, double far) {
        getLookControl().setLookAt(foe, 12, 20);
        if (far < 5) {
            getNavigation().stop();
            face(foe.position(), 0, 5);
            return;
        }
        Vec3 way = foe.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (hasLineOfSight(foe) && !horizontalCollision && ground(sl, way, 3.5)) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(foe.getX(), getY(), foe.getZ(), 1);
        } else if (tickCount % 10 == 0) {
            getNavigation().moveTo(foe, 1);
        }
    }

    /** Whether there is something to stand on {@code far} blocks {@code way}, no more than a few blocks down. */
    private boolean ground(ServerLevel sl, Vec3 way, double far) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int side = -1; side <= 1; side++) {
            double x = getX() + way.x * far - way.z * side * 1.3, z = getZ() + way.z * far + way.x * side * 1.3;
            boolean found = false;
            for (int down = -2; down <= 4 && !found; down++) {
                p.set(Mth.floor(x), Mth.floor(getY()) - down, Mth.floor(z));
                found = !sl.getBlockState(p).getCollisionShape(sl, p).isEmpty();
            }
            if (!found) return false;
        }
        return true;
    }

    private float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** Turns to {@code at}, {@code lead} degrees short of it (for a claw that hangs to one side), {@code most} degrees a tick. */
    private void face(Vec3 at, float lead, float most) {
        float yaw = Mth.approachDegrees(getYRot(), yawTo(at) - lead, most);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** The point {@code right}, {@code up} and {@code ahead} blocks from its feet, as it stands. */
    private Vec3 from(double right, double up, double ahead) {
        double r = yBodyRot * Mth.DEG_TO_RAD, s = Math.sin(r), c = Math.cos(r);
        return position().add(-s * ahead - c * right, up, c * ahead - s * right);
    }

    private static float lead(double right, double ahead) {
        return (float) (Mth.atan2(right, ahead) * Mth.RAD_TO_DEG);
    }

    private boolean mayHurt(LivingEntity e) {
        return e != this && e.isAlive() && !(e instanceof Knucklebone) && !(e instanceof ArmorStand) && canAttack(e) && !(e instanceof SummonedBoss) && e.getVehicle() != this;
    }

    private List<LivingEntity> within(Vec3 at, double r, double tall) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, tall, r), e -> mayHurt(e) && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= r + e.getBbWidth() / 2);
    }

    private boolean strike(LivingEntity e, double damage, Vec3 push) {
        if (!e.hurt(damageSources().mobAttack(this), (float) damage)) return false;
        double keeps = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        e.push(push.x * keeps, push.y * keeps, push.z * keeps);
        e.hurtMarked = true;
        return true;
    }

    private void say(Supplier<SoundEvent> what, float volume, float pitch) {
        level().playSound(null, getX(), getY(0.4), getZ(), what.get(), getSoundSource(), volume, pitch * (0.96F + random.nextFloat() * 0.08F));
    }

    // ---- the great claw comes down, and sticks

    private void slam(ServerLevel sl, int t) {
        LivingEntity foe = getTarget();
        if (t < SLAM_LANDS - 6 && foe != null) face(foe.position(), lead(SLAM_RIGHT, SLAM_AHEAD), 7);
        Vec3 spot = from(SLAM_RIGHT, 0, SLAM_AHEAD);
        double r = BossConfig.slamRadius();
        if (t > 8 && t < SLAM_LANDS && t % 3 == 0) Stir.shake(sl, spot, r, 0.25 + 0.6 * t / SLAM_LANDS);
        if (t == SLAM_LANDS) {
            say(ModSounds.GREAT_CRAB_SLAM, 2.4F, 1);
            Stir.burst(sl, spot, 0, r, 1.6);
            Stir.blow(sl, spot, r + 2, 1);
            for (LivingEntity e : within(spot, r, 2.5)) {
                Vec3 away = e.position().subtract(spot).multiply(1, 0, 1).normalize();
                strike(e, BossConfig.slamDamage(), new Vec3(away.x * 0.7, 0.65, away.z * 0.7));
            }
        }
        if (t == 41 || t == 53 || t == 69) { // it pulls
            say(ModSounds.GREAT_CRAB_TUG, 1.2F, t == 69 ? 0.9F : 1.05F);
            Stir.shake(sl, spot, 2, 0.7);
        }
        if (t == STUCK_UNTIL) {
            Stir.burst(sl, spot, 0, 1.6, 0.7);
            say(ModSounds.GREAT_CRAB_DIG, 1.2F, 1.2F);
        }
        over(t, SLAM_ENDS);
    }

    /** Its claw is stuck in the ground, or it is dizzy: every blow counts for more. */
    public boolean open() {
        return act() == SLAM && actTicks() >= SLAM_LANDS && actTicks() < STUCK_UNTIL || act() == DIZZY;
    }

    // ---- the small one sweeps

    private void sweep(ServerLevel sl, int t) {
        LivingEntity foe = getTarget();
        if (t < SWEEP_LANDS - 4 && foe != null) face(foe.position(), 0, 9);
        if (t == SWEEP_LANDS - 5) say(ModSounds.GREAT_CRAB_SWEEP, 1.6F, 1);
        if (t == SWEEP_LANDS) {
            double r = BossConfig.sweepReach();
            for (int a = -70; a <= 70; a += 14) Effort.lash(sl, position(), Vec3.directionFromRotation(0, yBodyRot + a), r);
            for (LivingEntity e : within(position(), r, 3)) {
                if (Mth.abs(Mth.wrapDegrees(yawTo(e.position()) - yBodyRot)) > 85) continue;
                Vec3 side = Vec3.directionFromRotation(0, yBodyRot + 65); // swept along, from its left to its right
                strike(e, BossConfig.sweepDamage(), new Vec3(side.x * 1.1, 0.35, side.z * 1.1));
            }
        }
        over(t, SWEEP_ENDS);
    }

    // ---- it snaps somebody up, has a look, and throws them away

    private void grab(ServerLevel sl, int t) {
        LivingEntity foe = getTarget();
        if (t < GRAB_SHUTS - 4 && foe != null) face(foe.position(), lead(GRAB_RIGHT, GRAB_AHEAD), 8);
        if (t < GRAB_SHUTS) return;
        say(ModSounds.GREAT_CRAB_SNAP, 1.8F, 1);
        Vec3 grip = from(GRAB_RIGHT, 1, GRAB_AHEAD);
        LivingEntity caught = null;
        for (LivingEntity e : within(grip, 2.3, 2.2)) {
            if (!(e instanceof Player) && e != foe || e.getBbWidth() > 1.5F || e.isPassenger() && !e.getVehicle().isAlive()) continue;
            if (caught == null || e == foe) caught = e;
        }
        if (caught != null) {
            caught.stopRiding();
            caught.hurt(damageSources().mobAttack(this), (float) BossConfig.grabDamage());
            if (caught.isAlive() && caught.startRiding(this, true)) {
                begin(TOSS, "toss");
                return;
            }
        }
        begin(MISS, "grab_miss");
    }

    private void toss(ServerLevel sl, int t) {
        if (t == TOSS_LETS_GO) {
            Entity held = getFirstPassenger();
            if (held != null) {
                Vec3 at = held.position();
                letGo();
                if (held.level() == sl) { // unless it was taken somewhere else in that very moment
                    held.teleportTo(at.x, at.y, at.z);
                    thrown = held;
                }
                say(ModSounds.GREAT_CRAB_THROW, 1.8F, 1);
                sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.8, at.z, 10, 0.3, 0.3, 0.3, 0.08);
            }
        }
        if (t == TOSS_LETS_GO + 1 && thrown != null) { // a tick later: letting go sets a player's client down first, and that would stop them
            Vec3 back = Vec3.directionFromRotation(0, yBodyRot).scale(-BossConfig.tossBack());
            if (thrown.isAlive() && thrown.level() == sl) {
                thrown.setDeltaMovement(back.x, BossConfig.tossUp(), back.z);
                thrown.hurtMarked = true;
            }
            thrown = null;
        }
        over(t, TOSS_ENDS);
    }

    /** Whether it has {@code e} in its claw and does not mean to let go. */
    public boolean grips(Entity e) {
        return !letting() && isAlive() && !isRemoved() && e.isAlive() && !e.isRemoved() && act() == TOSS && e.getVehicle() == this && actTicks() <= TOSS_LETS_GO;
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity e) {
        return getPassengers().isEmpty() && act() == GRAB;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    /** Whoever it holds can hit it: it has them right before its eyes. */
    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    protected void positionRider(@NotNull Entity rider, @NotNull MoveFunction move) {
        if (!hasPassenger(rider)) return;
        double[] claw = CrabRules.claw(act() == TOSS ? (actTicks() - Anims.SEEN_AFTER) / 20.0 : 0);
        Vec3 at = from(claw[0], claw[1] - rider.getBbHeight() / 2, claw[2]);
        move.accept(rider, at.x, at.y, at.z);
    }

    @Override
    @NotNull
    public Vec3 getDismountLocationForPassenger(@NotNull LivingEntity rider) {
        return rider.position();
    }

    // ---- it throws the ground at whoever it can't reach

    private void hurl(ServerLevel sl, int t) {
        LivingEntity foe = getTarget();
        if (t < HURL_LETS_GO - 3 && foe != null) face(foe.position(), 0, 7);
        Vec3 claw = from(1.4, 0, 4.8);
        if (t > 2 && t < HURL_DIGS + 4 && t % 2 == 0) Stir.burst(sl, claw, 0, 1.3, 0.5);
        if (t == HURL_DIGS) torn = under(sl, claw);
        if (t > HURL_DIGS && t < HURL_LETS_GO && torn != null) { // it runs off what it holds
            Vec3 held = from(-0.6, 1 + 4.4 * Math.min(1, (t - HURL_DIGS) / 9.0), 4 - 3.4 * Math.min(1, (t - HURL_DIGS) / 9.0));
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, torn), held.x, held.y, held.z, 5, 0.4, 0.3, 0.4, 0.02);
        }
        if (t == HURL_LETS_GO) {
            say(ModSounds.GREAT_CRAB_THROW, 1.8F, 0.9F);
            Vec3 hand = from(1.7, 3, 4.6);
            Vec3 at = foe == null ? from(0, 0, 14) : foe.position().add(foe.getKnownMovement().multiply(1, 0, 1).scale(6)).add(0, foe.getBbHeight() * 0.4, 0);
            CrabBoulder b = new CrabBoulder(sl, this, torn == null ? Blocks.BONE_BLOCK.defaultBlockState() : torn);
            b.setPos(hand);
            int ticks = CrabRules.flight(at.distanceTo(hand));
            b.setDeltaMovement(CrabRules.launch(at.x - hand.x, ticks, 0, 0.99), CrabRules.launch(at.y - hand.y, ticks, CrabBoulder.GRAVITY, 0.99), CrabRules.launch(at.z - hand.z, ticks, 0, 0.99));
            sl.addFreshEntity(b);
            torn = null;
        }
        over(t, HURL_ENDS);
    }

    private static BlockState under(ServerLevel sl, Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable().move(0, 1, 0);
        for (int i = 0; i < 6; i++, p.move(0, -1, 0)) {
            BlockState s = sl.getBlockState(p);
            if (!s.getCollisionShape(sl, p).isEmpty() && s.getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL) return s;
        }
        return Blocks.BONE_BLOCK.defaultBlockState();
    }

    // ---- shut in, it goes round and round

    /** Off it goes. */
    private void spinOff(ServerLevel sl) {
        rushes = BossConfig.spinRushes() + anger;
        begin(SPIN, null);
        stopTriggeredAnim(Anims.ACTION, null);
        aim(sl, null);
    }

    /** A new rush: at its foe, or off the wall it {@code hit} and then at them. */
    private void aim(ServerLevel sl, @Nullable Vec3 off) {
        LivingEntity foe = getTarget();
        Vec3 at = foe == null ? off == null ? Vec3.directionFromRotation(0, random.nextFloat() * 360) : off : foe.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (off != null && at.dot(off) < 0) at = off; // not back into the wall
        for (int turn = 0; turn < 8 && !ground(sl, at, 4); turn++) at = at.yRot(Mth.HALF_PI / 2);
        heading = at.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : at.normalize();
        rushLeft = RUSH;
        bowled.clear();
    }

    private void spin(ServerLevel sl) {
        if (rushLeft % 7 == 0) say(ModSounds.GREAT_CRAB_ROLL, 1.4F, 0.95F + 0.05F * anger);
        double speed = BossConfig.spinSpeed() * Math.min(1, (RUSH - rushLeft + 1) / (double) GATHERS);
        boolean wall = false;
        if (rushLeft < RUSH - 2) {
            double moved = (getX() - xo) * heading.x + (getZ() - zo) * heading.z;
            boolean brink = !ground(sl, heading, 3.4);
            if (horizontalCollision && moved < speed * 0.5 || brink) {
                wall = true;
                Vec3 off = heading.scale(-1);
                if (!brink) { // it bounces off the side it met
                    off = new Vec3(Math.abs(getX() - xo) < Math.abs(heading.x) * speed * 0.5 ? -heading.x : heading.x, 0,
                            Math.abs(getZ() - zo) < Math.abs(heading.z) * speed * 0.5 ? -heading.z : heading.z);
                    Vec3 at = position().add(heading.scale(getBbWidth() / 2 + 0.3)).add(0, 1.5, 0);
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under(sl, position())), at.x, at.y, at.z, 40, 0.8, 1.2, 0.8, 0.2);
                }
                say(ModSounds.GREAT_CRAB_BOUNCE, 2, 1);
                Stir.blow(sl, position(), 5, 0.8);
                if (--rushes > 0) aim(sl, off);
            } else if (rushLeft <= 0) {
                if (--rushes > 0) aim(sl, null);
            }
        }
        rushLeft--;
        if (rushes <= 0) {
            setDeltaMovement(Vec3.ZERO);
            spinAt = tickCount + BossConfig.spinEvery();
            begin(DIZZY, "dizzy");
            say(ModSounds.GREAT_CRAB_DIZZY, 1.6F, 1);
            return;
        }
        if (!wall) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.45, 0, 0.45), this::mayHurt)) {
            if (!bowled.add(e.getId())) continue;
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize().add(heading).normalize();
            if (strike(e, BossConfig.spinDamage(), new Vec3(away.x * 1.2, 0.55, away.z * 1.2))) say(ModSounds.GREAT_CRAB_BOUNCE, 1.4F, 1.3F);
        }
        setDeltaMovement(heading.x * speed, getDeltaMovement().y, heading.z * speed);
        hasImpulse = true;
        if (tickCount % 2 == 0) Effort.thump(sl, this, 8);
    }

    /** Shut in its house, on the move or about to be. */
    public boolean shut() {
        return act() == SPIN || act() == TUCK && actTicks() > 10;
    }

    // ---- it knocks, and small ones come up

    private void call(ServerLevel sl, int t) {
        if (t == 12 || t == 19) say(ModSounds.GREAT_CRAB_KNOCK, 2.2F, t == 12 ? 1 : 0.92F);
        if (t == CALL_ANSWERED) {
            int here = level().getEntitiesOfClass(Knucklebone.class, getBoundingBox().inflate(32), k -> k.getTags().contains(CALLED)).size();
            for (int i = here; i < BossConfig.calledKnucklebones(); i++) up(sl);
        }
        over(t, CALL_ENDS);
    }

    /** One small one, out of the ground somewhere near, on its side. */
    private void up(ServerLevel sl) {
        LivingEntity foe = getTarget();
        for (int tries = 0; tries < 12; tries++) {
            Vec3 at = position().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(4.5 + random.nextDouble() * 4));
            BlockPos p = BlockPos.containing(at).above(3);
            for (int i = 0; i < 7 && sl.getBlockState(p.below()).getCollisionShape(sl, p.below()).isEmpty(); i++) p = p.below();
            Knucklebone k = ModBoneShoals.KNUCKLEBONE.get().create(sl);
            if (k == null) return;
            k.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (sl.getBlockState(p.below()).getCollisionShape(sl, p.below()).isEmpty() || !sl.noCollision(k)) continue;
            k.finalizeSpawn(sl, sl.getCurrentDifficultyAt(p), MobSpawnType.MOB_SUMMONED, null);
            k.addTag(CALLED);
            k.spendHoard(); // it brings nothing along: calling them is no way to come by Marrow
            sl.addFreshEntity(k);
            k.setDeltaMovement(0, 0.35, 0);
            if (foe != null) k.setTarget(foe);
            Stir.burst(sl, k.position(), 0, 1, 0.8);
            k.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 1, 0.9F + random.nextFloat() * 0.2F);
            return;
        }
    }

    // ---- its house

    /** A piece comes off at each sixth of its health, and at each third it has had enough and spins. */
    private void house(ServerLevel sl, float share) {
        int now = CrabRules.broken(share), angrier = CrabRules.anger(share);
        if (now < broken) broken = now; // mended
        if (now > broken) {
            broken = now;
            Vec3 at = from(0, 5, -2.4);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 90, 1.4, 1.2, 1.4, 0.25);
            say(ModSounds.GREAT_CRAB_CRACK, 2, 1);
            if (act() == NONE) begin(CRACK, "crack");
        }
        if (angrier > anger) {
            spinDue = true;
            if (anger == 0) callAt = tickCount + 260;
        }
        anger = angrier;
    }

    /** Pieces of its house that are gone. The clients read it off its health. */
    public int brokenPieces() {
        return isDeadOrDying() ? CrabRules.PIECES : CrabRules.broken(getHealth() / getMaxHealth());
    }

    /** How angry it is: 0, 1 or 2. */
    public int anger() {
        return anger;
    }

    // ---- coming and going

    private void arriving(ServerLevel sl, int t) {
        if (t < 30 && t % 3 == 1) {
            Stir.shake(sl, position(), 3 + t * 0.1, 0.3 + t * 0.025);
            if (t % 9 == 1) say(ModSounds.GREAT_CRAB_DIG, 1 + t * 0.03F, 0.7F + t * 0.01F);
        }
        if (t == 32) {
            say(ModSounds.GREAT_CRAB_ARRIVE, 3, 1);
            Stir.burst(sl, position(), 0, 5, 2);
            Vec3 at = position().add(0, 1.5, 0);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under(sl, position())), at.x, at.y, at.z, 120, 2, 1.4, 2, 0.4);
        }
        if (t == 50) {
            say(ModSounds.GREAT_CRAB_SLAM, 1.8F, 0.85F);
            Stir.blow(sl, position(), 7, 1.4);
            for (LivingEntity e : within(position(), 5.5, 3)) {
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                e.push(away.x * 1.1, 0.4, away.z * 1.1); // shoved out from under it, no more
                e.hurtMarked = true;
            }
        }
        if (t == 102 || t == 109) say(ModSounds.GREAT_CRAB_SNAP, 1.6F, t == 102 ? 1.05F : 1);
        if (t >= ARRIVE_ENDS) {
            rest = 10;
            done();
        }
    }

    @Override
    protected double bulk() {
        return 3.1;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    /** Its house goes to pieces, it finds itself with nothing on, covers itself and is off into the ground. */
    @Override
    protected void dying(ServerLevel sl, int t) {
        if (t == 12) {
            Vec3 at = from(0, 4, -2);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 260, 1.8, 1.8, 1.8, 0.4);
            say(ModSounds.GREAT_CRAB_CRACK, 3, 0.8F);
            Stir.blow(sl, position(), 6, 1.2);
        }
        if (t > 118 && t < 146 && t % 3 == 0) Stir.burst(sl, position(), 0, 2.4, 0.9);
        if (t == 120) say(ModSounds.GREAT_CRAB_DIG, 1.8F, 1.1F);
    }

    // ---------------------------------------------------------------- blows it takes

    @Override
    protected float share(DamageSource source) {
        if (shut()) return ring(source, (float) BossConfig.shutDamage());
        if (act() == DIZZY) return (float) BossConfig.openDamage();
        Vec3 at = source.getSourcePosition();
        if (at != null && CrabRules.behind(at.x - getX(), at.z - getZ(), yBodyRot)) return ring(source, (float) BossConfig.shellDamage());
        return open() ? (float) BossConfig.openDamage() : 1;
    }

    /** Off its house: you hear that it does little. */
    private float ring(DamageSource source, float share) {
        if (source.getEntity() != null && invulnerableTime <= 10) {
            say(ModSounds.GREAT_CRAB_CLANG, 1, 1);
            if (level() instanceof ServerLevel sl && source.getSourcePosition() != null) {
                Vec3 at = getBoundingBox().getCenter().add(source.getSourcePosition().subtract(getBoundingBox().getCenter()).normalize().scale(2.4));
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.05);
            }
        }
        return share;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide && act() == NONE && !(source.getDirectEntity() instanceof CrabBoulder)) triggerAnim(Anims.ACTION, "hurt");
        return hit;
    }

    // ---------------------------------------------------------------- animation and voice

    /** No moments of its own beyond what it does about a player (alive/antic): it lives to fight. */
    private final Manners manners = new Manners(this, Map.of());

    @Override
    public Manners manners() {
        return manners;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new GaitController<>(this, "base", 5, state -> {
            state.setControllerSpeed(1);
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            if (act() == SPIN) return state.setAndContinue(SPINNING);
            if (state.isMoving()) {
                boolean run = isAggressive();
                state.setControllerSpeed(Anims.gait(this, run ? RUN_SPEED : WALK_SPEED, 0.35F, 1.6F));
                return state.setAndContinue(run ? RUN : WALK);
            }
            return state.setAndContinue(isAggressive() ? STANCE : IDLES.pick(this));
        }));
        controllers.add(Anims.manners(this, MODEL, false, (c, clip) -> !c.isAggressive() && c.act() == NONE, List.of()));
        controllers.add(Anims.fightActions(this, MODEL, "arrive", "slam", "sweep", "grab", "toss", "grab_miss", "hurl", "tuck", "dizzy", "call", "crack", "hurt"));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Broken", broken);
        tag.putInt("Anger", anger);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        broken = tag.getInt("Broken");
        anger = tag.getInt("Anger");
        spinAt = tickCount + 200; // ticks lived start anew with a world: not all at once
        callAt = tickCount + 300;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return act() == NONE ? ModSounds.GREAT_CRAB_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.GREAT_CRAB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GREAT_CRAB_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds
}
