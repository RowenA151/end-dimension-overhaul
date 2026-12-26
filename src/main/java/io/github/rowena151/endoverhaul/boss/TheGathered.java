package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.alive.Manners;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.VanillaGameEvent;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Gathered (Rowen 2026-12-25): seven of the First who faded in one ring and set into one another. Fill the seven
 * places of a sunk ring again and pour First Liquid into its dry well, and they get up.
 * <p>
 * It hears and does not see. Every blow of it goes to where the last noise was, whoever or whatever made it: sneak, stand
 * still, or throw something, and it gropes for the wrong place. Now and then it stops and listens (the hush): whoever moves
 * then is screamed at and hands come up under them; if nobody does, it slumps with its ribs open, and that is when to hit
 * it. A horn or an explosion next to it does the same. From its second lost face on it also goes down into the ground and
 * comes up under a noise. A face goes out at each seventh of its health.
 */
public class TheGathered extends SummonedBoss {
    public static final String MODEL = "the_gathered";
    /** Its faces as model bones, in the order they go out; the great one last (scripts/models/the_gathered.py). */
    public static final String[] FACES = {"face_4", "face_3", "face_6", "face_5", "face_2", "face_1", "face_0"};

    public static final int GRASP = 2, GROPE = 3, HUSH = 4, SCREAM = 5, SLUMP = 6, SINK = 7, UNDER = 8, RISE = 9, LOSE = 10, SEEK = 11, SNAP = 12;

    /** Ticks into each act at which it lands, from its clip: a triggered clip is seen three ticks late (Anims.SEEN_AFTER). */
    public static final int GRASP_LANDS = 22, SCREAM_LANDS = 12, RISE_LANDS = 15, SNAP_LANDS = 18, HUSH_LISTENS = 20;
    private static final int[] SLAPS = {19, 33, 51};
    private static final int GRASP_ENDS = 42, GROPE_ENDS = 70, HUSH_ENDS = 70, SCREAM_ENDS = 54, SINK_ENDS = 32, RISE_ENDS = 37, LOSE_ENDS = 24, SNAP_ENDS = 36, ARRIVE_ENDS = 114, DEATH_TICKS = 123, SEEKS = 80;
    /** Ticks it stays under, and how long before it comes up the ground there is the ground it will come up through. */
    private static final int BELOW = 46, SET = 24;
    /** How far ahead the hand of its long arm closes, and its flat hands come down. */
    private static final double GRASP_AHEAD = 9.5, GROPE_AHEAD = 7;
    /** Blocks a second its gaits' feet are planted at (the_gathered_anims.py prints them), and its walk as a part of its run. */
    private static final double WALK_SPEED = 1.95, RUN_SPEED = 7.47, WALKS = 0.6;

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_turned", "idle_whisper", "idle_count");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), RUN = Anims.loop(MODEL, "run"), STANCE = Anims.loop(MODEL, "idle"), SEEKING = Anims.loop(MODEL, "seek"),
            DEATH = Anims.hold(MODEL, "death");

    /** Those in loaded worlds: noise is told to them as it is made. */
    private static final Set<TheGathered> AWAKE = Collections.newSetFromMap(new WeakHashMap<>());

    /** Where it last heard something, and who made it if it was somebody. */
    @Nullable
    private Vec3 noise;
    private int heardAt = -10000, rest = 30, hushAt = 260, sinkAt, screamAt, deafUntil, stuck, prowl, out;
    @Nullable
    private Vec3 prowlTo, upAt;
    /** The places its hands come up at, each so many ticks into the scream. */
    private final List<Vec3> calls = new ArrayList<>();
    /** Hands for a noise it can't get at, rather than because of a hush. */
    private boolean farCall;

