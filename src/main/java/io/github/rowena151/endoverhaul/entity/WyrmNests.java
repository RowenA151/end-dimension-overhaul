package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.FamilyConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where Wyrms nest (bestiary: "lays an egg in the crown of a large chorus tree when two Wyrms share a grove in an old
 * domain; no player breeding"). A large tree is told by its trunk: the top of a column of Chorus Pith standing on the
 * amethyst roof of its geode core, with the geode's hollow under that. The level remembers when each tree last took an
 * egg (per-tree cooldown, and a cap on recent nests in an area).
 */
public final class WyrmNests extends SavedData {
    public static final String NAME = "endoverhaul_wyrm_nests";

    /** Crown position (the trunk's top) to the game time an egg was last laid there. */
    private final Map<Long, Long> laid = new HashMap<>();
    /** Whether nests older than a cooldown have been dropped since this was loaded (load has no game time to hand). */
    private boolean pruned;

    public static WyrmNests get(ServerLevel level) {
        WyrmNests n = level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(WyrmNests::new, WyrmNests::load), NAME);
        if (!n.pruned) {
            n.pruned = true;
            n.prune(level.getGameTime());
        }
        return n;
    }

    // ---- the old living domain ----

    /**
     * Whether {@code pos} lies in an old living domain: an active domain that has stood {@code wyrmEggs.oldDomainDays}
     * (since the world began, or since its resummon). The superflat game-test world has no domains: there a Heart's
     * zone stands in for one, so tests can reach the rule.
     */
    public static boolean oldLivingDomain(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Level.END) {
            io.github.rowena151.endoverhaul.lattice.Domain c = Domains.activeAt(level, pos.getX() + 0.5, pos.getZ() + 0.5);
            if (c == null) return false;
            DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c);
            long now = level.getGameTime();
            long age = entry == null || entry.stateSince() == entry.firstSeen() ? now : now - entry.stateSince();
            return age >= EndOverhaulConfig.wyrmEggDomainDays() * 24000L;
        }
        return level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer && Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos));
    }

    // ---- large chorus trees ----

    /** Whether {@code top} is the top of a large chorus tree's trunk: Pith, no Pith above, a Pith column down onto the amethyst core. */
    public static boolean isCrown(BlockGetter level, BlockPos top) {
        if (!pith(level.getBlockState(top)) || pith(level.getBlockState(top.above()))) return false;
        BlockPos.MutableBlockPos p = top.mutable();
        int n = 0, max = Math.max(EndOverhaulConfig.treeHeightMax(), io.github.rowena151.endoverhaul.config.GroveConfig.elderHeightMax()) + 2; // an Elder Pith is taller
        while (n <= max && pith(level.getBlockState(p))) {
            n++;
            p.move(Direction.DOWN);
        }
        if (n < EndOverhaulConfig.wyrmEggMinTrunk() || !level.getBlockState(p).is(Blocks.AMETHYST_BLOCK)) return false;
        // The core's roof, over its hollow (or the cluster on its floor): the geode's wall columns are amethyst all the way down.
        BlockState under = level.getBlockState(p.move(Direction.DOWN));
        return under.isAir() || under.is(Blocks.AMETHYST_CLUSTER);
    }

    /** Whether the crown at {@code top} is an Elder Pith's: its trunk runs deeper than any plain great tree's could. */
    public static boolean isElderCrown(BlockGetter level, BlockPos top) {
        // Unbroken Pith all the way: a short great tree has its foot's Pith at this depth too, but its geode lies between.
        for (int i = EndOverhaulConfig.treeHeightMax() - EndOverhaulConfig.treeCoreHeight(); i > 0; i--)
            if (!pith(level.getBlockState(top.below(i)))) return false;
        return true;
    }

    private static boolean pith(BlockState s) {
        return s.is(ModChorusWood.CHORUS_PITH.get()) && s.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    /**
     * The nearest large tree's crown within {@code wyrmEggs.treeRange} across and {@code treeDepth} up or down, or null.
     * Reads only loaded chunks, section by section, and skips any section that is all air or holds no Chorus Pith at all
     * (its palette says so), so open sky and bare islands cost next to nothing.
     */
    @Nullable
    public static BlockPos crownNear(ServerLevel level, BlockPos from) {
        return crownNear(level, from, EndOverhaulConfig.wyrmEggTreeRange(), EndOverhaulConfig.wyrmEggTreeDepth());
    }

    /** As {@link #crownNear(ServerLevel, BlockPos)}, within {@code r} across and {@code d} up or down. */
    @Nullable
    public static BlockPos crownNear(ServerLevel level, BlockPos from, int r, int d) {
        int yTop = Math.min(level.getMaxBuildHeight() - 2, from.getY() + d), yBottom = Math.max(level.getMinBuildHeight() + 1, from.getY() - d);
        if (yTop < yBottom) return null;
        int x0 = from.getX() - r, x1 = from.getX() + r, z0 = from.getZ() - r, z1 = from.getZ() + r;
        Block pithBlock = ModChorusWood.CHORUS_PITH.get();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                int xa = Math.max(x0, cx << 4), xb = Math.min(x1, (cx << 4) + 15), za = Math.max(z0, cz << 4), zb = Math.min(z1, (cz << 4) + 15);
                for (int si = chunk.getSectionIndex(yTop); si >= chunk.getSectionIndex(yBottom); si--) {
                    LevelChunkSection section = sections[si];
                    if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(pithBlock))) continue;
                    int sy = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(si));
                    int ya = Math.max(yBottom, sy), yb = Math.min(yTop, sy + 15);
                    for (int y = yb; y >= ya; y--)
                        for (int x = xa; x <= xb; x++)
                            for (int z = za; z <= zb; z++) {
                                if (!pith(section.getBlockState(x & 15, y & 15, z & 15))) continue;
                                // isCrown first asks for no Pith above, so only a column's top walks its trunk.
                                if (!isCrown(level, p.set(x, y, z))) continue;
                                double dist = p.distSqr(from);
                                // An Elder Pith's crown is favoured (change plan Dec 20): it counts as elderEggPreference times nearer.
                                if (isElderCrown(level, p)) dist /= Math.pow(io.github.rowena151.endoverhaul.config.GroveConfig.elderEggPreference(), 2);
                                if (dist < bestD) {
                                    bestD = dist;
                                    best = p.immutable();
                                }
                            }
                }
            }
        return best;
    }

    /** An open place in the crown to lay in: air over Pith or Chorus Wood, nearest the trunk's top, or null. */
    @Nullable
    public static BlockPos nestSpot(ServerLevel level, BlockPos top) {
        int r = EndOverhaulConfig.wyrmEggNestReach();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos want = top.above();
        for (BlockPos q : BlockPos.betweenClosed(top.offset(-r, -r, -r), top.offset(r, 1, r))) {
            if (!level.hasChunkAt(q) || !level.getBlockState(q).isAir()) continue;
            BlockState under = level.getBlockState(q.below());
            if (!(under.is(ModChorusWood.CHORUS_PITH.get()) || under.is(ModChorusWood.CHORUS_WOOD.get())) || !under.isFaceSturdy(level, q.below(), Direction.UP)) continue;
            double dist = q.distSqr(want);
            if (dist < bestD) {
                bestD = dist;
                best = q.immutable();
            }
        }
        return best;
    }

    // ---- laying ----

    /** A wild grown Wyrm: hatchlings and tended Wyrms never nest (kept Wyrms laying would fill a base without end). */
    private static boolean adult(Wyrm w) {
        return w.isAlive() && !w.isHatchling() && !w.isFalling() && !w.isTended();
    }

    /**
     * The laying rule, checked now and then by each adult Wyrm: it is near a large chorus tree in an old living domain,
     * another adult shares the tree (both within {@code pairRange} of the crown), the tree is off its cooldown and the
     * area under its cap, and the {@code layChance} roll succeeds ({@code sure} skips the roll, for tests). Returns the
     * egg's place, or null.
     */
    /** The area cap on recent nests here: a few more in the Enhanced Grove (T13). */
    public static int areaCap(ServerLevel level, BlockPos at) {
        boolean enhanced = io.github.rowena151.endoverhaul.worldgen.EyrieGen.groveFactor(level.getSeed(), at.getX(), at.getZ(), 2.0) > 1.0;
        return EndOverhaulConfig.wyrmEggAreaCap() + (enhanced ? EndOverhaulConfig.enhancedWyrmNests() : 0);
    }

    @Nullable
    public static BlockPos tryLay(ServerLevel level, Wyrm w, boolean sure) {
        if (!adult(w) || EndOverhaulConfig.wyrmEggAreaCap() <= 0) return null;
        int pair = EndOverhaulConfig.wyrmEggPairRange();
        // Cheap checks first: a mate somewhere about, and an old domain, before any block scan.
        if (level.getEntitiesOfClass(Wyrm.class, w.getBoundingBox().inflate(pair * 2), o -> o != w && adult(o)).isEmpty()) return null;
        if (!oldLivingDomain(level, w.blockPosition())) return null;
        WyrmNests nests = get(level);
        long now = level.getGameTime();
        BlockPos at = w.blockPosition();
        // Every crown it could find lies within `reach` of it, so nests within areaRadius - reach of it lie within
        // areaRadius of any such crown: if those alone fill the area's cap, no tree it could find would take an egg.
        int r = EndOverhaulConfig.wyrmEggTreeRange(), d = EndOverhaulConfig.wyrmEggTreeDepth();
        long inner = EndOverhaulConfig.wyrmEggAreaRadius() - (long) Math.ceil(Math.sqrt(2.0 * r * r + (double) d * d));
        if (inner >= 0 && nests.recentNear(at, inner, now) >= areaCap(level, at)) return null;
        // A Wyrm that found no tree a moment ago, near here, doesn't look again yet.
        int half = Math.max(1, r / 2);
        if (w.noTreeFrom != null && now < w.noTreeUntil && w.noTreeFrom.distSqr(at) <= (double) half * half) return null;
        BlockPos top = crownNear(level, at);
        if (top == null) {
            w.noTreeFrom = at;
            w.noTreeUntil = now + EndOverhaulConfig.wyrmEggNoTreeTicks();
            return null;
        }
        w.noTreeFrom = null;
        if (!oldLivingDomain(level, top)) return null;
        if (level.getEntitiesOfClass(Wyrm.class, new AABB(top).inflate(pair), o -> adult(o) && o.distanceToSqr(Vec3.atCenterOf(top)) <= (double) pair * pair).size() < 2)
            return null;
        if (!nests.ready(top, now) || nests.recentNear(top, now) >= areaCap(level, top)) return null;
        if (!sure && level.random.nextDouble() >= EndOverhaulConfig.wyrmEggChance()) return null;
        BlockPos spot = nestSpot(level, top);
        if (spot == null) return null;
        level.setBlockAndUpdate(spot, ModWyrms.WYRM_EGG.get().defaultBlockState());
        level.playSound(null, spot, io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_LAY.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        nests.record(top, now);
        return spot;
    }

    // ---- tended pairs (Rowen 2026-12-25) ----

    /** {@code w}, tended and grown, was fed what makes it court; false if it takes none now. Public for tests. */
    public static boolean court(ServerLevel level, Wyrm w) {
        if (refusal(level, w) != null) return false;
        w.courting = FamilyConfig.loveTicks();
        w.courted = 0;
        hearts(level, w, 5);
        return true;
    }

    /** Why {@code w} takes no food to breed now, a line of {@code message.endoverhaul.family.*}; null if it does. */
    @Nullable
    static String refusal(ServerLevel level, Wyrm w) {
        int crowd = FamilyConfig.wyrmCrowd();
        if (!w.isTended()) return "wild";
        if (w.isHatchling()) return "young";
        if (w.courting > 0) return "love";
        if (level.getGameTime() < w.courtsAgain) return "rests";
        return level.getEntitiesOfClass(Wyrm.class, w.getBoundingBox().inflate(FamilyConfig.wyrmCrowdRange()), Wyrm::isTended).size() >= crowd ? "crowd" : null;
    }

    /** Each tick of one that courts: with another that does in reach they dance, and then lay one egg, tended as they are. */
    static void courts(ServerLevel level, Wyrm w) {
        w.courting--;
        if (w.courting % 16 != 0) return;
        hearts(level, w, 1);
        Wyrm mate = null;
        for (Wyrm o : level.getEntitiesOfClass(Wyrm.class, w.getBoundingBox().inflate(FamilyConfig.wyrmMateRange()), o -> o != w && o.isAlive() && o.courting > 0 && o.isTended()))
            if (mate == null || o.distanceToSqr(w) < mate.distanceToSqr(w)) mate = o;
        if (mate == null || mate.getId() < w.getId()) return; // one of the two sees to it
        if (w.dance == null && mate.dance == null && w.courted == 0) io.github.rowena151.endoverhaul.alive.WyrmRounds.begin(w, mate);
        if (w.courted == 0) w.courting = mate.courting = Math.max(w.courting, mate.courting); // fed one long after the other, neither gives up now
        if ((w.courted += 16) < FamilyConfig.waitTicks()) return;
        layTended(level, w, mate);
    }

    /** Lays the egg of {@code w} and {@code mate} near where one of them lives. Returns its place; null for no room. Public for tests. */
    @Nullable
    public static BlockPos layTended(ServerLevel level, Wyrm w, Wyrm mate) {
        int reach = FamilyConfig.wyrmLayReach();
        for (BlockPos about : new BlockPos[] {w.home(), mate.home(), w.blockPosition()}) {
            if (about == null || !level.isLoaded(about)) continue;
            for (BlockPos p : BlockPos.withinManhattan(about, reach, reach, reach)) {
                if (!level.isLoaded(p) || !level.getBlockState(p).isAir() || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) continue;
                w.courting = mate.courting = 0;
                w.courtsAgain = mate.courtsAgain = level.getGameTime() + FamilyConfig.restTicks();
                level.setBlockAndUpdate(p, ModWyrms.WYRM_EGG.get().defaultBlockState().setValue(WyrmEggBlock.TENDED, true));
                level.playSound(null, p, io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_LAY.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                hearts(level, w, 5);
                return p.immutable();
            }
        }
        return null;
    }

    private static void hearts(ServerLevel level, Wyrm w, int n) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, w.getX(), w.getY(0.9), w.getZ(), n, 0.4, 0.3, 0.4, 0.02);
    }

    /** Whether the tree at {@code top} is off its cooldown. */
    public boolean ready(BlockPos top, long now) {
        Long t = laid.get(top.asLong());
        return t == null || now - t >= EndOverhaulConfig.wyrmEggTreeCooldown();
    }

    /** Nests laid within {@code areaRadius} of {@code top} during the last {@code treeCooldown}. */
    public int recentNear(BlockPos top, long now) {
        return recentNear(top, EndOverhaulConfig.wyrmEggAreaRadius(), now);
    }

    /** Nests laid within {@code radius} of {@code at} during the last {@code treeCooldown}. */
    public int recentNear(BlockPos at, long radius, long now) {
        long cool = EndOverhaulConfig.wyrmEggTreeCooldown();
        double r2 = (double) radius * radius;
        int n = 0;
        for (Map.Entry<Long, Long> e : laid.entrySet())
            if (now - e.getValue() < cool && BlockPos.of(e.getKey()).distSqr(at) <= r2) n++;
        return n;
    }

    public void record(BlockPos top, long now) {
        prune(now);
        laid.put(top.asLong(), now);
        setDirty();
    }

    /** Drops nests older than a cooldown: nothing older matters. */
    private void prune(long now) {
        long cool = EndOverhaulConfig.wyrmEggTreeCooldown();
        if (laid.values().removeIf(t -> now - t >= cool)) setDirty();
    }

    /** Forgets the nests within {@code radius} of {@code at} (tests). */
    public void forget(BlockPos at, int radius) {
        if (laid.keySet().removeIf(k -> BlockPos.of(k).distSqr(at) <= (double) radius * radius)) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, Long> e : laid.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", e.getKey());
            t.putLong("time", e.getValue());
            list.add(t);
        }
        tag.put("nests", list);
        return tag;
    }

    private static WyrmNests load(CompoundTag tag, HolderLookup.Provider registries) {
        WyrmNests n = new WyrmNests();
        for (Tag raw : tag.getList("nests", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            n.laid.put(t.getLong("pos"), t.getLong("time"));
        }
        return n;
    }
}
