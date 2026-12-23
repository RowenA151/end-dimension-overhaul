package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.entity.PartBoxes;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The client's body parts are kept in {@link PartBoxes}. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelPartsMixin {
    @Shadow @Final @Mutable private Int2ObjectMap<PartEntity<?>> partEntities;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void endoverhaul$keepBoxes(CallbackInfo ci) {
        PartBoxes boxes = new PartBoxes();
        boxes.putAll(partEntities);
        partEntities = boxes;
    }
}
