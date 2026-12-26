package io.github.rowena151.endoverhaul.mote;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Void Mote (bestiary sphere 1): a tiny drifting light that marks First territory. It drifts slowly about where it
 * appeared, minds a player only in passing (it opens, dims, or shuts at a bottle) and can't be hurt; a glass bottle catches it. Left alone it fades after a while.
 * The cheapest entity in the mod: a few lines of drift in {@link #aiStep()}, and no AI goal but the one that watches what a
 * player does ({@code alive/antic}).
 *
 * <p>Model (GeckoLib): it turns and bobs in a loop; one let out of a bottle rises out of it, and a wild one shrinks
 * away over its last two seconds.
 */
public class VoidMote extends AmbientCreature implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    /** The GeckoLib model is a few pixels across; the renderer draws it this many times over (the size the old sprite had). */
    public static final float MODEL_SCALE = 2.4F;
    private BlockPos home = BlockPos.ZERO;
    private Vec3 target;
    private int age;
    /** Set free from a bottle: it can't be caught again, so one bottle can't be reused to keep a well receptive. */
    private boolean released;
    /** Out of a bottle just now, whether or not it can be caught again: it rises out of it (not saved). */
    private boolean rises;
    /** Playing its last two seconds (not saved: worked out again from its age). */
    private boolean fading;
    /** The End Rod it perches on (2026-12-16): it drifts about the rod's tip and does not fade while the rod stands. */
    @javax.annotation.Nullable
    private BlockPos perch;

    public VoidMote(EntityType<? extends VoidMote> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0);
    }

    public void setHome(BlockPos pos) {
        home = pos.immutable();
    }

    public void markReleased() {
        released = true;
    }

    public void rise() {
        rises = true;
    }

    /** A mote a Mote Swarm brought (T14): it drifts after the nearest player a little. */
    private boolean swarm;

    public void setSwarm(boolean swarm) {
        this.swarm = swarm;
    }

    public boolean swarm() {
        return swarm;
    }

    public boolean released() {
        return released;
    }

    @javax.annotation.Nullable
    public BlockPos perch() {
        return perch;
    }

    public int age() {
        return age;
    }

    /**
     * Looks for an End Rod to perch on (within {@code endRods.motePerchRange}, at most {@code motesPerRod} to a rod),
     * or keeps its rod while it stands. Swarm motes follow their player instead. Public for tests.
     */
    public void checkPerch() {
        if (EndOverhaulConfig.rodMotePerchRange() <= 0) { // turned off: a mote perched before lets go and fades as usual
            perch = null;
            return;
        }
        if (perch != null && level().getBlockState(perch).is(net.minecraft.world.level.block.Blocks.END_ROD) && !swarm) return;
        perch = null;
        if (swarm) return;
        BlockPos rod = io.github.rowena151.endoverhaul.lift.EndRodUses.nearestRod(level(), blockPosition(), EndOverhaulConfig.rodMotePerchRange());
        if (rod == null) return;
        int there = level().getEntitiesOfClass(VoidMote.class, new net.minecraft.world.phys.AABB(rod).inflate(EndOverhaulConfig.rodMotePerchRange() + 2),
                m -> m != this && rod.equals(m.perch)).size();
        if (there >= EndOverhaulConfig.rodMotesPerRod()) return;
        perch = rod;
        home = rod.relative(level().getBlockState(rod).getValue(net.minecraft.world.level.block.EndRodBlock.FACING));
        target = null;
    }

    /** The Void Froglight it lingers by (ticket D): it drifts about the light and fades at {@code smallLife.froglightFadeShare} of the usual rate. */
    @javax.annotation.Nullable
    private BlockPos lure;

    @javax.annotation.Nullable
    public BlockPos lure() {
        return lure;
    }

    /** Whether the block at {@code pos} is a Void Froglight. */
    public static boolean froglightAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof io.github.rowena151.endoverhaul.pond.VoidFroglightBlock;
    }

    /**
     * Looks for a Void Froglight to linger by (within {@code smallLife.froglightLureRange}), or keeps its light while it
     * stands. A perched or swarm mote, or one let out of a bottle, goes its own way. Public for tests.
     */
    public void checkLure() {
        int range = io.github.rowena151.endoverhaul.config.SmallLifeConfig.froglightLureRange();
        if (range <= 0 || perch != null || swarm || released || !(level() instanceof net.minecraft.server.level.ServerLevel sl)) {
            lure = null;
            return;
        }
        if (lure != null && froglightAt(level(), lure) && lure.closerThan(blockPosition(), range + 4)) return;
        lure = null;
        var light = BottledVoidMoteItem.nearest(sl, blockPosition(), range, h -> h.is(ModMotes.VOID_FROGLIGHT_POI));
        if (light.isEmpty() || !froglightAt(level(), light.get())) return;
        BlockPos l = light.get();
        BlockPos spot = null;
        for (BlockPos c : new BlockPos[] {l.above(2), l.above(), l.north(), l.south(), l.east(), l.west(), l.below()})
            if (openAt(level(), c)) {
                spot = c;
                break;
            }
        if (spot == null) return; // walled in: nowhere to hang by it
        lure = l;
        home = spot;
        target = null;
    }

    /** Inside an island (End caves): under the top of its column with a roof close overhead; not on, over or under the island. */
    public static boolean inCave(Level level, BlockPos pos) {
        return io.github.rowena151.endoverhaul.crawler.SeamCrawlerSpawner.underRoof(level, pos, EndOverhaulConfig.crawlerSpawnDepth());
    }

    /** Open air a mote may sit in: no collision at the block. */
    public static boolean openAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Always: a summoned mote's NBT (no NoGravity tag) would otherwise turn its gravity on, and with no physics it sank through the ground. */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    public BlockPos home() {
        return home;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        return !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {}

    @Override
    public boolean isPickable() {
        return true; // so a bottle can be used on it
    }

    /** Client: on its way somewhere (with a little hysteresis), for the base clip. */
    private boolean moving;
    /** Ticks before it can shy from someone again. */
    private int startleCooldown;

    /** Ticks before it can be flung again. */
    private int flung;

    /** Drawn by somebody it circles: it drifts toward {@code to}, if that is open air. */
    public void drawTo(Vec3 to) {
        if (!openAt(level(), BlockPos.containing(to))) return;
        target = to;
        drawn = 5;
    }

    /** Ticks it still goes only where it is drawn. */
    private int drawn;

    /** Flung away from {@code from}, a couple of blocks through open air; it drifts back home after. */
    public void scatter(Vec3 from) {
        Vec3 off = position().subtract(from);
        if (flung > 0 || fading || off.lengthSqr() < 1.0E-4) return;
        flung = 40;
        Vec3 way = null;
        for (int tries = 0; way == null && tries < 5; tries++) {
            way = off.normalize().add(random.nextGaussian() * 0.3, random.nextGaussian() * 0.3 + 0.2, random.nextGaussian() * 0.3).normalize();
            for (int i = 1; way != null && i <= 3; i++) if (!openAt(level(), BlockPos.containing(position().add(way.scale(i))))) way = null; // it has no physics: never into a wall
        }
        if (way == null) return;
        setDeltaMovement(way.scale(0.22 + random.nextDouble() * 0.06));
        triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "startle");
        startleCooldown = 100;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo, h2 = dx * dx + dz * dz;
            double sp = Math.sqrt(h2 + dy * dy);
            // Its own drift tops out near 0.04 blocks a tick: that is what the idles carry (bob, trail streaming behind
            // its facing); the travelling lean is for being carried faster than it drifts.
            moving = moving ? sp > 0.042 : sp > 0.052;
            return;
        }
        if (flung > 0) flung--;
        else if (tickCount % 4 == 0 && io.github.rowena151.endoverhaul.config.MobLifeConfig.enabled()) {
            Player runner = level().getNearestPlayer(getX(), getY(), getZ(), io.github.rowena151.endoverhaul.config.MobLifeConfig.moteScatterRange(),
                    p -> p instanceof Player q && !q.isSpectator() && q.isSprinting());
            if (runner != null) scatter(runner.position().add(0, 1, 0));
        }
        // Shies from someone who comes right up to it (now and then, not at every step they take).
        if (startleCooldown > 0) startleCooldown--;
        else if (!fading && tickCount > RELEASE_ANIM_TICK + 30) { // not over its rise out of a bottle (released, 1.2 s)
            // by the player's eyes: a mote hangs about head height, where someone comes face to face with it
            double r2 = STARTLE_RANGE * STARTLE_RANGE;
            Player near = level().getNearestPlayer(getX(), getY(), getZ(), STARTLE_RANGE + 2,
                    p -> !p.isSpectator() && p.getEyePosition().distanceToSqr(position()) < r2);
            if (near != null) {
                triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "startle");
                startleCooldown = 100;
            }
        }
        if ((tickCount + getId()) % EndOverhaulConfig.rodMotePerchCheckTicks() == 0) {
            checkPerch();
            checkLure();
        }
        // a perched mote is held by the rod's light and does not fade; one by a Void Froglight fades slowly
        if (age <= RELEASE_ANIM_TICK || perch == null && (lure == null
                || random.nextDouble() < io.github.rowena151.endoverhaul.config.SmallLifeConfig.froglightFadeShare())) age++;
        if (age > EndOverhaulConfig.moteLifetime() && !isPersistenceRequired() && perch == null) {
            discard(); // faded
            return;
        }
        // A few ticks after it appears, so the players who can see it are already tracking it.
        // (By its saved age, so one that is unloaded and comes back doesn't rise out of its bottle again.)
        if ((released || rises) && age == RELEASE_ANIM_TICK) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "released");
        boolean going = !isPersistenceRequired() && perch == null && age >= EndOverhaulConfig.moteLifetime() - FADE_TICKS;
        if (going != fading) {
            // Also on the first tick of one loaded mid-fade; one made persistent while fading (a name tag) comes back.
            fading = going;
            if (going) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "fade");
            else stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "fade");
        }
        if (home.equals(BlockPos.ZERO)) home = blockPosition();
        if (swarm && (tickCount + getId()) % 20 == 0) {
            // A swarm mote follows a little: its home drifts a share of the way toward the nearest player each second.
            net.minecraft.world.entity.player.Player p = level().getNearestPlayer(this, EndOverhaulConfig.swarmMoteRange());
            if (p != null && !p.isSpectator()) {
                Vec3 h = Vec3.atCenterOf(home), want = p.getEyePosition().add(0, 0.5, 0);
                BlockPos next = BlockPos.containing(h.add(want.subtract(h).scale(EndOverhaulConfig.swarmFollow())));
                if (openAt(level(), next)) home = next;
            }
        }
        if (drawn > 0) drawn--;
        if (target == null || drawn == 0 && (target.distanceToSqr(position()) < 0.25 || random.nextInt(200) == 0)) {
            double r = perch != null || lure != null ? EndOverhaulConfig.rodMotePerchRoam() : EndOverhaulConfig.moteRoam();
            Vec3 next = Vec3.atCenterOf(home).add((random.nextDouble() * 2 - 1) * r, (random.nextDouble() * 2 - 1) * r * 0.4, (random.nextDouble() * 2 - 1) * r);
            // Motes avoid the End caves (never a lit path down): a mote whose home is out in the open never wanders under an island.
            // It may hang over a sleeper for a while instead.
            if (perch == null && lure == null && random.nextDouble() < io.github.rowena151.endoverhaul.config.MobLifeConfig.moteSleeperChance()) {
                var asleep = level().getEntitiesOfClass(net.minecraft.world.entity.PathfinderMob.class, getBoundingBox().inflate(8, 5, 8), m -> m.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING);
                if (!asleep.isEmpty()) next = asleep.get(random.nextInt(asleep.size())).position().add(random.nextDouble() * 1.6 - 0.8, 1.1 + random.nextDouble() * 0.7, random.nextDouble() * 1.6 - 0.8);
            }
            BlockPos at = BlockPos.containing(next);
            boolean cave = !inCave(level(), home) && inCave(level(), at);
            if (openAt(level(), at) && !cave) target = next;
            else if (target == null) target = position();
        }
        Vec3 to = target.subtract(position());
        double speed = 0.02;
        setDeltaMovement(getDeltaMovement().scale(0.9).add(to.normalize().scale(speed * 0.2)));
        // It has no facing of its own: turned (slowly) toward its way, so its trail streams behind it when it goes.
        Vec3 v = getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1.0E-5) {
            float want = (float) (net.minecraft.util.Mth.atan2(v.z, v.x) * (180 / Math.PI)) - 90;
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), want, 6));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "void_mote";
    /** The tick of its life a released mote plays "released" on. */
    static final int RELEASE_ANIM_TICK = 3;
    /** The length of the "fade" animation, played out before a wild mote goes. */
    static final int FADE_TICKS = 40;
    /** How close (blocks) someone comes before it shies (an animation only: it does not flee). */
    private static final double STARTLE_RANGE = 1.5;
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "drift", "drift_pulse", "drift_gyre", "drift_flutter", "drift_peer", "drift_play");
    private static final software.bernie.geckolib.animation.RawAnimation FOLLOW = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "follow");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // Drifting: one of its idles (a pulse, its lattice opening, a nervous flutter, a peer, its sparks at play);
        // going faster than it drifts, it leans into its way with its trail streaming, at the pace it goes.
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 8, state -> {
            state.setControllerSpeed(moving ? io.github.rowena151.endoverhaul.anim.Anims.gait(this, 1.2, 0.7F, 1.6F) : 1.0F);
            return state.setAndContinue(moving ? FOLLOW : IDLES.pick(this));
        }));
        // What it does about a player (alive/antic), over its drifting and under the rest.
        software.bernie.geckolib.animation.AnimationController<VoidMote> moods =
                new software.bernie.geckolib.animation.AnimationController<>(this, io.github.rowena151.endoverhaul.anim.Anims.MOOD, 3, state ->
                        state.getController().isPlayingTriggeredAnimation() ? software.bernie.geckolib.animation.PlayState.CONTINUE : software.bernie.geckolib.animation.PlayState.STOP);
        moods.receiveTriggeredAnimations();
        io.github.rowena151.endoverhaul.anim.Anims.antics(this, MODEL, moods);
        controllers.add(moods);
        software.bernie.geckolib.animation.AnimationController<VoidMote> actions =
                new software.bernie.geckolib.animation.AnimationController<>(this, io.github.rowena151.endoverhaul.anim.Anims.ACTION, 0,
                        state -> software.bernie.geckolib.animation.PlayState.STOP);
        actions.triggerableAnim("released", io.github.rowena151.endoverhaul.anim.Anims.once(MODEL, "released"));
        actions.triggerableAnim("bottled", io.github.rowena151.endoverhaul.anim.Anims.once(MODEL, "bottled"));
        actions.triggerableAnim("startle", io.github.rowena151.endoverhaul.anim.Anims.once(MODEL, "startle"));
        actions.triggerableAnim("fade", io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "fade")); // stays gone until it is removed
        controllers.add(actions);
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE) || released) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get())));
        level().playSound(null, blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 0.6F, 1.6F);
        io.github.rowena151.endoverhaul.anim.Parting.leave(this, "bottled", 19, player.getEyePosition().add(player.getLookAngle().scale(0.7)).add(0, -0.45, 0), 19); // drawn into the bottle
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return !isPersistenceRequired() && perch == null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Home", home.asLong());
        tag.putInt("Age", age);
        tag.putBoolean("Released", released);
        tag.putBoolean("Swarm", swarm);
        if (perch != null) tag.putLong("Perch", perch.asLong());
        if (lure != null) tag.putLong("Lure", lure.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = BlockPos.of(tag.getLong("Home"));
        age = tag.getInt("Age");
        released = tag.getBoolean("Released");
        swarm = tag.getBoolean("Swarm");
        perch = tag.contains("Perch") ? BlockPos.of(tag.getLong("Perch")) : null;
        lure = tag.contains("Lure") ? BlockPos.of(tag.getLong("Lure")) : null;
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    /** Client-side alpha: a mote fades in over its first second in view. */
    public float fade(float partial) {
        return Math.min(1F, (tickCount + partial) / 20F);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_MOTE_AMBIENT.get(); // a faint chime: it fades in with its sound, out the same way
    }

    /** Now and then: with a few of them about, vanilla's pace never lets it be quiet. */
    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_MOTE_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_MOTE_DEATH.get();
    }
}
