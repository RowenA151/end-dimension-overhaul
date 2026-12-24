package io.github.rowena151.endoverhaul.fluid;

import io.github.rowena151.endoverhaul.travel.PositionalTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Void tears: the ocean under the End's islands. Falling in carries a player to the Overworld at End ÷ 8,
 * arriving on the surface. The scaled landing, often far from home, is the cost of the fall. A large Void Drifter
 * carries its rider over the tears untouched, as long as the rider's head stays above them. A shallow pool
 * (one block of tears on solid ground, like a Decaying City's floor seep) is only wet: there is nothing to fall into.
 */
public class VoidTearsBlock extends LiquidBlock {
    /**
     * The End's sea level (worldgen/noise_settings/cluster_end.json "sea_level", which must match): the tears fill every
     * open block below it, so their surface is at this height. Low, so from the islands the sea reads as the void.
     */
    public static final int SEA_LEVEL = -56;

    public VoidTearsBlock(FlowingFluid fluid, Properties props) {
        super(fluid, props);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        // Sealed tears (a pool on silt, a Rookery's tear-fall) open on nothing: they lift in a tall fall, and never carry you home.
        if (io.github.rowena151.endoverhaul.fen.VoidTearsLift.sealed(level, pos)) {
            io.github.rowena151.endoverhaul.fen.VoidTearsLift.lift(level, pos, entity);
            return;
        }
        if (level.isClientSide || level.dimension() != Level.END) return;
        // A Void Drifter is the one mount the tears let a rider keep: neither it nor its riders are carried home.
        // (A grown large one: a rider on a small one sits under the surface. A mount riding a Drifter counts too.)
        // Carried over the tears, not under them: a rider whose head is below the surface is taken like anyone on foot.
        if (io.github.rowena151.endoverhaul.entity.VoidDrifter.carries(entity.getRootVehicle())) {
            if (entity instanceof ServerPlayer p) {
                if (submerged(p)) carryHome((ServerLevel) level, p);
            } else for (Entity rider : entity.getIndirectPassengers()) {
                if (rider instanceof ServerPlayer p && submerged(p)) {
                    carryHome((ServerLevel) level, p);
                    break; // the passenger list has changed
                }
            }
            return;
        }
        if (shallow(level, pos) || sealed(level, pos)) return;
        if (entity instanceof ServerPlayer player) carryHome((ServerLevel) level, player);
        // Any other mount in the tears carries its riders in with it, even when their own feet are above the surface.
        else for (Entity rider : entity.getIndirectPassengers()) if (rider instanceof ServerPlayer p) carryHome((ServerLevel) level, p);
    }

    /** Spray where falling tears land on a pool. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
        super.animateTick(state, level, pos, r);
        if (state.getValue(LEVEL) < 8 || !level.getFluidState(pos.below()).isSource()) return;
        for (int i = 0; i < 3; i++) {
            double t = r.nextDouble() * Math.PI * 2, out = 0.45 + 0.25 * r.nextDouble();
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.TEAR_SPRAY.get(), pos.getX() + 0.5 + Math.cos(t) * out, pos.getY() + 0.05, pos.getZ() + 0.5 + Math.sin(t) * out,
                    Math.cos(t) * 0.05, 0.08 + 0.08 * r.nextDouble(), Math.sin(t) * 0.05);
        }
    }

    /** Whether the tears at {@code pos} are a shallow pool: solid ground right under them, not more tears or open void. */
    public static boolean shallow(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState under = level.getBlockState(below);
        return under.getFluidState().isEmpty() && under.isCollisionShapeFullBlock(level, below);
    }

    /** Floors that seal a pool of tears (Void Slate, Weeping Stone): tears on them, above the sea, are only a pool. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> SEALS = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("seals_tears"));

    /**
     * Whether the tears at {@code pos} are a sealed pool (plan Dec 21, the Weeping Grotto's pools and the Deep Breach's
     * catch pool): at most {@code weepingGrotto.sealedPoolDepth} blocks of tears straight down onto a sealing floor
     * ({@link #SEALS}), above the sea. Nothing to fall into, so nobody is carried home.
     */
    public static boolean sealed(Level level, BlockPos pos) {
        if (pos.getY() <= SEA_LEVEL + 2) return false;
        BlockPos.MutableBlockPos m = pos.mutable();
        int depth = io.github.rowena151.endoverhaul.config.UnderConfig.sealedPoolDepth();
        for (int i = 0; i <= depth; i++) {
            m.move(net.minecraft.core.Direction.DOWN);
            BlockState s = level.getBlockState(m);
            if (s.getFluidState().isEmpty()) return s.is(SEALS) && s.isCollisionShapeFullBlock(level, m);
        }
        return false;
    }

    /** Whether an entity's eyes are under void tears: the point at which a Void Drifter's rider is no longer spared. */
    public static boolean submerged(Entity entity) {
        BlockPos eye = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
        net.minecraft.world.level.material.FluidState fluid = entity.level().getFluidState(eye);
        return io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(fluid) && entity.getEyeY() < eye.getY() + fluid.getHeight(entity.level(), eye);
    }

    /**
     * A rider is thrown clear and carried home like anyone else (a ridden Void Drifter is the exception). The trip waits
     * for the end of the current task: the tears are touched in the middle of the player's own step, and the server would
     * finish that step in the Overworld with the End's coordinates and the whole fall, which killed whoever fell in.
     */
    public static void carryHome(ServerLevel end, ServerPlayer player) {
        if (player.isSpectator() || player.isChangingDimension()) return;
        player.server.tell(new net.minecraft.server.TickTask(player.server.getTickCount(), () -> carryHomeNow(end, player)));
    }

    private static void carryHomeNow(ServerLevel end, ServerPlayer player) {
        // Every block of tears touched asks for the trip: the first one makes it.
        if (player.level() != end || !player.isAlive() || player.isRemoved() || player.isSpectator() || player.isChangingDimension()) return;
        ServerLevel ow = player.server.overworld();
        PositionalTravel.to(end, ow, player, player.position(), 1.0).ifPresent(t -> {
            if (player.isPassenger()) player.stopRiding();
            player.changeDimension(t);
        });
    }
}
