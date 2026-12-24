package io.github.rowena151.endspeed;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.neoforged.bus.ConsumerEventHandler;
import net.neoforged.bus.ListenerList;
import net.neoforged.bus.SubscribeEventListener;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventListener;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL33C;
import sun.misc.Unsafe;

/**
 * Where a frame's time goes, for the processor and the graphics card, with {@code -Dendspeed.stages=true}: the clock is read at every stage of drawing the
 * world, before the mods that draw there and after each of them, so "at sky, X" is what X adds there and "to sky" what the game did up to it.
 */
final class StageClock {
    /** Frames a question to the graphics card waits for its answer, so that asking never holds a frame up. */
    private static final int BEHIND = 8;
    /** Times a listener was busy at a stage before it is asked about there. */
    private static final int OFTEN = 20;

    /** One frame's marks: {@code asked[i]} is the question to the card behind the mark {@code names.get(i)}. */
    private static final class Frame {
        final List<String> names = new ArrayList<>();
        final List<Integer> asked = new ArrayList<>();
        final List<Long> at = new ArrayList<>();
        boolean counts;
        /** Nanoseconds between the frame before and this one: ticks, tasks and the swap of the picture. */
        long before;
    }

    private final Frame[] frames = new Frame[BEHIND];
    private final Map<String, double[]> sums = new LinkedHashMap<>();
    private int turn, counted;
    private long ended;
    private double between;
    private Frame now;
    private boolean open;
    /** The listeners of a stage as they were last seen: each is watched through a {@link Watched} put in its place. */
    private EventListener[] watched;

    /** A listener of the stages. The card is only asked about it where it is often busy: most have nothing to do at most stages. */
    private final class Watched implements Consumer<Event> {
        private final EventListener is;
        private final String name;
        private final Map<Object, Integer> busy = new HashMap<>();

        Watched(EventListener is, String called) {
            this.is = is;
            name = called.replaceAll("(\\$\\$Lambda|\\().*", "").replaceAll(".*[. ](?=[A-Z])", "");
        }

        @Override
        public void accept(Event e) {
            Object stage = ((RenderLevelStageEvent) e).getStage();
            boolean asks = busy.getOrDefault(stage, 0) >= OFTEN;
            if (asks) mark("at " + name(stage) + ", small things");
            long t0 = System.nanoTime();
            is.invoke(e);
            if (asks) mark("at " + name(stage) + ", " + name);
            else if (System.nanoTime() - t0 > 5000) busy.merge(stage, 1, Integer::sum);
        }

        @Override
        public String toString() {
            return "Watched " + name;
        }
    }

    StageClock() {
        for (int i = 0; i < BEHIND; i++) frames[i] = new Frame();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderFrameEvent.Pre e) -> begin());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderLevelStageEvent e) -> mark("to " + name(e.getStage())));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, RenderLevelStageEvent.class, e -> mark("at " + name(e.getStage())));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderFrameEvent.Post e) -> {
            mark("the rest: hand, screen");
            now = null;
            ended = System.nanoTime();
        });
    }

    private static String name(Object stage) {
        return stage.toString().replaceFirst("^minecraft:after_", "");
    }

    private void begin() {
        watch();
        Frame f = frames[turn = (turn + 1) % BEHIND];
        read(f);
        f.names.clear();
        f.at.clear();
        synchronized (this) {
            f.counts = open;
        }
        f.before = ended == 0 ? 0 : System.nanoTime() - ended;
        now = f;
        mark("");
    }

    /** Puts a watch on every listener. The bus hides its list, and this is a tool for measuring: it takes it by force. */
    @SuppressWarnings({"deprecation", "unchecked"})
    private void watch() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            Unsafe u = (Unsafe) field.get(null);
            Object lists = u.getObject(NeoForge.EVENT_BUS, u.objectFieldOffset(NeoForge.EVENT_BUS.getClass().getDeclaredField("listenerLists")));
            var map = (Map<Class<?>, ListenerList>) u.getObject(lists, u.objectFieldOffset(lists.getClass().getDeclaredField("backingMap")));
            ListenerList list = map.get(RenderLevelStageEvent.class);
            EventListener[] all = list.getListeners();
            if (all == watched) return;
            // The bus calls what a @SubscribeEvent method was made into, whose name says nothing: its wrapper knows the class.
            Map<EventListener, String> called = new IdentityHashMap<>();
            for (var some : (List<List<EventListener>>) u.getObject(list, u.objectFieldOffset(ListenerList.class.getDeclaredField("priorities"))))
                for (EventListener l : some) if (l instanceof SubscribeEventListener w) called.put(w.getWithoutCheck(), w.toString());
            for (int i = 0; i < all.length; i++) if (!all[i].toString().matches("Watched .*|.*StageClock.*")) all[i] = new ConsumerEventHandler(new Watched(all[i], called.getOrDefault(all[i], all[i].toString())));
            watched = all;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void mark(String name) {
        Frame f = now;
        if (f == null) return;
        int i = f.names.size();
        if (i == f.asked.size()) f.asked.add(GL15C.glGenQueries());
        GL33C.glQueryCounter(f.asked.get(i), GL33C.GL_TIMESTAMP);
        f.names.add(name);
        f.at.add(System.nanoTime());
    }

    private void read(Frame f) {
        if (f.names.isEmpty()) return;
        long card = GL33C.glGetQueryObjecti64(f.asked.get(0), GL15C.GL_QUERY_RESULT);
        synchronized (this) {
            if (f.counts && open) {
                counted++;
                between += f.before / 1e6;
            }
            for (int i = 1; i < f.names.size(); i++) {
                long next = GL33C.glGetQueryObjecti64(f.asked.get(i), GL15C.GL_QUERY_RESULT);
                if (f.counts && open) {
                    double[] sum = sums.computeIfAbsent(f.names.get(i), k -> new double[2]);
                    sum[0] += (f.at.get(i) - f.at.get(i - 1)) / 1e6;
                    sum[1] += (next - card) / 1e6;
                }
                card = next;
            }
        }
    }

    synchronized void open() {
        sums.clear();
        counted = 0;
        between = 0;
        open = true;
    }

    synchronized void close(SpeedRun run, String where) {
        open = false;
        if (counted == 0) return;
        double[] all = new double[2];
        sums.forEach((name, sum) -> {
            if (Math.max(sum[0], sum[1]) / counted >= 0.005) {
                run.note(where, "frame ms, processor, " + name, sum[0] / counted);
                run.note(where, "frame ms, graphics card, " + name, sum[1] / counted);
            }
            all[0] += sum[0] / counted;
            all[1] += sum[1] / counted;
        });
        run.note(where, "frame ms, processor, between frames: ticks, swap", between / counted);
        run.note(where, "frame ms, processor, drawing", all[0]);
        run.note(where, "frame ms, graphics card, drawing", all[1]);
    }
}
