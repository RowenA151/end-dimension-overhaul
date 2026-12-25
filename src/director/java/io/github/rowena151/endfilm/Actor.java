package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.FileInputStream;
import java.util.Map;
import javax.annotation.Nullable;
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
    /** Its own acting, its face and its skin: only of a scene that tells them. */
    @Nullable final Rig rig;
    @Nullable final Face features;
    @Nullable NativeImage skin;

    Actor(ClientLevel level, String name, JsonObject def, int id) throws Exception {
        this.name = name;
        this.def = def;
        String type = def.get("type").getAsString();
        if (type.equals("player")) {
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("endfilm", "skin/" + name);
            try (var in = new FileInputStream(new File(Minecraft.getInstance().gameDirectory, "film/" + def.get("skin").getAsString()))) {
                Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(skin = NativeImage.read(in)));
            }
            entity = new Stand(level, name, def.has("called") ? def.get("called").getAsString() : "Traveler", tex, def.has("slim") && def.get("slim").getAsBoolean());
        } else {
            entity = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(level);
        }
        if (def.has("nbt")) {
            CompoundTag tag = TagParser.parseTag(def.get("nbt").getAsString());
            entity.load(tag);
            // what a client only knows by being told: the game's own server side of the same creature says it
            if (def.has("told")) entity.getEntityData().assignValues(told(type, tag));
        }
        if (def.has("scale")) ((LivingEntity) entity).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(num("scale", 1));
        if (def.has("wear")) for (var e : def.getAsJsonObject("wear").entrySet()) {
            var item = new ItemParser(level.registryAccess()).parse(new com.mojang.brigadier.StringReader(e.getValue().getAsString()));
            var stack = new net.minecraft.world.item.ItemStack(item.item(), 1, item.components());
            ((LivingEntity) entity).setItemSlot(EquipmentSlot.byName(e.getKey()), stack);
        }
        Understudy u = Understudy.ALL.get(name);
        entity.setId(u == null ? id : u.getId());
        if (u != null) for (EquipmentSlot s : EquipmentSlot.values()) if (!u.getItemBySlot(s).isEmpty()) ((LivingEntity) entity).setItemSlot(s, u.getItemBySlot(s).copy());
        floor = def.has("floor");
        rig = def.has("rig") ? new Rig(def.getAsJsonArray("rig")) : null;
        features = def.has("features") ? new Face(def.getAsJsonObject("features")) : null;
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

    /** All that the server would tell of such a creature: its settings, its saddle, what it has eaten. */
    private static java.util.List<net.minecraft.network.syncher.SynchedEntityData.DataValue<?>> told(String type, CompoundTag tag) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        return s.submit(() -> {
            Entity e = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(s.getLevel(Director.stage));
            e.load(tag);
            var all = e.getEntityData().getNonDefaultValues();
            return all == null ? java.util.List.<net.minecraft.network.syncher.SynchedEntityData.DataValue<?>>of() : all;
        }).join();
    }

    private int nextFact = -1;

    /**
     * {@code "facts": [[time, name, value], ...]}: what the game tells of a mount only while a real rider's keys move it. A name in capitals is one of its
     * synced values ({@code DATA_CHARGE}); {@code "anim"} plays one of its one-off clips; {@code "hold"} keeps it in a clip (an empty one lets go); {@code "swing"} has a rider swing its hand.
     */
    private void facts(double t) {
        if (!def.has("facts")) return;
        JsonArray all = def.getAsJsonArray("facts");
        if (nextFact < 0) for (nextFact = 0; nextFact < all.size() && all.get(nextFact).getAsJsonArray().get(0).getAsDouble() < t; ) nextFact++; // what was told in the shots before this one
        for (; nextFact < all.size() && all.get(nextFact).getAsJsonArray().get(0).getAsDouble() <= t; nextFact++) {
            JsonArray f = all.get(nextFact).getAsJsonArray();
            String what = f.get(1).getAsString();
            if (what.equals("hold")) {
                if (f.get(2).getAsString().isEmpty()) Acting.HELD.remove(entity.getId());
                else Acting.HELD.put(entity.getId(), f.get(2).getAsString());
            } else if (what.equals("swing")) ((LivingEntity) entity).swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            else if (what.equals("anim")) ((software.bernie.geckolib.animatable.GeoEntity) entity).triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, f.get(2).getAsString());
            else tell(what, f.get(2));
        }
    }

    @SuppressWarnings("unchecked")
    private void tell(String name, com.google.gson.JsonElement value) {
        try {
            var f = entity.getClass().getDeclaredField(name);
            f.setAccessible(true);
            var key = (net.minecraft.network.syncher.EntityDataAccessor<Object>) f.get(null);
            Object was = entity.getEntityData().get(key);
            entity.getEntityData().set(key, was instanceof Boolean ? (Object) (value.getAsDouble() != 0) : was instanceof Byte ? (Object) value.getAsByte()
                    : was instanceof Integer ? (Object) value.getAsInt() : (Object) value.getAsFloat());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("no " + name + " in " + entity.getClass().getSimpleName(), e);
        }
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
        return floor && !flies(t) ? new Vec3(v.x, ground(t) + leap(t), v.z) : v;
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

    /** Whether its path's own height counts at {@code t}: {@code "flies"} are the stretches [from, to] it is thrown or lifted. */
    private boolean flies(double t) {
        return during("flies", t);
    }

    /** Aileron's smoke, as it comes from a player there: {@code "trail"}, stretches [from, to] of signal smoke behind it after a dash; {@code "blast"}, stretches of flames behind it, thrown up by a campfire, the first with a cloud. */
    private void smoke(double t) {
        var level = entity.level();
        var r = entity instanceof LivingEntity l ? l.getRandom() : level.random;
        Vec3 p = entity.position();
        if (during("blast", t)) {
            if (!blown) for (int i = 0; i < 200; i++) puff(i < 40 ? net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE : i < 80 ? net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE : net.minecraft.core.particles.ParticleTypes.SMOKE, p, 0.5, i < 80 ? 0.1 : 0.4, r);
            blown = true;
            if (level.getGameTime() % 3 == 0) for (int i = 0; i < 6; i++) puff(i < 2 ? net.minecraft.core.particles.ParticleTypes.FLAME : i < 5 ? net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE : net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, p, 0.2, i < 5 ? 0.1 : 0, r);
        } else blown = false;
        if (during("trail", t) && level.getGameTime() % 3 == 0) for (int i = 0; i < 2; i++) puff(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, p.subtract(entity.getLookAngle()), 0.1, 0.005, r);
    }

    private boolean blown;

    private void puff(net.minecraft.core.particles.ParticleOptions what, Vec3 p, double wide, double speed, net.minecraft.util.RandomSource r) {
        entity.level().addParticle(what, true, p.x + r.nextGaussian() * wide, p.y + r.nextGaussian() * wide, p.z + r.nextGaussian() * wide, r.nextGaussian() * speed, r.nextGaussian() * speed, r.nextGaussian() * speed);
    }

    /** Whether {@code t} is in one of the stretches [from, to] called {@code key}. */
    private boolean during(String key, double t) {
        if (def.has(key)) for (var j : def.getAsJsonArray(key))
            if (t >= j.getAsJsonArray().get(0).getAsDouble() && t < j.getAsJsonArray().get(1).getAsDouble()) return true;
        return false;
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

    private final float[] legWas = new float[2], legBend = new float[2];
    private final double[] legAt = {-1, -1};

    /** How far a knee is bent by itself: as the leg swings forward, never while it stands or pushes back. {@code pitch}: the leg's, forward is less. */
    float stride(int leg, float pitch, double t) {
        double dt = t - legAt[leg];
        if (dt == 0) return legBend[leg]; // drawn again, for its shadow
        if (dt < 0 || dt > 0.3) legBend[leg] = 0;
        else legBend[leg] += (float) ((Mth.clamp((legWas[leg] - pitch) / dt * 0.24, 0, 65) - legBend[leg]) * (1 - Math.exp(-dt * 18)));
        legWas[leg] = pitch;
        legAt[leg] = t;
        return legBend[leg];
    }

    boolean shown(double t) {
        return t >= from && t < to;
    }

    boolean riding(double t) {
        return mount != null && t >= rideFrom && t < rideTo && seated(t) >= 1;
    }

    /** How far it is in its seat (0: on its own path). {@code "off": [[from, to], ...]}: when it is not on its mount; it takes a moment to get on and off. */
    private double seated(double t) {
        double on = 1;
        if (def.has("off")) for (var o : def.getAsJsonArray("off")) {
            double a = o.getAsJsonArray().get(0).getAsDouble(), b = o.getAsJsonArray().get(1).getAsDouble();
            if (t > a && t < b + 0.35) on = Math.min(on, Math.max(1 - (t - a) / 0.25, t < b ? 0 : (t - b) / 0.35));
        }
        return on;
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
        // a creature on its way looks where it goes, whatever its aim says: none of them flies backwards
        if (aim != null && !(entity instanceof Stand) && !def.has("puppet")) {
            Vec3 d = path(t + 0.15).subtract(path(t - 0.15));
            if (d.horizontalDistance() > 0.6) return new float[] {(float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG)};
        }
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
        // standing, it faces where it goes next, or where it came from
        for (int i = 1; def.has("saddle") && d.horizontalDistance() < 1.0E-4 && i < 80; i++) d = path(t + (i % 2 == 0 ? -i : i) * 0.1 + 0.15).subtract(path(t + (i % 2 == 0 ? -i : i) * 0.1 - 0.15));
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        return new float[] {yaw, pitch};
    }

    /** Where it is: on its own path, or on its mount's seat (eased across as the ride begins). */
    Vec3 pos(double t, Map<String, Actor> cast) {
        if (mount == null || t < rideFrom - 0.0001) return path(t);
        Actor m = cast.get(mount);
        if (seat == null) { // where the game itself seats a rider
            double on = seated(t);
            if (on <= 0) return path(t);
            Vec3 sits = m.pos(t, cast).add(m.entity.getPassengerRidingPosition(entity).subtract(m.entity.position())).subtract(entity.getVehicleAttachmentPoint(m.entity));
            return on >= 1 ? sits : path(t).lerp(sits, on * on * (3 - 2 * on));
        }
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

    /** {@code "bank": 1}: a flyer leans into its turns as far as its speed and the bend ask for, a little before the bend itself, in degrees. */
    private float bank(double t) {
        double much = num("bank", 0);
        if (much == 0) return 0;
        Vec3 now = path(t + 0.65).subtract(path(t - 0.35)), pull = path(t + 0.65).add(path(t - 0.35)).subtract(path(t + 0.15).scale(2)).scale(4);
        double flat = Math.max(0.1, now.horizontalDistance());
        return (float) (Mth.clamp(Math.atan2((now.x * pull.z - now.z * pull.x) / flat * much, 16) * Mth.RAD_TO_DEG, -72, 72));
    }

    private Quaternionf own(double t) {
        float lean = bank(t);
        if (spin == null && lean == 0) return new Quaternionf();
        double[] s = spin == null ? new double[3] : spin.at(t);
        s[2] += lean;
        // in the actor's own frame: pitch tips it forward, whichever way it faces
        float yaw = -angles(t)[0] * Mth.DEG_TO_RAD;
        return new Quaternionf().rotateY(yaw).rotateY((float) Math.toRadians(-s[0])).rotateX((float) Math.toRadians(s[1])).rotateZ((float) Math.toRadians(s[2])).rotateY(-yaw);
    }

    /** Before its tick: at this tick's place, having come from the last one's, so it reads its own speed right. */
    void beforeTick(double t) {
        place(t, 1.0F);
        // what the server says of its place (its understudy stands elsewhere) must not pull at it: the pull reads as great speed, and whoever strolls then runs
        if (entity instanceof LivingEntity l) l.lerpTo(l.getX(), l.getY(), l.getZ(), l.getYRot(), l.getXRot(), 0);
        boolean ground = def.has("ground") && t >= def.getAsJsonArray("ground").get(0).getAsDouble() && t < def.getAsJsonArray("ground").get(1).getAsDouble() && leap(t) == 0 && !flies(t);
        boolean flipped = during("flipped", t);
        if (def.has("flipped")) flip((LivingEntity) entity, flipped);
        // "feel": 1: on the ground only where something is under its feet (over them, head-down), so that it climbs, jumps and falls as a player does
        if (def.has("feel")) ground &= !entity.level().noCollision(entity, entity.getBoundingBox().move(0, flipped ? 0.1 : -0.1, 0));
        entity.setOnGround(ground);
        entity.setSprinting(ground && entity.getDeltaMovement().horizontalDistance() > 0.25); // 5 blocks a second: walking is 4.3, sprinting 5.6
        entity.setInvisible(!shown(t));
        facts(t);
        smoke(t);
        if (floor && ground && shown(t)) steps(t);
        Actor m = mount == null ? null : Director.cast.get(mount);
        if (m != null && riding(t) && entity.getVehicle() != m.entity) entity.startRiding(m.entity, true);
        if (m != null && !riding(t) && entity.isPassenger()) entity.stopRiding();
        if (def.has("glide") && entity instanceof Stand s) s.glide(true);
        if (def.has("swim") && entity instanceof Stand s) {
            s.swims = true;
            s.setPose(Pose.SWIMMING); // a client leaves another player's pose to the server, whose side of it only stands there
        }
        if (def.has("pose")) entity.setPose(Pose.valueOf(def.get("pose").getAsString()));
    }

    /** Head-down or not as the shot says ({@code "flipped": [[from, to], ...]}), whatever the fields by its server side say: what of theirs arrives late would leave it upright under a ceiling. */
    private static void flip(LivingEntity it, boolean over) {
        var g = it.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        g.removeModifier(io.github.rowena151.endoverhaul.gravity.Upfall.MODIFIER);
        g.setBaseValue(over ? -0.08 : 0.08);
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
        // the game draws its dragon from where that turned lately, the other way round
        if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon d) for (double[] lately : d.positions) {
            lately[0] = yaw + 180;
            lately[1] = p.y;
        }
    }
}
