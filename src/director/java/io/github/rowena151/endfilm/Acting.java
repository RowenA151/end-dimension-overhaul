package io.github.rowena151.endfilm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endfilm.Limb.Side;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ArmorItem;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Lays an actor's {@link Rig} over whatever has moved its body: vanilla, a resource pack's animations or Better Combat's blows for people,
 * GeckoLib for our creatures. People get elbows and knees with it ({@link Limb}) and a face ({@link Face}).
 */
public final class Acting {
    private Acting() {}

    /** The clip a scene keeps a creature in, by its id ({@code mixin.PoseMixin}). */
    public static final java.util.Map<Integer, String> HELD = new java.util.concurrent.ConcurrentHashMap<>();

    /** The actor whose body is being drawn, while it is. */
    @Nullable static Actor now;
    /** Whether its arms and its legs are drawn with a joint in this picture, and how far each is bent (degrees; right, then left). */
    static boolean arms, legs;
    static final float[] elbow = new float[2], knee = new float[2];
    private static final float HIP = 12;

    static void begin(RenderLivingEvent.Pre<?, ?> e) {
        now = null;
        arms = legs = false;
        for (Actor a : Director.cast.values()) if (a.entity == e.getEntity() && a.rig != null && a.rig.plays(Director.now())) now = a;
    }

