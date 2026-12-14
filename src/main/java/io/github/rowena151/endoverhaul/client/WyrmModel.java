package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Stand-in Wyrm until the model pass: a horned head and a chain of tapering segments that swims through the air in a
 * slow serpentine wave. Long and wingless so it reads as a lesser draconic, not a fish.
 */
public class WyrmModel extends HierarchicalModel<Wyrm> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EndOverhaul.id("wyrm"), "main");
    private static final int SEGMENTS = 6;
    private final ModelPart root, head, jaw;
    private final ModelPart[] segments = new ModelPart[SEGMENTS];

    public WyrmModel(ModelPart root) {
        this.root = root;
        ModelPart p = root.getChild("s0");
        segments[0] = p;
        for (int i = 1; i < SEGMENTS; i++) segments[i] = p = p.getChild("s" + i);
        head = segments[0].getChild("head");
        jaw = head.getChild("jaw");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot().addOrReplaceChild("s0", CubeListBuilder.create().texOffs(0, 14).addBox(-2.5F, -2.0F, 0.0F, 5, 4, 6)
                .texOffs(44, 0).addBox(-0.5F, -3.5F, 1.0F, 1, 2, 4), PartPose.offset(0.0F, 19.0F, -14.5F));
        PartDefinition head = p.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.5F, -7.0F, 6, 4, 7)
                .texOffs(26, 0).addBox(-2.0F, -1.5F, -10.0F, 4, 2, 3)
                .texOffs(0, 26).addBox(-3.0F, -3.5F, -2.0F, 1, 1, 5).texOffs(0, 26).mirror().addBox(2.0F, -3.5F, -2.0F, 1, 1, 5),
                PartPose.ZERO);
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(26, 6).addBox(-2.5F, 0.0F, -9.0F, 5, 1, 8), PartPose.offset(0.0F, 1.5F, 0.0F));
        int[][] box = {{}, {5, 4, 6}, {5, 4, 6}, {4, 3, 6}, {3, 3, 6}, {2, 2, 6}};
        for (int i = 1; i < SEGMENTS; i++) {
            int w = box[i][0], h = box[i][1], d = box[i][2];
            CubeListBuilder c = CubeListBuilder.create().texOffs(i < 3 ? 0 : 22, 14).addBox(-w / 2.0F, -h / 2.0F, 0.0F, w, h, d);
            if (i < 4) c.texOffs(44, 0).addBox(-0.5F, -h / 2.0F - 1.5F, 1.0F, 1, 2, 4); // dorsal ridge
            if (i == SEGMENTS - 1) c.texOffs(44, 8).addBox(-0.5F, -3.0F, 4.0F, 1, 6, 5); // tail fin
            p = p.addOrReplaceChild("s" + i, c, PartPose.offset(0.0F, 0.0F, 6.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Wyrm wyrm, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean falling = wyrm.isFalling();
        float speed = falling ? 0.6F : 0.12F, amp = falling ? 0.45F : 0.22F;
        for (int i = 0; i < SEGMENTS; i++) {
            float phase = age * speed - i * 0.9F;
            segments[i].yRot = amp * Mth.sin(phase) * (i == 0 ? 0.5F : 1.0F);
            segments[i].xRot = 0.06F * Mth.sin(phase * 0.5F + 1.0F);
        }
        // The head steadies against the wave and turns toward what it looks at.
        head.yRot = -segments[0].yRot + netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        jaw.xRot = 0.1F + 0.1F * Mth.sin(age * 0.07F);
    }
}
