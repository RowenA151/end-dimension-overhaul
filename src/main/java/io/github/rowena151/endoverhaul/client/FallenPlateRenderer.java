package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.custodian.FallenPlate;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** A plate that came off a Custodian: one bone of {@code custodian_plates.geo.json} (scripts/models/custodian_plates.py). */
public class FallenPlateRenderer extends FallenPartRenderer<FallenPlate> {
    public FallenPlateRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, "custodian_plates", "custodian");
    }

    @Override
    public void preRender(PoseStack pose, FallenPlate c, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        String on = c.bone();
        for (String p : Custodian.PLATES) show(p, p.equals(on));
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    protected void settle(FallenPlate c, PoseStack pose, float down) {
        // it turns over as it falls, lands on an edge, rocks once and lies flat
        float side = c.getId() % 2 == 0 ? 1 : -1;
        float tip = down > 0 ? 34 * (1 - down) * Mth.cos(down * Mth.PI * 1.5F) : 34 + Math.min(c.tickCount, 12) * 4;
        pose.mulPose(Axis.XP.rotationDegrees(side * tip));
        pose.mulPose(Axis.ZP.rotationDegrees(0.4F * tip));
    }
}
