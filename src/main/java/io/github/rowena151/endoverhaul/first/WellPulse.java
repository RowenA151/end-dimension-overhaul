package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A First well's pulse (Dec 22): every so often it beats, and the beat runs out over the First Margin, a little light
 * lifting off the ground and a flare off the head of each way cairn as it passes. It runs away from the well, from cairn to
 * cairn, so whoever sees it knows which way to walk. Looks and sound only.
 */
public final class WellPulse {
    private WellPulse() {}

    private static final ResourceKey<Biome> MARGIN = ResourceKey.create(Registries.BIOME, EndOverhaul.id("first_margin"));
    /** How far round a player the light is drawn, blocks. */
    private static final int SIGHT = 40;
    /** The standing well nearest each player, looked up again now and then; absent where none is near. */
    private static final Map<ServerPlayer, FirstWellSites.Site> NEAR = new WeakHashMap<>();

    /** Blocks the beat of the well at {@code s} has run from it by {@code time}. Each well beats in its own time. */
    public static double front(FirstWellSites.Site s, long time) {
        return Math.floorMod(time + (s.x() * 31L + s.z()) % 997, (long) OpenLandConfig.pulsePeriod()) * OpenLandConfig.pulseSpeed();
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || OpenLandConfig.pulseMotes() <= 0) return;
        long time = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            if ((time + p.getId()) % 40 == 0 || !NEAR.containsKey(p)) look(level, p);
            FirstWellSites.Site s = NEAR.get(p);
            if (s != null) beat(level, p, s, time);
        }
    }

    private static void look(ServerLevel level, ServerPlayer p) {
        FirstWellSites.Site found = null;
        for (FirstWellSites.Site s : EndLattice.wells(level.getSeed()).near(p.getX(), p.getZ(), OpenLandConfig.pulseRange() + SIGHT))
            if (Wells.stands(level, s)) {
                found = s;
                break;
            }
        NEAR.put(p, found);
    }

    /** One tick of the beat round one player. Returns the motes lifted (for tests). */
    public static int beat(ServerLevel level, ServerPlayer p, FirstWellSites.Site s, long time) {
        double front = front(s, time), range = OpenLandConfig.pulseRange(), away = s.distance(p.getX(), p.getZ());
        if (front > range || Math.abs(front - away) > SIGHT) return 0;
        double step = OpenLandConfig.pulseSpeed();
        if (front >= away && front - step < away && away > 4 && level.getBiome(p.blockPosition()).is(MARGIN))
            p.connection.send(new ClientboundSoundPacket(ModSounds.WELL_PULSE, SoundSource.AMBIENT, p.getX() + (s.x() - p.getX()) / away * 8, p.getY(),
                    p.getZ() + (s.z() - p.getZ()) / away * 8, 0.5F, 0.8F, level.random.nextLong()));
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double middle = Math.atan2(p.getZ() - s.z() - 0.5, p.getX() - s.x() - 0.5), spread = Math.min(Math.PI, SIGHT / Math.max(front, 1));
        for (int i = 0; i < OpenLandConfig.pulseMotes() * 4; i++) {
            double a = middle + (level.random.nextDouble() * 2 - 1) * spread, r = front + level.random.nextDouble() * 5 - 2.5;
            int x = Mth.floor(s.x() + 0.5 + Math.cos(a) * r), z = Mth.floor(s.z() + 0.5 + Math.sin(a) * r);
            if (r < EndOverhaulConfig.wellFeatureClearance() || !level.hasChunk(x >> 4, z >> 4)) continue;
            int y = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(y - p.getY()) > 32 || !level.getBlockState(m.set(x, y - 1, z)).is(Blocks.END_STONE) || !level.getBiome(m).is(MARGIN)) continue;
            level.sendParticles(p, ModGrowth.mote(ModGrowth.CYAN), false, x + 0.5, y + 0.15, z + 0.5, 1, 0.4, 0.1, 0.4, 0.015);
            if (++n >= OpenLandConfig.pulseMotes()) break;
        }
        // the cairns of each chunk whose middle the beat has just reached
        int near = SIGHT >> 4, pcx = p.chunkPosition().x, pcz = p.chunkPosition().z;
        for (int cx = pcx - near; cx <= pcx + near; cx++)
            for (int cz = pcz - near; cz <= pcz + near; cz++) {
                double d = s.distance((cx << 4) + 8, (cz << 4) + 8);
                if (d <= front && d > front - step && level.hasChunk(cx, cz)) n += cairns(level, p, level.getChunk(cx, cz));
            }
        return n;
    }

    /** Light flares off the head of every way cairn in a chunk. Returns how many. Public for game tests. */
    public static int cairns(ServerLevel level, ServerPlayer p, ChunkAccess chunk) {
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = chunk.getPos().getMinBlockX() + (i & 15), z = chunk.getPos().getMinBlockZ() + (i >> 4);
            int y = SkyGround.chunkHeight(chunk, Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
            // the head lies under its slab or End Rod
            if (y <= level.getMinBuildHeight() || !chunk.getBlockState(m.set(x, y - 1, z)).is(ModEndStone.CHISELED_END_STONE_BRICKS.get()) || !level.getBiome(m).is(MARGIN)) continue;
            level.sendParticles(p, ModGrowth.mote(ModGrowth.CYAN), true, x + 0.5, y + 0.9, z + 0.5, 14, 0.3, 0.5, 0.3, 0.05);
            n++;
        }
        return n;
    }
}
