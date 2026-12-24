package io.github.rowena151.endoverhaul.aberrant;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.config.AberrantConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * An Aberrant Enderman (bestiary sphere 2): what a First becomes when a domain closes over it. It looks like an
 * Enderman seamed with the First's teal, and the First, who attack nothing else, mourn it and hunt it.
 * <p>
 * It hunts (audit 2 ticket E): a player it sees within {@code aberrant.sightRange} is enough, no stare needed. Its
 * attack is a telegraphed blink-strike (see {@link AberrantBlinkGoal}): for {@code blinkWindup} ticks
 * sparks stream off it and pile up into its shape behind you, where it screams, then it lands there and swings; step
 * away from there and it hits nothing and stands dazed, taking {@code dazeDamageScale} times the damage. Every {@code shriekCooldown} ticks it wails, rising,
 * then shrieks Darkness on players close by; an Echo Shard held keeps it off. Persistent ones (every converted First)
 * stand harmless on Peaceful instead of being deleted.
 */
public class Aberrant extends EnderMan {
    /** Moods, synced so the model can show them: none, marking a blink's landing spot, dazed by a miss, wailing before a shriek. */
    public static final byte NONE = 0, MARKING = 1, DAZED = 2, WAILING = 3;
    private static final EntityDataAccessor<Byte> DATA_MOOD = SynchedEntityData.defineId(Aberrant.class, EntityDataSerializers.BYTE);

    /** What its claws are doing, synced for the model: nothing, the right (or left) arm drawn back, raking, or a stumble after a miss. */
    public static final byte CLAW_REST = 0, CLAW_RIGHT_BACK = 1, CLAW_RIGHT = 2, CLAW_LEFT_BACK = 3, CLAW_LEFT = 4, CLAW_MISS = 5;
    /** Where it will stand after the blink it winds up, for its half-there copy ({@link #MARKING} only). */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_MARK = SynchedEntityData.defineId(Aberrant.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Byte> DATA_CLAW = SynchedEntityData.defineId(Aberrant.class, EntityDataSerializers.BYTE);
    /** Client side: when its claws last changed (tickCount). */
    private int clawAt;
    /** Server side: ticks until its claws come to rest. */
    private int clawRest;

    private int moodTicks;
    @Nullable private Vec3 mark;
    @Nullable private LivingEntity markTarget;
    /** Where it reckoned its target would have walked to, and where that walk goes on to past it; null for one that stood still. */
    @Nullable private Vec3 ledFrom, ledTo;
    private long lastBlink = Long.MIN_VALUE / 2, lastShriek = Long.MIN_VALUE / 2, huntSince = -1;
    @Nullable private Boolean lastBlinkHit;

    public Aberrant(EntityType<? extends Aberrant> type, Level level) {
        super(type, level);
    }

    /** The First {@code f} becomes an Aberrant where it stands; null if another mod refused the change. */
    @Nullable
    public static Aberrant convert(ServerLevel level, TheFirst f) {
        if (!f.isAlive() || !net.neoforged.neoforge.event.EventHooks.canLivingConvert(f, ModAberrant.ABERRANT.get(), t -> {})) return null;
        Aberrant a = f.convertTo(ModAberrant.ABERRANT.get(), false);
        if (a == null) return null;
        a.setPersistenceRequired(); // the story stays where it happened
        // Its well loses a member; the village is less.
        var heart = f.heart();
        if (heart != null) heart.lost(f.getUUID());
        level.sendParticles(ModWeather.VOID_SPARK.get(), a.getX(), a.getY() + 1.5, a.getZ(), 40, 0.3, 1.0, 0.3, 0.05);
        level.playSound(null, a.blockPosition(), ModSounds.ABERRANT_SCREAM.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        net.neoforged.neoforge.event.EventHooks.onLivingConvert(f, a);
        return a;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_MOOD, NONE);
        b.define(DATA_CLAW, CLAW_REST);
        b.define(DATA_MARK, new org.joml.Vector3f());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_CLAW.equals(key)) clawAt = tickCount;
        if (DATA_MOOD.equals(key)) moodAt = tickCount;
    }

