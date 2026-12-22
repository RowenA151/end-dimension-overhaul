package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sky.StarLock;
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
 * The Fixed Star (docs/22): the Halo's landmark, a pale core (mined, it drops nothing) in a crown of End Rods. Use it and it is
 * locked as your star (the same lock a First-sight scan sets): a Sealed First Liquid in the End or a Potion of
 * Dimensional Phase from the Overworld then lands you on the Halo's inner ring, the fast-travel anchor of a Wastes region.
 */
public class FixedStarBlock extends TooltipBlock {
    private static final long STAR_SALT = 0xF1BED57A2L;

    public FixedStarBlock(Properties props) {
        super(props);
    }

    /** The lock id of the Fixed Star over End (x, z). Pure. */
    public static long lockId(int x, int z) {
        return SkyLayout.hash(STAR_SALT, x, z, 1);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResult.sidedSuccess(level.isClientSide);
        int[] land = landing(sl, pos);
        StarLock.set(sp, lockId(pos.getX(), pos.getZ()), land[0] + 0.5, land[1] + 0.5);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(sp, io.github.rowena151.endoverhaul.advancement.Moment.FIXED_STAR_LOCKED);
        sp.displayClientMessage(Component.translatable("message.endoverhaul.fixed_star.locked").withStyle(ChatFormatting.AQUA), true);
        sl.playSound(null, pos, ModSounds.SKY_STAR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.6, 0.6, 0.6, 0.02);
        return InteractionResult.CONSUME;
    }

    /** Where a lock on the star at {@code pos} lands: the Halo's ring landing if this is a generated star, else beside it. */
    static int[] landing(ServerLevel level, BlockPos pos) {
        var h = SkyLayout.haloAt(EndLattice.get(level.getServer()), SkyConfig.layout(), pos.getX(), pos.getZ(), 0);
        if (h != null && h.x() == pos.getX() && h.z() == pos.getZ()) {
            int[] l = SkyLayout.haloLanding(h);
            return new int[] {l[0], l[2]};
        }
        return new int[] {pos.getX() + 2, pos.getZ()};
    }
}
