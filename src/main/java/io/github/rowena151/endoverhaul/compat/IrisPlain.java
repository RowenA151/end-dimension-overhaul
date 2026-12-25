package io.github.rowena151.endoverhaul.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Iris's own way of drawing with no shader pack, for one dimension while a pack draws the others ({@code IrisLatticeMixin}).
 * By reflection: Iris is not compiled against.
 */
public final class IrisPlain {
    private IrisPlain() {}

    /** One such pipeline, or null (and a line in the log) if this Iris makes them another way: the pack then draws there too. */
    @Nullable
    public static Object pipeline() {
        return OptionalMod.get("iris", "keeping shader packs out of the Lattice", IrisPlain::make, null);
    }

    /**
     * Making one sets how Iris builds land to the way it does without a pack, and going back to a dimension whose pipeline
     * is made already doesn't set it back: the End would come out wrong after a ride. So the settings are kept as they were;
     * the Lattice has no land for them to matter to.
     */
    private static Object make() {
        try {
            Class<?> settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
            Object kept = settings.getField("INSTANCE").get(null);
            Map<Field, Object> was = new LinkedHashMap<>();
            for (Field f : settings.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || Modifier.isFinal(f.getModifiers())) continue;
                f.setAccessible(true);
                was.put(f, f.get(kept));
            }
            Object made = Class.forName("net.irisshaders.iris.pipeline.VanillaRenderingPipeline").getConstructor().newInstance();
            for (var e : was.entrySet()) e.getKey().set(kept, e.getValue());
            return made;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
