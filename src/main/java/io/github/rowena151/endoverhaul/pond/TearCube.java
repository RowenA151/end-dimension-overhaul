package io.github.rowena151.endoverhaul.pond;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;

/**
 * The Tear Cube (bestiary sphere 2): a hopping cube of void tears that pulled itself out of a pool. A slime in body:
 * it hops at players, bites, and splits when killed. Two cubes of one size that touch merge into the next size up (to
 * {@code tearPond.mergeCap}), after a short wait. It stands on void tears, bounces higher in a Drift field, and the
 * small ones are Tear Frog food: eaten by a Tear Frog it leaves a Void Froglight in the frog's colour (by a vanilla
 * frog, the pale one). A glass bottle catches a tiny one as a Bottle of Void Tears ({@code smallLife.tearCubeBottling}).
 */
public class TearCube extends Slime implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private int mergeCooldown;

    public TearCube(EntityType<? extends TearCube> type, Level level) {
        super(type, level);
        mergeCooldown = EndOverhaulConfig.pondMergeCooldown();
    }

    public int mergeCooldown() {
        return mergeCooldown;
    }

    public void setMergeCooldown(int ticks) {
        mergeCooldown = Math.max(0, ticks);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MergeCooldown", mergeCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mergeCooldown = tag.getInt("MergeCooldown");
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
        if (held.is(net.minecraft.world.item.Items.GLASS_BOTTLE) && isTiny() && isAlive()
                && io.github.rowena151.endoverhaul.config.SmallLifeConfig.tearCubeBottling()) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, new net.minecraft.world.item.ItemStack(ModItems.VOID_TEARS_BOTTLE.get())));
            playSound(net.minecraft.sounds.SoundEvents.BOTTLE_FILL, 1.0F, 0.7F);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 0.2, getZ(), 12, 0.2, 0.2, 0.2, 0.1);
            discard();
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
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle", "idle_wobble", "idle_swirl", "idle_settle");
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
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "land", "hurt"));
    }

    /** Runs just before the move control in the same tick: crouches a few ticks ahead of a hop, splats on landing. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean grounded = onGround();
        if (grounded && !wasGrounded && isAlive()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "land");
        if (!grounded && wasGrounded) stopCrouch(); // it hopped (or was knocked up): the hop takes over
        wasGrounded = grounded;
        // its own control (getMoveControl() is the vehicle's while it rides a mob)
        if (!(moveControl instanceof io.github.rowena151.endoverhaul.mixin.SlimeMoveControlAccessor control)) return;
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
        if (getHealth() < before && getHealth() > 0.0F) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
    }

    // ---- the tears: it sits on them, and comes up if it's pushed under ----

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return VoidDrifter.isTears(fluid);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (getFluidTypeHeight(ModFluids.VOID_TEARS_TYPE.get()) > 0.1) {
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x, Math.max(v.y, 0.08), v.z);
        }
        if (mergeCooldown > 0) mergeCooldown--;
        else if ((tickCount + getId()) % 5 == 0) tryMerge();
    }

    // ---- merging ----

    /** The size two touching cubes of {@code size} merge into, or 0 if they don't (sizes go 1, 2, 4). */
    public static int mergedSize(int size) {
        int next = size * 2;
        return next <= EndOverhaulConfig.pondMergeCap() ? next : 0;
    }

    /** Merges with one touching cube of the same size that is also ready; true if it did. */
    public boolean tryMerge() {
        int next = mergedSize(getSize());
        if (next == 0 || mergeCooldown > 0 || isLeashed() || isPassenger() || isVehicle()) return false;
        List<TearCube> touching = level().getEntitiesOfClass(TearCube.class, getBoundingBox().inflate(0.05),
                c -> c != this && c.isAlive() && c.getSize() == getSize() && c.mergeCooldown == 0 && !c.isLeashed() && !c.isPassenger() && !c.isVehicle());
        if (touching.isEmpty()) return false;
        TearCube other = touching.get(0);
        Vec3 mid = position().add(other.position()).scale(0.5);
        double y = Math.min(getY(), other.getY());
        if (other.isPersistenceRequired()) setPersistenceRequired();
        if (!hasCustomName() && other.hasCustomName()) setCustomName(other.getCustomName());
        float health = getHealth() + other.getHealth(); // a merge keeps the wounds of both, never heals
        other.discard(); // a discarded slime doesn't split
        setSize(next, false);
        setHealth(Math.min(getMaxHealth(), health));
        setPos(mid.x, y, mid.z);
        mergeCooldown = EndOverhaulConfig.pondMergeCooldown();
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_CUBE_MERGE.get(), getSoundVolume(), 1.0F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + getBbHeight() / 2, getZ(), 16 * getSize(),
                getBbWidth() / 2, getBbHeight() / 2, getBbWidth() / 2, 0.2);
        return true;
    }

    /** The pieces of a split cube wait longer before they can merge, or they'd fold straight back together. */
    public static void onSplit(MobSplitEvent e) {
        if (!(e.getParent() instanceof TearCube)) return;
        // Always two halves: a merged cube must not split into more than it was made of, or merge-and-kill multiplies cubes.
        while (e.getChildren().size() > 2) e.getChildren().removeLast();
        for (var child : e.getChildren()) if (child instanceof TearCube c) c.setMergeCooldown(EndOverhaulConfig.pondSplitCooldown());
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

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!isTiny()) return;
        if (source.getEntity() instanceof TearFrog frog) spawnAtLocation(frog.colour().froglight());
        else if (source.getEntity() instanceof Frog) spawnAtLocation(TearFrog.Colour.PALE.froglight());
        else if (random.nextDouble() < EndOverhaulConfig.pondBottleChance()) spawnAtLocation(ModItems.VOID_TEARS_BOTTLE.get());
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_CUBE_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_CUBE_DEATH.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getSquishSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_CUBE_SQUISH.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getJumpSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_CUBE_JUMP.get();
    }

    @Override
    public void playSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        super.playSound(sound == net.minecraft.sounds.SoundEvents.SLIME_ATTACK ? io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_CUBE_ATTACK.get() : sound, volume, pitch);
    }
}
