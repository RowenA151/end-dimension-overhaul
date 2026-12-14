package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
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
 * Stand-in End Brewer until the model pass: a glass bulb on three thin purpur legs with a neck and stopper, and a
 * liquid core that {@link EndBrewerRenderer} draws in the potion's colour. The legs step when it walks; the liquid
 * churns while it brews.
 */
public class EndBrewerModel extends HierarchicalModel<EndBrewer> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EndOverhaul.id("end_brewer"), "main");
    private final ModelPart root, bulb, liquid;
    private final ModelPart[] legs = new ModelPart[3];

    public EndBrewerModel(ModelPart root) {
        this.root = root;
        bulb = root.getChild("bulb");
        liquid = bulb.getChild("liquid");
        for (int i = 0; i < 3; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition bulb = r.addOrReplaceChild("bulb", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -10.0F, -5.0F, 10, 10, 10)
                .texOffs(40, 0).addBox(-2.0F, -14.0F, -2.0F, 4, 4, 4).texOffs(40, 8).addBox(-2.5F, -15.5F, -2.5F, 5, 2, 5), PartPose.offset(0.0F, 18.0F, 0.0F));
        bulb.addOrReplaceChild("liquid", CubeListBuilder.create().texOffs(0, 20).addBox(-4.0F, -6.0F, -4.0F, 8, 6, 8), PartPose.offset(0.0F, -0.5F, 0.0F));
        for (int i = 0; i < 3; i++) {
            float a = i * Mth.TWO_PI / 3;
            r.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(32, 20).addBox(-0.5F, 0.0F, -0.5F, 1, 7, 1),
                    PartPose.offsetAndRotation(Mth.sin(a) * 3.5F, 17.0F, Mth.cos(a) * 3.5F, Mth.cos(a) * 0.25F, 0.0F, -Mth.sin(a) * 0.25F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    public ModelPart liquid() {
        return liquid;
    }

    public ModelPart bulb() {
        return bulb;
    }

    @Override
    public void setupAnim(EndBrewer brewer, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        for (int i = 0; i < 3; i++) legs[i].xRot = Mth.cos(limbSwing * 1.2F + i * 2.1F) * 0.6F * limbSwingAmount;
        boolean brewing = brewer.state() == EndBrewer.BREWING;
        bulb.y = 18.0F + (brewing ? Mth.sin(age * 0.6F) * 0.3F : 0.0F);
        liquid.yRot = brewing ? age * 0.15F : 0.0F;
        liquid.y = -0.5F + (brewing ? Mth.sin(age * 0.9F) * 0.4F : 0.0F);
    }
}
