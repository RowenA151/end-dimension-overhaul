package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/**
 * Stand-in Shellless Shulker until the model pass: the soft head a shulker keeps inside its shell, with no shell around
 * it, squashing and stretching as it hops.
 */
public class ShelllessModel extends HierarchicalModel<ShelllessShulker> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EndOverhaul.id("shellless_shulker"), "main");
    private final ModelPart root, body;

    public ShelllessModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -6.0F, -3.0F, 6, 6, 6),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ShelllessShulker e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        // A hop: squash on landing, stretch at the top, in step with its walk.
        float hop = Mth.sin(limbSwing * 0.9F) * Math.min(1.0F, limbSwingAmount * 1.5F);
        float breathe = Mth.sin(age * 0.1F) * 0.03F;
        body.yScale = 1.0F + hop * 0.25F + breathe;
        body.xScale = body.zScale = 1.0F - hop * 0.12F - breathe * 0.5F;
        body.y = 24.0F - Math.max(0.0F, hop) * 2.0F;
        body.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        body.xRot = headPitch * Mth.DEG_TO_RAD * 0.3F;
    }
}
