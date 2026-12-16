package io.github.rowena151.endoverhaul.sound;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Enhanced Grove's bed (T19): on the Eyrie's own island, while its domain lives, now and then a far dragon sound,
 * wingbeats, a crystal hum or chains, on top of the grove's own ambience. The island is worked out from the world seed,
 * which only the server has, so the server plays it to that player alone (ambient source, so the Hush silences it).
 */
public final class EyrieAmbience {
    private EyrieAmbience() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && (p.tickCount + p.getId()) % 20 == 0) tick(p);
        });
    }

    static void tick(ServerPlayer p) {
        double chance = EndOverhaulConfig.eyrieAdditionsChance();
        if (chance <= 0 || p.isSpectator() || !(p.level() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (p.getRandom().nextDouble() >= chance) return;
        if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.groveFactor(level.getSeed(), p.getX(), p.getZ(), 2.0) <= 1.0) return;
        if (!Domains.isActive(level, p.getX(), p.getZ())) return;
        double a = p.getRandom().nextDouble() * Math.PI * 2, d = EndOverhaulConfig.eyrieAdditionsDistance();
        p.connection.send(new ClientboundSoundPacket(ModSounds.AMBIENT_EYRIE_ADDITIONS, SoundSource.AMBIENT, p.getX() + Math.cos(a) * d,
                p.getEyeY() + p.getRandom().nextInt(9) - 2, p.getZ() + Math.sin(a) * d, 1.0F, 1.0F, p.getRandom().nextLong()));
    }
}
