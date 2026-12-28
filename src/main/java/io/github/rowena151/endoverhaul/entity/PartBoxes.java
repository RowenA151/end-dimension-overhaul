package io.github.rowena151.endoverhaul.entity;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.AbstractObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A level's body parts (a Lith is 21 of them, a dragon 12, a Grazer 3), with their boxes kept by body in plain arrays.
 * Whatever moves, is pushed or looks round asks the level what is near, and NeoForge then goes through every part in the
 * level: with some Liths about, that was an eighth of the server's work in a crowd. Here a search asks each body's outline
 * first and looks at the parts of the few it touches: the same parts, found in a fraction of the time. Each part writes its
 * box here as it changes ({@code mixin/EntityPartBoxMixin}). Like the level's own map, which this stands in for, it belongs
 * to the level's thread.
 */
public final class PartBoxes extends Int2ObjectOpenHashMap<PartEntity<?>> {
    /** On every part: where its box is kept. */
    public interface Kept {
        @Nullable
        Body endoverhaul$body();

        void endoverhaul$keptIn(@Nullable Body body, int slot);

        int endoverhaul$slot();
    }

    /** The parts of one body. */
    public static final class Body {
        private final Entity of;
        private PartEntity<?>[] parts = new PartEntity<?>[4];
        /** minX, maxX, minZ, maxZ, minY, maxY of each part. */
        private double[] boxes = new double[6 * 4];
        private int count;
        /** Its place in the list, and whether its outline there is out of date. */
        private int index;
        private boolean moved = true;

        private Body(Entity of) {
            this.of = of;
        }

        /** A part's box has changed. */
        public void moved(int slot, AABB box) {
            int i = slot * 6;
            boxes[i] = box.minX;
            boxes[i + 1] = box.maxX;
            boxes[i + 2] = box.minZ;
            boxes[i + 3] = box.maxZ;
            boxes[i + 4] = box.minY;
            boxes[i + 5] = box.maxY;
            moved = true;
        }

        private void add(PartEntity<?> part) {
            if (count == parts.length) {
                parts = Arrays.copyOf(parts, count * 2);
                boxes = Arrays.copyOf(boxes, count * 12);
            }
            parts[count] = part;
            ((Kept) part).endoverhaul$keptIn(this, count);
            moved(count++, part.getBoundingBox());
        }

        /** The last part takes the place of the one that goes. */
        private void drop(int slot) {
            PartEntity<?> last = parts[--count];
            parts[count] = null;
            moved = true;
            if (slot == count) return;
            parts[slot] = last;
            System.arraycopy(boxes, count * 6, boxes, slot * 6, 6);
            ((Kept) last).endoverhaul$keptIn(this, slot);
        }

        private void outline(double[] out, int at) {
            for (int k = 0; k < 6; k += 2) {
                double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
                for (int i = k; i < count * 6; i += 6) {
                    if (boxes[i] < min) min = boxes[i];
                    if (boxes[i + 1] > max) max = boxes[i + 1];
                }
                out[at + k] = min;
                out[at + k + 1] = max;
            }
            moved = false;
        }
    }

    private final Map<Entity, Body> byEntity = new IdentityHashMap<>();
    private final List<Body> bodies = new ArrayList<>();
    /** The outline of each body, laid out as a body's boxes are. */
    private double[] outlines = new double[6 * 16];
    private final All all = new All();
    /** How many searches have come here, for the test: without its mixin the game quietly goes through every part again. */
    public static long searches;

    @Override
    public PartEntity<?> put(int id, PartEntity<?> part) {
        PartEntity<?> old = super.put(id, part);
        if (old == part) return old;
        if (old != null) forget(old);
        Body body = byEntity.computeIfAbsent(part.getParent(), e -> {
            Body b = new Body(e);
            b.index = bodies.size();
            bodies.add(b);
            if (outlines.length < bodies.size() * 6) outlines = Arrays.copyOf(outlines, outlines.length * 2);
            return b;
        });
        body.add(part);
        return old;
    }

    @Override
    public PartEntity<?> remove(int id) {
        PartEntity<?> old = super.remove(id);
        if (old != null) forget(old);
        return old;
    }

    @Override
    public void clear() {
        List<PartEntity<?>> gone = new ArrayList<>(all);
        super.clear();
        gone.forEach(this::forget);
    }

    private void forget(PartEntity<?> part) {
        Body body = ((Kept) part).endoverhaul$body();
        if (body == null || byEntity.get(body.of) != body) return;
        body.drop(((Kept) part).endoverhaul$slot());
        ((Kept) part).endoverhaul$keptIn(null, 0);
        if (body.count > 0) return;
        byEntity.remove(body.of);
        Body last = bodies.remove(bodies.size() - 1);
        if (last == body) return;
        bodies.set(body.index, last);
        last.index = body.index;
        last.moved = true;
    }

    private static boolean touches(double[] b, int i, AABB box) {
        return b[i] < box.maxX && b[i + 1] > box.minX && b[i + 2] < box.maxZ && b[i + 3] > box.minZ && b[i + 4] < box.maxY && b[i + 5] > box.minY;
    }

    private List<PartEntity<?>> near(AABB box) {
        searches++;
        List<PartEntity<?>> out = null;
        for (int n = 0; n < bodies.size(); n++) {
            Body body = bodies.get(n);
            if (body.moved) body.outline(outlines, n * 6);
            if (!touches(outlines, n * 6, box)) continue;
            for (int i = 0; i < body.count; i++) {
                if (!touches(body.boxes, i * 6, box)) continue;
                if (out == null) out = new ArrayList<>();
                out.add(body.parts[i]);
            }
        }
        return out == null ? List.of() : out;
    }

    /** Those of a level's {@code parts} that touch {@code box}, or all of them if they are not kept here. */
    public static Collection<PartEntity<?>> near(Collection<PartEntity<?>> parts, AABB box) {
        return parts instanceof PartBoxes.All a ? a.boxes().near(box) : parts;
    }

    @Override
    public ObjectCollection<PartEntity<?>> values() {
        return all;
    }

    private final class All extends AbstractObjectCollection<PartEntity<?>> {
        PartBoxes boxes() {
            return PartBoxes.this;
        }

        @Override
        public int size() {
            return PartBoxes.this.size();
        }

        @Override
        public ObjectIterator<PartEntity<?>> iterator() {
            ObjectIterator<PartEntity<?>> it = PartBoxes.super.values().iterator();
            // to look only: a part taken out this way would still be found by its box
            return new ObjectIterator<>() {
                @Override
                public boolean hasNext() {
                    return it.hasNext();
                }

                @Override
                public PartEntity<?> next() {
                    return it.next();
                }
            };
        }
    }
}
