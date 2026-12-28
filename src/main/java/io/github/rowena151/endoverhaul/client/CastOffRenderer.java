package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.stilled.CastOff;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** What fell off one of the Stilled: one bone of {@code stilled_irons.geo.json} (scripts/models/stilled_irons.py). */
public class CastOffRenderer extends FallenPartRenderer<CastOff> {
    public CastOffRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, "stilled_irons", "stilled");
    }

    @Override
    public void preRender(PoseStack pose, CastOff c, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        for (CastOff.Part p : CastOff.Part.values()) show(p.bone(), p == c.part());
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    protected void settle(CastOff c, PoseStack pose, float down) {
        // the hod topples onto its back; the irons drop askew
        if (c.part() == CastOff.Part.HOD) pose.mulPose(Axis.XP.rotationDegrees(-90 * down * down));
        else if (c.part() != CastOff.Part.LOAD) pose.mulPose(Axis.ZP.rotationDegrees((c.getId() % 2 == 0 ? 14 : -14) * (1 - down)));
    }
}
