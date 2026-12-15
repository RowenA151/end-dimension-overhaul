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

    /** The travel cues the server plays in the Lattice (LatticeTravel): the only sounds there. */
    private static final java.util.Set<net.minecraft.resources.ResourceLocation> TRAVEL_SOUNDS = java.util.Set.of(
            net.minecraft.sounds.SoundEvents.BEACON_AMBIENT.getLocation(), net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE.getLocation(),
            net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME.getLocation());

    private static final java.util.Set<net.minecraft.resources.ResourceLocation> KEEP_LAYERS = java.util.Set.of(
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR, net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.DEBUG_OVERLAY, net.neoforged.neoforge.client.gui.VanillaGuiLayers.TAB_LIST,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.SUBTITLE_OVERLAY,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.OVERLAY_MESSAGE, net.neoforged.neoforge.client.gui.VanillaGuiLayers.TITLE);

    static void register() {
        LatticeSkyRenderer.register();
        NeoForge.EVENT_BUS.addListener((SelectMusicEvent e) -> {
            if (inLattice() || inDeadLattice()) e.setMusic(null);
        });
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            if (inLattice() && e.getSound() != null && e.getSound().getSource() != net.minecraft.sounds.SoundSource.MASTER
                    && !TRAVEL_SOUNDS.contains(e.getSound().getLocation())) e.setSound(null); // menus still click
        });
        // Nothing of the world comes with a traveller: no hotbar, bars or hand, only the sky (and chat, crosshair to aim).
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) -> {
            if (inLattice() && !KEEP_LAYERS.contains(e.getName())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderHandEvent e) -> {
            if (inLattice()) e.setCanceled(true);
        });
    }
}
