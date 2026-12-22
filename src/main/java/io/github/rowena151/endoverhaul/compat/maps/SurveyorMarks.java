package io.github.rowena151.endoverhaul.compat.maps;

import com.mojang.logging.LogUtils;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Antique Atlas 4 draws the landmarks of Surveyor, its map library, so portals become Surveyor landmarks named
 * {@code endoverhaul:portal/<kind>/<x>/<y>/<z>}; Antique Atlas finds the icon by dropping the coordinates. Surveyor shows
 * a landmark to players who have explored its chunk. Both are Fabric mods that NeoForge runs through Sinytra Connector,
 * and are published with Fabric's names, so there is nothing to compile against: this goes by reflection.
 */
final class SurveyorMarks implements PortalMarks.Target {
    private static final String PREFIX = "portal/";

    private final Method of, asMap, put, remove, global, add, get;
    private final UUID owner;
    private final Object pos, name, color;

    private SurveyorMarks() throws ReflectiveOperationException {
        String pkg = "folk.sisby.surveyor.landmark.";
        Class<?> landmarks = Class.forName(pkg + "WorldLandmarks"), landmark = Class.forName(pkg + "Landmark"),
                types = Class.forName(pkg + "component.LandmarkComponentTypes"), type = Class.forName(pkg + "component.LandmarkComponentType");
        of = landmarks.getMethod("of", Level.class);
        asMap = landmarks.getMethod("asMap", UUID.class, Class.forName("folk.sisby.surveyor.SurveyorExploration"));
        put = landmarks.getMethod("put", landmark);
        remove = landmarks.getMethod("remove", UUID.class, ResourceLocation.class);
        global = landmark.getMethod("global", ResourceLocation.class, UnaryOperator.class);
        get = landmark.getMethod("get", type);
        add = Class.forName(pkg + "component.LandmarkComponentMap$Builder").getMethod("add", type, Object.class);
        owner = (UUID) landmarks.getField("GLOBAL").get(null);
        pos = constant(types, "POS");
        name = constant(types, "NAME");
        color = constant(types, "COLOR");
    }

    private static Object constant(Class<?> in, String field) throws ReflectiveOperationException {
        Field f = in.getField(field);
        return f.get(null);
    }

    @Nullable
    static SurveyorMarks find() {
        try {
            return new SurveyorMarks();
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("Surveyor is not the version we know: no portal icons in Antique Atlas", e);
            return null;
        }
    }

    private static Object call(Method m, @Nullable Object on, Object... args) {
        try {
            return m.invoke(on, args);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static ResourceLocation id(PortalScan.Portal p) {
        BlockPos at = p.pos();
        return EndOverhaul.id(PREFIX + p.kind().id() + "/" + at.getX() + "/" + at.getY() + "/" + at.getZ());
    }

    /** The dimension's landmarks of ours, or null when Surveyor keeps none here (its landmarks are turned off). */
    @SuppressWarnings("unchecked")
    @Nullable
    Map<ResourceLocation, Object> marks(Level level) {
        Object landmarks = call(of, null, level);
        if (landmarks == null) return null;
        Map<ResourceLocation, Object> all = (Map<ResourceLocation, Object>) call(asMap, landmarks, owner, null);
        all.keySet().removeIf(id -> !id.getNamespace().equals(EndOverhaul.MODID) || !id.getPath().startsWith(PREFIX));
        return all;
    }

    @Override
    public void update(ServerPlayer player, PortalScan scan) {
        Map<ResourceLocation, Object> marks = marks(player.level());
        if (marks == null) return;
        Object landmarks = call(of, null, player.level());
        for (var e : Map.copyOf(marks).entrySet()) {
            BlockPos at = (BlockPos) call(get, e.getValue(), pos);
            PortalScan.Portal now = scan.portals().get(at);
            if (now == null ? scan.covers(at) : !e.getKey().equals(id(now)) || !now.name().equals(call(get, e.getValue(), name))) {
                call(remove, landmarks, owner, e.getKey());
                marks.remove(e.getKey());
                if (now != null) add(landmarks, marks, now);
            }
        }
        for (BlockPos p : scan.seen()) add(landmarks, marks, scan.portals().get(p));
    }

    private void add(Object landmarks, Map<ResourceLocation, Object> marks, PortalScan.Portal p) {
        ResourceLocation id = id(p);
        if (marks.containsKey(id)) return;
        UnaryOperator<Object> parts = b -> {
            call(add, b, pos, p.pos());
            call(add, b, name, p.name());
            call(add, b, color, 0xFF000000 | p.kind().color);
            return b;
        };
        Object mark = call(global, null, id, parts);
        call(put, landmarks, mark);
        marks.put(id, mark);
    }
}
