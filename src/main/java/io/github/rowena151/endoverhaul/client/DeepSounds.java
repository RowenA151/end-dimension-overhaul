package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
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
 * pour of the Hanging Waters' falls. A few random blocks round the player are looked at each tick; the nearest
 * column of either among them sounds from its point closest to the player's ear, if that is in earshot, and not again until
 * the last take is ending.
 */
public final class DeepSounds {
    private DeepSounds() {}

    /** How far a sound carries at volume 1 or less, blocks. */
    private static final int USUAL_REACH = 16;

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
        Vec3 spout = null, fall = null;
        boolean spoutQuiet = false, tears = false;
        for (int i = 0; i < EndOverhaulConfig.deepWaterSoundSamples(); i++) {
            m.set(Mth.floor(ear.x) + r.nextInt(2 * reach + 1) - reach, Mth.floor(ear.y) + r.nextInt(2 * reach + 1) - reach, Mth.floor(ear.z) + r.nextInt(2 * reach + 1) - reach);
            BlockState s = level.getBlockState(m);
            if (rushIn == 0 && s.is(ModUnder.TEARSPOUT.get())) {
                boolean quiet = s.getValue(TearspoutBlock.QUIET);
                Vec3 at = nearest(level, m, ear);
                // a quiet spout carries a sound's usual 16 blocks at most
                if (closer(at, spout, ear, quiet ? Math.min(reach, USUAL_REACH) : reach)) {
                    spout = at;
                    spoutQuiet = quiet;
                }
            } else if (pourIn == 0 && fall(s) && (!s.getFluidState().is(net.minecraft.tags.FluidTags.WATER) || level.getBiome(m).is(UnderBiomes.WATERS_KEY))) {
                Vec3 at = nearest(level, m, ear);
                if (closer(at, fall, ear, reach)) {
                    fall = at;
                    tears = !s.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
                }
            }
        }
        float carry = Math.max(1.0F, (float) reach / USUAL_REACH); // over 1 a volume only carries further
        if (spout != null) {
            rushIn = 40 + r.nextInt(6);
            play(ModSounds.TEARSPOUT_RUSH.get(), spout, spoutQuiet ? EndOverhaulConfig.quietSpoutVolume() : carry, spoutQuiet ? EndOverhaulConfig.quietSpoutPitch() : 1.0F, r);
        }
        if (fall != null) {
            pourIn = 46 + r.nextInt(6);
            play((tears ? ModSounds.VOID_TEARS_POUR : ModSounds.HANGING_WATERS_POUR).get(), fall, carry, 1.0F, r);
        }
    }

    private static boolean closer(Vec3 at, Vec3 best, Vec3 ear, int reach) {
        double d = at.distanceToSqr(ear);
        return d < (double) reach * reach && (best == null || d < best.distanceToSqr(ear));
    }

    /** Falling water, or tears falling down a Weeping Grotto or over the lips of its pools. */
    private static boolean fall(BlockState s) {
        return s.getBlock() instanceof LiquidBlock && s.getFluidState().hasProperty(FlowingFluid.FALLING) && (s.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                || io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(s.getFluidState())) && s.getFluidState().getValue(FlowingFluid.FALLING);
    }

    /** The middle of the block of {@code at}'s column nearest the ear. */
    private static Vec3 nearest(ClientLevel level, BlockPos at, Vec3 ear) {
        BlockState kind = level.getBlockState(at);
        int want = Mth.floor(ear.y), dir = Integer.signum(want - at.getY()), y = at.getY();
        BlockPos.MutableBlockPos next = at.mutable();
        while (y != want && level.getBlockState(next.move(0, dir, 0)).is(kind.getBlock())) y += dir;
        return new Vec3(at.getX() + 0.5, y + 0.5, at.getZ() + 0.5);
    }

    private static void play(SoundEvent sound, Vec3 at, float volume, float pitch, RandomSource r) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.BLOCKS, volume, pitch * (0.94F + r.nextFloat() * 0.12F), r, at.x, at.y, at.z));
    }
}
