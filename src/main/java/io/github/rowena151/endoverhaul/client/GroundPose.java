package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.grip.Grip;
import io.github.rowena151.endoverhaul.anim.grip.LegSolver;
import io.github.rowena151.endoverhaul.anim.grip.Limb;
import io.github.rowena151.endoverhaul.anim.grip.Stance;
import io.github.rowena151.endoverhaul.anim.grip.Surface;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/**
 * Lays a {@link Grip} or a {@link Stance} on the bones of one model, over whatever its clips and life layer posed: the body's lean,
 * the parts that bend after the ground, and each foot on its spot. Bones are shared by all of a kind, so it keeps nothing but their measures.
 */
final class GroundPose {
    private final GroundRig rig;
    private final int legs, joints;
    /** Each leg's bones, hip first; the joints; the feelers. */
    private final GeoBone[][] leg;
    private final GeoBone[] joint, feeler;
    /** Per joint and leg: which joint it hangs from, or -1. */
    private final int[] jointOn, legOn, half;
    /** On the model as it is made: where each sole stands, each hip is, and (from its last bone's own place) each sole. */
    private final Vector3d[] rest, hips, tips;
    private final Vector3d[] restNow, hipsNow, clip, ends;
    private final double[] long_;
    private final Matrix4d[] bent;
    private final double[] total;
    /** Which way each foot looked before the body was turned. */
    private final Quaterniond[] flat;
    /** The model these were measured on (a resource reload bakes another), and whether it has them all. */
    @Nullable private GeoBone root;
    private boolean fits;

    private final LegSolver solver = new LegSolver();
    private final Limb limb = new Limb();
    private final Matrix4d m = new Matrix4d(), inverse = new Matrix4d();
    private final Vector3d a = new Vector3d(), b = new Vector3d(), c = new Vector3d(), d = new Vector3d(), pole = new Vector3d(), hinge = new Vector3d();
    private final Quaterniond was = new Quaterniond(), turn = new Quaterniond(), parent = new Quaterniond(), lean = new Quaterniond();
    private final Vector3d move = new Vector3d(), euler = new Vector3d();

    GroundPose(GroundRig rig) {
        this.rig = rig;
        legs = rig.legs().length;
        joints = rig.joints().length;
        leg = new GeoBone[legs][];
        half = new int[legs];
        for (int i = 0; i < legs; i++) {
            leg[i] = new GeoBone[rig.legs()[i].bones().length];
            half[i] = rig.legs()[i].half();
        }
        joint = new GeoBone[joints];
        feeler = new GeoBone[rig.feelers().length];
        jointOn = new int[joints];
        legOn = new int[legs];
        rest = points(legs);
        hips = points(legs);
        tips = points(legs);
        restNow = points(legs);
        hipsNow = points(legs);
        clip = points(legs);
        ends = points(legs);
        long_ = new double[legs];
        bent = new Matrix4d[joints];
        for (int j = 0; j < joints; j++) bent[j] = new Matrix4d();
        total = new double[joints];
        flat = new Quaterniond[legs];
        for (int i = 0; i < legs; i++) flat[i] = new Quaterniond();
    }

    private static Vector3d[] points(int n) {
        Vector3d[] v = new Vector3d[n];
        for (int i = 0; i < n; i++) v[i] = new Vector3d();
        return v;
    }

    /** Finds and measures its bones. False if this model lacks one of them. */
    boolean measure(@Nullable GeoBone root, Function<String, GeoBone> bones) {
        if (root == null) return false;
        if (this.root == root) return fits;
        this.root = root;
        fits = false;
        for (int i = 0; i < legs; i++) for (int p = 0; p < leg[i].length; p++) if ((leg[i][p] = bones.apply(rig.legs()[i].bones()[p])) == null) return false;
        for (int j = 0; j < joints; j++) if ((joint[j] = bones.apply(rig.joints()[j])) == null) return false;
        for (int f = 0; f < feeler.length; f++) if ((feeler[f] = bones.apply(rig.feelers()[f])) == null) return false;
        for (int j = 0; j < joints; j++) jointOn[j] = on(joint[j].getParent());
        for (int i = 0; i < legs; i++) {
            GeoBone hip = leg[i][0], last = leg[i][leg[i].length - 1];
            legOn[i] = on(hip.getParent());
            tip(last, rig.legs()[i].way() == GroundRig.Way.SPREAD, tips[i]);
            chain(hip.getParent(), m.identity(), true).transformPosition(hips[i].set(hip.getPivotX(), hip.getPivotY(), hip.getPivotZ()).div(16));
            chain(last, m.identity(), true).transformPosition(rest[i].set(tips[i]));
            rest[i].y = 0; // flat on the ground, where its clips stand
            // to its ankle, or its sole
            boolean level = rig.legs()[i].level();
            if (level) b.set(last.getPivotX(), last.getPivotY(), last.getPivotZ()).div(16);
            else b.set(tips[i]);
            a.set(hip.getPivotX(), hip.getPivotY(), hip.getPivotZ()).div(16);
            if (leg[i].length < (level ? 3 : 2)) long_[i] = a.distance(b);
            else {
                c.set(leg[i][1].getPivotX(), leg[i][1].getPivotY(), leg[i][1].getPivotZ()).div(16);
                long_[i] = a.distance(c) + c.distance(b);
            }
        }
        return fits = true;
    }

