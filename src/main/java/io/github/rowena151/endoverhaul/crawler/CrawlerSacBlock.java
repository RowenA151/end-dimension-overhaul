package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A Crawler Sac: a cluster of pale eggs stuck in an End cave wall, a natural spawner. Now and then (a random tick,
 * {@code seamCrawler.hatchChance}) while a player is near, the face it opens onto is dark and few crawlers are about,
 * it hatches a Seam Crawler hatchling out of one of its eggs ({@link #EGGS}, shown on the block). In the wild they grow back,
 * about one a day; a sac somebody set down lays more only when fed raw meat. Like
 * a beehive (Rowen 2026-12-22): shears cut {@code sacShearMin..Max} string from a full one, and its eggs hatch at whoever
 * did it unless smoke calms it or its faces are lit; fire drives hatchlings out burning, and it burns away. Breaking it gives {@code seamCrawler.sacStringMin..Max} string; Silk Touch moves it
 * (its loot table). Near a sealed seam cache, breaking the cache hatches every sac at once ({@link SeamCaches#alarm}).
 */
public class CrawlerSacBlock extends Block implements Nests.Shearable {
    public static final int FULL = 3;
    /** Clutches of eggs left in it. */
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, FULL);

    /** The solid shape of a nest set in a wall (this and the Chime Nest). */
    public static final net.minecraft.world.phys.shapes.VoxelShape NEST_SHAPE = Block.box(0, 0, 0, 16, 15.9, 16);

    public CrawlerSacBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(EGGS, FULL).setValue(Nests.KEPT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(EGGS, Nests.KEPT);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(Nests.KEPT, true);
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
        if (Nests.burning(level, pos)) return;
        if (!Nests.kept(state) && state.getValue(EGGS) < FULL && random.nextDouble() < HomesConfig.sacEggChance()) {
            level.setBlockAndUpdate(pos, state.setValue(EGGS, state.getValue(EGGS) + 1));
            return;
        }
        if (random.nextDouble() < EndOverhaulConfig.crawlerHatchChance()) hatch(level, pos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Tags.Items.FOODS_RAW_MEAT) && state.getValue(EGGS) < FULL) {
            if (level instanceof ServerLevel sl) {
                feed(sl, pos, stack);
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) || state.getValue(EGGS) < FULL) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel sl && harvest(sl, pos, player)) stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Raw meat makes it lay one egg more: the only way a sac someone set down gets its eggs back. Public for tests. */
    public static void feed(ServerLevel level, BlockPos pos, ItemStack meat) {
        BlockState s = level.getBlockState(pos);
        level.setBlockAndUpdate(pos, s.setValue(EGGS, Math.min(FULL, s.getValue(EGGS) + 1)));
        level.playSound(null, pos, s.getSoundType(level, pos, null).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, meat.copyWithCount(1)), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.03);
    }

    /** Shears a full sac: string, and the eggs are gone; those that can ({@link #hatch}) hatch and go for whoever did it. */
    @Override
    public boolean harvest(ServerLevel level, BlockPos pos, @Nullable Entity who) {
        BlockState s = level.getBlockState(pos);
        if (!s.is(this) || s.getValue(EGGS) < FULL) return false;
        for (int i = 0; i < FULL; i++) {
            SeamCrawler c = hatchOne(level, pos);
            if (c == null) break;
            if (who instanceof LivingEntity e && SeamCrawler.fair(e)) c.setTarget(e);
        }
        Nests.tear(level, pos);
        level.setBlockAndUpdate(pos, s.setValue(EGGS, 0));
        int lo = EndOverhaulConfig.crawlerSacShearMin(), n = lo + level.random.nextInt(EndOverhaulConfig.crawlerSacShearMax() - lo + 1);
        Direction out = Nests.exit(level, pos);
        if (n > 0) {
            ItemStack string = new ItemStack(Items.STRING, n);
            if (out == null) popResource(level, pos, string);
            else popResourceFromFace(level, pos, out, string);
        }
        level.playSound(null, pos, ModSounds.NEST_HARVEST.get(), SoundSource.BLOCKS, 1.0F, 0.9F);
        level.gameEvent(who, GameEvent.SHEAR, pos);
        return true;
    }

    /** Set where a fire already burns: a tick later, when its item has given it its eggs. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && !level.isClientSide && Nests.burning(level, pos)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Nests.burning(level, pos)) driveOut(level, pos);
    }

    /** Fire beside it: what is in the eggs scrambles out alight, light or no light, before the webbing burns. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (level instanceof ServerLevel sl && state.getValue(EGGS) > 0 && Nests.burning(level, pos)) driveOut(sl, pos);
    }

    /** One burning hatchling for each egg left; returns how many came out (none in Peaceful, with doMobSpawning off or walled in). Public for tests. */
    public static int driveOut(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof CrawlerSacBlock) || s.getValue(EGGS) == 0) return 0;
        Nests.tear(level, pos);
        level.setBlockAndUpdate(pos, s.setValue(EGGS, 0));
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 24, 0.5, 0.5, 0.5, 0.04);
        Direction d = Nests.exit(level, pos);
        if (d == null || !maySpawn(level)) return 0;
        int n = 0;
        for (int i = 0; i < s.getValue(EGGS); i++) {
            SeamCrawler c = emerge(level, pos.relative(d), false);
            if (c == null) continue;
            c.setRemainingFireTicks(EndOverhaulConfig.crawlerSacBurnTicks());
            n++;
        }
        return n;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile shot) {
        Nests.struck(level, hit, shot);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** A comparator reads its eggs. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(EGGS);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        Nests.smokeWisp(level, pos, r);
    }

    private static boolean maySpawn(ServerLevel level) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
    }

    /**
     * Hatches one of its eggs if the conditions hold (chance aside; never while smoke calms it); returns the hatchling or null. Public for tests. Spawning rules
     * as for natural crawlers: doMobSpawning, the crawler cap within {@code seamCrawler.spawnRange}, and the spawn
     * position and finalize events, so other mods and datapacks can veto or adjust a hatchling.
     */
    @Nullable
    public static SeamCrawler hatch(ServerLevel level, BlockPos pos) {
        SeamCrawler c = hatchOne(level, pos);
        if (c != null) Nests.tear(level, pos);
        return c;
    }

    @Nullable
    private static SeamCrawler hatchOne(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof CrawlerSacBlock) || s.getValue(EGGS) == 0 || !maySpawn(level) || Nests.smoked(level, pos)) return null;
        int range = EndOverhaulConfig.crawlerHatchRange();
        if (!level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, range)) return null;
        if (level.getEntitiesOfClass(SeamCrawler.class, new AABB(pos).inflate(8), Entity::isAlive).size() >= EndOverhaulConfig.crawlerHatchCap()) return null;
        if (SeamCrawlerSpawner.crawlersNear(level, pos) >= EndOverhaulConfig.crawlerSpawnCap()) return null;
        BlockPos exit = darkExit(level, pos);
        if (exit == null) return null;
        SeamCrawler c = emerge(level, exit, true);
        if (c == null) return null;
        if (Nests.kept(s)) c.setPersistenceRequired(); // somebody fed it for this one
        level.setBlockAndUpdate(pos, s.setValue(EGGS, s.getValue(EGGS) - 1));
        return c;
    }

    /** A new hatchling at {@code exit}, or null if a spawn event stops it; {@code rules}: natural spawn rules (light) hold too. */
    @Nullable
    private static SeamCrawler emerge(ServerLevel level, BlockPos exit, boolean rules) {
        SeamCrawler c = ModCaves.SEAM_CRAWLER.get().create(level);
        if (c == null) return null;
        c.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
        if (rules && !EventHooks.checkSpawnPosition(c, level, MobSpawnType.SPAWNER)) return null;
        EventHooks.finalizeMobSpawn(c, level, level.getCurrentDifficultyAt(exit), MobSpawnType.SPAWNER, null);
        if (c.isSpawnCancelled()) return null;
        c.setHatchling(true);
        level.addFreshEntity(c);
        return c;
    }

    /** Whether shears on it wake nothing: smoke reaches it, or every open face is lit. */
    public static boolean calm(ServerLevel level, BlockPos pos) {
        return Nests.smoked(level, pos) || darkExit(level, pos) == null;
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
