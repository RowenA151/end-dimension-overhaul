package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Seam Crawlers appear on dark End cave floors near players: at least {@code seamCrawler.spawnDepth} blocks under the
 * island's surface, below the light limit, in loaded chunks, up to a cap per player. Never on the surface.
 */
public final class SeamCrawlerSpawner {
    private SeamCrawlerSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % EndOverhaulConfig.crawlerSpawnInterval() != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || EndOverhaulConfig.crawlerSpawnCap() <= 0) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p.blockPosition(), true);
    }

    /** One attempt near {@code near}; returns the crawler spawned, or null. */
    @Nullable
    public static SeamCrawler trySpawnNear(ServerLevel level, BlockPos near, boolean tickingOnly) {
        int range = EndOverhaulConfig.crawlerSpawnRange();
        if (crawlersNear(level, near) >= EndOverhaulConfig.crawlerSpawnCap()) return null;
        RandomSource r = level.random;
        for (int t = 0; t < EndOverhaulConfig.crawlerSpawnTries(); t++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = range / 4.0 + r.nextDouble() * range * 0.75;
            int x = Mth.floor(near.getX() + Math.cos(angle) * dist), z = Mth.floor(near.getZ() + Math.sin(angle) * dist);
            BlockPos start = new BlockPos(x, near.getY() + r.nextInt(33) - 16, z);
            if (tickingOnly ? !level.isPositionEntityTicking(start) : !level.hasChunkAt(start)) continue;
            BlockPos feet = floorBelow(level, start, 16);
            if (feet == null || !isCaveSpot(level, feet)) continue;
            SeamCrawler c = ModCaves.SEAM_CRAWLER.get().create(level);
            if (c == null) return null;
            c.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, r.nextFloat() * 360F, 0F);
            if (!level.noCollision(c) || !EventHooks.checkSpawnPosition(c, level, MobSpawnType.NATURAL)) continue;
            EventHooks.finalizeMobSpawn(c, level, level.getCurrentDifficultyAt(feet), MobSpawnType.NATURAL, null);
            if (c.isSpawnCancelled()) continue;
            level.addFreshEntity(c);
            return c;
        }
        return null;
    }

    /** Living Seam Crawlers within {@code seamCrawler.spawnRange} of {@code pos} (64 up and down): what the spawn cap counts. */
    public static int crawlersNear(ServerLevel level, BlockPos pos) {
        int range = EndOverhaulConfig.crawlerSpawnRange();
        return level.getEntitiesOfClass(SeamCrawler.class, new AABB(pos).inflate(range, 64, range), net.minecraft.world.entity.Entity::isAlive).size();
    }

    /** The first air block with solid ground under it, looking down from {@code from} through at most {@code depth} blocks. */
    @Nullable
    static BlockPos floorBelow(LevelReader level, BlockPos from, int depth) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int i = 0; i < depth && m.getY() > level.getMinBuildHeight(); i++, m.move(Direction.DOWN)) {
            if (level.getBlockState(m).isAir() && level.getBlockState(m.below()).isFaceSturdy(level, m.below(), Direction.UP)) return m.immutable();
        }
        return null;
    }

    /**
     * A dark End cave floor: air for two blocks over end stone, at least {@code spawnDepth} blocks under the top of
     * its column (so under a roof, never the surface), and darker than the light limit.
     */
    public static boolean isCaveSpot(LevelReader level, BlockPos feet) {
        if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return false;
        var floor = level.getBlockState(feet.below());
        // the deep layer (approved 2026-12-20, built 2026-12-22): its dark rock, under a shoal or in the Hushed Shoals' open sculk
        if ((floor.is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get()) || floor.is(net.minecraft.world.level.block.Blocks.SCULK))
                && io.github.rowena151.endoverhaul.under.UnderBiomes.deep(level.getBiome(feet)))
            return darkInTheDeep(level, feet);
        if (!floor.is(net.minecraft.world.level.block.Blocks.END_STONE)) return false; // a cave floor, not a city's
        return underRoof(level, feet, EndOverhaulConfig.crawlerSpawnDepth()) && level.getMaxLocalRawBrightness(feet) < EndOverhaulConfig.crawlerLightLimit();
    }

    /** No block light at all: Abyss Moss keeps them off, however faint its glow. */
    public static boolean darkInTheDeep(LevelReader level, BlockPos feet) {
        return level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, feet) == 0;
    }

    /**
     * Inside an island: at least {@code depth} blocks under the top of its column, and with a solid block at most
     * {@code caves.roofReach} above it, so the open void under an island's underside doesn't count.
     */
    public static boolean underRoof(LevelReader level, BlockPos pos, int depth) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - pos.getY() >= depth
                && roofWithin(level, pos, EndOverhaulConfig.cavesRoofReach());
    }

    /** A solid block within {@code reach} blocks straight above {@code pos}. */
    public static boolean roofWithin(LevelReader level, BlockPos pos, int reach) {
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= reach && m.getY() < level.getMaxBuildHeight(); i++)
            if (level.getBlockState(m.move(Direction.UP)).blocksMotion()) return true;
        return false;
    }
}
