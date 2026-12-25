package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.FileInputStream;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A shot in which the game's own player really flies, on the game's own keys and physics, seen by the game's own camera: so whatever a flight mod (Aileron) does to
 * either is in the picture. {@code "pilot": {"way": [[x, y, z], ...], "speed", "skin", "wear": {slot: item}, "front", "crouch": [from, to], "dash": [times], "charges", "turn", "light"}}:
 * {@code way} is in the world's coordinates and only what it steers after: how fast it goes, and so when it gets where, is the flight's. {@code crouch}: it starts standing (on a
 * campfire, say) and sneaks for that long. {@code dash}: seconds at which it taps the jump key, which is Aileron's dash, with {@code charges} of its smokestack.
 */
public final class Pilot {
    private static final Minecraft MC = Minecraft.getInstance();
    @Nullable private static JsonObject how;
    @Nullable private static PlayerSkin skin;
    private static Vec3[] way;
    private static double along;
    private static int ticks;
    private static double begun;
    private static boolean flies;

    private Pilot() {}

    static boolean on() {
        return how != null;
    }

    /** The skin of whoever flies, as {@code AbstractClientPlayer.getSkin} is to answer; null while nobody does. */
    @Nullable
    public static PlayerSkin skin(Object player) {
        return how != null && player == MC.player ? skin : null;
    }

