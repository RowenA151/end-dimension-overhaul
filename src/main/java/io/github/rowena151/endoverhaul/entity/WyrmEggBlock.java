package io.github.rowena151.endoverhaul.entity;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A Wyrm Egg: laid by two Wyrms in the crown of a large chorus tree in an old domain ({@link WyrmNests}). It cracks in
 * three stages over {@code wyrmEggs.hatchTicks}, counted only while it lies in the End in a living domain or a Heart's
 * zone, then hatches one or two hatchling Wyrms that coil round the tree. Breaking it gives nothing; Silk Touch moves it
 * (its loot table), but a moved egg still hatches only there. An egg a player sets down is {@link #TENDED}: its
 * hatchlings are tended Wyrms ({@link Wyrm#isTended}), kept for good and homed on the egg's spot.
 */
public class WyrmEggBlock extends Block {
    public static final MapCodec<WyrmEggBlock> CODEC = simpleCodec(WyrmEggBlock::new);
    public static final IntegerProperty HATCH = BlockStateProperties.HATCH;
    /** Set down by a player (not laid by Wyrms): its hatchlings are tended. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty TENDED =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("tended");
    /** Generated in a Wyrm Clutch: it never hatches; while it lies there the clutch gives life round it ({@link io.github.rowena151.endoverhaul.chorus.WyrmClutches}). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty BROOD =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("brood");
    /** Set by world gen, which can't start the clock itself: a tick it asks for runs as soon as the chunk does. That first tick starts the clock. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty FRESH =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("fresh");
    public static final int MAX_HATCH = 2;
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 2.0, 15.0, 16.0, 14.0);

    public WyrmEggBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(HATCH, 0).setValue(TENDED, false).setValue(BROOD, false).setValue(FRESH, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(HATCH, TENDED, BROOD, FRESH);
    }

    /** Set down by hand: tended. */
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(TENDED, true);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Ticks between one crack and the next. */
    static int stage() {
        return Math.max(1, EndOverhaulConfig.wyrmEggHatchTicks() / (MAX_HATCH + 1));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide && !state.getValue(BROOD)) level.scheduleTick(pos, this, stage());
    }

    /** A wild egg broken in the sky, where the Wyrms keep their brood: those near it turn on whoever did it. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (level instanceof ServerLevel sl && !state.getValue(TENDED) && !state.getValue(BROOD)
                && io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, Vec3.atCenterOf(pos))) guard(sl, pos, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Sets the nearest grown, wild Wyrms on {@code thief}, at most {@code skyLife.eggGuards} (none in Peaceful, nor a Wyrm someone named or leashed); returns how many. Public for tests. */
    public static int guard(ServerLevel level, BlockPos pos, net.minecraft.world.entity.player.Player thief) {
        int n = defend(level, pos, thief);
        if (n > 0) io.github.rowena151.endoverhaul.ModAdvancements.moment(thief, io.github.rowena151.endoverhaul.advancement.Moment.BROOD_ROBBED);
        return n;
    }

    /** As {@link #guard}, for what only looks like an egg: nothing was robbed. */
    public static int defend(ServerLevel level, BlockPos pos, net.minecraft.world.entity.player.Player thief) {
        if (thief.isSpectator() || thief.getAbilities().instabuild || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return 0;
        double range = io.github.rowena151.endoverhaul.config.SkyLifeConfig.eggGuardRange();
        Vec3 at = Vec3.atCenterOf(pos);
        List<Wyrm> near = level.getEntitiesOfClass(Wyrm.class, new net.minecraft.world.phys.AABB(pos).inflate(range),
                w -> w.isAlive() && !w.isTended() && !w.isHatchling() && !w.isFalling() && !w.isLeashed() && !w.hasCustomName() && w.distanceToSqr(at) <= range * range);
        near.sort(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(at)));
        int n = Math.min(near.size(), io.github.rowena151.endoverhaul.config.SkyLifeConfig.eggGuards());
        for (int i = 0; i < n; i++) near.get(i).provoke(thief);
        return n;
    }

    /** A brood egg taken or broken: its clutch counts its eggs again at once. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (state.getValue(BROOD) && !now.is(this) && level instanceof ServerLevel sl) io.github.rowena151.endoverhaul.chorus.WyrmClutches.forget(sl, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(FRESH)) {
            level.setBlock(pos, state.setValue(FRESH, false), Block.UPDATE_CLIENTS); // onPlace schedules the first crack
            return;
        }
        if (!advance(level, pos)) level.scheduleTick(pos, this, stage()); // no breath here: it waits, cold
    }

    /**
     * Whether an egg at {@code pos} can grow: it lies in the End, in a living domain, a Heart's zone or the sky. A Heart counts
     * in its own level, so without the End check an egg would hatch beside a Heart in the Overworld. The superflat
     * game-test world stands in for the End there (as in {@link WyrmNests#oldLivingDomain}).
     */
    public static boolean warm(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Level.END) return io.github.rowena151.endoverhaul.skylife.SkyHold.holds(level, Vec3.atCenterOf(pos));
        return level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer && Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos));
    }

    /** One stage on, if the egg is warm: a crack, or at the last stage the hatching. False if it stayed cold. Public for tests. */
    public static boolean advance(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof WyrmEggBlock) || state.getValue(BROOD) || !warm(level, pos)) return false;
        int h = state.getValue(HATCH);
        if (h < MAX_HATCH) {
            level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_EGG_CRACK.get(), SoundSource.BLOCKS, 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
            level.setBlock(pos, state.setValue(HATCH, h + 1), Block.UPDATE_CLIENTS); // onPlace schedules the next stage
        } else hatch(level, pos);
        return true;
    }

    /**
     * Hatches the egg at once: hatchlings whose home is the egg's place in the crown, each where it has room and through
     * the finalize event (as Crawler Sacs do), so other mods and datapacks can adjust or cancel one. Returns them.
     */
    public static List<Wyrm> hatch(ServerLevel level, BlockPos pos) {
        List<Wyrm> out = new ArrayList<>();
        boolean tended = level.getBlockState(pos).getOptionalValue(TENDED).orElse(false);
        level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_EGG_HATCH.get(), SoundSource.BLOCKS, 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
        level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
        level.removeBlock(pos, false);
        int lo = EndOverhaulConfig.wyrmEggHatchMin(), hi = EndOverhaulConfig.wyrmEggHatchMax();
        int n = lo + level.random.nextInt(hi - lo + 1);
        Vec3 c = Vec3.atCenterOf(pos);
        for (int i = 0; i < n; i++) {
            Wyrm w = ModWyrms.WYRM.get().create(level);
            if (w == null) break;
            w.setHatchling(true, pos);
            if (tended) w.setTended(pos);
            float yaw = level.random.nextFloat() * 360.0F;
            w.moveTo(c.x + (level.random.nextDouble() - 0.5), c.y, c.z + (level.random.nextDouble() - 0.5), yaw, 0.0F);
            if (!level.noCollision(w)) {
                w.moveTo(c.x, pos.getY(), c.z, yaw, 0.0F); // the egg's own block, which is open now
                if (!level.noCollision(w)) continue;
            }
            EventHooks.finalizeMobSpawn(w, level, level.getCurrentDifficultyAt(pos), MobSpawnType.BREEDING, null);
            if (w.isSpawnCancelled()) continue;
            if (level.addFreshEntity(w)) out.add(w);
        }
        return out;
    }
}
