package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.entity.PartBoxes;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server's body parts are kept in {@link PartBoxes}. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelPartsMixin {
    @Shadow @Final @Mutable Int2ObjectMap<PartEntity<?>> dragonParts;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void endoverhaul$keepBoxes(CallbackInfo ci) {
        PartBoxes boxes = new PartBoxes();
        boxes.putAll(dragonParts);
        dragonParts = boxes;
    }
}
