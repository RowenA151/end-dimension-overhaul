package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.IdleCycle;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.EnderMan;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Aberrant Enderman's body language (T13a): an Enderman's model, but it is never quite still. Standing, it cycles
 * through idles on the shared idle timer (anim/IdleCycle): a slow wrong sway, its head jerking to one side and back,
 * its hands creeping up to its face, a hunch with its arms hanging forward. Walking it lurches; angry (creepy) it reaches
 * for you with both arms, its head shaking. Vanilla Endermen keep their own model.
 */
public class AberrantModel extends EndermanModel<EnderMan> {
    /** Idle picks: 0 sway, 1 head jerks, 2 hands to its face, 3 hunched. */
    static final int IDLES = 4;
    /** Where the legs hang from. */
    private static final float HIPS = -5.0F;

    public AberrantModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(EnderMan e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, age, netHeadYaw, headPitch);
        // The model is shared by every Aberrant and vanilla leaves these alone: start each frame from rest.
        head.x = 0.0F;
        body.x = 0.0F;
        head.zRot = 0.0F;
        body.zRot = 0.0F;
        rightArm.yRot = 0.0F;
        leftArm.yRot = 0.0F;
        body.yRot = 0.0F;
        pose(e, limbSwing, limbSwingAmount, age);
        leanFromHips();
        hat.copyFrom(head);
    }

    /**
     * Turns the body about its hips, with the head and shoulders carried along. A body part turns about its top, so a
     * lean alone swung the hips out from over the planted legs and left the torso torn off at the waist.
     */
    private void leanFromHips() {
        Quaternionf lean = new Quaternionf().rotationZYX(body.zRot, body.yRot, body.xRot);
        carry(body, 0.0F, body.y, lean);
        carry(head, 0.0F, head.y, lean);
        carry(rightArm, -5.0F, rightArm.y, lean);
        carry(leftArm, 5.0F, leftArm.y, lean);
    }

    private static void carry(ModelPart part, float x, float y, Quaternionf lean) {
        Vector3f at = lean.transform(new Vector3f(x, y - HIPS, 0.0F));
        part.setPos(at.x, at.y + HIPS, at.z);
    }

    private void pose(EnderMan e, float limbSwing, float limbSwingAmount, float age) {
        float still = 1.0F - Mth.clamp(limbSwingAmount * 2.5F, 0.0F, 1.0F);
        byte mood = e instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant a ? a.mood() : 0;
        if (mood != io.github.rowena151.endoverhaul.aberrant.Aberrant.NONE) {
            moodPose(mood, age);
            return;
        }
        if (e instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant a && a.claw() != io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_REST) {
            clawPose(a.claw(), a.clawAge(age), age);
            return;
        }
        if (creepy) {
            // Reaching: both arms out toward its target, clawing, the head shaking on its neck.
            float claw = Mth.sin(age * 0.9F) * 0.12F;
            rightArm.xRot = -1.35F + claw;
            leftArm.xRot = -1.35F - claw;
            rightArm.zRot = 0.18F;
            leftArm.zRot = -0.18F;
            head.zRot += Mth.sin(age * 2.3F) * 0.12F;
            head.xRot += Mth.sin(age * 1.7F) * 0.06F;
        } else if (!carrying) {
            // Walking: a lurch, the body rolling with each step.
            body.zRot = Mth.cos(limbSwing * 0.6662F) * 0.08F * limbSwingAmount;
            head.zRot += Mth.cos(limbSwing * 0.6662F + 0.6F) * 0.1F * limbSwingAmount;
            if (still > 0.0F) idle(e, age, still);
        }
    }

    /**
     * The hunt's tells (audit 2 ticket E). Marking a blink: crouched to spring, arms swept back, head shaking hard.
     * Dazed after a miss: head lolling, arms hanging slack, swaying. Wailing before a shriek: head thrown back, arms
     * spread wide and trembling, the tremble growing.
     */
    private void moodPose(byte mood, float age) {
        switch (mood) {
            case io.github.rowena151.endoverhaul.aberrant.Aberrant.MARKING -> {
                body.xRot = 0.45F;
                head.xRot = -0.2F;
                head.zRot = Mth.sin(age * 3.1F) * 0.25F;
                head.yRot += Mth.sin(age * 2.3F) * 0.2F;
                rightArm.xRot = 0.9F + Mth.sin(age * 2.7F) * 0.08F;
                leftArm.xRot = 0.9F - Mth.sin(age * 2.7F) * 0.08F;
                rightArm.zRot = 0.5F;
                leftArm.zRot = -0.5F;
                rightLeg.xRot = -0.25F;
                leftLeg.xRot = -0.25F;
            }
            case io.github.rowena151.endoverhaul.aberrant.Aberrant.DAZED -> {
                float sway = Mth.sin(age * 0.25F);
                body.zRot = sway * 0.1F;
                head.xRot = 0.7F;
                head.zRot = sway * 0.45F;
                rightArm.xRot = 0.15F;
                leftArm.xRot = 0.15F;
                rightArm.zRot = 0.05F + sway * 0.08F;
                leftArm.zRot = -0.05F + sway * 0.08F;
            }
            default -> { // wailing
                float tremble = Mth.sin(age * 4.0F) * 0.08F;
                head.xRot = -0.9F;
                head.y -= 3.0F; // the neck stretched, as a scream opens an Enderman's jaw
                head.zRot = tremble;
                body.xRot = -0.1F;
                rightArm.xRot = -0.3F;
                leftArm.xRot = -0.3F;
                rightArm.zRot = 1.25F + tremble;
                leftArm.zRot = -1.25F - tremble;
            }
        }
    }

    /** Eased 0 to 1 as {@code t} goes from {@code a} to {@code b}. */
    private static float ease(float a, float b, float t) {
        float u = Mth.clamp((t - a) / (b - a), 0.0F, 1.0F);
        return u * u * (3.0F - 2.0F * u);
    }

    /**
     * Its claws (Aberrant's ClawGoal), {@code t} ticks into each: one arm drawn high and back over a twisted body, the
     * other reaching for you, shaking; then raked down and across (the blow is 3 ticks in) and slowly lifted again. A miss
     * throws it half round and doubles it over.
     */
    private void clawPose(byte claw, float t, float age) {
        boolean left = claw == io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_LEFT_BACK || claw == io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_LEFT;
        float s = left ? -1.0F : 1.0F, back = 0.0F, rake = 0.0F, miss = 0.0F;
        switch (claw) {
            case io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_RIGHT_BACK, io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_LEFT_BACK ->
                    back = ease(0.0F, left ? 3.0F : 5.0F, t);
            case io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_RIGHT, io.github.rowena151.endoverhaul.aberrant.Aberrant.CLAW_LEFT -> {
                back = 1.0F - ease(0.4F, 2.6F, t);
                rake = ease(1.0F, 3.2F, t) * (1.0F - 0.5F * ease(5.0F, 10.0F, t));
            }
            default -> miss = ease(0.0F, 2.5F, t) * (1.0F - ease(12.0F, 20.0F, t));
        }
        float shake = back * Mth.sin(age * 2.6F) * 0.06F;
        ModelPart arm = left ? leftArm : rightArm, other = left ? rightArm : leftArm;
        body.yRot = s * (0.45F * back - 0.6F * rake) - 0.7F * miss;
        body.xRot = -0.12F * back + 0.4F * rake + 0.65F * miss;
        arm.xRot = -2.75F * back - 0.75F * rake + shake - 0.9F * miss;
        arm.yRot = s * (0.25F * back - 0.55F * rake);
        arm.zRot = s * (0.55F * back - 0.35F * rake) + 0.2F * miss * Mth.sin(age * 0.8F);
        other.xRot = -1.45F * back + 0.7F * rake + 0.5F * miss;
        other.yRot = 0.0F;
        other.zRot = -s * (0.05F * back + 0.5F * rake + 0.7F * miss);
        head.xRot += -0.15F * back + 0.1F * rake + 0.5F * miss;
        head.zRot = s * (-0.35F * back + 0.25F * rake) + 0.3F * miss * Mth.sin(age * 0.9F) + shake;
        rightLeg.xRot += left ? 0.0F : 0.35F * rake;
        leftLeg.xRot += left ? 0.35F * rake : 0.0F;
    }

    private void idle(EnderMan e, float age, float w) {
        long time = e.level().getGameTime();
        int seed = e.getUUID().hashCode(), slot = EndOverhaulConfig.animIdleSlotTicks();
        // No "main" idle: index 0 of the cycle is never drawn with a main share of 0, so shift past it.
        int pick = IdleCycle.pick(time, seed, IDLES + 1, slot, 0.0) - 1;
        // Ease in and out of each pick over its slot (the same slot edges the pick uses).
        w *= Mth.sin((float) IdleCycle.phase(time, seed, slot) * Mth.PI);
        switch (pick) {
            case 0 -> { // the sway, too slow and too far
                body.zRot += Mth.sin(age * 0.05F) * 0.08F * w;
                head.zRot += Mth.sin(age * 0.05F - 0.8F) * 0.22F * w;
                rightArm.zRot += Mth.sin(age * 0.05F - 0.4F) * 0.1F * w;
                leftArm.zRot += Mth.sin(age * 0.05F - 0.4F) * 0.1F * w;
            }
            case 1 -> { // head jerks: still, then a snap sideways and slowly back
                float t = (age % 50.0F) / 50.0F;
                float jerk = t < 0.08F ? t / 0.08F : Math.max(0.0F, 1.0F - (t - 0.08F) / 0.5F);
                head.zRot += 0.55F * jerk * w;
                head.yRot += 0.3F * jerk * w;
            }
            case 2 -> { // hands creeping up to its face
                rightArm.xRot += -2.3F * w;
                leftArm.xRot += -2.3F * w;
                rightArm.yRot += -0.45F * w;
                leftArm.yRot += 0.45F * w;
                rightArm.zRot += Mth.sin(age * 0.4F) * 0.05F * w;
                head.xRot += 0.35F * w;
            }
            default -> { // hunched, arms hanging forward, swinging
                body.xRot += 0.35F * w;
                rightArm.xRot += (-0.35F + Mth.sin(age * 0.08F) * 0.08F) * w;
                leftArm.xRot += (-0.35F - Mth.sin(age * 0.08F) * 0.08F) * w;
            }
        }
    }
}
