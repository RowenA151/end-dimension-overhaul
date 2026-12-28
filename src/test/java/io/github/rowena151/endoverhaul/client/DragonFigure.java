package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import io.github.rowena151.endoverhaul.anim.life.creatures.ClusterDragonLife;
import io.github.rowena151.endoverhaul.anim.motion.ClipFile;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import io.github.rowena151.endoverhaul.anim.motion.MotionClip;
import io.github.rowena151.endoverhaul.anim.motion.MotionRig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;

/** A dragon as the game draws it, without the game: its model posed by its own motion, and where the corners of each part of it come. */
final class DragonFigure {
    /** The bones each part begins at; what hangs from them is that part's, unless it begins another. */
    static final Map<String, String> BEGINS = new LinkedHashMap<>();

    static {
        BEGINS.put("body", "body");
        BEGINS.put("neck_1", "neck");
        BEGINS.put("head", "head");
        BEGINS.put("foreleg_upper_left", "fore_left");
        BEGINS.put("foreleg_upper_right", "fore_right");
        BEGINS.put("hindleg_upper_left", "hind_left");
        BEGINS.put("hindleg_upper_right", "hind_right");
        BEGINS.put("tail_1", "tail_1");
        BEGINS.put("tail_4", "tail_2");
        BEGINS.put("tail_7", "tail_3");
        BEGINS.put("wing_arm_left", "wing_left");
        BEGINS.put("wing_arm_right", "wing_right");
    }

    final Map<String, MotionClip> clips = new HashMap<>();
    final MotionRig rig;
    private final List<String> names = new ArrayList<>();
    private final Map<String, GeoBone> bones = new HashMap<>();
    private final GeoBone root;

    DragonFigure(String model, float trunk) throws Exception {
        ClipFile.read(model, names, clips);
        rig = new MotionRig(names, trunk, DragonMotion.FEEL);
        Model raw = KeyFramesAdapter.GEO_GSON.fromJson(Files.readString(root().resolve("src/main/resources/assets/endoverhaul/geo/" + model + ".geo.json")), Model.class);
        BakedModelFactory.DEFAULT_FACTORY.constructGeoModel(GeometryTree.fromModel(raw)).topLevelBones().forEach(this::add);
        root = bones.get("root");
    }

    private void add(GeoBone b) {
        b.saveInitialSnapshot();
        bones.put(b.getName(), b);
        b.getChildBones().forEach(this::add);
    }

    /** Puts its bones as {@code pose} has them ({@link DragonMotion#pose}), as DragonPoser does. */
    void pose(float[] pose) {
        for (int n = 0; n < names.size(); n++) {
            GeoBone b = bones.get(names.get(n));
            if (b == null) continue;
            var s = b.getInitialSnapshot();
            int i = n * 9;
            b.updateRotation(s.getRotX() - pose[i], s.getRotY() - pose[i + 1], s.getRotZ() + pose[i + 2]); // ClipFile leaves x and y as they are written
            b.updatePosition(pose[i + 3], pose[i + 4], pose[i + 5]);
            b.updateScale(1 + pose[i + 6], 1 + pose[i + 7], 1 + pose[i + 8]);
        }
    }

    /** Turns its head as the life layer does: {@code yaw} degrees to its right, {@code pitch} down, shared out along its neck. */
    void look(float yaw, float pitch) {
        for (LifeProfile.Look l : ClusterDragonLife.profile().looks) {
            GeoBone b = bones.get(l.bone());
            b.updateRotation(b.getRotX() - (float) Math.toRadians(pitch * l.pitchShare()), b.getRotY() - (float) Math.toRadians(yaw * l.yawShare()), b.getRotZ());
        }
    }

    /** The corners of every cube by part, in blocks: x to its right, y up from its feet, z ahead. Spines, horns, whiskers and the like are left out. */
    Map<String, List<Vector3d>> corners() {
        Map<String, List<Vector3d>> out = new LinkedHashMap<>();
        corners(root, new Matrix4d(), "", out);
        return out;
    }

    private void corners(GeoBone b, Matrix4d to, String part, Map<String, List<Vector3d>> out) {
        String n = b.getName();
        if (n.startsWith("spine") || n.startsWith("crown") || n.startsWith("tongue") || n.startsWith("chin") || n.startsWith("frill") || n.startsWith("mane") || n.startsWith("quill")
                || n.startsWith("barbel") || n.startsWith("web") || n.endsWith("claw")) return;
        part = BEGINS.getOrDefault(n, part);
        GroundPose.chain(b, to, false);
        for (GeoCube c : b.getCubes()) {
            Matrix4d m = new Matrix4d(to);
            var p = c.pivot();
            var r = c.rotation();
            m.translate(p.x / 16, p.y / 16, p.z / 16).rotateZYX(r.z, r.y, r.x).translate(-p.x / 16, -p.y / 16, -p.z / 16);
            for (GeoQuad q : c.quads()) if (q != null) for (GeoVertex v : q.vertices()) {
                Vector3d at = m.transformPosition(new Vector3d(v.position()));
                out.computeIfAbsent(part, k -> new ArrayList<>()).add(new Vector3d(at.x, at.y, -at.z));
            }
        }
        for (GeoBone c : b.getChildBones()) corners(c, new Matrix4d(), part, out); // chain() starts from the root again
    }

    static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (!Files.exists(p.resolve("build.gradle"))) p = p.getParent();
        return p;
    }
}
