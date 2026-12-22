package io.github.rowena151.endoverhaul.moth;

import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.config.CocoonConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Moth Cocoon (Rowen 2026-12-22: "rework how you get it, less reliance on an end city, maybe even turning a mob into
 * the item"): a well-fed Chorus Moth hangs itself on a wall ({@link ChorusMoth}'s CocoonGoal) and turns into an Elytra.
 * It grows by random ticks over three stages ({@link #STAGE}), {@link #LIT} and at full speed where there is life, dim
 * and slow elsewhere, and opens at {@link #OPEN} on the finished wings: use it, or break it, to take them. Broken before
 * that, the moth inside flies off, still fed, and hangs itself up anew; Silk Touch takes the cocoon with its moth.
 *
 * <p>An End Ship has an open one where vanilla hangs an item frame; a Decaying City's is {@link #WORN}, and its Elytra as
 * damaged as {@code cities.elytraDurability} says. All its state is in the block state, so it needs no block entity.
 */
public class MothCocoonBlock extends HorizontalDirectionalBlock {
    public static final com.mojang.serialization.MapCodec<MothCocoonBlock> CODEC = simpleCodec(MothCocoonBlock::new);
    /** Away from the wall it hangs on. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final int OPEN = 3;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, OPEN);
    public static final BooleanProperty LIT = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    public static final BooleanProperty WORN = BooleanProperty.create("worn");
    /** Average ticks between two random ticks of a block at randomTickSpeed 3: 4096 blocks a section, 3 picked a tick. */
    private static final double RANDOM_TICK_EVERY = 4096 / 3.0;
    /** The moth's pale dust, as it puffs on a flower. */
    public static final DustParticleOptions DUST = new DustParticleOptions(new org.joml.Vector3f(0.86F, 0.78F, 0.96F), 0.7F);

    /** By stage, for a cocoon facing north (its wall to the south), then turned to each side. */
    private static final VoxelShape[][] SHAPES = new VoxelShape[OPEN + 1][4];

    static {
        double[][] boxes = {{5, 6, 11, 11, 16, 16}, {4, 3, 10, 12, 16, 16}, {3, 0, 9, 13, 16, 16}, {0, 0, 12, 16, 16, 16}};
        for (int s = 0; s <= OPEN; s++) {
            double[] b = boxes[s];
            for (Direction d : Direction.Plane.HORIZONTAL)
                SHAPES[s][d.get2DDataValue()] = switch (d) {
                    case SOUTH -> box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
                    case EAST -> box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
                    case WEST -> box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
                    default -> box(b[0], b[1], b[2], b[3], b[4], b[5]);
                };
        }
    }

    public MothCocoonBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, 0).setValue(LIT, false).setValue(WORN, false));
    }

    @Override
    protected com.mojang.serialization.MapCodec<MothCocoonBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, STAGE, LIT, WORN);
    }

    public static int light(BlockState s) {
        return s.getValue(STAGE) == OPEN ? CocoonConfig.openGlow() : s.getValue(LIT) ? CocoonConfig.glow() : 0;
    }

    /** Whether there is life enough here for a cocoon to glow and grow at full speed. */
    public static boolean lively(ServerLevel level, BlockPos pos) {
        return Domains.life(level, pos.getX(), pos.getZ()) >= CocoonConfig.lifeNeeded();
    }

    // ---- where it hangs ----

    /** Whether a cocoon facing {@code facing} has a wall to hang on at {@code pos}. */
    public static boolean hangs(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        return hangs(level, pos, s.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == s.getValue(FACING).getOpposite() && !s.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(s, side, neighbour, level, pos, neighbourPos);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        for (Direction d : ctx.getNearestLookingDirections()) {
            if (!d.getAxis().isHorizontal()) continue;
            BlockState s = defaultBlockState().setValue(FACING, d.getOpposite());
            if (!s.canSurvive(ctx.getLevel(), ctx.getClickedPos())) continue;
            return s.setValue(LIT, ctx.getLevel() instanceof ServerLevel level && lively(level, ctx.getClickedPos()));
        }
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[s.getValue(STAGE)][s.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    // ---- growing ----

    @Override
    protected boolean isRandomlyTicking(BlockState s) {
        return s.getValue(STAGE) < OPEN;
    }

    /** Chance one random tick brings the next stage. */
    public static double chance(boolean lit) {
        return RANDOM_TICK_EVERY * OPEN / (CocoonConfig.growthTicks() * (lit ? 1 : CocoonConfig.quietSlow()));
    }

    @Override
    protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
        boolean lit = lively(level, pos);
        if (lit != s.getValue(LIT)) level.setBlockAndUpdate(pos, s = s.setValue(LIT, lit));
        if (r.nextDouble() < chance(lit)) grow(level, pos, s);
    }

    /** The next stage; the last splits it open on the wings. Public for tests. */
    public static void grow(ServerLevel level, BlockPos pos, BlockState s) {
        int next = Math.min(OPEN, s.getValue(STAGE) + 1);
        level.setBlockAndUpdate(pos, s.setValue(STAGE, next));
        level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
        if (next == OPEN) {
            level.playSound(null, pos, ModSounds.MOTH_COCOON_OPEN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            dust(level, pos, 24);
        } else level.playSound(null, pos, ModSounds.MOTH_COCOON_SPIN.get(), SoundSource.BLOCKS, 0.6F, 0.9F);
    }

    /** Pale dust off the cocoon. */
    static void dust(ServerLevel level, BlockPos pos, int n) {
        level.sendParticles(DUST, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, n, 0.3, 0.35, 0.3, 0.02);
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (s.getValue(STAGE) < OPEN && s.getValue(LIT) && r.nextInt(8) == 0)
            level.addParticle(DUST, pos.getX() + r.nextDouble(), pos.getY() + 0.1, pos.getZ() + r.nextDouble(), 0, -0.01, 0);
    }

    // ---- taking the wings ----

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (s.getValue(STAGE) < OPEN || !player.mayBuild()) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl) {
            List<ItemStack> wings = Block.getDrops(s, sl, pos, null, player, ItemStack.EMPTY);
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
            level.playSound(null, pos, ModSounds.MOTH_COCOON_TAKE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            dust(sl, pos, 10);
            for (ItemStack w : wings) net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, w);
            ModAdvancements.moment(player, Moment.WINGS_TAKEN);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState s, @Nullable BlockEntity be, ItemStack tool) {
        super.playerDestroy(level, player, pos, s, be, tool);
        if (s.getValue(STAGE) == OPEN) ModAdvancements.moment(player, Moment.WINGS_TAKEN);
    }

    /** What its loot table gives, the Elytra of a {@link #WORN} one damaged. */
    @Override
    protected List<ItemStack> getDrops(BlockState s, LootParams.Builder params) {
        List<ItemStack> out = super.getDrops(s, params);
        if (s.getValue(WORN)) for (ItemStack w : out) if (w.is(Items.ELYTRA)) wear(w, params.getLevel().random);
        return out;
    }

    /** The wear of a wrecked ship's Elytra: {@code cities.elytraDurability} of it left, give or take {@code elytraSpread}. */
    private static void wear(ItemStack elytra, RandomSource r) {
        int max = elytra.getMaxDamage();
        double spread = EndOverhaulConfig.cityElytraSpread();
        double left = EndOverhaulConfig.cityElytraDurability() * (1 - spread + 2 * spread * r.nextDouble());
        elytra.setDamageValue(Math.max(0, Math.min(max - 1, max - (int) Math.round(max * left))));
    }

    /** Broken before it opened, without Silk Touch: the moth inside flies off, still fed. */
    @Override
    protected void spawnAfterBreak(BlockState s, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(s, level, pos, tool, dropXp);
        if (s.getValue(STAGE) == OPEN || !level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) return;
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) return;
        ChorusMoth m = ModPrey.CHORUS_MOTH.get().create(level);
        if (m == null) return;
        m.moveTo(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, s.getValue(FACING).toYRot(), 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
        m.setMeals(Math.max(1, CocoonConfig.meals()));
        m.setPersistenceRequired();
        level.addFreshEntity(m);
    }
}
