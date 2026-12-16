package io.github.rowena151.endoverhaul.tear;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A Dimensional Tear (placed features): a vertical slash in reality, three blocks tall, that points toward the First.
 * Inert: it can't be mined, pushed or blown up. Walking through it shifts a player's coordinates a little, and a moment
 * later they are put right. Framed in Crying Obsidian and given a fresh Rift Gate it opens into a Dead Lattice pocket
 * (see TearFraming); an empty hand on it, or Jade, says which of those it is waiting for.
 */
public class DimensionalTearBlock extends Block {
    public static final MapCodec<DimensionalTearBlock> CODEC = simpleCodec(DimensionalTearBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_SHAPE = Block.box(0, 0, 7, 16, 16, 9), Z_SHAPE = Block.box(7, 0, 0, 9, 16, 16);

    /** Players shifted by a tear: where, the shift to undo, and when. */
    private record Skip(net.minecraft.resources.ResourceKey<Level> level, Vec3 by, long at) {}

    private static final Map<UUID, Skip> SKIPS = new HashMap<>();
    /** Players just put right, and until when no tear shifts them again (else standing in one would loop). */
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    public DimensionalTearBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    /** Given one half of a pair inside a frame, a tear opens into a fixed pocket portal (see TearFraming). */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (!TearFraming.opens(stack)) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Answered the same on both sides (the frame check only reads blocks); FAIL also keeps the gate from placing itself.
        if (!player.mayBuild() || !TearFraming.canOpen(level, pos)) {
            if (!level.isClientSide && player.mayBuild())
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.tear.unframed"), true);
            return net.minecraft.world.ItemInteractionResult.FAIL;
        }
        if (level instanceof ServerLevel sl && TearFraming.open(sl, pos) && !player.getAbilities().instabuild) stack.shrink(1);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Playtest ("what does the dimensional tear even do"): an empty hand on a tear says what it is waiting for, a frame
     * or, once framed, a Rift Gate. Only an empty hand, so frame blocks can still be set against it.
     */
    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return net.minecraft.world.InteractionResult.PASS;
        if (!level.isClientSide) player.displayClientMessage(net.minecraft.network.chat.Component.translatable(hintKey(level, pos)), true);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What the tear at {@code pos} needs next: a frame, a Rift Gate, or (in the Dead Lattice) nothing can open it. */
    public static String hintKey(Level level, BlockPos pos) {
        if (io.github.rowena151.endoverhaul.deadlattice.DeadLattice.isDead(level)) return "message.endoverhaul.tear.hint.dead";
        return TearFraming.framed(level, TearFraming.column(level, pos)) ? "message.endoverhaul.tear.hint.framed" : "message.endoverhaul.tear.hint.bare";
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel sl) || !(entity instanceof ServerPlayer p) || p.isSpectator()) return;
        if (SKIPS.containsKey(p.getUUID()) || p.isPassenger()) return;
        Long rest = RESTING.get(p.getUUID());
        if (rest != null && sl.getGameTime() < rest) return;
        skip(sl, p, state.getValue(AXIS));
    }

    /** Shifts {@code p} a block or two along the tear's face, if there is room, to be put back shortly. Public for tests. */
    public static boolean skip(ServerLevel level, ServerPlayer p, Direction.Axis axis) {
        RandomSource r = level.random;
        double d = EndOverhaulConfig.tearSkip() * (0.5 + r.nextDouble() * 0.5) * (r.nextBoolean() ? 1 : -1);
        Vec3 by = axis == Direction.Axis.Z ? new Vec3(0, 0, d) : new Vec3(d, 0, 0);
        if (!clear(level, p, by)) return false;
        p.teleportRelative(by.x, 0, by.z); // relative: keeps the player's speed, gliders included
        level.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.3F, 1.8F);
        SKIPS.put(p.getUUID(), new Skip(level.dimension(), by, level.getGameTime() + EndOverhaulConfig.tearCorrectTicks()));
        return true;
    }

    /** Room all along the way, not just at the end, so a shift never passes through a wall. */
    private static boolean clear(ServerLevel level, ServerPlayer p, Vec3 by) {
        int steps = Math.max(1, (int) Math.ceil(by.length() / 0.25));
        for (int i = 1; i <= steps; i++)
            if (!level.noCollision(p, p.getBoundingBox().move(by.scale(i / (double) steps)))) return false;
        return true;
    }

    public static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e) {
        SKIPS.clear();
        RESTING.clear();
    }

    /** Puts right whoever a tear shifted, once their moment has passed. */
    private static final int REST_TICKS = 40;

    public static void onServerTick(ServerTickEvent.Post e) {
        if (!RESTING.isEmpty() && e.getServer().getTickCount() % 200 == 0) {
            long now = e.getServer().overworld().getGameTime();
            RESTING.values().removeIf(t -> t < now);
        }
        if (SKIPS.isEmpty()) return;
        var it = SKIPS.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            ServerLevel level = p.serverLevel();
            if (level.getGameTime() < en.getValue().at()) continue;
            it.remove();
            RESTING.put(p.getUUID(), level.getGameTime() + REST_TICKS);
            // Gone elsewhere, dead, or mounted meanwhile: nothing to put right.
            if (level.dimension() != en.getValue().level() || !p.isAlive() || p.isPassenger()) continue;
            Vec3 back = en.getValue().by().reverse();
            if (clear(level, p, back)) {
                p.teleportRelative(back.x, 0, back.z);
                level.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.2F, 2.0F);
            }
        }
    }

    /** True while {@code p} is shifted and waiting to be put right. */
    public static boolean shifted(ServerPlayer p) {
        return SKIPS.containsKey(p.getUUID());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(4) == 0)
            level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.3, pos.getY() + r.nextDouble(),
                    pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.3, 0, 0.02, 0);
        // Framed and waiting for a Rift Gate: it strains at the frame, soul-light spilling up its edge.
        if (r.nextInt(3) == 0 && TearFraming.framed(level, TearFraming.column(level, pos)))
            level.addParticle(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.6, pos.getY() + r.nextDouble(),
                    pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.6, 0, 0.04, 0);
    }
}
