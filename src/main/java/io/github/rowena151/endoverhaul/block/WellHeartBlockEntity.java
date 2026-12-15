package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
 * The heart of a First village (docs/07): it keeps the well's First Liquid (refilled over one day after a drain), the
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
    /** Whether the village's Brewers have been set by the well (once; a Brewer killed is not replaced). */
    private boolean brewersPlaced;
    /** Game time a Bottle o' Enchanting was last answered with First Liquid here (-1: never). */
    private long bottleAnsweredAt = -1;
    private int brewersSet, brewerTries;
    private long cloudAt;

    public WellHeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModFirst.WELL_HEART_ENTITY.get(), pos, state);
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

    /** A First come to this village from elsewhere (a Hollow restored at its well): one more of them, counted. */
    public void join(ServerLevel level, TheFirst f) {
        settle(level);
        if (!members.contains(f.getUUID())) population++;
        adopt(f);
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
        if (level instanceof ServerLevel sl && level.getGameTime() % 20 == 0) be.update(sl);
    }

    /** Once a second: refill, forget drainings, bring back those who left, drift toward a drainer. */
    public void update(ServerLevel sl) {
        WellHeartBlockEntity be = this;
        BlockPos pos = worldPosition;
        long now = sl.getGameTime();
        be.settle(sl);
        if (!be.full && now - be.drainedAt >= EndOverhaulConfig.wellRefillTicks()) {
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
        if (be.hidden(now) || now % 200 != 0) return;
        be.census(sl);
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
        int r = EndOverhaulConfig.firstWellRadius() * 3;
        net.minecraft.world.level.ChunkPos c = new net.minecraft.world.level.ChunkPos(worldPosition);
        int cr = (r >> 4) + 1;
        for (int dx = -cr; dx <= cr; dx++)
            for (int dz = -cr; dz <= cr; dz++)
                if (!sl.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(c.x + dx, c.z + dz))) return;
        count(sl);
    }

    /** {@link #census} without waiting for the surroundings to load (tests, and the census itself once they have). */
    public void count(ServerLevel sl) {
        int r = EndOverhaulConfig.firstWellRadius() * 3;
        for (TheFirst f : sl.getEntitiesOfClass(TheFirst.class, new AABB(worldPosition).inflate(r), f -> worldPosition.equals(f.well()) && !members.contains(f.getUUID())))
            f.discard();
        int before = members.size();
        members.removeIf(id -> !(sl.getEntity(id) instanceof TheFirst f) || !f.isAlive());
        int left = before - members.size();
        if (left > 0) population = Math.max(0, population - left);
        for (int i = members.size(); i < population; i++) spawnOne(sl);
        if (!brewersPlaced) {
            // Placed once; if the ground won't take them, tried again at the next few censuses, then given up.
            int placed = 0;
            for (int i = brewersSet; i < EndOverhaulConfig.brewerVillage(); i++) if (spawnBrewer(sl)) placed++;
            brewersSet += placed;
            brewerTries++;
            brewersPlaced = brewersSet >= EndOverhaulConfig.brewerVillage() || brewerTries >= 5;
        }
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
    }

    private void spawnOne(ServerLevel level) {
        int r = Math.max(2, EndOverhaulConfig.firstWellRadius() / 2);
        for (int tries = 0; tries < 12; tries++) {
            int x = worldPosition.getX() + level.random.nextInt(2 * r + 1) - r, z = worldPosition.getZ() + level.random.nextInt(2 * r + 1) - r;
            if (Math.abs(x - worldPosition.getX()) <= 2 && Math.abs(z - worldPosition.getZ()) <= 2) continue; // not in the well
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 1 || Math.abs(y - worldPosition.getY()) > 6) continue;
            TheFirst f = ModFirst.THE_FIRST.get().create(level);
            if (f == null) return;
            f.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
            if (!level.noCollision(f)) continue;
            f.setWell(worldPosition);
            members.add(f.getUUID());
            f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(f);
            return;
        }
    }

    /** Whether the well refuses Bottles o' Enchanting now (one gave First Liquid less than the cooldown ago). */
    public boolean bottleCooling(long now) {
        if (supercharged(now)) return false;
        int cooldown = EndOverhaulConfig.firstBottleCooldown();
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

    /** A Brewer by the well, kept like a pet. */
    private boolean spawnBrewer(ServerLevel level) {
        int r = Math.max(3, EndOverhaulConfig.firstWellRadius() / 2);
        for (int tries = 0; tries < 12; tries++) {
            int x = worldPosition.getX() + level.random.nextInt(2 * r + 1) - r, z = worldPosition.getZ() + level.random.nextInt(2 * r + 1) - r;
            if (Math.abs(x - worldPosition.getX()) <= 2 && Math.abs(z - worldPosition.getZ()) <= 2) continue; // not in the well
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 1 || Math.abs(y - worldPosition.getY()) > 6) continue;
            var b = io.github.rowena151.endoverhaul.registry.ModBrewer.END_BREWER.get().create(level);
            if (b == null) return false;
            b.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
            if (!level.noCollision(b)) continue;
            b.setPersistenceRequired();
            return level.addFreshEntity(b);
        }
        return false;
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
            first(level).stream().findFirst().ifPresent(f -> {
                f.phaseTo(f.getX(), f.getY(), f.getZ()); // the sound of going
                members.remove(f.getUUID());
                f.discard();
            });
        }
        setChanged();
        return true;
    }

    /** A First of this village died. */
    public void lost(java.util.UUID id) {
        if (members.remove(id) && population > 0) population--;
        setChanged();
    }

    /** The Heart is gone: the well runs dry and its First belong nowhere. */
    public void abandon(ServerLevel level) {
        VoidWellBlock.setFull(level, worldPosition, false);
        for (TheFirst f : first(level)) f.setWell(null);
        members.clear();
    }

    /**
     * The well answers an attack: a warden-like pulse that darkens the attacker and phases them about 32 blocks away,
     * without harm, and the village's First are gone until the next day.
     */
    public void shriek(ServerLevel level, LivingEntity attacker) {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.playSound(null, worldPosition, io.github.rowena151.endoverhaul.registry.ModSounds.WELL_PULSE.get(), SoundSource.BLOCKS, 2.0F, 1.0F);
        level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        attacker.addEffect(new MobEffectInstance(MobEffects.DARKNESS, EndOverhaulConfig.shriekDarknessTicks(), 0));
        double d = EndOverhaulConfig.shriekDistance();
        for (int i = 0; i < 16; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d;
            if (attacker.randomTeleport(x, c.y + level.random.nextInt(16) - 4, z, true)) break;
        }
        for (TheFirst f : first(level)) f.discard();
        members.clear(); // they come back, the same number, next day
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
        tag.putBoolean("BrewersPlaced", brewersPlaced);
        tag.putLong("BottleAnsweredAt", bottleAnsweredAt);
        tag.putLong("MoteReleasedAt", moteReleasedAt);
        tag.putLong("SuperchargedUntil", superchargedUntil);
        tag.putInt("Overflow", overflow);
        tag.putInt("BrewersSet", brewersSet);
        tag.putInt("BrewerTries", brewerTries);
        tag.putLong("HiddenUntil", hiddenUntil);
        net.minecraft.nbt.ListTag ids = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : members) ids.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("Members", ids);
        tag.putDouble("Cloud", cloud);
        tag.putLong("CloudAt", cloudAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        full = !tag.contains("Full") || tag.getBoolean("Full");
        drainedAt = tag.getLong("DrainedAt");
        drains = tag.getInt("Drains");
        lastDrainDecay = tag.getLong("DrainDecay");
        population = tag.contains("Population") ? tag.getInt("Population") : -1;
        brewersPlaced = tag.getBoolean("BrewersPlaced");
        bottleAnsweredAt = tag.contains("BottleAnsweredAt") ? tag.getLong("BottleAnsweredAt") : -1;
        moteReleasedAt = tag.contains("MoteReleasedAt") ? tag.getLong("MoteReleasedAt") : -1;
        superchargedUntil = tag.contains("SuperchargedUntil") ? tag.getLong("SuperchargedUntil") : -1;
        overflow = tag.getInt("Overflow");
        brewersSet = tag.getInt("BrewersSet");
        brewerTries = tag.getInt("BrewerTries");
        hiddenUntil = tag.getLong("HiddenUntil");
        members.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Members", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) members.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
        cloud = tag.contains("Cloud") ? tag.getDouble("Cloud") : -1;
        cloudAt = tag.getLong("CloudAt");
    }

    /** The heart of the well at or around {@code pos} (a Void Well block or the heart itself), or null. */
    public static WellHeartBlockEntity near(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2)))
            if (level.getBlockEntity(p) instanceof WellHeartBlockEntity be) return be;
        return null;
    }
}
