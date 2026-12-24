package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.client.ClipReader;
import java.io.IOException;
import java.io.Reader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.object.BakedAnimations;

/** Our own animation files are read by {@link ClipReader}; one it doesn't understand (a resource pack's, say) goes on to GeckoLib's reader. */
@Mixin(value = FileLoader.class, remap = false)
abstract class ClipReaderMixin {
    @Inject(method = "loadAnimationsFile", at = @At("HEAD"), cancellable = true, require = 0)
    private static void endoverhaul$read(ResourceLocation location, ResourceManager manager, CallbackInfoReturnable<BakedAnimations> cir) {
        if (!location.getNamespace().equals(EndOverhaul.MODID) || !location.getPath().endsWith(".animation.json")) return;
        Resource file = manager.getResource(location).orElse(null);
        if (file == null) return;
        try (Reader in = file.openAsReader()) {
            BakedAnimations read = ClipReader.read(in);
            if (read != null) cir.setReturnValue(read);
        } catch (IOException e) {
            // GeckoLib tries it again, and says what is wrong
        }
    }
}
