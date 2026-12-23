package io.github.rowena151.endoverhaul.structure;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * The Threshold builders' survey books (structure audit 2026-12-19, ticket D): written books on the survey library's and
 * map room's lecterns, and now and then in a map-room barrel ({@code endoverhaul:threshold_lore}). Each teaches one thing a
 * player needs in the End, in the builders' voice. Pages are translatable ({@code book.endoverhaul.threshold.<n>.<page>}),
 * so the text lives in the lang file. Builds plain item stacks only: safe on a world-gen thread.
 */
public final class ThresholdLore {
    private ThresholdLore() {}

    /** Each volume's title (a written book's title is a plain string) and its page count. */
    private static final String[] TITLES = {"On the Frames", "The Chained Halves", "The Wells Beyond", "What the Builders Left", "The First Ender Chest"};
    private static final int[] PAGES = {3, 3, 3, 3, 3};
    public static final String AUTHOR = "A Threshold surveyor";

    public static int volumes() {
        return TITLES.length;
    }

    /** Volume {@code n} (wrapped into range) as a written book. */
    public static ItemStack book(int n) {
        int v = Math.floorMod(n, TITLES.length);
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int p = 1; p <= PAGES[v]; p++) pages.add(Filterable.passThrough(Component.translatable("book.endoverhaul.threshold." + (v + 1) + "." + p
                + (v == 0 && p == 1 && io.github.rowena151.endoverhaul.compat.EndRemastered.active() ? ".endrem" : ""))));
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(TITLES[v]), AUTHOR, 0, pages, true));
        return book;
    }
}
