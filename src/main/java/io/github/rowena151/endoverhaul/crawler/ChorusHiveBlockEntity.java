package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChargedChorus;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.config.CommonGoodsConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A Chorus Nest's or Chorus Hive's Crawlers, kept as entity NBT like a beehive's bees (and in the same item component,
 * so Silk Touch carries them), plus what they brought home: how many of its deposits were fed on Stabilised Chorus,
 * and until when a breath cloud's passing makes its Crawlers fill faster. A crafted hive also keeps the one chorus
 * plant it tends, the type it is seeding it with and the progress of its Crawlers' weaves (a wild nest tends nothing).
 */
public class ChorusHiveBlockEntity extends BlockEntity {
    private static final List<String> IGNORED = List.of("Air", "ArmorDropChances", "ArmorItems", "Brain", "CanPickUpLoot", "DeathTime", "FallDistance",
            "FallFlying", "Fire", "HandDropChances", "HandItems", "HurtByTimestamp", "HurtTime", "LeftHanded", "Motion", "NoGravity", "OnGround",
            "PortalCooldown", "Pos", "Rotation", "Passengers", "leash", "UUID");

    private static final class Stay {
        final CompoundTag data;
        int ticks;
        final int min;

        Stay(CompoundTag data, int ticks, int min) {
            this.data = data;
            this.ticks = ticks;
            this.min = min;
        }
    }

    private final List<Stay> stored = new ArrayList<>();
    private int stableDeposits, unstableDeposits;
    private long boostUntil;
    /** Whether a Pinstone field covers the hive (checked once a second, not saved). */
    private boolean pinned;
    private long lastRegrow;
    /** A crafted hive's own plant (its lowest block): the only chorus its Crawlers weave. */
    @Nullable private BlockPos tendedRoot;
    private long lastTendScan = -1000L;
    /** The type its Crawlers seed that plant with (PLAIN: not settled yet). */
    private ChorusType seed = ChorusType.PLAIN;
    /** Feeds by its Crawlers since the last weave finished. */
    private int feedsSinceWeave;
    /** Weave progress (ticks) by block, kept when a weaver is interrupted so the next one carries on. */
    private final Map<BlockPos, Integer> weaves = new HashMap<>();

    public ChorusHiveBlockEntity(BlockPos pos, BlockState state) {
        super(ModCrawlers.HIVE_BE.get(), pos, state);
    }

    public boolean natural() {
        return getBlockState().getBlock() instanceof ChorusHiveBlock b && b.natural();
    }

    /** Whether it is a nest of the wild: not crafted, and not one a player moved. */
    public boolean wild() {
        return natural() && !Nests.kept(getBlockState());
    }

    public int occupants() {
        return stored.size();
    }

    public boolean hasRoom() {
        return stored.size() < EndOverhaulConfig.crawlerHiveCapacity();
    }

    /** Keeps the block's {@code crawlers} look in step with who is inside. Returns whether it changed. */
    private boolean syncLook() {
        if (level == null || level.isClientSide) return false;
        BlockState s = getBlockState();
        if (!s.hasProperty(ChorusHiveBlock.CRAWLERS)) return false;
        BlockState want = ChorusHiveBlock.withCrawlers(s, stored.size());
        if (want == s) return false;
        level.setBlock(worldPosition, want, Block.UPDATE_ALL);
        return true;
    }

    /** Crawlers that call this hive home: those inside and those out (loaded) whose hive is this one. */
    public int claimed(ServerLevel level) {
        BlockPos at = worldPosition;
        return stored.size() + level.getEntitiesOfClass(ChorusCrawler.class, new AABB(at).inflate(48), c -> at.equals(c.hive())).size();
    }

    public int unstableDeposits() {
        return unstableDeposits;
    }

    public int stableDeposits() {
        return stableDeposits;
    }

    public boolean boosted() {
        return level != null && level.getGameTime() < boostUntil;
    }

    /** For tests: as if a breath cloud had just passed over. */
    public void boost() {
        if (level != null) boostUntil = level.getGameTime() + EndOverhaulConfig.crawlerBoostTicks();
    }

