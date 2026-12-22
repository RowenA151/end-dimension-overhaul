package io.github.rowena151.endoverhaul.onlooker;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Onlooker (docs/19, "seen often, and worth finding"): one eye about two blocks across, a violet iris, a pupil
 * that is a hole into the void, no body, a trail of fading lines behind it and a lid that never closes. Common in the
 * Wastes, high up. Passive. All Onlookers share one sight ({@link OnlookerLedger}):
 * <ul>
 * <li>Sneak and hold its gaze for {@code gazeTicks} within {@code gazeRange} and it draws your levels into your
 * ledger, about two a second; hold it standing and it pays them back. A glance does nothing.</li>
 * <li>Die within its sight and your whole bar goes to your ledger.</li>
 * <li>It looks at the player it watches; when something hostile comes within {@code warnRange} of them it looks at
 * that instead (the warning).</li>
 * <li>It stays within {@code lingerRange} of the last place a player paid into it for {@code lingerTicks}.</li>
 * <li>Endermen it sees turn and walk away. Stray orbs with no player near drift up into it; hit, it spills a quarter
 * and blinks away; killed, the rest pours out. It shadows a Hollow ahead of watching any player.</li>
 * </ul>
 * Ethereal: a wild one is not saved; one a player is keeping (lingering), a named one, or one made to persist is.
 */