    static void end(RenderLivingEvent.Post<?, ?> e) {
        if (now != null && e.getRenderer().getModel() instanceof HumanoidModel<?> m) for (ModelPart p : new ModelPart[] {m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) p.visible = true;
        now = null;
        arms = legs = false;
    }

    /** The parts' last animation of this drawing has run. */
    static void lay(HumanoidModel<?> m) {
        if (now == null) return;
        Rig rig = now.rig;
        double t = Director.now();
        boolean person = m instanceof PlayerModel<?>;
        LivingEntity who = (LivingEntity) now.entity;
        float[] torso = or(rig.at("torso", t), 3), hips = or(rig.at("hips", t), 3), head = or(rig.at("head", t), 3);
        ModelPart[] arm = {m.rightArm, m.leftArm}, leg = {m.rightLeg, m.leftLeg};
        float grew = m.head.y; // an Enderman's shoulders are higher up than a person's
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            float[] a = rig.at(i == 0 ? "armR" : "armL", t), s = or(rig.at(i == 0 ? "shoulderR" : "shoulderL", t), 3);
            // left alone, an arm hangs a little bent, and more as it swings forward
            float bend = 8 + 0.3F * Math.max(0, -arm[i].xRot * Mth.RAD_TO_DEG);
            if (a != null) {
                Quaternionf to = turn(-a[0], -side * a[2], side * a[1]).rotateY(rad(-side * a[3]));
                set(arm[i], turned(arm[i]).slerp(to, Mth.clamp(a[5], 0, 1)));
                bend = Mth.lerp(Mth.clamp(a[5], 0, 1), Math.min(bend, 60), a[4]);
            }
            elbow[i] = Math.min(bend, 150);
            arm[i].x -= side * s[1];
            arm[i].y -= s[0];
            arm[i].z -= s[2];
        }
        // the trunk leans from the hips and takes the arms along; the eyes stay level
        Quaternionf lean = turn(torso[0], torso[1], torso[2]);
        for (ModelPart p : new ModelPart[] {m.body, m.head, arm[0], arm[1]}) {
            Vector3f at = lean.transform(new Vector3f(p.x, p.y - grew - HIP, p.z));
            p.x = at.x + hips[0];
            p.y = at.y + grew + HIP - hips[1];
            p.z = at.z - hips[2];
            if (p != m.head) set(p, new Quaternionf(lean).mul(turned(p)));
        }
        set(m.head, turned(m.head).mul(turn(head[0], head[1], head[2])));
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            float[] l = rig.at(i == 0 ? "legR" : "legL", t);
            Quaternionf own = turned(leg[i]);
            float bend = now.stride(i, leg[i].xRot * Mth.RAD_TO_DEG, t);
            if (l != null) {
                float w = Mth.clamp(l[4], 0, 1);
                own.slerp(turn(-l[0], -side * l[2], side * l[1]), w);
                bend = Mth.lerp(w, bend, l[3]);
            }
            if (person && bend > 0) own.rotateX(rad(-bend * 0.4F));
            if (hips[0] != 0 || hips[1] != 0 || hips[2] != 0) {
                // the feet stay where they stand
                Vector3f foot = own.transform(new Vector3f(0, 6, 0)).add(new Quaternionf(own).rotateX(rad(bend)).transform(new Vector3f(0, 6, 0)));
                foot.sub(hips[0], -hips[1], -hips[2]);
                float far = Math.min(foot.length(), 11.99F);
                bend = person ? (float) (2 * Math.acos(far / 12) * Mth.RAD_TO_DEG) : 0;
                float pitch = (float) Math.atan2(foot.z, foot.y), roll = (float) -Math.asin(Mth.clamp(foot.x / foot.length(), -1, 1));
                own = new Quaternionf().rotateZ(roll).rotateX(pitch - rad(bend / 2)).rotateY(l == null ? 0 : rad(-side * l[2] * l[4]));
                leg[i].x += hips[0];
                leg[i].y -= hips[1];
                leg[i].z -= hips[2];
            }
            knee[i] = Mth.clamp(bend, 0, 150);
            set(leg[i], own);
        }
        m.hat.copyFrom(m.head);
        if (m instanceof PlayerModel<?> p) {
            p.jacket.copyFrom(p.body);
            // armour is drawn on straight limbs
            arms = !(who.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem);
            legs = !(who.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ArmorItem || who.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem);
            p.leftSleeve.copyFrom(p.leftArm);
            p.rightSleeve.copyFrom(p.rightArm);
            p.leftPants.copyFrom(p.leftLeg);
            p.rightPants.copyFrom(p.rightLeg);
            p.leftArm.visible = p.rightArm.visible = !arms;
            p.leftSleeve.visible = p.rightSleeve.visible = !arms;
            p.leftLeg.visible = p.rightLeg.visible = !legs;
            p.leftPants.visible = p.rightPants.visible = !legs;
        }
    }

    /** What is held goes along with the forearm. */
    public static void hand(HumanoidArm side, PoseStack pose) {
        if (now == null || !arms) return;
        pose.translate(0, Side.ARM.joint / 16, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-elbow[side == HumanoidArm.RIGHT ? 0 : 1]));
        pose.translate(0, -Side.ARM.joint / 16, 0);
    }

    static float rad(float degrees) {
        return degrees * Mth.DEG_TO_RAD;
    }

    private static float[] or(@Nullable float[] v, int n) {
        return v == null ? new float[n] : v;
    }

    /** As the game's model parts turn: about x, then y, then z. */
    static Quaternionf turn(float x, float y, float z) {
        return new Quaternionf().rotationZYX(rad(z), rad(y), rad(x));
    }

    private static Quaternionf turned(ModelPart p) {
        return new Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot);
    }

    private static void set(ModelPart p, Quaternionf q) {
        Vector3f e = q.getEulerAnglesZYX(new Vector3f());
        p.setRotation(e.x, e.y, e.z);
    }

    // ---- our creatures: a track "bone:NAME" is [pitch, yaw, roll, x, y, z] on top of the clip that plays

    private record Was(GeoBone bone, float rx, float ry, float rz, float px, float py, float pz) {}

    /** By model: GeckoLib skips a model's second drawing in one picture, so another kind drawn in between must leave this one's bones alone. */
    private static final java.util.Map<Object, List<Was>> LENT = new java.util.HashMap<>();

    /** Before GeckoLib moves a model's bones: they are shared by all of its kind, so what was added for one is taken off again. */
    public static void clean(Object model) {
        List<Was> lent = LENT.remove(model);
        if (lent != null) for (Was w : lent) {
            w.bone.updateRotation(w.rx, w.ry, w.rz);
            w.bone.updatePosition(w.px, w.py, w.pz);
            w.bone.resetStateChanges();
        }
    }

    public static void bones(Object model, Object who, java.util.function.Function<String, java.util.Optional<GeoBone>> find) {
        if (!(who instanceof Entity)) return;
        for (Actor a : Director.cast.values()) {
            if (a.entity != who || a.rig == null) continue;
            double t = Director.now();
            for (String name : a.rig.names(t)) {
                if (!name.startsWith("bone:")) continue;
                GeoBone b = find.apply(name.substring(5)).orElseThrow(() -> new IllegalArgumentException("no " + name + " in " + a.name));
                float[] v = a.rig.at(name, t);
                LENT.computeIfAbsent(model, m -> new ArrayList<>()).add(new Was(b, b.getRotX(), b.getRotY(), b.getRotZ(), b.getPosX(), b.getPosY(), b.getPosZ()));
                b.updateRotation(b.getRotX() - rad(v[0]), b.getRotY() - rad(v[1]), b.getRotZ() + rad(v[2]));
                b.updatePosition(b.getPosX() + v[3], b.getPosY() + v[4], b.getPosZ() + v[5]);
            }
        }
    }
}
