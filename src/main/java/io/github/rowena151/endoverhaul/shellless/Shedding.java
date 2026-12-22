package io.github.rowena151.endoverhaul.shellless;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.ItemStack;

/**
 * A shulker shedding its shell: the cracked shell falls where it sat and the soft body is left as a Shellless Shulker.
 * Outside a domain a shell stops making sense, so shulkers in the Wastes shed now and then; in a dead domain they shed
 * when their grace runs out (see Destabilisation).
 */
public final class Shedding {
    private Shedding() {}

    /**
     * Sheds {@code s}: drops a Cracked Shulker Shell and, if enabled, leaves a Shellless Shulker in its place. If another
     * mod refuses the conversion the shulker keeps its shell and nothing happens; returns the body, or null.
     */
    public static ShelllessShulker shed(ServerLevel level, Shulker s) {
        boolean body = EndOverhaulConfig.shelllessFromShed();
        if (body && !net.neoforged.neoforge.event.EventHooks.canLivingConvert(s, ModShellless.SHELLLESS.get(), t -> {})) return null;
        s.spawnAtLocation(new ItemStack(ModShellless.CRACKED_SHELL.get()));
        level.playSound(null, s.getX(), s.getY(), s.getZ(), ModSounds.SHELL_SHED.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        ShelllessShulker made = null;
        if (body) {
            // convertTo copies persistence and name, so a city's shulker stays a city's creature.
            made = s.convertTo(ModShellless.SHELLLESS.get(), false);
            if (made != null) {
                net.neoforged.neoforge.event.EventHooks.onLivingConvert(s, made);
                made.emerge();
            }
        }
        if (!s.isRemoved()) s.discard();
        return made;
    }
}