    /** Client: where its half-there copy stands while it winds up a blink, else null. */
    @Nullable
    public Vec3 copyAt() {
        return mood() == MARKING ? new Vec3(entityData.get(DATA_MARK)) : null;
    }

    /** Client: how solid that copy is by now, 0 to 1. */
    public float copySolid(float partial) {
        return net.minecraft.util.Mth.clamp((tickCount - moodAt + partial) / AberrantConfig.blinkWindup(), 0, 1);
    }

    private int moodAt;

    /** What its claws are doing (synced). */
    public byte claw() {
        return entityData.get(DATA_CLAW);
    }

    /** Ticks since its claws last changed (client side, for the model). */
    public float clawAge(float age) {
        return Math.max(0, age - clawAt);
    }

    private static byte clawOf(String clip) {
        return switch (clip) {
            case "right_back" -> CLAW_RIGHT_BACK;
            case "right" -> CLAW_RIGHT;
            case "left_back" -> CLAW_LEFT_BACK;
            case "left" -> CLAW_LEFT;
            default -> CLAW_MISS;
        };
    }

    /** Its claws, at whoever is in reach: the right, and if that lands the left. */
    private final class ClawGoal extends SwingGoal {
        ClawGoal() {
            super(Aberrant.this, 1.0,
                    Swing.of(MobCombatConfig.ABERRANT_CLAW, "right_back", "right", "miss", 3, ModSounds.ABERRANT_WINDUP, ModSounds.ABERRANT_CLAW).then(1),
                    Swing.of(MobCombatConfig.ABERRANT_SECOND, "left_back", "left", "miss", 3, null, ModSounds.ABERRANT_CLAW).asFollowUp());
        }

        @Override
        protected boolean maySwing() {
            return mood() == NONE;
        }

        @Override
        protected void clip(String name) {
            byte c = clawOf(name);
            entityData.set(DATA_CLAW, c);
            clawRest = c == CLAW_RIGHT || c == CLAW_LEFT ? 10 : c == CLAW_MISS ? MobCombatConfig.ABERRANT_CLAW.get().miss() : MobCombatConfig.MOST_WINDUP + 5;
        }

        /** Its arms are posed straight from its state, with nothing to blend in. */
        @Override
        protected int seenAfter() {
            return 0;
        }

