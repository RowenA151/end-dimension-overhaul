package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.SharedLamps;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has glowing blocks (or each face of one) name a neighbour's middle as their own, or go by a number that is no lamp ({@link SharedLamps}). Iris adds {@code beginBlock} to Sodium's
 * block renderer and calls it before each block; this keeps what it was told and tells it again, changed. Neither
 * is compiled against: without them, or if they work some other way, this does nothing. Applied after Iris's own mixin.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false, priority = 2000)
public abstract class SodiumSharedLampsMixin {
    /** The renderer's {@code level} and Iris's {@code beginBlock}, both taking the renderer as a plain Object; null if they are not as we know them. */
    @Unique private static MethodHandle endoverhaul$level, endoverhaul$begin, endoverhaul$face;
    @Unique private static volatile boolean endoverhaul$sought;

    @Unique private int endoverhaul$id, endoverhaul$x, endoverhaul$y, endoverhaul$z;
    @Unique private byte endoverhaul$type, endoverhaul$light;
    /** The number the block being built goes by instead of its own, or -1. */
    @Unique private int endoverhaul$unlit = -1;
    /** The light the faces of the block being built are told, each naming the place before it ({@link SharedLamps.Told#clear}), or -1. */
    @Unique private int endoverhaul$clear = -1;
    /** One builder makes one section at a time. */
    @Unique private SharedLamps.Section endoverhaul$section;

    @Unique
    private static synchronized void endoverhaul$find(Class<?> renderer) {
        if (endoverhaul$sought) return;
        MethodHandles.Lookup in = MethodHandles.lookup(); // the renderer's own, as this is merged into it
        try {
            MethodHandle begin = in.findVirtual(renderer, "beginBlock", MethodType.methodType(void.class, int.class, byte.class, byte.class, int.class, int.class, int.class));
            endoverhaul$level = in.findGetter(renderer, "level", BlockAndTintGetter.class).asType(MethodType.methodType(BlockAndTintGetter.class, Object.class));
            endoverhaul$begin = begin.asType(begin.type().changeParameterType(0, Object.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            endoverhaul$begin = null;
        }
        try {
            Class<?> quad = Class.forName("net.caffeinemc.mods.sodium.client.render.frapi.mesh.QuadViewImpl", false, renderer.getClassLoader());
            endoverhaul$face = in.findVirtual(quad, "lightFace", MethodType.methodType(Direction.class)).asType(MethodType.methodType(Direction.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            endoverhaul$face = null; // caps that are no lamps stop light then
        }
        endoverhaul$sought = true;
    }

    @Inject(method = "beginBlock(IBBIII)V", at = @At("HEAD"), require = 0, remap = false)
    private void endoverhaul$told(int id, byte type, byte light, int x, int y, int z, CallbackInfo ci) {
        endoverhaul$id = id;
        endoverhaul$type = type;
        endoverhaul$light = light;
        endoverhaul$x = x;
        endoverhaul$y = y;
        endoverhaul$z = z;
    }

    /** Iris looks a block's number up anew before each side of it and hands it in here, over the one from {@code beginBlock}. */
    @ModifyVariable(method = "overrideBlock(I)V", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private int endoverhaul$staysUnlit(int id) {
        return endoverhaul$unlit >= 0 && SharedLamps.unlit(id) >= 0 ? endoverhaul$unlit : id;
    }

    @Inject(method = "prepare", at = @At("HEAD"), require = 0, remap = false)
    private void endoverhaul$begun(CallbackInfo ci) {
        endoverhaul$section = null;
    }

    @Inject(method = "bufferQuad", at = @At("HEAD"), require = 0, remap = false)
    private void endoverhaul$letThrough(@Coerce Object quad, float[] shades, @Coerce Object material, CallbackInfo ci) {
        if (endoverhaul$clear < 0) return;
        int x = endoverhaul$x, y = endoverhaul$y, z = endoverhaul$z; // beginBlock comes back to endoverhaul$told
        try {
            Direction to = (Direction) endoverhaul$face.invokeExact(quad);
            endoverhaul$begin.invokeExact((Object) this, endoverhaul$id, endoverhaul$type, (byte) endoverhaul$clear, x + to.getStepX(), y + to.getStepY(), z + to.getStepZ());
        } catch (Throwable e) {
            endoverhaul$clear = -1;
            endoverhaul$begin = null;
        }
        endoverhaul$x = x;
        endoverhaul$y = y;
        endoverhaul$z = z;
    }

    @Inject(method = "renderModel(Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), require = 0, remap = false)
    private void endoverhaul$share(BakedModel model, BlockState state, BlockPos pos, BlockPos origin, CallbackInfo ci) {
        endoverhaul$unlit = -1;
        endoverhaul$clear = -1;
        if (!SharedLamps.on()) return;
        if (!endoverhaul$sought) endoverhaul$find(getClass());
        if (endoverhaul$begin == null) return;
        try {
            int unlit = SharedLamps.unlit(endoverhaul$id);
            if (endoverhaul$section == null) endoverhaul$section = new SharedLamps.Section();
            SharedLamps.Told told = endoverhaul$section.lamp((BlockAndTintGetter) endoverhaul$level.invokeExact((Object) this), state, pos, unlit >= 0);
            if (told == null) {
                endoverhaul$unlit = unlit;
                endoverhaul$begin.invokeExact((Object) this, unlit, endoverhaul$type, (byte) 0, endoverhaul$x, endoverhaul$y, endoverhaul$z);
                SharedLamps.shared();
                return;
            }
            if (told.clear() && endoverhaul$face != null) endoverhaul$clear = told.light(); // told below, then again for each face
            BlockPos lamp = told.lamp();
            if (lamp.equals(pos) && told.light() == state.getLightEmission()) return;
            endoverhaul$begin.invokeExact((Object) this, endoverhaul$id, endoverhaul$type, (byte) told.light(), endoverhaul$x + lamp.getX() - pos.getX(),
                    endoverhaul$y + lamp.getY() - pos.getY(), endoverhaul$z + lamp.getZ() - pos.getZ());
            SharedLamps.shared();
        } catch (Throwable e) {
            endoverhaul$begin = null; // blocks keep their own lamps
        }
    }
}
