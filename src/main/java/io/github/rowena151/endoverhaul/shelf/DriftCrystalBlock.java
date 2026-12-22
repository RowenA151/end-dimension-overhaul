package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The heart of a low-gravity pocket. A grown one on the Crystal Shelf (in the End, outside a domain) holds a field of
 * {@code shelf.fieldRadius}; a placed one holds a smaller field for free inside a placed Dragon Heart's zone (only the
 * {@code shelf.heartCrystals} nearest the Heart are powered), and anywhere else while it has XP fed to it (crouch-use
 * with an empty hand, like a Lift Pad; see {@link DriftCrystalBlockEntity}). A redstone signal switches any crystal's
 * field off. It stands on floors, walls and ceilings, pointing away from what it is on.
 */
public class DriftCrystalBlock extends TooltipBlock implements net.minecraft.world.level.block.EntityBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = net.minecraft.world.level.block.DirectionalBlock.FACING;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty POWERED =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;
    private static final java.util.Map<net.minecraft.core.Direction, VoxelShape> SHAPES = java.util.Map.of(
            net.minecraft.core.Direction.UP, box(3, 0, 3, 13, 15, 13),
            net.minecraft.core.Direction.DOWN, box(3, 1, 3, 13, 16, 13),
            net.minecraft.core.Direction.NORTH, box(3, 3, 1, 13, 13, 16),
            net.minecraft.core.Direction.SOUTH, box(3, 3, 0, 13, 13, 15),
            net.minecraft.core.Direction.WEST, box(1, 3, 3, 16, 13, 13),
            net.minecraft.core.Direction.EAST, box(0, 3, 3, 15, 13, 13));
    /** Grown on the Shelf (set only by world gen). A placed one holds a field only on a Heart or on fed XP; otherwise it is a lamp. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty NATURAL =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("natural");
    /** A placed crystal with stored XP (set by its block entity on the server): it holds its field outside a Heart's zone. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty FUELED =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("fueled");
    /** A placed crystal a Dragon Heart powers (set by its block entity). Only its look reads this; {@link DriftFields} asks the Heart. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty HEART =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("heart");

    public DriftCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false).setValue(FACING, net.minecraft.core.Direction.UP).setValue(POWERED, false)
                .setValue(FUELED, false).setValue(HEART, false));
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace())
                .setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        net.minecraft.core.Direction on = state.getValue(FACING).getOpposite();
        return level.getBlockState(pos.relative(on)).isFaceSturdy(level, pos.relative(on), state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.core.Direction dir, BlockState other, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(this)) DriftFields.forgetPowered();
        // Placed by a structure, /setblock or a piston next to a live signal: start switched off.
        if (!level.isClientSide && !old.is(this) && level.hasNeighborSignal(pos) != state.getValue(POWERED))
            level.setBlock(pos, state.setValue(POWERED, level.hasNeighborSignal(pos)), 2);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this)) {
            DriftFields.forgetPowered();
            // Breaking a fed crystal spills what players fed it (a Hoard Crystal's XP stays in the crystal's light).
            if (level instanceof net.minecraft.server.level.ServerLevel sl && level.getBlockEntity(pos) instanceof DriftCrystalBlockEntity be && be.spillableXp() > 0)
                net.minecraft.world.entity.ExperienceOrb.award(sl, net.minecraft.world.phys.Vec3.atCenterOf(pos), be.spillableXp());
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DriftCrystalBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        // Only a placed crystal runs on XP; a grown one never ticks.
        if (level.isClientSide || state.getValue(NATURAL) || type != io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL_BE.get()) return null;
        return (l, p, s, be) -> DriftCrystalBlockEntity.tick(l, p, s, (DriftCrystalBlockEntity) be);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (state.getValue(NATURAL) || !player.getMainHandItem().isEmpty() && !io.github.rowena151.endoverhaul.gravity.WingsInHand.wings(player.getMainHandItem())) return net.minecraft.world.InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof DriftCrystalBlockEntity be)) return net.minecraft.world.InteractionResult.PASS;
        if (level.isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) feed(level, pos, player, be);
        else report(player, state, be);
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    /** Takes {@code shelf.placedFeedLevels} levels from the player into the crystal (as many as it and the player have room for). */
    public static boolean feed(Level level, BlockPos pos, net.minecraft.world.entity.player.Player player, DriftCrystalBlockEntity be) {
        boolean free = player.getAbilities().instabuild;
        if (!free && player.experienceLevel < 1) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.drift_crystal.no_xp"), true);
            return false;
        }
        int max = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.driftMaxStoredXp();
        if (be.storedXp() >= max) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.drift_crystal.full"), true);
            return false;
        }
        for (int i = 0; i < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.driftFeedLevels(); i++) {
            if (!free && player.experienceLevel < 1 || be.storedXp() >= max) break;
            if (!free) player.giveExperienceLevels(-1);
            int points = player.getXpNeededForNextLevel();
            int took = be.store(points);
            // A nearly full crystal takes only what fits; the rest goes back to the player.
            if (!free && took < points) player.giveExperiencePoints(points - took);
        }
        level.playSound(null, pos, ModSounds.CRYSTAL_HUM.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.2F);
        report(player, level.getBlockState(pos), be);
        return true;
    }

    private static void report(net.minecraft.world.entity.player.Player player, BlockState state, DriftCrystalBlockEntity be) {
        String key = state.hasProperty(POWERED) && state.getValue(POWERED) ? "still" : be.heartPowered() ? "heart" : be.endCrystalPowered() ? "end_crystal" : "xp";
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.drift_crystal." + key, be.storedXp()), true);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block block, BlockPos from, boolean moving) {
        boolean powered = level.hasNeighborSignal(pos);
        if (!level.isClientSide && powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), 2);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) {
        b.add(NATURAL, FACING, POWERED, FUELED, HEART);
    }

    /** Whether it looks alive: the gem floats and its shards circle. A still one lies dull in its cradle. */
    public static boolean works(BlockState state) {
        return !state.getValue(POWERED) && (state.getValue(NATURAL) || state.getValue(FUELED) || state.getValue(HEART));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        // Client side: show the field by the biome, not the lattice (a client on a dedicated server has none).
        if (state.getValue(POWERED)) return;
        double rad;
        if (!state.getValue(NATURAL)) { // a fed placed crystal shows its smaller field
            if (!works(state)) return;
            rad = Math.min(8, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.shelfRadius() * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.heartFieldScale());
        } else {
            if (!level.getBiome(pos).is(io.github.rowena151.endoverhaul.shelf.DriftFields.SHELF_BIOME)) return;
            rad = Math.min(8, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.shelfRadius());
        }
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + 0.5 + (r.nextDouble() * 2 - 1) * rad, z = pos.getZ() + 0.5 + (r.nextDouble() * 2 - 1) * rad;
            double y = pos.getY() + (r.nextDouble() * 2 - 1) * rad * 0.6;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.015 + r.nextDouble() * 0.02, 0);
        }
    }
}
