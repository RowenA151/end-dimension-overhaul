package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Low-gravity pockets of the Crystal Shelf (docs/11). Gravity is never a biome-wide rule: it is a bounded sphere around
 * each Drift Crystal, which is a point of interest saved with its chunk. A living entity inside one gets reduced gravity
 * (a transient modifier on {@code generic.gravity}, synced to players) and takes no fall damage while it drifts; leaving
 * the sphere puts it back. A Drift Crystal works only in the End and never inside a domain, where the world behaves
 * predictably. Checked every 10 ticks per entity.
 */
public final class DriftFields {
    private DriftFields() {}

    public static final ResourceLocation MODIFIER = EndOverhaul.id("drift_field");
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> SHELF_BIOME =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, EndOverhaul.id("crystal_shelf"));
    /** The game-test server runs in a superflat Overworld: fields work there too, so tests can reach them. */
    private static boolean testServer(Level level) {
        return level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DriftFields::onTick);
    }

    /** Whether a Drift Crystal at {@code pos} makes a field: in the End, outside every domain. */
    public static boolean activeAt(Level level, BlockPos pos) {
        if (level.dimension() != Level.END) return testServer(level);
        if (!EndLattice.hasActive()) return true;
        var l = EndLattice.active();
        double s = l.settings().endScale();
        return EndZones.pastEdge(l, (pos.getX() + 0.5) / s, (pos.getZ() + 0.5) / s) > 0;
    }

    /**
     * Whether a field could reach {@code pos} at all: in the End, only near the Shelf band (grown crystals stand only
     * there). Pure maths on the lattice, so the POI scan runs only for entities out on the Shelf.
     */
    static boolean nearShelf(Level level, BlockPos pos) {
        if (level.dimension() != Level.END) return testServer(level);
        if (!EndLattice.hasActive()) return false;
        var l = EndLattice.active();
        double s = l.settings().endScale(), slack = (EndOverhaulConfig.shelfRadius() + 32) / s;
        double past = EndZones.pastEdge(l, (pos.getX() + 0.5) / s, (pos.getZ() + 0.5) / s);
        double from = Math.max(EndOverhaulConfig.shelfStart(), EndOverhaulConfig.biomeMargin() + 1);
        return from < EndOverhaulConfig.biomeDeep() && past > from - slack && past < EndOverhaulConfig.biomeDeep() + slack;
    }

    /** The nearest working Drift Crystal whose field holds {@code pos}, if any. */
    public static Optional<BlockPos> fieldAt(ServerLevel level, BlockPos pos) {
        if (!nearShelf(level, pos) && !nearAnyHeart(level, pos)) return Optional.empty();
        int r = EndOverhaulConfig.shelfRadius();
        // The block check is needed: a crystal broken during a packet task leaves its POI until the next server task.
        return level.getPoiManager().getInRange(h -> h.is(ModShelf.DRIFT_POI), pos, r, PoiManager.Occupancy.ANY)
                .map(p -> p.getPos()).filter(p -> {
                    if (!level.isLoaded(p)) return false;
                    BlockState st = level.getBlockState(p);
                    double rad = radius(st);
                    return p.distSqr(pos) <= rad * rad && holdsField(level, p, st);
                })
                .min(java.util.Comparator.comparingDouble(p -> p.distSqr(pos)));
    }

    /**
     * Whether a grown (natural) Drift Crystal's working field holds {@code pos}: what Shelf Crystal Buds need to grow and
     * Suspended End Stone needs to stay up. A placed, Heart-powered crystal's field doesn't count.
     */
    public static boolean inNaturalField(ServerLevel level, BlockPos pos) {
        if (!nearShelf(level, pos)) return false;
        int r = EndOverhaulConfig.shelfRadius();
        return level.getPoiManager().getInRange(h -> h.is(ModShelf.DRIFT_POI), pos, r, PoiManager.Occupancy.ANY)
                .map(p -> p.getPos()).anyMatch(p -> {
                    if (!level.isLoaded(p) || p.distSqr(pos) > (double) r * r) return false;
                    BlockState st = level.getBlockState(p);
                    return st.is(ModShelf.DRIFT_CRYSTAL.get()) && st.getValue(DriftCrystalBlock.NATURAL) && holdsField(level, p, st);
                });
    }

    /** A field's radius: a grown crystal's {@code fieldRadius}, a Heart-powered one's share of it. */
    static double radius(BlockState s) {
        if (!s.is(ModShelf.DRIFT_CRYSTAL.get())) return 0;
        return s.getValue(DriftCrystalBlock.NATURAL) ? EndOverhaulConfig.shelfRadius() : EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale();
    }

    /**
     * Whether the crystal at {@code p} holds a field now: never while it gets a redstone signal; a grown one in the End
     * outside every domain; a placed one when a placed Dragon Heart powers it (in its zone, among the Heart's nearest
     * {@code heartCrystals}). A field a player built at home is exempt from the no-gravity-in-domains rule.
     */
    public static boolean holdsField(ServerLevel level, BlockPos p, BlockState s) {
        if (!s.is(ModShelf.DRIFT_CRYSTAL.get()) || s.getValue(DriftCrystalBlock.POWERED)) return false;
        if (s.getValue(DriftCrystalBlock.NATURAL)) return activeAt(level, p);
        return heartPowered(level, p);
    }

    /** Each Heart's powered crystals, worked out at most once a second (key: dimension + Heart position). */
    private static final java.util.Map<String, java.util.Map.Entry<Long, java.util.Set<BlockPos>>> POWERED = new java.util.concurrent.ConcurrentHashMap<>();

    /** A placed crystal powered by a placed Dragon Heart: within its zone and among the {@code heartCrystals} nearest it. */
    public static boolean heartPowered(ServerLevel level, BlockPos p) {
        int max = EndOverhaulConfig.heartCrystals();
        if (max <= 0) return false;
        int hr = EndOverhaulConfig.heartRadius();
        String dim = level.dimension().location().toString();
        for (BlockPos heart : io.github.rowena151.endoverhaul.domain.HeartRegistry.get(level.getServer()).in(dim)) {
            if (heart.distSqr(p) > (double) hr * hr) continue;
            if (poweredBy(level, dim, heart, max, hr).contains(p)) return true;
        }
        return false;
    }

    private static java.util.Set<BlockPos> poweredBy(ServerLevel level, String dim, BlockPos heart, int max, int hr) {
        String key = dim + "@" + heart.asLong();
        long now = level.getGameTime();
        var cached = POWERED.get(key);
        if (cached != null && now - cached.getKey() < 20 && now >= cached.getKey()) return cached.getValue();
        java.util.Set<BlockPos> set = level.getPoiManager().getInRange(h -> h.is(ModShelf.DRIFT_POI), heart, hr, PoiManager.Occupancy.ANY)
                .map(q -> q.getPos()).filter(q -> level.isLoaded(q)).filter(q -> {
                    BlockState qs = level.getBlockState(q);
                    return qs.is(ModShelf.DRIFT_CRYSTAL.get()) && !qs.getValue(DriftCrystalBlock.NATURAL);
                })
                .sorted(java.util.Comparator.<BlockPos>comparingDouble(q -> heart.distSqr(q)).thenComparingLong(BlockPos::asLong))
                .limit(max).map(BlockPos::immutable).collect(java.util.stream.Collectors.toUnmodifiableSet());
        POWERED.put(key, java.util.Map.entry(now, set));
        return set;
    }

    /** Tests and Heart/crystal changes: forget the cached powered sets. */
    public static void forgetPowered() {
        POWERED.clear();
    }

    /** Whether a Heart-powered field could reach {@code pos}: within a Heart's zone grown by the largest such field. */
    private static boolean nearAnyHeart(ServerLevel level, BlockPos pos) {
        if (EndOverhaulConfig.heartCrystals() <= 0) return false;
        double reach = EndOverhaulConfig.heartRadius() + EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale();
        for (BlockPos heart : io.github.rowena151.endoverhaul.domain.HeartRegistry.get(level.getServer()).in(level.dimension().location().toString()))
            if (heart.distSqr(pos) <= reach * reach) return true;
        return false;
    }

    private static void onTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof LivingEntity le) || !(le.level() instanceof ServerLevel level)) return;
        AttributeInstance g = le.getAttribute(Attributes.GRAVITY);
        if (g == null) return;
        AttributeModifier had = g.getModifier(MODIFIER);
        // Grown fields exist only in the End, Heart-powered ones only near a placed Heart: elsewhere there is nothing
        // to look for, and a modifier carried out (a player keeps its entity across dimensions) comes off at once.
        boolean in = had != null;
        if (in) le.resetFallDistance(); // drifting down is never a fall
        // Every 10 ticks; every tick for something falling fast toward a field, so it can't drop through one unseen.
        boolean due = (le.tickCount + le.getId()) % 10 == 0 || (!in && le.getDeltaMovement().y < -0.5);
        if (!due) return;
        if (level.dimension() != Level.END && !testServer(level) && !nearAnyHeart(level, le.blockPosition())) {
            if (had != null) g.removeModifier(MODIFIER);
            return;
        }
        boolean now = fieldAt(level, le.blockPosition()).isPresent();
        double amount = EndOverhaulConfig.shelfGravity() - 1.0;
        if (now && in && had.amount() == amount) return;
        if (!now && !in) return;
        g.removeModifier(MODIFIER);
        if (now) {
            g.addTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            le.resetFallDistance();
        }
    }
}
