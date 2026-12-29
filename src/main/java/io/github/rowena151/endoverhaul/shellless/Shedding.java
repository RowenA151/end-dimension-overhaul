package io.github.rowena151.endoverhaul.shellless;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A shulker shedding its shell: the shell breaks up, now and then coming off whole as a
 * Shulker Shell, and the soft body is left as a Shellless Shulker.
 * Outside a domain a shell stops making sense, so shulkers in the Wastes shed now and then; in a dead domain they shed
 * when their grace runs out (see Destabilisation).
 */
public final class Shedding {
    private Shedding() {}

    /**
     * Sheds {@code s}: now and then drops its Shulker Shell ({@code shellless.shellChance}) and, if enabled, leaves a Shellless Shulker in its place. If another
     * mod refuses the conversion the shulker keeps its shell and nothing happens; returns the body, or null.
     */
    public static ShelllessShulker shed(ServerLevel level, Shulker s) {
        boolean body = EndOverhaulConfig.shelllessFromShed();
        if (body && !net.neoforged.neoforge.event.EventHooks.canLivingConvert(s, ModShellless.SHELLLESS.get(), t -> {})) return null;
        io.github.rowena151.endoverhaul.endfolk.ShulkerKin.letOut(s); // whoever was mending in it
        if (level.random.nextDouble() < EndOverhaulConfig.shelllessShellChance()) s.spawnAtLocation(new ItemStack(Items.SHULKER_SHELL));
        level.playSound(null, s.getX(), s.getY(), s.getZ(), ModSounds.SHELL_SHED.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        ShelllessShulker made = null;
        if (body) {
            made = s.convertTo(ModShellless.SHELLLESS.get(), false);
            if (made != null) {
                made.setPersistenceRequired(); // no shulker ever despawns, without being marked as kept: nor does what is left of one
                net.neoforged.neoforge.event.EventHooks.onLivingConvert(s, made);
                made.emerge();
            }
        }
        if (!s.isRemoved()) s.discard();
        return made;
    }
}
