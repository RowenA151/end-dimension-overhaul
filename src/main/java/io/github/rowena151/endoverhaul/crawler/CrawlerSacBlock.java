package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A Crawler Sac: a cluster of pale eggs stuck in an End cave wall, a natural spawner. Now and then (a random tick,
 * {@code seamCrawler.hatchChance}) while a player is near, the face it opens onto is dark and few crawlers are about,
 * it hatches a Seam Crawler hatchling. Breaking it gives nothing; Silk Touch moves it (its loot table).
 */
public class CrawlerSacBlock extends Block {
    public CrawlerSacBlock(Properties props) {
        super(props);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < EndOverhaulConfig.crawlerHatchChance()) hatch(level, pos);
    }

    /**
     * Hatches one if the conditions hold (chance aside); returns the hatchling or null. Public for tests. Spawning rules
     * as for natural crawlers: doMobSpawning, the crawler cap within {@code seamCrawler.spawnRange}, and the spawn
     * position and finalize events, so other mods and datapacks can veto or adjust a hatchling.
     */
    @Nullable
    public static SeamCrawler hatch(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return null;
        int range = EndOverhaulConfig.crawlerHatchRange();
        if (!level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, range)) return null;
        if (level.getEntitiesOfClass(SeamCrawler.class, new AABB(pos).inflate(8), Entity::isAlive).size() >= EndOverhaulConfig.crawlerHatchCap()) return null;
        if (SeamCrawlerSpawner.crawlersNear(level, pos) >= EndOverhaulConfig.crawlerSpawnCap()) return null;
        BlockPos exit = darkExit(level, pos);
        if (exit == null) return null;
        SeamCrawler c = ModCaves.SEAM_CRAWLER.get().create(level);
        if (c == null) return null;
        c.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
        if (!EventHooks.checkSpawnPosition(c, level, MobSpawnType.SPAWNER)) return null;
        EventHooks.finalizeMobSpawn(c, level, level.getCurrentDifficultyAt(exit), MobSpawnType.SPAWNER, null);
        if (c.isSpawnCancelled()) return null;
        c.setHatchling(true);
        level.addFreshEntity(c);
        level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos))); // the sac's break particles and sound
        return c;
    }

    /** An open face of the sac where it's darker than the light limit, or null. */
    @Nullable
    static BlockPos darkExit(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (d == Direction.UP) continue;
            BlockPos q = pos.relative(d);
            if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getFluidState(q).isEmpty()
                    && !SeamCrawler.isBright(level, q)) return q;
        }
        return null;
    }
}