    /** The joint {@code bone} is or hangs from, or -1. */
    private int on(@Nullable GeoBone bone) {
        for (GeoBone b = bone; b != null; b = b.getParent())
            for (int j = 0; j < joints; j++) if (joint[j] == b) return j;
        return -1;
    }

    /** The far end of a leg's last bone, as it is made: of one that lies out to the side the tip, else the middle of its sole. */
    private void tip(GeoBone bone, boolean spread, Vector3d to) {
        a.set(1.0E9);
        b.set(-1.0E9);
        double px = bone.getPivotX() / 16, far = -1;
        for (GeoCube cube : bone.getCubes()) for (GeoQuad quad : cube.quads()) {
            if (quad == null) continue;
            for (GeoVertex v : quad.vertices()) {
                Vector3f p = v.position();
                a.min(c.set(p));
                b.max(c);
            }
        }
        if (spread && b.x - a.x > b.y - a.y) {
            for (GeoQuad quad : bone.getCubes().getFirst().quads()) if (quad != null) for (GeoVertex v : quad.vertices()) {
                if (Math.abs(v.position().x() - px) <= far) continue;
                far = Math.abs(v.position().x() - px);
                to.set(v.position().x(), bone.getPivotY() / 16, bone.getPivotZ() / 16);
            }
        } else to.set((a.x + b.x) / 2, a.y, (a.z + b.z) / 2);
    }

    // Crawling

    /**
     * Bends its parts and puts its feet on their holds; the lean itself is the renderer's or {@link #lean}'s, after this. {@code share}: how much
     * of all this shows, 0 to 1. {@code tapLeft}, {@code tapRight}: how far down its feelers are, 0 to 1.
     */
    void crawl(Grip grip, Surface ground, double share, double tapLeft, double tapRight) {
        // The body's parts, each hinge's bend carried on to what hangs from it. (As the model is made: its clips' own sway would trip the feet.)
        double over = 0;
        for (int j = 0; j < joints; j++) {
            GeoBone bone = joint[j];
            Matrix4d h = hinge(j);
            h.transformPosition(a.set(bone.getPivotX() / 16, bone.getPivotY() / 16, (bone.getPivotZ() + rig.ends()[j]) / 16));
            double before = jointOn[j] < 0 ? 0 : total[jointOn[j]], angle = grip.bend(j, ground, a, rig.about(), before, Math.toRadians(rig.limit())) * share;
            total[j] = before + angle;
            if (rig.ends()[j] < 0) over = Math.max(over, total[j]);
            turned(j, -angle);
        }
        for (int f = 0; f < feeler.length; f++) {
            double down = Math.min(1, over / 0.8) * (0.25 + 0.75 * (f % 2 == 0 ? tapLeft : tapRight));
            if (down > 0.01) pitch(feeler[f], -Math.toRadians(42) * down);
        }

        for (int i = 0; i < legs; i++) {
            restNow[i].set(rest[i]);
            hipsNow[i].set(hips[i]);
            if (legOn[i] >= 0) {
                bent[legOn[i]].transformPosition(restNow[i]);
                bent[legOn[i]].transformPosition(hipsNow[i]);
            }
            chain(leg[i][leg[i].length - 1], m.identity(), false).transformPosition(clip[i].set(tips[i]));
        }
        if (legs > 0) {
            grip.feet(ground, restNow, hipsNow, clip, half, long_[0]);
            double w = grip.rough() * share;
            for (int i = 0; i < legs && w >= 0.01; i++) {
                // A foot its clip lifts high (a strike, a threat, grooming) is the clip's.
                double lifted = Mth.clamp((clip[i].y - restNow[i].y) * 16 / Math.max(0.5, 16 * long_[0] / 25) - 4, 0, 3) / 3;
                double k = w * (1 - lifted * lifted * (3 - 2 * lifted));
                if (k > 0.01) reach(i, grip.foot(i, a), k);
            }
        }
    }

    /** Lays a lean that was worked out for the whole creature on its root bone: {@code by} in the world, {@code yaw} its own turn, {@code offset} from where it stands (blocks of the model). */
    void lean(Quaterniond by, double yaw, Vector3d offset, double share) {
        turn.identity().rotateY(yaw);
        lean.set(turn).conjugate().mul(by).mul(turn);
        turn.transformInverse(move.set(offset));
        root(lean, move, share);
    }