    public TheGathered(EntityType<? extends TheGathered> type, Level level) {
        super(type, level);
        xpReward = BossConfig.gatheredXp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.ARMOR, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 3.1);
    }

    @Override
    protected void measure() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BossConfig.gatheredHealth());
        getAttribute(Attributes.ARMOR).setBaseValue(BossConfig.gatheredArmor());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BossConfig.gatheredSpeed());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BossConfig.graspDamage());
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.BLUE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(3, new Manners.Hold(this));
    }

    // ---------------------------------------------------------------- what it hears

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) AWAKE.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!level().isClientSide) AWAKE.remove(this); // a client's copy has the same id, and so is equal
    }

    /** A noise somewhere: whatever a Sculk Sensor would hear. Creatures other than players make none that matter to it. */
    static void onGameEvent(VanillaGameEvent e) {
        if (AWAKE.isEmpty() || !(e.getLevel() instanceof ServerLevel level) || !e.getVanillaEvent().is(GameEventTags.VIBRATIONS)) return;
        Entity by = e.getCause();
        if (by instanceof Mob || by instanceof GatheredHand || by != null && (by.isSpectator() || by.dampensVibrations())) return;
        if (by != null && by.isSteppingCarefully() && e.getVanillaEvent().is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) return;
        BlockState on = e.getContext().affectedState();
        if (on != null && on.is(BlockTags.DAMPENS_VIBRATIONS)) return;
        boolean blast = e.getVanillaEvent().is(GameEvent.EXPLODE) || e.getVanillaEvent().is(GameEvent.INSTRUMENT_PLAY);
        LivingEntity who = by instanceof LivingEntity l ? l : by instanceof Projectile p && p.getOwner() instanceof LivingEntity l ? l : null;
        if (who instanceof Mob) return;
        for (TheGathered g : List.copyOf(AWAKE)) if (g.level() == level && !(by instanceof Projectile && g.getBoundingBox().inflate(1).contains(e.getEventPosition()))) g.hear(e.getEventPosition(), who, blast);
    }

    /** It hears something at {@code at}, made by {@code who} if anybody; {@code blast}: a horn or an explosion. */
    public void hear(Vec3 at, @Nullable LivingEntity who, boolean blast) {
        double far = at.distanceTo(getBoundingBox().getCenter());
        if (!isAlive() || isNoAi() || peaceful() || act() == ARRIVE || far > BossConfig.hears() || who != null && !canAttack(who)) return;
        if (who instanceof Player p && (p.isSpectator() || p.getAbilities().instabuild)) return;
        if (blast && far < 14 && tickCount >= deafUntil && (act() == NONE || act() == SEEK || act() == HUSH || act() == GRASP || act() == GROPE || act() == SNAP)) {
            deafUntil = tickCount + BossConfig.deafenEvery();
            slump();
            return;
        }
        noise = at;
        heardAt = tickCount;
        if (who != null && who != this) setTarget(who);
        // only once its own hush has settled, and nothing it can hardly tell from the ground it stands on
        if (act() == HUSH && actTicks() >= HUSH_LISTENS && calls.size() < 4) {
            Vec3 spot = who != null && who.distanceToSqr(at) < 9 ? who.position() : at;
            if (calls.stream().noneMatch(c -> c.distanceToSqr(spot) < 4)) calls.add(spot);
        }
    }

    /** Whether it still has a noise to go for. */
    public boolean listening() {
        return noise != null && tickCount - heardAt <= BossConfig.remembers();
    }

    // ---------------------------------------------------------------- the fight

    @Override
    public void arrive() {
        super.arrive();
        Player near = level().getNearestPlayer(getX(), getY(), getZ(), 24, e -> e instanceof Player p && !p.isSpectator() && !p.getAbilities().instabuild && canAttack(p));
        if (near != null) setTarget(near);
    }

    @Override
    protected void fight(ServerLevel sl) {
        faces(sl);
        int t = actTicks();
        if (act() != NONE) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        }
        switch (act()) {
            case ARRIVE -> arriving(sl, t);
            case GRASP -> grasp(sl, t);
            case GROPE -> grope(sl, t);
            case SNAP -> snap(sl, t);
            case HUSH -> hush(sl, t);
            case SCREAM -> scream(sl, t);
            case SLUMP -> {
                if (t == 13) {
                    say(ModSounds.THE_GATHERED_FALL, 1.8F, 1);
                    Stir.blow(sl, position(), 4, 0.8);
                }
                over(t, BossConfig.bareTicks());
            }
            case SINK -> sink(sl, t);
            case UNDER -> below(sl, t);
            case RISE -> rise(sl, t);
            case LOSE -> over(t, LOSE_ENDS);
            case SEEK -> {
                if (listening() || getTarget() == null || t >= SEEKS) {
                    prowl = 60;
                    done();
                }
            }
            default -> choose(sl);
        }
    }

    private void over(int t, int at) {
        if (t < at) return;
        rest = GatheredRules.rest(BossConfig.gatheredRest(), out);
        done();
    }

    private void go(ServerLevel sl, Vec3 to, double stop, boolean run) {
        setSprinting(run);
        approach(sl, to, null, stop, run ? 1 : WALKS);
    }

    /** What comes next. Nothing of this looks at where anybody is, only at where they were heard. */
    private void choose(ServerLevel sl) {
        if (rest > 0) rest--;
        if (tickCount - heardAt > (getTarget() == null ? BossConfig.losesAfter() / 3 : BossConfig.losesAfter())) { // sooner if whoever it was is dead or gone
            setTarget(null);
            noise = null;
        }
        if (getTarget() == null && noise == null) {
            setSprinting(false);
            return;
        }
        if (!listening() || noise == null) {
            search(sl);
            return;
        }
        prowlTo = null;
        double far = Math.hypot(noise.x - getX(), noise.z - getZ()), up = noise.y - getY();
        boolean level = up < 4 && up > -4;
        // its way is barred, or the noise is somewhere no arm of it goes
        boolean held = far > 8 && getX() == xo && getZ() == zo || !level && far < 12;
        stuck = held ? stuck + 1 : Math.max(0, stuck - 1);
        if (rest > 0 || !onGround()) {
            go(sl, noise, 6.5, far > 12);
            return;
        }
        if (stuck > 50) {
            stuck = 0;
            if (level) {
                goDown();
            } else {
                calls.clear();
                calls.add(noise);
                farCall = true;
                cry();
            }
            return;
        }
        if (BossConfig.hushEvery() > 0 && tickCount >= hushAt && getTarget() != null) {
            hushAt = tickCount + BossConfig.hushEvery();
            calls.clear();
            begin(HUSH, "hush");
            say(ModSounds.THE_GATHERED_HUSH, 1.8F, 1);
            dark(sl);
            return;
        }
        if (out >= 2 && BossConfig.sinkEvery() > 0 && tickCount >= sinkAt) {
            goDown();
            return;
        }
        float off = Mth.abs(Mth.wrapDegrees(yawTo(noise) - getYRot()));
        if (level && far < 4.2 && tickCount >= screamAt) { // right under it
            calls.clear();
            calls.add(noise);
            farCall = false;
            screamAt = tickCount + 260;
            cry();
        } else if (level && far < 3) {
            begin(SNAP, "snap");
            say(ModSounds.THE_GATHERED_DRAW, 1.6F, 0.8F);
        } else if (level && off < 40 && far >= 3 && far < 9.4 && random.nextInt(5) < 3) {
            begin(GROPE, "grope");
        } else if (level && off < 30 && far >= 3 && far < 11) {
            begin(GRASP, random.nextBoolean() ? "grasp_l" : "grasp_r");
            say(ModSounds.THE_GATHERED_DRAW, 1.5F, 1);
        } else {
            go(sl, noise, 6.5, far > 12);
        }
    }

    /** It has nothing to go by: it feels over the ground, goes a little way, and listens again. */
    private void search(ServerLevel sl) {
        setSprinting(false);
        if (prowl > 0 && --prowl > 0) {
            if (prowlTo == null) {
                Vec3 round = noise != null ? noise : position();
                prowlTo = round.add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(3 + random.nextInt(6)));
            }
            go(sl, prowlTo, 4, false);
            return;
        }
        prowlTo = null;
        begin(SEEK, null);
        say(ModSounds.THE_GATHERED_SEEK, 1.3F, 1);
    }

    private void dark(ServerLevel sl) {
        if (BossConfig.darkness() <= 0) return;
        for (ServerPlayer p : sl.players()) if (!p.isSpectator() && !p.getAbilities().instabuild && p.distanceToSqr(this) < 32 * 32)
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, BossConfig.darkness(), 0, false, false), this);
    }

    // ---- one arm, longer than it can be

    private void grasp(ServerLevel sl, int t) {
        if (t < GRASP_LANDS - 7 && noise != null) face(noise, 0, 7);
        if (t == GRASP_LANDS - 5) say(ModSounds.THE_GATHERED_REACH, 1.6F, 1);
        if (t == GRASP_LANDS) {
            Vec3 hand = from(0, 0, GRASP_AHEAD), ahead = Vec3.directionFromRotation(0, yBodyRot);
            Stir.burst(sl, hand, 0, 1.6, 0.8);
            Stir.gust(sl, from(0, 0.2, 3), hand, 0, 1.2, 0.6);
            for (LivingEntity e : within(from(0, 0, GRASP_AHEAD / 2), GRASP_AHEAD / 2 + 1.5, 2.6)) {
                Vec3 to = e.position().subtract(position());
                double along = to.x * ahead.x + to.z * ahead.z;
                if (!GatheredRules.grasped(along, to.x * ahead.z - to.z * ahead.x, GRASP_AHEAD, 1.7 + e.getBbWidth() / 2)) continue;
                Vec3 back = ahead.scale(-Math.min(1.5, Math.max(0, along - 3) * 0.2)); // and brings them along
                strike(e, BossConfig.graspDamage(), new Vec3(back.x, 0.32, back.z));
            }
        }
        over(t, GRASP_ENDS);
    }

    // ---- its ribs, on whoever is under it

    private void snap(ServerLevel sl, int t) {
        if (t == SNAP_LANDS) {
            say(ModSounds.THE_GATHERED_BITE, 2, 1);
            Stir.burst(sl, position(), 0, 2.6, 1);
            for (LivingEntity e : within(position(), BossConfig.snapRadius(), 4)) {
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                strike(e, BossConfig.snapDamage(), new Vec3(away.x * 0.6, 0.35, away.z * 0.6));
            }
        }
        over(t, SNAP_ENDS);
    }

    // ---- flat hands on wherever the noise was

    private void grope(ServerLevel sl, int t) {
        int n = t <= SLAPS[0] ? 0 : t <= SLAPS[1] ? 1 : 2;
        if (t < SLAPS[n] - 4 && noise != null) face(noise, 0, 6);
        if (t == SLAPS[n] - 9 && n < 2 || t == SLAPS[2] - 14) say(ModSounds.THE_GATHERED_DRAW, 1.2F, n == 2 ? 0.85F : 1.15F);
        if (t == SLAPS[n]) {
            boolean both = n == 2;
            Vec3 spot = from(both ? 0 : n == 0 ? -0.4 : 0.4, 0, GROPE_AHEAD);
            double r = both ? 3.6 : 2.6;
            say(both ? ModSounds.THE_GATHERED_POUND : ModSounds.THE_GATHERED_SLAP, both ? 2.2F : 1.8F, 1);
            Stir.burst(sl, spot, 0, r, both ? 1.5 : 1);
            if (both) Stir.blow(sl, spot, r + 2, 1);
            for (LivingEntity e : within(spot, r, 2.5)) {
                Vec3 away = e.position().subtract(spot).multiply(1, 0, 1).normalize().scale(both ? 0.7 : 0.35);
                strike(e, both ? BossConfig.bothHandsDamage() : BossConfig.gropeDamage(), new Vec3(away.x, both ? 0.5 : 0.25, away.z));
            }
        }
        over(t, GROPE_ENDS);
    }

    // ---- it listens

    private void hush(ServerLevel sl, int t) {
        if (t > 8 && t % 17 == 0) say(ModSounds.THE_GATHERED_HEART, 1.6F, 0.9F);
        if (!calls.isEmpty()) {
            farCall = false;
            cry();
        } else if (t >= HUSH_ENDS) {
            slump();
        }
    }

    /** Its ribs fall open. */
    private void slump() {
        calls.clear();
        begin(SLUMP, "slump");
        say(ModSounds.THE_GATHERED_SLUMP, 1.8F, 1);
    }

    private void cry() {
        begin(SCREAM, "scream");
    }

    private void scream(ServerLevel sl, int t) {
        if (t == SCREAM_LANDS - 2) say(ModSounds.THE_GATHERED_SCREAM, farCall ? 2 : 3, 1);
        if (t == SCREAM_LANDS) {
            dark(sl);
            Stir.blow(sl, position(), BossConfig.screamRadius() + 3, 1.6);
            for (LivingEntity e : within(position(), BossConfig.screamRadius(), 4)) {
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                strike(e, BossConfig.screamDamage(), new Vec3(away.x * 1.3, 0.45, away.z * 1.3));
            }
        }
        // hands: at the noise itself, then at whoever made it, wherever they have got to
        if (t == SCREAM_LANDS || t == SCREAM_LANDS + 11 || t == SCREAM_LANDS + 22) {
            LivingEntity foe = getTarget();
            if (t > SCREAM_LANDS && foe != null && !calls.isEmpty() && foe.distanceToSqr(this) < Mth.square(BossConfig.hears())) {
                calls.set(0, foe.position().add(foe.getKnownMovement().multiply(1, 0, 1).scale(8)));
            }
            for (Vec3 at : calls) GatheredHand.at(sl, at, this);
        }
        if (t >= SCREAM_ENDS) calls.clear();
        over(t, SCREAM_ENDS);
    }

    // ---- down, and up somewhere else

    private void goDown() {
        begin(SINK, "sink");
        say(ModSounds.THE_GATHERED_SINK, 1.8F, 1);
        sinkAt = tickCount + BossConfig.sinkEvery() + BELOW + SINK_ENDS;
    }

    private void sink(ServerLevel sl, int t) {
        if (t % 4 == 0) Stir.scour(sl, position(), 3.4, 0.6, 0.5);
        if (t % 6 == 0) soak(sl, position(), 2.4);
        if (t < SINK_ENDS) return;
        upAt = null;
        begin(UNDER, null);
        stopTriggeredAnim(Anims.ACTION, null);
    }

    /** Dark breath and bits of sculk out of the ground at {@code at}. */
    private void soak(ServerLevel sl, Vec3 at, double r) {
        sl.sendParticles(ModWeather.ABYSS_BREATH.get(), at.x, at.y + 0.2, at.z, 10, r * 0.5, 0.1, r * 0.5, 0.01);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState()), at.x, at.y + 0.1, at.z, 14, r * 0.5, 0.1, r * 0.5, 0.1);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.3, at.z, 2, r * 0.4, 0.1, r * 0.4, 0.02);
    }

    private void below(ServerLevel sl, int t) {
        if (t == BELOW - SET) {
            upAt = noise == null ? position() : landing(sl, noise);
            teleportTo(upAt.x, upAt.y, upAt.z);
            footing = upAt;
            say(ModSounds.THE_GATHERED_UNDER, 1.8F, 1);
        }
        if (t >= BELOW - SET && t % 3 == 0) {
            Stir.shake(sl, position(), 1 + 2.4 * (t - BELOW + SET) / SET, 0.3 + 0.7 * (t - BELOW + SET) / SET);
            soak(sl, position(), 1.6);
        }
        if (t < BELOW) return;
        if (noise != null) setYBodyRot(yawTo(noise));
        begin(RISE, "rise");
        dark(sl);
    }

    /** The nearest place to {@code at} it can come up through; where it went down if there is none. */
    private Vec3 landing(ServerLevel sl, Vec3 at) {
        for (int ring = 0; ring <= 6; ring++) for (int k = 0; k < (ring == 0 ? 1 : 8); k++) {
            double a = k * Math.PI / 4, x = at.x + Math.cos(a) * ring, z = at.z + Math.sin(a) * ring;
            BlockPos.MutableBlockPos p = BlockPos.containing(x, at.y + 1, z).mutable();
            for (int down = 0; down < 7; down++, p.move(0, -1, 0)) {
                if (sl.getBlockState(p).getCollisionShape(sl, p).isEmpty()) continue;
                Vec3 on = new Vec3(x, p.getY() + sl.getBlockState(p).getCollisionShape(sl, p).max(net.minecraft.core.Direction.Axis.Y), z);
                AABB room = getDimensions(getPose()).makeBoundingBox(on).deflate(0.1);
                if (down > 0 && sl.noBlockCollision(this, new AABB(room.minX, room.minY + 0.2, room.minZ, room.maxX, room.minY + 4, room.maxZ))) return on;
                break;
            }
        }
        return position();
    }

    private void rise(ServerLevel sl, int t) {
        if (t == RISE_LANDS - 9) say(ModSounds.THE_GATHERED_RISE, 2.4F, 1);
        if (t == RISE_LANDS - 6) {
            Stir.burst(sl, position(), 0, 3.4, 1.6);
            soak(sl, position(), 3);
        }
        if (t == RISE_LANDS) {
            say(ModSounds.THE_GATHERED_BITE, 2, 1);
            for (LivingEntity e : within(position(), BossConfig.riseRadius(), 4)) {
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                strike(e, BossConfig.riseDamage(), new Vec3(away.x * 0.8, 0.85, away.z * 0.8));
            }
        }
        over(t, RISE_ENDS);
    }

    /** Under the ground, or not yet out of it: nothing there to see or hit. */
    public boolean gone() {
        return act() == UNDER || act() == RISE && actTicks() < 4;
    }

    // ---- its faces

    private void faces(ServerLevel sl) {
        int now = GatheredRules.out(getHealth() / getMaxHealth());
        if (now < out) out = now; // mended
        if (now == out) return;
        out = now;
        if (out == 2) sinkAt = tickCount + 80;
        Vec3 at = from(0, 4.4, 1);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 40, 0.5, 0.6, 0.5, 0.15);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 8, 0.4, 0.4, 0.4, 0.05);
        say(ModSounds.THE_GATHERED_LOSE, 2, 1);
        if (act() == NONE || act() == SEEK || act() == GRASP || act() == GROPE) begin(LOSE, "lose");
    }

    /** Faces that are out. The clients read it off its health. */
    public int facesOut() {
        return isDeadOrDying() ? GatheredRules.FACES - 1 : GatheredRules.out(getHealth() / getMaxHealth());
    }

    /** Its ribs stand open: every blow counts for more. */
    public boolean open() {
        return act() == SLUMP && actTicks() >= 12 && actTicks() < 88;
    }

    // ---- coming and going

    private void arriving(ServerLevel sl, int t) {
        if (t == 2) dark(sl);
        if (t == 6 || t == 18 || t == 33 || t == 28) { // a hand, and another
            say(ModSounds.THE_GATHERED_SLAP, 1.4F, t == 6 ? 0.85F : 1);
            Vec3 at = position().add(Vec3.directionFromRotation(0, getYRot() + (t == 6 ? -45 : t == 18 ? 45 : t == 33 ? -135 : 135)).scale(3.6));
            Stir.burst(sl, at, 0, 1.1, 0.8);
            soak(sl, at, 0.8);
        }
        if (t == 42 || t == 58 || t == 74) { // it hauls itself up
            say(ModSounds.THE_GATHERED_HAUL, 2, 1);
            Stir.shake(sl, position(), 5, 0.8);
            soak(sl, position(), 2.6);
        }
        if (t == 95) say(ModSounds.THE_GATHERED_SCREAM, 3, 0.9F);
        if (t == 97) {
            dark(sl);
            Stir.blow(sl, position(), 8, 1.5);
            for (LivingEntity e : within(position(), 4.5, 4)) {
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                e.push(away.x * 1.1, 0.35, away.z * 1.1); // shoved out from under it, no more
                e.hurtMarked = true;
            }
        }
        if (t < ARRIVE_ENDS) return;
        rest = 16;
        hushAt = Math.max(hushAt, tickCount + 240);
        LivingEntity foe = getTarget();
        if (foe != null) { // it knows where whoever called it stood
            noise = foe.position();
            heardAt = tickCount;
        }
        done();
    }

    @Override
    protected double bulk() {
        return 1.6;
    }

    @Override
    protected boolean solid() {
        return super.solid() && act() != SINK && !gone();
    }

    @Override
    public boolean isPickable() {
        return !gone() && super.isPickable();
    }

    @Override
    protected boolean spares(LivingEntity e) {
        return e instanceof Hollow;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    /** The light goes wide and is let go, its arms give, and with one hand up it goes down into the ground. */
    @Override
    protected void dying(ServerLevel sl, int t) {
        if (t == 4) Stir.blow(sl, position(), 6, 1.2);
        if (t == 22 || t == 30) say(ModSounds.THE_GATHERED_FALL, 1.8F, t == 22 ? 1 : 0.9F);
        if (t > 10 && t < 112 && t % 7 == 0) {
            Vec3 at = position().add(0, 2.4, 0); // those who were in it, one after another
            sl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 3, 0.8, 0.8, 0.8, 0.04);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, 6, 0.8, 0.8, 0.8, 0.03);
        }
        if (t > 74 && t < 116 && t % 5 == 0) soak(sl, position(), 2.4);
    }

    // ---------------------------------------------------------------- blows it takes

    @Override
    protected float share(DamageSource source) {
        return open() ? (float) BossConfig.bareDamage() : 1;
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return gone() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide && source.getEntity() instanceof LivingEntity e && !(e instanceof Mob) && e.distanceToSqr(this) < 49) hear(e.position(), e, false); // it feels where that came from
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
        controllers.add(new GaitController<>(this, "base", 6, state -> {
            state.setControllerSpeed(1);
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            if (act() == SEEK) return state.setAndContinue(SEEKING);
            if (state.isMoving()) {
                state.setControllerSpeed(Anims.gait(this, isSprinting() ? RUN_SPEED : WALK_SPEED, 0.35F, 1.6F));
                return state.setAndContinue(isSprinting() ? RUN : WALK);
            }
            return state.setAndContinue(isAggressive() ? STANCE : IDLES.pick(this));
        }));
        controllers.add(Anims.manners(this, MODEL, false, (g, clip) -> !g.isAggressive() && g.act() == NONE, List.of()));
        controllers.add(Anims.fightActions(this, MODEL, "arrive", "snap", "grasp_l", "grasp_r", "grope", "hush", "scream", "slump", "sink", "rise", "lose"));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Out", out);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        out = tag.getInt("Out");
        sinkAt = tickCount + 200; // ticks lived start anew with a world: not all at once
        hushAt = tickCount + 300;
    }

    @Override
    public void setSprinting(boolean run) { // no more than which gait it is seen in: vanilla's sprint would also make it faster
        if (run != isSprinting()) setSharedFlag(3, run);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return act() == NONE ? ModSounds.THE_GATHERED_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 150;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.THE_GATHERED_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.THE_GATHERED_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {} // its hands sound as they come down: sound/MotionSounds
}
