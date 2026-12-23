package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev only: one of the players of {@code scripts/party.sh}, a real client on a real dedicated server. It joins
 * {@code -Dendoverhaul.party.server}, does what the server's {@code gametest/PartyTest} tells it in system messages that
 * start with {@link #WORD} (never shown), and writes what its own game shows (boss bars, music, mounts, where every
 * creature near it stands) to {@code -Dendoverhaul.party.view} ten times a second, for the server's checks to read.
 */
final class PartyBot {
    private PartyBot() {}

    static final String WORD = "#party ";

    private static final Deque<String[]> ORDERS = new ArrayDeque<>();
    private static String address;
    private static Path view;
    private static String[] doing = {"idle"};
    private static int since, rejoin, ticks;
    private static boolean asked;
    /** While keys are held for it: which (f b l r j s, and p to sprint), and for how many more ticks. */
    private static String keys = "";
    private static int keysLeft;

    static void registerIfEnabled() {
        address = System.getProperty("endoverhaul.party.server", "");
        if (address.isEmpty()) return;
        view = Path.of(System.getProperty("endoverhaul.party.view"));
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            String s = e.getMessage().getString();
            if (!s.startsWith(WORD)) return;
            e.setCanceled(true);
            ORDERS.add(s.substring(WORD.length()).split(" "));
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent e) -> {
            var in = e.getInput();
            boolean held = keysLeft > 0;
            in.up = held ? keys.contains("f") : PlayTour.forward;
            in.down = held ? keys.contains("b") : PlayTour.back;
            in.left = held ? keys.contains("l") : PlayTour.left;
            in.right = held ? keys.contains("r") : PlayTour.right;
            in.jumping = held ? keys.contains("j") : PlayTour.jump;
            in.shiftKeyDown = held && keys.contains("s");
            in.forwardImpulse = in.up ? 1 : in.down ? -1 : 0;
            in.leftImpulse = in.left ? 1 : in.right ? -1 : 0;
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) {
            if (rejoin > 0) rejoin--;
            else if (mc.screen instanceof TitleScreen || mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen) {
                if (mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen d) EndOverhaul.LOGGER.warn("PARTY thrown out: {}", d.getTitle().getString());
                rejoin = 100;
                ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("party", address, ServerData.Type.OTHER), false, null);
            }
            return;
        }
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) mc.setScreen(null);
        PlayTour.forward = PlayTour.back = PlayTour.left = PlayTour.right = PlayTour.jump = false;
        if (keysLeft > 0) {
            keysLeft--;
            me.setSprinting(keys.contains("p"));
        }
        if (me.isDeadOrDying()) {
            if (!asked) me.respawn();
            asked = true;
        } else {
            asked = false;
            while (!ORDERS.isEmpty() && mc.player != null) begin(mc, me, ORDERS.poll());
            if (mc.player == null) return;
            since++;
            act(mc, me);
        }
        if (ticks % 2 == 0) report(mc, me);
    }

    private static double num(String s) {
        return Double.parseDouble(s);
    }

    private static void begin(Minecraft mc, LocalPlayer me, String[] o) {
        switch (o[0]) {
            case "keys" -> {
                keys = o[1];
                keysLeft = Integer.parseInt(o[2]);
                if (o.length > 4) {
                    me.setYRot((float) num(o[3]));
                    me.setXRot((float) num(o[4]));
                }
            }
            case "slot" -> me.getInventory().selected = Integer.parseInt(o[1]);
            case "use" -> { // an entity
                Entity e = mc.level.getEntity(Integer.parseInt(o[1]));
                if (e == null) {
                    EndOverhaul.LOGGER.warn("PARTY told to use {}, which it does not see", o[1]);
                    return;
                }
                PlayTour.look(me, e.getBoundingBox().getCenter(), 1);
                if (!mc.gameMode.interactAt(me, e, new net.minecraft.world.phys.EntityHitResult(e), InteractionHand.MAIN_HAND).consumesAction())
                    mc.gameMode.interact(me, e, InteractionHand.MAIN_HAND);
            }
            case "click" -> { // a block
                BlockPos at = new BlockPos(Integer.parseInt(o[1]), Integer.parseInt(o[2]), Integer.parseInt(o[3]));
                PlayTour.look(me, Vec3.atCenterOf(at), 1);
                mc.gameMode.useItemOn(me, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            }
            case "item" -> mc.gameMode.useItem(me, InteractionHand.MAIN_HAND);
            case "leave" -> {
                rejoin = Integer.parseInt(o[1]);
                doing = new String[] {"idle"};
                keysLeft = 0;
                ORDERS.clear();
                mc.level.disconnect();
                mc.disconnect(new TitleScreen());
            }
            default -> {
                doing = o;
                since = 0;
                mc.options.keyUse.setDown(false);
            }
        }
    }

    private static void act(Minecraft mc, LocalPlayer me) {
        switch (doing[0]) {
            case "fight" -> {
                Mob foe = null;
                for (Entity e : mc.level.entitiesForRendering())
                    if (e instanceof Mob m && !(e instanceof ClusterDragon) && m.isAlive() && (m.isAggressive() || m instanceof Enemy && !(m instanceof net.minecraft.world.entity.monster.EnderMan))
                            && m.distanceTo(me) < 28 && Math.abs(m.getY() - me.getY()) < 8 && (foe == null || m.distanceTo(me) < foe.distanceTo(me))) foe = m;
                if (foe != null) PlayTour.swing(mc, me, foe);
            }
            case "hit" -> {
                Entity e = mc.level.getEntity(Integer.parseInt(doing[1]));
                if (e != null && e.isAlive()) PlayTour.swing(mc, me, e);
            }
            case "shoot" -> { // at the dragon, or whatever its id is
                Entity e = doing.length > 1 ? mc.level.getEntity(Integer.parseInt(doing[1])) : null;
                if (doing.length == 1) for (Entity x : mc.level.entitiesForRendering()) if (x instanceof ClusterDragon d && d.isAlive()) e = d;
                if (e == null || !e.isAlive()) break;
                Vec3 at = e.getBoundingBox().getCenter();
                PlayTour.shootAt(mc, me, at.add(e.position().subtract(e.xo, e.yo, e.zo).scale(at.distanceTo(me.getEyePosition()) / 2.7)));
            }
            case "go" -> {
                Vec3 to = new Vec3(num(doing[1]), num(doing[2]), num(doing[3]));
                if (me.position().subtract(to).horizontalDistance() < 0.6) break;
                PlayTour.look(me, to.add(0, 1.2, 0), 1);
                PlayTour.forward = true;
                PlayTour.jump = me.horizontalCollision;
            }
            default -> {}
        }
    }

    /** What this player's own game shows, a line for each thing. */
    private static void report(Minecraft mc, LocalPlayer me) {
        List<String> out = new ArrayList<>();
        out.add("time=" + System.currentTimeMillis());
        out.add("me=" + at(me));
        out.add("id=" + me.getId());
        out.add("level=" + mc.level.dimension().location());
        out.add("health=" + me.getHealth());
        out.add("doing=" + String.join(" ", doing));
        out.add("vehicle=" + (me.getVehicle() == null ? "" : me.getVehicle().getId()));
        out.add("screen=" + (mc.screen == null ? "" : mc.screen.getClass().getSimpleName()));
        List<String> bars = new ArrayList<>();
        for (LerpingBossEvent b : bars(mc)) bars.add(b.getName().getString() + " " + Math.round(b.getProgress() * 100));
        out.add("bars=" + String.join(",", bars));
        out.add("bossmusic=" + mc.gui.getBossOverlay().shouldPlayMusic());
        out.add("music=" + music(mc));
        BlockPos at = me.blockPosition();
        for (int cx = -2; cx <= 2; cx++)
            for (int cz = -2; cz <= 2; cz++)
                for (var be : mc.level.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz).getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    String where = "@" + p.getX() + "," + p.getY() + "," + p.getZ() + "=";
                    if (be instanceof TrialVaultBlockEntity v) out.add("vault" + where + v.look(me.getUUID(), mc.level.getGameTime()));
                    if (be instanceof TrialCoreBlockEntity c) out.add("core" + where + c.look(me.getUUID(), mc.level.getGameTime()));
                }
        for (Entity e : mc.level.entitiesForRendering())
            if (e != me && (e.distanceTo(me) < 64 || e instanceof ClusterDragon)) out.add("see@" + e.getId() + "=" + at(e) + "," + (e.getVehicle() == null ? "" : e.getVehicle().getId())
                    + "," + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()) + "," + (e instanceof net.minecraft.world.entity.player.Player p ? p.getGameProfile().getName() : ""));
        try {
            Path half = view.resolveSibling(view.getFileName() + ".new");
            Files.writeString(half, String.join("\n", out));
            Files.move(half, view, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            EndOverhaul.LOGGER.warn("PARTY could not write its view", ex);
        }
    }

    private static String at(Entity e) {
        return String.format(java.util.Locale.ROOT, "%.3f,%.3f,%.3f", e.getX(), e.getY(), e.getZ());
    }

    /** The bars on its screen; vanilla keeps them to itself. */
    @SuppressWarnings("unchecked")
    private static java.util.Collection<LerpingBossEvent> bars(Minecraft mc) {
        try {
            var f = net.minecraft.client.gui.components.BossHealthOverlay.class.getDeclaredField("events");
            f.setAccessible(true);
            return ((Map<java.util.UUID, LerpingBossEvent>) f.get(mc.gui.getBossOverlay())).values();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String music(Minecraft mc) {
        try {
            var f = net.minecraft.client.sounds.MusicManager.class.getDeclaredField("currentMusic");
            f.setAccessible(true);
            return f.get(mc.getMusicManager()) instanceof SoundInstance s ? s.getLocation().toString() : "";
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
