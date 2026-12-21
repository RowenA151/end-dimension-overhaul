package io.github.rowena151.endoverhaul.dragon;

import static io.github.rowena151.endoverhaul.config.DragonAttackConfig.*;

import io.github.rowena151.endoverhaul.chain.ChainShot;
import io.github.rowena151.endoverhaul.chain.ChainWard;
import io.github.rowena151.endoverhaul.config.DragonAttackConfig;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Phase;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Plays the dragon's fight ({@link DragonFightPlan}) in the world: one attack at a time, each telegraphed and then
 * struck, with {@code dragonAttacks.attackGapTicks} between. The director only starts an attack while the dragon is
 * awake, provoked and circling free (HOLDING_PATTERN), so its perch cycle carries on in every phase and it still lands
 * now and then. A scripted attack holds it in HOVERING and flies it itself ({@link #drive}); anything that knocks it out
 * of that (a stagger, an anchor's chain, the sitting-damage takeoff) ends the attack. Not saved: a reload starts clean.
 * Colours: purple breath (dragon breath particles), cyan where a hit lands, pale gold chains and the star flare; no fire.
 */
public final class DragonAttacks {
    public static final Vector3f CYAN = new Vector3f(0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F);
    public static final Vector3f PALE = new Vector3f(0xC8 / 255F, 0xFF / 255F, 0xF6 / 255F);
    public static final Vector3f NAVY = new Vector3f(0x0E / 255F, 0x2A / 255F, 0x3A / 255F);
    public static final Vector3f GOLD = ChainWard.GOLD;

    /** Poses the client plays during an attack (synced by the dragon): see ClusterDragon#forPhase. */
    public static final int POSE_NONE = 0, POSE_HOVER = 1, POSE_ROAR = 2, POSE_BREATH = 3, POSE_DIVE = 4;

    private final ClusterDragon d;
    @Nullable private Attack current, last;
    private int t, tele, stage, stageT;
    @Nullable private ServerPlayer victim;
    @Nullable private UUID lastTarget;
    private long nextAt;
    /** Phase 3: the game time it next comes down to its perch (0: not yet set); pushed back whenever it sits. */
    private long landAt;
    private final EnumMap<Attack, Long> readyAt = new EnumMap<>(Attack.class);
    @Nullable private Vec3 drive, look, spot, a, b;
    private double driveSpeed, angle0, groundY, turn;
    private boolean diving;
    private final Set<UUID> hit = new HashSet<>();
    private final Map<UUID, Integer> lastHit = new HashMap<>();
    private final List<Vec3> orbs = new ArrayList<>();
    private final List<Pool> pools = new ArrayList<>();
    /** Players any attack has struck since {@link #clearStruckForTests} (tests read it: a mock player may be immune). */
    private final Set<UUID> struck = new HashSet<>();

    private record Pool(Vec3 at, double r, long until, double dps) {}

    DragonAttacks(ClusterDragon d) {
        this.d = d;
    }

    // ---- what the dragon asks ----

    @Nullable
    public Attack current() {
        return current;
    }

    /** Whether it is diving (a Starfall Dive): it rams, so a tower in the way staggers it. */
    public boolean diving() {
        return diving;
    }

    /** Server, from its move: the motion a scripted attack wants instead of vanilla's, or null to leave vanilla's. */
    @Nullable
    Vec3 drive() {
        if (current == null || drive == null) return null;
        Vec3 to = drive.subtract(d.position());
        double len = to.length();
        if (len < 0.05 || driveSpeed <= 0) return Vec3.ZERO;
        return to.scale(Math.min(len, driveSpeed) / len);
    }

    /** Ends the attack under way at once (a stagger, a chain, a test). Leaves its phase to whoever changed it. */
    public void abort() {
        if (current == null) return;
        end(false);
    }

    public Set<UUID> struckForTests() {
        return struck;
    }

    public void clearStruckForTests() {
        struck.clear();
    }

    /** Tests: one director tick (a test dragon has no AI, so its flight never runs it). */
    public void tickForTests(ServerLevel level) {
        tick(level);
    }

    /** Tests: its phase-3 landing is due now. */
    public void landDueForTests() {
        landAt = 1;
    }

    /** Tests: the next attack may start now, whatever is on cooldown. */
    public void readyNow() {
        nextAt = 0;
        readyAt.clear();
    }

    /** Tests: starts {@code attack} at once on {@code p} (it must be one the director runs); false if it cannot. */
    public boolean startForTests(ServerLevel level, Attack attack, ServerPlayer p) {
        if (current != null) end(false);
        return start(level, attack, p, List.of(p));
    }

    // ---- the director ----

    void tick(ServerLevel level) {
        poolsTick(level);
        long gameTime = level.getGameTime();
        if (d.getPhaseManager().getCurrentPhase().isSitting()) landAt = gameTime + P3_LAND.i(); // a ground window counts from its last
        if (current != null) {
            if (!stillOn()) end(false);
            else run(level);
            return;
        }
        long now = gameTime;
        if (now < nextAt || !canStart()) return;
        List<ServerPlayer> targets = targets(level);
        if (targets.isEmpty()) return;
        // Phase 3 still lands now and then (Rowen, Dec 21): short ground windows between its airborne attacks, at least
        // every phase3LandEveryTicks whatever its perch cycle says (that cycle is minutes long, longer than phase 3 lasts).
        if (!d.isWild() && P3_LAND.i() > 0 && d.fightPhase() == Phase.UNBOUND && !d.isPatrolling()) {
            if (landAt == 0) landAt = now + P3_LAND.i();
            else if (now >= landAt) {
                landAt = now + P3_LAND.i();
                d.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
                nextAt = now + gap();
                return;
            }
        }
        double share = d.getHealth() / Math.max(1.0F, d.getMaxHealth());
        boolean wild = d.isWild();
        Phase phase = d.fightPhase();
        List<Attack> pool = DragonFightPlan.pool(phase, wild, wild && share <= WILD_CORNER.get());
        Attack pick = null;
        if (pool.contains(Attack.LAST_BREATH) && ready(Attack.LAST_BREATH, now) && suits(level, Attack.LAST_BREATH, targets)) pick = Attack.LAST_BREATH;
        if (pick == null) pick = DragonFightPlan.pick(pool, x -> ready(x, now) && suits(level, x, targets), last, d.getRandom().nextDouble());
        if (pick == null) {
            nextAt = now + 20;
            return;
        }
        ServerPlayer p = aim(level, pick, targets);
        if (p == null || !start(level, pick, p, targets)) nextAt = now + 20;
    }

    private boolean canStart() {
        if (!DragonAttackConfig.enabled() || d.isWild() && !wildAttacks()) return false;
        if (!d.isAlive() || d.isDeadOrDying() || d.huntTarget() != null || d.calm() || d.isResting()) return false;
        if (d.isWindingUp() || d.isStaggered() || d.isBound()) return false;
        return d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOLDING_PATTERN;
    }

    private boolean stillOn() {
        return d.isAlive() && !d.isDeadOrDying() && !d.isStaggered() && !d.isBound()
                && d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOVERING;
    }

    private boolean ready(Attack x, long now) {
        return now >= readyAt.getOrDefault(x, 0L);
    }

    /** Who it may attack: survival players near it, its fighters first. */
    private List<ServerPlayer> targets(ServerLevel level) {
        double r = RANGE.get();
        List<ServerPlayer> all = new ArrayList<>(), fighters = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.getAbilities().instabuild || p.distanceToSqr(d) > r * r) continue;
            all.add(p);
            if (d.fighters().has(p.getUUID())) fighters.add(p);
        }
        List<ServerPlayer> out = fighters.isEmpty() ? all : fighters;
        out.sort((x, y) -> x.getUUID().compareTo(y.getUUID()));
        return out;
    }

    private boolean suits(ServerLevel level, Attack x, List<ServerPlayer> targets) {
        return switch (x) {
            case GROUNDING_CHAIN -> targets.stream().anyMatch(p -> flier(level, p));
            case TOWER_SWEEP -> targets.stream().anyMatch(p -> tower(level, p) != null);
            case LAST_BREATH -> d.getHealth() / Math.max(1.0F, d.getMaxHealth()) <= LB_FIRST.get();
            default -> true;
        };
    }

    @Nullable
    private ServerPlayer aim(ServerLevel level, Attack x, List<ServerPlayer> targets) {
        List<ServerPlayer> c = new ArrayList<>();
        for (ServerPlayer p : targets) {
            if (x == Attack.GROUNDING_CHAIN && !flier(level, p)) continue;
            if (x == Attack.TOWER_SWEEP && tower(level, p) == null) continue;
            c.add(p);
        }
        int lastIndex = -1;
        for (int i = 0; i < c.size(); i++) if (c.get(i).getUUID().equals(lastTarget)) lastIndex = i;
        int i = DragonFightPlan.target(c.size(), lastIndex, rotateTargets(), d.getRandom().nextDouble());
        return i < 0 ? null : c.get(i);
    }

    private int cooldown(Attack x) {
        int base = switch (x) {
            case BREATH_STRAFE -> STRAFE_CD.i();
            case STORM_CALL -> STORM_CD.i();
            case TOWER_SWEEP -> SWEEP_T_CD.i();
            case LANE_CHARGE -> LANE_CD.i();
            case BREATH_SWEEP -> BS_CD.i();
            case TALON_RAKE -> RAKE_CD.i();
            case DOWNDRAFT -> DD_CD.i();
            case GROUNDING_CHAIN -> GC_CD.i();
            case STARFALL_DIVE -> DIVE_CD.i();
            case ABYSS_BARRAGE -> BAR_CD.i();
            case SPIRAL_BREATH -> SP_CD.i();
            case LAST_BREATH -> LB_CD.i();
            default -> 0;
        };
        return (int) Math.round(base * (d.isWild() ? WILD_COOLDOWN.get() : 1.0));
    }

    private int gap() {
        return d.fightPhase() == Phase.UNBOUND ? GAP_P3.i() : GAP.i();
    }

    private int telegraph(int base) {
        return DragonFightPlan.telegraph(base, d.ageParams().speed(), telegraphAgeScale(), MIN_TELEGRAPH.i());
    }

    private double rad(double r) {
        return r * (d.isWild() ? WILD_RADIUS.get() : 1.0);
    }

    private float dmg(double v) {
        return DragonFightPlan.scaled(v, d.isWild() ? WILD_DAMAGE.get() : 1.0);
    }

    private boolean start(ServerLevel level, Attack x, ServerPlayer p, List<ServerPlayer> targets) {
        long now = level.getGameTime();
        var phases = d.getPhaseManager();
        last = x;
        lastTarget = p.getUUID();
        readyAt.put(x, now + cooldown(x));
        if (x == Attack.BREATH_STRAFE) {
            d.strafeAt(p);
            nextAt = now + gap() + 60;
            return true;
        }
        if (x == Attack.LANE_CHARGE) {
            // Vanilla's charge: the dragon's wind-up holds it (dragon.chargeWindup) and draws the lane (laneTicks).
            phases.setPhase(EnderDragonPhase.CHARGING_PLAYER);
            phases.getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(p.position());
            nextAt = now + gap() + 80;
            return true;
        }
        if (!x.picked() || x.run != DragonFightPlan.Run.SCRIPTED) return false;
        current = x;
        victim = p;
        t = stage = stageT = 0;
        hit.clear();
        lastHit.clear();
        orbs.clear();
        diving = false;
        phases.setPhase(EnderDragonPhase.HOVERING);
        hold(d.position(), 0.0);
        look = p.position();
        groundY = ground(level, p.position());
        switch (x) {
            case STORM_CALL -> {
                tele = telegraph(STORM_TELE.i());
                hold(d.position().add(0, 10, 0), 0.5);
                int n = DragonFightPlan.count(STORM_RINGS.i(), STORM_PER.i(), targets.size());
                List<double[]> xz = new ArrayList<>();
                for (ServerPlayer q : targets) xz.add(new double[] {q.getX(), q.getZ()});
                for (double[] s : DragonFightPlan.barrage(xz, n, STORM_SPREAD.get(), d.getRandom().nextLong()))
                    orbs.add(new Vec3(s[0], ground(level, new Vec3(s[0], p.getY(), s[1])), s[1]));
                pose(POSE_ROAR);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 8.0F, 0.6F);
            }
            case TOWER_SWEEP -> {
                EndCrystal c = tower(level, p);
                if (c == null) return cancel();
                tele = telegraph(SWEEP_T_TELE.i());
                spot = new Vec3(c.getX(), p.getY() + 1.0, c.getZ()); // the band's centre, on the tower's axis
                Vec3 out = flat(d.position().subtract(spot));
                hold(spot.add(out.scale(SWEEP_T_STANDOFF.get())), 1.0);
                look = spot;
                pose(POSE_HOVER);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 1.8F);
            }
            case BREATH_SWEEP -> {
                tele = telegraph(BS_TELE.i());
                spot = new Vec3(p.getX(), groundY, p.getZ());
                Vec3 out = flat(d.position().subtract(spot));
                Vec3 hang = spot.add(out.scale(8.0));
                hold(new Vec3(hang.x, groundY + BS_HEIGHT.get(), hang.z), 1.2);
                angle0 = DragonFightPlan.yaw(hang.x, hang.z, spot.x, spot.z) - BS_ARC.get() / 2.0;
                look = spot;
                pose(POSE_BREATH);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.5F);
            }
            case TALON_RAKE -> {
                tele = telegraph(RAKE_TELE.i());
                Vec3 dir = flat(p.position().subtract(d.position()));
                double half = RAKE_LENGTH.get() / 2.0, y = groundY + RAKE_HEIGHT.get();
                a = new Vec3(p.getX() - dir.x * half, y, p.getZ() - dir.z * half);
                b = new Vec3(p.getX() + dir.x * half, y, p.getZ() + dir.z * half);
                hold(a, 1.6);
                look = b;
                pose(POSE_HOVER);
            }
            case DOWNDRAFT -> {
                tele = telegraph(DD_TELE.i());
                spot = new Vec3(p.getX(), groundY, p.getZ());
                hold(spot.add(0, DD_HEIGHT.get(), 0), 1.2);
                pose(POSE_ROAR);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.9F);
            }
            case GROUNDING_CHAIN -> {
                tele = telegraph(GC_TELE.i());
                pose(POSE_HOVER);
            }
            case STARFALL_DIVE -> {
                tele = telegraph(DIVE_TELE.i());
                spot = new Vec3(p.getX(), groundY, p.getZ());
                hold(spot.add(0, DIVE_CLIMB.get(), 0), 1.6);
                look = spot;
                pose(POSE_HOVER);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 8.0F, 1.4F);
            }
            case ABYSS_BARRAGE -> {
                tele = telegraph(BAR_WARN.i());
                List<double[]> xz = new ArrayList<>();
                double cx = 0, cz = 0;
                for (ServerPlayer q : targets) {
                    xz.add(new double[] {q.getX(), q.getZ()});
                    cx += q.getX() / targets.size();
                    cz += q.getZ() / targets.size();
                }
                spot = new Vec3(cx, groundY, cz);
                int n = DragonFightPlan.count(BAR_ORBS.i(), BAR_PER.i(), targets.size());
                for (double[] s : DragonFightPlan.barrage(xz, n, rad(BAR_SPREAD.get()), d.getRandom().nextLong()))
                    orbs.add(new Vec3(s[0], ground(level, new Vec3(s[0], p.getY(), s[1])), s[1]));
                hold(spot.add(0, BAR_HEIGHT.get(), 0), 1.2);
                pose(POSE_HOVER);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 8.0F, 0.8F);
            }
            case SPIRAL_BREATH -> {
                tele = telegraph(SP_TELE.i());
                BlockPos o = d.getFightOrigin();
                groundY = ground(level, Vec3.atBottomCenterOf(o).add(0, 8, 0));
                spot = new Vec3(o.getX() + 0.5, groundY, o.getZ() + 0.5);
                hold(spot.add(0, SP_HEIGHT.get(), 0), 1.2);
                angle0 = d.getRandom().nextDouble() * 360.0;
                turn = d.getRandom().nextBoolean() ? 1.0 : -1.0;
                pose(POSE_HOVER);
            }
            case LAST_BREATH -> {
                tele = telegraph(LB_CHARGE.i());
                BlockPos o = d.getFightOrigin();
                spot = new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
                hold(spot.add(0, LB_HEIGHT.get(), 0), 1.5);
                pose(POSE_ROAR);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 10.0F, 0.5F);
            }
            default -> {
                return cancel();
            }
        }
        return true;
    }

    private boolean cancel() {
        current = null;
        pose(POSE_NONE);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        return false;
    }

    private void end(boolean normal) {
        current = null;
        diving = false;
        drive = null;
        victim = null;
        orbs.clear();
        pose(POSE_NONE);
        if (!d.isStaggered() && !d.isBound() && d.isAlive() && !d.isDeadOrDying()
                && d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOVERING)
            d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        nextAt = d.level().getGameTime() + gap();
    }

    // ---- each attack's ticks ----

    private void run(ServerLevel level) {
        if (look != null) d.face(look);
        if (d.getPhaseManager().getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.DragonHoverAccessor hover)
            hover.endoverhaul$setTargetLocation(look != null ? new Vec3(look.x, d.getY(), look.z) : d.position());
        switch (current) {
            case STORM_CALL -> stormCall(level);
            case TOWER_SWEEP -> towerSweep(level);
            case BREATH_SWEEP -> breathSweep(level);
            case TALON_RAKE -> talonRake(level);
            case DOWNDRAFT -> downdraft(level);
            case GROUNDING_CHAIN -> groundingChain(level);
            case STARFALL_DIVE -> starfallDive(level);
            case ABYSS_BARRAGE -> abyssBarrage(level);
            case SPIRAL_BREATH -> spiralBreath(level);
            case LAST_BREATH -> lastBreath(level);
            default -> end(true);
        }
        t++;
        stageT++;
    }

    private void next() {
        stage++;
        stageT = 0;
    }

    private void stormCall(ServerLevel level) {
        double r = rad(STORM_RADIUS.get());
        if (t < tele) {
            if (t % 3 == 0) for (Vec3 s : orbs) {
                ring(level, s.add(0, 0.2, 0), r, mark(CYAN, 1.3F), 16);
                send(level, ParticleTypes.END_ROD, s.x, s.y + 0.5, s.z, 2, r * 0.4, 0.2, r * 0.4, 0.04);
            }
            if (t == tele / 2) for (Vec3 s : orbs) send(level, mark(GOLD, 2.0F), s.x, s.y + 24, s.z, 12, 1.5, 0.2, 1.5, 0.0);
        } else if (t == tele) {
            for (Vec3 s : orbs) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(s.x, s.y, s.z);
                    bolt.setVisualOnly(true); // a cyan-white flash that never sets fire
                    level.addFreshEntity(bolt);
                }
                send(level, mark(PALE, 2.0F), s.x, s.y + 1, s.z, 30, r * 0.5, 1.5, r * 0.5, 0.0);
                for (ServerPlayer p : near(level, s, r + 1))
                    if (flatDist(p.position(), s) <= r && Math.abs(p.getY() - s.y) <= 3) strike(p, dmg(STORM_BOLT.get()), physical());
            }
        } else if (t >= tele + 10) end(true);
    }

    private void towerSweep(ServerLevel level) {
        double band = SWEEP_T_BAND.get(), reach = SWEEP_T_REACH.get();
        if (t < tele) {
            if (t % 3 == 0) for (int k = 0; k < 3; k++)
                ring(level, spot.add(0, -band / 2.0 + band * k / 2.0, 0), reach, mark(CYAN, 1.2F), 24);
            if (t == tele - 10) sound(level, SoundEvents.ENDER_DRAGON_GROWL, 8.0F, 2.0F);
        } else if (t == tele) {
            pose(POSE_ROAR);
            sound(level, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 0.6F);
            ring(level, spot, reach, ParticleTypes.SWEEP_ATTACK, 12);
            for (ServerPlayer p : near(level, spot, reach + band)) {
                if (flatDist(p.position(), spot) > reach || Math.abs(p.getY() + 0.5 - spot.y) > band / 2.0 + 1.0 || !seen(level, p)) continue;
                strike(p, dmg(SWEEP_T_DAMAGE.get()), physical());
                Vec3 in = flat(spot.subtract(p.position())).scale(SWEEP_T_PUSH.get());
                p.push(in.x, 0.05, in.z); // into the tower, never off it
                p.hurtMarked = true;
            }
        } else if (t >= tele + 10) end(true);
    }

    private void breathSweep(ServerLevel level) {
        double len = rad(BS_LENGTH.get()), width = rad(BS_WIDTH.get()), blind = rad(BS_BLIND.get());
        int sweep = BS_TICKS.i();
        Vec3 c = new Vec3(drive.x, groundY, drive.z);
        if (t < tele) {
            if (t % 3 == 0) stream(level, c, angle0, blind, len, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), 1);
            send(level, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), mouth().x, mouth().y, mouth().z, 3, 1.5, 1.0, 1.5, 0.0);
            return;
        }
        int s = t - tele;
        if (s >= sweep + 5) {
            end(true);
            return;
        }
        if (s >= sweep) return;
        double ang = DragonFightPlan.sweepAngle(angle0, BS_ARC.get(), s, sweep);
        look = c.add(dir(ang).scale(10));
        if (s % 2 == 0) {
            stream(level, c, ang, blind, len, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), 3);
            if (s % 10 == 0) sound(level, SoundEvents.ENDER_DRAGON_SHOOT, 4.0F, 0.6F);
        }
        for (ServerPlayer p : near(level, c, len + 2))
            if (Math.abs(p.getY() - groundY) < 4 && DragonFightPlan.inStream(p.getX(), p.getZ(), c.x, c.z, ang, width, len, blind) && every(p, 10))
                strike(p, dmg(BS_DPS.get() / 2.0), d.damageSources().dragonBreath());
        if (s % 20 == 10) pools.add(new Pool(c.add(dir(ang).scale(len * 0.6)), rad(BS_POOL_R.get()), level.getGameTime() + BS_POOL_TICKS.i(), dmg(BS_POOL_DPS.get())));
    }

    private void talonRake(ServerLevel level) {
        double gap = rad(RAKE_GAP.get()), strip = rad(RAKE_STRIP.get());
        if (stage == 0) {
            if (t % 3 == 0) rakeStrips(level, gap, strip);
            if (t % 10 == 0) sound(level, SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 1.2F + 0.02F * t);
            if (t >= tele && (d.position().distanceTo(a) < 4 || t >= tele + 40)) {
                next();
                hold(b, RAKE_SPEED.get());
                pose(POSE_DIVE);
                sound(level, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 1.2F);
            }
            return;
        }
        double[] me = DragonFightPlan.frame(d.getX(), d.getZ(), a.x, a.z, b.x, b.z);
        for (ServerPlayer p : near(level, d.position(), 12)) {
            double[] f = DragonFightPlan.frame(p.getX(), p.getZ(), a.x, a.z, b.x, b.z);
            if (Math.abs(f[0] - me[0]) > 3 || Math.abs(p.getY() - groundY) > RAKE_HEIGHT.get() + 2) continue;
            if (DragonFightPlan.inRake(p.getX(), p.getZ(), a.x, a.z, b.x, b.z, gap, strip) && hit.add(p.getUUID())) {
                strike(p, dmg(RAKE_DAMAGE.get()), physical());
                send(level, ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 10, 0.4, 0.4, 0.4, 0.2);
            }
        }
        if (d.position().distanceTo(b) < 3 || stageT > RAKE_LENGTH.get() / Math.max(0.2, RAKE_SPEED.get()) + 20) end(true);
    }

    private void rakeStrips(ServerLevel level, double gap, double strip) {
        Vec3 f = flat(b.subtract(a)), r = new Vec3(-f.z, 0, f.x);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 off = r.scale(side * (gap / 2.0 + strip / 2.0));
            line(level, new Vec3(a.x, groundY + 0.2, a.z).add(off), new Vec3(b.x, groundY + 0.2, b.z).add(off), mark(CYAN, 1.2F), 1.5);
        }
    }

    private void downdraft(ServerLevel level) {
        double r = rad(DD_RADIUS.get());
        int beats = DD_BEATS.i(), every = DD_EVERY.i();
        if (stage == 0) {
            if (t % 2 == 0) {
                ring(level, spot.add(0, 0.2, 0), r, mark(CYAN, 1.3F), 24);
                for (int i = 0; i < 6; i++) {
                    double ang = d.getRandom().nextDouble() * Math.PI * 2;
                    Vec3 at = spot.add(Math.cos(ang) * r, 0.3, Math.sin(ang) * r);
                    send(level, ParticleTypes.CLOUD, at.x, at.y, at.z, 0, -Math.cos(ang), 0, -Math.sin(ang), 0.25);
                }
            }
            if (t >= tele) next();
            return;
        }
        if (stage == 1) {
            if (stageT % every == 0) {
                sound(level, SoundEvents.ENDER_DRAGON_FLAP, 10.0F, 0.6F);
                ring(level, spot.add(0, 0.4, 0), r * 0.6, ParticleTypes.CLOUD, 24);
                Vec3 c = new Vec3(d.getX(), groundY, d.getZ());
                for (ServerPlayer p : near(level, c, r + 2)) {
                    if (flatDist(p.position(), c) > r || p.getY() > d.getY() + 2 || p.getY() < groundY - 3) continue;
                    double push = DragonFightPlan.downdraftPush(DD_PUSH.get(), p.isShiftKeyDown(), DD_CROUCH.get());
                    Vec3 out = flat(p.position().subtract(c)).scale(push * 0.35);
                    p.push(out.x, 0.25, out.z);
                    p.hurtMarked = true;
                    if (!p.isShiftKeyDown()) strike(p, dmg(DD_DAMAGE.get()), physical());
                }
                if (deflectProjectiles())
                    for (Projectile pr : level.getEntitiesOfClass(Projectile.class, d.getBoundingBox().inflate(r + 4))) {
                        if (pr.getOwner() == d) continue;
                        pr.setDeltaMovement(pr.getDeltaMovement().scale(-0.6));
                        pr.hasImpulse = true;
                    }
            }
            if (stageT >= every * (beats - 1) + 1) {
                next();
                hold(spot.add(0, 4, 0), 0.8);
                pose(POSE_HOVER);
            }
            return;
        }
        if (stageT >= DD_LOW.i()) end(true); // hanging low: the opening for arrows
    }

    private void groundingChain(ServerLevel level) {
        if (victim == null || !victim.isAlive()) {
            end(true);
            return;
        }
        look = victim.position();
        if (t < tele) {
            send(level, mark(GOLD, 1.5F), mouth().x, mouth().y - 0.2, mouth().z, 4, 0.4, 0.2, 0.4, 0.0);
            if (t % 5 == 0) sound(level, SoundEvents.CHAIN_STEP, 3.0F, 0.6F + 0.05F * t);
        } else if (t == tele) {
            d.playAction("spit");
            ChainShot.fire(level, ChainShot.Kind.DRAGON, mouth(), victim, GC_SPEED.get(),
                    dmg(GC_DAMAGE.get()), GC_FOLD.i(), null);
            sound(level, SoundEvents.CHAIN_PLACE, 4.0F, 0.5F);
        } else if (t >= tele + 5) end(true);
    }

    private void starfallDive(ServerLevel level) {
        if (stage == 0) {
            double r = DragonFightPlan.ring(rad(DIVE_RING_FROM.get()), rad(DIVE_RING_TO.get()), t / (double) Math.max(1, tele));
            if (t % 2 == 0) ring(level, spot.add(0, 0.2, 0), r, mark(CYAN, 1.5F), 28);
            send(level, mark(GOLD, 2.2F), mouth().x, mouth().y + 0.1, mouth().z, 3, 0.3, 0.3, 0.3, 0.0);
            if (t % 8 == 0) send(level, ParticleTypes.END_ROD, mouth().x, mouth().y + 0.1, mouth().z, 4, 0.2, 0.2, 0.2, 0.05);
            if (t >= tele && (d.position().distanceTo(drive) < 6 || t >= tele + 60)) {
                next();
                diving = true;
                hold(spot.add(0, 1, 0), DIVE_SPEED.get());
                pose(POSE_DIVE);
                sound(level, SoundEvents.ENDER_DRAGON_GROWL, 10.0F, 1.6F);
            }
            return;
        }
        if (stage == 1) {
            ring(level, spot.add(0, 0.2, 0), rad(DIVE_RING_TO.get()), mark(CYAN, 1.5F), 28);
            if (d.getY() <= groundY + 3 || d.position().distanceTo(spot) < 3 || stageT > 80) {
                diving = false;
                impact(level);
                next();
                hold(new Vec3(d.getX(), Math.max(d.getY(), groundY + 1.5), d.getZ()), 0.0);
                pose(POSE_HOVER);
            }
            return;
        }
        if (stageT >= DIVE_RECOVER.i()) end(true); // down on the ground: in reach of swords
    }

    private void impact(ServerLevel level) {
        Vec3 c = new Vec3(d.getX(), groundY, d.getZ());
        double in = rad(DIVE_INNER_R.get()), out = rad(DIVE_OUTER_R.get());
        sound(level, SoundEvents.DRAGON_FIREBALL_EXPLODE, 10.0F, 0.6F);
        sound(level, SoundEvents.ANVIL_LAND, 6.0F, 0.5F);
        ring(level, c.add(0, 0.3, 0), in, mark(CYAN, 2.0F), 32);
        ring(level, c.add(0, 0.3, 0), out, mark(GOLD, 1.6F), 40);
        send(level, ParticleTypes.CRIT, c.x, c.y + 1, c.z, 60, in * 0.5, 0.5, in * 0.5, 0.4);
        for (ServerPlayer p : near(level, c, out + 2)) {
            double dist = flatDist(p.position(), c);
            if (Math.abs(p.getY() - groundY) > 6 || dist > out) continue;
            strike(p, dmg(dist <= in ? DIVE_INNER.get() : DIVE_OUTER.get()), physical());
            Vec3 push = flat(p.position().subtract(c)).scale(0.8);
            p.push(push.x, 0.4, push.z);
            p.hurtMarked = true;
        }
    }

    private void abyssBarrage(ServerLevel level) {
        double r = rad(BAR_R.get());
        int spacing = BAR_SPACING.i();
        // it circles over the barrage while it throws
        double ang = Math.toRadians(t * 3.0);
        drive = spot.add(Math.cos(ang) * 12, BAR_HEIGHT.get(), Math.sin(ang) * 12);
        look = spot;
        for (int i = 0; i < orbs.size(); i++) {
            Vec3 s = orbs.get(i);
            int show = i * spacing, land = show + tele;
            if (t >= show && t < land) {
                if ((t - show) % 3 == 0) {
                    ring(level, s.add(0, 0.2, 0), r, mark(CYAN, 1.3F), 16);
                    // its number: as many gold pips in the ring as its place in the order
                    for (int k = 0; k <= Math.min(i, 8); k++)
                        send(level, mark(GOLD, 1.0F), s.x - 0.8 + k * 0.2, s.y + 0.3, s.z, 1, 0, 0, 0, 0);
                }
                if (land - t <= 6) send(level, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), s.x, s.y + (land - t) * 3.0, s.z, 6, 0.3, 0.5, 0.3, 0.0);
            } else if (t == land) {
                send(level, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), s.x, s.y + 0.5, s.z, 40, r * 0.5, 0.4, r * 0.5, 0.02);
                level.playSound(null, BlockPos.containing(s), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.9F);
                for (ServerPlayer p : near(level, s, r + 1))
                    if (flatDist(p.position(), s) <= r && Math.abs(p.getY() - s.y) <= 3) strike(p, dmg(BAR_DAMAGE.get()), d.damageSources().dragonBreath());
                pools.add(new Pool(s, r, level.getGameTime() + BAR_POOL_TICKS.i(), dmg(BAR_POOL_DPS.get())));
            }
        }
        if (t >= (orbs.size() - 1) * spacing + tele + 10) end(true);
    }

    private void spiralBreath(ServerLevel level) {
        int arms = SP_ARMS.i();
        double r = rad(SP_RADIUS.get()), w = rad(SP_WIDTH.get()), clear = SP_CLEAR.get();
        if (t < tele) {
            // Each arm's lane painted on the ground in abyss cyan (its two edges, dense), a star-gold arrow at its tip
            // and down its length showing which way it will turn, the safe circle under the dragon pale, its reach faint.
            if (t % 2 == 0) {
                for (int i = 0; i < arms; i++) {
                    double ang = angle0 + 360.0 * i / arms;
                    armEdges(level, spot, ang, clear, r, w / 2.0, mark(CYAN, 1.4F), LookConfig.SPIRAL_STEP.get());
                    turnArrow(level, spot, ang, r, mark(GOLD, 1.5F));
                    turnArrow(level, spot, ang, Math.max(clear + 2, r * 0.55), mark(GOLD, 1.2F));
                }
                ring(level, spot.add(0, 0.2, 0), clear, mark(PALE, 1.2F), 14);
            }
            if (t % 6 == 0) ring(level, spot.add(0, 0.2, 0), r, mark(CYAN, 0.9F), 40);
            if (t % 4 == 0) for (int i = 0; i < arms; i++) stream(level, spot, angle0 + 360.0 * i / arms, clear, r, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), 1);
            return;
        }
        int s = t - tele;
        if (s >= SP_TICKS.i()) {
            end(true);
            return;
        }
        double ang = angle0 + turn * SP_SPEED.get() * s / 20.0;
        look = spot.add(dir(ang).scale(10));
        if (s % 2 == 0) for (int i = 0; i < arms; i++) {
            stream(level, spot, ang + 360.0 * i / arms, clear, r, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), 2);
            armEdges(level, spot, ang + 360.0 * i / arms, clear, r, w / 2.0, mark(CYAN, 1.1F), LookConfig.SPIRAL_STEP.get() * 2); // where it burns now
        }
        if (s % 20 == 0) sound(level, SoundEvents.ENDER_DRAGON_SHOOT, 4.0F, 0.5F);
        for (ServerPlayer p : near(level, spot, r + 2))
            if (Math.abs(p.getY() - groundY) < 5 && DragonFightPlan.onArm(p.getX(), p.getZ(), spot.x, spot.z, ang, arms, w, clear, r) && every(p, SP_REHIT.i()))
                strike(p, dmg(SP_DAMAGE.get()), d.damageSources().dragonBreath());
    }

    private void lastBreath(ServerLevel level) {
        if (stage == 0) {
            if (d.position().distanceTo(drive) < 4 || stageT > 80) {
                next();
                hold(d.position(), 0.0); // it hangs still: arrows are free
                send(level, new DustParticleOptions(NAVY, 3.0F), d.getX(), d.getY() + 4, d.getZ(), 80, 12, 4, 12, 0.0);
            }
            return;
        }
        if (stage == 1) {
            send(level, mark(GOLD, 2.0F), mouth().x, mouth().y - 0.1, mouth().z, 4, 0.3, 0.3, 0.3, 0.0);
            int chime = Math.max(1, tele / 5);
            if (stageT % chime == 0 && stageT / chime < 5)
                sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 10.0F, 0.6F + 0.25F * (stageT / chime));
            if (stageT >= tele) {
                breathe(level);
                next();
            }
            return;
        }
        if (stageT >= 10) end(true);
    }

    private void breathe(ServerLevel level) {
        pose(POSE_BREATH);
        sound(level, SoundEvents.ENDER_DRAGON_GROWL, 12.0F, 0.4F);
        Vec3 from = mouth();
        send(level, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), from.x, from.y, from.z, 120, 3, 2, 3, 0.1);
        for (ServerPlayer p : near(level, from, LB_RANGE.get())) {
            Vec3 eye = p.getEyePosition();
            if (!DragonFightPlan.exposed(solidBetween(level, from, eye, LB_COVER.i()), LB_COVER.i())) continue;
            strike(p, dmg(LB_DAMAGE.get()), d.damageSources().dragonBreath());
            line(level, from, eye, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), 1.5);
        }
    }

    /** Solid blocks along the line (each counted once), stopping once {@code enough} are found. */
    private static int solidBetween(ServerLevel level, Vec3 from, Vec3 to, int enough) {
        Vec3 v = to.subtract(from);
        double len = v.length();
        if (len < 1.0E-3) return 0;
        Set<BlockPos> seen = new HashSet<>();
        int solid = 0;
        for (double s = 0; s < len; s += 0.4) {
            BlockPos bp = BlockPos.containing(from.add(v.scale(s / len)));
            if (seen.add(bp) && !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty() && ++solid >= enough) return solid;
        }
        return solid;
    }

    // ---- anchored: the thrash ----

    /** While an anchor's chain holds it: it coils, then every {@code thrashEvery} ticks a flash and a thrash. */
    void thrash(ServerLevel level, int held) {
        int coil = TH_COIL.i(), every = Math.max(1, TH_EVERY.i()), flash = TH_FLASH.i();
        double r = rad(TH_RADIUS.get());
        Vec3 c = d.position();
        if (held < coil) {
            if (held % 4 == 0) send(level, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), c.x, c.y + 1, c.z, 6, 2, 1, 2, 0.0);
            return;
        }
        int k = (held - coil) % every;
        if (k >= every - 1 - flash && k < every - 1) ring(level, c.add(0, 1, 0), r, ParticleTypes.WITCH, 20); // the purple flash
        if (k != every - 1) return;
        d.playAction("hurt");
        sound(level, SoundEvents.ENDER_DRAGON_FLAP, 10.0F, 0.5F);
        sound(level, SoundEvents.CHAIN_BREAK, 4.0F, 0.6F);
        for (ServerPlayer p : near(level, c, r + 2)) {
            if (p.distanceTo(d) > r) continue;
            strike(p, dmg(TH_DAMAGE.get()), physical());
            Vec3 push = flat(p.position().subtract(c)).scale(TH_PUSH.get());
            p.push(push.x, 0.3, push.z);
            p.hurtMarked = true;
        }
    }

    // ---- pools ----

    private void poolsTick(ServerLevel level) {
        if (pools.isEmpty()) return;
        long now = level.getGameTime();
        pools.removeIf(p -> now >= p.until);
        for (Pool p : pools) {
            if (now % 5 == 0) send(level, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), p.at.x, p.at.y + 0.3, p.at.z, 6, p.r * 0.5, 0.1, p.r * 0.5, 0.0);
            if (now % 20 != 0) continue;
            for (ServerPlayer q : near(level, p.at, p.r + 1))
                if (flatDist(q.position(), p.at) <= p.r && Math.abs(q.getY() - p.at.y) < 2) strike(q, (float) p.dps, d.damageSources().dragonBreath());
        }
    }

    /** Breath pools on the ground now (tests). */
    public int pools() {
        return pools.size();
    }

    // ---- helpers ----

    /**
     * Its mouth: the head part's centre, or (a dragon with no AI, whose parts never move) a point ahead of its body
     * where the head would be.
     */
    private Vec3 mouth() {
        Vec3 h = new Vec3(d.head.getX(), d.head.getY(0.5), d.head.getZ());
        double s = d.renderScale();
        if (h.distanceToSqr(d.position()) < 400.0 * s * s) return h;
        double yaw = Math.toRadians(d.getYRot());
        return d.position().add(Math.sin(yaw) * 7.0 * s, 1.0 * s, -Math.cos(yaw) * 7.0 * s);
    }

    private void hold(Vec3 at, double speed) {
        drive = at;
        driveSpeed = speed;
    }

    private void pose(int pose) {
        d.setAttackPose(pose);
    }

    private DamageSource physical() {
        return d.damageSources().mobAttack(d);
    }

    private void strike(ServerPlayer p, float amount, DamageSource source) {
        struck.add(p.getUUID());
        if (amount > 0 && !p.getAbilities().invulnerable) p.hurt(source, amount);
    }

    /** True at most once every {@code ticks} for {@code p} (rehit timers). */
    private boolean every(ServerPlayer p, int ticks) {
        Integer at = lastHit.get(p.getUUID());
        if (at != null && t - at < ticks) return false;
        lastHit.put(p.getUUID(), t);
        return true;
    }

    private List<ServerPlayer> near(ServerLevel level, Vec3 c, double r) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players())
            if (p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild && p.position().distanceToSqr(c) <= (r + 4) * (r + 4)) out.add(p);
        return out;
    }

    private boolean seen(ServerLevel level, ServerPlayer p) {
        Vec3 from = mouth();
        return level.clip(new ClipContext(from, p.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, d)).getType() == HitResult.Type.MISS;
    }

    /** A flier (gliding, riding something airborne) or a player {@code groundingChain.minHeight} over the ground. */
    private boolean flier(ServerLevel level, ServerPlayer p) {
        if (p.isFallFlying() || p.getVehicle() != null && !p.getVehicle().onGround()) return true;
        return p.getY() - ground(level, p.position()) >= GC_HEIGHT.get();
    }

    /** The tower crystal {@code p} is climbing, {@code towerSweep.triggerHeight} up its tower; null if none. */
    @Nullable
    private EndCrystal tower(ServerLevel level, ServerPlayer p) {
        double reach = SWEEP_T_REACH.get();
        for (EndCrystal c : level.getEntitiesOfClass(EndCrystal.class, p.getBoundingBox().inflate(reach, 64, reach))) {
            if (!c.showsBottom() || flatDist(p.position(), c.position()) > reach || p.getY() > c.getY() + 2) continue;
            double base = Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                double ang = Math.PI / 2 * i;
                Vec3 at = c.position().add(Math.cos(ang) * (reach + 3), 0, Math.sin(ang) * (reach + 3));
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(at.x), (int) Math.floor(at.z));
                if (y > level.getMinBuildHeight() + 1) base = Math.min(base, y);
            }
            if (base == Double.MAX_VALUE) base = c.getY() - 20;
            if (p.getY() - base >= SWEEP_T_HEIGHT.get()) return c;
        }
        return null;
    }

    /** The ground under {@code at}: the top block below it, or its own height over the void. */
    private static double ground(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos m = BlockPos.containing(at).mutable();
        for (int i = 0; i < 48 && m.getY() > level.getMinBuildHeight(); i++, m.move(0, -1, 0))
            if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) return m.getY() + 1.0;
        return Math.floor(at.y);
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : f.normalize();
    }

    private static double flatDist(Vec3 p, Vec3 q) {
        return Math.hypot(p.x - q.x, p.z - q.z);
    }

    /** The unit heading of vanilla yaw {@code angle} (degrees), flat. */
    private static Vec3 dir(double angle) {
        double r = Math.toRadians(angle);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    private void sound(ServerLevel level, SoundEvent s, float volume, float pitch) {
        if (!d.isSilent()) level.playSound(null, d.getX(), d.getY(), d.getZ(), s, SoundSource.HOSTILE, volume, pitch);
    }

    /** Sends particles only to players within {@code dragonAttacks.markerRange}, from far off. */
    private void send(ServerLevel level, ParticleOptions o, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
        double r = MARKER_RANGE.get();
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(x, y, z) <= r * r) level.sendParticles(p, o, true, x, y, z, n, dx, dy, dz, speed);
    }

    /** A telegraph's mark: full-bright dust in a palette colour, sized by {@code look.marks.scale}. */
    private static ParticleOptions mark(Vector3f colour, float size) {
        return new MarkParticle(colour, size * LookConfig.MARK_SCALE.f());
    }

    /** Marks get {@code look.marks.density} times the points; other particles keep theirs. */
    private static int dense(ParticleOptions o, int points) {
        return o instanceof MarkParticle ? Math.max(points, (int) Math.ceil(points * LookConfig.MARK_DENSITY.get())) : points;
    }

    /** An arm's lane: its two edges, {@code half} either side of the line along {@code angle}, from {@code from} to {@code to} out. */
    private void armEdges(ServerLevel level, Vec3 c, double angle, double from, double to, double half, ParticleOptions o, double step) {
        Vec3 f = dir(angle), side = new Vec3(-f.z, 0, f.x).scale(half);
        for (double s = from; s <= to; s += step) {
            Vec3 at = c.add(f.scale(s));
            send(level, o, at.x + side.x, at.y + 0.2, at.z + side.z, 1, 0, 0, 0, 0);
            send(level, o, at.x - side.x, at.y + 0.2, at.z - side.z, 1, 0, 0, 0, 0);
        }
    }

    /** A gold arrow along the turn at radius {@code r} from an arm: an arc ahead of it, then a chevron at its head. */
    private void turnArrow(ServerLevel level, Vec3 c, double angle, double r, ParticleOptions o) {
        double span = LookConfig.SPIRAL_ARROW.get();
        if (span <= 0) return;
        double stepDeg = Math.toDegrees(0.8 / Math.max(1, r));
        for (double a = 0; a <= span; a += stepDeg) {
            Vec3 at = c.add(dir(angle + turn * a).scale(r));
            send(level, o, at.x, at.y + 0.25, at.z, 1, 0, 0, 0, 0);
        }
        Vec3 tip = c.add(dir(angle + turn * span).scale(r)).add(0, 0.25, 0);
        Vec3 back = c.add(dir(angle + turn * (span - Math.toDegrees(2.2 / Math.max(1, r)))).scale(r)).add(0, 0.25, 0);
        Vec3 out = flat(back.subtract(c)).scale(1.3);
        line(level, tip, back.add(out), o, 0.5);
        line(level, tip, back.subtract(out), o, 0.5);
    }

    private void ring(ServerLevel level, Vec3 c, double r, ParticleOptions o, int points) {
        points = dense(o, points);
        for (int i = 0; i < points; i++) {
            double ang = Math.PI * 2 * i / points;
            send(level, o, c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r, 1, 0, 0, 0, 0);
        }
    }

    private void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions o, double step) {
        Vec3 v = to.subtract(from);
        double len = v.length();
        if (len < 1.0E-3) return;
        if (o instanceof MarkParticle) step /= LookConfig.MARK_DENSITY.get();
        for (double s = 0; s <= len; s += step) {
            Vec3 at = from.add(v.scale(s / len));
            send(level, o, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    /** A breath stream (or its painted warning) from {@code c} along {@code angle}, between {@code from} and {@code to} out. */
    private void stream(ServerLevel level, Vec3 c, double angle, double from, double to, ParticleOptions o, int n) {
        Vec3 f = dir(angle);
        for (double s = from; s <= to; s += 1.5) {
            Vec3 at = c.add(f.scale(s));
            send(level, o, at.x, at.y + 0.4, at.z, n, 0.2, 0.1, 0.2, 0.0);
        }
    }

    /** The lane a charge will fly, drawn on the ground while the wind-up's last {@code laneCharge.laneTicks} run. */
    void lane(ServerLevel level, Vec3 target) {
        Vec3 from = new Vec3(d.getX(), ground(level, d.position()), d.getZ());
        double gy = ground(level, target.add(0, 2, 0));
        Vec3 to = new Vec3(target.x, gy, target.z);
        Vec3 f = flat(to.subtract(from)), r = new Vec3(-f.z, 0, f.x);
        double w = rad(LANE_WIDTH.get()) / 2.0;
        // only the stretch near the ground target matters: from 24 short of it to 8 past it
        Vec3 a0 = to.subtract(f.scale(24)), b0 = to.add(f.scale(8));
        for (int side = -1; side <= 1; side += 2)
            line(level, a0.add(r.scale(side * w)).add(0, 0.2, 0), b0.add(r.scale(side * w)).add(0, 0.2, 0), mark(CYAN, 1.2F), 1.5);
    }
}
