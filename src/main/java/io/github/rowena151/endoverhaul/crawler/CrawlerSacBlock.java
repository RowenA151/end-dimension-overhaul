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
 * it hatches a Seam Crawler hatchling. Breaking it gives {@code seamCrawler.sacStringMin..Max} string; Silk Touch moves it
 * (its loot table). Near a sealed seam cache, breaking the cache hatches every sac at once ({@link SeamCaches#alarm}).
 */
public class CrawlerSacBlock extends Block {
    /** The solid shape of a nest set in a wall (this and the Chime Nest). */
    public static final net.minecraft.world.phys.shapes.VoxelShape NEST_SHAPE = Block.box(0, 0, 0, 16, 15.9, 16);

    public CrawlerSacBlock(Properties props) {
        super(props);
    }

    /** A hair short of a full block, so faces of eggs that stick out are lit from here and not black from the wall beside it. */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                           net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return NEST_SHAPE;
    }

    /** But things still stand on it and hang from it as on a full block, and nothing paths into it (as Soul Sand). */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getBlockSupportShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return false;
    }

    /** String from the broken eggs, unless Silk Touch moved the sac (its loot table drops the sac then). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.world.item.ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) return;
        var silk = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH);
        if (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) return;
        int lo = EndOverhaulConfig.crawlerSacStringMin(), hi = Math.max(lo, EndOverhaulConfig.crawlerSacStringMax());
        int n = lo + level.random.nextInt(hi - lo + 1);
        if (n > 0) popResource(level, pos, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STRING, n));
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