    /** The shot is set up: dressed, and waiting at the first place while the land comes. */
    static void ready(@Nullable JsonObject shot) {
        if (shot == null) {
            if (how == null) return;
            how = null;
            keys(false, false);
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            Director.command("gamemode spectator @a");
            Director.command("clear @a");
            return;
        }
        // without it the wings below are refused and the player drops like a stone
        if (!net.neoforged.fml.ModList.get().isLoaded("aileron")) throw new IllegalStateException("a pilot shot needs Aileron: open the stage with AILERON=1");
        how = shot;
        JsonArray w = shot.getAsJsonArray("way");
        way = new Vec3[w.size()];
        for (int i = 0; i < way.length; i++) way[i] = new Vec3(w.get(i).getAsJsonArray().get(0).getAsDouble(), w.get(i).getAsJsonArray().get(1).getAsDouble(), w.get(i).getAsJsonArray().get(2).getAsDouble());
        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("endfilm", "skin/pilot");
        try (var in = new FileInputStream(new File(MC.gameDirectory, "film/" + (shot.has("skin") ? shot.get("skin").getAsString() : "traveler.png")))) {
            MC.getTextureManager().register(tex, new DynamicTexture(NativeImage.read(in)));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("no skin for the pilot", e);
        }
        skin = new PlayerSkin(tex, null, null, null, PlayerSkin.Model.WIDE, true);
        Director.command("gamemode creative @a");
        Director.command("clear @a");
        if (shot.has("wear")) for (var e : shot.getAsJsonObject("wear").entrySet()) Director.command("item replace entity @a " + e.getKey() + " with " + e.getValue().getAsString());
        MC.options.setCameraType(shot.has("front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        flies = false;
        along = 0;
        // still on the wing from the shot before, it could not start again
        MC.player.stopFallFlying();
        var server = MC.getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().forEach(net.minecraft.world.entity.player.Player::stopFallFlying));
    }

    static int light() {
        return (int) num("light", 8);
    }

    static Vec3 start() {
        return way[0];
    }

    /** Every picture until the shot runs: at its place, looking down its way. */
    static void hold() {
        LocalPlayer p = MC.player;
        Vec3 a = way[0];
        p.setPos(a);
        p.xo = p.xOld = a.x;
        p.yo = p.yOld = a.y;
        p.zo = p.zOld = a.z;
        p.setDeltaMovement(Vec3.ZERO);
        p.getAbilities().flying = p.getAbilities().mayfly;
        turn(p, how.has("crouch") ? level() : way[1].subtract(a), 360);
        p.yRotO = p.getYRot();
        p.xRotO = p.getXRot();
        p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = p.getYRot();
    }

    /** The shot runs: let go. */
    static void go(double t) {
        begun = t;
        LocalPlayer p = MC.player;
        ticks = 0;
        flies = true;
        p.getAbilities().flying = false;
        p.getAbilities().mayfly = false; // or two taps of the jump key are a creative player's flight, not the wings
        p.onUpdateAbilities();
        var server = MC.getSingleplayerServer();
        int charges = (int) num("charges", 0);
        if (charges > 0) server.execute(() -> server.getPlayerList().getPlayers().forEach(s -> {
            try { // Aileron's own count; the film stage is not built against it
                s.getClass().getMethod("setSmokestackCharges", int.class).invoke(s, charges);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("this Aileron has no charges", e);
            }
        }));
        if (how.has("crouch")) return;
        p.setDeltaMovement(way[1].subtract(way[0]).normalize().scale(num("speed", 1.2)));
        p.setOnGround(false);
        p.startFallFlying();
        p.connection.send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
    }

    /** Before each tick of the game while the shot runs: hands on the keys and the mouse. */
    static void tick() {
        if (how == null || !flies) return;
        // its own count, not the picture's time: a draft makes few pictures, and all the ticks in one would see the same time
        double t = begun + ticks * 0.05;
        LocalPlayer p = MC.player;
        Vec3 at = p.position();
        double speed = p.getDeltaMovement().length();
        Vec3 aim = ahead(at, 9 + 7 * speed);
        double up = how.has("crouch") ? how.getAsJsonArray("crouch").get(1).getAsDouble() : -1.0E9;
        turn(p, t < up - 0.35 ? level() : aim.subtract(at), num("turn", 5));
        // as a player does it: a hop off the fire, and the jump key again opens the wings; only on open wings does the launch carry it
        boolean down = t < up - 0.12 && t >= how.getAsJsonArray("crouch").get(0).getAsDouble(), tap = t >= up - 0.32 && t < up - 0.22 || t >= up - 0.12 && t < up;
        if (how.has("dash")) for (var d : how.getAsJsonArray("dash")) tap |= t >= d.getAsDouble() && t < d.getAsDouble() + 0.1;
        keys(down, tap);
        boolean touches = p.isFallFlying() && (p.horizontalCollision || p.verticalCollision);
        if (ticks++ % 10 == 0 || touches) Director.LOG.info(String.format(Locale.ROOT, "FILM pilot %.2f s at %.1f %.1f %.1f, %.1f blocks a second, pitch %.0f%s%s", t, at.x, at.y, at.z, speed * 20, p.getXRot(), p.isFallFlying() ? "" : ", not flying", touches ? ", TOUCHES THE LAND" : ""));
    }

    /** The way it will go, looked along from the ground. */
    private static Vec3 level() {
        Vec3 d = way[way.length - 1].subtract(way[0]);
        return new Vec3(d.x, -0.15 * d.horizontalDistance(), d.z);
    }

    private static void keys(boolean sneak, boolean jump) {
        MC.options.keyShift.setDown(sneak);
        MC.options.keyJump.setDown(jump);
    }

    /** Eased like a hand on a mouse, at most {@code most} degrees a tick. */
    private static void turn(LocalPlayer p, Vec3 to, double most) {
        double yaw = Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG - 90, pitch = -Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG, part = most >= 360 ? 1 : 0.22;
        // straight down there is no telling where ahead is
        if (to.horizontalDistance() < 0.05 * Math.abs(to.y)) yaw = p.getYRot();
        p.setYRot(p.getYRot() + (float) Mth.clamp(Mth.wrapDegrees(yaw - p.getYRot()) * part, -most, most));
        p.setXRot((float) Mth.clamp(p.getXRot() + Mth.clamp((pitch - p.getXRot()) * part, -most, most), -89, 89));
    }

    /** The place {@code far} blocks on along the way from where the flight is by now (never back). */
    private static Vec3 ahead(Vec3 at, double far) {
        double best = Double.MAX_VALUE, here = 0, from = along;
        for (int i = 0; i + 1 < way.length; i++) {
            Vec3 leg = way[i + 1].subtract(way[i]);
            double l = leg.length(), u = Mth.clamp(at.subtract(way[i]).dot(leg) / (l * l), 0, 1), d = way[i].add(leg.scale(u)).distanceTo(at) + 0.02 * Math.abs(here + u * l - from);
            if (here + u * l >= from - 1 && here < from + 60 && d < best) {
                best = d;
                along = Math.max(from, here + u * l);
            }
            here += l;
        }
        double left = along + far;
        for (int i = 0; i + 1 < way.length; i++) {
            Vec3 leg = way[i + 1].subtract(way[i]);
            double l = leg.length();
            if (left <= l || i + 2 == way.length) return way[i].add(leg.scale(left / l));
            left -= l;
        }
        return way[way.length - 1];
    }

    private static double num(String key, double other) {
        return how.has(key) ? how.get(key).getAsDouble() : other;
    }
}
