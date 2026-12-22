package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A placed Dragon Heart: a hearth that projects a small domain around it (see {@code domain.Destabilisation}). */
public class DragonHeartBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public static final MapCodec<DragonHeartBlock> CODEC = simpleCodec(DragonHeartBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);
    /** Block event: this cradled Heart has just beaten. */
    public static final int BEAT_EVENT = 1;

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (id != BEAT_EVENT) return false;
        if (level.isClientSide) io.github.rowena151.endoverhaul.client.HeartPulse.beat(pos);
        return true;
    }

    public DragonHeartBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DragonHeartBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (level instanceof net.minecraft.server.level.ServerLevel server)
            io.github.rowena151.endoverhaul.domain.HeartRegistry.get(server.getServer()).add(server.dimension().location().toString(), pos);
        if (level instanceof net.minecraft.server.level.ServerLevel server && !old.is(this))
            io.github.rowena151.endoverhaul.under.HeartHollows.onHeart(server, pos, true); // a Heart set in a Heart Hollow's cradle relights it
        io.github.rowena151.endoverhaul.shelf.DriftFields.forgetPowered();
    }

    /**
     * Lifted off a perch's pedestal, the Heart goes straight to the player: a Heart popped off the post would roll off
     * the dais and down the hill.
     */
    @Override
    public void playerDestroy(Level level, net.minecraft.world.entity.player.Player player, BlockPos pos, BlockState state,
            @javax.annotation.Nullable net.minecraft.world.level.block.entity.BlockEntity be, net.minecraft.world.item.ItemStack tool) {
        if (level instanceof net.minecraft.server.level.ServerLevel sl && io.github.rowena151.endoverhaul.preset.PresetGuards.pedestal(sl, pos)) {
            player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));
            player.causeFoodExhaustion(0.005F);
            for (var stack : getDrops(state, sl, pos, be, player, tool)) {
                if (!player.getInventory().add(stack)) {
                    var item = new net.minecraft.world.entity.item.ItemEntity(sl, player.getX(), player.getY(), player.getZ(), stack);
                    item.setUnlimitedLifetime();
                    sl.addFreshEntity(item);
                }
            }
            return;
        }
        super.playerDestroy(level, player, pos, state, be, tool);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!now.is(this) && level instanceof net.minecraft.server.level.ServerLevel server)
            io.github.rowena151.endoverhaul.domain.HeartRegistry.get(server.getServer()).remove(server.dimension().location().toString(), pos);
        if (!now.is(this) && level instanceof net.minecraft.server.level.ServerLevel server)
            io.github.rowena151.endoverhaul.under.HeartHollows.onHeart(server, pos, false); // taken from a Heart Hollow: it fades
        io.github.rowena151.endoverhaul.shelf.DriftFields.forgetPowered();
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(3) == 0) {
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.6, pos.getY() + 0.7,
                    pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.6, 0.0, 0.02, 0.0);
        }
        // A cradled Heart (on 3x3 living Heartvein) sheds pale sparks that drift up out of its basket, so it reads from
        // across a dark chamber (Rowen's audit, Dec 21: the Heart was hard to see from the floor).
        if (r.nextDouble() < io.github.rowena151.endoverhaul.config.UnderConfig.cradleSparkChance()
                && io.github.rowena151.endoverhaul.under.HeartHollows.cradled(level, pos)) {
            double a = r.nextDouble() * Math.PI * 2;
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + Math.cos(a) * 0.45, pos.getY() + 0.3 + r.nextDouble() * 0.4,
                    pos.getZ() + 0.5 + Math.sin(a) * 0.45, Math.cos(a) * 0.01, 0.035, Math.sin(a) * 0.01);
        }
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext ctx,
            java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.dragon_heart").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
