package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Fixed Star (docs/22): the Halo's landmark, a pale core (mined, it drops nothing) in a crown of End Rods. Fixed Stars show in the
 * Lattice on every trip as a stop a traveller may choose (travel.LatticeRoad); touch one and it shows there for you from
 * any distance ({@link KnownStars}). It never becomes a travel target by itself.
 */
public class FixedStarBlock extends TooltipBlock {
    public FixedStarBlock(Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResult.sidedSuccess(level.isClientSide);
        if (level.dimension() == Level.END) {
            sp.setData(ModLattice.KNOWN_STARS, KnownStars.of(sp).with(pos.getX(), pos.getZ()));
            io.github.rowena151.endoverhaul.ModAdvancements.moment(sp, io.github.rowena151.endoverhaul.advancement.Moment.FIXED_STAR_TOUCHED);
            sp.displayClientMessage(Component.translatable("message.endoverhaul.fixed_star.known").withStyle(ChatFormatting.AQUA), true);
        }
        sl.playSound(null, pos, ModSounds.SKY_STAR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.6, 0.6, 0.6, 0.02);
        return InteractionResult.CONSUME;
    }
}
