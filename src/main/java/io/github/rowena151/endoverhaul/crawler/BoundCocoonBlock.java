package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The Bound Cocoon (2026-12-22): where Chainbound Crawlers come from, hung on a chain in a Threshold Keeper's dungeon in
 * place of a spawner. While a player is within {@code cocoonRange} and fewer than {@code cocoonCap} are about it stirs
 * for {@code cocoonStir} ticks, its seams glowing wide ({@link #STIRRING}), then lets one out, light or no light, and
 * rests {@code cocoonRestMin..Max} ticks ({@code crawlerCombat.chainbound}). Break it, or be gone before it opens. Silk
 * Touch moves it; broken without, it gives its chain (its loot table).
 */
public class BoundCocoonBlock extends Block {
    public static final BooleanProperty STIRRING = BooleanProperty.create("stirring");
    /** The boxes of its model (scripts/crawler-nests.py COCOON). */
    public static final VoxelShape SHAPE = Shapes.or(Block.box(6, 14, 6, 10, 16, 10), Block.box(4, 11, 4, 12, 14, 12), Block.box(2, 3, 2, 14, 11, 14),
            Block.box(4, 1, 4, 12, 3, 12), Block.box(6, 0, 6, 10, 1, 10));
    /** How often an idle cocoon looks for a player, ticks. */
    private static final int LOOK = 40;

    public BoundCocoonBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(STIRRING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STIRRING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return false;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, LOOK);
    }

    /** One that lost its scheduled tick (placed by a structure or a command that skips updates) picks it up again. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, LOOK);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STIRRING)) {
            level.setBlock(pos, state.setValue(STIRRING, false), Block.UPDATE_CLIENTS);
            boolean out = hatch(level, pos) != null;
            int lo = CrawlerCombatConfig.cocoonRestMin(), hi = Math.max(lo, CrawlerCombatConfig.cocoonRestMax());
            level.scheduleTick(pos, this, out ? lo + random.nextInt(hi - lo + 1) : LOOK);
        } else if (wakes(level, pos)) {
            level.setBlock(pos, state.setValue(STIRRING, true), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, ModSounds.CHAINBOUND_STIR.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            level.scheduleTick(pos, this, CrawlerCombatConfig.cocoonStir());
        } else {
            level.scheduleTick(pos, this, LOOK);
        }
    }

    /** Is there a player near, room for one more and a way out? */
    public static boolean wakes(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return false;
        if (!level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, CrawlerCombatConfig.cocoonRange())) return false;
        return level.getEntitiesOfClass(ChainboundCrawler.class, new AABB(pos).inflate(CrawlerCombatConfig.cocoonRange()), Entity::isAlive).size() < CrawlerCombatConfig.cocoonCap()
                && exit(level, pos) != null;
    }

    /** Lets one out if it may (see {@link #wakes}); returns it or null. Public for tests. */
    @Nullable
    public static ChainboundCrawler hatch(ServerLevel level, BlockPos pos) {
        if (!wakes(level, pos)) return null;
        BlockPos exit = exit(level, pos);
        ChainboundCrawler c = ModKeeperCompanions.CHAINBOUND_CRAWLER.get().create(level);
        if (exit == null || c == null) return null;
        c.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
        if (!EventHooks.checkSpawnPosition(c, level, MobSpawnType.SPAWNER)) return null;
        EventHooks.finalizeMobSpawn(c, level, level.getCurrentDifficultyAt(exit), MobSpawnType.SPAWNER, null);
        if (c.isSpawnCancelled()) return null;
        c.roused();
        level.addFreshEntity(c);
        level.playSound(null, pos, ModSounds.CHAINBOUND_HATCH.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 24, 0.3, 0.2, 0.3, 0.05);
        return c;
    }

    /** The cell it opens onto, below it first, with room for a grown Crawler (clear of walls), or null. */
    @Nullable
    private static BlockPos exit(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockPos q = pos.relative(d);
            if (d == Direction.UP || !level.getBlockState(q).getCollisionShape(level, q).isEmpty() || !level.getFluidState(q).isEmpty()) continue;
            // a hair of slack: beside the cocoon it brushes its shell
            AABB room = ModKeeperCompanions.CHAINBOUND_CRAWLER.get().getSpawnAABB(q.getX() + 0.5, q.getY(), q.getZ() + 0.5).deflate(0.05, 0.01, 0.05);
            if (level.noCollision(room)) return q;
        }
        return null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(STIRRING)) return;
        for (int i = 0; i < 3; i++) {
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() - 0.05,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0, 0);
        }
    }
}
