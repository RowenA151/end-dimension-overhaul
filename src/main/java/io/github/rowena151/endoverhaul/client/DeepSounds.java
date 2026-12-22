package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The deep layer's moving water, heard where it stands: a Tearspout's rush (lower and softer where it is quiet) and the
 * pour of the Hanging Waters' falls. A few random blocks round the player are looked at each tick; when one lies in a
 * column of either, its sound plays from the point of that column nearest the player's ear, and not again until the
 * last take is ending.
 */
public final class DeepSounds {
    private DeepSounds() {}

    /** Ticks until each may sound again (its takes run 52 and 60 ticks and fade at both ends, so they overlap a little). */
    private static int rushIn, pourIn;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Level.END) return;
        if (rushIn > 0) rushIn--;
        if (pourIn > 0) pourIn--;
        int reach = EndOverhaulConfig.deepWaterSoundReach();
        if (reach <= 0 || rushIn > 0 && pourIn > 0) return;
        RandomSource r = level.random;
        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < EndOverhaulConfig.deepWaterSoundSamples(); i++) {
            m.set(Mth.floor(ear.x) + r.nextInt(2 * reach + 1) - reach, Mth.floor(ear.y) + r.nextInt(2 * reach + 1) - reach, Mth.floor(ear.z) + r.nextInt(2 * reach + 1) - reach);
            BlockState s = level.getBlockState(m);
            if (rushIn == 0 && s.is(ModUnder.TEARSPOUT.get())) {
                boolean quiet = s.getValue(TearspoutBlock.QUIET);
                rushIn = 40 + r.nextInt(6);
                play(ModSounds.TEARSPOUT_RUSH.get(), level, m, ear, reach, quiet ? 0.5F : 1.0F, quiet ? 0.7F : 1.0F, r);
            } else if (pourIn == 0 && fall(s)) {
                pourIn = 46 + r.nextInt(6);
                play(ModSounds.HANGING_WATERS_POUR.get(), level, m, ear, reach, 1.0F, 1.0F, r);
            }
        }
    }

    private static boolean fall(BlockState s) {
        return s.getBlock() instanceof LiquidBlock && s.getFluidState().is(net.minecraft.tags.FluidTags.WATER) && s.getFluidState().getValue(FlowingFluid.FALLING);
    }

    /** From the block of {@code at}'s column nearest the ear; a volume over 1 only carries it further, to {@code reach} blocks. */
    private static void play(SoundEvent sound, ClientLevel level, BlockPos.MutableBlockPos at, Vec3 ear, int reach, float loud, float pitch, RandomSource r) {
        BlockState kind = level.getBlockState(at);
        int dir = Integer.signum(Mth.floor(ear.y) - at.getY());
        BlockPos.MutableBlockPos next = at.mutable();
        while (dir != 0 && at.getY() != Mth.floor(ear.y) && level.getBlockState(next.move(0, dir, 0)).is(kind.getBlock())) at.move(0, dir, 0);
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.BLOCKS, loud * Math.max(1.0F, reach / 16.0F),
                pitch * (0.94F + r.nextFloat() * 0.12F), r, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5));
    }
}
