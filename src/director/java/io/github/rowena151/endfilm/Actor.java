package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.FileInputStream;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * One actor of a scene: a client-side entity whose place is set outright for every picture from its curves, while the
 * game animates it from how it moves. Turned about its middle by {@code spin} (yaw, pitch, roll in degrees).
 */
final class Actor {
    final String name;
    final Entity entity;
    private final JsonObject def;
    private final Curve path, face, spin, look, seat, aim;
    private final double from, to, rideFrom, rideTo;
    final int light;
    private final String mount;
    private final boolean floor;

    Actor(ClientLevel level, String name, JsonObject def, int id) throws Exception {
        this.name = name;
        this.def = def;
        String type = def.get("type").getAsString();
        if (type.equals("player")) {
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("endfilm", "skin/" + name);
            try (var in = new FileInputStream(new File(Minecraft.getInstance().gameDirectory, "film/" + def.get("skin").getAsString()))) {
                Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(NativeImage.read(in)));
            }
            entity = new Stand(level, name, tex, def.has("slim") && def.get("slim").getAsBoolean());
        } else {
            entity = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(level);
        }
        if (def.has("nbt")) {
            CompoundTag tag = TagParser.parseTag(def.get("nbt").getAsString());
            entity.load(tag);
        }
        if (def.has("wear")) for (var e : def.getAsJsonObject("wear").entrySet()) {
            var item = new ItemParser(level.registryAccess()).parse(new com.mojang.brigadier.StringReader(e.getValue().getAsString()));
            var stack = new net.minecraft.world.item.ItemStack(item.item(), 1, item.components());
            ((LivingEntity) entity).setItemSlot(EquipmentSlot.byName(e.getKey()), stack);
        }
        Understudy u = Understudy.ALL.get(name);
        entity.setId(u == null ? id : u.getId());
        if (u != null) for (EquipmentSlot s : EquipmentSlot.values()) if (!u.getItemBySlot(s).isEmpty()) ((LivingEntity) entity).setItemSlot(s, u.getItemBySlot(s).copy());
        floor = def.has("floor");
        path = curve("path");
        face = curve("face");
        spin = curve("spin");
        look = curve("look");
        seat = curve("seat");
        aim = curve("aim");
        from = num("from", -1.0E9);
        to = num("to", 1.0E9);
        light = (int) num("light", 0);
        mount = def.has("ride") ? def.get("ride").getAsString() : null;
        rideFrom = num("rideFrom", 1.0E9);
        rideTo = num("rideTo", 1.0E9);
        Vec3 at = path(from > -1.0E8 ? from : 0);
        entity.moveTo(at.x, at.y, at.z, 0, 0);
        level.addEntity(entity);
    }

    private double num(String key, double other) {
        return def.has(key) ? def.get(key).getAsDouble() : other;
    }

    private Curve curve(String key) {
        return def.has(key) ? new Curve((JsonArray) def.get(key)) : null;
    }

    /** How far its way in this shot is moved, to begin beside a creature (a shot's "beside") or to stay by it ("along"): then it goes on at {@code drift} from {@code shiftAt}. */
    Vec3 shift = Vec3.ZERO, drift = Vec3.ZERO;
    private double shiftAt;
    /** Where it looks, in place of its own {@code aim} (a shot's "watch"). */
    private Vec3 gaze;
    private double gazeAt;

    /** Its way goes along with something that is {@code by} blocks from where the way counts from, and goes at {@code speed}. */
    void along(Vec3 by, Vec3 speed, double t, boolean first) {
        double dt = t - shiftAt, k = 1 - Math.exp(-dt * 3);
        if (!first && dt <= 0) return;
        Vec3 now = shift.add(drift.scale(dt));
        shift = first ? by : now.lerp(by, k);
        drift = first ? speed : drift.lerp(speed, k);
        shiftAt = t;
    }

    void watch(Vec3 it, double t) {
        if (gaze != null && t <= gazeAt) return;
        gaze = gaze == null ? it : gaze.lerp(it, 1 - Math.exp(-(t - gazeAt) * 7));
        gazeAt = t;
    }

    /** {@code "floor": 1} sets the feet on the land under the path. */
    private Vec3 path(double t) {
        double[] p = path.at(t);
        Vec3 v = Director.origin.add(p[0], p[1], p[2]).add(shift).add(drift.scale(t - shiftAt));
        return floor ? new Vec3(v.x, ground(t) + leap(t), v.z) : v;
    }

    /** The land under its way at {@code t}, steps taken smoothly. */
    private double ground(double t) {
        double y = 0;
        for (int i = -2; i <= 2; i++) {
            double[] q = path.at(t + i * 0.05);
            y += Director.floored(Director.origin.add(q[0], q[1], q[2]), true).y / 5;
        }
        return y;
    }

    /**
     * How high a jump has it over the ground at {@code t}. {@code "jumps"} are the times it leaves the ground, as high and as long as the game's own;
     * {@code [time, gravity]} is one where only that share of gravity pulls (0.25 by a Drift Crystal): it comes down wherever its way meets land, a drop included. Its {@code "falls"} end at their time.
     */
    private double leap(double t) {
        if (def.has("jumps")) for (var j : def.getAsJsonArray("jumps")) {
            if (j instanceof JsonArray low) {
                double from = low.get(0).getAsDouble();
                if (t <= from || t > from + 8) continue;
                double foot = ground(from);
                for (double u = from + 0.2; u < t; u += 0.05) if (foot + drift(u - from, low.get(1).getAsDouble()) <= ground(u)) return 0; // down already
                return Math.max(0, foot + drift(t - from, low.get(1).getAsDouble()) - ground(t));
            }
            double k = (t - j.getAsDouble()) / 0.6;
            if (k > 0 && k < 1) return 1.25 * 4 * k * (1 - k);
        }
        if (def.has("falls")) for (var f : def.getAsJsonArray("falls")) { // [when it lands, from how high, the share of its speed the ground gives back]
            double k = t - f.getAsJsonArray().get(0).getAsDouble(), high = f.getAsJsonArray().get(1).getAsDouble(), back = f.getAsJsonArray().get(2).getAsDouble();
            if (k <= 0 && k > -Math.sqrt(high / 12)) return high - 12 * Math.pow(k + Math.sqrt(high / 12), 2);
            for (double v = 24 * Math.sqrt(high / 12) * back, long_ = v / 12; k > 0 && long_ > 0.15; k -= long_, v *= back, long_ = v / 12) if (k < long_) return v * k - 12 * k * k;
        }
        return 0;
    }

    /** The game's own fall, tick by tick: height over the take-off {@code s} seconds after it. */
    private static double drift(double s, double gravity) {
        double y = 0, v = 0.42;
        for (double ticks = s * 20; ticks > 0; ticks--) {
            y += v * Math.min(1, ticks);
            v = (v - 0.08 * gravity) * 0.98;
        }
        return y;
    }

    boolean shown(double t) {
        return t >= from && t < to;
    }

    boolean riding(double t) {
        return mount != null && t >= rideFrom && t < rideTo;
    }

    /** Body yaw, head yaw and pitch. {@code aim} keys, a place from the origin, turn all of it there from its eyes. */
    float[] facing(double t) {
        float[] a = angles(t);
        if (aim != null) return new float[] {a[0], a[0], a[1]};
        if (look == null) return new float[] {a[0], a[0], a[1]};
        double[] l = look.at(t);
        return new float[] {a[0], a[0] + (float) l[0], (float) l[1]};
    }

    /** Which way it faces: its {@code face} keys, or along its path (with its climb as pitch). */
    float[] angles(double t) {
        if (aim != null) {
            double[] g = aim.at(t);
            Vec3 d = (gaze != null ? gaze : Director.origin.add(g[0], g[1], g[2])).subtract(path(t).add(0, 1.62, 0));
            return new float[] {(float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG)};
        }
        if (face != null) {
            double[] f = face.at(t);
            return new float[] {(float) f[0], (float) f[1]};
        }
        Vec3 d = path(t + 0.15).subtract(path(t - 0.15));
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        return new float[] {yaw, pitch};
    }

    /** Where it is: on its own path, or on its mount's seat (eased across as the ride begins). */
    Vec3 pos(double t, Map<String, Actor> cast) {
        if (mount == null || t < rideFrom - 0.0001) return path(t);
        Actor m = cast.get(mount);
        double[] s = seat.at(t);
        Vec3 up = new Vec3(m.turned(t).transform(new org.joml.Vector3f((float) s[0], (float) s[1] - m.entity.getBbHeight() * 0.5F, (float) s[2])))
                .add(0, m.entity.getBbHeight() * 0.5, 0);
        Vec3 on = m.pos(t, cast).add(up);
        double u = Mth.clamp((t - rideFrom) / num("rideEase", 0.35), 0, 1);
        return path(t).lerp(on, u * u * (3 - 2 * u));
    }

    /** Its whole turn in the world, for whoever sits on it. */
    Quaternionf turned(double t) {
        return new Quaternionf(spin(t)).rotateY(-angles(t)[0] * Mth.DEG_TO_RAD);
    }

    Quaternionf spin(double t) {
        Quaternionf q = new Quaternionf();
        if (mount != null && t >= rideFrom && seat != null) {
            float u = (float) Mth.clamp((t - rideFrom) / num("rideEase", 0.35), 0, 1);
            q.set(own(t));
            Actor m = Director.cast.get(mount);
            return q.slerp(m == null ? new Quaternionf() : m.spin(t).mul(own(t)), u);
        }
        return own(t);
    }

    private Quaternionf own(double t) {
        if (spin == null) return new Quaternionf();
        double[] s = spin.at(t);
        // in the actor's own frame: pitch tips it forward, whichever way it faces
        float yaw = -angles(t)[0] * Mth.DEG_TO_RAD;
        return new Quaternionf().rotateY(yaw).rotateY((float) Math.toRadians(-s[0])).rotateX((float) Math.toRadians(s[1])).rotateZ((float) Math.toRadians(s[2])).rotateY(-yaw);
    }

    /** Before its tick: at this tick's place, having come from the last one's, so it reads its own speed right. */
    void beforeTick(double t) {
        place(t, 1.0F);
        boolean ground = def.has("ground") && t >= def.getAsJsonArray("ground").get(0).getAsDouble() && t < def.getAsJsonArray("ground").get(1).getAsDouble() && leap(t) == 0;
        // "feel": 1: on the ground only where something is under its feet, so that it climbs, jumps and falls as a player does
        if (def.has("feel")) ground &= !entity.level().noCollision(entity, entity.getBoundingBox().move(0, -0.1, 0));
        entity.setOnGround(ground);
        entity.setSprinting(ground && entity.getDeltaMovement().horizontalDistance() > 0.2);
        entity.setInvisible(!shown(t));
        if (floor && ground && shown(t)) steps(t);
        Actor m = mount == null ? null : Director.cast.get(mount);
        if (m != null && riding(t) && entity.getVehicle() != m.entity) entity.startRiding(m.entity, true);
        if (m != null && !riding(t) && entity.isPassenger()) entity.stopRiding();
        if (def.has("glide") && entity instanceof Stand s) s.glide(true);
        if (def.has("pose")) entity.setPose(Pose.valueOf(def.get("pose").getAsString()));
    }

    private Vec3 last;
    private double walked;

    /** Its footsteps, as often and as loud as the game makes a player's: this entity is set in its place and never walks by itself. */
    private void steps(double t) {
        Vec3 p = path(t);
        if (last != null && last.distanceTo(p) < 2) walked += last.subtract(p).horizontalDistance() * 0.6;
        last = p;
        if (walked < 1) return;
        walked -= Math.floor(walked);
        net.minecraft.core.BlockPos on = net.minecraft.core.BlockPos.containing(p.x, p.y - 0.2, p.z);
        var sound = entity.level().getBlockState(on).getSoundType(entity.level(), on, entity);
        entity.level().playLocalSound(p.x, p.y, p.z, sound.getStepSound(), net.minecraft.sounds.SoundSource.PLAYERS, sound.getVolume() * 0.15F, sound.getPitch(), false);
    }

    /** Set so that the game's blend between two ticks lands exactly on the curve at time t, with the true speed kept. */
    void place(double t, float partial) {
        Vec3 p = pos(t, Director.cast), v = pos(t + 0.025, Director.cast).subtract(pos(t - 0.025, Director.cast));
        Vec3 now = p.add(v.scale(1 - partial)), old = p.subtract(v.scale(partial));
        entity.setPos(now);
        entity.xo = entity.xOld = old.x;
        entity.yo = entity.yOld = old.y;
        entity.zo = entity.zOld = old.z;
        entity.setDeltaMovement(v);
        float[] a = riding(t) ? Director.cast.get(mount).angles(t) : angles(t);
        // wings open, looking exactly along its flight, the game's own turn of the body divides by nothing and it is not drawn
        float yaw = a[0] + (def.has("glide") ? 1 : 0), pitch = riding(t) ? 0 : a[1], head = yaw;
        if (look != null) {
            double[] l = look.at(t);
            head = yaw + (float) l[0];
            pitch = (float) l[1];
        }
        entity.setYRot(head);
        entity.yRotO = head;
        entity.setXRot(pitch);
        entity.xRotO = pitch;
        if (entity instanceof LivingEntity l) {
            l.yBodyRot = l.yBodyRotO = yaw;
            l.yHeadRot = l.yHeadRotO = head;
        }
    }
}
