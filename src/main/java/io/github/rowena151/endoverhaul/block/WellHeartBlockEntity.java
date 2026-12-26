package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The heart of a First well (docs/07): it keeps the well's First Liquid (refilled over one day after a drain), the
 * village's number (2 to 5, smaller for each First killed and for a well drained again and again), how often it has
 * been drained (fading over days), and when the village's First may return after a shriek.
 */
public class WellHeartBlockEntity extends BlockEntity {
    private boolean full = true;
    private long drainedAt;
    private int drains;
    private long lastDrainDecay;
    /** -1 until the village first ticks and settles on its number. */
    private int population = -1;
    private long hiddenUntil;
    /** The village's own First, by UUID: only these count, and only a member gone missing is replaced (never a stranger). */
    private final java.util.Set<java.util.UUID> members = new java.util.HashSet<>();
    /** How much of a bottle the cloud holds now (0..cloudBottles), refilling slowly. */
    private double cloud = -1;
    /** Game time a Bottle o' Enchanting was last answered with First Liquid here (-1: never). */
    private long bottleAnsweredAt = -1;
    private long cloudAt;
    /** The village's Wellkeeper (null: none yet, or a village from before roles, where any First answers). */
    @javax.annotation.Nullable
    private java.util.UUID keeper;
    /** Until when the well is quiet after losing its Wellkeeper. */
    private long quietUntil;

