package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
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

    static boolean inDeadLattice() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_LATTICE;
    }

    public static boolean inLattice() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == ModLattice.LATTICE;
    }

    /** The travel cues the server plays in the Lattice (LatticeTravel): the only sounds there. */
    private static final java.util.Set<net.minecraft.resources.ResourceLocation> TRAVEL_SOUNDS = java.util.Set.of(
            ModSounds.LATTICE_RUSH.get().getLocation(), ModSounds.LATTICE_TURN.get().getLocation(),
            ModSounds.LATTICE_LET_GO.get().getLocation());

    /**
     * What may still show over the sky (Rowen, 2026-12-25: "none of your HUD elements appear"): the one line that tells a
     * traveller they can jump, and what a player asks for by hand (F3, the player list, subtitles). No crosshair: what the
     * gaze rests on lights up by itself. Chat still opens on its key, with what was said.
     */
    private static final java.util.Set<net.minecraft.resources.ResourceLocation> KEEP_LAYERS = java.util.Set.of(
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.OVERLAY_MESSAGE,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.DEBUG_OVERLAY, net.neoforged.neoforge.client.gui.VanillaGuiLayers.TAB_LIST,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.SUBTITLE_OVERLAY);

    /** The view the player rode in with, given back when they come out; null outside the Lattice. */
    private static CameraType viewBefore;

    /** The ride is seen through the traveller's own eyes: any other view goes back to them before a frame is drawn. */
    private static void holdView() {
        Options options = Minecraft.getInstance().options;
        if (inLattice()) {
            if (viewBefore == null) viewBefore = options.getCameraType();
            if (options.getCameraType() != CameraType.FIRST_PERSON) options.setCameraType(CameraType.FIRST_PERSON);
        } else if (viewBefore != null) {
            options.setCameraType(viewBefore);
            viewBefore = null;
        }
    }

    private static void dropPresses(Options options) {
        for (KeyMapping key : options.keyMappings) {
            if (key == options.keyChat || key == options.keyCommand) continue;
            while (key.consumeClick()) {}
        }
    }

    static void register() {
        LatticeSkyRenderer.register();
        NeoForge.EVENT_BUS.addListener((SelectMusicEvent e) -> {
            if (inLattice() || inDeadLattice()) e.setMusic(null);
        });
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            if (inLattice() && e.getSound() != null && e.getSound().getSource() != net.minecraft.sounds.SoundSource.MASTER
                    && !TRAVEL_SOUNDS.contains(e.getSound().getLocation())) e.setSound(null); // menus still click
        });
        // Nothing of the world comes with a traveller: no hotbar, bars or hand, only the sky (KEEP_LAYERS).
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) -> {
            if (inLattice() && !KEEP_LAYERS.contains(e.getName())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderHandEvent e) -> {
            if (inLattice()) e.setCanceled(true);
        });
        // The barrier cell round the traveller must not be outlined as they look about.
        NeoForge.EVENT_BUS.addListener((RenderHighlightEvent.Block e) -> {
            if (inLattice()) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> holdView());
        // Clicks come to nothing (travel.LatticeStill), so no arm swings for them either.
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (!inLattice()) return;
            e.setSwingHand(false);
            e.setCanceled(true);
        });
        // No inventory "or anything like that" (Rowen, 2026-12-25). First of all a press of any key but chat's is dropped before
        // the game or a mod acts on it (F5, the inventory, a map, a backpack); jump, crouch and walking are held, not pressed.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ClientTickEvent.Pre e) -> {
            if (inLattice() && Minecraft.getInstance().screen == null) dropPresses(Minecraft.getInstance().options);
        });
        // Then the screens themselves, for one opened another way. Never a list of what may open: a loading or error screen refused would strand the player.
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening e) -> {
            if (!inLattice()) return;
            var s = e.getNewScreen();
            if (s instanceof AbstractContainerScreen<?> || s instanceof GuideScreen
                    || (s instanceof AdvancementsScreen || s instanceof SocialInteractionsScreen) && Minecraft.getInstance().screen == null)
                e.setCanceled(true); // from the Esc menu the last two still open
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var p = Minecraft.getInstance().player;
            // One the server opened, whose screen was just refused: tell it so.
            if (p != null && inLattice() && p.containerMenu != p.inventoryMenu) p.closeContainer();
        });
    }
}
