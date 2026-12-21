package io.github.rowena151.endoverhaul.biomelife;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.BiomeLifeConfig;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Something to fear in the thin biomes (docs/11, 2026-12-20), from mobs the End already has: Aberrant Endermen walk the
 * First Margin (Firsts lost from their wells; the First hunt them, and one laid to rest near them is a kindness to their
 * well), Shellless Shulkers hop the Crystal Shelf (shulkers that shed out where a shell makes no sense), and Seam Crawlers
 * come up into the shade under dim Duskcaps (a glowing cap's light keeps them off, so a forest under a living dragon is
 * safe and a dead one is not). Near players, in ticking chunks only, never on Peaceful, each under its own small cap
 * ({@code biomeLife}). Server thread only.
 */
public final class BiomeSpawns {
    private BiomeSpawns() {}

    static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, EndOverhaul.id(path));
    }

    /** Where a kind stands: on an open island top, or on the ground under a Duskcap. */
    enum Footing { OPEN, UNDER_CAP }

    /** One kind of biome spawn: its biome, mob, footing and config. */
    public enum Kind {
        MARGIN_ABERRANT(biome("first_margin"), () -> ModAberrant.ABERRANT.get(), Footing.OPEN, BiomeLifeConfig::marginAberrantChance,
                BiomeLifeConfig::marginAberrantCap, () -> 1),
        SHELF_SHELLLESS(biome("crystal_shelf"), () -> ModShellless.SHELLLESS.get(), Footing.OPEN, BiomeLifeConfig::shelfShelllessChance,
                BiomeLifeConfig::shelfShelllessCap, BiomeLifeConfig::shelfShelllessGroup),
        DUSKCAP_CRAWLER(ModPatchBiomes.DUSKCAP_FOREST, () -> ModCaves.SEAM_CRAWLER.get(), Footing.UNDER_CAP, BiomeLifeConfig::duskcapCrawlerChance,
                BiomeLifeConfig::duskcapCrawlerCap, BiomeLifeConfig::duskcapCrawlerGroup),
        /** A dead Breath Fen spawns a few Peeled (change plan Dec 20); a living one spawns none of them. */
        DEAD_FEN_PEELED(io.github.rowena151.endoverhaul.registry.ModFen.BREATH_FEN, () -> io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), Footing.OPEN,
                io.github.rowena151.endoverhaul.config.FenConfig::deadPeeledChance, io.github.rowena151.endoverhaul.config.FenConfig::deadPeeledCap,
                io.github.rowena151.endoverhaul.config.FenConfig::deadPeeledGroup);

        public final ResourceKey<Biome> biome;
        final Supplier<? extends EntityType<? extends Mob>> type;
        final Footing footing;
        final DoubleSupplier chance;
        final IntSupplier cap, group;

        Kind(ResourceKey<Biome> biome, Supplier<? extends EntityType<? extends Mob>> type, Footing footing, DoubleSupplier chance, IntSupplier cap, IntSupplier group) {
            this.biome = biome;
            this.type = type;
            this.footing = footing;
            this.chance = chance;
            this.cap = cap;
            this.group = group;
        }
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % Math.max(1, BiomeLifeConfig.spawnInterval()) != 0) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            for (Kind k : Kind.values()) if (level.random.nextDouble() < k.chance.getAsDouble()) trySpawnNear(level, k, p.blockPosition(), true);
        }
    }

    /** How many of a kind's mob stand within {@code biomeLife.capRange} of {@code at}: what its cap counts. */
    public static int near(ServerLevel level, Kind k, BlockPos at) {
        int r = BiomeLifeConfig.capRange();
        return level.getEntities(k.type.get(), new AABB(at).inflate(r, 64, r), Mob::isAlive).size();
    }

    /** One roll near {@code near}: up to {@code spawnTries} columns at 24..48 blocks. Returns what spawned. */
    public static List<Mob> trySpawnNear(ServerLevel level, Kind k, BlockPos near, boolean tickingOnly) {
        int have = near(level, k, near), cap = k.cap.getAsInt();
        if (have >= cap) return List.of();
        var r = level.random;
        int min = BiomeLifeConfig.spawnRangeMin(), max = BiomeLifeConfig.spawnRangeMax();
        for (int t = 0; t < BiomeLifeConfig.spawnTries(); t++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            int d = min + r.nextInt(max - min + 1);
            int x = Mth.floor(near.getX() + Mth.cos(a) * d), z = Mth.floor(near.getZ() + Math.sin(a) * d);
            List<Mob> out = trySpawnAt(level, k, x, z, near.getY(), tickingOnly, cap - have);
            if (!out.isEmpty()) return out;
        }
        return List.of();
    }

    /**
     * Up to {@code room} (and the kind's group size) of a kind's mob at column (x, z) if the spot fits: in its biome, on
     * its footing, under the light limit where it needs the dark, and clear of wells for the Aberrant. Public for tests.
     */
    public static List<Mob> trySpawnAt(ServerLevel level, Kind k, int x, int z, int nearY, boolean tickingOnly, int room) {
        // Check the column's chunk first: footing() reads the heightmap, which on an unloaded chunk would load (or
        // generate) it synchronously on the server thread.
        BlockPos column = new BlockPos(x, nearY, z);
        if (tickingOnly ? !level.isPositionEntityTicking(column) : !level.hasChunk(x >> 4, z >> 4)) return List.of();
        BlockPos feet = footing(level, k, x, z, nearY);
        if (feet == null) return List.of();
        if (!level.getBiome(feet).is(k.biome)) return List.of();
        if (k == Kind.DEAD_FEN_PEELED && io.github.rowena151.endoverhaul.fen.FenLife.look(level, feet) != io.github.rowena151.endoverhaul.terrain.BreathFen.Look.DEAD) return List.of();
        if (k == Kind.MARGIN_ABERRANT && BiomeLifeConfig.marginAberrantWellDistance() > 0
                && BottledVoidMoteItem.nearestWell(level, feet, BiomeLifeConfig.marginAberrantWellDistance()).isPresent()) return List.of();
        int n = Math.min(Math.max(1, room), 1 + level.random.nextInt(Math.max(1, k.group.getAsInt())));
        List<Mob> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            BlockPos at = i == 0 ? feet : feet.offset(level.random.nextInt(3) - 1, 0, level.random.nextInt(3) - 1);
            if (i > 0 && (!level.getBlockState(at).isAir() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP))) continue;
            Mob m = k.type.get().create(level);
            if (m == null) break;
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
            if (!fit(level, m) || !EventHooks.checkSpawnPosition(m, level, MobSpawnType.NATURAL)) continue;
            EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
            if (m.isSpawnCancelled()) continue;
            if (level.addFreshEntity(m)) out.add(m);
        }
        return out;
    }

    /**
     * Whether the mob fits where it stands, nudged within its block if it must: a mob wider than a block (a Seam
     * Crawler is 1.3) in a one-block gap, such as the ground beside a Duskcap's stem, overhangs a side; it is moved
     * toward whichever side is open, never out of its block. Leaves it where it fits; false if it fits nowhere.
     */
    static boolean fit(ServerLevel level, Mob m) {
        if (level.noCollision(m)) return true;
        double s = Math.min((m.getBbWidth() - 1) / 2, 0.49); // within its block, whatever its width
        if (s <= 0) return false;
        double x = m.getX(), y = m.getY(), z = m.getZ();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                m.setPos(x + dx * s, y, z + dz * s);
                if (level.noCollision(m)) return true;
            }
        m.setPos(x, y, z);
        return false;
    }

    /** Where a kind would stand at column (x, z), or null: an open top, or the ground in the shade under a dim Duskcap. */
    @Nullable
    static BlockPos footing(ServerLevel level, Kind k, int x, int z, int nearY) {
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (top <= Math.max(level.getMinBuildHeight(), 0) + 1) return null; // the void or the void-tear sea
        if (k.footing == Footing.OPEN) {
            BlockPos at = new BlockPos(x, top, z);
            var under = level.getBlockState(at.below());
            if (!level.getFluidState(at.below()).isEmpty() || !under.isFaceSturdy(level, at.below(), Direction.UP)) return null;
            if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) return null;
            return at;
        }
        return underCap(level, x, z, top);
    }

    /**
     * The ground under a Duskcap at column (x, z): the topmost cap block within {@code duskcapCapReach} over open ground,
     * two blocks of air on End Stone or mycelium, darker than {@code duskcapCrawlerLight}; null if there is none or the
     * cap glows. Public for tests.
     */
    @Nullable
    public static BlockPos underCap(ServerLevel level, int x, int z, int top) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, top - 1, z);
        int reach = BiomeLifeConfig.duskcapCapReach();
        var capState = level.getBlockState(m);
        if (!(capState.getBlock() instanceof DuskcapBlock) || capState.getValue(DuskcapBlock.LIT)) return null;
        for (int i = 1; i <= reach + 1 && m.getY() > level.getMinBuildHeight(); i++) {
            m.move(Direction.DOWN);
            var s = level.getBlockState(m);
            if (s.isAir() || s.getBlock() instanceof DuskcapBlock) continue;
            // the first solid block under the cap is the ground: stand on it
            if (!(s.is(Blocks.END_STONE) || s.is(Blocks.MYCELIUM))) return null;
            BlockPos feet = m.above().immutable();
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return null;
            if (level.getBrightness(LightLayer.BLOCK, feet) >= BiomeLifeConfig.duskcapCrawlerLight()) return null;
            return feet;
        }
        return null;
    }
}
