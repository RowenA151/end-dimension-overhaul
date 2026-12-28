package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.DragonCollisionConfig;
import static io.github.rowena151.endoverhaul.config.DragonAttackConfig.*;

import io.github.rowena151.endoverhaul.chain.ChainShot;
import io.github.rowena151.endoverhaul.chain.ChainWard;
import io.github.rowena151.endoverhaul.config.DragonAttackConfig;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Phase;
import io.github.rowena151.endoverhaul.fx.Stir;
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
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.ChargeSounds;
import io.github.rowena151.endoverhaul.sound.DragonVoice;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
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
 * struck. They come in strings that grow with the fight ({@code string*}): attacks that flow into each other
 * ({@link DragonFightPlan#follows}), then a rest ({@code breather*}) for the players. As a phase begins it stops to roar,
 * then opens with that phase's own attack. It flies into place before a telegraph begins. The director only starts an attack while the dragon is
 * awake, provoked and circling free (HOLDING_PATTERN), so its perch cycle carries on in every phase and it still lands
 * now and then. A scripted attack holds it in HOVERING and flies it itself ({@link #drive}); anything that knocks it out
 * of that (a stagger, an anchor's chain, the sitting-damage takeoff) ends the attack. Not saved: a reload starts clean.
 * Colours, one rule: cyan is breath or where a hit lands (step out of it), pale gold is only ever a chain, and pale marks
 * (its flares, a barrage's count, the safe circle) hurt no one; no fire.
 */
public final class DragonAttacks {
    public static final Vector3f CYAN = new Vector3f(0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F);
    public static final Vector3f PALE = new Vector3f(0xC8 / 255F, 0xFF / 255F, 0xF6 / 255F);
    public static final Vector3f NAVY = new Vector3f(0x0E / 255F, 0x2A / 255F, 0x3A / 255F);
    public static final Vector3f GOLD = ChainWard.GOLD;
    private static final ParticleOptions ABYSS = io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(),
            PUFF = io.github.rowena151.endoverhaul.registry.ModWeather.BILLOW.get(),
            SPARK = io.github.rowena151.endoverhaul.registry.ModWeather.STORM_SPARK.get();
    /** How far breath thrown at one block a tick gets before the air stops it (its drag is vanilla's). */
    private static final double BREATH_RUN = 22;
    /** Anchored, how far it has bunched up for its next thrash, 0 to 1. */
    private double flare;

    /** Poses the client plays during an attack (synced by the dragon): see ClusterDragon#stance. */
    public static final int POSE_NONE = 0, POSE_HOVER = 1, POSE_ROAR = 2, POSE_BREATH = 3, POSE_DIVE = 4;
    /** No attack: gliding down to its perch, still well over it (ClusterDragon.settle). */
    public static final int POSE_SETTLE = 5;
    /** Flying into place for an attack. */
    public static final int POSE_FLY = 6;
    /** Low over the ground, claws in it; and down on its mark, flat on its feet. */
    public static final int POSE_RAKE = 7, POSE_CRASH = 8;
    /** On open ground (DragonGround): its feet coming down, standing, springing up, and striking with its jaws, its tail, its wings. */
    public static final int POSE_LAND = 9, POSE_STAND = 10, POSE_LEAP = 11, POSE_MAUL = 12, POSE_SLAP = 13, POSE_BUFFET = 14;
    /** How high over the ground a dive leaves it, blocks: its body is drawn that much lower. */
    public static final double CRASH_HEIGHT = 1.5;
    /** Ticks into its clips (scripts/models/eyrie_sovereign_anims.py) that a blow lands: the tail comes across, the wings are down, it bursts out against its chain, its jaws let go. */
    private static final int SWIPE_LEAD = 18, BEAT_LEAD = 10, THRASH_LEAD = 10, SPIT_LEAD = 8, TALONS_LEAD = 26;
    /** Close enough to its place for a telegraph to begin. */
    private static final double IN_PLACE = 8.0;
    /** Degrees off its straight way a rake looks for open air at, the nearest first, and the steps of a pass it looks at. */
    private static final int[] RAKE_TURNS = {0, 30, -30, 60, -60, 90, -90, 120, -120, 150, -150, 180};
    private static final int RAKE_LOOKS = 6;
    /** The five notes that count to the Last Breath, each higher than the one before. */
    private static final float[] TOLL = {0.8F, 0.9F, 1.0F, 1.2F, 1.35F};

    private final ClusterDragon d;
    @Nullable private Attack current, last;
    private int t, tele, stage, stageT;
    /** Attacks begun in this string before the current one ends; ticks spent flying into place, and whether it is there. */
    private int step, approach;
    private boolean begun;
    /** The furthest {@link DragonFightPlan#rank} its fight has reached (-1: nobody to fight yet), and the attack its last roar promised. */
    private int rank = -1;
    @Nullable private Attack opener;
    /**
     * What it does of its own between two attacks, hurting nobody: roars as a new phase begins, sizes up whom it goes for
     * next, is knocked about by a heavy blow, roars over someone it killed. DOWN is a rest on open ground, where it strikes back.
     */
    public enum Beat {
        NONE, ROAR, SIZE_UP, RECOIL, GLOAT, DOWN
    }

    /** A kill this many ticks old it no longer roars over. */
    private static final int GLOAT_WITHIN = 200;
    private Beat beat = Beat.NONE;
    /** Whether it has already thought about sizing someone up before this string, and whom it settled on. */
    private boolean pondered;
    @Nullable private ServerPlayer chosen;
    /** Those it killed who still lie there; where the last one fell, until when it cares. */
    private final Set<UUID> slain = new HashSet<>();
    @Nullable private Vec3 fallen;
    private long fallenUntil;
    /** Blows taken lately: how much, since when; which way the last threw it; when another may throw it off its line. */
    private float battered;
    private long batteredAt, recoilAt;
    @Nullable private Vec3 thrown;
    /** A strafe or a charge under way, which vanilla's own phases fly. */
    @Nullable private Attack vanilla;
    private long vanillaAt;
    /** That strafe or charge was cut short (a tower dazed it, a chain caught it). */
    private boolean vanillaCut;
    /** Ticks left of its climb over what holds it ({@link #climbOver}). */
    private int climb;
    /** Ticks held before it climbs, how long, and how fast. */
    private static final int CLIMB_AFTER = 6, CLIMB_TICKS = 16;
    private static final double CLIMB_SPEED = 0.9;
    /** The Talon Rake's passes so far. */
    private int passes;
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
    /** Where each of a barrage's gobs left its mouth. */
    private final List<Vec3> spat = new ArrayList<>();
    private final List<Pool> pools = new ArrayList<>();
    /** Players any attack has struck since {@link #clearStruckForTests} (tests read it: a mock player may be immune). */
    private final Set<UUID> struck = new HashSet<>();

    private record Pool(Vec3 at, double r, long until, double dps) {}

    private final DragonGround ground;
    /** Whether it lands before its next string of attacks; when it may next do so while its towers stand (0: not yet set). */
    private boolean restDue;
    private long groundAt;
    /** Ticks it has waited on its perch for someone to come. */
    private int waited;

    DragonAttacks(ClusterDragon d) {
        this.d = d;
        ground = new DragonGround(d, this);
    }

    // ---- what the dragon asks ----

    @Nullable
    public Attack current() {
        return current;
    }

    /** The attack under way, those that vanilla's own phases fly (the strafe, the charge) too. */
    @Nullable
    public Attack playing() {
        return current != null ? current : vanilla;
    }

    /** Whom the attack under way is for, or null. */
    @Nullable
    ServerPlayer victim() {
        return busy() && victim != null ? victim : chosen;
    }

    /** Whether it is diving (a Starfall Dive): it rams, so a tower in the way staggers it. */
    public boolean diving() {
        return diving;
    }

    /** Server, from its move: the motion a scripted attack wants instead of vanilla's, or null to leave vanilla's. */
    @Nullable
    Vec3 drive() {
        if (!busy() || drive == null) return null;
        if (climb > 0) return new Vec3(0, CLIMB_SPEED, 0);
        Vec3 to = drive.subtract(d.position());
        double len = to.length();
        if (len < 0.05 || driveSpeed <= 0) return Vec3.ZERO;
        return to.scale(Math.min(len, driveSpeed) / len);
    }

    /** Ends the attack under way at once (a stagger, a chain, a test). Leaves its phase to whoever changed it. */
    public void abort() {
        if (!busy()) return;
        end(false);
    }

    /** It is shut in where its attack led it: it breaks that off (a phase's roar plays out). */
    void giveUp() {
        if (current != null) end(false);
        else if (vanillaFlying()) {
            if (vanilla != null) vanillaCut = true;
            d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        }
    }

    /** An attack of its own, or a phase's roar, under way: it flies itself. */
    private boolean busy() {
        return current != null || beat != Beat.NONE;
    }

    /** Whether it has stopped to roar at a new phase. */
    public boolean roaring() {
        return beat == Beat.ROAR;
    }

    /** What it does between two attacks now. */
    public Beat beat() {
        return beat;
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

    /** Tests: the motion its attack wants this tick. */
    @Nullable
    public Vec3 driveForTests() {
        return drive();
    }

    /** Tests: whether {@code attack} may be chosen with only {@code p} to fight. */
    public boolean suitsForTests(ServerLevel level, Attack attack, ServerPlayer p) {
        return suits(level, attack, List.of(p));
    }

    /** Tests: on a Talon Rake's pass now. */
    public boolean raking() {
        return current == Attack.TALON_RAKE && stage == 1;
    }

    /** Tests: its phase-3 landing is due now. */
    public void landDueForTests() {
        landAt = 1;
    }

    /** Tests: whether it stands on open ground now. */
    public boolean downForTests() {
        return ground.standing();
    }

    /** Tests: whether it is at a blow on its feet; and where it is coming down, or stands. */
    public boolean strikingForTests() {
        return ground.striking();
    }

    public Vec3 spotForTests() {
        return ground.spot();
    }

    /** Tests: its rest on open ground by {@code p} begins now; false if there is no place for one. */
    public boolean restForTests(ServerLevel level, ServerPlayer p) {
        if (busy()) end(false);
        return restBy(level, p);
    }

    /** Tests and films: it stands where it is, on its feet, {@code p} its foe. */
    public void standForTests(ServerPlayer p) {
        if (busy()) end(false);
        begin(Beat.DOWN, p.position());
        victim = p;
        ground.stand(d.position().subtract(0, CRASH_HEIGHT, 0), GROUND_STAY.i());
    }

    /** Whether its fight is past its towers: it comes within reach far more often then. */
    boolean towersDown() {
        return d.isWild() || Math.max(rank, d.fightPhase().ordinal()) > Phase.TOWER_WATCH.ordinal();
    }

    /** Tests: the next attack may start now, whatever is on cooldown. */
    public void readyNow() {
        nextAt = 0;
        readyAt.clear();
        vanilla = null;
    }

    /** Tests: does {@code b} now, minding {@code p}. */
    public void beatForTests(Beat b, ServerPlayer p) {
        if (b == Beat.DOWN) {
            restForTests(p.serverLevel(), p);
            return;
        }
        if (busy()) end(false);
        chosen = victim = p;
        if (b == Beat.RECOIL) thrown = new Vec3(1, 0, 0);
        if (b == Beat.SIZE_UP) nextAt = d.level().getGameTime() + SIZE_UP.i();
        begin(b, p.position());
    }

    /** Tests: whom its attack is for. */
    @Nullable
    public ServerPlayer victimForTests() {
        return victim;
    }

    /** Tests: whom it has settled on for its next attack. */
    @Nullable
    public ServerPlayer chosenForTests() {
        return chosen;
    }

    /** Tests: starts {@code attack} at once on {@code p} (it must be one the director runs); false if it cannot. */
    public boolean startForTests(ServerLevel level, Attack attack, ServerPlayer p) {
        if (busy()) end(false);
        return start(level, attack, p, List.of(p));
    }

    // ---- the director ----

    void tick(ServerLevel level) {
        poolsTick(level);
        long gameTime = level.getGameTime();
        var flying = d.getPhaseManager().getCurrentPhase();
        if (flying.isSitting() && flying.getPhase() != EnderDragonPhase.HOVERING) { // on its perch
            landAt = gameTime + P3_LAND.i(); // a ground window counts from its last
            chosen = null;
            pondered = false;
            restDue = false;
            groundAt = gameTime + GROUND_TOWERS.i();
            perched(level);
        } else {
            waited = 0;
            struckHere = false;
            if (!busy() && ground.striking()) { // it took off in the middle of a blow (vanilla's rule for a hurt one on its perch)
                ground.drop();
                pose(POSE_NONE);
            }
        }
        long now = gameTime;
        watchKills(level, now);
        // someone up its towers is no peace, however long they take to reach a crystal: it would calm down and rest under them
        if (now % 20 == 0 && !d.isWild() && !d.calm() && d.crystalsAlive() > 0
                && level.players().stream().anyMatch(p -> p.isAlive() && !p.isSpectator() && d.fighters().has(p.getUUID()) && tower(level, p) != null)) d.provoke();
        if (busy()) {
            // on its feet or hanging low in an attack it goes by its own rule (ground.leaveHurtShare): vanilla's cut a dive's rest short
            ((io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor) d).endoverhaul$setSittingDamage(0);
            if (!stillOn()) end(false);
            else if (beat != Beat.NONE) beat(level);
            else run(level);
            return;
        }
        if (d.calm() || d.fighters().isEmpty() && targets(level).isEmpty()) forget();
        if (vanilla == null && directs() && vanillaFlying()) { // one vanilla began of itself (off its perch) counts as its own
            vanilla = flying.getPhase() == EnderDragonPhase.STRAFE_PLAYER ? Attack.BREATH_STRAFE : Attack.LANE_CHARGE;
            vanillaAt = now;
        }
        if (fallen == null && climberUp(level, now)) { // up a tower only for a moment: it breaks off its strafe, or its rest, to sweep them off
            if (vanilla == Attack.BREATH_STRAFE && vanillaFlying()) {
                d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
                vanilla = null;
                vanillaCut = false;
            }
            if (vanilla == null && canStart()) {
                List<ServerPlayer> up = targets(level);
                ServerPlayer p = aim(level, Attack.TOWER_SWEEP, up);
                if (p != null && start(level, Attack.TOWER_SWEEP, p, up)) return;
            }
        }
        if (vanilla != null) {
            if (d.isWindingUp()) vanillaAt = now; // its time in the air counts from the wind-up's end
            else if (vanillaFlying() && (now - vanillaAt > FLIGHT.i() || pastItsMark())) d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            if (d.isStaggered() || d.isBound()) vanillaCut = true;
            else if (now > vanillaAt && !d.isWindingUp() && !vanillaFlying()) { // over: the rest counts from here, not from where the charge began
                rest(vanilla, !vanillaCut);
                vanilla = null;
                vanillaCut = false;
            }
        }
        if (!canStart()) return;
        if (fallen != null) {
            Vec3 at = fallen;
            fallen = null;
            begin(Beat.GLOAT, at);
            return;
        }
        if (thrown != null) {
            begin(Beat.RECOIL, d.position().add(thrown.scale(-20)));
            return;
        }
        if (step == 0 && opener == null && rank >= 0 && landsBy(level, now)) return;
        if (rank >= 0 && SIZE_UP.i() > 0 && step == 0 && opener == null && !pondered && nextAt - now <= SIZE_UP.i()
                && nextAt - now >= Math.max(1, SIZE_UP.i() / 2) && !landsNext()) {
            pondered = true;
            ServerPlayer p = d.getRandom().nextDouble() < SIZE_UP_CHANCE.get() ? aim(level, null, targets(level)) : null;
            if (p != null && !flier(level, p)) {
                chosen = victim = p;
                begin(Beat.SIZE_UP, p.position());
                return;
            }
        }
        if (rank >= 0 && now < nextAt && now % 5 != 0) return;
        List<ServerPlayer> targets = targets(level);
        if (targets.isEmpty()) return;
        double share = d.getHealth() / Math.max(1.0F, d.getMaxHealth());
        boolean wild = d.isWild(), cornered = wild && share <= WILD_CORNER.get();
        Phase phase = d.fightPhase();
        int reached = DragonFightPlan.rank(phase, wild, cornered);
        if (reached > rank) {
            boolean first = rank < 0;
            rank = reached;
            if (!first && TURN.i() > 0) {
                startRoar(level, targets);
                return;
            }
        }
        if (now < nextAt) return;
        // Phase 3 still lands now and then (Rowen, Dec 21): short ground windows between its airborne attacks, at least
        // every phase3LandEveryTicks whatever its perch cycle says (that cycle is minutes long, longer than phase 3 lasts).
        if (!wild && step == 0 && opener == null && P3_LAND.i() > 0 && phase == Phase.UNBOUND && !d.isPatrolling()) {
            if (landAt == 0) landAt = now + P3_LAND.i();
            else if (now >= landAt) {
                landAt = now + P3_LAND.i();
                d.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
                nextAt = now + BREATHER[rank].i();
                return;
            }
        }
        List<Attack> pool = DragonFightPlan.pool(phase, wild, cornered);
        Attack pick = null;
        if (opener != null && pool.contains(opener) && suits(level, opener, targets)) pick = opener;
        opener = null;
        if (pick == null && pool.contains(Attack.LAST_BREATH) && ready(Attack.LAST_BREATH, now) && suits(level, Attack.LAST_BREATH, targets)) pick = Attack.LAST_BREATH;
        if (pick == null) pick = DragonFightPlan.compose(pool, x -> ready(x, now) && suits(level, x, targets), last, step, STRING[rank].i(), d.getRandom().nextDouble());
        if (pick == null) {
            nextAt = now + (step > 0 ? BREATHER[rank].i() : 20); // nothing to go on with: the string ends here
            step = 0;
            return;
        }
        ServerPlayer p = aim(level, pick, targets);
        if (p == null || !start(level, pick, p, targets)) nextAt = now + 20;
    }

    /** Between two strings: whether it goes down for a rest near someone (once its towers are down after every string, before that now and then), on its perch if there is no other place. */
    private boolean landsBy(ServerLevel level, long now) {
        if (GROUND_STAY.i() <= 0 || d.isPatrolling()) return false;
        if (!towersDown()) {
            if (GROUND_TOWERS.i() <= 0) return false;
            if (groundAt == 0) groundAt = now + GROUND_TOWERS.i();
            if (now < groundAt || now % 10 != 0) return false;
        } else if (!restDue) return false;
        List<ServerPlayer> foes = targets(level);
        foes.removeIf(p -> flier(level, p) || tower(level, p) != null);
        if (foes.isEmpty()) return false; // nobody on the ground: it looks again soon
        restDue = false;
        foes.sort(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(d)));
        groundAt = now + GROUND_TOWERS.i();
        for (ServerPlayer p : foes) if (restBy(level, p)) return true;
        if (d.isWild() || now - d.satUntil() < GROUND_PERCH.i()) return false;
        d.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
        return true;
    }

    private boolean restBy(ServerLevel level, ServerPlayer p) {
        Vec3 at = ground.place(level, p);
        if (at == null) return false;
        begin(Beat.DOWN, at);
        victim = p;
        ground.fly(at, GROUND_STAY.i());
        return true;
    }

    /** On its perch in a fight: it strikes at whoever is in reach before it breathes, and waits a while for someone to come before it leaves. */
    private void perched(ServerLevel level) {
        if (!(d.getPhaseManager().getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan) || d.calm() || d.isResting() || !directs()) {
            if (ground.striking()) {
                ground.drop();
                pose(POSE_NONE);
            }
            if (d.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.SITTING_SCANNING) struckHere = false;
            return;
        }
        List<ServerPlayer> foes = targets(level);
        boolean was = ground.striking();
        if (!struckHere) ground.blows(level, foes, d.getY(), POSE_NONE);
        if (was && !ground.striking()) struckHere = true; // one blow, then its breath
        if (ground.striking()) scan.endoverhaul$setScanningTime(0);
        else if (foes.stream().noneMatch(p -> p.distanceToSqr(d) < 400 && Math.abs(p.getY() - d.getY()) <= 10) && ++waited < PERCH_WAIT.i()) scan.endoverhaul$setScanningTime(1);
        else if (waited >= PERCH_WAIT.i()) scan.endoverhaul$setScanningTime(100);
    }

    /** It has struck at someone from its perch since it last breathed. */
    private boolean struckHere;

    /** Notices whom it has killed. With none of its fighters left it goes home, once it has roared over them. */
    private void watchKills(ServerLevel level, long now) {
        for (ServerPlayer p : level.players()) {
            if (!p.isDeadOrDying()) slain.remove(p.getUUID());
            else if (p.getKillCredit() == d && slain.add(p.getUUID())) {
                fallen = p.position();
                fallenUntil = now + (GLOAT.i() > 0 ? GLOAT_WITHIN : 0);
            }
        }
        if (fallen != null && now >= fallenUntil) { // too late to roar about it
            fallen = null;
            goHomeIfDone(level);
        }
    }

    private void goHomeIfDone(ServerLevel level) {
        double r = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonBarRange();
        for (ServerPlayer p : level.players())
            if (d.fighters().has(p.getUUID()) && p.isAlive() && !p.isSpectator() && p.distanceToSqr(d) <= r * r) return;
        d.standDown();
    }

    /** Whether, its rest over, it lands rather than attacks. */
    private boolean landsNext() {
        return !d.isWild() && P3_LAND.i() > 0 && rank == Phase.UNBOUND.ordinal() && landAt != 0 && nextAt >= landAt && !d.isPatrolling();
    }

    /** The phase {@code now} is, or the one its fight has reached: healed, or with a crystal left far off, a fight never goes back a phase. */
    Phase reached(Phase now) {
        return !d.isWild() && now.ordinal() < rank ? Phase.values()[rank] : now;
    }

    int rank() {
        return rank;
    }

    void loadRank(int saved) {
        rank = Math.min(saved, Phase.values().length - 1);
    }

    /** The fight is over: the next one begins from its first phase again. */
    private void forget() {
        rank = -1;
        step = 0;
        opener = null;
        landAt = groundAt = 0;
        restDue = false;
        pondered = false;
        chosen = null;
        thrown = null;
        battered = 0;
    }

    /** Whether its attacks are chosen here now, not by vanilla's own rolls (nor by a hunt). */
    public boolean directs() {
        return DragonAttackConfig.enabled() && (!d.isWild() || wildAttacks()) && d.huntTarget() == null;
    }

    private boolean canStart() {
        if (!directs()) return false;
        if (!d.isAlive() || d.isDeadOrDying() || d.calm() || d.isResting()) return false;
        if (d.isWindingUp() || d.isStaggered() || d.isBound()) return false;
        return d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOLDING_PATTERN;
    }

    /** Still lining up a strafe or a charge of its own (vanilla's have no end if it never does); a hunt's are the hunt's. */
    private boolean vanillaFlying() {
        var phase = d.getPhaseManager().getCurrentPhase().getPhase();
        return d.huntTarget() == null && !d.isWindingUp() && (phase == EnderDragonPhase.STRAFE_PLAYER || phase == EnderDragonPhase.CHARGING_PLAYER);
    }

    /** Charging, it has flown by the spot it charged at (vanilla would turn and circle it until it came close enough). */
    private boolean pastItsMark() {
        var phase = d.getPhaseManager().getCurrentPhase();
        Vec3 to = phase.getFlyTargetLocation(), v = d.getDeltaMovement();
        if (phase.getPhase() != EnderDragonPhase.CHARGING_PLAYER || to == null || v.horizontalDistance() < 0.2) return false;
        return (to.x - d.getX()) * v.x + (to.z - d.getZ()) * v.z < 0;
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

    /** Whether its victim can still be attacked. */
    private boolean stillThere(ServerLevel level) {
        return victim != null && victim.isAlive() && victim.level() == level && !victim.isSpectator() && !victim.getAbilities().instabuild
                && victim.distanceTo(d) <= RANGE.get();
    }

    /** Whether someone it could sweep off a tower is up one, in the phase that has the sweep (looked at every few ticks). */
    private boolean climberUp(ServerLevel level, long now) {
        return now % 5 == 0 && rank == Phase.TOWER_WATCH.ordinal() && !d.isWild() && directs() && !d.calm() && d.fightPhase() == Phase.TOWER_WATCH
                && ready(Attack.TOWER_SWEEP, now) && targets(level).stream().anyMatch(p -> sweepable(level, p));
    }

    /** Whether {@code p} is up a tower it can be at by the time its tail comes round. */
    private boolean sweepable(ServerLevel level, ServerPlayer p) {
        EndCrystal c = tower(level, p);
        return c != null && flatDist(d.position(), c.position()) <= SWEEP_T_STANDOFF.get() + APPROACH_SPEED.get() * telegraph(SWEEP_T_TELE.i());
    }

    private boolean suits(ServerLevel level, Attack x, List<ServerPlayer> targets) {
        return switch (x) {
            case GROUNDING_CHAIN -> targets.stream().anyMatch(p -> chainable(level, p));
            case TOWER_SWEEP -> targets.stream().anyMatch(p -> sweepable(level, p));
            case LAST_BREATH -> d.getHealth() / Math.max(1.0F, d.getMaxHealth()) <= LB_FIRST.get();
            default -> !DragonFightPlan.grounded(x) || targets.stream().anyMatch(p -> !flier(level, p));
        };
    }

    @Nullable
    private ServerPlayer aim(ServerLevel level, @Nullable Attack x, List<ServerPlayer> targets) {
        List<ServerPlayer> c = new ArrayList<>();
        for (ServerPlayer p : targets) {
            if (x == Attack.GROUNDING_CHAIN && !chainable(level, p) || x != null && DragonFightPlan.grounded(x) && flier(level, p)) continue;
            if (x == Attack.TOWER_SWEEP && !sweepable(level, p)) continue;
            c.add(p);
        }
        if (chosen != null && c.contains(chosen)) return chosen;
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

    /** {@code done} is over (cut short, if not {@code whole}): on to the string's next attack, or a rest once the string is done. */
    private void rest(Attack done, boolean whole) {
        int r = Math.max(0, rank);
        boolean over = !whole || DragonFightPlan.stringOver(done, step, STRING[r].i());
        step = over ? 0 : step + 1;
        // a dive and a rake end on the ground already, a downdraft low over it
        if (over && whole && towersDown() && done != Attack.STARFALL_DIVE && done != Attack.DOWNDRAFT && !(done == Attack.TALON_RAKE && RAKE_DOWN.i() > 0)) restDue = true;
        nextAt = d.level().getGameTime() + (over ? BREATHER[r].i() : LINK.i());
    }

    private int telegraph(int base) {
        return DragonFightPlan.telegraph(base, d.ageParams().speed(), telegraphAgeScale(), MIN_TELEGRAPH.i());
    }

    private double rad(double r) {
        return r * (d.isWild() ? WILD_RADIUS.get() : 1.0);
    }

    float dmg(double v) {
        return DragonFightPlan.scaled(v, d.isWild() ? WILD_DAMAGE.get() : 1.0);
    }

    private boolean start(ServerLevel level, Attack x, ServerPlayer p, List<ServerPlayer> targets) {
        long now = level.getGameTime();
        var phases = d.getPhaseManager();
        last = x;
        lastTarget = p.getUUID();
        chosen = null;
        pondered = false;
        thrown = null; // a blow from before does not throw it later
        readyAt.put(x, now + cooldown(x));
        if (x == Attack.BREATH_STRAFE) {
            d.strafeAt(p);
            vanilla = x;
            vanillaAt = now;
            return true;
        }
        if (x == Attack.LANE_CHARGE) {
            // Vanilla's charge: the dragon's wind-up holds it (dragon.chargeWindup) and draws the lane (laneTicks).
            phases.setPhase(EnderDragonPhase.CHARGING_PLAYER);
            phases.getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(p.position());
            vanilla = x;
            vanillaAt = now;
            return true;
        }
        if (!x.picked() || x.run != DragonFightPlan.Run.SCRIPTED) return false;
        current = x;
        victim = p;
        t = stage = stageT = approach = passes = climb = 0;
        seenAt = null;
        flew = 0;
        chain = null;
        begun = false;
        hit.clear();
        lastHit.clear();
        orbs.clear();
        spat.clear();
        diving = false;
        phases.setPhase(EnderDragonPhase.HOVERING);
        hold(d.position(), 0.0);
        turn = d.getRandom().nextBoolean() ? 1.0 : -1.0;
        return place(level, targets) || cancel();
    }

    /**
     * Lays out the attack under way on where its target is now: its marks, and where it flies to begin (again and again
     * while it flies there, so what it marks is where they are once its telegraph begins). False if it no longer can.
     */
    private boolean place(ServerLevel level, List<ServerPlayer> targets) {
        ServerPlayer p = victim;
        if (current == null || p == null) return false;
        orbs.clear();
        look = p.position();
        groundY = ground(level, p.position());
        switch (current) {
            case STORM_CALL -> {
                tele = telegraph(STORM_TELE.i());
                hold(d.position().add(0, 10, 0), 0.5);
                int n = DragonFightPlan.count(STORM_RINGS.i(), STORM_PER.i(), targets.size());
                scatter(level, targets, n, STORM_SPREAD.get());
                drawn(level);
            }
            case TOWER_SWEEP -> {
                EndCrystal c = tower(level, p);
                if (c == null) return false;
                tele = telegraph(SWEEP_T_TELE.i());
                spot = new Vec3(c.getX(), p.getY() + 1.0, c.getZ()); // the band's centre, on the tower's axis
                sweepLow = spot.y;
                sweepTop = Math.max(spot.y, c.getY() + 1.0);
                climberY = p.getY();
                climbing = 0;
                Vec3 out = flat(d.position().subtract(spot));
                hold(spot.add(out.scale(SWEEP_T_STANDOFF.get())), APPROACH_SPEED.get());
                look = spot;
            }
            case BREATH_SWEEP -> {
                tele = telegraph(BS_TELE.i());
                spot = new Vec3(p.getX(), groundY, p.getZ());
                Vec3 out = flat(d.position().subtract(spot));
                Vec3 hang = spot.add(out.scale(8.0));
                hold(new Vec3(hang.x, groundY + BS_HEIGHT.get(), hang.z), APPROACH_SPEED.get());
                angle0 = DragonFightPlan.yaw(hang.x, hang.z, spot.x, spot.z) - turn * BS_ARC.get() / 2.0; // from either side
                look = spot;
            }
            case TALON_RAKE -> {
                tele = telegraph(RAKE_TELE.i());
                Vec3 way = rakeWay(p, flat(p.position().subtract(d.position())));
                if (way == null) return false; // rock wherever it could begin
                rakeAt(p, way);
            }
            case DOWNDRAFT -> {
                tele = telegraph(DD_TELE.i());
                spot = new Vec3(p.getX(), groundY, p.getZ());
                hold(spot.add(0, DD_HEIGHT.get(), 0), APPROACH_SPEED.get());
            }
            case GROUNDING_CHAIN -> tele = telegraph(GC_TELE.i());
            case STARFALL_DIVE -> {
                tele = telegraph(DIVE_TELE.i());
                aimDive(p);
            }
            case ABYSS_BARRAGE -> {
                tele = telegraph(BAR_WARN.i());
                double cx = 0, cz = 0;
                for (ServerPlayer q : targets) {
                    cx += q.getX() / targets.size();
                    cz += q.getZ() / targets.size();
                }
                spot = new Vec3(cx, groundY, cz);
                scatter(level, targets, DragonFightPlan.count(BAR_ORBS.i(), BAR_PER.i(), targets.size()), rad(BAR_SPREAD.get()));
                hold(spot.add(12, BAR_HEIGHT.get(), 0), APPROACH_SPEED.get()); // where its circle begins
            }
            case SPIRAL_BREATH -> {
                tele = telegraph(SP_TELE.i());
                BlockPos o = d.getFightOrigin();
                groundY = ground(level, Vec3.atBottomCenterOf(o).add(0, 8, 0));
                spot = new Vec3(o.getX() + 0.5, groundY, o.getZ() + 0.5);
                hold(spot.add(0, SP_HEIGHT.get(), 0), APPROACH_SPEED.get());
                angle0 = d.getRandom().nextDouble() * 360.0;
            }
            case LAST_BREATH -> {
                tele = telegraph(LB_CHARGE.i());
                BlockPos o = d.getFightOrigin();
                spot = new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
                hold(spot.add(0, LB_HEIGHT.get(), 0), 1.5);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Strike spots on the ground near {@code targets}, one on each of them first. */
    private void scatter(ServerLevel level, List<ServerPlayer> targets, int n, double spread) {
        List<double[]> xz = new ArrayList<>();
        for (ServerPlayer q : targets) xz.add(new double[] {q.getX(), q.getZ()});
        for (double[] s : DragonFightPlan.barrage(xz, n, spread, d.getRandom().nextLong()))
            orbs.add(new Vec3(s[0], ground(level, new Vec3(s[0], victim.getY(), s[1])), s[1]));
    }

    /** A Storm Shardmole near a spot draws its bolt to itself, one each. */
    private void drawn(ServerLevel level) {
        List<StormShardmole> by = new ArrayList<>();
        for (int i = 0; i < orbs.size(); i++) {
            StormShardmole m = StormShardmole.draws(level, orbs.get(i), by);
            if (m == null) continue;
            by.add(m);
            orbs.set(i, m.position());
        }
    }

    /**
     * The way for a rake over {@code p}: its start in open air for the whole body, or it would hang over the rock and never
     * begin, and the least rock along the pass (it lifts over what there is); of those the nearest to {@code want}. Null if
     * rock is at every start.
     */
    @Nullable
    private Vec3 rakeWay(ServerPlayer p, Vec3 want) {
        if (d.isNoAi() || !DragonCollisionConfig.enabled()) return want; // nothing stops it
        double half = RAKE_LENGTH.get() / 2.0;
        Vec3 over = new Vec3(p.getX(), groundY + RAKE_HEIGHT.get() * d.renderScale(), p.getZ()), best = null;
        int least = Integer.MAX_VALUE;
        for (int turned : RAKE_TURNS) {
            Vec3 dir = want.yRot((float) Math.toRadians(turned));
            float yaw = ClusterDragon.headingTo(dir.x, dir.z);
            if (DragonCollision.embeddedAt(d, over.subtract(dir.scale(half)), yaw)) continue;
            int rock = 0;
            for (int i = 1; i <= RAKE_LOOKS && rock < least; i++)
                if (DragonCollision.embeddedAt(d, over.add(dir.scale(half * (2.0 * i / RAKE_LOOKS - 1))), yaw)) rock++;
            if (rock >= least) continue;
            least = rock;
            best = dir;
            if (rock == 0) break;
        }
        return best;
    }

    /** Lays a rake's pass over {@code p} along {@code dir}. */
    private void rakeAt(ServerPlayer p, Vec3 dir) {
        double half = RAKE_LENGTH.get() / 2.0, y = groundY + RAKE_HEIGHT.get() * d.renderScale(); // its legs are as long as it is big
        a = new Vec3(p.getX() - dir.x * half, y, p.getZ() - dir.z * half);
        b = new Vec3(p.getX() + dir.x * half, y, p.getZ() + dir.z * half);
        hold(a, APPROACH_SPEED.get());
        look = b;
    }

    /** Puts a dive's mark on {@code p} and itself over it. */
    private void aimDive(ServerPlayer p) {
        spot = new Vec3(p.getX(), groundY, p.getZ());
        hold(spot.add(0, DIVE_CLIMB.get(), 0), APPROACH_SPEED.get());
        look = spot;
    }

    /** Whether the attack under way waits for it to be in its place (the rest begin from wherever it is). */
    private boolean needsPlace() {
        return switch (current) {
            case TOWER_SWEEP, BREATH_SWEEP, TALON_RAKE, DOWNDRAFT, ABYSS_BARRAGE, SPIRAL_BREATH -> true;
            default -> false;
        };
    }

    /** Its telegraph begins: the pose and the cry that go with it. */
    private void begin(ServerLevel level) {
        // each has a call of its own, fullest as the attack goes off (sound/ChargeSounds); a wild dragon's are its own again
        switch (current) {
            case STORM_CALL -> call(level, POSE_ROAR, ModSounds.CLUSTER_DRAGON_STORM.get(), 8.0F);
            case TOWER_SWEEP -> call(level, POSE_HOVER, ModSounds.CLUSTER_DRAGON_TOWER_SWEEP.get(), 8.0F);
            case BREATH_SWEEP -> call(level, POSE_BREATH, ModSounds.CLUSTER_DRAGON_SWEEP.get(), 6.0F);
            case DOWNDRAFT -> call(level, POSE_ROAR, ModSounds.CLUSTER_DRAGON_DOWNDRAFT.get(), 6.0F);
            case STARFALL_DIVE -> call(level, POSE_HOVER, ModSounds.CLUSTER_DRAGON_DIVE.get(), 8.0F);
            case ABYSS_BARRAGE -> call(level, POSE_HOVER, ModSounds.CLUSTER_DRAGON_BARRAGE.get(), 8.0F);
            case SPIRAL_BREATH -> call(level, POSE_HOVER, ModSounds.CLUSTER_DRAGON_SPIRAL.get(), 8.0F);
            case LAST_BREATH -> cry(level, POSE_ROAR, ModSounds.CLUSTER_DRAGON_ROAR.get(), 10.0F, 0.8F); // up it goes; its breath in comes once it hangs there
            default -> pose(POSE_HOVER);
        }
    }

    private void call(ServerLevel level, int pose, SoundEvent s, float volume) {
        cry(level, pose, s, volume, ChargeSounds.pitch(s, tele));
    }

    private void cry(ServerLevel level, int pose, SoundEvent s, float volume, float pitch) {
        pose(pose);
        sound(level, s, volume, pitch);
    }

    // ---- a new phase ----

    /** Its fight enters a new phase: it stops where it is and roars, and its next attack is that phase's own. */
    private void startRoar(ServerLevel level, List<ServerPlayer> targets) {
        beat = Beat.ROAR;
        t = stage = stageT = step = climb = 0;
        opener = DragonFightPlan.opener(rank, d.isWild());
        look = targets.get(0).position();
        d.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        hold(d.position().add(0, 4, 0), 0.3);
        cry(level, POSE_ROAR, ModSounds.CLUSTER_DRAGON_PHASE.get(), 12.0F, 1.0F);
    }

    // ---- between its attacks ----

    private void begin(Beat b, Vec3 at) {
        beat = b;
        t = stage = stageT = climb = 0;
        look = at;
        d.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        hold(d.position(), 0);
        pose(POSE_HOVER);
        if (b == Beat.GLOAT) {
            pose(POSE_FLY);
            boolean far = at.distanceTo(d.position()) > GLOAT_REACH.get();
            hold(far ? d.position() : at.add(0, GLOAT_HEIGHT.get(), 0), APPROACH_SPEED.get());
        }
    }

    /**
     * It took {@code amount} from {@code from}. Heavy blows between two attacks, or as it sizes someone up, throw it off its line.
     */
    void battered(float amount, @Nullable Vec3 from) {
        long now = d.level().getGameTime();
        if (now - batteredAt > 40) {
            battered = 0;
            batteredAt = now;
        }
        battered += amount;
        if (RECOIL.get() <= 0 || battered < RECOIL.get() * d.getMaxHealth() || now < recoilAt || current != null || vanilla != null
                || beat != Beat.NONE && beat != Beat.SIZE_UP || !(canStart() || beat == Beat.SIZE_UP)) return;
        if (beat != Beat.NONE) end(false);
        battered = 0;
        recoilAt = now + RECOIL_EVERY.i();
        Vec3 way = from == null ? dir(d.getYRot()) : d.position().subtract(from);
        thrown = flat(way);
    }

    /** Whom it strikes at on its feet: everyone it fights, and a film's stand-in. */
    private List<ServerPlayer> foes(ServerLevel level) {
        List<ServerPlayer> all = targets(level);
        if (victim instanceof net.neoforged.neoforge.common.util.FakePlayer f && f.isAlive()) all.add(f);
        return all;
    }

    /** What it turns to look at from here on, or null to keep its heading. */
    void look(@Nullable Vec3 at) {
        look = at;
    }

    private void beat(ServerLevel level) {
        if (beat == Beat.DOWN) {
            if (ground.flying()) climbOver();
            else climb = 0;
            steer();
            if (!ground.tick(level, foes(level))) {
                boolean missed = ground.flying(); // something was in its way: it tries again after its next attacks
                end(true);
                if (missed) restDue = true;
            }
            return;
        }
        steer();
        if (strikesTower()) climb = 0; // it is meant to be that near, and must not rise off the climber it strikes at
        else climbOver();
        t++;
        switch (beat) {
            case ROAR -> roar(level);
            case SIZE_UP -> {
                if (!stillThere(level)) {
                    end(false);
                    return;
                }
                look = victim.position();
                // sidles round them, no nearer
                Vec3 out = flat(d.position().subtract(look));
                hold(d.position().add(new Vec3(-out.z, 0, out.x).scale(4)), 0.12);
                if (t == 4) sound(level, ModSounds.CLUSTER_DRAGON_GROWL.get(), 6.0F, 0.8F);
                if (t % 6 == 0) puff(level, mouth(), new Vec3(0, -0.4, 0), 2, 0.1); // breathes out through its teeth
                if (level.getGameTime() < nextAt) return; // it adds nothing to the rest
                if (d.getRandom().nextDouble() < DOUBT.get()) {
                    chosen = null;
                    pondered = false;
                    nextAt = level.getGameTime() + BREATHER[Math.max(0, rank)].i();
                }
                end(true);
            }
            case RECOIL -> {
                if (t == 1) {
                    hold(d.position().add(thrown.scale(RECOIL_THROW.get())).add(0, -4, 0), 0.9);
                    sound(level, ModSounds.CLUSTER_DRAGON_GROWL.get(), 8.0F, 1.25F);
                    Vec3 hurtAt = d.position().add(0, d.getBbHeight() * 0.5, 0);
                    puff(level, hurtAt, thrown.scale(-1), 10, 0.4);
                    thrown = null;
                } else if (t == 10) {
                    // catches itself on its wings
                    hold(d.position().add(0, 3, 0), 0.3);
                    sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 8.0F, 0.7F);
                    Stir.blow(level, new Vec3(d.getX(), ground(level, d.position()), d.getZ()), 10, 0.6);
                }
                if (t >= RECOIL_TICKS.i()) end(true);
            }
            case GLOAT -> {
                if (stage == 0 && (d.position().distanceTo(drive) < 4 || t > APPROACH.i())) {
                    stage = 1;
                    t = 0;
                    hold(d.position(), 0);
                    cry(level, POSE_ROAR, ModSounds.CLUSTER_DRAGON_ROAR.get(), 10.0F, 0.9F);
                } else if (stage == 1) {
                    if (t % 4 == 0) Stir.shake(level, new Vec3(d.getX(), ground(level, d.position()), d.getZ()), 12, 0.5);
                    if (t >= GLOAT.i()) {
                        end(true);
                        goHomeIfDone(level);
                    }
                }
            }
            default -> end(false);
        }
    }

    private void roar(ServerLevel level) {
        // breath bursts from its throat and the ground under it shivers with the noise
        if (t % 3 == 0) puff(level, mouth(), dir(180.0F + d.getYRot()), 6, 0.5);
        if (t % 4 == 0) Stir.shake(level, new Vec3(d.getX(), ground(level, d.position()), d.getZ()), 12, 0.5);
        if (t >= TURN.i()) end(true);
    }

    private boolean cancel() {
        current = null;
        pose(POSE_NONE);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        return false;
    }

    /** Over: played out ({@code whole}), or cut short by a stagger or a chain. */
    private void end(boolean whole) {
        Attack done = current;
        boolean roared = beat == Beat.ROAR;
        current = null;
        boolean rested = beat == Beat.DOWN;
        beat = Beat.NONE;
        ground.drop();
        diving = false;
        drive = null;
        victim = null;
        orbs.clear();
        pose(POSE_NONE);
        if (!d.isStaggered() && !d.isBound() && d.isAlive() && !d.isDeadOrDying()
                && d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOVERING)
            d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        if (done != null) rest(done, whole);
        else if (roared || rested) nextAt = d.level().getGameTime() + LINK.i();
    }

    // ---- each attack's ticks ----

    /** Held against a wall or a tower on its way, it goes up over it, rather than pushing at it until it slips through; not where there is a roof over it. */
    private void climbOver() {
        if (climb > 0) climb--;
        else if (!diving && d.stuckTicks() >= CLIMB_AFTER && !roofed()) climb = CLIMB_TICKS;
    }

    /** Whether it hangs before a tower to sweep it, rushes at it, or has just struck it. */
    boolean strikesTower() {
        return current == Attack.TOWER_SWEEP && begun && t < tele + 6;
    }

    /** Whether rock stops it going up; inside blocks nothing does. */
    private boolean roofed() {
        return DragonCollision.embeddedAfter(d, new Vec3(0, 1, 0)) && !DragonCollision.embeddedAfter(d, Vec3.ZERO);
    }

    /** Turns it to what it looks at and holds vanilla's hover to its own height. */
    private void steer() {
        if (look != null) d.face(look);
        if (d.getPhaseManager().getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.DragonHoverAccessor hover)
            hover.endoverhaul$setTargetLocation(look != null ? new Vec3(look.x, d.getY(), look.z) : d.position());
    }

    private void run(ServerLevel level) {
        steer();
        climbOver();
        if (!begun) {
            if (needsPlace() && d.position().distanceTo(drive) > IN_PLACE && approach < APPROACH.i()) {
                pose(POSE_FLY);
                if (++approach % 5 != 0) return;
                List<ServerPlayer> targets = targets(level);
                if (!stillThere(level) || !place(level, targets)) end(false); // they left, or died
                return;
            }
            begun = true;
            begin(level);
        }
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
        stageT = -1; // counted on at this tick's end: the stage's first tick is 0
    }

    private void stormCall(ServerLevel level) {
        double r = rad(STORM_RADIUS.get());
        int spacing = STORM_SPACING.i();
        for (int i = 0; i < orbs.size(); i++) {
            Vec3 s = orbs.get(i);
            int land = tele + i * spacing; // one after another, the first on its target
            if (t < land) {
                // static gathers where the bolt will come down: the ground there creeps upward and spits sparks, faster and faster
                double near = 1.0 - (land - t) / (double) Math.max(1, land);
                if (t % 2 == 0) Stir.shake(level, s, r, 0.5 + near);
                int sparks = 1 + (int) (near * 4);
                for (int k = 0; k < sparks; k++) {
                    double ang = d.getRandom().nextDouble() * Math.PI * 2, far = Math.sqrt(d.getRandom().nextDouble()) * r;
                    send(level, SPARK, s.x + Math.cos(ang) * far, s.y + 0.1, s.z + Math.sin(ang) * far, 0,
                            d.getRandom().nextGaussian() * 0.08, 0.25 + 0.25 * near, d.getRandom().nextGaussian() * 0.08, 1.0);
                }
            } else if (t == land) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(s.x, s.y, s.z);
                    bolt.setVisualOnly(true); // a cyan-white flash that never sets fire
                    level.addFreshEntity(bolt);
                }
                for (StormShardmole m : level.getEntitiesOfClass(StormShardmole.class, net.minecraft.world.phys.AABB.ofSize(s, 3, 6, 3), StormShardmole::isAlive)) m.struck(level);
                Stir.burst(level, s, 0, r, 1.5);
                send(level, SPARK, s.x, s.y + 0.5, s.z, 30, 0.3, 0.3, 0.3, 0.5);
                for (ServerPlayer p : near(level, s, r + 1))
                    if (flatDist(p.position(), s) <= r && Math.abs(p.getY() - s.y) <= 3) strike(p, dmg(STORM_BOLT.get()), physical());
            }
        }
        if (t >= tele + (orbs.size() - 1) * spacing + 10) end(true);
    }

    /** The lowest and highest the Tower Sweep may aim; where its climber was last tick and how fast they rise, eased. */
    private double sweepLow, sweepTop, climberY, climbing;

    /** Someone on their way up is followed until the wind-up's last ticks: one a lift carries is led, one who climbs or stands is not. */
    private void followClimber() {
        ServerPlayer p = victim;
        if (p == null || !p.isAlive() || p.level() != d.level()) return;
        if (t <= 1) climberY = p.getY(); // the wind-up begins once it hangs in place, a while after it set out
        climbing += (p.getY() - climberY - climbing) * 0.2;
        climberY = p.getY();
        double lead = climbing > 0.1 && io.github.rowena151.endoverhaul.gravity.Upfall.carried(p) ? climbing * (tele - t) : 0;
        spot = new Vec3(spot.x, Math.max(sweepLow, Math.min(p.getY() + 1.0 + lead, sweepTop)), spot.z);
        look = spot;
        if (drive != null) drive = new Vec3(drive.x, spot.y, drive.z);
    }

    private void towerSweep(ServerLevel level) {
        double band = SWEEP_T_BAND.get(), reach = SWEEP_T_REACH.get();
        if (t < tele) {
            if (tele - t > SWEEP_T_LOCK.i()) followClimber();
            if (t == Math.max(0, tele - SWIPE_LEAD)) { // in it comes, spinning, its tail round first
                d.playAction("tail_swipe");
                Vec3 in = flat(spot.subtract(d.position()));
                double far = flatDist(d.position(), spot) - SWEEP_T_CLOSE.get(), go = 0;
                while (go < far && !DragonCollision.embeddedAfter(d, in.scale(go + 0.7))) go += 0.5; // a thick tower stops it sooner
                hold(d.position().add(in.scale(Math.min(go, Math.max(0, far)))), SWEEP_T_RUSH.get());
            }
            // the wind off its wings already scours the tower where its tail will pass
            if (t % 2 == 0) Stir.scour(level, spot, reach, band, 0.4 + t / (double) tele);
        } else if (t == tele) {
            hold(d.position(), 0.0);
            sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 8.0F, 0.8F);
            sound(level, ModSounds.CLUSTER_DRAGON_SLAM.get(), 6.0F, 1.1F);
            Stir.scour(level, spot, reach, band, 3.0);
            for (ServerPlayer p : near(level, spot, reach + band)) {
                if (flatDist(p.position(), spot) > reach || Math.abs(p.getY() + 0.5 - spot.y) > band / 2.0 + 1.0 || !seen(level, p)) continue;
                strike(p, dmg(SWEEP_T_DAMAGE.get()), physical());
                Vec3 in = flat(spot.subtract(p.position())).scale(SWEEP_T_PUSH.get());
                p.push(in.x, 0.05, in.z); // into the tower, never off it
                p.hurtMarked = true;
            }
        } else if (t == tele + 6) hold(spot.add(flat(d.position().subtract(spot)).scale(SWEEP_T_STANDOFF.get())), APPROACH_SPEED.get()); // and off again
        else if (t >= tele + 16) end(true);
    }

    private void breathSweep(ServerLevel level) {
        double len = rad(BS_LENGTH.get()), width = rad(BS_WIDTH.get()), blind = rad(BS_BLIND.get());
        int sweep = BS_TICKS.i();
        Vec3 c = new Vec3(drive.x, groundY, drive.z);
        if (t < tele) {
            // It turns its head to the side it will begin at and draws breath; what it can't hold spills down on that side.
            double k = t / (double) tele;
            look = c.add(dir(angle0).scale(10));
            if (t % 2 == 0) Stir.inhale(level, mouth(), 9, 0.6 + k, mouth());
            if (t % 3 == 0) Stir.pull(level, c.add(dir(angle0).scale((blind + len) / 2.0)), len / 3.0, 0.2 + 0.4 * k, mouth());
            if (k > 0.4) spill(level, mouth(), c.add(dir(angle0).scale(blind + (len - blind) * (k - 0.4) / 0.6)));
            return;
        }
        int s = t - tele;
        if (s >= sweep + 5) {
            end(true);
            return;
        }
        if (s >= sweep) return;
        double ang = DragonFightPlan.sweepAngle(angle0, turn * BS_ARC.get(), s, sweep);
        look = c.add(dir(ang).scale(10));
        if (s % 2 == 0) {
            jet(level, mouth(), c.add(dir(ang).scale((blind + len) / 2.0)));
            stream(level, c, ang, blind, len, width / 3.0, 3);
            Stir.blow(level, c.add(dir(ang).scale(len * 0.7)), width, 0.8);
            if (s % 10 == 0) sound(level, ModSounds.CLUSTER_DRAGON_SHOOT.get(), 4.0F, 0.8F);
        }
        for (ServerPlayer p : near(level, c, len + 2))
            if (Math.abs(p.getY() - groundY) < 4 && DragonFightPlan.inStream(p.getX(), p.getZ(), c.x, c.z, ang, width, len, blind) && every(p, 10))
                strike(p, dmg(BS_DPS.get() / 2.0), d.damageSources().dragonBreath());
        if (s % 20 == 10) pools.add(new Pool(c.add(dir(ang).scale(len * 0.6)), rad(BS_POOL_R.get()), level.getGameTime() + BS_POOL_TICKS.i(), dmg(BS_POOL_DPS.get())));
    }

    private void talonRake(ServerLevel level) {
        double gap = rad(RAKE_GAP.get()), strip = rad(RAKE_STRIP.get());
        if (stage == 0) {
            if (stageT % 2 == 0) rakeWind(level, gap, strip);
            if (stageT == Math.max(0, tele - TALONS_LEAD)) d.playAction("talons");
            if (stageT == 0) sound(level, ModSounds.CLUSTER_DRAGON_RAKE.get(), 8.0F, ChargeSounds.pitch(ModSounds.CLUSTER_DRAGON_RAKE.get(), tele));
            if (stageT >= tele && (d.position().distanceTo(a) < 4 || stageT >= tele + 40)) {
                next();
                hold(b, RAKE_SPEED.get());
                pose(POSE_RAKE);
                sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 8.0F, 1.1F);
            }
            return;
        }
        if (stage == 2) {
            if (!ground.tick(level, foes(level))) end(true);
            return;
        }
        double[] me = DragonFightPlan.frame(d.getX(), d.getZ(), a.x, a.z, b.x, b.z);
        // its talons tear two furrows as it goes
        if (stageT % 8 == 1) sound(level, ModSounds.CLUSTER_DRAGON_GOUGE.get(), 4.0F, 0.9F + d.getRandom().nextFloat() * 0.2F);
        Vec3 along = flat(b.subtract(a)), here = new Vec3(a.x, groundY, a.z).add(along.scale(Math.clamp(me[0], 0, RAKE_LENGTH.get())));
        Stir.tear(level, here.subtract(along.scale(1.5)), here.add(along.scale(1.5)), gap, strip, 2.0);
        for (ServerPlayer p : near(level, d.position(), 12)) {
            double[] f = DragonFightPlan.frame(p.getX(), p.getZ(), a.x, a.z, b.x, b.z);
            if (Math.abs(f[0] - me[0]) > 3 || Math.abs(p.getY() - groundY) > RAKE_HEIGHT.get() * d.renderScale() + 2) continue;
            if (DragonFightPlan.inRake(p.getX(), p.getZ(), a.x, a.z, b.x, b.z, gap, strip) && hit.add(p.getUUID())) {
                strike(p, dmg(RAKE_DAMAGE.get()), physical());
                send(level, ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 10, 0.4, 0.4, 0.4, 0.2);
            }
        }
        if ((d.position().distanceTo(b) < 3 || stageT > RAKE_LENGTH.get() / Math.max(0.2, RAKE_SPEED.get()) + 20) && !rakeAgain(level)) {
            next();
            if (!ground.setDown(level, RAKE_DOWN.i())) end(true);
        }
    }

    /** Hurt, it turns at the end of its first pass and lays a second across it. False if this was its last. */
    private boolean rakeAgain(ServerLevel level) {
        if (++passes > 1 || d.getHealth() > RAKE_SECOND.get() * d.getMaxHealth() || !stillThere(level)) return false;
        Vec3 f = flat(b.subtract(a)), across = new Vec3(-f.z, 0, f.x);
        if (across.dot(victim.position().subtract(d.position())) < 0) across = across.scale(-1); // from its own side of them
        groundY = ground(level, victim.position());
        across = rakeWay(victim, across);
        if (across == null) return false;
        stage = 0;
        stageT = -1;
        tele = telegraph(RAKE_SECOND_TELE.i());
        hit.clear();
        rakeAt(victim, across);
        pose(POSE_HOVER);
        return true;
    }

    /** The wind it drives ahead of it: gusts that run down its path, over and over, tearing at the ground its talons will open. */
    private void rakeWind(ServerLevel level, double gap, double strip) {
        Vec3 f = flat(b.subtract(a)), from = new Vec3(a.x, groundY, a.z);
        double len = RAKE_LENGTH.get(), front = stageT % GUST.i() / (double) GUST.i() * len, back = Math.max(0, front - len / 2.0);
        double k = Math.min(1.0, stageT / (double) Math.max(1, tele));
        Stir.gust(level, from.add(f.scale(back)), from.add(f.scale(Math.max(front, back + 4))), gap, strip, 0.6 + k);
    }

    private void downdraft(ServerLevel level) {
        double r = rad(DD_RADIUS.get());
        int beats = DD_BEATS.i(), every = DD_EVERY.i();
        if (stage == 0) {
            if (t % 2 == 0) Stir.pull(level, spot, r, 0.3 + 0.6 * t / tele, d.position()); // its rising wings suck the dust up under it
            if (t == Math.max(0, tele + 1 - BEAT_LEAD)) d.playAction("downbeat"); // the first beat falls a tick after its warning
            if (t >= tele) next();
            return;
        }
        if (stage == 1) {
            if (stageT < every * (beats - 1) && stageT % every == Math.max(0, every - BEAT_LEAD)) d.playAction("downbeat");
            // between beats its wings lift again and the dust with them, thicker until the next one falls
            if (stageT % 2 == 1 && stageT < every * (beats - 1)) Stir.pull(level, spot, r, 0.9 * (stageT % every) / every, d.position());
            if (stageT % every == 0) {
                sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 10.0F, 0.8F);
                Vec3 c = spot; // where the dust rose, wherever a gust has it
                Stir.blow(level, c, r, 2.0);
                Stir.burst(level, c, 0, r * 0.5, 0.6);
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

    /** Grounding Chain: where its victim was last tick, how far they have flown since its chain began to rattle, and the chain. */
    @Nullable
    private Vec3 seenAt;
    private double flew;
    private long seenSince;
    @Nullable
    private ChainShot chain;

    private void groundingChain(ServerLevel level) {
        if (!stillThere(level)) {
            end(false);
            return;
        }
        look = victim.position();
        if (t < tele) {
            // a player's own motion never reaches the server: it goes by where they are; a leap no flight could make (a pearl, a gateway) is none
            double step = seenAt == null ? 0 : look.distanceTo(seenAt);
            if (step < GC_TOP.get() * 2) flew += step;
            if (seenAt == null) seenSince = level.getGameTime();
            seenAt = look;
            hold(look.add(flat(d.position().subtract(look)).scale(GC_STANDOFF.get())), APPROACH_SPEED.get());
            send(level, mark(GOLD, 1.5F), mouth().x, mouth().y - 0.2, mouth().z, 4, 0.4, 0.2, 0.4, 0.0);
            if (t % 10 == 0) {
                sound(level, ModSounds.CHAIN_RATTLE.get(), 3.0F, 0.6F + 0.05F * t);
                // and in the ears of whoever it is for: they may be flying away from it, out of earshot
                victim.playNotifySound(ModSounds.CHAIN_RATTLE.get(), SoundSource.HOSTILE, 1.0F, 0.6F + 0.05F * t);
            }
        } else if (t == tele) {
            d.playAction("spit");
            chain = ChainShot.fire(level, ChainShot.Kind.DRAGON, mouth(), victim,
                    DragonFightPlan.chainSpeed(GC_SPEED.get(), flew / Math.max(1, level.getGameTime() - seenSince - 1), GC_GAIN.get(), GC_TOP.get()),
                    dmg(GC_DAMAGE.get()), GC_FOLD.i(), null).thrownBy(d).reaching(GC_REACH.get());
            sound(level, ModSounds.CHAIN_RATTLE.get(), 4.0F, 0.5F);
            hold(d.position(), 0.0);
        } else if (t >= tele + 5 && (chain == null || !chain.flying()) || t >= tele + GC_WAIT.i()) {
            chain = null;
            end(true);
        }
    }

    private void starfallDive(ServerLevel level) {
        if (stage == 0) {
            int lock = tele - DIVE_LOCK.i();
            if (t < lock && victim != null && victim.isAlive() && victim.level() == level && victim.distanceTo(d) <= RANGE.get()) {
                groundY = ground(level, victim.position());
                aimDive(victim);
            } else if (t == lock) { // it has its mark: from here the trembling ground stays put
                Stir.burst(level, spot, 0, rad(DIVE_INNER_R.get()), 0.8);
                sound(level, ModSounds.CLUSTER_DRAGON_GROWL.get(), 8.0F, 1.4F);
            }
            // the ground under its mark trembles, and once it is locked on, comes loose toward it
            double k = Math.min(1.0, t / (double) Math.max(1, tele)), r = rad(DIVE_INNER_R.get());
            if (t % 2 == 0) Stir.shake(level, spot, r, 0.4 + 0.6 * k);
            if (t % 2 == 1 && t >= lock) Stir.pull(level, spot, r, 0.6, d.position());
            if (t % 2 == 0) Stir.inhale(level, d.position().add(0, 1, 0), 12, 0.5 + k, d.position().add(0, 1, 0));
            if (t >= tele && (d.position().distanceTo(drive) < 6 || t >= tele + 60)) {
                next();
                diving = true;
                hold(spot.add(0, 1, 0), DIVE_SPEED.get());
                pose(POSE_DIVE);
                sound(level, ModSounds.CLUSTER_DRAGON_ROAR.get(), 10.0F, 1.2F);
            }
            return;
        }
        if (stage == 1) {
            Stir.shake(level, spot, rad(DIVE_INNER_R.get()), 1.3);
            Stir.blow(level, spot, rad(DIVE_OUTER_R.get()), 0.5); // the air it pushes ahead, as far as its shock will run
            send(level, ABYSS, d.getX(), d.getY() + 1, d.getZ(), 6, 1.2, 0.8, 1.2, 0.02);
            if (d.getY() <= groundY + 3 || d.position().distanceTo(spot) < 3 || stageT > 80) {
                diving = false;
                impact(level);
                next();
                hold(new Vec3(d.getX(), groundY + CRASH_HEIGHT, d.getZ()), DIVE_SPEED.get());
                pose(POSE_CRASH);
            }
            return;
        }
        if (stage == 2) {
            shock(level);
            if (stageT < Math.max(DIVE_UP, DIVE_WAVE_DELAY.i() + DIVE_WAVE.i() + 1)) return;
            int left = Math.max(0, DIVE_RECOVER.i() - stageT); // before next(), which starts the count again
            next(); // on its feet again: in reach of swords, and they of its jaws
            ground.stand(new Vec3(d.getX(), groundY, d.getZ()), left);
        } else if (!ground.tick(level, foes(level))) end(true);
    }

    /** Ticks its landing takes to get up from. */
    private static final int DIVE_UP = 36;

    private void impact(ServerLevel level) {
        Vec3 c = new Vec3(d.getX(), groundY, d.getZ());
        double in = rad(DIVE_INNER_R.get());
        spot = c;
        sound(level, ModSounds.CLUSTER_DRAGON_SLAM.get(), 10.0F, 0.8F);
        Stir.burst(level, c, 0, in, 2.4);
        Stir.blow(level, c, in, 3.0);
        for (ServerPlayer p : near(level, c, in + 2)) {
            if (Math.abs(p.getY() - groundY) > 6 || flatDist(p.position(), c) > in) continue;
            hit.add(p.getUUID()); // the shock passes over whoever the landing struck
            strike(p, dmg(DIVE_INNER.get()), physical());
            fling(p, c, 0.8, 0.4);
        }
    }

    /** The shock of its landing, running out along the ground: it catches whoever stands on it as it passes. */
    private void shock(ServerLevel level) {
        int run = stageT - DIVE_WAVE_DELAY.i(); // a moment to see it coming, then it runs
        double in = rad(DIVE_INNER_R.get()), out = rad(DIVE_OUTER_R.get());
        if (run < 0) Stir.shake(level, spot, out, 0.8); // it can be felt before it comes
        if (run < 0 || run > DIVE_WAVE.i()) return;
        double before = DragonFightPlan.ring(in, out, Math.max(0, run - 1) / (double) DIVE_WAVE.i()), wave = DragonFightPlan.ring(in, out, run / (double) DIVE_WAVE.i());
        Stir.burst(level, spot, Math.max(0, wave - 1.2), wave + 0.3, 1.8); // the ground heaves as it passes
        for (ServerPlayer p : near(level, spot, wave + 2)) {
            double floor = ground(level, p.position());
            BlockPos under = BlockPos.containing(p.getX(), floor - 0.5, p.getZ());
            if (Math.abs(p.getY() - groundY) > 4 || level.getBlockState(under).getCollisionShape(level, under).isEmpty()) continue; // over the void
            if (flatDist(p.position(), spot) > out || !DragonFightPlan.onWave(flatDist(p.position(), spot), before, wave, p.getY() - floor) || !hit.add(p.getUUID())) continue;
            strike(p, dmg(DIVE_OUTER.get()), physical());
            fling(p, spot, 0.5, 0.35);
        }
    }

    static void fling(ServerPlayer p, Vec3 from, double out, double up) {
        Vec3 push = flat(p.position().subtract(from)).scale(out);
        p.push(push.x, up, push.z);
        p.hurtMarked = true;
    }

    private void abyssBarrage(ServerLevel level) {
        double r = rad(BAR_R.get());
        int spacing = BAR_SPACING.i();
        // it circles over the barrage while it throws
        double ang = Math.toRadians(t * 3.0);
        drive = spot.add(Math.cos(ang) * 12, BAR_HEIGHT.get(), Math.sin(ang) * 12);
        look = spot;
        int t = this.t - SPIT_LEAD; // its jaws open first
        for (int i = 0; i < orbs.size(); i++) {
            Vec3 s = orbs.get(i);
            int show = i * spacing, land = show + tele;
            if (t == show - SPIT_LEAD && show % 15 < spacing) d.playAction("spit"); // every third or so: its jaws can't open for each
            if (t >= show && t < land) {
                // spat high out of its mouth, it falls slowly and in sight the whole way; the ground trembles under it as it comes
                if (t == show) {
                    while (spat.size() <= i) spat.add(mouth());
                    spat.set(i, mouth());
                    puff(level, mouth(), new Vec3(0, 0.6, 0), 12, 0.4);
                }
                double k = (t - show) / (double) tele;
                lob(level, i < spat.size() ? spat.get(i) : mouth(), s, k, r);
                if (t % 2 == 0) Stir.shake(level, s, r, 0.2 + 1.2 * k);
            } else if (t == land) {
                send(level, PUFF, s.x, s.y + 0.5, s.z, 40, r * 0.5, 0.4, r * 0.5, 0.02);
                level.playSound(null, BlockPos.containing(s), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.9F);
                for (ServerPlayer p : near(level, s, r + 1))
                    if (flatDist(p.position(), s) <= r && Math.abs(p.getY() - s.y) <= 3) strike(p, dmg(BAR_DAMAGE.get()), d.damageSources().dragonBreath());
                Stir.burst(level, s, 0, r, 1.5);
                pools.add(new Pool(s, r, level.getGameTime() + BAR_POOL_TICKS.i(), dmg(BAR_POOL_DPS.get())));
            }
        }
        if (t >= (orbs.size() - 1) * spacing + tele + 10) end(true);
    }

    private void spiralBreath(ServerLevel level) {
        int arms = SP_ARMS.i();
        double r = rad(SP_RADIUS.get()), w = rad(SP_WIDTH.get()), clear = SP_CLEAR.get();
        if (t < tele) {
            // Breath fills its throat and runs down round it in as many streams as it will breathe, creeping out along
            // the ground and drifting the way they will turn. Under its belly stays clear.
            double k = t / (double) tele;
            if (t % 2 == 0) Stir.inhale(level, mouth(), 10, 0.8 + k, mouth());
            if (t % 2 == 0) for (int i = 0; i < arms; i++) {
                double ang = angle0 + 360.0 * i / arms;
                creep(level, spot, ang, clear, clear + (r - clear) * Math.min(1, k * 1.4), w);
                spill(level, d.position(), spot.add(dir(ang).scale(clear)));
            }
            return;
        }
        int s = t - tele;
        if (s >= SP_TICKS.i()) {
            end(true);
            return;
        }
        double ang = angle0 + turn * SP_SPEED.get() * s / 20.0;
        look = spot.add(dir(ang).scale(10));
        if (s % 2 == 0) for (int i = 0; i < arms; i++)
            stream(level, spot, ang + 360.0 * i / arms, clear, r, w / 3.0, 3);
        if (s % 20 == 0) sound(level, ModSounds.CLUSTER_DRAGON_SHOOT.get(), 4.0F, 0.75F);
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
            // it draws the breath out of everyone it can see; behind enough cover, none leaves you
            Vec3 in = mouth();
            Stir.inhale(level, in, 14, 1.0 + 2.0 * stageT / tele, in);
            if (stageT % 2 == 0) for (ServerPlayer p : near(level, in, LB_RANGE.get()))
                if (DragonFightPlan.exposed(solidBetween(level, in, p.getEyePosition(), LB_COVER.i()), LB_COVER.i()))
                    Stir.inhale(level, p.position().add(0, p.getBbHeight() * 0.7, 0), 1.0, 1.0 + stageT / (double) tele, in);
            if (stageT == 0) sound(level, ModSounds.CLUSTER_DRAGON_LAST_BREATH.get(), 12.0F, ChargeSounds.pitch(ModSounds.CLUSTER_DRAGON_LAST_BREATH.get(), tele));
            int chime = Math.max(1, tele / 5);
            if (stageT % chime == 0 && stageT / chime < 5)
                for (ServerPlayer p : near(level, d.position(), LB_RANGE.get())) // it hangs too high for a chime to carry: everyone it will reach hears the count
                    p.playNotifySound(ModSounds.CLUSTER_DRAGON_TOLL.get(), SoundSource.HOSTILE, 1.0F, TOLL[stageT / chime]);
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
        sound(level, ModSounds.CLUSTER_DRAGON_ROAR.get(), 12.0F, 0.75F);
        Vec3 from = mouth();
        send(level, ABYSS, from.x, from.y, from.z, 120, 3, 2, 3, 0.1);
        for (ServerPlayer p : near(level, from, LB_RANGE.get())) {
            Vec3 eye = p.getEyePosition();
            if (!DragonFightPlan.exposed(solidBetween(level, from, eye, LB_COVER.i()), LB_COVER.i())) continue;
            strike(p, dmg(LB_DAMAGE.get()), d.damageSources().dragonBreath());
            Vec3 way = eye.subtract(from).normalize(); // a torrent that spreads as it comes, not a ray
            for (int i = 0; i < 24; i++) puff(level, from, way, 1, eye.distanceTo(from) / BREATH_RUN * (0.4 + 0.8 * d.getRandom().nextDouble()));
            puff(level, eye, way, 10, 0.4);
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

    /** While an anchor's chain holds it: it coils, then every {@code thrashEvery} ticks it bunches up and thrashes. {@code left}: ticks until the chain lets go. */
    void thrash(ServerLevel level, int held, int left) {
        int coil = TH_COIL.i(), every = Math.max(1, TH_EVERY.i()), flash = TH_FLASH.i();
        double r = rad(TH_RADIUS.get());
        Vec3 c = d.position();
        if (held < coil) {
            flare = 0;
            if (held % 4 == 0) send(level, ABYSS, c.x, c.y + 1, c.z, 6, 2, 1, 2, 0.0);
            return;
        }
        int k = (held - coil) % every;
        boolean lands = every - 1 - k < left; // not if the chain lets go first
        flare = lands && k >= every - 1 - flash ? (k - (every - 2.0 - flash)) / Math.max(1, flash) : 0;
        if (flare > 0 && k < every - 1) { // it bunches up against the chain: its lines flare, and breath and dust are sucked in to it
            Stir.inhale(level, c.add(0, 1, 0), r, 2.0, c.add(0, 1, 0));
            Stir.pull(level, c, r, 0.6, c.add(0, 1, 0));
        }
        if (lands && k == Math.max(0, every - 1 - THRASH_LEAD)) d.playAction("thrash");
        if (k != every - 1) return;
        flare = 0;
        Stir.blow(level, c, r, 2.0);
        send(level, PUFF, c.x, c.y + 1, c.z, 60, 1.5, 1.0, 1.5, 0.35);
        sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 10.0F, 0.75F);
        sound(level, ModSounds.CHAIN_SNAP.get(), 4.0F, 0.6F);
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
            if (now % 5 == 0) send(level, ABYSS, p.at.x, p.at.y + 0.3, p.at.z, 6, p.r * 0.5, 0.1, p.r * 0.5, 0.0);
            if (now % 20 != 0) continue;
            for (ServerPlayer q : near(level, p.at, p.r + 1))
                if (flatDist(q.position(), p.at) <= p.r && Math.abs(q.getY() - p.at.y) < 2) strike(q, (float) p.dps, d.damageSources().dragonBreath());
        }
    }

    /** Whether the attack under way has begun its warning: it is in its place (the tour). */
    public boolean begun() {
        return begun;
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

    void hold(Vec3 at, double speed) {
        drive = at;
        driveSpeed = speed;
    }

    void pose(int pose) {
        d.setAttackPose(pose);
    }

    private DamageSource physical() {
        return d.damageSources().mobAttack(d);
    }

    void strike(ServerPlayer p, float amount, DamageSource source) {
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
    private boolean chainable(ServerLevel level, ServerPlayer p) {
        return flier(level, p) && p.distanceTo(d) <= GC_RANGE.get();
    }

    private boolean flier(ServerLevel level, ServerPlayer p) {
        if (io.github.rowena151.endoverhaul.domain.Grounding.isFolded(p)) return false; // caught: on the way down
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

    void sound(ServerLevel level, SoundEvent s, float volume, float pitch) {
        if (!d.isSilent()) level.playSound(null, d.getX(), d.getY(), d.getZ(), DragonVoice.of(d, s), SoundSource.HOSTILE, volume, pitch);
    }

    /** Sends particles only to players within {@code dragonAttacks.markerRange}, from far off. */
    private void send(ServerLevel level, ParticleOptions o, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
        double r = MARKER_RANGE.get();
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(x, y, z) <= r * r) level.sendParticles(p, o, true, x, y, z, n, dx, dy, dz, speed);
    }

    /** Full-bright dust in a palette colour, sized by {@code look.marks.scale}: the gold of a chain in its mouth. */
    private static ParticleOptions mark(Vector3f colour, float size) {
        return new MarkParticle(colour, size * LookConfig.MARK_SCALE.f());
    }

    /** Breath burning along the ground from {@code c} at {@code angle}, between {@code from} and {@code to} out, {@code side} to either side. */
    private void stream(ServerLevel level, Vec3 c, double angle, double from, double to, double side, int n) {
        Vec3 f = dir(angle);
        for (double s = from; s <= to; s += 1.5) {
            Vec3 at = c.add(f.scale(s));
            send(level, PUFF, at.x, at.y + 0.4, at.z, n, side, 0.25, side, 0.01);
        }
    }

    /** Breath creeping out along the ground, drifting the way the dragon will turn. */
    private void creep(ServerLevel level, Vec3 c, double angle, double from, double to, double width) {
        Vec3 f = dir(angle), way = dir(angle + 90.0 * turn);
        for (double s = from + d.getRandom().nextDouble() * 2; s <= to; s += 2.5) {
            double off = (d.getRandom().nextDouble() - 0.5) * width;
            send(level, PUFF, c.x + f.x * s + way.x * off, c.y + 0.25, c.z + f.z * s + way.z * off, 0, way.x, 0.05, way.z, 0.04 + 0.004 * s);
        }
    }

    /** Breath running from {@code from} down to {@code to}, thickest where it lands. */
    private void jet(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 v = to.subtract(from);
        double len = v.length();
        for (double s = 0; s < len; s += 1.2) {
            Vec3 at = from.add(v.scale(s / len));
            double wide = 0.15 + 0.8 * s / len;
            send(level, PUFF, at.x, at.y, at.z, 3, wide, wide, wide, 0.02);
        }
    }

    /** A few drops of breath let fall from {@code from}, that land about {@code to}. */
    private void spill(ServerLevel level, Vec3 from, Vec3 to) {
        double k = d.getRandom().nextDouble();
        Vec3 at = from.add((to.x - from.x) * k, (to.y - from.y) * k * k, (to.z - from.z) * k);
        send(level, PUFF, at.x, at.y, at.z, 1, 0.2, 0.2, 0.2, 0.01);
        send(level, PUFF, to.x, to.y + 0.3, to.z, 1, 0.6, 0.1, 0.6, 0.01);
    }

    /** A gob of breath on its way from {@code from} to {@code to}, {@code k} of the way there: up first, then down on it. */
    private void lob(ServerLevel level, Vec3 from, Vec3 to, double k, double size) {
        Vec3 at = onLob(from, to, k), way = onLob(from, to, k + 1.0 / tele).subtract(at);
        var r = d.getRandom();
        double wide = size * 0.15;
        // its body travels with it, so it reads as one falling gob, with a short tail
        for (int i = 0; i < 5; i++)
            send(level, PUFF, at.x + r.nextGaussian() * wide, at.y + r.nextGaussian() * wide, at.z + r.nextGaussian() * wide, 0, way.x, way.y, way.z, 0.9);
        send(level, ABYSS, at.x, at.y, at.z, 3, wide, wide, wide, 0.0);
    }

    private static Vec3 onLob(Vec3 from, Vec3 to, double k) {
        return from.add((to.x - from.x) * k, (to.y - from.y) * k * k + Math.sin(Math.min(1, k) * Math.PI) * BAR_RISE.get(), (to.z - from.z) * k);
    }

    /** Breath thrown from {@code from} along {@code way}. */
    private void puff(ServerLevel level, Vec3 from, Vec3 way, int n, double speed) {
        var r = d.getRandom();
        for (int i = 0; i < n; i++)
            send(level, PUFF, from.x, from.y, from.z, 0, way.x + r.nextGaussian() * 0.15, way.y + r.nextGaussian() * 0.15, way.z + r.nextGaussian() * 0.15, speed);
    }

    /** How far it has gathered itself for the blow to come, 0 to 1: its glow follows (ClusterDragon#gathered). */
    public double gathering() {
        if (d.isBound()) return flare;
        if (ground.striking()) return ground.gathering();
        if (current == null) return beat == Beat.ROAR || beat == Beat.GLOAT && stage == 1 ? 0.6 : 0;
        if (!begun || tele <= 0) return 0;
        double k = switch (current) {
            case TALON_RAKE, STARFALL_DIVE -> stage == 0 ? stageT / (double) tele : current == Attack.STARFALL_DIVE && stage == 1 ? 1 : 0;
            case LAST_BREATH -> stage == 1 ? stageT / (double) tele : 0;
            case DOWNDRAFT -> stage == 0 ? t / (double) tele : 0;
            case ABYSS_BARRAGE -> 0.6;
            default -> t < tele ? t / (double) tele : 0;
        };
        return Math.clamp(k, 0, 1);
    }

    /** The wind a charge drives ahead of it, tearing at the ground it will cross while the wind-up's last {@code laneCharge.laneTicks} run. */
    void lane(ServerLevel level, Vec3 target, double k) {
        Vec3 from = new Vec3(d.getX(), ground(level, d.position()), d.getZ());
        Vec3 to = new Vec3(target.x, ground(level, target.add(0, 2, 0)), target.z), f = flat(to.subtract(from));
        // only the ground near its target matters: from 24 short of it to 8 past it, in gusts that run that way
        double run = 32, front = level.getGameTime() % GUST.i() / (double) GUST.i() * run, back = Math.max(0, front - run / 2.0);
        Vec3 a0 = to.subtract(f.scale(24));
        Stir.gust(level, a0.add(f.scale(back)), a0.add(f.scale(Math.max(front, back + 4))), 0, rad(LANE_WIDTH.get()) / 2.0, 0.6 + k);
        Stir.inhale(level, mouth(), 8, 0.6 + k, mouth());
    }
}