    /** A fresh Crawler for a nest (world gen and the nest's slow renewal): only its id, no entity is made. */
    public void storeNew(int ticksInHive) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(ModCrawlers.CHORUS_CRAWLER.get()).toString());
        stored.add(new Stay(tag, ticksInHive, EndOverhaulConfig.crawlerRestTicks()));
        syncLook();
        setChanged();
    }

    /** Takes a Crawler in: it deposits its load (raising the fill level) and rests. False if there's no room. */
    public boolean enter(ChorusCrawler c) {
        if (!hasRoom() || level == null) return false;
        if (!c.cut().isEmpty()) {
            stow(c.cut());
            c.carry(ItemStack.EMPTY);
        } else if (c.isFull()) {
            deposit(c.loadType());
            c.emptyLoad();
        }
        c.stopRiding();
        c.ejectPassengers();
        CompoundTag tag = new CompoundTag();
        c.save(tag);
        IGNORED.forEach(tag::remove);
        stored.add(new Stay(tag, 0, EndOverhaulConfig.crawlerRestTicks()));
        level.playSound(null, worldPosition, ModSounds.VOID_SLIP.get(), SoundSource.BLOCKS, 0.25F, 1.4F);
        c.discard();
        syncLook();
        setChanged();
        return true;
    }

    /** One Crawler's load into the hive (public for tests). */
    public void deposit(ChorusType fed) {
        BlockState s = getBlockState();
        int fill = s.getValue(ChorusHiveBlock.FILL);
        if (fill >= EndOverhaulConfig.crawlerFillLevels()) {
            // Already at the top (fillLevels may have been lowered since): make sure it shows full.
            if (!s.getValue(ChorusHiveBlock.FULL)) level.setBlock(worldPosition, ChorusHiveBlock.withFill(s, fill), Block.UPDATE_ALL);
            return;
        }
        if (fed == ChorusType.STABLE) stableDeposits++;
        if (fed == ChorusType.UNSTABLE) unstableDeposits++;
        level.setBlock(worldPosition, ChorusHiveBlock.withFill(s, fill + 1), Block.UPDATE_ALL);
    }

    /** Sheared: empties the fill. Returns the type of the haul: what most deposits were fed on, else plain. */
    public ChorusType harvest() {
        int fill = getBlockState().getValue(ChorusHiveBlock.FILL);
        ChorusType haul = stableDeposits * 2 > fill ? ChorusType.STABLE : unstableDeposits * 2 > fill ? ChorusType.UNSTABLE : ChorusType.PLAIN;
        stableDeposits = unstableDeposits = 0;
        level.setBlock(worldPosition, ChorusHiveBlock.withFill(getBlockState(), 0), Block.UPDATE_ALL);
        setChanged();
        return haul;
    }

    // ---- stalks its Crawlers cut ----

    /** Stalks in reach, as of the last look. */
    private final List<BlockPos> stalks = new ArrayList<>();
    private long lastStalkScan = -100000L;
    /** Stalks a Crawler could not get to, and until when they are left alone. */
    private final Map<BlockPos, Long> outOfReach = new HashMap<>();

    /** A stalk within {@code crawler.tendRange} of this crafted hive to cut, or null. Each is given out once a look, so two Crawlers don't go for the same. */
    @Nullable
    public BlockPos stalk(ServerLevel level) {
        int every = MobUsesConfig.hiveCutTicks(), r = EndOverhaulConfig.crawlerTendRange(), h = MobUsesConfig.hiveCutHeight();
        if (natural() || every <= 0) return null;
        long now = level.getGameTime();
        if (now - lastStalkScan >= every) {
            lastStalkScan = now;
            stalks.clear();
            outOfReach.values().removeIf(until -> until <= now);
            if (level.hasChunksAt(worldPosition.offset(-r, 0, -r), worldPosition.offset(r, 0, r)))
                for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-r, -h, -r), worldPosition.offset(r, h, r)))
                    if (Tending.cuttable(level, q) && !outOfReach.containsKey(q) && Tending.besideStalk(level, q, worldPosition.getCenter()) != null) stalks.add(q.immutable());
        }
        while (!stalks.isEmpty()) {
            BlockPos p = stalks.remove(level.random.nextInt(stalks.size()));
            if (level.isLoaded(p) && Tending.cuttable(level, p)) return p;
        }
        return null;
    }

    /** A Crawler gave up on the stalk at {@code pos}: none tries it for a minute. */
    public void outOfReach(BlockPos pos) {
        if (level != null) outOfReach.put(pos.immutable(), level.getGameTime() + 1200);
    }

    /** What one of its Crawlers cut goes into a container that touches the hive (the one under it first), or falls by the hive. Public for tests. */
    public void stow(ItemStack cut) {
        if (level == null) return;
        ItemStack left = cut.copy();
        for (Direction d : Direction.values()) {
            BlockPos p = worldPosition.relative(d);
            IItemHandler into = level.isLoaded(p) ? level.getCapability(Capabilities.ItemHandler.BLOCK, p, d.getOpposite()) : null;
            if (into != null) left = ItemHandlerHelper.insertItemStacked(into, left, false);
            if (left.isEmpty()) return;
        }
        Block.popResource(level, worldPosition.above(), left);
    }

    // ---- the plant a crafted hive tends, and its weaves ----

    /**
     * The root of the one plant this crafted hive tends: kept while it stands, else the nearest chorus plant of any
     * type whose root lies within {@code crawler.tendRange}. Null for a wild nest, or with no plant in reach.
     * Looks for a new one at most once every 5 s.
     */
    @Nullable
    public BlockPos tendedRoot(ServerLevel level) {
        if (natural()) return null;
        if (tendedRoot != null && level.isLoaded(tendedRoot)) {
            if (Tending.isChorus(level.getBlockState(tendedRoot))) return tendedRoot;
        }
        long now = level.getGameTime();
        if (tendedRoot != null && !level.isLoaded(tendedRoot)) return null;
        if (now - lastTendScan < 100) return null;
        lastTendScan = now;
        tendedRoot = null;
        seed = ChorusType.PLAIN;
        int r = EndOverhaulConfig.crawlerTendRange();
        double best = Double.MAX_VALUE;
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-r, -r, -r), worldPosition.offset(r, r, r))) {
            if (!level.isLoaded(q)) continue;
            if (seen.contains(q) || !Tending.isChorus(level.getBlockState(q))) continue;
            List<BlockPos> plant = Tending.plant(level, q.immutable(), 512);
            seen.addAll(plant);
            BlockPos root = Tending.root(plant);
            if (!root.closerThan(worldPosition, r + 0.5)) continue;
            double d = root.distSqr(worldPosition);
            if (d < best) {
                best = d;
                tendedRoot = root.immutable();
            }
        }
        setChanged();
        return tendedRoot;
    }

    /** For tests and the info pages: tend this plant (its root). */
    public void tend(BlockPos root) {
        tendedRoot = root.immutable();
        seed = ChorusType.PLAIN;
        setChanged();
    }

    /**
     * The type its Crawlers seed the tended {@code plant} with. A plant already part stable or unstable goes on as it is.
     * Else, as bees carry pollen, the kind of the stable or unstable chorus growing nearest the plant's root within
     * {@code crawler.tendRange}; with neither there, a roll ({@code crawler.seedUnstableChance}). Settled once per plant
     * and saved. Public for tests.
     */
    public ChorusType seed(ServerLevel level, List<BlockPos> plant) {
        BlockPos root = Tending.root(plant);
        ChorusType own = ChorusType.of(level.getBlockState(root));
        if (own != null && own != ChorusType.PLAIN) return own;
        if (seed != ChorusType.PLAIN) return seed;
        int r = EndOverhaulConfig.crawlerTendRange();
        double best = Double.MAX_VALUE;
        java.util.Set<BlockPos> mine = new java.util.HashSet<>(plant);
        for (BlockPos q : BlockPos.betweenClosed(root.offset(-r, -r, -r), root.offset(r, r, r))) {
            double d = q.distSqr(root);
            if (d >= best || !level.isLoaded(q) || mine.contains(q)) continue;
            ChorusType t = ChorusType.of(level.getBlockState(q));
            if (t == null || t == ChorusType.PLAIN) continue;
            best = d;
            seed = t;
        }
        if (seed == ChorusType.PLAIN) seed = level.random.nextDouble() < EndOverhaulConfig.crawlerSeedUnstableChance() ? ChorusType.UNSTABLE : ChorusType.STABLE;
        setChanged();
        return seed;
    }

    /** Blocks its Crawlers could not get to: left until everything else is woven. Not saved. */
    private final java.util.Set<BlockPos> weavesOutOfReach = new java.util.HashSet<>();

    public void weaveOutOfReach(BlockPos pos) {
        weavesOutOfReach.add(pos.immutable());
    }

    /** The one Crawler weaving now (by entity id) and until when its claim holds unless renewed. Not saved. */
    private int weaver = -1;
    private long weaverUntil;

    /** Claims (or renews) the hive's weave for Crawler {@code id}: one weaves at a time. False if another holds it. */
    public boolean claimWeave(ServerLevel level, int id) {
        long now = level.getGameTime();
        if (weaver != id && weaver != -1 && now < weaverUntil) return false;
        weaver = id;
        weaverUntil = now + 40;
        return true;
    }

    public void releaseWeave(int id) {
        if (weaver == id) weaver = -1;
    }

    /** One feed by one of its Crawlers, toward the next weave. */
    public void countFeed() {
        feedsSinceWeave++;
        setChanged();
    }

    /** Whether its Crawlers have fed enough since the last weave (or eaten a husk) to weave again. */
    public boolean weaveDue() {
        return !natural() && (husked || feedsSinceWeave >= EndOverhaulConfig.crawlerFeedsToWeave());
    }

    /** A Crawler ate a Vaulter Husk: the next weave is due and goes {@code commonGoods.huskWeaveSpeed} times as fast. */
    private boolean husked;

    /** How many times faster the weave now due goes. */
    public int weaveSpeed() {
        return husked ? Math.max(1, CommonGoodsConfig.huskWeaveSpeed()) : 1;
    }

    /** Public for the Crawler that ate it, and tests. */
    public void huskEaten() {
        husked = true;
        setChanged();
    }

    /**
     * A husk held out to this crafted hive: one of its Crawlers comes out (or back, if none is in) and takes it. Refused
     * with no chorus in reach to weave, while another husk is still being eaten or worked off, or with nobody home or near.
     *
     * @return null once a Crawler has it, else which of these it is: chorus, busy or nobody
     */
    @Nullable
    public String feedHusk(ServerLevel level, ItemStack husk) {
        if (natural()) return "nobody";
        if (husked) return "busy";
        if (weaveTarget(level) == null) return "chorus";
        List<ChorusCrawler> out = level.getEntitiesOfClass(ChorusCrawler.class, new AABB(worldPosition).inflate(48), c -> worldPosition.equals(c.hive()));
        if (out.stream().anyMatch(ChorusCrawler::hasHusk)) return "busy";
        double call = io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskCallRange();
        ChorusCrawler eater = null;
        for (Stay s : stored) {
            if (s.data.getInt("Age") < 0) continue; // a nymph
            eater = release(s, false);
            if (eater == null) break; // walled in
            stored.remove(s);
            syncLook();
            setChanged();
            break;
        }
        if (eater == null) eater = out.stream().filter(c -> c.takesHusk() && c.distanceToSqr(worldPosition.getCenter()) < call * call)
                .min(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(worldPosition.getCenter()))).orElse(null);
        if (eater == null) return "nobody";
        eater.carry(husk);
        return null;
    }

    /**
     * The block its Crawlers weave next: the lowest plain block of the plant it tends, to turn; once none is left, a
     * ripe bud to charge. A block with weave progress is finished first, one no Crawler could get to comes last. Null if none.
     */
    @Nullable
    public BlockPos weaveTarget(ServerLevel level) {
        BlockPos root = tendedRoot(level);
        if (root == null) return null;
        List<BlockPos> plant = Tending.plant(level, root, 512);
        BlockPos next = weaveTarget(level, plant.stream().filter(p -> !weavesOutOfReach.contains(p)).toList());
        if (next != null || weavesOutOfReach.isEmpty()) return next;
        weavesOutOfReach.clear(); // only those are left: try them again
        return weaveTarget(level, plant);
    }

    @Nullable
    private BlockPos weaveTarget(ServerLevel level, List<BlockPos> plant) {
        for (BlockPos p : plant) if (weaves.containsKey(p) && Tending.weavable(level.getBlockState(p))) return p;
        BlockPos plain = Tending.nextToTurn(level, plant);
        if (plain != null) return plain;
        for (BlockPos p : plant) if (ChargedChorus.chargeable(level.getBlockState(p))) return p;
        return null;
    }

    public int weaveProgress(BlockPos pos) {
        return weaves.getOrDefault(pos, 0);
    }

    /**
     * Adds {@code ticks} of weaving to {@code pos} (a plain block or ripe bud of the tended plant). Once it reaches
     * {@code crawler.weaveTicks} the block turns to the seeded type, or the bud is charged, and the count of feeds starts over.
     * Returns whether the weave finished.
     */
    public boolean weave(ServerLevel level, BlockPos pos, int ticks) {
        if (!Tending.weavable(level.getBlockState(pos))) {
            weaves.remove(pos);
            return false;
        }
        int done = weaves.getOrDefault(pos, 0) + ticks;
        setChanged();
        if (done < EndOverhaulConfig.crawlerWeaveTicks()) {
            weaves.put(pos.immutable(), done);
            return false;
        }
        weaves.remove(pos);
        feedsSinceWeave = 0;
        husked = false;
        Tending.tend(level, pos);
        if (Tending.isPlain(level.getBlockState(pos))) return Tending.turn(level, pos, seed(level, Tending.plant(level, pos, 512)));
        return Tending.charge(level, pos);
    }

    /** Lets every Crawler out at once; {@code scatter} sends them off for a while ({@code crawler.scatterTicks}). */
    public List<ChorusCrawler> releaseAll(boolean scatter, boolean forget) {
        List<ChorusCrawler> out = new ArrayList<>();
        Iterator<Stay> it = stored.iterator();
        while (it.hasNext()) {
            ChorusCrawler c = release(it.next(), true);
            if (c == null) continue;
            it.remove();
            if (scatter) c.scatter();
            if (forget) c.forgetHive();
            out.add(c);
        }
        if (!out.isEmpty()) {
            syncLook();
            setChanged();
        }
        return out;
    }

    /** Whether a lit campfire under it keeps its Crawlers calm (as with bees). */
    public boolean calmed() {
        return level != null && CampfireBlock.isSmokeyPos(level, worldPosition);
    }

    @Nullable
    private ChorusCrawler release(Stay stay, boolean force) {
        if (!(level instanceof ServerLevel sl)) return null;
        BlockPos out = null;
        for (Direction d : Direction.values()) {
            BlockPos q = worldPosition.relative(d);
            if (sl.getBlockState(q).getCollisionShape(sl, q).isEmpty() && sl.getFluidState(q).isEmpty()) {
                out = q;
                if (d.getAxis().isHorizontal()) break;
            }
        }
        if (out == null && !force) return null;
        if (out == null) out = worldPosition.above();
        CompoundTag tag = stay.data.copy();
        IGNORED.forEach(tag::remove);
        Entity e = EntityType.loadEntityRecursive(tag, sl, x -> x);
        if (!(e instanceof ChorusCrawler c)) {
            if (e != null) EndOverhaul.LOGGER.debug("A chorus hive at {} held a {}, dropped", worldPosition, e.getType());
            return null;
        }
        c.setHive(worldPosition, !natural());
        if (!wild()) c.setPersistenceRequired(); // somebody's: kept while it is out, and if its hive is broken
        if (c.isBaby()) c.setAge(Math.min(0, c.getAge() + stay.ticks));
        c.moveTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5, sl.random.nextFloat() * 360F, 0F);
        sl.addFreshEntity(c);
        sl.playSound(null, worldPosition, ModSounds.VOID_SLIP.get(), SoundSource.BLOCKS, 0.25F, 1.4F);
        return c;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChorusHiveBlockEntity hive) {
        if (!(level instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        // In a Pinstone field (docs/19) a hive works at half speed (pinstone.hiveSlowdown): it skips the other ticks.
        if ((now + pos.asLong()) % 20 == 0) hive.pinned = io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(sl, net.minecraft.world.phys.Vec3.atCenterOf(pos));
        if (hive.pinned && now % EndOverhaulConfig.pinstoneHiveSlowdown() != 0) return;
        boolean natural = hive.natural();
        // A nest's Crawlers come out only while someone is near to see them.
        boolean watched = !natural || sl.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                EndOverhaulConfig.crawlerNestPlayerRange(), false) != null;
        boolean changed = false;
        Iterator<Stay> it = hive.stored.iterator();
        while (it.hasNext()) {
            Stay s = it.next();
            s.ticks++;
            if (s.ticks > s.min && watched && hive.release(s, false) != null) {
                it.remove();
                changed = true;
            }
        }
        if ((now + pos.asLong()) % 40 == 0) {
            // A Breath Grazer or a breath cloud drifting over the hive.
            int boost = EndOverhaulConfig.crawlerBoostTicks();
            if (boost > 0 && Breath.breathed(sl, pos, 4)) {
                hive.boostUntil = now + boost;
                changed = true;
            }
            // One of the First close by: the Crawlers abandon it.
            int fr = EndOverhaulConfig.crawlerFirstRange();
            if (fr > 0 && !hive.stored.isEmpty() && !sl.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.TheFirst.class,
                    new AABB(pos).inflate(fr)).isEmpty()) {
                hive.releaseAll(true, true);
            }
        }
        if (hive.wild() && hive.regrow(sl, now)) changed = true;
        // Also covers a nest from world gen or set down from an item, whose Crawlers arrived without a level to tell.
        hive.syncLook();
        if (changed) hive.setChanged();
    }

    /**
     * A wild nest slowly renews its colony: one Crawler every {@code crawler.nestRegrowTicks} while fewer than
     * {@code nestCrawlersMin} (and the capacity) call it home, counting those out feeding. Public for tests, which pass
     * their own {@code now}. Returns whether anything changed.
     */
    public boolean regrow(ServerLevel level, long now) {
        if (now - lastRegrow <= EndOverhaulConfig.crawlerNestRegrowTicks()) return false;
        int cap = Math.min(EndOverhaulConfig.crawlerNestMin(), EndOverhaulConfig.crawlerHiveCapacity());
        if (stored.size() >= cap) return false;
        if (claimed(level) >= cap) {
            // Its Crawlers are out feeding: wait another round before counting again.
            lastRegrow = now;
            return true;
        }
        if (lastRegrow != 0) storeNew(0);
        lastRegrow = now;
        return true;
    }

    private List<BeehiveBlockEntity.Occupant> asOccupants() {
        return stored.stream().map(s -> new BeehiveBlockEntity.Occupant(CustomData.of(s.data), s.ticks, s.min)).toList();
    }

    private void fromOccupants(List<BeehiveBlockEntity.Occupant> list) {
        stored.clear();
        for (BeehiveBlockEntity.Occupant o : list) stored.add(new Stay(o.entityData().copyTag(), o.ticksInHive(), o.minTicksInHive()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored.clear();
        if (tag.contains("crawlers")) BeehiveBlockEntity.Occupant.LIST_CODEC.parse(NbtOps.INSTANCE, tag.get("crawlers"))
                .resultOrPartial(err -> EndOverhaul.LOGGER.error("Bad chorus hive crawlers: {}", err)).ifPresent(this::fromOccupants);
        stableDeposits = tag.getInt("StableDeposits");
        unstableDeposits = tag.getInt("UnstableDeposits");
        boostUntil = tag.getLong("BoostUntil");
        lastRegrow = tag.getLong("LastRegrow");
        tendedRoot = tag.contains("TendedRoot") ? BlockPos.of(tag.getLong("TendedRoot")) : null;
        seed = switch (tag.getString("Seed")) {
            case "stable" -> ChorusType.STABLE;
            case "unstable" -> ChorusType.UNSTABLE;
            default -> ChorusType.PLAIN;
        };
        feedsSinceWeave = tag.getInt("FeedsSinceWeave");
        husked = tag.getBoolean("Husked");
        weaves.clear();
        long[] w = tag.getLongArray("Weaves");
        for (int i = 0; i + 1 < w.length; i += 2) weaves.put(BlockPos.of(w[i]), (int) w[i + 1]);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("crawlers", BeehiveBlockEntity.Occupant.LIST_CODEC.encodeStart(NbtOps.INSTANCE, asOccupants()).getOrThrow());
        tag.putInt("StableDeposits", stableDeposits);
        tag.putInt("UnstableDeposits", unstableDeposits);
        tag.putLong("BoostUntil", boostUntil);
        tag.putLong("LastRegrow", lastRegrow);
        if (tendedRoot != null) tag.putLong("TendedRoot", tendedRoot.asLong());
        tag.putString("Seed", seed.id());
        tag.putInt("FeedsSinceWeave", feedsSinceWeave);
        if (husked) tag.putBoolean("Husked", true);
        if (!weaves.isEmpty()) {
            long[] w = new long[weaves.size() * 2];
            int i = 0;
            for (Map.Entry<BlockPos, Integer> e : weaves.entrySet()) {
                w[i++] = e.getKey().asLong();
                w[i++] = e.getValue();
            }
            tag.putLongArray("Weaves", w);
        }
    }

    // Silk Touch carries the Crawlers in the item, as a bee nest carries its bees, and the count of Stabilised deposits with the fill.
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput in) {
        super.applyImplicitComponents(in);
        fromOccupants(in.getOrDefault(DataComponents.BEES, List.of()));
        stableDeposits = in.getOrDefault(ModCrawlers.STABLE_DEPOSITS.get(), 0);
        unstableDeposits = in.getOrDefault(ModCrawlers.UNSTABLE_DEPOSITS.get(), 0);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.BEES, asOccupants());
        if (stableDeposits > 0) components.set(ModCrawlers.STABLE_DEPOSITS.get(), stableDeposits);
        if (unstableDeposits > 0) components.set(ModCrawlers.UNSTABLE_DEPOSITS.get(), unstableDeposits);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("crawlers");
        tag.remove("StableDeposits");
        tag.remove("UnstableDeposits");
    }
}
