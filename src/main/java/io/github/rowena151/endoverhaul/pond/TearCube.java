package io.github.rowena151.endoverhaul.pond;

import io.github.rowena151.endoverhaul.combat.LeapGoal;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.config.FlyerCombatConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TearCubeConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import io.github.rowena151.endoverhaul.under.WeepingStoneBlock;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;

/**
 * The Tear Cube (bestiary sphere 2): a hopping cube of void tears that pulled itself out of a pool. A slime in body:
 * it hops at players, bites, and splits when killed. Cubes hop to each other ({@link TearCubeSeekGoal}) and join, their
 * sizes added up ({@link CubeMass}, to {@code tearPond.mergeCap}), after a short wait. It drinks the Void Tears and water it
 * touches, growing a size for each block, shows what it holds in its colour, and gives it back: to an empty bucket, or
 * when it bursts ({@code tearCube} in the config). It stands on void tears, bounces higher in a Drift field, and the
 * small ones are Tear Frog food: eaten by a Tear Frog it leaves a Void Froglight in the frog's colour (by a vanilla
 * frog, the pale one). A glass bottle catches a tiny one as a Bottle of Void Tears ({@code smallLife.tearCubeBottling}).
 */
public class TearCube extends Slime implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private static final EntityDataAccessor<Integer> DATA_TEARS = SynchedEntityData.defineId(TearCube.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WATER = SynchedEntityData.defineId(TearCube.class, EntityDataSerializers.INT);

    /**
     * One block of liquid a cube drank: where from (null if that spot closed over again, so nothing is owed there), in
     * which dimension, and whether it was water or Void Tears.
     */
    private record Drink(@Nullable BlockPos home, String dimension, boolean water) {}

    private int mergeCooldown, drinkCooldown;
    /** Whether it is a piece of a dungeon's cube: not one of the wave, but it leaves the room's pools alone as they do. */
    private boolean trialPiece;
    /** What it holds, oldest first; never more than its size (the rest of it is its own tears). */
    private final List<Drink> held = new ArrayList<>();
    /** Client side: the size drawn, which follows the real one so that it swells instead of jumping. */
    private float shownSize, oShownSize;

    public TearCube(EntityType<? extends TearCube> type, Level level) {
        super(type, level);
        mergeCooldown = EndOverhaulConfig.pondMergeCooldown();
        drinkCooldown = TearCubeConfig.firstDrinkTicks();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TEARS, 0);
        builder.define(DATA_WATER, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SlamGoal());
        company = new io.github.rowena151.endoverhaul.alive.CubeCompany(this);
        goalSelector.addGoal(2, company);
        goalSelector.addGoal(1, new TearCubeSeekGoal(this)); // over the slime's own attack and wandering (2 and 3)
        // the slime turns about all the time, and nothing of its own would ever get a turn: that comes last
        for (var g : goalSelector.getAvailableGoals().stream().filter(w -> w.getPriority() == 3).toList()) {
            goalSelector.removeGoal(g.getGoal());
            goalSelector.addGoal(6, g.getGoal());
        }
    }

    /** Set while its goals are, which is before the fields with a value of their own; so it has none here. */
    @Nullable
    private io.github.rowena151.endoverhaul.alive.CubeCompany company;

    /** What it does when it hunts nobody; null on a client. */
    @Nullable
    public io.github.rowena151.endoverhaul.alive.CubeCompany company() {
        return company;
    }

    /** Asleep, it sees nobody till something wakes it. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && company != null && company.asleep() && hurtTime == 0) return;
        // a tiny one does no harm and means none: it minds a player only after a blow
        if (target instanceof Player && isTiny() && !ofDungeon() && getLastHurtByMob() != target) return;
        super.setTarget(target);
    }

    /** A dungeon's cube, or a piece of one. */
    public boolean ofDungeon() {
        return inTrial() || trialPiece;
    }

    /** One that belongs to a dungeon without being part of its trial. */
    public void setOfDungeon() {
        trialPiece = true;
    }

    /** Blocks of Void Tears it has drunk and holds (both sides). */
    public int heldTears() {
        return entityData.get(DATA_TEARS);
    }

    /** Blocks of water it has drunk and holds (both sides). */
    public int heldWater() {
        return entityData.get(DATA_WATER);
    }

    /** Whether it is at least half water, and looks it. */
    public boolean looksWatery() {
        return heldWater() * 2 >= getSize();
    }

    private void heldChanged() {
        int water = 0;
        for (Drink d : held) if (d.water()) water++;
        entityData.set(DATA_WATER, water);
        entityData.set(DATA_TEARS, held.size() - water);
    }

    public int mergeCooldown() {
        return mergeCooldown;
    }

    public void setMergeCooldown(int ticks) {
        mergeCooldown = Math.max(0, ticks);
    }

    public void setDrinkCooldown(int ticks) {
        drinkCooldown = Math.max(0, ticks);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MergeCooldown", mergeCooldown);
        tag.putInt("DrinkCooldown", drinkCooldown);
        tag.putBoolean("TrialPiece", trialPiece);
        ListTag drinks = new ListTag();
        for (Drink d : held) {
            CompoundTag t = new CompoundTag();
            if (d.home() != null) t.putLong("Home", d.home().asLong());
            t.putString("Dimension", d.dimension());
            t.putBoolean("Water", d.water());
            drinks.add(t);
        }
        tag.put("Held", drinks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mergeCooldown = tag.getInt("MergeCooldown");
        if (tag.contains("DrinkCooldown")) drinkCooldown = tag.getInt("DrinkCooldown");
        trialPiece = tag.getBoolean("TrialPiece");
        held.clear();
        for (Tag t : tag.getList("Held", Tag.TAG_COMPOUND)) {
            CompoundTag d = (CompoundTag) t;
            if (held.size() < getSize()) held.add(new Drink(d.contains("Home") ? BlockPos.of(d.getLong("Home")) : null, d.getString("Dimension"), d.getBoolean("Water")));
        }
        heldChanged();
    }

    /**
     * Spelunkery's slime foods (its tag, read by name, so no class of it loads). Spelunkery teaches every slime to eat
     * them for slime balls; a cube of tears is a slime only in body and eats nothing, so the food stays in the hand.
     */
    private static final TagKey<Item> SPELUNKERY_SLIME_FOODS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("spelunkery", "slime_foods"));

    // Public: Spelunkery's mixin adds a public mobInteract to Slime.
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).is(SPELUNKERY_SLIME_FOODS)) return InteractionResult.PASS;
        // Ticket D: a glass bottle catches a tiny cube whole, as a Bottle of Void Tears (tears to carry out of the End).
        var held = player.getItemInHand(hand);
        if (held.is(Items.GLASS_BOTTLE) && isTiny() && isAlive()
                && io.github.rowena151.endoverhaul.config.SmallLifeConfig.tearCubeBottling()) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            ItemStack bottle = looksWatery() ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : new ItemStack(ModItems.VOID_TEARS_BOTTLE.get());
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, bottle));
            playSound(SoundEvents.BOTTLE_FILL, 1.0F, 0.7F);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 0.2, getZ(), 12, 0.2, 0.2, 0.2, 0.1);
            this.held.removeIf(Drink::water); // the bottle takes the cube; a block of tears it drank runs back
            giveBack(false);
            discard();
            return InteractionResult.CONSUME;
        }
        // An empty bucket draws out the last block it drank, and it shrinks by that much.
        if (held.is(Items.BUCKET) && heldTears() + heldWater() > 0 && isAlive()) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            Drink d = this.held.removeLast();
            heldChanged();
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(d.water() ? Items.WATER_BUCKET : ModDrifters.VOID_TEARS_BUCKET.get())));
            playSound(SoundEvents.BUCKET_FILL, 1.0F, 1.0F);
            if (isTiny()) discard(); // it was all that was left of it
            else {
                float health = getHealth();
                setSize(getSize() - 1, false);
                setHealth(Math.min(getMaxHealth(), health));
                drinkCooldown = Math.max(drinkCooldown, TearCubeConfig.drinkTicks());
            }
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    // Spelunkery's mixin also makes every Slime pick up dropped slime foods (eats them, spits slime balls, may grow
    // past the merge cap); a Tear Cube picks up nothing, as a vanilla slime.
    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.PORTAL;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "tear_cube";
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle", "idle_wobble", "idle_swirl", "idle_settle", "idle_sniff", "idle_gulp", "idle_drip");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /** About how many ticks before a hop it crouches (its anticipation; the "crouch" clip holds until the hop). */
    private static final int CROUCH_LEAD = 6;
    private static final String ANTICIPATE = "anticipate";
    /** Server side: the move control's jump countdown as last seen, the tick it last changed, the ticks one step of
     *  it took (1 while hunting, 2 while wandering: the goals ask to move every tick or every other), and whether the
     *  crouch for the coming hop is playing. */
    private int lastCountdown = -1, countdownChanged, ticksPerStep = 1, crouchTicks = -1;
    private boolean wasGrounded = true;

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // In the air the inside lags (low rising, floating up falling); sitting, it wobbles, swirls its motes, slumps
        // and gathers itself (T13a). The renderer adds the slime's own squash and stretch over all of it.
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 3, state -> {
            String a = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this);
            if (a == null) a = isDeadOrDying() ? "death" : !onGround() && !isInFluidType() ? (getY() - yo > 0.01 ? "hop" : "fall") : null;
            return state.setAndContinue(a == null ? IDLES.pick(this) : io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(MODEL, a));
        }));
        // The crouch has its own controller ahead of the actions, so a hurt plays over it, not instead of it (a crouch
        // stops a landing ring that is still playing).
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, ANTICIPATE, 2, state -> software.bernie.geckolib.animation.PlayState.STOP)
                .triggerableAnim("crouch", io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "crouch")));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, MODEL, false));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "land", "hurt", "gulp", "slam_windup", "slam").atOnce("slam"));
    }

    /** Runs just before the move control in the same tick: crouches a few ticks ahead of a hop, splats on landing. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (company != null) company.sense();
        boolean grounded = onGround();
        if (slamCooldown > 0) slamCooldown--;
        if (grounded && !wasGrounded) landedAt = tickCount;
        if (grounded && !wasGrounded && isAlive() && !slamming) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "land");
        if (!grounded && wasGrounded) stopCrouch(); // it hopped (or was knocked up): the hop takes over
        wasGrounded = grounded;
        // its own control (getMoveControl() is the vehicle's while it rides a mob)
        if (!(moveControl instanceof io.github.rowena151.endoverhaul.mixin.SlimeMoveControlAccessor control)) return;
        // on its way to something of its own (alive/antic): it turns to it
        if (io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null && io.github.rowena151.endoverhaul.alive.antic.Pastimes.doing(this) == null && lookControl.isLookingAtTarget()) {
            float yaw = (float) (Mth.atan2(lookControl.getWantedZ() - getZ(), lookControl.getWantedX() - getX()) * Mth.RAD_TO_DEG) - 90;
            control.endoverhaul$setDirection(Mth.approachDegrees(getYRot(), yaw, 18), false);
        }
        int countdown = control.endoverhaul$jumpDelay();
        if (countdown != lastCountdown) {
            if (countdown < lastCountdown) ticksPerStep = Math.max(1, Math.min(2, tickCount - countdownChanged));
            lastCountdown = countdown;
            countdownChanged = tickCount;
        }
        if (crouchTicks >= 0 && ++crouchTicks > CROUCH_LEAD * 3) stopCrouch(); // it stopped meaning to hop
        if (grounded && crouchTicks < 0 && isAlive() && moveControl.hasWanted() && countdown * ticksPerStep <= CROUCH_LEAD) {
            crouchTicks = 0;
            stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "land"); // a quick hunter's next hop cuts the ring short
            triggerAnim(ANTICIPATE, "crouch");
        }
    }

    @Override
    public void die(DamageSource source) {
        stopCrouch(); // a held crouch would cover the death clip
        super.die(source);
        // A bigger one hands what it holds to its pieces (onSplit). One in a frog's mouth spills nothing at its feet.
        if (!level().isClientSide && isTiny() && isDeadOrDying()) giveBack(!(source.getEntity() instanceof Frog));
    }

    private void stopCrouch() {
        if (crouchTicks >= 0) stopTriggeredAnim(ANTICIPATE, "crouch");
        crouchTicks = -1;
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F && !slamming) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
    }

    // ---- the fight ----

    /** Ticks before it may slam again, the tick it last came down, and whether it is slamming now (crouch to splat). */
    private int slamCooldown, landedAt = -100;
    private boolean slamming;

    /** Test hook. */
    public void setSlamCooldown(int ticks) {
        slamCooldown = ticks;
    }

    public boolean isSlamming() {
        return slamming;
    }

    /** Its touch hurts while it hops into you, not while it merely stands there; in a slam only the landing does. */
    @Override
    protected void dealDamage(LivingEntity target) { // not isDealsDamage: vanilla's hunt also hops at a third of the pace without that
        if (!slamming && (!onGround() || tickCount - landedAt <= FlyerCombatConfig.contactTicks())) super.dealDamage(target);
    }

    /** Hops after another creature follow each other sooner. */
    @Override
    protected int getJumpDelay() {
        return io.github.rowena151.endoverhaul.fray.Frays.pace(this, getTarget(), super.getJumpDelay());
    }

    /** Vanilla's slimes hurt only players and Iron Golems by touch; this one also the creature it fights. */
    @Override
    public void push(net.minecraft.world.entity.Entity other) {
        super.push(other);
        if (isDealsDamage() && other instanceof net.minecraft.world.entity.Mob m && io.github.rowena151.endoverhaul.fray.Frays.foe(this) == m) dealDamage(m);
    }

    /**
     * A big one's slam: it sinks into a wide crouch, a ring closes on the spot, and it comes down there with all its
     * weight on everyone round it, then lies splatted, open, for a moment.
     */
    private final class SlamGoal extends LeapGoal {
        private int splat;

        SlamGoal() {
            super(TearCube.this);
        }

        @Override
        protected boolean canLeap(@Nullable LivingEntity t) {
            if (getSize() < FlyerCombatConfig.slamSize() || slamCooldown > 0 || !onGround() || t == null || !t.isAlive() || !canAttack(t) || isPassenger()) return false;
            double gap = SwingGoal.gap(TearCube.this, t);
            return gap >= FlyerCombatConfig.slamMin() && gap <= FlyerCombatConfig.slamMax() && Math.abs(t.getY() - getY()) <= 2.5 && hasLineOfSight(t);
        }

        @Override
        protected boolean lost(LivingEntity t) {
            return !t.isAlive() || t.level() != level() || !canAttack(t) || SwingGoal.gap(TearCube.this, t) > FlyerCombatConfig.slamMax() * 1.5;
        }

        @Override
        protected int windup() {
            return FlyerCombatConfig.slamWindup();
        }

        @Override
        protected int lock() {
            return FlyerCombatConfig.slamLock();
        }

        @Override
        protected double lift() {
            return FlyerCombatConfig.slamLift();
        }

        /** Loose tears and grit run to it over the ground; squeezed flat, it sheds tears that fly up off it. */
        @Override
        protected void brace(ServerLevel level, Vec3 dir, int left) {
            super.brace(level, dir, left);
            Vec3 heart = position().add(0, getBbHeight() * 0.4, 0);
            io.github.rowena151.endoverhaul.combat.Effort.gather(level, random, heart, getBbWidth() + 1, 2);
            io.github.rowena151.endoverhaul.combat.Effort.rake(level, random, position(), heart, getBbWidth() + 0.5, 2);
            if (left < lock()) level.sendParticles(ParticleTypes.GLOW, getX(), getY() + getBbHeight() * 0.6, getZ(), 2 * getSize(), getBbWidth() * 0.45, 0.1, getBbWidth() * 0.45, 0.1);
        }

        @Override
        protected int flight() {
            return (int) Math.ceil(2 * lift() / getGravity());
        }

        @Override
        protected boolean strikesInTheAir() {
            return false;
        }

        @Override
        protected void crouch() {
            slamming = true;
            slamCooldown = FlyerCombatConfig.slamCooldown();
            stopCrouch();
            triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "slam_windup");
            playSound(ModSounds.TEAR_CUBE_GATHER.get(), 1.0F, getVoicePitch());
        }

        @Override
        protected void uncrouch() {
            stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "slam_windup");
        }

        @Override
        protected void sprung() {
            stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "slam_windup");
            playSound(ModSounds.TEAR_CUBE_JUMP.get(), 1.0F, 0.7F);
        }

        @Override
        protected void landed(LivingEntity t) {}

        /** It drops flat without the slam. */
        @Override
        protected void struckDown() {
            splat = FlyerCombatConfig.slamSplat();
            playSound(ModSounds.TEAR_CUBE_JUMP.get(), 1.0F, 0.6F);
        }

        /** Down it comes. */
        @Override
        protected void missed() {
            splat = FlyerCombatConfig.slamSplat();
            setDeltaMovement(Vec3.ZERO);
            triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "slam");
            playSound(ModSounds.TEAR_CUBE_SLAM.get(), 1.2F, 1.0F);
            if (level() instanceof ServerLevel sl) {
                double r = getBbWidth() / 2 + FlyerCombatConfig.slamReach();
                // tears thrown up all round: their own light shows in the End's dark
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.2, getZ(), 6 * getSize(), r / 2, 0.1, r / 2, 0.2);
                sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1, getZ(), 12 * getSize(), r / 2, 0.1, r / 2, 0.15);
                for (LivingEntity t : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FlyerCombatConfig.slamReach(), 0.5, FlyerCombatConfig.slamReach()),
                        t -> t == getTarget() || t instanceof Player || io.github.rowena151.endoverhaul.fray.Strays.fair(TearCube.this, t))) {
                    if (!canAttack(t) || SwingGoal.gap(TearCube.this, t) > FlyerCombatConfig.slamReach() || !hasLineOfSight(t)) continue;
                    if (t.hurt(damageSources().mobAttack(TearCube.this), (float) (getAttackDamage() * FlyerCombatConfig.slamDamage()))) {
                        Vec3 off = position().subtract(t.position());
                        t.knockback(FlyerCombatConfig.slamKnockback(), off.x, off.z);
                    }
                }
            }
        }

        @Override
        protected void gaveUp() {
            uncrouch();
        }

        @Override
        public boolean canContinueToUse() {
            return super.canContinueToUse() || splat > 0;
        }

        @Override
        public void tick() {
            if (splat > 0) splat--;
            else super.tick();
        }

        @Override
        public void stop() {
            super.stop();
            splat = 0;
            slamming = false;
        }
    }

    // ---- the tears: it sits on them, and comes up if it's pushed under ----

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return VoidDrifter.isTears(fluid);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            int size = getSize();
            if (shownSize == 0.0F || tickCount <= 1) shownSize = size;
            oShownSize = shownSize;
            if (size - shownSize > 0.9F) targetSquish = 0.8F; // it swells: up first, then out
            shownSize = Math.abs(size - shownSize) < 0.01F ? size : Mth.lerp(0.25F, shownSize, size);
        }
        if (level().isClientSide || !isAlive()) return;
        if (getFluidTypeHeight(ModFluids.VOID_TEARS_TYPE.get()) > 0.1 && !io.github.rowena151.endoverhaul.fen.VoidTearsLift.carriedDown(this)) {
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x, Math.max(v.y, 0.08), v.z);
        }
        if (mergeCooldown > 0) mergeCooldown--;
        else if ((tickCount + getId()) % 5 == 0) tryMerge();
        if (drinkCooldown > 0) drinkCooldown--;
        else if ((tickCount + getId()) % 5 == 1 && isEffectiveAi()) tryDrink();
    }

    /** The size it is drawn at (client side). */
    public float shownSize(float partialTick) {
        return shownSize == 0.0F ? getSize() : Mth.lerp(partialTick, oShownSize, shownSize);
    }

    // ---- merging ----

    /** Whether it could join another right now. */
    public boolean readyToJoin() {
        return isAlive() && !slamming && mergeCooldown == 0 && !(company != null && company.busy()) && !isLeashed() && !isPassenger() && !isVehicle();
    }

    /** Whether it and {@code other} are both ready and small enough to be one. A dungeon's cubes join only each other, and
     * two that are both named stay two. */
    public boolean canJoin(TearCube other) {
        return other != this && !leads() && !other.leads() && readyToJoin() && other.readyToJoin() && inTrial() == other.inTrial() && !(hasCustomName() && other.hasCustomName())
                && CubeMass.joined(getSize(), other.getSize(), EndOverhaulConfig.pondMergeCap()) > 0;
    }

    /** A trial wave's leader stays its own cube: taken in, it would count as fallen. */
    private boolean leads() {
        return getTags().contains(TrialCoreBlockEntity.LEAD_TAG);
    }

    private boolean inTrial() {
        return getTags().contains(TrialCoreBlockEntity.MOB_TAG);
    }

    /** Joins with one touching cube it {@link #canJoin}, the bigger one taking the other in; true if they did. */
    public boolean tryMerge() {
        if (!readyToJoin()) return false;
        for (TearCube c : level().getEntitiesOfClass(TearCube.class, getBoundingBox().inflate(0.05), this::canJoin))
            if (getSize() >= c.getSize() ? takeIn(c) : c.takeIn(this)) return true;
        return false;
    }

    private boolean takeIn(TearCube other) {
        int next = getSize() + other.getSize();
        Vec3 mid = position().lerp(other.position(), other.getSize() / (double) next);
        Vec3 at = roomFor(next, new Vec3(mid.x, Math.min(getY(), other.getY()), mid.z));
        if (at == null) at = roomFor(next, position());
        if (at == null) return false;
        if (other.isPersistenceRequired()) setPersistenceRequired();
        if (!hasCustomName() && other.hasCustomName()) setCustomName(other.getCustomName());
        float health = getHealth() + other.getHealth(); // a merge keeps the wounds of both, never heals
        if (getTarget() == null) setTarget(other.getTarget());
        trialPiece |= other.trialPiece;
        held.addAll(other.held);
        other.held.clear();
        other.discard(); // a discarded slime doesn't split
        heldChanged();
        grow(next, at);
        setHealth(Math.min(getMaxHealth(), health));
        mergeCooldown = EndOverhaulConfig.pondMergeCooldown();
        playSound(ModSounds.TEAR_CUBE_MERGE.get(), getSoundVolume(), 1.0F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + getBbHeight() / 2, getZ(), 16 * getSize(),
                getBbWidth() / 2, getBbHeight() / 2, getBbWidth() / 2, 0.2);
        return true;
    }

    /** Where at {@code at} a cube of {@code size} fits: there, or half a block up (out of a pool's dip); null if neither. */
    @Nullable
    private Vec3 roomFor(int size, Vec3 at) {
        EntityDimensions d = getType().getDimensions().scale(size);
        for (double up = 0; up <= 0.5; up += 0.5)
            if (level().noCollision(this, d.makeBoundingBox(at.x, at.y + up, at.z).deflate(1.0E-3))) return at.add(0, up, 0);
        return null;
    }

    private void grow(int size, Vec3 at) {
        setSize(size, false);
        setPos(at.x, at.y, at.z);
        triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "gulp");
    }

    /**
     * A burst cube leaves two pieces that add up to it (a slime's two to four would let merge-and-kill multiply cubes),
     * with what it held shared between them. They wait longer before they can join, or they'd fold straight back together.
     */
    public static void onSplit(MobSplitEvent e) {
        if (!(e.getParent() instanceof TearCube parent)) return;
        while (e.getChildren().size() > 2) e.getChildren().removeLast();
        int[] sizes = CubeMass.halves(parent.getSize());
        int big = CubeMass.bigShare(parent.held.size(), parent.getSize());
        for (int i = 0; i < e.getChildren().size(); i++) {
            if (!(e.getChildren().get(i) instanceof TearCube c)) continue;
            c.setSize(sizes[i], true);
            c.held.addAll(i == 0 ? parent.held.subList(0, big) : parent.held.subList(big, parent.held.size()));
            c.heldChanged();
            c.trialPiece = parent.trialPiece || parent.inTrial();
            c.setMergeCooldown(EndOverhaulConfig.pondSplitCooldown());
            c.setDrinkCooldown(TearCubeConfig.drinkTicks());
        }
    }

    // ---- drinking ----

    /** Whether it would drink now if it touched liquid. A dungeon's cubes leave the room's pools alone. */
    public boolean wantsToDrink() {
        return TearCubeConfig.drinks() && drinkCooldown == 0 && isAlive() && !slamming && getSize() < TearCubeConfig.drinkCap() && !ofDungeon() && !(company != null && company.busy())
                && EventHooks.canEntityGrief(level(), this);
    }

    /** A plain source block of Void Tears or water (nothing waterlogged), but not a brood pool: Weeping Stone drips there. */
    public boolean drinkable(BlockPos pos) {
        BlockState s = level().getBlockState(pos);
        if (!s.getFluidState().isSource()) return false;
        return s.is(Blocks.WATER) || s.is(ModFluids.VOID_TEARS_BLOCK.get()) && !drippedOn(pos);
    }

    private boolean drippedOn(BlockPos pos) {
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 0; i < UnderConfig.weepingDripReach(); i++) {
            BlockState s = level().getBlockState(m.move(Direction.UP));
            if (!s.isAir()) return s.getBlock() instanceof WeepingStoneBlock;
        }
        return false;
    }

    /** Drinks the nearest block of liquid it touches and grows a size; true if it did. */
    public boolean tryDrink() {
        if (!wantsToDrink() || !(level() instanceof ServerLevel sl)) return false;
        AABB reach = getBoundingBox().inflate(0.3, 0, 0.3).expandTowards(0, -0.4, 0);
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ), BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ)))
            if (drinkable(p) && (best == null || p.distToCenterSqr(position()) < best.distToCenterSqr(position()))) best = p.immutable();
        if (best == null) return false;
        Vec3 at = roomFor(getSize() + 1, position());
        if (at == null) return false;
        boolean water = level().getBlockState(best).is(Blocks.WATER);
        boolean closes = !water && sourcesBeside(best) >= TearCubeConfig.closesOver();
        if (!closes) level().setBlockAndUpdate(best, Blocks.AIR.defaultBlockState());
        held.add(new Drink(closes ? null : best, level().dimension().location().toString(), water));
        heldChanged();
        float before = getMaxHealth();
        grow(getSize() + 1, at);
        heal(getMaxHealth() - before);
        drinkCooldown = TearCubeConfig.drinkTicks();
        playSound(ModSounds.TEAR_CUBE_DRINK.get(), Math.max(0.8F, getSoundVolume()), 1.0F);
        sl.sendParticles(water ? ParticleTypes.SPLASH : ParticleTypes.PORTAL, best.getX() + 0.5, best.getY() + 0.9, best.getZ() + 0.5, 24, 0.35, 0.1, 0.35, 0.2);
        return true;
    }

    private int sourcesBeside(BlockPos pos) {
        int n = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            FluidState f = level().getFluidState(pos.relative(d));
            if (f.isSource() && VoidDrifter.isTears(f)) n++;
        }
        return n;
    }

    /** Lets go of all it holds: back where it drank it, or, if that is gone, at its feet if {@code here} and it can rest there. */
    private void giveBack(boolean here) {
        if (held.isEmpty()) return;
        List<Drink> all = List.copyOf(held);
        held.clear();
        heldChanged();
        if (!TearCubeConfig.givesBack() || !EventHooks.canEntityGrief(level(), this)) return;
        for (Drink d : all) {
            BlockPos to = canGoHome(d) ? d.home() : here ? restingSpot(BlockPos.containing(getX(), getY() + 0.2, getZ()), d.water()) : null;
            if (to != null) level().setBlockAndUpdate(to, (d.water() ? Blocks.WATER : ModFluids.VOID_TEARS_BLOCK.get()).defaultBlockState());
        }
    }

    /** Whether the spot is still open, and, for tears, still a pool: nobody dug its floor or rim out over a drop. */
    private boolean canGoHome(Drink d) {
        BlockPos home = d.home();
        if (home == null || !d.dimension().equals(level().dimension().location().toString()) || !level().isLoaded(home) || !open(home, d.water())) return false;
        if (d.water()) return !level().dimensionType().ultraWarm();
        if (!landsNear(home)) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) if (open(home.relative(side), false) && !landsNear(home.relative(side))) return false;
        return true;
    }

    /** Whether something within a few blocks under {@code pos} would stop falling tears. */
    private boolean landsNear(BlockPos pos) {
        for (int i = 1; i <= 4; i++) {
            BlockState s = level().getBlockState(pos.below(i));
            if (s.getFluidState().isSource() || !s.getCollisionShape(level(), pos.below(i)).isEmpty()) return true;
        }
        return false;
    }

    /** Air, or the same liquid only flowing through. */
    private boolean open(BlockPos pos, boolean water) {
        BlockState s = level().getBlockState(pos);
        return s.isAir() || !s.getFluidState().isSource() && s.is(water ? Blocks.WATER : ModFluids.VOID_TEARS_BLOCK.get());
    }

    /**
     * The block at or just under {@code feet} that liquid can stay in. Water may run, as from a bucket; Void Tears must be
     * held in on every side, or they would pour off the island and carry home whoever walks into the fall.
     */
    @Nullable
    private BlockPos restingSpot(BlockPos feet, boolean water) {
        if (water && level().dimensionType().ultraWarm()) return null;
        for (BlockPos p : List.of(feet.below(), feet)) {
            if (!open(p, water) || !holds(p.below(), water)) continue;
            boolean kept = true;
            if (!water) for (Direction d : Direction.Plane.HORIZONTAL) kept &= holds(p.relative(d), false);
            if (kept) return p;
        }
        return null;
    }

    private boolean holds(BlockPos pos, boolean water) {
        BlockState s = level().getBlockState(pos);
        FluidState f = s.getFluidState();
        return f.isEmpty() ? s.isCollisionShapeFullBlock(level(), pos) : f.isSource() && s.is(water ? Blocks.WATER : ModFluids.VOID_TEARS_BLOCK.get());
    }

    /** One that despawns puts back what it drank, so pools don't slowly empty behind players. */
    @Override
    public void checkDespawn() {
        boolean here = !isRemoved();
        super.checkDespawn();
        if (here && getRemovalReason() == RemovalReason.DISCARDED) giveBack(false);
    }

    // ---- bouncing ----

    @Override
    public void jumpFromGround() {
        super.jumpFromGround();
        AttributeInstance g = getAttribute(Attributes.GRAVITY);
        if (g != null && g.getModifier(DriftFields.MODIFIER) != null) {
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x, v.y * EndOverhaulConfig.pondFieldBounce(), v.z);
        }
    }

    // ---- what it leaves ----

    /** Only for its own tears, not for what it drank. */
    @Override
    protected int getBaseExperienceReward() {
        return Math.max(0, super.getBaseExperienceReward() - held.size());
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!isTiny() || !held.isEmpty()) return; // one that is all drunk liquid gives that back instead, or a pool would be endless cubes
        if (source.getEntity() instanceof TearFrog frog) spawnAtLocation(frog.colour().froglight());
        else if (source.getEntity() instanceof Frog) spawnAtLocation(TearFrog.Colour.PALE.froglight());
        else if (random.nextDouble() < EndOverhaulConfig.pondBottleChance()) spawnAtLocation(ModItems.VOID_TEARS_BOTTLE.get());
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return ModSounds.TEAR_CUBE_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return ModSounds.TEAR_CUBE_DEATH.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getSquishSound() {
        return ModSounds.TEAR_CUBE_SQUISH.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getJumpSound() {
        return ModSounds.TEAR_CUBE_JUMP.get();
    }

    @Override
    public void playSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        super.playSound(sound == SoundEvents.SLIME_ATTACK ? ModSounds.TEAR_CUBE_ATTACK.get() : sound, volume, pitch);
    }
}
