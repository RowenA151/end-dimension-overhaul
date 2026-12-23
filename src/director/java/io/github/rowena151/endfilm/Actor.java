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
    private final Curve path, face, spin, look, seat;
    private final double from, to, rideFrom, rideTo;
    final int light;
    private final String mount;

    Actor(ClientLevel level, String name, JsonObject def, int id) throws Exception {
        this.name = name;
        this.def = def;
        String type = def.get("type").getAsString();
        if (type.equals("player")) {
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("endfilm", "skin/" + name);
            try (var in = new FileInputStream(new File(Minecraft.getInstance().gameDirectory, "film/" + def.get("skin").getAsString()))) {
                Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(NativeImage.read(in)));
            }
            entity = new Stand(level, tex, def.has("slim") && def.get("slim").getAsBoolean());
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
        entity.setId(id);
        path = curve("path");
        face = curve("face");
        spin = curve("spin");
        look = curve("look");
        seat = curve("seat");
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

    private Vec3 path(double t) {
        double[] p = path.at(t);
        return Director.origin.add(p[0], p[1], p[2]);
    }

    boolean shown(double t) {
        return t >= from && t < to;
    }

    boolean riding(double t) {
        return mount != null && t >= rideFrom && t < rideTo;
    }

    /** Which way it faces: its {@code face} keys, or along its path (with its climb as pitch). */
    float[] angles(double t) {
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
        boolean ground = def.has("ground") && t >= def.getAsJsonArray("ground").get(0).getAsDouble() && t < def.getAsJsonArray("ground").get(1).getAsDouble();
        entity.setOnGround(ground);
        entity.setSprinting(ground && entity.getDeltaMovement().horizontalDistance() > 0.2);
        entity.setInvisible(!shown(t));
        Actor m = mount == null ? null : Director.cast.get(mount);
        if (m != null && riding(t) && entity.getVehicle() != m.entity) entity.startRiding(m.entity, true);
        if (m != null && !riding(t) && entity.isPassenger()) entity.stopRiding();
        if (def.has("pose")) entity.setPose(Pose.valueOf(def.get("pose").getAsString()));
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
        float yaw = a[0], pitch = riding(t) ? 0 : a[1], head = yaw;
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
