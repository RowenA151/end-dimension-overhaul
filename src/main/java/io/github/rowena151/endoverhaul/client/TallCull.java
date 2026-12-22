package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.mixin.FrustumAccessor;
import io.github.rowena151.endoverhaul.mixin.SectionNodeAccessor;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Vanilla's list of the End's chunk sections in view, through {@link SectionSieve}, without the sky's sections while the
 * Starveil hides them. Most of vanilla's time goes into fetching thousands of scattered objects from memory, so the graph's
 * sections and their places in the grid are kept side by side here, and only a view's few hundred columns are looked up.
 * Render thread only.
 */
public final class TallCull {
    private TallCull() {}

    private static final SectionSieve SIEVE = new SectionSieve();
    /** From which height the last list left the sky out. */
    private static int cut = Integer.MAX_VALUE;
    /** The graph the sections below are of (it only ever grows; a new one is a new set), and how many there are. */
    private static LinkedHashSet<?> graph;
    private static int count;
    private static RenderSection[] sections = {};
    private static int[] places = {};

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> forget());
    }

    /** Fills {@code out} from the occlusion graph's {@code nodes}, in their order; false: not the End, vanilla does it. */
    public static boolean fill(Frustum view, LinkedHashSet<?> nodes, ViewArea area, List<RenderSection> out) {
        cut = Integer.MAX_VALUE;
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.END || area == null) {
            forget();
            return false;
        }
        cut = Starveil.cullFrom(Minecraft.getInstance().gameRenderer.getMainCamera());
        gather(nodes);
        var f = (FrustumAccessor) view;
        int side = area.getViewDistance() * 2 + 1;
        SIEVE.start(f.endoverhaul$intersection(), f.endoverhaul$camX(), f.endoverhaul$camY(), f.endoverhaul$camZ(), side, level.getSectionsCount(), side, level.getMinBuildHeight(), cut);
        for (int i = 0; i < count; i++) {
            int place = places[i], seen = SIEVE.known(place);
            if (seen == 0) {
                var origin = sections[i].getOrigin();
                seen = SIEVE.look(place, origin.getX(), origin.getZ());
            }
            if (seen == SectionSieve.IN || seen == SectionSieve.EDGE && SIEVE.single(place)) out.add(sections[i]);
        }
        return true;
    }

    /** Brings the kept sections up to date with the graph: all of a new one, the newest of one that has grown. */
    private static void gather(LinkedHashSet<?> nodes) {
        int size = nodes.size();
        if (nodes != graph || size < count) {
            graph = nodes;
            count = 0;
            Arrays.fill(sections, null);
        }
        if (size == count) return;
        if (size > sections.length) {
            sections = Arrays.copyOf(sections, size + size / 4);
            places = Arrays.copyOf(places, sections.length);
        }
        if (count == 0) for (Object node : nodes) keep(count++, node);
        var newest = nodes.reversed().iterator();
        for (int at = size - 1; at >= count; at--) keep(at, newest.next());
        count = size;
    }

    private static void keep(int at, Object node) {
        RenderSection s = ((SectionNodeAccessor) node).endoverhaul$section();
        sections[at] = s;
        places[at] = s.index;
    }

    /** Lets go of the End's sections once elsewhere. */
    private static void forget() {
        if (graph == null) return;
        graph = null;
        count = 0;
        sections = new RenderSection[0];
        places = new int[0];
    }

    /** Whether the last list already left out everything from {@code from} up. */
    public static boolean leftOut(int from) {
        return cut == from;
    }
}
