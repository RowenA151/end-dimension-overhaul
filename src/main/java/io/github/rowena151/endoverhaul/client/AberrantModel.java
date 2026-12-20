package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.IdleCycle;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.EnderMan;

/**
 * The Aberrant Enderman's body language (T13a): an Enderman's model, but it is never quite still. Standing, it cycles
 * through idles on the shared idle timer (anim/IdleCycle): a slow wrong sway, its head jerking to one side and back,
 * its hands creeping up to its face, a hunch with its arms hanging forward. Walking it lurches; angry (creepy) it reaches
 * for you with both arms, its head shaking. Vanilla Endermen keep their own model.
 */
public class AberrantModel extends EndermanModel<EnderMan> {
    /** Idle picks: 0 sway, 1 head jerks, 2 hands to its face, 3 hunched. */
    static final int IDLES = 4;

    public AberrantModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(EnderMan e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, age, netHeadYaw, headPitch);
        // The model is shared by every Aberrant and vanilla leaves these alone: start each frame from rest.
        head.zRot = 0.0F;
        body.zRot = 0.0F;
        rightArm.yRot = 0.0F;
        leftArm.yRot = 0.0F;
        float still = 1.0F - Mth.clamp(limbSwingAmount * 2.5F, 0.0F, 1.0F);
        byte mood = e instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant a ? a.mood() : 0;
        if (mood != io.github.rowena151.endoverhaul.aberrant.Aberrant.NONE) {
            moodPose(mood, age);
            hat.copyFrom(head);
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
        hat.copyFrom(head);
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
                head.z = -3.5F;
                head.y += 2.0F;
                head.xRot = -0.2F;
                head.zRot = Mth.sin(age * 3.1F) * 0.25F;
                head.yRot += Mth.sin(age * 2.3F) * 0.2F;
                rightArm.z = 2.0F;
                leftArm.z = 2.0F;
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
                head.z -= 3.0F * w;
                head.y += 1.5F * w;
                rightArm.z -= 2.5F * w;
                leftArm.z -= 2.5F * w;
                rightArm.xRot += (-0.35F + Mth.sin(age * 0.08F) * 0.08F) * w;
                leftArm.xRot += (-0.35F - Mth.sin(age * 0.08F) * 0.08F) * w;
            }
        }
    }
}
