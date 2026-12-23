package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The First's sealed caches in the End caves (w6 "Seams worth the dark"): a decorated pot sealed in the stone behind a
 * Polished Void Slate carving mark, on the loot table {@code endoverhaul:chests/seam_cache}, with a few Crawler Sacs on
 * the cave walls round it. Only world gen makes one: the pot carries a block-entity tag ({@link #TAG}) that its item
 * never keeps, so a pot picked up and set down again is an ordinary pot.
 * <p>
 * Breaking one pays the whole table (rolled for the breaker, not squeezed into the pot's one slot) and, in the End
 * under a cave roof, wakes the crawlers: every Crawler Sac within {@code seamCrawler.alarmRange} hatches at once
 * ({@link CrawlerSacBlock#hatch}, so each still needs a dark face and stays under the hatch and spawn caps). A lit
 * approach is the counterplay. The alarm sounds once per cache: the cache is gone once broken.
 */
public final class SeamCaches {
    private SeamCaches() {}

    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/seam_cache"));
    /** The block-entity tag (in its NeoForge persistent data) that marks a pot as a world-gen seam cache. */
    public static final String TAG = "endoverhaul:seam_cache";

    /** Natural cave stone a cache may be cut into: a full solid block with no block entity, not bedrock or a set piece. */
    public static boolean stone(LevelReader level, BlockPos pos) {
        var s = level.getBlockState(pos);
        return s.isSolidRender(level, pos) && !s.hasBlockEntity() && !s.is(Blocks.BEDROCK) && !s.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE);
    }

    /** Whether {@code pos} can hold a sealed pot: cave stone with solid stone on every side but the mark's. */
    public static boolean sealable(LevelReader level, BlockPos pos, BlockPos mark) {
        return stone(level, pos) && closed(level, pos, mark);
    }

    /** Whether solid blocks stand on every side of {@code pos} but the mark's. */
    public static boolean closed(LevelReader level, BlockPos pos, BlockPos mark) {
        for (Direction d : Direction.values()) {
            BlockPos q = pos.relative(d);
            if (q.equals(mark)) continue;
            if (!level.getBlockState(q).isSolidRender(level, q)) return false;
        }
        return true;
    }

    /** Sets the sealed pot at {@code pos}, facing the cave, on the cache's loot table and tagged as a cache. */
    public static void seal(WorldGenLevel level, BlockPos pos, Direction facing, RandomSource r) {
        seal(level, pos, facing, r, LOOT);
    }

    /** As {@link #seal}, on another table (a cave biome's own cache: the grotto's cistern, the hollow's niche). */
    public static void seal(WorldGenLevel level, BlockPos pos, Direction facing, RandomSource r, ResourceKey<LootTable> table) {
        level.getChunk(pos).removeBlockEntity(pos); // a ProtoChunk keeps stale block entities
        level.setBlock(pos, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing), Block.UPDATE_CLIENTS);
        RandomizableContainer.setBlockEntityLootTable(level, r, pos, table);
        if (level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot) pot.getPersistentData().putBoolean(TAG, true);
    }

    /**
     * {@code caves.cacheSacsMin..Max} Crawler Sacs on dark cave walls within {@code caves.cacheSacReach} of the mark: end
     * stone with open air beside it, under a roof. Returns how many it set.
     */
    public static int sacsRound(WorldGenLevel level, BlockPos mark, RandomSource r) {
        int lo = EndOverhaulConfig.cavesCacheSacsMin(), hi = Math.max(lo, EndOverhaulConfig.cavesCacheSacsMax());
        int want = lo + r.nextInt(hi - lo + 1), reach = EndOverhaulConfig.cavesCacheSacReach(), set = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = 0; t < want * 16 && set < want; t++) {
            m.set(mark.getX() + r.nextInt(2 * reach + 1) - reach, mark.getY() + r.nextInt(2 * reach + 1) - reach, mark.getZ() + r.nextInt(2 * reach + 1) - reach);
            if (!level.getBlockState(m).is(Blocks.END_STONE)) continue;
            boolean face = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = m.relative(d);
                if (level.getBlockState(q).isAir() && SeamCrawlerSpawner.roofWithin(level, q, EndOverhaulConfig.cavesRoofReach())) {
                    face = true;
                    break;
                }
            }
            if (!face) continue;
            level.setBlock(m, ModCaves.CRAWLER_SAC.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            set++;
        }
        return set;
    }

    /** Whether {@code be} is a world-gen seam cache. */
    public static boolean isCache(@Nullable BlockEntity be) {
        return be instanceof DecoratedPotBlockEntity pot && (pot.getPersistentData().getBoolean(TAG) || LOOT.equals(pot.getLootTable()));
    }

    /** A cache's pot is sealed: nothing goes in (that would spill its table into the pot's one slot). */
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide() || !e.getLevel().getBlockState(e.getPos()).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) return;
        if (e.getLevel().getBlockEntity(e.getPos()) instanceof DecoratedPotBlockEntity pot && (LOOT.equals(pot.getLootTable()) || pot.getPersistentData().getBoolean(TAG))) e.setCanceled(true);
    }

    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel level) || !e.getState().is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) return;
        BlockEntity be = level.getBlockEntity(e.getPos());
        if (!isCache(be)) return;
        broken(level, e.getPos(), (DecoratedPotBlockEntity) be, e.getPlayer());
    }

    /**
     * A cache broken by {@code player}: pays its whole table if still unrolled and, in the End under a cave roof, sounds
     * the alarm. Returns the sacs that hatched. Public for tests.
     */
    public static int broken(ServerLevel level, BlockPos pos, DecoratedPotBlockEntity pot, @Nullable Player player) {
        payOut(level, pos, pot, player);
        pot.getPersistentData().remove(TAG);
        if (level.dimension() != Level.END || !SeamCrawlerSpawner.roofWithin(level, pos, EndOverhaulConfig.cavesRoofReach())) return 0;
        return alarm(level, pos);
    }

    /** Rolls the cache's whole table for {@code player} and drops it at the pot; the pot keeps nothing to spill. */
    public static void payOut(ServerLevel level, BlockPos pos, DecoratedPotBlockEntity pot, @Nullable Player player) {
        ResourceKey<LootTable> key = pot.getLootTable();
        if (key == null) return;
        long seed = pot.getLootTableSeed();
        pot.setLootTable(null);
        pot.setChanged();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams.Builder b = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos));
        if (player != null) b.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player);
        LootParams params = b.create(LootContextParamSets.CHEST);
        for (ItemStack s : seed == 0L ? table.getRandomItems(params) : table.getRandomItems(params, seed)) Block.popResource(level, pos, s);
    }

    /** Hatches every Crawler Sac within {@code seamCrawler.alarmRange} of {@code pos}, once each; returns how many did. */
    public static int alarm(ServerLevel level, BlockPos pos) {
        int range = EndOverhaulConfig.crawlerAlarmRange(), n = 0;
        if (range <= 0) return 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (p.distSqr(pos) > (double) range * range || !level.getBlockState(p).is(ModCaves.CRAWLER_SAC.get())) continue;
            if (CrawlerSacBlock.hatch(level, p.immutable()) != null) n++;
        }
        // a Crystal Hollow's Choir Tree cache rings the tree: its Chime Nests hatch too (plan Dec 21)
        // unless the tree has just sung them to sleep
        if (!io.github.rowena151.endoverhaul.under.CrystalChoir.quiet(level, pos)) n += io.github.rowena151.endoverhaul.under.ChimeNestBlock.alarm(level, pos, io.github.rowena151.endoverhaul.config.UnderConfig.choirHushRange());
        return n;
    }
}
