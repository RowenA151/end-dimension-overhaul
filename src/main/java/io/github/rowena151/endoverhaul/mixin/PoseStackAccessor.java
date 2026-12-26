package io.github.rowena151.endoverhaul.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Deque;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** To put a pose kept from earlier back on top, with all it knows about its normals. Client only. */
@Mixin(PoseStack.class)
public interface PoseStackAccessor {
    @Accessor("poseStack")
    Deque<PoseStack.Pose> endoverhaul$poses();
}
