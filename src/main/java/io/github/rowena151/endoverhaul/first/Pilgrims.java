package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A First visiting the Overworld (docs/07, 2026-12-18): rarely, at night, a lone First comes up on the surface near an
 * Ancient City (their old waystation), a lit Threshold Stronghold portal or an Ender Relay, walks slowly to the sculk
 * or the place it came to, looks at the sky a long while, and fades by the next sunrise, leaving an Echo Shard.
 * <p>
 * Kept off the hot path: one roll per player every {@code firstVisits.rollTicks}, the dice first, then night, then the
 * places it comes to, all read from what is already loaded (chunk structure references, the lattice's seeded maths,
 * points of interest); never a chunk load or a structure search.
 */
public final class Pilgrims {
    private Pilgrims() {}

    /** Where a visitor comes to: the spot it walks toward. */
    public record Anchor(Kind kind, BlockPos at) {}

    public enum Kind {CITY, PORTAL, RELAY}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || !EndOverhaulConfig.visitsOn()) return;
        if (level.getGameTime() % Math.max(1, EndOverhaulConfig.visitRollTicks()) != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || level.random.nextDouble() >= EndOverhaulConfig.visitChance()) continue;
            roll(level, p);
        }
    }

    /** Tries once to bring a visitor to {@code p} (the dice already cast); the visitor or null. */
    @Nullable
    public static TheFirst roll(ServerLevel level, ServerPlayer p) {
        if (!night(level.getDayTime())) return null;
        BlockPos near = p.blockPosition();
        if (visitorNear(level, near, EndOverhaulConfig.visitAloneRadius())) return null;
        Anchor a = anchor(level, near);
        if (a == null) return null;
        int min = EndOverhaulConfig.visitMinDistance(), max = Math.max(min, EndOverhaulConfig.visitMaxDistance());
        for (int i = 0; i < 4; i++) {
            float ang = level.random.nextFloat() * Mth.TWO_PI;
            int d = min + level.random.nextInt(max - min + 1);
            int x = Mth.floor(p.getX() + Mth.cos(ang) * d), z = Mth.floor(p.getZ() + Mth.sin(ang) * d);
            if (!inReach(a, x, z)) continue;
            TheFirst f = spawnAt(level, x, z, a.at(), level.getDayTime());
            if (f != null) return f;
        }
        return null;
    }

    /** Whether the hours of {@code dayTime} are night (dusk to dawn): when the First come. */
    public static boolean night(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= 13000 && t < 23000;
    }

    /** Whether a visitor already walks within {@code radius} of {@code at}. */
    public static boolean visitorNear(ServerLevel level, BlockPos at, int radius) {
        return radius > 0 && !level.getEntitiesOfClass(TheFirst.class, new AABB(at).inflate(radius), f -> f.isAlive() && f.pilgrim()).isEmpty();
    }

    private static boolean inReach(Anchor a, int x, int z) {
        int r = switch (a.kind()) {
            case CITY -> EndOverhaulConfig.visitCityRange();
            case PORTAL -> EndOverhaulConfig.visitPortalRange();
            case RELAY -> EndOverhaulConfig.visitRelayRange();
        };
        long dx = x - a.at().getX(), dz = z - a.at().getZ();
        return dx * dx + dz * dz <= (long) r * r;
    }

    /** The place near {@code pos} a First would come to (an Ancient City first, then a lit portal, then a Relay); null if none. */
    @Nullable
    public static Anchor anchor(ServerLevel level, BlockPos pos) {
        BlockPos c = cityNear(level, pos, EndOverhaulConfig.visitCityRange());
        if (c != null) return new Anchor(Kind.CITY, c);
        BlockPos portal = litPortalNear(level, pos, EndOverhaulConfig.visitPortalRange());
        if (portal != null) return new Anchor(Kind.PORTAL, portal);
        int rr = EndOverhaulConfig.visitRelayRange();
        if (rr > 0) {
            var relay = BottledVoidMoteItem.nearest(level, pos, rr, h -> h.is(ModRelay.RELAY_POI));
            if (relay.isPresent()) return new Anchor(Kind.RELAY, relay.get());
        }
        return null;
    }

    /**
     * The middle of an Ancient City within {@code range} (across) of {@code pos}, read from the structure references of
     * chunks already loaded round it (no chunk is loaded or generated); null if none.
     */
    @Nullable
    public static BlockPos cityNear(ServerLevel level, BlockPos pos, int range) {
        if (range <= 0) return null;
        Structure city = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.ANCIENT_CITY);
        if (city == null) return null;
        var source = level.getChunkSource();
        int r = (range >> 4) + 1, cx0 = pos.getX() >> 4, cz0 = pos.getZ() >> 4;
        BlockPos best = null;
        long bestSq = (long) range * range;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        // Every few chunks is enough: a city's references cover every chunk its pieces touch, well over a hundred blocks.
        for (int dx = -r; dx <= r; dx += 2)
            for (int dz = -r; dz <= r; dz += 2) {
                LevelChunk ch = source.getChunkNow(cx0 + dx, cz0 + dz);
                if (ch == null) continue;
                for (long ref : ch.getReferencesForStructure(city)) {
                    if (!seen.add(ref)) continue;
                    ChunkPos sp = new ChunkPos(ref);
                    BlockPos mid = new BlockPos(sp.getMiddleBlockX(), pos.getY(), sp.getMiddleBlockZ());
                    LevelChunk startChunk = source.getChunkNow(sp.x, sp.z);
                    StructureStart start = startChunk == null ? null : startChunk.getStartForStructure(city);
                    if (start != null && start.isValid()) {
                        var box = start.getBoundingBox();
                        mid = new BlockPos(box.getCenter().getX(), pos.getY(), box.getCenter().getZ());
                    }
                    long dxb = mid.getX() - pos.getX(), dzb = mid.getZ() - pos.getZ(), sq = dxb * dxb + dzb * dzb;
                    if (sq <= bestSq) {
                        bestSq = sq;
                        best = mid;
                    }
                }
            }
        return best;
    }

    /**
     * The surface over a Threshold Stronghold's stair, when that stronghold's portal is lit and within {@code range}
     * (across) of {@code pos}: the lattice's seeded maths puts the frame, and only its own loaded columns are read.
     */
    @Nullable
    public static BlockPos litPortalNear(ServerLevel level, BlockPos pos, int range) {
        if (range <= 0) return null;
        Satellite s = EndLattice.get(level.getServer()).nearestSatellite(pos.getX(), pos.getZ());
        long dx = s.x() - pos.getX(), dz = s.z() - pos.getZ();
        if (dx * dx + dz * dz > (long) range * range) return null;
        if (!lit(level, s.x(), s.z())) return null;
        int ex = s.x(), ez = s.z() - ThresholdStrongholdPiece.FRAME_Z;
        if (!level.hasChunk(ex >> 4, ez >> 4)) return new BlockPos(s.x(), pos.getY(), s.z());
        return new BlockPos(ex, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ex, ez), ez);
    }

    /** Whether Threshold portal blocks fill the opening at (x, z) (its 2x2 round the point), in a loaded chunk. */
    static boolean lit(ServerLevel level, int x, int z) {
        // All four columns' chunks (the 2x2 can straddle up to four): a read in an unloaded one would load it.
        for (int cx = (x - 1) >> 4; cx <= x >> 4; cx++)
            for (int cz = (z - 1) >> 4; cz <= z >> 4; cz++)
                if (!level.hasChunk(cx, cz)) return false;
        var portal = ModBlocks.THRESHOLD_PORTAL.get();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int ox = -1; ox <= 0; ox++)
            for (int oz = -1; oz <= 0; oz++)
                for (int y = level.getMinBuildHeight(); y <= Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); y++)
                    if (level.getBlockState(m.set(x + ox, y, z + oz)).is(portal)) return true;
        return false;
    }

    /**
     * A visitor standing on the surface at column x, z, walking to {@code to}, if the rules allow it ({@code dayTime}
     * at night, in the Overworld, under the open sky, in a ticking chunk, room to stand, no other visitor near); null if
     * not. Public for tests.
     */
    @Nullable
    public static TheFirst spawnAt(ServerLevel level, int x, int z, BlockPos to, long dayTime) {
        if (!EndOverhaulConfig.visitsOn() || level.dimension() != Level.OVERWORLD || !night(dayTime)) return null;
        // A heightmap read on a chunk not loaded would load (or generate) it: only columns already ticking.
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return spawnOn(level, new BlockPos(x, y, z), to, dayTime);
    }

    /** {@link #spawnAt} at a given standing spot (tests give one under a template's roof). */
    @Nullable
    public static TheFirst spawnOn(ServerLevel level, BlockPos at, BlockPos to, long dayTime) {
        if (!EndOverhaulConfig.visitsOn() || level.dimension() != Level.OVERWORLD || !night(dayTime)) return null;
        if (at.getY() <= level.getMinBuildHeight() + 1 || !level.isPositionEntityTicking(at)) return null;
        if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty()) return null;
        if (!level.canSeeSky(at)) return null;
        if (visitorNear(level, at, EndOverhaulConfig.visitAloneRadius())) return null;
        TheFirst f = ModFirst.THE_FIRST.get().create(level);
        if (f == null) return null;
        f.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
        if (!level.noCollision(f)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(f, level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        if (f.isSpawnCancelled()) return null;
        f.makePilgrim(to, level.getGameTime() + EndOverhaulConfig.visitStayTicks());
        if (!level.addFreshEntity(f)) return null;
        f.playAction("phase_in");
        return f;
    }

    /** Mobs take no notice of a visitor: no mob makes one its target. */
    public static void onChangeTarget(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof TheFirst f && f.pilgrim() && !(e.getEntity() instanceof TheFirst)) e.setCanceled(true);
    }
}