        @Override
        protected void stopClip(String name) {
            entityData.set(DATA_CLAW, CLAW_REST);
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // Its own wound-up claws in place of the Enderman's hit on touch.
        goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal);
        goalSelector.addGoal(2, new ClawGoal());
        // Above the Enderman's freeze-when-stared-at (1) and its melee (2): a blink or a shriek once started plays out.
        goalSelector.addGoal(0, new AberrantBlinkGoal(this));
        // It hunts what it sees; no stare needed.
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> AberrantConfig.huntBySight() && p.distanceToSqr(this) <= AberrantConfig.sightRange() * AberrantConfig.sightRange()));
    }

    /** Its mood (synced): {@link #NONE}, {@link #MARKING}, {@link #DAZED} or {@link #WAILING}. */
    public byte mood() {
        return entityData.get(DATA_MOOD);
    }

    public boolean dazed() {
        return mood() == DAZED;
    }

    /** Ticks its present mood has left (server). */
    public int moodTicks() {
        return moodTicks;
    }

    /** Whether its last blink-strike that landed found its target (null before its first; server). */
    @Nullable
    public Boolean lastBlinkHit() {
        return lastBlinkHit;
    }

    /** The marked landing spot of a blink being wound up (server), or null. */
    @Nullable
    public Vec3 mark() {
        return mood() == MARKING ? mark : null;
    }

    private void setMood(byte m, int ticks) {
        if (m == NONE && markTarget != null) AttackTurns.release(this, markTarget);
        entityData.set(DATA_MOOD, m);
        moodTicks = ticks;
        if (m != MARKING) {
            mark = null;
            markTarget = null;
        }
    }

    /** A player it may hunt (alive, in this level, not a spectator or in creative, and not on Peaceful), or the creature it fights. */
    public boolean huntable(@Nullable LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.Mob m) return m.isAlive() && m.level() == level() && io.github.rowena151.endoverhaul.fray.Frays.foe(this) == m;
        return e instanceof Player p && p.isAlive() && !p.isRemoved() && p.level() == level() && !p.isSpectator() && !p.getAbilities().instabuild
                && level().getDifficulty() != Difficulty.PEACEFUL;
    }

    /** Game ticks since it started hunting its present target (0 if it is not hunting). */
    public long huntedFor() {
        return huntSince < 0 ? 0 : level().getGameTime() - huntSince;
    }

    public boolean blinkReady() {
        long now = level().getGameTime();
        return huntedFor() >= AberrantConfig.firstBlinkDelay() && AberrantRules.ready(now, lastBlink, AberrantConfig.blinkCooldown());
    }

    boolean shriekReady() {
        long now = level().getGameTime();
        return huntedFor() >= AberrantConfig.shriekCooldown() && AberrantRules.ready(now, lastShriek, AberrantConfig.shriekCooldown());
    }

    /**
     * Starts a blink-strike on {@code target}: marks a clear spot behind it (or round it), screams there, and lands
     * after {@code blinkWindup} ticks. False if there is no clear spot (it tries again after a short wait).
     */
    public boolean beginBlink(LivingEntity target) {
        if (!(level() instanceof ServerLevel sl)) return false;
        // where they will be if they walk on: somebody who comes at it would otherwise be out of its reach every time
        Vec3 walk = walk(target), there = walkedOn(target, walk);
        boolean led = there.subtract(target.position()).horizontalDistanceSqr() > 0.25;
        Vec3 spot = landingSpot(target, there);
        if (spot == null && led) {
            led = false;
            spot = landingSpot(target, target.position());
        }
        if (spot == null) {
            lastBlink = level().getGameTime() - AberrantConfig.blinkCooldown() / 2; // no room: try again a little later
            return false;
        }
        entityData.set(DATA_MARK, spot.toVector3f());
        setMood(MARKING, AberrantConfig.blinkWindup());
        mark = spot;
        markTarget = target;
        ledFrom = led ? there : null;
        ledTo = led ? target.position().add(walk) : null;
        getNavigation().stop();
        sl.playSound(null, spot.x, spot.y, spot.z, ModSounds.ABERRANT_SCREAM.get(), SoundSource.HOSTILE, 1.2F, 1.1F);
        return true;
    }

    /** Starts the wail before a shriek; it goes off after {@code shriekWindup} ticks. */
    public void beginShriek() {
        setMood(WAILING, AberrantConfig.shriekWindup());
        getNavigation().stop();
        level().playSound(null, getX(), getY(), getZ(), ModSounds.ABERRANT_WAIL.get(), SoundSource.HOSTILE, 1.5F, AberrantRules.wailPitch(moodTicks,
                AberrantConfig.shriekWindup(), 0.6F, 1.3F));
    }

    /** Holds a mood with no end for the screenshot tour (its AI is off there, so timers never run). */
    public void holdMood(byte m, @Nullable Vec3 spot) {
        setMood(m, Integer.MAX_VALUE);
        if (m == MARKING) {
            mark = spot;
            if (spot != null) entityData.set(DATA_MARK, spot.toVector3f());
        }
    }

    /** Blocks before it at which somebody who comes at it is reckoned to stop. */
    private static final double STOP = 1.5;
    /** The fastest walk it reckons with, blocks a tick: a sprint with jumps. A shove or a dive for a moment is no walk. */
    private static final double FASTEST = 0.4;

    /** How far {@code t} goes until the strike lands if it walks on as it does now, nobody in its way. A glider is not reckoned with. */
    private Vec3 walk(LivingEntity t) {
        if (t.isFallFlying()) return Vec3.ZERO;
        // a creature's own movement is already slowed by the ground when it is read; what it really went last tick is not
        Vec3 walk = t instanceof Player ? t.getKnownMovement() : new Vec3(t.getX() - t.xo, 0, t.getZ() - t.zo);
        double speed = walk.horizontalDistance(), way = Math.min(Math.min(speed, FASTEST) * (AberrantConfig.blinkWindup() - 1) * AberrantConfig.blinkLead(), AberrantConfig.blinkMaxRange());
        return speed < 1.0E-3 ? Vec3.ZERO : new Vec3(walk.x / speed * way, 0, walk.z / speed * way);
    }

    /** Where {@code t} will stand after {@code walk}: a step up or down at a time, as far as the first wall. */
    private Vec3 walkedOn(LivingEntity t, Vec3 walk) {
        double[] on = AberrantRules.ahead(t.getX() - getX(), t.getZ() - getZ(), walk.x, walk.z, 1, STOP);
        Vec3 way = new Vec3(on[0], 0, on[1]), at = t.position();
        int steps = Mth.ceil(way.length() / 0.3);
        for (int i = 0; i < steps; i++) {
            Vec3 next = at.add(way.x / steps, 0, way.z / steps);
            if (!fits(t, next)) next = next.add(0, 1, 0);
            else if (fits(t, next.add(0, -1, 0)) && !fits(t, next.add(0, -1.5, 0))) next = next.add(0, -1, 0);
            if (!fits(t, next)) break;
            at = next;
        }
        return at;
    }

    private boolean fits(LivingEntity t, Vec3 at) {
        return level().noCollision(t, t.getBoundingBox().move(at.subtract(t.position())).deflate(1.0E-3));
    }

    /** Whether it would see a target standing {@code there} from {@code spot}: with a wall between them the strike is always a miss. */
    private boolean clear(LivingEntity t, Vec3 there, Vec3 spot) {
        return level().clip(new net.minecraft.world.level.ClipContext(spot.add(0, getEyeHeight(), 0), there.add(0, t.getEyeHeight(), 0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /** A clear spot to land: {@code blinkBehind} blocks behind the target once it is {@code there}, else turned round it; null if none is clear. */
    @Nullable
    private Vec3 landingSpot(LivingEntity t, Vec3 there) {
        for (int turn : AberrantRules.TURNS) {
            double[] xz = AberrantRules.behind(there.x, there.z, t.getYHeadRot(), AberrantConfig.blinkBehind(), turn);
            BlockPos col = BlockPos.containing(xz[0], there.y, xz[1]);
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos feet = col.above(dy);
                if (!level().getBlockState(feet.below()).isFaceSturdy(level(), feet.below(), net.minecraft.core.Direction.UP)) continue;
                Vec3 at = new Vec3(xz[0], feet.getY(), xz[1]);
                if (!level().getWorldBorder().isWithinBounds(BlockPos.containing(at))) continue;
                if (!level().getFluidState(feet).isEmpty()) continue;
                if (level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at)) && clear(t, there, at)) return at;
            }
        }
        return null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (claw() != CLAW_REST && --clawRest <= 0) entityData.set(DATA_CLAW, CLAW_REST);
        // On Peaceful it stands harmless: no hunt, no blink, no shriek.
        if (sl.getDifficulty() == Difficulty.PEACEFUL) {
            if (getTarget() instanceof Player) setTarget(null);
            if (mood() != NONE) setMood(NONE, 0);
            return;
        }
        byte m = mood();
        if (m == NONE) return;
        getNavigation().stop();
        if (--moodTicks > 0) {
            if (m == WAILING && moodTicks % 10 == 0)
                sl.playSound(null, getX(), getY(), getZ(), ModSounds.ABERRANT_WAIL.get(), SoundSource.HOSTILE, 1.5F,
                        AberrantRules.wailPitch(moodTicks, AberrantConfig.shriekWindup(), 0.6F, 1.3F));
            if (m == MARKING && markTarget != null) getLookControl().setLookAt(markTarget, 30.0F, 30.0F);
            return;
        }
        if (m == MARKING) land(sl);
        else if (m == WAILING) shriek(sl);
        else setMood(NONE, 0);
    }

    /** The wind-up is over: it lands on the mark and swings; a target that stepped out of it leaves it dazed. */
    private void land(ServerLevel sl) {
        Vec3 spot = mark;
        LivingEntity t = markTarget;
        lastBlink = sl.getGameTime();
        setMood(NONE, 0);
        if (spot == null || !level().noCollision(this, getDimensions(getPose()).makeBoundingBox(spot))) return; // something filled the mark
        // The teleport event, as an Enderman's own teleport fires it: a Pinstone field (docs/19) holds it where it is.
        if (net.neoforged.neoforge.event.EventHooks.onEnderTeleport(this, spot.x, spot.y, spot.z).isCanceled()) return;
        Vec3 from = position();
        sl.sendParticles(ModWeather.VOID_SPARK.get(), from.x, from.y + 1.4, from.z, 24, 0.3, 0.9, 0.3, 0.05);
        sl.playSound(null, from.x, from.y, from.z, ModSounds.ABERRANT_BLINK.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        teleportTo(spot.x, spot.y, spot.z);
        gameEvent(GameEvent.TELEPORT);
        sl.playSound(null, spot.x, spot.y, spot.z, ModSounds.ABERRANT_BLINK.get(), SoundSource.HOSTILE, 1.0F, 0.8F);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), spot.x, spot.y + 1.0, spot.z, 40, 0.3, 0.8, 0.3, 0.06);
        // A wall between them (the player ducked behind cover) is a dodge too: no strike through blocks.
        boolean hit = t != null && huntable(t) && hasLineOfSight(t) && !AberrantRules.dodged(t.getX() - spot.x, t.getY() - spot.y, t.getZ() - spot.z, AberrantConfig.blinkReach())
                && (ledFrom == null || ledTo == null || AberrantRules.off(t.getX(), t.getZ(), ledFrom.x, ledFrom.z, ledTo.x, ledTo.z) <= AberrantConfig.blinkLedReach());
        lastBlinkHit = hit;
        if (t != null) lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
        swing(InteractionHand.MAIN_HAND);
        if (hit) {
            float dmg = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * AberrantConfig.blinkDamageScale());
            if (dmg > 0 && t.hurt(damageSources().mobAttack(this), dmg)) {
                setLastHurtMob(t);
                t.knockback(0.4, spot.x - t.getX(), spot.z - t.getZ());
            }
        } else {
            // It claws at whoever stands there, dazed or not.
            LivingEntity other = io.github.rowena151.endoverhaul.fray.Strays.in(this, t, getBoundingBox().inflate(0.5, 0, 0.5)).stream().findFirst().orElse(null);
            if (other != null) other.hurt(damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * AberrantConfig.blinkDamageScale()));
        }
        if (!hit && AberrantConfig.dazeTicks() > 0) {
            setMood(DAZED, AberrantConfig.dazeTicks());
            sl.playSound(null, spot.x, spot.y, spot.z, ModSounds.ABERRANT_HURT.get(), SoundSource.HOSTILE, 0.8F, 0.5F);
        }
    }

    /** The wail is over: Darkness on every huntable player within shriekRadius who holds no Echo Shard. */
    private void shriek(ServerLevel sl) {
        lastShriek = sl.getGameTime();
        setMood(NONE, 0);
        sl.playSound(null, getX(), getY(), getZ(), ModSounds.ABERRANT_SHRIEK.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        sl.playSound(null, getX(), getY(), getZ(), ModSounds.ABERRANT_SCREAM.get(), SoundSource.HOSTILE, 1.5F, 0.7F);
        for (int i = 0; i < 3; i++) sl.sendParticles(new ShriekParticleOption(i * 5), getX(), getEyeY() + 0.3, getZ(), 1, 0, 0, 0, 0);
        sl.sendParticles(ModWeather.WELL_HAZE.get(), getX(), getEyeY(), getZ(), 40, 0.2, 0.2, 0.2, 0.3); // the dark pours out of it
        for (Player p : shriekVictims()) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, AberrantConfig.shriekTicks(), 0, false, false), this);
    }

    /** Players its shriek would darken now: huntable, within shriekRadius and holding no Echo Shard (when that wards). */
    public java.util.List<Player> shriekVictims() {
        double r = AberrantConfig.shriekRadius();
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(r), p -> huntable(p) && p.distanceToSqr(this) <= r * r && !warded(p));
    }

    /** Whether {@code p} holds an Echo Shard, the First's mourning token, and the shriek spares it. */
    public static boolean warded(Player p) {
        return AberrantConfig.echoShardWards() && (p.getMainHandItem().is(Items.ECHO_SHARD) || p.getOffhandItem().is(Items.ECHO_SHARD));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        byte m = mood();
        if (m == MARKING && mark != null) {
            // It comes apart and pours itself across: sparks stream off its body and pile up into its shape where it will stand.
            for (int i = 0; i < 5; i++) {
                double up = random.nextDouble() * getBbHeight(), x = random.nextGaussian() * 0.2, z = random.nextGaussian() * 0.2;
                io.github.rowena151.endoverhaul.combat.Effort.spark(sl, position().add(x, up, z), mark.add(x, up, z));
            }
            sl.sendParticles(ModWeather.VOID_SPARK.get(), mark.x, mark.y + getBbHeight() / 2, mark.z, 5, 0.15, getBbHeight() / 4, 0.15, 0.01);
            io.github.rowena151.endoverhaul.combat.Effort.rake(sl, random, mark, mark.add(0, 1, 0), 1.2, 2);
        } else if (m == DAZED && tickCount % 4 == 0) {
            sl.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getEyeY() + 0.5, getZ(), 3, 0.3, 0.1, 0.3, 0.0);
        } else if (m == WAILING && tickCount % 3 == 0) {
            sl.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 2.0, getZ(), 1, 0.4, 0.4, 0.4, 0.02);
            io.github.rowena151.endoverhaul.combat.Effort.gather(sl, random, getEyePosition(), 2.5, 8); // it draws breath to scream
        }
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        LivingEntity old = getTarget();
        super.setTarget(target);
        if (level().isClientSide) return;
        if (target == null) huntSince = -1;
        else if (target != old || huntSince < 0) huntSince = level().getGameTime();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, AberrantRules.damageTaken(amount, dazed(), AberrantConfig.dazeDamageScale()));
    }

    /** Dazed or marking, it does not blink away from a blow (a dodged strike leaves it open). */
    @Override
    protected boolean teleport() {
        if (mood() == DAZED || mood() == MARKING) return false;
        return super.teleport();
    }

    /** A persistent Aberrant (every converted First) stays on Peaceful, harmless; a summoned one goes as monsters do. */
    @Override
    public boolean shouldDespawnInPeaceful() {
        return !(AberrantConfig.keepOnPeaceful() && isPersistenceRequired());
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isCreepy() ? ModSounds.ABERRANT_SCREAM.get() : ModSounds.ABERRANT_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ABERRANT_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return ModSounds.ABERRANT_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.ABERRANT_STEP.get(), 0.5F, 1.0F);
    }

    /** Its own stare, heard only by who it stares at (vanilla's plays the Enderman's). */
    @Override
    public void playStareSound() {
        if (isSilent() || tickCount < nextStare) return;
        nextStare = tickCount + 400;
        level().playLocalSound(getX(), getEyeY(), getZ(), ModSounds.ABERRANT_STARE.get(), getSoundSource(), 2.5F, 1.0F, false);
    }

    private int nextStare;
}
