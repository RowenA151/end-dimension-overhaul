package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Chime Nest (plan Dec 21, Crystal Hollow): Calcite-white webbing with lilac eggs, found in the hollow's calcite pods.
 * It keeps up to {@code nestCap} Chime Crawlers (those within {@code nestRange}), fed or alarmed up to {@code nestCrowd}. Feed it {@code breedCount} Amethyst
 * Shards and after {@code breedCooldown} ticks it lays an egg ({@link #EGG}); the egg hatches {@code eggHatchTicks}
 * later onto a face darker than the crawlers' light limit, under the cap, as a persistent, fully hostile crawler. Now
 * and then it also hatches one on its own while a player is near (more often where the dragons around are gone).
 * Silk Touch moves it; broken without, it gives string and shards (its loot table).
 */
public class ChimeNestBlock extends Block {
    public static final BooleanProperty FED = BooleanProperty.create("fed");
    public static final BooleanProperty EGG = BooleanProperty.create("egg");

    public ChimeNestBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FED, false).setValue(EGG, false).setValue(Nests.KEPT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FED, EGG, Nests.KEPT);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(Nests.KEPT, true);
    }

    /** One moved with an egg on the way goes on with it. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (old.is(this) || level.isClientSide) return;
        if (state.getValue(FED)) level.scheduleTick(pos, this, UnderConfig.breedCooldown());
        else if (state.getValue(EGG)) level.scheduleTick(pos, this, UnderConfig.eggHatchTicks());
    }

    /** A hair short of a full block, so faces of eggs that stick out are lit from here and not black from the wall beside it. */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                           net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock.NEST_SHAPE;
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

    /** String and shards from the broken webbing, unless Silk Touch moved the nest (its loot table drops the nest then). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) return;
        var silk = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH);
        if (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) return;
        int lo = UnderConfig.nestStringMin(), n = lo + level.random.nextInt(UnderConfig.nestStringMax() - lo + 1);
        int shards = level.random.nextInt(UnderConfig.nestShardMax() + 1);
        if (n > 0) popResource(level, pos, new ItemStack(Items.STRING, n));
        if (shards > 0) popResource(level, pos, new ItemStack(Items.AMETHYST_SHARD, shards));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.AMETHYST_SHARD) || state.getValue(FED) || state.getValue(EGG)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        int need = UnderConfig.breedCount();
        if (stack.getCount() < need && !player.getAbilities().instabuild) return ItemInteractionResult.FAIL;
        if (!level.isClientSide) {
            feed((ServerLevel) level, pos);
            stack.consume(need, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Fed: the egg comes after {@code breedCooldown}. Public for tests. */
    public static void feed(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        level.setBlockAndUpdate(pos, s.setValue(FED, true));
        level.scheduleTick(pos, s.getBlock(), UnderConfig.breedCooldown());
        level.playSound(null, pos, ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 1.0F, 1.2F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (state.getValue(FED)) {
            level.setBlockAndUpdate(pos, state.setValue(FED, false).setValue(EGG, true));
            level.scheduleTick(pos, this, UnderConfig.eggHatchTicks());
        } else if (state.getValue(EGG)) {
            if (hatch(level, pos, true) != null) level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(EGG, false));
            else level.scheduleTick(pos, this, Math.max(20, UnderConfig.eggHatchTicks() / 4));
        }
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (Nests.kept(state)) return; // only wild ones hatch unfed
        double c = UnderConfig.nestHatchChance() * (DeepLife.quiet(level, pos) ? UnderConfig.quietHatchMultiplier() : 1.0);
        if (r.nextDouble() < c && level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32) && !CrystalChoir.quiet(level, pos)) hatch(level, pos, false);
    }

    /**
     * Hatches a Chime Crawler onto a dark face if the nest is under its cap; {@code bred} ones are grown and persistent,
     * wild ones are hatchlings. Returns it or null. Public for tests.
     */
    @Nullable
    public static ChimeCrawler hatch(ServerLevel level, BlockPos pos, boolean bred) {
        return hatch(level, pos, bred, bred ? UnderConfig.nestCrowd() : UnderConfig.nestCap());
    }

    @Nullable
    private static ChimeCrawler hatch(ServerLevel level, BlockPos pos, boolean bred, int cap) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return null;
        int r = UnderConfig.nestRange();
        if (level.getEntitiesOfClass(ChimeCrawler.class, new AABB(pos).inflate(r), c -> c.isAlive() && !c.isTuned()).size() >= cap) return null;
        BlockPos exit = null;
        for (Direction d : Direction.values()) {
            BlockPos q = pos.relative(d);
            if (d != Direction.UP && level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getFluidState(q).isEmpty() && !SeamCrawler.isBright(level, q)) {
                exit = q;
                break;
            }
        }
        if (exit == null) return null;
        ChimeCrawler c = ModUnder.CHIME_CRAWLER.get().create(level);
        if (c == null) return null;
        c.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(c, level, level.getCurrentDifficultyAt(exit), bred ? MobSpawnType.BREEDING : MobSpawnType.SPAWNER, null);
        if (c.isSpawnCancelled()) return null;
        if (bred) c.setPersistenceRequired();
        else c.setHatchling(true);
        level.addFreshEntity(c);
        level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
        return c;
    }

    /** A Choir Tree's cache was broken: every nest within {@code range} hatches at once (dark faces and caps still hold). */
    public static int alarm(ServerLevel level, BlockPos pos, int range) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range)))
            if (level.getBlockState(p).is(ModUnder.CHIME_NEST.get()) && !Nests.kept(level.getBlockState(p)) && hatch(level, p.immutable(), false, UnderConfig.nestCrowd()) != null) n++;
        return n;
    }
}
