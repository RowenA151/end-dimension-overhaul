package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.anim.grip.Grip;
import io.github.rowena151.endoverhaul.anim.grip.Stance;
import io.github.rowena151.endoverhaul.anim.grip.Surface;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;

/** Every kind that follows the ground has the bones its rig names, stands as its clips have it on a flat floor, and changes on a brink. */
class GroundRigTest {
    private static final Map<String, GroundRig> MODELS = new HashMap<>();

    static {
        for (String m : "seam_crawler chime_crawler chainbound_crawler".split(" ")) MODELS.put(m, GroundRig.HUNTER);
        for (String m : "scutter gale_scutter hushed_scutter".split(" ")) MODELS.put(m, GroundRig.SCUTTER);
        for (String m : "knucklebone eggshell_knucklebone".split(" ")) MODELS.put(m, GroundRig.KNUCKLEBONE);
        for (String m : "shardmole storm_shardmole".split(" ")) MODELS.put(m, GroundRig.SHARDMOLE);
        for (String m : "peeled hushed_peeled".split(" ")) MODELS.put(m, GroundRig.PEELED);
        for (String m : "the_first custodian".split(" ")) MODELS.put(m, GroundRig.TALL);
        for (String m : "cluster_dragon wild_dragon sky_dragon young_dragon".split(" ")) MODELS.put(m, GroundRig.DRAGON);
        MODELS.putAll(Map.of("chorus_crawler", GroundRig.TWINER, "vaulter", GroundRig.VAULTER, "rasp", GroundRig.RASP, "tear_frog", GroundRig.TEAR_FROG, "shellless_shulker", GroundRig.SHELLLESS,
                "shellward", GroundRig.SHELLWARD, "yoked", GroundRig.YOKED, "end_brewer", GroundRig.END_BREWER, "overfull", GroundRig.OVERFULL, "ingestor", GroundRig.INGESTOR));
        MODELS.putAll(Map.of("stilled", GroundRig.STILLED, "wick", GroundRig.WICK, "threshold_keeper", GroundRig.KEEPER, "tear_cube", GroundRig.TEAR_CUBE));
    }

    private final Map<String, GeoBone> bones = new HashMap<>();

    @Test
    void everyRigFitsItsModel() throws IOException {
        for (var e : MODELS.entrySet()) {
            bake(e.getKey());
            GroundPose pose = new GroundPose(e.getValue());
            assertTrue(pose.measure(bones.get("root"), bones::get), e.getKey() + " lacks a bone of its rig");
            Surface floor = new Surface();
            floor.add(-9, -1, -9, 9, 0, 9);
            assertEquals(0, moved(pose, e.getValue(), floor), 2.0E-3, e.getKey() + " moves on a flat floor");
            floor.clear();
            floor.add(-9, -3, 0, 9, 0, 9);
            assertTrue(moved(pose, e.getValue(), floor) > 0.03, e.getKey() + " doesn't mind a brink");
        }
    }

    /** How far (blocks) any bone's own place is from where the model has it, half over z 0 after two seconds. */
    private double moved(GroundPose pose, GroundRig rig, Surface ground) {
        Grip grip = rig.crawl() == null ? null : new Grip(rig.crawl(), rig.legs().length, rig.joints().length);
        Stance stance = rig.stand() == null ? null : new Stance(rig.stand(), rig.legs().length, rig.joints().length);
        for (int i = 0; i < 100; i++) {
            bones.values().forEach(GroundRigTest::reset);
            if (stance != null) {
                stance.body(ground, 0, 0, 0, 180, 1, true, 0.02);
                pose.stand(stance, ground, 1);
            } else {
                grip.body(ground, new Grip.Body(0, 0, 0, 180, 1, 0, 0, 0, true, false), 0.02);
                pose.crawl(grip, ground, 1, 0, 0);
                pose.lean(grip.tilt(), 0, new Vector3d(grip.origin()), 1);
            }
        }
        double most = 0;
        for (GeoBone b : bones.values()) {
            Vector3d at = new Vector3d(b.getPivotX() + 4, b.getPivotY() + 4, b.getPivotZ() + 4).div(16), was = new Vector3d(at);
            GroundPose.chain(b, new Matrix4d(), false).transformPosition(at);
            GroundPose.chain(b, new Matrix4d(), true).transformPosition(was);
            assertTrue(at.isFinite(), b.getName());
            most = Math.max(most, at.distance(was));
        }
        return most;
    }

    private static void reset(GeoBone b) {
        var s = b.getInitialSnapshot();
        b.updateRotation(s.getRotX(), s.getRotY(), s.getRotZ());
        b.updatePosition(0, 0, 0);
        b.updateScale(1, 1, 1);
    }

    private void bake(String model) throws IOException {
        bones.clear();
        Model raw = KeyFramesAdapter.GEO_GSON.fromJson(Files.readString(root().resolve("src/main/resources/assets/endoverhaul/geo/" + model + ".geo.json")), Model.class);
        BakedModelFactory.DEFAULT_FACTORY.constructGeoModel(GeometryTree.fromModel(raw)).topLevelBones().forEach(this::add);
    }

    private void add(GeoBone b) {
        b.saveInitialSnapshot();
        bones.put(b.getName(), b);
        b.getChildBones().forEach(this::add);
    }

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (!Files.exists(p.resolve("build.gradle"))) p = p.getParent();
        return p;
    }
}
