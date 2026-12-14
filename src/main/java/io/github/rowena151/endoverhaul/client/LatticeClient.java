package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The Lattice on the client: a black void with no music and no sound at all (docs/16). Constellations come in 29b. */
public final class LatticeClient {
    private LatticeClient() {}

    /** Black, no clouds, no vanilla sky. */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(Float.NaN, false, SkyType.NONE, false, true);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return Vec3.ZERO;
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
    }

    static void effects(RegisterDimensionSpecialEffectsEvent e) {
        e.register(EndOverhaul.id("lattice"), new Effects());
        e.register(EndOverhaul.id("dead_lattice"), new Effects()); // a dark still void: no constellations, no Eye
    }

    private static boolean inDeadLattice() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_LATTICE;
    }

    private static boolean inLattice() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == ModLattice.LATTICE;
    }

    static void register() {
        LatticeSkyRenderer.register();
        NeoForge.EVENT_BUS.addListener((SelectMusicEvent e) -> {
            if (inLattice() || inDeadLattice()) e.setMusic(null);
        });
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            if (inLattice() && e.getSound() != null && e.getSound().getSource() != net.minecraft.sounds.SoundSource.MASTER) e.setSound(null); // menus still click
        });
    }
}
