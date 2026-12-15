package io.github.rowena151.endoverhaul.sound;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Goat horns in End air (docs/16): a horn blown in the End comes back twice through the void, each echo lower and
 * quieter than the call, the first with a faint amethyst ring. The echoes sound where the horn was blown.
 */
public final class VoidEcho {
    private VoidEcho() {}

    private record Echo(long at, double x, double y, double z, Holder<SoundEvent> sound, float volume, float pitch) {}

    /** Server thread only. */
    private static final List<Echo> PENDING = new ArrayList<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VoidEcho::onUse);
        NeoForge.EVENT_BUS.addListener(VoidEcho::onTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> PENDING.clear());
    }

    private static void onUse(PlayerInteractEvent.RightClickItem e) {
        // The event fires only when the item is off cooldown, so this is a horn that is about to sound.
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || !EndOverhaulConfig.hornEcho()) return;
        if (!(e.getItemStack().getItem() instanceof InstrumentItem)) return;
        Holder<Instrument> held = e.getItemStack().get(DataComponents.INSTRUMENT);
        if (held == null) return;
        Instrument ins = held.value();
        float volume = ins.range() / 16.0F;
        long now = level.getGameTime();
        int delay = EndOverhaulConfig.hornEchoDelay();
        double x = e.getEntity().getX(), y = e.getEntity().getY(), z = e.getEntity().getZ();
        PENDING.add(new Echo(now + delay, x, y, z, ins.soundEvent(), volume * 0.5F, 0.8F));
        PENDING.add(new Echo(now + delay, x, y, z, ModSounds.GOAT_HORN_VOID_ECHO, volume * 0.4F, 1.0F));
        PENDING.add(new Echo(now + 2L * delay, x, y, z, ins.soundEvent(), volume * 0.25F, 0.65F));
    }

    private static void onTick(ServerTickEvent.Post e) {
        if (PENDING.isEmpty()) return;
        MinecraftServer server = e.getServer();
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) {
            PENDING.clear();
            return;
        }
        long now = end.getGameTime();
        for (Iterator<Echo> it = PENDING.iterator(); it.hasNext(); ) {
            Echo echo = it.next();
            if (echo.at() > now) continue;
            it.remove();
            end.playSound(null, echo.x(), echo.y(), echo.z(), echo.sound(), SoundSource.RECORDS, echo.volume(), echo.pitch());
        }
    }
}