    private void root(Quaterniond by, Vector3d by2, double share) {
        turn.identity().slerp(by, share);
        turn.transform(a.set(-root.getPosX(), root.getPosY(), root.getPosZ()).div(16)).fma(share, by2);
        was.identity().rotateZYX(root.getRotZ(), root.getRotY(), root.getRotX());
        rotate(root, turn.mul(was));
        root.updatePosition((float) (-16 * a.x), (float) (16 * a.y), (float) (16 * a.z));
        root.resetStateChanges();
    }

    /** The clips that climb turn the whole model up the wall: the lean does that, so that turn goes. */
    void level() {
        if (root.getRotX() == 0) return;
        float share = Math.min(1, Math.abs(root.getRotX()) / (80 * Mth.DEG_TO_RAD));
        root.setRotX(0);
        root.updatePosition(root.getPosX(), root.getPosY() * (1 - share), root.getPosZ() * (1 - share));
        root.resetStateChanges();
    }

    /** Joint {@code j}'s place as made, after the bends of those it hangs from; {@link #turned} then turns it. */
    private Matrix4d hinge(int j) {
        return jointOn[j] < 0 ? bent[j].identity() : bent[j].set(bent[jointOn[j]]);
    }

    private void turned(int j, double angle) {
        double px = joint[j].getPivotX() / 16, py = joint[j].getPivotY() / 16, pz = joint[j].getPivotZ() / 16;
        bent[j].translate(px, py, pz).rotateX(angle).translate(-px, -py, -pz);
        if (Math.abs(angle) > 1.0E-4) pitch(joint[j], angle);
    }

    private static void pitch(GeoBone bone, double by) {
        bone.setRotX((float) (bone.getRotX() + by));
        bone.resetStateChanges(); // as the life layer does, so its clip still resets it next frame
    }

    /** Turns leg {@code i}'s hip and knee so its foot is at {@code foot} (on the model), {@code k} of the way from its clip. */
    private void reach(int i, Vector3d foot, double k) {
        GeoBone hip = leg[i][0], knee = leg[i][1];
        chain(hip.getParent(), m.identity(), false);
        double hx = hip.getPivotX() / 16, hy = hip.getPivotY() / 16, hz = hip.getPivotZ() / 16;
        m.invertAffine(inverse).transformPosition(foot).sub(hx, hy, hz);
        // The knee and what is past it, as the clip has the ankle.
        double thigh = (knee.getPivotX() - hip.getPivotX()) / 16;
        b.set(tips[i]);
        if (leg[i].length > 2) local(leg[i][2], m.identity(), false).transformPosition(b);
        b.sub(knee.getPivotX() / 16, knee.getPivotY() / 16, knee.getPivotZ() / 16);
        pole.set(rest[i]).sub(hips[i]).setComponent(1, 0);
        pole.normalize(0.5).add(0, 1, 0);
        solver.solve(thigh, b.x, b.y, foot, pole);
        was.identity().rotateZYX(hip.getRotZ(), hip.getRotY(), hip.getRotX());
        rotate(hip, was.slerp(solver.hip, k));
        knee.setRotZ((float) Mth.lerp(k, knee.getRotZ(), LegSolver.near(solver.knee, knee.getRotZ())));
        knee.resetStateChanges();
    }

    // Standing

    void stand(Stance stance, Surface ground, double share) {
        // What its clips do with it lying down or upside down is theirs.
        local(root, m.identity(), false);
        share *= Mth.clamp((m.m11() - 0.5) * 4, 0, 1);
        for (int i = 0; i < legs; i++) {
            GeoBone hip = leg[i][0], last = leg[i][leg[i].length - 1];
            chain(hip.getParent(), m.identity(), false).transformPosition(hipsNow[i].set(hip.getPivotX(), hip.getPivotY(), hip.getPivotZ()).div(16));
            chain(last, m.identity(), false).transformPosition(clip[i].set(tips[i]));
            m.getNormalizedRotation(flat[i]);
            if (rig.legs()[i].level()) m.transformPosition(ends[i].set(last.getPivotX(), last.getPivotY(), last.getPivotZ()).div(16));
            else ends[i].set(clip[i]);
            stance.foot(i, ground, clip[i], hipsNow[i], ends[i], long_[i]);
        }
        stance.settle();
        if (!stance.uneven()) return;
        share *= stance.contact();
        if (share < 0.01) return;
        root(stance.tilt(), stance.origin(), share);

        for (int j = 0; j < joints; j++) {
            GeoBone bone = joint[j];
            Matrix4d h = hinge(j);
            double y = bone.getPivotY() / 16;
            h.transformPosition(a.set(bone.getPivotX() / 16, y, bone.getPivotZ() / 16));
            h.transformPosition(b.set(bone.getPivotX() / 16, y, (bone.getPivotZ() + rig.ends()[j]) / 16));
            stance.tilt().transform(a).add(stance.origin());
            stance.tilt().transform(b).add(stance.origin());
            turned(j, stance.bend(j, ground, a, b, y, Math.toRadians(rig.limit())) * share);
        }

        for (int i = 0; i < legs; i++) {
            ends[i].fma(share, stance.off(i));
            step(i, share * (stance.hangs(i) ? 0.3 : 1));
        }
    }

