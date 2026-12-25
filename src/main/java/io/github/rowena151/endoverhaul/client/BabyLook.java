package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.config.FamilyConfig;
import io.github.rowena151.endoverhaul.family.Family;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

/**
 * How a young one of the {@link Family} creatures looks: its parents' body at half size, with a large head and eyes for it, and
 * what grows later (a Shardmole's crystals, a Knucklebone's claws, a Rasp's flag, a Skylance's sail) still small.
 */
final class BabyLook {
    private BabyLook() {}

    static final float SIZE = 0.5F;

    /** Per model: the bones drawn larger, and those drawn smaller. */
    private record Look(String[] big, String[] small) {}

    private static final Map<String, Look> LOOKS = Map.ofEntries(
            look("shardmole", "head", "crystals"),
            look("chorus_moth", "head", "wing_f_l wing_f_r wing_h_l wing_h_r"),
            look("knucklebone", "head", "arm_l arm_r"),
            look("rasp", "head", "flag"),
            look("skyray", "head", "wing_l wing_r"),
            look("moonfish", "eye_l eye_r", "crest keel tail"),
            look("skylance", "head", "sail"),
            look("gloamfish", "head", "veil_l veil_r stalk"),
            look("tideray", "head", "tail_1"),
            look("bellfish", "eye_l eye_r", "crest keel veil_u veil_d"),
            look("deepwisp", "heart", "arm_1_1 arm_2_1 arm_3_1 arm_4_1 thread_1_1 thread_2_1 thread_3_1 thread_4_1"),
            look("reedlance", "head", "leaf_1 leaf_2 leaf_3 leaf_4 leaf_5 leaf_6"));

    private static Map.Entry<String, Look> look(String model, String big, String small) {
        return Map.entry(model, new Look(big.split(" "), small.split(" ")));
    }

    /** The bones a model must have for its young ones, for {@code BabyLookTest}. */
    static Map<String, java.util.List<String>> bones() {
        Map<String, java.util.List<String>> all = new java.util.TreeMap<>();
        LOOKS.forEach((m, l) -> all.put(m, java.util.stream.Stream.concat(java.util.Arrays.stream(l.big), java.util.Arrays.stream(l.small)).toList()));
        return all;
    }

    /** How large {@code e} is drawn for its age. */
    static float size(LivingEntity e) {
        return e.isBaby() ? SIZE : 1;
    }

    static void scale(PoseStack pose, LivingEntity e) {
        float s = size(e);
        if (s != 1) pose.scale(s, s, s);
    }

    /** After the clips and the life layer: the bones of a young one. The model's bones are shared, and the next frame's clips put them back. */
    static void shape(GeoModel<?> model, String name, Object of) {
        if (!(of instanceof LivingEntity e) || !e.isBaby() || Family.of(e) == null) return;
        Look look = LOOKS.get(name);
        if (look == null) return;
        for (String b : look.big) model.getBone(b).ifPresent(bone -> times(bone, FamilyConfig.head()));
        for (String b : look.small) model.getBone(b).ifPresent(bone -> times(bone, 0.65F));
    }

    private static void times(GeoBone b, float s) {
        b.setScaleX(b.getScaleX() * s);
        b.setScaleY(b.getScaleY() * s);
        b.setScaleZ(b.getScaleZ() * s);
        b.resetStateChanges(); // as the life layer does, so the clip still resets it next frame
    }
}