public class Onlooker extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered {
    /** What it is doing, synced for its clips. */
    public static final byte IDLE = 0, WATCH = 1, WARN = 2, DRAW = 3, PAY = 4, SHADOW = 5;
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Onlooker.class, EntityDataSerializers.BYTE);

    /** Ticks a gaze may flicker off (a turning head, a jittering hand) and still count as held. */
    static final int GAZE_GRACE = 4;
    /** Ticks a transfer's look (drawing or paying) stays after the last level moved. */
    private static final int TRANSFER_HOLD = 14;

    public Onlooker(EntityType<? extends Onlooker> type, Level level) {
        super(type, level);
        setNoGravity(true);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && hp.getBaseValue() != OnlookerConfig.health()) {
            hp.setBaseValue(OnlookerConfig.health());
            setHealth(getMaxHealth());
        }
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.1).add(Attributes.FLYING_SPEED, 0.1)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, IDLE);
    }

    public byte state() {
        return entityData.get(STATE);
    }

    private void setState(byte s) {
        if (state() != s) entityData.set(STATE, s);
    }

    // ---- body: it floats, never falls, never takes fall damage ----

    /** It hangs in the air whatever /summon or a save says (constructor settings are overwritten by NBT). */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    /** A drifting eye is not crushed by walls or crowds and does not drown. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)
            || source.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING)
            || source.is(net.minecraft.world.damagesource.DamageTypes.DROWN)
            || super.isInvulnerableTo(source);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** It is all eye: the body turns with the look, so the whole eye faces what it watches. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = yHeadRot;
                yBodyRotO = yHeadRotO;
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return 180;
    }

    /** It drifts by its own steering ({@link #steer}): velocity straight into the air, with drag. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true; // it hangs in the open sky: no light or ground rule
    }

    // ---- what it does, every tick (NoAI or not: the shared sight is not an AI goal) ----

    /** The player it watches, a Hollow it shadows, and the threat it is looking at instead; null when none. */
    @Nullable
    private Entity focus, lookAt;
    @Nullable
    private Hollow hollow;
    private int transferHold;
    /** Each player holding its gaze: since when and in which mode, and what the last step told them. */
    private final Map<UUID, Gaze> gazes = new HashMap<>();

    static final class Gaze {
        boolean deposit;
        long since, last;
        OnlookerLedger.Step told;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        manners.tick(sl);
        long now = sl.getGameTime();
        int phase = (int) ((now + getId()) % 20);
        if (phase == 0 || (hollow != null && !hollow.isAlive())) hollow = findHollow(sl);
        if (phase % 5 == 0 || (focus != null && !focus.isAlive())) chooseFocus(sl);
        gaze(sl, now);
        if (heard != null && now >= heardFrom && transferHold == 0 && hollow == null && state() != WARN) turnTo(heard);
        else turnToward(lookAt);
        if (now > heardUntil) heard = null;
        if ((now + getId()) % Math.max(1, OnlookerConfig.strayCheckTicks()) == 0) gatherStray(sl);
        if ((now + getId()) % Math.max(1, OnlookerConfig.endermanCheckTicks()) == 0) turnEndermenAway(sl);
        if (transferHold > 0) transferHold--;
        else setState(lookAt == null ? IDLE : hollow != null && lookAt == hollow ? SHADOW : lookAt == focus ? WATCH : WARN);
    }

    /** Where a noise came from, and from when until when it looks there (alive/). */
    @Nullable
    private Vec3 heard;
    private long heardFrom, heardUntil;

    /** Every eye within {@code r} of a noise turns to it, the near ones first. Returns how many. */
    public static int hear(ServerLevel level, Vec3 at, double r, int ticks) {
        return hear(level, at, r, ticks, false);
    }

    /** The same; with {@code over} also those already turned to an earlier noise. */
    public static int hear(ServerLevel level, Vec3 at, double r, int ticks, boolean over) {
        int n = 0;
        for (Onlooker o : level.getEntitiesOfClass(Onlooker.class, AABB.ofSize(at, r * 2, r * 2, r * 2), o -> (over || o.heard == null) && o.isAlive() && o.distanceToSqr(at) <= r * r)) {
            o.heard = at;
            o.heardFrom = level.getGameTime() + (long) (Math.sqrt(o.distanceToSqr(at)) * 0.5);
            o.heardUntil = o.heardFrom + ticks;
            n++;
        }
        return n;
    }

    /** The Hollow within hollowRange it shadows, the nearest; null if none. */
    @Nullable
    private Hollow findHollow(ServerLevel level) {
        int r = OnlookerConfig.hollowRange();
        if (r <= 0) return null;
        Hollow best = null;
        double bestSq = (double) r * r;
        for (Hollow h : level.getEntitiesOfClass(Hollow.class, getBoundingBox().inflate(r), Hollow::isAlive)) {
            double d = h.distanceToSqr(this);
            if (d < bestSq) {
                best = h;
                bestSq = d;
            }
        }
        return best;
    }

    /**
     * Picks what it watches and what it looks at: a Hollow first; else the nearest player within watchRange, or (the
     * warning) the nearest hostile creature within warnRange of them; a player paying or drawing holds its eye. Public
     * for tests.
     */
    public void chooseFocus(ServerLevel level) {
        Player p = null;
        double r = OnlookerConfig.watchRange(), bestSq = r * r;
        for (Player q : level.players()) {
            if (q.isSpectator() || !q.isAlive()) continue;
            double d = q.distanceToSqr(this);
            if (d < bestSq) {
                p = q;
                bestSq = d;
            }
        }
        if (hollow != null && hollow.isAlive()) {
            focus = hollow;
            lookAt = transferring(level) != null ? transferring(level) : hollow;
            return;
        }
        focus = p;
        if (p == null) {
            lookAt = null;
            return;
        }
        Entity payer = transferring(level);
        if (payer != null) {
            lookAt = payer;
            return;
        }
        Mob threat = threatNear(level, p);
        lookAt = threat != null ? threat : p;
    }

    /** A player whose gaze is moving XP right now (it keeps its eye on them while it does); null if none. */
    @Nullable
    private Player transferring(ServerLevel level) {
        if (transferHold <= 0) return null;
        long now = level.getGameTime();
        for (var e : gazes.entrySet())
            if (now - e.getValue().last <= GAZE_GRACE && level.getPlayerByUUID(e.getKey()) instanceof Player p) return p;
        return null;
    }

    /** The nearest hostile creature within warnRange of {@code p}: a monster (a neutral one only once angry at them), or anything hunting them. */
    @Nullable
    public static Mob threatNear(ServerLevel level, Player p) {
        double r = OnlookerConfig.warnRange();
        if (r <= 0) return null;
        Mob best = null;
        double bestSq = r * r;
        for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r), m -> m.isAlive() && !(m instanceof Onlooker) && !(m instanceof io.github.rowena151.endoverhaul.entity.TheFirst))) {
            boolean hostile = m.getTarget() == p || (m instanceof Enemy && !(m instanceof NeutralMob n && !n.isAngryAt(p)));
            if (!hostile) continue;
            double d = m.distanceToSqr(p);
            if (d < bestSq) {
                best = m;
                bestSq = d;
            }
        }
        return best;
    }

    /** What it looks at now: the player it watches, a threat near them, a Hollow, or nothing. */
    @Nullable
    public Entity lookTarget() {
        return lookAt;
    }

    /** The player or Hollow it watches; null if none. */
    @Nullable
    public Entity focus() {
        return focus;
    }

    /** Turns the whole eye toward {@code e} (not through the look control, so it watches even when held still). */
    private void turnToward(@Nullable Entity e) {
        if (e == null) {
            setXRot(Mth.approach(getXRot(), 0, 2));
            return;
        }
        turnTo(e.getEyePosition());
    }

    private void turnTo(Vec3 at) {
        Vec3 to = at.subtract(getEyePosition());
        double h = Math.sqrt(to.x * to.x + to.z * to.z);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(to.y, h) * Mth.RAD_TO_DEG);
        float step = state() == WARN ? 24 : 12; // the warning snaps round; watching is a slow turn
        yHeadRot = Mth.approachDegrees(yHeadRot, yaw, step);
        setYRot(yHeadRot);
        yBodyRot = yHeadRot;
        setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -85, 85), step));
    }

    /** Whether it sees {@code e}: a clear line between its eye and theirs. */
    public boolean sees(Entity e) {
        return e.level() == level() && hasLineOfSight(e);
    }

    // ---- the gaze: paying in and drawing out ----

    /** Whether {@code p} is looking this eye in the eye: their look ray meets it, within gazeRange, with a clear line. */
    public boolean gazedBy(Player p) {
        double r = OnlookerConfig.gazeRange();
        if (p.distanceToSqr(this) > r * r) return false;
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getViewVector(1.0F).scale(r + 2));
        return getBoundingBox().inflate(0.3).clip(eye, end).isPresent() && p.hasLineOfSight(this);
    }

    private void gaze(ServerLevel level, long now) {
        double r = OnlookerConfig.gazeRange();
        // The level's player list, not an entity search: this runs every tick for every eye.
        double reach = (r + 2) * (r + 2);
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.distanceToSqr(this) > reach || !gazedBy(p)) continue;
            Gaze g = gazes.get(p.getUUID());
            boolean deposit = p.isShiftKeyDown();
            if (g == null || g.deposit != deposit || now - g.last > GAZE_GRACE + 1) {
                g = new Gaze();
                g.deposit = deposit;
                g.since = now;
                gazes.put(p.getUUID(), g);
            }
            g.last = now;
            if (now - g.since + 1 >= OnlookerConfig.gazeTicks()) transfer(level, p, g, now);
        }
        for (Iterator<Gaze> it = gazes.values().iterator(); it.hasNext();)
            if (now - it.next().last > GAZE_GRACE + 1) it.remove();
    }

    /** How long {@code p} has held its gaze, in ticks (0 if not). Public for tests. */
    public long gazeTicks(Player p, long now) {
        Gaze g = gazes.get(p.getUUID());
        return g == null || now - g.last > GAZE_GRACE + 1 ? 0 : g.last - g.since + 1;
    }

    private void transfer(ServerLevel level, ServerPlayer p, Gaze g, long now) {
        OnlookerLedger.Step s = g.deposit ? OnlookerLedger.deposit(p, now) : OnlookerLedger.withdraw(p, now);
        if (s == OnlookerLedger.Step.WAIT) return;
        if (s == OnlookerLedger.Step.MOVED) {
            transferHold = TRANSFER_HOLD;
            setState(g.deposit ? DRAW : PAY);
            lookAt = p;
            if (g.deposit) linger(p.blockPosition(), now);
            OnlookerLedger.sound(level, this, g.deposit, (int) ((now - g.since) / Math.max(1, OnlookerConfig.transferTicks())));
            stream(level, p, g.deposit);
            OnlookerLedger.report(p);
            if (!g.deposit) io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.ONLOOKER_LEDGER);
        } else if (g.told != s) {
            String key = switch (s) {
                case FULL -> "message.endoverhaul.onlooker.full";
                case EMPTY -> "message.endoverhaul.onlooker.empty";
                default -> g.deposit ? "message.endoverhaul.onlooker.no_xp" : "message.endoverhaul.onlooker.empty";
            };
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable(key, LedgerMath.levelOf(OnlookerLedger.balance(p))), true);
        }
        g.told = s;
    }

    /** A thread of motes between the player and the eye, running the way the XP goes. */
    private void stream(ServerLevel level, Player p, boolean in) {
        Vec3 a = p.getEyePosition().add(0, -0.4, 0), b = getEyePosition();
        Vec3 d = b.subtract(a);
        int n = Math.max(4, Math.min(16, (int) d.length()));
        for (int i = 0; i < n; i++) {
            double u = (i + level.random.nextDouble()) / n;
            Vec3 q = a.add(d.scale(u));
            Vec3 v = d.normalize().scale(in ? 0.08 : -0.08);
            level.sendParticles(in ? ParticleTypes.ENCHANT : ParticleTypes.END_ROD, q.x, q.y, q.z, 0, v.x, v.y, v.z, 1.0);
        }
    }

    // ---- a death in its sight ----

    /** A player died where it could see: it turns to the spot, and a pulse of motes shows the bar going into it. */
    void sawDeath(Player p) {
        lookAt = p;
        transferHold = TRANSFER_HOLD * 2;
        setState(DRAW);
        if (level() instanceof ServerLevel sl) {
            stream(sl, p, true);
            sl.playSound(null, getX(), getY(), getZ(), ModOnlookers.KEEP.get(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        }
    }

    // ---- kept nearby ----

    @Nullable
    private BlockPos lingerAt;
    private long lingerUntil = Long.MIN_VALUE;

    /** Stays within lingerRange of {@code at} for lingerTicks from {@code now}. Public for tests. */
    public void linger(BlockPos at, long now) {
        if (OnlookerConfig.lingerTicks() <= 0) return;
        lingerAt = at.immutable();
        lingerUntil = now + OnlookerConfig.lingerTicks();
    }

    /** Whether a player's payment is keeping it near where they paid. */
    public boolean lingering() {
        return lingerAt != null && level().getGameTime() < lingerUntil;
    }

    @Nullable
    public BlockPos lingerAt() {
        return lingering() ? lingerAt : null;
    }

    /** Ethereal: a wild eye is not saved; one a player keeps, one named or made to persist, is. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || hasCustomName() || isLeashed() || lingering());
    }

    @Override
    public boolean requiresCustomPersistence() {
        return lingering() || super.requiresCustomPersistence();
    }

    /** High up, it is far above the players below: no chance despawn within despawnRange, only past it. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        int r = OnlookerConfig.despawnRange();
        return !lingering() && !hasCustomName() && !isLeashed() && distance > (double) r * r;
    }

    // ---- stray XP ----

    private int stray;

    public int stray() {
        return stray;
    }

    public void setStray(int points) {
        stray = Math.max(0, points);
    }

    /** Orbs in its view with no player near drift up into the eye; those that reach it join its own pool. */
    private void gatherStray(ServerLevel level) {
        int r = OnlookerConfig.strayRange(), max = OnlookerConfig.strayMax();
        if (r <= 0 || stray >= max) return;
        double clear = OnlookerConfig.strayPlayerClear();
        Vec3 eye = getEyePosition();
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, getBoundingBox().inflate(r), ExperienceOrb::isAlive)) {
            if (orb.getPersistentData().getBoolean(io.github.rowena151.endoverhaul.first.Gatherer.DEATH_DROP)) continue;
            if (clear > 0 && level.getNearestPlayer(orb, clear) != null) continue;
            if (!hasLineOfSight(orb)) continue;
            Vec3 to = eye.subtract(orb.position());
            if (to.lengthSqr() < 1.6 * 1.6) {
                int worth = orb.getValue() * Math.max(1, ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) orb).endoverhaul$count());
                stray = Math.min(max, stray + worth);
                orb.discard();
                level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), eye.x, eye.y, eye.z, 4, 0.3, 0.3, 0.3, 0.02);
                if (stray >= max) return;
            } else {
                orb.setDeltaMovement(to.normalize().scale(0.25));
                orb.setNoGravity(true);
                orb.hurtMarked = true;
            }
        }
    }

    /** Killed, the stray XP pours out (and nothing else: it drops no items). */
    @Override
    protected int getBaseExperienceReward() {
        return stray;
    }

    @Override
    protected boolean isAlwaysExperienceDropper() {
        return true;
    }

    // ---- Endermen ----

    /** Endermen it sees within endermanRange stop what they are doing, turn and walk away from it. */
    private void turnEndermenAway(ServerLevel level) {
        int r = OnlookerConfig.endermanRange();
        if (r <= 0) return;
        for (EnderMan e : level.getEntitiesOfClass(EnderMan.class, getBoundingBox().inflate(r), e -> e.isAlive() && e.distanceToSqr(this) <= (double) r * r)) {
            if (e instanceof io.github.rowena151.endoverhaul.peeled.Peeled || !sees(e)) continue;
            turnAway(e);
        }
    }

    /** One Enderman turns from it and walks off. Public for tests. */
    public void turnAway(EnderMan e) {
        e.stopBeingAngry();
        e.setTarget(null);
        Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(e, 16, 7, position());
        if (away != null) {
            e.getNavigation().moveTo(away.x, away.y, away.z, 1.0);
            e.getLookControl().setLookAt(away.x, away.y + e.getEyeHeight(), away.z);
        }
    }

    // ---- hit: it spills and blinks ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && level() instanceof ServerLevel sl) {
            triggerAnim(Anims.ACTION, "hurt");
            // Only a blow from something spills and blinks; the world grazing it (a wall, a crowd) does not.
            if (source.getEntity() == null && source.getDirectEntity() == null) return hit;
            int spill = (int) Math.floor(stray * OnlookerConfig.spillShare());
            if (spill > 0) {
                stray -= spill;
                ExperienceOrb.award(sl, getEyePosition(), spill);
            }
            blink(sl);
        }
        return hit;
    }

    /** Blinks up to blinkRange away into open air; true if it went. Pinned, or in a Pinstone field, it cannot. Public for tests. */
    public boolean blink(ServerLevel level) {
        int r = OnlookerConfig.blinkRange();
        if (r <= 0) return false;
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r, y = getY() + random.nextInt(9) - 2;
            AABB box = getBoundingBox().move(x - getX(), y - getY(), z - getZ());
            if (!level.noCollision(this, box) || !level.hasChunkAt(BlockPos.containing(x, y, z))) continue;
            var ev = net.neoforged.neoforge.event.EventHooks.onEnderTeleport(this, x, y, z);
            if (ev.isCanceled()) return false;
            Vec3 from = position();
            level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), from.x, from.y + 0.95, from.z, 20, 0.5, 0.5, 0.5, 0.05);
            level.playSound(null, from.x, from.y, from.z, ModOnlookers.BLINK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            teleportTo(ev.getTargetX(), ev.getTargetY(), ev.getTargetZ());
            setDeltaMovement(Vec3.ZERO);
            level.playSound(null, getX(), getY(), getZ(), ModOnlookers.BLINK.get(), SoundSource.NEUTRAL, 1.0F, 1.2F);
            triggerAnim(Anims.ACTION, "blink");
            wanted = null;
            return true;
        }
        return false;
    }

    // ---- the sky's flocks (docs/22): small eyes circling a patch of air of their own ----

    @Nullable
    private io.github.rowena151.endoverhaul.skylife.SkyHome skyHome;
    private double skyPhase;
    private Vec3 skyOffset = Vec3.ZERO;

    /** Makes it one of a flock that circles {@code home} together ({@code phase}), {@code offset} from the flock's middle. */
    public void setSkyHome(io.github.rowena151.endoverhaul.skylife.SkyHome home, double phase, Vec3 offset) {
        skyHome = home;
        skyPhase = phase;
        skyOffset = offset;
    }

    /** The patch of sky its flock circles; null for one of the Wastes' eyes. */
    @Nullable
    public io.github.rowena151.endoverhaul.skylife.SkyHome skyHome() {
        return skyHome;
    }

    /** Where its flock's loop has it now. */
    private Vec3 inFlock(ServerLevel level) {
        double t = level.getGameTime() / 20.0;
        double turn = t * 0.12 + skyPhase, c = Math.cos(turn), s = Math.sin(turn);
        return skyHome.loop(t, io.github.rowena151.endoverhaul.config.SkyFlyersConfig.ONLOOKERS.lap(), skyPhase)
                .add(skyOffset.x * c - skyOffset.z * s, skyOffset.y + Math.sin(t * 0.7 + skyOffset.x) * 0.8, skyOffset.x * s + skyOffset.z * c);
    }

    // ---- where it drifts ----

    @Nullable
    private Vec3 wanted;
    private int nextSteer, wellCheck;
    @Nullable
    private BlockPos wellNear;

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        // Never inside a living domain: a wild eye caught in one (a dragon called back round it) fades.
        if (skyHome == null && sl.dimension() == Level.END && (tickCount + getId()) % 40 == 0 && !isPersistenceRequired() && !hasCustomName() && !lingering()
                && Domains.isActive(sl, getX(), getZ())) {
            discard();
            return;
        }
        if (--wellCheck <= 0) {
            wellCheck = 100;
            int d = OnlookerConfig.wellDistance();
            wellNear = d <= 0 ? null : BottledVoidMoteItem.nearestWell(sl, blockPosition(), d).orElse(null);
        }
        if (--nextSteer <= 0 || wanted == null) {
            nextSteer = 10;
            Vec3 w = steer(sl);
            if (w != null) wanted = w;
        }
        if (wanted != null) {
            Vec3 to = wanted.subtract(position());
            double len = to.length();
            if (len < 0.75) wanted = null;
            else {
                double speed = OnlookerConfig.flyingSpeed() * (len > 16 ? 2.0 : len > 4 ? 1.0 : 0.5);
                Vec3 want = to.scale(speed / len);
                setDeltaMovement(getDeltaMovement().add(want.subtract(getDeltaMovement()).scale(0.12)));
            }
        }
    }

    /** Where it wants to be next: away from a village, near what it watches, or a slow drift high over the ground; never into a living domain. */
    @Nullable
    private Vec3 steer(ServerLevel level) {
        Vec3 pos = position();
        Vec3 out;
        if (skyHome != null) {
            out = inFlock(level);
            // An island in the way: over it.
            if (horizontalCollision || verticalCollision) out = new Vec3(out.x, Math.max(out.y, pos.y + 6), out.z);
            BlockPos paid = lingerAt();
            if (paid == null) return out;
            Vec3 c = Vec3.atCenterOf(paid), off = out.subtract(c);
            double lr = OnlookerConfig.lingerRange();
            return off.length() > lr ? c.add(off.scale(lr / off.length())) : out;
        }
        if (wellNear != null) {
            Vec3 away = pos.subtract(Vec3.atCenterOf(wellNear));
            away = new Vec3(away.x, 0, away.z);
            if (away.lengthSqr() < 1e-4) away = new Vec3(1, 0, 0);
            out = pos.add(away.normalize().scale(24));
            out = new Vec3(out.x, cruiseY(level, Mth.floor(out.x), Mth.floor(out.z), getY(), 0.5), out.z);
        } else if (focus != null && focus.isAlive()) {
            Vec3 f = focus.position();
            Vec3 flat = new Vec3(pos.x - f.x, 0, pos.z - f.z);
            double d = flat.length();
            int lo = OnlookerConfig.keepMin(), hi = OnlookerConfig.keepMax();
            double above = focus instanceof Hollow ? 6 : 10;
            if (d > hi || d < lo) {
                Vec3 dir = d < 1e-3 ? new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5).normalize() : flat.scale(1 / d);
                Vec3 at = f.add(dir.scale((lo + hi) / 2.0));
                out = new Vec3(at.x, Math.max(f.y + above, groundAt(level, at) + 4), at.z);
            } else if (random.nextInt(6) == 0) {
                out = pos.add(random.nextDouble() * 4 - 2, random.nextDouble() * 2 - 1, random.nextDouble() * 4 - 2);
            } else return null;
        } else if (wanted == null && random.nextInt(8) == 0) {
            int roam = 24;
            double x = pos.x + (random.nextDouble() * 2 - 1) * roam, z = pos.z + (random.nextDouble() * 2 - 1) * roam;
            out = new Vec3(x, cruiseY(level, Mth.floor(x), Mth.floor(z), getY(), random.nextDouble()), z);
        } else return null;
        BlockPos keep = lingerAt();
        if (keep != null) {
            Vec3 c = Vec3.atCenterOf(keep);
            Vec3 off = new Vec3(out.x - c.x, 0, out.z - c.z);
            double lr = OnlookerConfig.lingerRange();
            if (off.length() > lr) out = new Vec3(c.x + off.x / off.length() * lr, out.y, c.z + off.z / off.length() * lr);
        }
        if (level.dimension() == Level.END && Domains.isActive(level, out.x, out.z)) return null;
        int top = level.getMaxBuildHeight() - 4;
        return new Vec3(out.x, Math.min(top, out.y), out.z);
    }

    private static int groundAt(Level level, Vec3 at) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
    }

    /** A drifting height at (x, z): high over the ground there (cruiseMin to cruiseMax, u picks where), or near {@code now} over the void. */
    public static double cruiseY(Level level, int x, int z, double now, double u) {
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        int lo = OnlookerConfig.cruiseMin(), hi = OnlookerConfig.cruiseMax();
        // Up in the sky layer (one from an egg there) it keeps its height: the ground is far below.
        if (level.dimension() == Level.END && now > io.github.rowena151.endoverhaul.config.SkyConfig.veilBottom() + 40) return now + (u * 2 - 1) * 3;
        if (ground <= level.getMinBuildHeight() + 1 || !level.getFluidState(new BlockPos(x, ground - 1, z)).isEmpty()) return now + (u * 2 - 1) * 3;
        return Math.min(level.getMaxBuildHeight() - 4, ground + lo + u * (hi - lo));
    }

    // ---- saved ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stray", stray);
        if (skyHome != null) {
            tag.put("SkyHome", skyHome.save());
            tag.putDouble("SkyPhase", skyPhase);
        }
        if (lingerAt != null) {
            tag.putLong("LingerAt", lingerAt.asLong());
            tag.putLong("LingerUntil", lingerUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        stray = Math.max(0, tag.getInt("Stray"));
        if (tag.contains("SkyHome")) setSkyHome(io.github.rowena151.endoverhaul.skylife.SkyHome.load(tag.getCompound("SkyHome")), tag.getDouble("SkyPhase"), Vec3.ZERO);
        if (tag.contains("LingerAt")) {
            lingerAt = BlockPos.of(tag.getLong("LingerAt"));
            lingerUntil = tag.getLong("LingerUntil");
        }
    }

    // ---- sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ModOnlookers.AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModOnlookers.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModOnlookers.DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "onlooker";
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_scan", "idle_dilate", "idle_roll", "idle_sink");
    private static final RawAnimation DRIFT = Anims.loop(MODEL, "drift");
    private static final RawAnimation WATCHING = Anims.loop(MODEL, "watch");
    private static final RawAnimation WARNING = Anims.loop(MODEL, "warn");
    private static final RawAnimation DRAWING = Anims.loop(MODEL, "draw");
    private static final RawAnimation PAYING = Anims.loop(MODEL, "pay");
    private static final RawAnimation DEATH = Anims.hold(MODEL, "death");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 50, "greet", 24);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && transferHold == 0 && (state() == IDLE || state() == WATCH || state() == SHADOW);
    }

    @Override
    public boolean floats() {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The eye's mood: what it is doing (synced); moving, it drifts with its trail streaming; else one of its idles.
        controllers.add(Anims.gaitController(this, "base", 6, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(pose == DRIFT ? Anims.gait(this, 2.0, 0.6F, 1.8F) : 1.0F);
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, true, (o, clip) -> o.state() == IDLE || o.state() == WATCH || o.state() == SHADOW, MOMENTS.keySet()));
        controllers.add(Anims.actions(this, MODEL, "hurt", "blink"));
    }

    /** Client: drifting (on above 0.6 blocks/s, off below 0.4, so it doesn't flicker between clips). */
    private boolean drifting;

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        switch (state()) {
            case DRAW: return DRAWING;
            case PAY: return PAYING;
            case WARN: return WARNING;
            default: break;
        }
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo, sp = Math.sqrt(dx * dx + dy * dy + dz * dz);
        drifting = drifting ? sp > 0.02 : sp > 0.03;
        if (drifting) return DRIFT;
        return state() == WATCH || state() == SHADOW ? WATCHING : IDLES.pick(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