    /** Takes the end of leg {@code i} to {@link #ends}, from where it is now that the body has moved. */
    private void step(int i, double keep) {
        GeoBone hip = leg[i][0], last = leg[i][leg[i].length - 1];
        GroundRig.Leg how = rig.legs()[i];
        chain(hip.getParent(), m.identity(), false);
        m.getNormalizedRotation(parent);
        m.transformPosition(a.set(hip.getPivotX(), hip.getPivotY(), hip.getPivotZ()).div(16));
        if (how.level()) chain(last, m.identity(), false).transformPosition(c.set(last.getPivotX(), last.getPivotY(), last.getPivotZ()).div(16));
        else chain(last, m.identity(), false).transformPosition(c.set(tips[i]));
        switch (how.way()) {
            case SOCKET -> {
                parent.transformInverse(d.set(ends[i]).sub(c));
                double most = 0.11, l = d.length();
                if (l > most) d.mul(most / l);
                hip.updatePosition((float) (hip.getPosX() - 16 * d.x), (float) (hip.getPosY() + 16 * d.y), (float) (hip.getPosZ() + 16 * d.z));
                hip.resetStateChanges();
            }
            case STUMP -> {
                c.sub(a);
                d.set(ends[i]).sub(a);
                float long_ = (float) Mth.clamp(d.length() / Math.max(1.0E-4, c.length()), 0.55, 1.5);
                turnBy(hip, turn.rotationTo(c, d));
                hip.setScaleY(hip.getScaleY() * long_);
                hip.resetStateChanges();
                if (how.level()) {
                    last.setScaleY(last.getScaleY() / long_);
                    last.resetStateChanges();
                }
            }
            default -> {
                GeoBone knee = leg[i][1];
                chain(hip, m.identity(), false).transformPosition(b.set(knee.getPivotX(), knee.getPivotY(), knee.getPivotZ()).div(16));
                m.getNormalizedRotation(lean); // the hip's, which the knee turns in
                hinge.set(how.way() == GroundRig.Way.ELBOW ? -1 : 1, 0, 0);
                limb.solve(a, b, c, ends[i], hinge);
                turnBy(hip, limb.hip);
                parent.set(lean);
                turnBy(knee, limb.knee);
            }
        }
        if (how.level()) {
            // its foot as its clip had it, whatever the leg does
            chain(last.getParent(), m.identity(), false);
            m.getNormalizedRotation(parent);
            parent.conjugate().mul(flat[i]);
            was.identity().rotateZYX(last.getRotZ(), last.getRotY(), last.getRotX());
            rotate(last, was.slerp(parent, keep));
        }
    }

    /** Turns {@code bone} by {@code by}, a turn in the model's space, as it hangs from something turned by {@link #parent}. */
    private void turnBy(GeoBone bone, Quaterniond by) {
        was.set(parent).conjugate().mul(by).mul(parent);
        rotate(bone, was.rotateZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX()));
    }

    private void rotate(GeoBone bone, Quaterniond to) {
        to.getEulerAnglesZYX(euler);
        bone.updateRotation((float) euler.x, (float) euler.y, (float) euler.z);
        bone.resetStateChanges();
    }

    /** {@code bone}'s place on the model after {@code to}, with every bone it hangs from: posed as now, or as made. */
    static Matrix4d chain(@Nullable GeoBone bone, Matrix4d to, boolean made) {
        if (bone == null) return to;
        return local(bone, chain(bone.getParent(), to, made), made);
    }

    /** One bone's own turn, as GeckoLib draws it (RenderUtil.prepMatrixForBone), in blocks. */
    private static Matrix4d local(GeoBone b, Matrix4d to, boolean made) {
        double px = b.getPivotX() / 16, py = b.getPivotY() / 16, pz = b.getPivotZ() / 16;
        if (made) {
            var s = b.getInitialSnapshot();
            return to.translate(px, py, pz).rotateZYX(s.getRotZ(), s.getRotY(), s.getRotX()).translate(-px, -py, -pz);
        }
        return to.translate(-b.getPosX() / 16 + px, b.getPosY() / 16 + py, b.getPosZ() / 16 + pz).rotateZYX(b.getRotZ(), b.getRotY(), b.getRotX())
                .scale(b.getScaleX(), b.getScaleY(), b.getScaleZ()).translate(-px, -py, -pz);
    }
}
