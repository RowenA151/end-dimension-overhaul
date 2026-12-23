package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.fml.ModList;

/** How much every list, set and map the mod keeps holds: all its static fields and saved data, and what those lead to within the mod. For {@link LongSession} on a server and the tour stop {@code perf-long} on a client. */
public final class Piles {
    private static final int DEEP = 6;
    private static List<Field> roots;

    private Piles() {}

    /** What each holds now, by its name. */
    public static Map<String, Long> count(MinecraftServer server) {
        Map<String, Long> out = new TreeMap<>();
        for (Field f : roots()) {
            try {
                long n = size(f.get(null), 0, new IdentityHashMap<>());
                if (n > 0) out.put(f.getDeclaringClass().getSimpleName() + "." + f.getName(), n);
            } catch (Throwable t) {
                // a class that doesn't load on a server
            }
        }
        for (ServerLevel l : server.getAllLevels()) for (Field f : l.getDataStorage().getClass().getDeclaredFields()) {
            if (!Map.class.isAssignableFrom(f.getType())) continue;
            try {
                f.setAccessible(true);
                for (var e : ((Map<?, ?>) f.get(l.getDataStorage())).entrySet()) {
                    Object data = e.getValue() instanceof java.util.Optional<?> o ? o.orElse(null) : e.getValue();
                    if (data instanceof SavedData && ours(data.getClass())) out.put("saved " + l.dimension().location().getPath() + " " + e.getKey(), size(data, 0, new IdentityHashMap<>()));
                }
            } catch (ReflectiveOperationException x) {
                EndOverhaul.LOGGER.warn("LONGRUN can't look into {}", f);
            }
        }
        return out;
    }

    /** Kilobytes each class takes in memory, after a full collection. */
    public static Map<String, Long> classes() {
        System.gc();
        Map<String, Long> out = new TreeMap<>();
        for (String row : SmokeTest.histogramRows()) {
            String[] f = row.trim().split("\\s+"); // "12:   3456   78901  a.b.C (module)"
            if (f.length >= 4 && f[0].endsWith(":")) out.merge(f[3], Long.parseLong(f[2]) >> 10, Long::sum);
        }
        return out;
    }

    /** Logs what rose from round to round most of the time and stands well over where it was, the most grown first. */
    public static void logGrown(String tag, String what, List<Map<String, Long>> rounds) {
        record Row(String name, long[] n) {}
        List<Row> rows = new ArrayList<>();
        for (String k : rounds.getLast().keySet()) {
            long[] n = new long[rounds.size()];
            int down = 0;
            for (int i = 0; i < n.length; i++) {
                n[i] = rounds.get(i).getOrDefault(k, 0L);
                if (i > 0 && n[i] < n[i - 1]) down++;
            }
            if (n[n.length - 1] > n[0] * 1.15 + 3 && down <= n.length / 3) rows.add(new Row(k, n));
        }
        rows.sort(java.util.Comparator.comparingLong(r -> r.n[0] - r.n[r.n.length - 1]));
        for (Row r : rows.subList(0, Math.min(45, rows.size()))) EndOverhaul.LOGGER.info("{} {} that grew: {} {}", tag, what, r.name, java.util.Arrays.toString(r.n));
    }

    private static boolean ours(Class<?> c) {
        return c.getName().startsWith("io.github.rowena151.endoverhaul.");
    }

    private static List<Field> roots() {
        if (roots != null) return roots;
        roots = new ArrayList<>();
        for (var c : ModList.get().getModFileById(EndOverhaul.MODID).getFile().getScanResult().getClasses()) {
            String name = c.clazz().getClassName();
            if (name.contains(".mixin.") ||  name.contains(".gametest.") || name.contains(".config.") || name.contains(".compat.")) continue;
            try {
                for (Field f : Class.forName(name, false, EndOverhaul.class.getClassLoader()).getDeclaredFields()) {
                    if (!Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive() || f.getType() == String.class) continue;
                    f.setAccessible(true);
                    roots.add(f);
                }
            } catch (Throwable t) {
                // for the client only
            }
        }
        return roots;
    }

    private static long size(Object o, int depth, IdentityHashMap<Object, Object> seen) throws IllegalAccessException {
        if (o == null || depth > DEEP || seen.put(o, o) != null) return 0;
        long n = 0;
        if (o instanceof Map<?, ?> m) {
            n = m.size();
            for (Object v : new ArrayList<>(m.values())) n += size(v, depth + 1, seen);
        } else if (o instanceof Collection<?> c) {
            n = c.size();
            if (n < 200_000) for (Object v : c.toArray()) n += size(v, depth + 1, seen);
        } else if (o instanceof ThreadLocal<?> || o instanceof Enum<?> || !ours(o.getClass()) || o instanceof net.minecraft.world.entity.Entity) {
            return 0;
        } else {
            for (Class<?> c = o.getClass(); c != null && ours(c); c = c.getSuperclass()) for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                f.setAccessible(true);
                n += size(f.get(o), depth + 1, seen);
            }
        }
        return n;
    }
}