    public WellHeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModFirst.WELL_HEART_ENTITY.get(), pos, state);
    }

    /** This well's age (w5 ticket C), from the seed and the Heart's column: pure lattice maths, worked out once. */
    private io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age age;

    public io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age age(ServerLevel sl) {
        if (age == null) age = io.github.rowena151.endoverhaul.config.WellAgeConfig.age(sl.getSeed(), worldPosition.getX(), worldPosition.getZ());
        return age;
    }

    /** Ticks this well takes to refill after a drain: a border well's at {@code wellAges.borderRefillFactor} times the usual. */
    public long refillTicks(ServerLevel sl) {
        long t = EndOverhaulConfig.wellRefillTicks();
        return age(sl) == io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.BORDER
                ? Math.round(t * io.github.rowena151.endoverhaul.config.WellAgeConfig.borderRefillFactor()) : t;
    }

    public boolean full() {
        return full;
    }

    public int drains() {
        return drains;
    }

    public int population() {
        return population;
    }

    public boolean hidden(long gameTime) {
        return gameTime < hiddenUntil;
    }

    /** The village's First near the well. */
    public List<TheFirst> first(ServerLevel level) {
        return level.getEntitiesOfClass(TheFirst.class, new AABB(worldPosition).inflate(EndOverhaulConfig.firstWellRadius() * 3),
                f -> f.isAlive() && members.contains(f.getUUID()));
    }

    /** Makes {@code f} one of this village. */
    public void adopt(TheFirst f) {
        f.setWell(worldPosition);
        members.add(f.getUUID());
        setChanged();
    }

    /** A First come to this village from elsewhere (a Hollow restored at its well): one more of them, counted, given a role. */
    public void join(ServerLevel level, TheFirst f) {
        settle(level);
        if (!members.contains(f.getUUID())) population++;
        if (f.role() == io.github.rowena151.endoverhaul.first.FirstRole.NONE) assignRole(level, f);
        adopt(f);
    }

    /** Gives {@code f} the role its village needs next (the Wellkeeper first, unless the well is quiet). */
    private void assignRole(ServerLevel level, TheFirst f) {
        assignRole(level, f, true);
    }

    /** As {@link #assignRole(ServerLevel, TheFirst)}; with {@code elderAllowed} false it never rolls for Elder. */
    private void assignRole(ServerLevel level, TheFirst f, boolean elderAllowed) {
        java.util.List<io.github.rowena151.endoverhaul.first.FirstRole> held = new java.util.ArrayList<>();
        for (TheFirst m : first(level)) if (m != f) held.add(m.role());
        if (keeper != null || quiet(level.getGameTime())) held.add(io.github.rowena151.endoverhaul.first.FirstRole.WELLKEEPER); // the role is taken, or mourned
        var role = io.github.rowena151.endoverhaul.first.FirstRole.next(held, population, EndOverhaulConfig.elderMinPopulation(), elderAllowed ? EndOverhaulConfig.elderChance() : 0.0,
                level.random.nextDouble(), level.random.nextDouble());
        f.setRole(role);
        if (role == io.github.rowena151.endoverhaul.first.FirstRole.WELLKEEPER) keeper = f.getUUID();
        setChanged();
    }

    @javax.annotation.Nullable
    public java.util.UUID keeper() {
        return keeper;
    }

    /** Whether the well is quiet now, mourning its Wellkeeper. */
    public boolean quiet(long now) {
        return now < quietUntil;
    }

    /**
     * Whether the well hears an offering with these First near it: never while quiet; with a Wellkeeper, only while it
     * is among them; in a village with none (from before roles) any First will do.
     */
    public boolean heard(long now, List<TheFirst> near) {
        if (quiet(now)) return false;
        if (keeper == null) return !near.isEmpty();
        for (TheFirst f : near) if (keeper.equals(f.getUUID())) return true;
        return false;
    }

    /** Whether one of this village's First is its Elder. */
    public boolean hasElder(ServerLevel level) {
        return hasRole(level, io.github.rowena151.endoverhaul.first.FirstRole.ELDER);
    }

    public boolean hasRole(ServerLevel level, io.github.rowena151.endoverhaul.first.FirstRole role) {
        for (TheFirst f : first(level)) if (f.role() == role) return true;
        return false;
    }

    /** When bleached coral last pleased the First here, and when living coral or a Breathbloom last made them recoil (-1: never). */
    private long welcomedAt = -1, recoiledAt = -1;

    public void welcomed(long now) {
        welcomedAt = now;
        setChanged();
    }

    public void recoiled(long now) {
        recoiledAt = now;
        setChanged();
    }

    /** What recent coral and blooms do to the First's receptivity now: kinder after bleached coral, cooler after a recoil. */
    public double mood(long now) {
        double g = 0;
        if (welcomedAt >= 0 && now - welcomedAt < EndOverhaulConfig.bleachedCoralTicks()) g += EndOverhaulConfig.bleachedCoralGenerosity();
        if (recoiledAt >= 0 && now - recoiledAt < EndOverhaulConfig.recoilTicks()) g -= EndOverhaulConfig.recoilGenerosity();
        return g;
    }

    /** XP its Gatherers have poured into the well, all told (a count for Jade and tests; the halved rest is the gift). */
    private long gathered;

    public void gathered(int xp) {
        gathered += xp;
        setChanged();
    }

    public long gatheredTotal() {
        return gathered;
    }

    /** The Wellkeeper is gone: the well is quiet for a while, then another takes the role. */
    private void keeperLost(long now) {
        keeper = null;
        quietUntil = now + EndOverhaulConfig.keeperQuietTicks();
        setChanged();
    }

    /** Once the quiet is over, a member takes up the Wellkeeper's role; any member with no role (from before roles) takes one. */
    public void promote(ServerLevel level) {
        if (quiet(level.getGameTime())) return;
        for (TheFirst f : first(level)) if (f.role() == io.github.rowena151.endoverhaul.first.FirstRole.NONE) assignRole(level, f);
        if (keeper != null) return;
        List<TheFirst> fs = first(level);
        int i = io.github.rowena151.endoverhaul.first.FirstRole.successor(fs.stream().map(TheFirst::role).toList());
        if (i < 0) return;
        TheFirst next = fs.get(i);
        next.setRole(io.github.rowena151.endoverhaul.first.FirstRole.WELLKEEPER);
        keeper = next.getUUID();
        next.playAction("offering");
        setChanged();
    }

    public java.util.Set<java.util.UUID> members() {
        return java.util.Collections.unmodifiableSet(members);
    }

    /** The cloud's First Liquid: one bottle's worth if there is that much, taken; false if the cloud is too thin. */
    public boolean takeFromCloud(ServerLevel level) {
        refreshCloud(level.getGameTime());
        if (cloud < 1) return false;
        cloud -= 1;
        setChanged();
        return true;
    }

    private void refreshCloud(long now) {
        double cap = EndOverhaulConfig.wellCloudBottles();
        if (cloud < 0) cloud = cap;
        else if (now > cloudAt) cloud = Math.min(cap, cloud + (now - cloudAt) / (double) EndOverhaulConfig.wellCloudRegenTicks());
        cloudAt = now;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WellHeartBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.pendingFirst > 0 && level.getGameTime() >= be.stepOutAt) be.stepOut(sl);
        if (level.getGameTime() % 20 == 0) be.update(sl);
    }

    /** First still to step out of the well, one for each Peeled that stepped in (docs/19), and when the next one does. */
    private int pendingFirst;
    private long stepOutAt;

    /** How many First this village has or has coming: its number, its living members, and any still to step out. */
    public int headcount(ServerLevel level) {
        return Math.max(Math.max(population, 0), first(level).size()) + pendingFirst;
    }

    public int pendingFirst() {
        return pendingFirst;
    }

    /**
     * A Peeled stepped into the well (docs/19, "A Peeled led into a Void Well becomes a First"): unless the village is
     * at its ceiling ({@code peeled.villageCap}), a full First steps out {@code peeled.stepOutTicks} later. True if
     * one is coming.
     */
    public boolean peeledSteppedIn(ServerLevel level) {
        settle(level);
        if (headcount(level) >= EndOverhaulConfig.peeledVillageCap()) return false;
        if (pendingFirst == 0) stepOutAt = level.getGameTime() + EndOverhaulConfig.peeledStepOutTicks();
        pendingFirst++;
        setChanged();
        if (EndOverhaulConfig.peeledStepOutTicks() == 0) stepOut(level);
        return true;
    }

    /**
     * The First the Peeled became steps out: it rises out of a well block with the First's arrival (as a census
     * First does), else stands beside the well, and joins the village the way a restored Hollow does: counted, kept,
     * and given the role the village needs next, never Elder. Nothing comes out of a village that has since reached
     * its ceiling, or emptied. Null if none came out (no room yet: it tries again in a second).
     */
    @javax.annotation.Nullable
    public TheFirst stepOut(ServerLevel level) {
        if (pendingFirst <= 0) return null;
        // Just loaded (a save, or the player back from away): the block can tick before the village's First are in,
        // and an empty-looking village would drop the First still to come. Wait for them as the census does.
        if (first(level).isEmpty() && !surroundingsLoaded(level)) {
            stepOutAt = level.getGameTime() + 20;
            return null;
        }
        pendingFirst--;
        setChanged();
        if (hidden(level.getGameTime()) || first(level).isEmpty() || headcount(level) >= EndOverhaulConfig.peeledVillageCap()) {
            pendingFirst = 0; // the ceiling, or no village left to join: no one comes
            return null;
        }
        TheFirst f = arrive(level);
        if (f == null) {
            pendingFirst++;
            stepOutAt = level.getGameTime() + 20;
            return null;
        }
        if (pendingFirst > 0) stepOutAt = level.getGameTime() + EndOverhaulConfig.peeledStepOutTicks();
        return f;
    }

    /** One First out of the well for good: over a free well block if there is one, else on open ground beside it. */
    @javax.annotation.Nullable
    private TheFirst arrive(ServerLevel level) {
        int k = level.random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            int[] d = RING[(k + i) % 8];
            BlockPos at = worldPosition.offset(d[0], 0, d[1]);
            if (!level.getBlockState(at).is(ModFirst.VOID_WELL.get())) continue;
            TheFirst f = ModFirst.THE_FIRST.get().create(level);
            if (f == null) return null;
            f.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            if (level.noCollision(f)) return welcome(level, f);
        }
        int r = Math.max(2, EndOverhaulConfig.firstWellRadius() / 2);
        for (int d = 2; d <= r; d++)
            for (int dx = -d; dx <= d; dx++)
                for (int dz = -d; dz <= d; dz++) {
                    if (Math.abs(dx) != d && Math.abs(dz) != d) continue;
                    int x = worldPosition.getX() + dx, z = worldPosition.getZ() + dz;
                    int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (Math.abs(y - worldPosition.getY()) > 6) continue;
                    TheFirst f = ModFirst.THE_FIRST.get().create(level);
                    if (f == null) return null;
                    f.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
                    if (level.noCollision(f)) return welcome(level, f);
                }
        return null;
    }

    private TheFirst welcome(ServerLevel level, TheFirst f) {
        f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        assignRole(level, f, false); // the role its village needs next, but never Elder: no farming generous offerings
        join(level, f); // as a restored Hollow does: one more of them, counted and kept
        f.setPersistenceRequired();
        level.addFreshEntity(f);
        portal(level, f.position());
        f.playAction("phase_in");
        return f;
    }

    /** Once a second: refill, forget drainings, bring back those who left, drift toward a drainer. */
    public void update(ServerLevel sl) {
        WellHeartBlockEntity be = this;
        BlockPos pos = worldPosition;
        long now = sl.getGameTime();
        be.settle(sl);
        if (!be.full && now - be.drainedAt >= refillTicks(sl)) {
            be.full = true;
            VoidWellBlock.setFull(sl, pos, true);
            be.setChanged();
        }
        long memory = EndOverhaulConfig.wellDrainMemoryTicks();
        if (be.drains > 0 && now - be.lastDrainDecay >= memory) {
            long k = (now - be.lastDrainDecay) / memory;
            be.drains = (int) Math.max(0, be.drains - k);
            be.lastDrainDecay += k * memory;
            be.setChanged();
        } else if (be.drains == 0) be.lastDrainDecay = now;
        if (now % 200 == 0 && Level.END.equals(sl.dimension())) {
            // What they have made here: the starter cairns learnt once, and every few minutes what still stands.
            var cairns = io.github.rowena151.endoverhaul.first.Cairns.get(sl);
            if (sl.isAreaLoaded(pos, 10)) {
                cairns.seed(sl, pos);
                if (now % 1200 == 0) cairns.check(sl, pos);
            }
        }
        io.github.rowena151.endoverhaul.onlooker.CrystalBeds.tick(sl, pos);
        if (be.hidden(now) || now % 200 != 0) return;
        be.census(sl);
        be.promote(sl);
        be.mendGates(sl);
        io.github.rowena151.endoverhaul.first.WellAskOffer.dress(sl, be); // the Wellkeeper holds what the well asks today
        if (be.drains >= EndOverhaulConfig.wellInsistentDrains()) {
            Player p = sl.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, EndOverhaulConfig.firstWellRadius() * 2, true);
            if (p != null) for (TheFirst f : be.first(sl)) f.drift(p);
        }
    }

    /**
     * Counts the village once every entity around it is loaded: a stranger claiming this well is sent away, a member
     * nowhere to be found has left for good (led off, or died out of sight), and the village is filled up to its number
     * only after a shriek has emptied it or when it is new.
     */
    public void census(ServerLevel sl) {
        if (surroundingsLoaded(sl)) count(sl);
    }

    /** Whether every entity the village could have about its well is loaded. */
    private boolean surroundingsLoaded(ServerLevel sl) {
        int r = EndOverhaulConfig.firstWellRadius() * 3;
        net.minecraft.world.level.ChunkPos c = new net.minecraft.world.level.ChunkPos(worldPosition);
        int cr = (r >> 4) + 1;
        for (int dx = -cr; dx <= cr; dx++)
            for (int dz = -cr; dz <= cr; dz++)
                if (!sl.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(c.x + dx, c.z + dz))) return false;
        return true;
    }

    /** {@link #census} without waiting for the surroundings to load (tests, and the census itself once they have). */
    public void count(ServerLevel sl) {
        int r = EndOverhaulConfig.firstWellRadius() * 3;
        for (TheFirst f : sl.getEntitiesOfClass(TheFirst.class, new AABB(worldPosition).inflate(r), f -> worldPosition.equals(f.well()) && !members.contains(f.getUUID())))
            f.discard();
        int before = members.size();
        members.removeIf(id -> !(sl.getEntity(id) instanceof TheFirst f) || !f.isAlive());
        if (keeper != null && !members.contains(keeper)) keeperLost(sl.getGameTime());
        int left = before - members.size();
        if (left > 0) population = Math.max(0, population - left);
        // Once a sweep for the nearest free spot finds none, there is no room: the rest wait for the next census.
        for (int i = members.size(); i < population; i++)
            if (!spawnOne(sl)) break;
        setChanged();
    }

    /** On its first tick a village settles on how many First it has. */
    public void settle(ServerLevel level) {
        if (population >= 0) return;
        population = EndOverhaulConfig.villageMin() + level.random.nextInt(Math.max(1, EndOverhaulConfig.villageMax() - EndOverhaulConfig.villageMin() + 1));
        lastDrainDecay = level.getGameTime();
        setChanged();
    }

    /** Tests: as if {@code ticks} had passed since the last drain. */
    public void rewind(long ticks) {
        drainedAt -= ticks;
        lastDrainDecay -= ticks;
        quietUntil -= ticks;
    }

    /**
     * Spawns one First: it rises out of the well (the well is their portal), else, the well blocked, appears on a
     * random spot near it or the nearest free one; false if there was no room.
     */
    private boolean spawnOne(ServerLevel level) {
        int k = level.random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            int[] d = RING[(k + i) % 8];
            if (riseAt(level, worldPosition.offset(d[0], 0, d[1]))) return true;
        }
        return spawnNear(level);
    }

    private static final int[][] RING = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

    /** One of this well's First rising out of the well block at {@code at}, if there is room over it. */
    private boolean riseAt(ServerLevel level, BlockPos at) {
        if (!level.getBlockState(at).is(ModFirst.VOID_WELL.get())) return false;
        TheFirst f = ModFirst.THE_FIRST.get().create(level);
        if (f == null) return false;
        f.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        if (!level.noCollision(f)) return false;
        f.setWell(worldPosition);
        members.add(f.getUUID());
        f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.STRUCTURE, null);
        assignRole(level, f);
        level.addFreshEntity(f);
        portal(level, f.position());
        f.playAction("phase_in");
        return true;
    }

    /** A shaft of light stands over the well for a few seconds: it has answered. */
    public static void shine(ServerLevel level, BlockPos well) {
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.WELL_LIGHT.get(), well.getX() + 0.5, well.getY() + 0.9, well.getZ() + 0.5, 1, 0, 0, 0, 0);
    }

    /** The well as a portal: a First comes or goes through it at {@code at}. */
    public static void portal(ServerLevel level, Vec3 at) {
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), at.x, at.y + 0.6, at.z, 40, 0.35, 0.9, 0.35, 0.04);
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.3, at.z, 6, 0.3, 0.1, 0.3, 0.02);
        level.playSound(null, at.x, at.y, at.z, ModSounds.THE_FIRST_ARRIVE.get(), SoundSource.NEUTRAL, 0.8F, 0.8F);
    }

    /** {@code f} leaves through the well: it is gone from where it stood, with the well's sound and light. */
    public void leave(ServerLevel level, TheFirst f) {
        portal(level, f.position());
        portal(level, Vec3.atCenterOf(worldPosition));
        f.discard();
    }

    /** Spawns one First near the well, on a random spot or else the nearest free one; false if there was no room. */
    private boolean spawnNear(ServerLevel level) {
        int r = Math.max(2, EndOverhaulConfig.firstWellRadius() / 2);
        for (int tries = 0; tries < 12; tries++) {
            int x = worldPosition.getX() + level.random.nextInt(2 * r + 1) - r, z = worldPosition.getZ() + level.random.nextInt(2 * r + 1) - r;
            if (spawnAt(level, x, z)) return true;
        }
        // Twelve random spots all taken or off the island: the nearest free one, ring by ring, so the census always
        // makes up its number when there is room for it (before, a village could stay one short until the next census).
        // The sweep reaches config first.spawnSweep blocks at most, and a census stops at the first that finds nothing.
        int far = Math.min(r, EndOverhaulConfig.firstSpawnSweep());
        for (int d = 3; d <= far; d++)
            for (int dx = -d; dx <= d; dx++)
                for (int dz = -d; dz <= d; dz++)
                    if ((Math.abs(dx) == d || Math.abs(dz) == d) && spawnAt(level, worldPosition.getX() + dx, worldPosition.getZ() + dz)) return true;
        return false;
    }

    /** One of this village's First on the ground at column (x, z) near the well, if it fits there. */
    private boolean spawnAt(ServerLevel level, int x, int z) {
        if (Math.abs(x - worldPosition.getX()) <= 2 && Math.abs(z - worldPosition.getZ()) <= 2) return false; // not in the well
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() + 1 || Math.abs(y - worldPosition.getY()) > 6) return false;
        TheFirst f = ModFirst.THE_FIRST.get().create(level);
        if (f == null) return false;
        f.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
        if (!level.noCollision(f)) return false;
        f.setWell(worldPosition);
        members.add(f.getUUID());
        f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.STRUCTURE, null);
        assignRole(level, f);
        level.addFreshEntity(f);
        return true;
    }

    /** Whether the well refuses Bottles o' Enchanting now (one gave First Liquid less than the cooldown ago). */
    public boolean bottleCooling(long now) {
        if (supercharged(now)) return false;
        int cooldown = EndOverhaulConfig.firstBottleCooldown();
        // A Gatherer brings the well XP of its own: it rests half as long.
        if (level instanceof ServerLevel sl && hasRole(sl, io.github.rowena151.endoverhaul.first.FirstRole.GATHERER)) cooldown /= 2;
        return cooldown > 0 && bottleAnsweredAt >= 0 && now - bottleAnsweredAt < cooldown;
    }

    /** Until when a Peeled that stepped into the well keeps it supercharged (-1: never). */
    private long superchargedUntil = -1;
    /** Bottles the well still overflows with while supercharged. */
    private int overflow;

    /** A Peeled stepped in: the well fills at once and for a while overflows with First Liquid. */
    public void supercharge(ServerLevel level) {
        superchargedUntil = level.getGameTime() + EndOverhaulConfig.peeledSuperchargeTicks();
        overflow = EndOverhaulConfig.peeledOverflowBottles();
        shine(level, worldPosition);
        if (!full) {
            full = true;
            VoidWellBlock.setFull(level, worldPosition, true);
        }
        setChanged();
    }

    /**
     * Supercharged: until the window closes or its overflow is bottled, a bottle on the well neither empties it nor
     * counts as a draining, and Bottle o' Enchanting offerings are always taken.
     */
    public boolean supercharged(long now) {
        return superchargedUntil >= 0 && now < superchargedUntil && overflow > 0;
    }

    public int overflow() {
        return overflow;
    }

    // ---- the First's table (ticket A, 2026-12-19): small gifts, horns, notes, a jukebox, an Aberrant laid to rest, scales ----

    private long smallGiftAt = -1, hornAt = -1, noteAt = -1, jukeboxAt = -1, aberrantAt = -1, scaleDayStart = -1, lastMend = -1, fragmentAt = -1,
            fragmentDayStart = -1;
    private double hornValue, noteSway, jukeboxValue;
    private int scalesTaken, fragmentsTaken;
    /** Hoard Crystals and Shelf Crystal Clusters taken today (firstTable.hoardsPerDay, clustersPerDay). */
    private final io.github.rowena151.endoverhaul.first.DailyTally hoardsToday = new io.github.rowena151.endoverhaul.first.DailyTally(),
            clustersToday = new io.github.rowena151.endoverhaul.first.DailyTally();

    /** Whether the well takes one more Hoard Crystal today; counts it if so (XP farms can't pour First Liquid out without limit). */
    public boolean takeHoard(long now) {
        boolean ok = hoardsToday.take(now, io.github.rowena151.endoverhaul.config.FirstConfig.hoardsPerDay());
        if (ok) setChanged();
        return ok;
    }

    /** Whether the well takes one more Shelf Crystal Cluster today; counts it if so. */
    public boolean takeCluster(long now) {
        boolean ok = clustersToday.take(now, io.github.rowena151.endoverhaul.config.FirstConfig.clustersPerDay());
        if (ok) setChanged();
        return ok;
    }

    /** An Architectural Fragment was given back: the First are a little warmer for a while. */
    public void fragmentGiven(long now) {
        fragmentAt = now;
        setChanged();
    }

    /** Whether the well takes one more Architectural Fragment today; counts it if so. */
    public boolean takeFragment(long now) {
        int cap = io.github.rowena151.endoverhaul.config.FirstConfig.fragmentsPerDay();
        if (fragmentDayStart < 0 || now < fragmentDayStart || now - fragmentDayStart >= 24000L) {
            fragmentDayStart = now;
            fragmentsTaken = 0;
        }
        if (fragmentsTaken >= cap) return false;
        fragmentsTaken++;
        setChanged();
        return true;
    }

    /** A small End gift was taken: the First are warmer for a while. */
    public void smallGift(long now) {
        smallGiftAt = now;
        setChanged();
    }

    /** A goat horn worth {@code value} was heard: it replaces any earlier horn's sway. */
    public void hornHeard(long now, double value) {
        hornAt = now;
        hornValue = value;
        setChanged();
    }

    /** A note block played {@code note} near the well; returns the notes' sway now. */
    public double noteHeard(long now, int note) {
        boolean fresh = noteAt >= 0 && now - noteAt < io.github.rowena151.endoverhaul.config.FirstConfig.noteTicks();
        noteSway = io.github.rowena151.endoverhaul.first.WellMusic.addNote(noteSway, fresh, note, io.github.rowena151.endoverhaul.config.FirstConfig.noteStep(),
                io.github.rowena151.endoverhaul.config.FirstConfig.noteMax());
        noteAt = now;
        setChanged();
        return noteSway;
    }

    /** A jukebox near the well is playing (a pulse each second): {@code value} while it plays. */
    public void jukeboxHeard(long now, double value) {
        jukeboxAt = now;
        jukeboxValue = value;
        setChanged();
    }

    /** An Aberrant the First here saw was laid to rest by a player. */
    public void aberrantLaidToRest(long now) {
        aberrantAt = now;
        setChanged();
    }

    private static boolean within(long at, long now, long ticks) {
        return at >= 0 && now >= at && now - at < ticks;
    }

    /** What small gifts, horns, notes, a jukebox and an Aberrant laid to rest add to offerings at this well now. */
    public double tableGenerosity(long now) {
        double g = 0;
        if (within(smallGiftAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.smallGiftTicks())) g += io.github.rowena151.endoverhaul.config.FirstConfig.smallGiftGenerosity();
        if (within(fragmentAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.fragmentTicks())) g += io.github.rowena151.endoverhaul.config.FirstConfig.fragmentGenerosity();
        if (within(hornAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.hornTicks())) g += hornValue;
        if (within(noteAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.noteTicks())) g += noteSway;
        if (within(jukeboxAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.jukeboxLingerTicks())) g += jukeboxValue;
        if (within(aberrantAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.aberrantCreditTicks())) g += io.github.rowena151.endoverhaul.config.FirstConfig.aberrantGenerosity();
        if (within(askedAt, now, io.github.rowena151.endoverhaul.config.FirstConfig.askFavourTicks())) g += io.github.rowena151.endoverhaul.config.FirstConfig.askFavourGenerosity();
        return g;
    }

    // ---- the Wellkeeper asks (w6 ticket B): what each player has handed over toward today's ask ----

    /** The ask-day the counts below belong to (-1: none yet), and when an ask here was last answered (-1: never). */
    private long askDay = -1, askedAt = -1;
    /** How many of today's asked item each player has handed over, and who has answered it today. */
    private final java.util.Map<java.util.UUID, Integer> askGiven = new java.util.HashMap<>();
    private final java.util.Set<java.util.UUID> askAnswered = new java.util.HashSet<>();

    /** Moves the counts to ask-day {@code day}: a new day (or a clock set back) forgets yesterday's. */
    public void askDay(long day) {
        if (day == askDay) return;
        askDay = day;
        askGiven.clear();
        askAnswered.clear();
        setChanged();
    }

    public int askGiven(java.util.UUID player) {
        return askGiven.getOrDefault(player, 0);
    }

    public boolean askAnswered(java.util.UUID player) {
        return askAnswered.contains(player);
    }

    /** {@code player} handed over {@code n} more toward today's ask. */
    public void askGive(java.util.UUID player, int n) {
        askGiven.merge(player, n, Integer::sum);
        setChanged();
    }

    /** {@code player} answered today's ask: the well is warmer for {@code firstAsks.favourTicks}. */
    public void askAnswer(java.util.UUID player, long now) {
        askAnswered.add(player);
        askGiven.remove(player);
        askedAt = now;
        setChanged();
    }

    // ---- what the First here make of each player (2026-12-22) ----

    private final java.util.Map<java.util.UUID, io.github.rowena151.endoverhaul.first.Regard> regards = new java.util.HashMap<>();
    /** When each player was last greeted here (not saved). */
    private final java.util.Map<java.util.UUID, Long> greeted = new java.util.HashMap<>();

    private io.github.rowena151.endoverhaul.first.Regard regardOf(java.util.UUID player, long now) {
        regards.values().removeIf(r -> r.spent(now, io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardFade())); // the forgotten
        return regards.computeIfAbsent(player, k -> new io.github.rowena151.endoverhaul.first.Regard(0, now, now, 0));
    }

    /** How the First here hold {@code player} now. */
    public io.github.rowena151.endoverhaul.first.Regard.Tier regard(java.util.UUID player, long now) {
        var r = regards.get(player);
        if (r == null || !io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardOn()) return io.github.rowena151.endoverhaul.first.Regard.Tier.STRANGER;
        return io.github.rowena151.endoverhaul.first.Regard.tier(r.score(now, io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardFade()),
                io.github.rowena151.endoverhaul.config.FirstDaysConfig.wrongedAt(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.knownAt(),
                io.github.rowena151.endoverhaul.config.FirstDaysConfig.friendAt());
    }

    /** {@code by} (a player; anyone else is ignored) did the First here a kindness worth {@code worth}. */
    public void pleased(@javax.annotation.Nullable net.minecraft.world.entity.Entity by, long now, double worth) {
        if (!(by instanceof Player p) || worth <= 0) return;
        regardOf(p.getUUID(), now).please(now, worth, io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardPerDay(),
                io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardMax(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardFade());
        setChanged();
    }

    /** {@code p} harmed one of the First here. */
    public void wronged(Player p, long now, double worth) {
        if (worth <= 0) return;
        regardOf(p.getUUID(), now).wrong(now, worth, io.github.rowena151.endoverhaul.config.FirstDaysConfig.wrongedAt(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardMax(),
                io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardFade());
        setChanged();
    }

    /** Whether the First here would greet {@code player} now; only asks. */
    public boolean wouldGreet(java.util.UUID player, long now) {
        Long at = greeted.get(player);
        return at == null || at > now || now - at >= io.github.rowena151.endoverhaul.config.FirstDaysConfig.greetCooldownTicks();
    }

    /** Whether the First here greet {@code player} now; if so, not again for a while. */
    public boolean greets(java.util.UUID player, long now) {
        long every = io.github.rowena151.endoverhaul.config.FirstDaysConfig.greetCooldownTicks();
        greeted.values().removeIf(at -> now - at >= every || at > now);
        return greeted.putIfAbsent(player, now) == null;
    }

    /** Whether the well takes one more Dragon Scale today; counts it if so. */
    public boolean takeScale(long now) {
        int cap = io.github.rowena151.endoverhaul.config.FirstConfig.scalesPerDay();
        if (scaleDayStart < 0 || now < scaleDayStart || now - scaleDayStart >= 24000L) {
            scaleDayStart = now;
            scalesTaken = 0;
        }
        if (scalesTaken >= cap) return false;
        scalesTaken++;
        setChanged();
        return true;
    }

    /**
     * The First mend a worn Rift Gate half placed near their well (bestiary sphere 1, "passive repair"): every
     * {@code firstTable.gateMendTicks} (half with a Mender), one move of wear off each placed half within
     * {@code gateMendRadius}, while the well is heard (not quiet, not emptied by a shriek) and its First are about.
     * Returns how many halves were mended.
     */
    public int mendGates(ServerLevel level) {
        int every = io.github.rowena151.endoverhaul.config.FirstConfig.gateMendTicks();
        if (every <= 0) return 0;
        long now = level.getGameTime();
        List<TheFirst> fs = first(level);
        if (fs.isEmpty() || quiet(now) || hidden(now)) return 0;
        if (fs.stream().anyMatch(f -> f.role() == io.github.rowena151.endoverhaul.first.FirstRole.MENDER)) every = Math.max(1, every / 2);
        if (lastMend < 0 || now < lastMend) {
            lastMend = now;
            setChanged();
            return 0;
        }
        if (now - lastMend < every) return 0;
        lastMend = now;
        setChanged();
        return mendNow(level);
    }

    /** One step of mending, now (tests, and {@link #mendGates} when it is time). */
    public int mendNow(ServerLevel level) {
        int r = io.github.rowena151.endoverhaul.config.FirstConfig.gateMendRadius();
        String dim = level.dimension().location().toString();
        var server = level.getServer();
        var net = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server);
        List<int[]> todo = new java.util.ArrayList<>();
        List<java.util.UUID> ids = new java.util.ArrayList<>();
        for (var pair : net.pairs())
            for (int side = 0; side < 2; side++) {
                var h = pair.half(side);
                var at = h.placed();
                if (at == null || h.moves() <= 0 || !dim.equals(at.dimension())) continue;
                if (Math.abs(at.x() - worldPosition.getX()) > r || Math.abs(at.y() - worldPosition.getY()) > r || Math.abs(at.z() - worldPosition.getZ()) > r) continue;
                todo.add(new int[] {side, at.x(), at.y(), at.z()});
                ids.add(pair.id());
            }
        int mended = 0;
        for (int i = 0; i < todo.size(); i++) {
            java.util.UUID id = ids.get(i);
            int[] t = todo.get(i);
            Integer moves = io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> n.mendPlaced(id, t[0]));
            if (moves == null) continue;
            mended++;
            BlockPos at = new BlockPos(t[1], t[2], t[3]);
            BlockState s = level.getBlockState(at);
            if (s.hasProperty(RiftGateBlock.CRACKS))
                level.setBlock(at, s.setValue(RiftGateBlock.CRACKS, io.github.rowena151.endoverhaul.rift.RiftNetwork.crackStage(moves, EndOverhaulConfig.riftMoveLimit())), 3);
            Vec3 c = Vec3.atCenterOf(at);
            level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.6, c.z, 6, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), c.x, c.y, c.z, 12, 0.3, 0.4, 0.3, 0.02);
            level.playSound(null, at, ModSounds.WELL_ANSWER.get(), SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        return mended;
    }


    /** When a Bottled Void Mote was last released by the well (-1: never). */
    private long moteReleasedAt = -1;

    /** A mote was set free by the well: the First here are more receptive for a while. */
    public void moteReleased(long now) {
        moteReleasedAt = now;
        setChanged();
    }

    /** The receptivity a recent mote release adds to offerings at this well (0 when none). */
    public double moteGenerosity(long now) {
        return moteReleasedAt >= 0 && now - moteReleasedAt < EndOverhaulConfig.moteReceptiveTicks() ? EndOverhaulConfig.moteGenerosity() : 0;
    }

    /** A Bottle o' Enchanting was answered with First Liquid: the well takes no more for a while. */
    public void bottleAnswered(long now) {
        // A supercharged well's answer comes out of its overflow, so the window stays bounded.
        if (supercharged(now)) overflow--;
        bottleAnsweredAt = now;
        setChanged();
    }

    /** A glass bottle on the well: all of it, in one bottle. True if there was any. */
    public boolean drain(ServerLevel level) {
        if (!full) return false;
        long now = level.getGameTime();
        if (supercharged(now)) { // overflowing: the bottle fills and the well stays full
            overflow--;
            setChanged();
            return true;
        }
        full = false;
        drainedAt = now;
        drains++;
        lastDrainDecay = now;
        VoidWellBlock.setFull(level, worldPosition, false);
        // Drained again and again, the village becomes less: one leaves for good.
        if (drains >= EndOverhaulConfig.wellShrinkDrains() && population > 0) {
            population--;
            // Never the Wellkeeper while another could go.
            first(level).stream().min(java.util.Comparator.comparing(f -> f.getUUID().equals(keeper))).ifPresent(f -> {
                if (f.getUUID().equals(keeper)) keeper = null;
                members.remove(f.getUUID());
                leave(level, f); // back through the well, for good
            });
        }
        setChanged();
        return true;
    }

    /**
     * A player sank into the well and the liquid went with them (first.WellSink): the well is left dry and refills as
     * after a bottle, but the First don't count it as a draining unless {@code asDrain} (they travel the same way). An
     * overflowing well stays full. True if there was any.
     */
    public boolean carry(ServerLevel level, boolean asDrain) {
        if (asDrain) return drain(level);
        if (!full) return false;
        long now = level.getGameTime();
        if (supercharged(now)) {
            overflow--;
            setChanged();
            return true;
        }
        full = false;
        drainedAt = now;
        VoidWellBlock.setFull(level, worldPosition, false);
        setChanged();
        return true;
    }

    /** A First of this village died. */
    public void lost(java.util.UUID id) {
        if (members.remove(id) && population > 0) population--;
        if (id.equals(keeper)) keeperLost(level == null ? 0 : level.getGameTime());
        setChanged();
    }

    /** The Heart is gone: the well runs dry and its First belong nowhere. */
    public void abandon(ServerLevel level) {
        io.github.rowena151.endoverhaul.first.Cairns.get(level).forget(worldPosition);
        VoidWellBlock.setFull(level, worldPosition, false);
        for (TheFirst f : first(level)) f.setWell(null);
        members.clear();
        keeper = null;
    }

    /**
     * The well answers an attack: a warden-like pulse that darkens the attacker and phases them about 32 blocks away,
     * without harm, and the village's First are gone until the next day.
     */
    public void shriek(ServerLevel level, LivingEntity attacker) {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.playSound(null, worldPosition, ModSounds.WELL_PULSE.get(), SoundSource.BLOCKS, 2.0F, 1.0F);
        level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        attacker.addEffect(new MobEffectInstance(MobEffects.DARKNESS, EndOverhaulConfig.shriekDarknessTicks(), 0));
        double d = EndOverhaulConfig.shriekDistance();
        for (int i = 0; i < 16; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d;
            if (attacker.randomTeleport(x, c.y + level.random.nextInt(16) - 4, z, true)) break;
        }
        for (TheFirst f : first(level)) leave(level, f); // into the well, all of them
        members.clear(); // they come back, the same number, next day
        keeper = null; // and take their roles again
        long t = level.getServer().overworld().getDayTime() % 24000L;
        hiddenUntil = level.getGameTime() + (24000L - t);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Full", full);
        tag.putLong("DrainedAt", drainedAt);
        tag.putInt("Drains", drains);
        tag.putLong("DrainDecay", lastDrainDecay);
        tag.putInt("Population", population);
        tag.putLong("BottleAnsweredAt", bottleAnsweredAt);
        tag.putLong("MoteReleasedAt", moteReleasedAt);
        tag.putLong("SuperchargedUntil", superchargedUntil);
        tag.putInt("Overflow", overflow);
        tag.putInt("PendingFirst", pendingFirst);
        tag.putLong("StepOutAt", stepOutAt);
        tag.putLong("HiddenUntil", hiddenUntil);
        net.minecraft.nbt.ListTag ids = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : members) ids.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("Members", ids);
        tag.putDouble("Cloud", cloud);
        tag.putLong("CloudAt", cloudAt);
        if (keeper != null) tag.putUUID("Keeper", keeper);
        tag.putLong("QuietUntil", quietUntil);
        tag.putLong("Gathered", gathered);
        tag.putLong("WelcomedAt", welcomedAt);
        tag.putLong("RecoiledAt", recoiledAt);
        tag.putLong("SmallGiftAt", smallGiftAt);
        tag.putLong("HornAt", hornAt);
        tag.putDouble("HornValue", hornValue);
        tag.putLong("NoteAt", noteAt);
        tag.putDouble("NoteSway", noteSway);
        tag.putLong("JukeboxAt", jukeboxAt);
        tag.putDouble("JukeboxValue", jukeboxValue);
        tag.putLong("AberrantAt", aberrantAt);
        tag.putLong("ScaleDayStart", scaleDayStart);
        tag.putInt("ScalesTaken", scalesTaken);
        tag.putLong("FragmentAt", fragmentAt);
        tag.putLong("FragmentDayStart", fragmentDayStart);
        tag.putInt("FragmentsTaken", fragmentsTaken);
        tag.putLong("HoardDayStart", hoardsToday.start());
        tag.putInt("HoardsTaken", hoardsToday.taken());
        tag.putLong("ClusterDayStart", clustersToday.start());
        tag.putInt("ClustersTaken", clustersToday.taken());
        tag.putLong("LastMend", lastMend);
        tag.putLong("AskDay", askDay);
        tag.putLong("AskedAt", askedAt);
        net.minecraft.nbt.ListTag given = new net.minecraft.nbt.ListTag();
        askGiven.forEach((id, n) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Id", id);
            e.putInt("N", n);
            given.add(e);
        });
        tag.put("AskGiven", given);
        net.minecraft.nbt.ListTag answered = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : askAnswered) answered.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("AskAnswered", answered);
        net.minecraft.nbt.ListTag held = new net.minecraft.nbt.ListTag();
        regards.forEach((id, r) -> {
            if (level != null && r.spent(level.getGameTime(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.regardFade())) return;
            CompoundTag e = new CompoundTag();
            e.putUUID("Id", id);
            e.putDouble("Score", r.rawScore());
            e.putLong("At", r.at());
            e.putLong("DayStart", r.dayStart());
            e.putDouble("Gained", r.gainedToday());
            held.add(e);
        });
        tag.put("Regards", held);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        full = !tag.contains("Full") || tag.getBoolean("Full");
        drainedAt = tag.getLong("DrainedAt");
        drains = tag.getInt("Drains");
        lastDrainDecay = tag.getLong("DrainDecay");
        population = tag.contains("Population") ? tag.getInt("Population") : -1;
        bottleAnsweredAt = tag.contains("BottleAnsweredAt") ? tag.getLong("BottleAnsweredAt") : -1;
        moteReleasedAt = tag.contains("MoteReleasedAt") ? tag.getLong("MoteReleasedAt") : -1;
        superchargedUntil = tag.contains("SuperchargedUntil") ? tag.getLong("SuperchargedUntil") : -1;
        overflow = tag.getInt("Overflow");
        pendingFirst = tag.getInt("PendingFirst");
        stepOutAt = tag.getLong("StepOutAt");
        hiddenUntil = tag.getLong("HiddenUntil");
        members.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Members", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) members.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
        cloud = tag.contains("Cloud") ? tag.getDouble("Cloud") : -1;
        cloudAt = tag.getLong("CloudAt");
        keeper = tag.hasUUID("Keeper") ? tag.getUUID("Keeper") : null;
        quietUntil = tag.getLong("QuietUntil");
        gathered = tag.getLong("Gathered");
        welcomedAt = tag.contains("WelcomedAt") ? tag.getLong("WelcomedAt") : -1;
        recoiledAt = tag.contains("RecoiledAt") ? tag.getLong("RecoiledAt") : -1;
        smallGiftAt = tag.contains("SmallGiftAt") ? tag.getLong("SmallGiftAt") : -1;
        hornAt = tag.contains("HornAt") ? tag.getLong("HornAt") : -1;
        hornValue = tag.getDouble("HornValue");
        noteAt = tag.contains("NoteAt") ? tag.getLong("NoteAt") : -1;
        noteSway = tag.getDouble("NoteSway");
        jukeboxAt = tag.contains("JukeboxAt") ? tag.getLong("JukeboxAt") : -1;
        jukeboxValue = tag.getDouble("JukeboxValue");
        aberrantAt = tag.contains("AberrantAt") ? tag.getLong("AberrantAt") : -1;
        scaleDayStart = tag.contains("ScaleDayStart") ? tag.getLong("ScaleDayStart") : -1;
        scalesTaken = tag.getInt("ScalesTaken");
        fragmentAt = tag.contains("FragmentAt") ? tag.getLong("FragmentAt") : -1;
        fragmentDayStart = tag.contains("FragmentDayStart") ? tag.getLong("FragmentDayStart") : -1;
        fragmentsTaken = tag.getInt("FragmentsTaken");
        hoardsToday.load(tag.contains("HoardDayStart") ? tag.getLong("HoardDayStart") : -1, tag.getInt("HoardsTaken"));
        clustersToday.load(tag.contains("ClusterDayStart") ? tag.getLong("ClusterDayStart") : -1, tag.getInt("ClustersTaken"));
        lastMend = tag.contains("LastMend") ? tag.getLong("LastMend") : -1;
        askDay = tag.contains("AskDay") ? tag.getLong("AskDay") : -1;
        askedAt = tag.contains("AskedAt") ? tag.getLong("AskedAt") : -1;
        askGiven.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("AskGiven", net.minecraft.nbt.Tag.TAG_COMPOUND))
            if (t instanceof CompoundTag e && e.hasUUID("Id")) askGiven.put(e.getUUID("Id"), e.getInt("N"));
        regards.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Regards", net.minecraft.nbt.Tag.TAG_COMPOUND))
            if (t instanceof CompoundTag e && e.hasUUID("Id")) regards.put(e.getUUID("Id"),
                    new io.github.rowena151.endoverhaul.first.Regard(e.getDouble("Score"), e.getLong("At"), e.getLong("DayStart"), e.getDouble("Gained")));
        askAnswered.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("AskAnswered", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) askAnswered.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
    }

    /** The heart of the well at or around {@code pos} (a Void Well block or the heart itself), or null. */
    public static WellHeartBlockEntity near(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2)))
            if (level.getBlockEntity(p) instanceof WellHeartBlockEntity be) return be;
        return null;
    }
}
