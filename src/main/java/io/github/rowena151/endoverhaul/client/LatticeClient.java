package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.OptionalMod;
import io.github.rowena151.endoverhaul.compat.QuarkCamera;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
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
import org.lwjgl.glfw.GLFW;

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
    private static final Set<net.minecraft.resources.ResourceLocation> TRAVEL_SOUNDS = Set.of(
            ModSounds.LATTICE_RUSH.get().getLocation(), ModSounds.LATTICE_TURN.get().getLocation(),
            ModSounds.LATTICE_LET_GO.get().getLocation());

    /**
     * What may still show over the sky (Rowen, 2026-12-25: "none of your HUD elements appear"): the one line that tells a
     * traveller they can jump, and what a player asks for by hand (F3, the player list, subtitles). No crosshair: what the
     * gaze rests on lights up by itself. Chat still opens on its key, with what was said.
     */
    public static final Set<net.minecraft.resources.ResourceLocation> KEEP_LAYERS = Set.of(
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.OVERLAY_MESSAGE,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.DEBUG_OVERLAY, net.neoforged.neoforge.client.gui.VanillaGuiLayers.TAB_LIST,
            net.neoforged.neoforge.client.gui.VanillaGuiLayers.SUBTITLE_OVERLAY);

    /** The view the player rode in with, given back when they come out; null outside the Lattice. */
    private static CameraType viewBefore;

    /** The ride is seen through the traveller's own eyes: any other view goes back to them before a frame is drawn. */
    private static void holdView() {
        Options options = Minecraft.getInstance().options;
        if (inLattice()) {
            if (viewBefore == null) {
                viewBefore = options.getCameraType();
                OptionalMod.run("quark", "putting its camera away for a Lattice ride", QuarkCamera::putAway);
            }
            if (options.getCameraType() != CameraType.FIRST_PERSON) options.setCameraType(CameraType.FIRST_PERSON);
        } else if (viewBefore != null) {
            options.setCameraType(viewBefore);
            viewBefore = null;
        }
    }

    /** Voice chat's keys, by name: a ride is no reason to fall silent. */
    private static final Set<String> VOICE_KEYS = Set.of("key.push_to_talk", "key.whisper", "key.mute_microphone", "key.disable_voice_chat");

    /** What still answers in a ride: chat, looking, jumping, crouching and walking, the player list, pictures, the window and voice chat. */
    private static boolean stillAnswers(KeyMapping key) {
        Options o = Minecraft.getInstance().options;
        return key == o.keyChat || key == o.keyCommand || key == o.keyJump || key == o.keyShift || key == o.keyUp || key == o.keyDown
                || key == o.keyLeft || key == o.keyRight || key == o.keyPlayerList || key == o.keyScreenshot || key == o.keyFullscreen
                || VOICE_KEYS.contains(key.getName());
    }

    private static boolean anyAnswers(Predicate<KeyMapping> pressed) {
        for (KeyMapping key : Minecraft.getInstance().options.keyMappings) if (stillAnswers(key) && pressed.test(key)) return true;
        return false;
    }

    /** A ride, with no screen open: what is pressed now would act on the game. */
    private static boolean riding() {
        return Minecraft.getInstance().screen == null && inLattice();
    }

    /** The keys whose press was kept from the game, so that their release is too. */
    private static final Set<Integer> DROPPED = new HashSet<>();

    /**
     * Whether the game and every mod in it should hear nothing of a key ({@code KeysInLatticeMixin}): in a ride only Esc, F3
     * with what it is held for, and {@link #stillAnswers} do. A key held on the way in or out is still let go of.
     */
    public static boolean dropsKey(int key, int scanCode, int action) {
        if (action == GLFW.GLFW_RELEASE) {
            if (!DROPPED.remove(key) || !riding()) return false;
            // The game counts a held key as down again by itself whenever a screen closes (KeyMapping.setAll).
            KeyMapping.set(InputConstants.getKey(key, scanCode), false);
            return true;
        }
        if (!riding() || key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_F3
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_F3)
                || anyAnswers(k -> k.matches(key, scanCode))) return false;
        if (action == GLFW.GLFW_PRESS) DROPPED.add(key);
        return true;
    }

    /** Presses kept from the mouse, or counted by a mod that reads keys its own way, come to nothing either. */
    private static void dropPresses(Options options) {
        for (KeyMapping key : options.keyMappings) {
            if (stillAnswers(key)) continue;
            while (key.consumeClick()) {}
        }
    }

    /**
     * Whether a screen may not open in a ride. Refused is what holds items, our guide, and out of the ride itself (not from Esc
     * or chat) anything but the game's own menus: a mod's map, book or settings. Never the screens of a lost connection, a
     * death or a change of world, which would strand the player.
     */
    private static boolean refuses(Screen s) {
        if (s == null) return false; // another mod may have set none
        if (s instanceof AbstractContainerScreen<?> || s instanceof GuideScreen) return true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return false;
        if (s instanceof AdvancementsScreen || s instanceof SocialInteractionsScreen) return true;
        if (s instanceof PauseScreen || s instanceof ChatScreen || s instanceof DeathScreen || s instanceof ReceivingLevelScreen) return false;
        String from = s.getClass().getName();
        return !from.startsWith("net.minecraft.") && !from.startsWith("net.neoforged.")
                && mc.player != null && mc.player.isAlive() && mc.getConnection() != null && mc.getConnection().getConnection().isConnected();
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
        // No inventory "or anything like that" (Rowen, 2026-12-25). First the keys and buttons themselves (dropsKey), before the
        // game or a mod acts on them. A click still takes the mouse back after a look at another window.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (InputEvent.MouseButton.Pre e) -> {
            if (e.getAction() == GLFW.GLFW_PRESS && riding() && Minecraft.getInstance().mouseHandler.isMouseGrabbed()
                    && !anyAnswers(k -> k.matchesMouse(e.getButton()))) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (InputEvent.MouseScrollingEvent e) -> {
            if (riding()) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ClientTickEvent.Pre e) -> {
            if (riding()) dropPresses(Minecraft.getInstance().options);
        });
        // Then the screens, for one opened another way; last of all, to judge the one that would really open.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ScreenEvent.Opening e) -> {
            if (inLattice() && refuses(e.getNewScreen())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var p = Minecraft.getInstance().player;
            // One the server opened, whose screen was just refused: tell it so.
            if (p != null && inLattice() && p.containerMenu != p.inventoryMenu) p.closeContainer();
        });
    }
}
