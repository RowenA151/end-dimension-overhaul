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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Low-gravity pockets of the Crystal Shelf (docs/11). Gravity is never a biome-wide rule: it is a bounded sphere around
 * each Drift Crystal, which is a point of interest saved with its chunk. A living entity inside one gets reduced gravity
 * (a transient modifier on {@code generic.gravity}, synced to players) and takes no fall damage while it drifts; leaving
 * the sphere puts it back. A Drift Crystal works only in the End and never inside a domain, where the world behaves
 * predictably. Checked every 10 ticks per entity; a rider gets its mount's answer (a boat's or minecart's too). Arrows and
 * thrown items arc flatter in a field (projectileGravity), on watching clients too (Drift).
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

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(DriftFields::onTick);
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Drift.TYPE, Drift.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player().level().getEntity(payload.entity()) instanceof DriftProjectile d && driftable((Entity) d))
                        d.endoverhaul$setDrift(0, payload.scale());
                })));
        // A player who starts seeing a projectile already in a field is told too.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (driftable(e.getTarget()) && e.getEntity() instanceof ServerPlayer p
                    && ((DriftProjectile) e.getTarget()).endoverhaul$driftScale() != 1.0)
                tell(p, e.getTarget(), ((DriftProjectile) e.getTarget()).endoverhaul$driftScale());
        });
    }

    /** Whether a Drift Crystal at {@code pos} makes a field: in the End, outside every domain. */
    public static boolean activeAt(Level level, BlockPos pos) {
        if (level.dimension() != Level.END) return testServer(level);
        var l = EndLattice.activeOrNull();
        if (l == null) return true;
        double s = l.settings().endScale();
        return EndZones.pastEdge(l, (pos.getX() + 0.5) / s, (pos.getZ() + 0.5) / s) > 0;
    }

    /**
     * Whether a field could reach {@code pos} at all: in the End, only in or near a Shelf patch (grown crystals stand only
     * there). Pure maths on the lattice, so the POI scan runs only for entities out on the Shelf.
     */
    static boolean nearShelf(Level level, BlockPos pos) {
        if (level.dimension() != Level.END) return testServer(level);
        var l = EndLattice.activeOrNull();
        if (l == null) return false;
        if (pos.getY() >= io.github.rowena151.endoverhaul.config.SkyConfig.biomeBottom()) return true; // the Starward Shoals' crystals (docs/22)
        var rules = EndOverhaulConfig.biomeRules();
        // Shelf patches lie anywhere (Dec 21); a patch-rank unit is about RANK_BLOCKS * shelfScale End blocks near its edge.
        double slack = (EndOverhaulConfig.shelfRadius() + 32) / (EndZones.RANK_BLOCKS * Math.max(1, rules.shelfScale()));
        if (EndZones.shelfRank(l, pos.getX() + 0.5, pos.getZ() + 0.5, rules) > -slack) return true;
        double s = l.settings().endScale();
        double past = EndZones.pastAnyEdge(l, (pos.getX() + 0.5) / s, (pos.getZ() + 0.5) / s);
        // A Shard Crown's grown crystal (Dec 21) stands deep in an Obsidian Wastes patch, so its field lies inside one.
        return past > 0 && io.github.rowena151.endoverhaul.worldgen.EndBiomes.patchDepth(l, pos.getX() + 0.5, pos.getZ() + 0.5, EndZones.Zone.OBSIDIAN) > -0.02;
    }

    /** The nearest working Drift Crystal whose field holds {@code pos}, if any. */
    public static Optional<BlockPos> fieldAt(ServerLevel level, BlockPos pos) {
        if (!nearShelf(level, pos) && !nearAnyHeart(level, pos) && !nearFed(level, pos)) return Optional.empty();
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

    /**
     * The working placed Drift Crystals (fed, Heart-powered or End-Crystal-powered, not stilled) whose smaller field holds
     * {@code pos}, nearest first. Gated by the cheap Heart and fed-crystal checks, so it scans POIs only near one.
     */
    static java.util.stream.Stream<BlockPos> placedFieldsAt(ServerLevel level, BlockPos pos) {
        if (!nearAnyHeart(level, pos) && !nearFed(level, pos)) return java.util.stream.Stream.empty();
        int r = (int) Math.ceil(EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale());
        return level.getPoiManager().getInRange(h -> h.is(ModShelf.DRIFT_POI), pos, r, PoiManager.Occupancy.ANY)
                .map(p -> p.getPos()).filter(p -> {
                    if (!level.isLoaded(p)) return false;
                    BlockState st = level.getBlockState(p);
                    if (!st.is(ModShelf.DRIFT_CRYSTAL.get()) || st.getValue(DriftCrystalBlock.NATURAL)) return false;
                    double rad = radius(st);
                    return p.distSqr(pos) <= rad * rad && holdsField(level, p, st);
                })
                .sorted(java.util.Comparator.<BlockPos>comparingDouble(p -> p.distSqr(pos)).thenComparingLong(BlockPos::asLong));
    }

    /** Whether a working placed Drift Crystal's field holds {@code pos} (a home field). */
    public static boolean inPlacedField(ServerLevel level, BlockPos pos) {
        return placedFieldsAt(level, pos).findAny().isPresent();
    }

    /**
     * Whether Suspended End Stone at {@code pos} stays up: inside a grown crystal's field, or (with
     * {@code shelfHome.placedHoldsStone}) inside a working placed one's.
     */
    public static boolean holdsStone(ServerLevel level, BlockPos pos) {
        return inNaturalField(level, pos) || io.github.rowena151.endoverhaul.config.ShelfHomeConfig.placedHoldsStone() && inPlacedField(level, pos);
    }

    /**
     * The nearest working placed Drift Crystal holding {@code pos} that can pay {@code cost} XP from its store for a bud's
     * stage, if any (a placed field grows buds only on paid XP, even when a Heart or End Crystal keeps the field itself up).
     */
    public static Optional<DriftCrystalBlockEntity> payingFieldAt(ServerLevel level, BlockPos pos, int cost) {
        return placedFieldsAt(level, pos).map(p -> level.getBlockEntity(p) instanceof DriftCrystalBlockEntity be ? be : null)
                .filter(be -> be != null && be.storedXp() >= cost).findFirst();
    }

    /** Whether a Shelf Crystal Bud at {@code pos} can grow now: in a grown field, or in a placed one that can pay for it. */
    public static boolean budGrows(ServerLevel level, BlockPos pos) {
        return inNaturalField(level, pos) || io.github.rowena151.endoverhaul.config.ShelfHomeConfig.placedBudGrowth() > 0
                && payingFieldAt(level, pos, io.github.rowena151.endoverhaul.config.ShelfHomeConfig.budXp()).isPresent();
    }

    /** A field's radius: a grown crystal's {@code fieldRadius}, a placed one's (Heart-powered or fed) share of it. */
    static double radius(BlockState s) {
        if (!s.is(ModShelf.DRIFT_CRYSTAL.get())) return 0;
        return s.getValue(DriftCrystalBlock.NATURAL) ? EndOverhaulConfig.shelfRadius() : EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale();
    }

    /**
     * Whether the crystal at {@code p} holds a field now: never while it gets a redstone signal; a grown one in the End
     * outside every domain; a placed one when a placed Dragon Heart powers it (in its zone, among the Heart's nearest
     * {@code heartCrystals}), a player-placed End Crystal stands near it, or while it has XP fed to it ({@link DriftCrystalBlock#FUELED}, from its block state, so the
     * answer reads block states only). A field a player built is exempt from the no-gravity-in-domains rule.
     */
    public static boolean holdsField(ServerLevel level, BlockPos p, BlockState s) {
        if (!s.is(ModShelf.DRIFT_CRYSTAL.get()) || s.getValue(DriftCrystalBlock.POWERED)) return false;
        if (s.getValue(DriftCrystalBlock.NATURAL)) return activeAt(level, p);
        return s.getValue(DriftCrystalBlock.FUELED) || heartPowered(level, p);
    }

    /** Placed crystals with stored XP in loaded chunks, per dimension (packed positions): the cheap gate for their fields. */
    private static final java.util.Map<String, java.util.Set<Long>> FED = new java.util.concurrent.ConcurrentHashMap<>();

    /** A placed crystal's block entity says whether it has XP (on its ticks, and when it is removed or unloaded). */
    static void noteFed(ServerLevel level, BlockPos p, boolean fed) {
        String dim = level.dimension().location().toString();
        if (fed) FED.computeIfAbsent(dim, k -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(p.asLong());
        else {
            var set = FED.get(dim);
            if (set != null) set.remove(p.asLong());
        }
    }

    /** Whether a fed placed crystal's field could reach {@code pos}. */
    private static boolean nearFed(ServerLevel level, BlockPos pos) {
        var set = FED.get(level.dimension().location().toString());
        if (set == null || set.isEmpty()) return false;
        double reach = EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale() + 1;
        for (long l : set) {
            int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
            double dx = x - pos.getX(), dy = y - pos.getY(), dz = z - pos.getZ();
            if (dx * dx + dy * dy + dz * dz <= reach * reach) return true;
        }
        return false;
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

    /**
     * Whether a player-placed End Crystal (one set down from the item, which shows no bedrock base) stands within
     * {@code shelf.endCrystalRange} of the placed Drift Crystal at {@code p} (docs/20): it powers the field for free, for as
     * long as it stands. The crystal's block entity asks once a second and marks itself fed, so field checks stay block states.
     */
    public static boolean endCrystalPowered(ServerLevel level, BlockPos p) {
        double r = EndOverhaulConfig.driftEndCrystalRange();
        if (r <= 0) return false;
        net.minecraft.world.phys.Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(p);
        return !level.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class, new net.minecraft.world.phys.AABB(p).inflate(r + 1),
                e -> e.isAlive() && !e.showsBottom() && e.position().distanceToSqr(c) <= (r + 0.5) * (r + 0.5)).isEmpty();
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
        // The bottom vehicle answers for everything riding it (a rider takes its mount's field, so stepping off
        // mid-field drifts); a boat or minecart, which has no gravity of its own to drift, still answers for its riders.
        Entity ent = e.getEntity();
        if (ent.isPassenger() || !(ent.level() instanceof ServerLevel level)) return;
        AttributeInstance g = ent instanceof LivingEntity le ? le.getAttribute(Attributes.GRAVITY) : null;
        boolean riders = ent.isVehicle();
        if (g == null && !riders) return;
        // Grown fields exist only in the End, Heart-powered ones only near a placed Heart, fed ones only near a fed crystal: elsewhere there is nothing
        // to look for, and a modifier carried out (a player keeps its entity across dimensions) comes off at once.
        boolean in = g != null ? g.getModifier(MODIFIER) != null : ridersDrift(ent);
        if (in) {
            ent.resetFallDistance(); // drifting down is never a fall
            if (riders) for (Entity r : ent.getIndirectPassengers()) r.resetFallDistance();
        }
        // Every 10 ticks; every tick for something falling fast toward a field, so it can't drop through one unseen.
        boolean due = (ent.tickCount + ent.getId()) % 10 == 0 || (!in && ent.getDeltaMovement().y < -0.5);
        if (!due) return;
        boolean now;
        if (level.dimension() != Level.END && !testServer(level) && !nearAnyHeart(level, ent.blockPosition()) && !nearFed(level, ent.blockPosition())) now = false;
        else now = fieldAt(level, ent.blockPosition()).isPresent();
        if (g != null) setField((LivingEntity) ent, g, now);
        if (riders)
            for (Entity r : ent.getIndirectPassengers())
                if (r instanceof LivingEntity rider && rider.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance rg) setField(rider, rg, now);
    }

    /** Whether any living rider of {@code vehicle} has the field's gravity on. */
    private static boolean ridersDrift(Entity vehicle) {
        for (Entity r : vehicle.getIndirectPassengers())
            if (r instanceof LivingEntity rider && rider.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance rg && rg.getModifier(MODIFIER) != null)
                return true;
        return false;
    }

    /** Puts the field's gravity on {@code le} or takes it off. */
    private static void setField(LivingEntity le, AttributeInstance g, boolean now) {
        AttributeModifier had = g.getModifier(MODIFIER);
        double amount = EndOverhaulConfig.shelfGravity() - 1.0;
        if (now && had != null && had.amount() == amount) return;
        if (!now && had == null) return;
        g.removeModifier(MODIFIER);
        if (now) {
            g.addTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            le.resetFallDistance();
        }
    }

    /** What an arrow or thrown item keeps its last field answer in (mixed into Entity). */
    public interface DriftProjectile {
        int endoverhaul$driftCheckedAt();

        /** Its gravity's scale: 1 outside a field. On the client, as the server last said (Drift). */
        double endoverhaul$driftScale();

        void endoverhaul$setDrift(int at, double scale);
    }

    /** Server to client: the arrow or thrown item with this entity id has {@code scale} of its gravity (1: none taken off). */
    public record Drift(int entity, float scale) implements CustomPacketPayload {
        public static final Type<Drift> TYPE = new Type<>(EndOverhaul.id("drift_projectile"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Drift> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Drift::entity, ByteBufCodecs.FLOAT, Drift::scale, Drift::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static boolean driftable(Entity e) {
        return e instanceof AbstractArrow || e instanceof ThrowableProjectile;
    }

    private static void tell(ServerPlayer p, Entity e, double scale) {
        if (p.connection != null && p.connection.hasChannel(Drift.TYPE)) PacketDistributor.sendToPlayer(p, new Drift(e.getId(), (float) scale));
    }

    /**
     * An arrow's or thrown item's gravity {@code g}, scaled by {@code shelf.projectileGravityScale} inside a field, so it
     * arcs flatter. The server looks it up at most every {@code projectileCheckTicks} per projectile, with the same cheap
     * gates as living entities, and tells the players watching it when the answer changes, so their copy arcs the same.
     */
    public static double projectileGravity(Entity e, double g) {
        if (!driftable(e)) return g;
        DriftProjectile d = (DriftProjectile) e;
        double scale = d.endoverhaul$driftScale();
        if (!(e.level() instanceof ServerLevel level)) return g * scale;
        int at = d.endoverhaul$driftCheckedAt(), t = e.tickCount;
        if (at == Integer.MIN_VALUE || t < at || t - at >= EndOverhaulConfig.shelfProjectileCheck()) {
            double cfg = EndOverhaulConfig.shelfProjectileGravity();
            // Gated by pure maths first (nearShelf, nearAnyHeart) inside fieldAt.
            double now = cfg < 1.0 && fieldAt(level, e.blockPosition()).isPresent() ? cfg : 1.0;
            d.endoverhaul$setDrift(t, now);
            if (now != scale) {
                scale = now;
                for (ServerPlayer p : level.getChunkSource().chunkMap.getPlayersWatching(e)) tell(p, e, now);
                e.hasImpulse = true; // one resync of its path at the edge of the field, where the two copies part
            }
        }
        return g * scale;
    }
}
