package io.github.rowena151.endoverhaul.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.lwjgl.glfw.GLFW;

/**
 * The Wayfarer's Guide to the End (Rowen, 2026-12-19: "add a guide book into the game"): an open book with a contents
 * spread (chapters and a search box), a list spread per chapter, and the pages of each entry. Its contents come from
 * {@code assets/endoverhaul/guide/guide.json} (so a resource pack can rewrite it); the text of each item page is the
 * same lang entry recipe viewers show ({@code info.endoverhaul.<page>}), and each chapter's opening text is under
 * {@code guide.endoverhaul.chapter.<id>}. It reopens where it was left.
 */
public final class GuideScreen extends Screen {
    public static final ResourceLocation TEXTURE = EndOverhaul.id("textures/gui/guide.png");
    public static final ResourceLocation CONTENTS = EndOverhaul.id("guide/guide.json");
    /** The book's size on the 512x256 sheet, and where each page's text sits inside it. */
    static final int W = 292, H = 190, LEFT_X = 22, RIGHT_X = 155, PAGE_W = 116, TOP = 18, BOTTOM = 158, LINE = 9, ROW = 18;
    static final int INK = 0x3B2E4A, TITLE = 0x5A2D82, FAINT = 0x8A7F96, HOVER = 0x307A4BA8;

    /** One page of the book, as the screen shows it in a list and opens it. */
    record Entry(boolean chapter, ItemStack icon, Component title, Component text, String key) {}

    record Category(String id, ItemStack icon, Component title, Component desc, List<Entry> entries) {}

    /** Where the reader is: a view, the chapter and entry in it, and the spread (two pages) shown. */
    record Place(View view, int category, Entry entry, int spread) {}

    enum View { HOME, CATEGORY, ENTRY }

    private static Place last;
    private static String lastQuery = "";

    private final List<Category> categories;
    private final Deque<Place> history = new ArrayDeque<>();
    private Place place;
    private int x0, y0;
    private EditBox search;
    private PageButton back, forward;
    /** What the current spread shows: rows that can be clicked, and the text lines of an entry. */
    private final List<Row> rows = new ArrayList<>();
    private List<FormattedCharSequence> lines = List.of();
    private int spreads = 1;

    private record Row(int x, int y, int w, Entry entry, int category) {}

    private GuideScreen(List<Category> categories, Place place) {
        super(Component.translatable("item.endoverhaul.end_guide"));
        this.categories = categories;
        this.place = place;
    }

    /** Opens the guide where the reader left it. */
    public static void open() {
        List<Category> cats = load();
        Place p = last != null && last.category() < cats.size() ? last : new Place(View.HOME, 0, null, 0);
        Minecraft.getInstance().setScreen(new GuideScreen(cats, p));
    }

    /** Dev (the client tour): opens the guide at a chapter (-1: the contents), an entry key in it (or null) and a spread, with a search. */
    static void openAt(int category, String entryKey, int spread, String query) {
        List<Category> cats = load();
        lastQuery = query;
        Place p = new Place(View.HOME, 0, null, spread);
        if (category >= 0) {
            p = new Place(View.CATEGORY, category, null, spread);
            if (entryKey != null)
                for (Entry e : cats.get(category).entries()) if (e.key().equals(entryKey)) p = new Place(View.ENTRY, category, e, spread);
        }
        Minecraft.getInstance().setScreen(new GuideScreen(cats, p));
    }

    /** Reads the contents file (from resource packs first, as every asset). */
    static List<Category> load() {
        List<Category> out = new ArrayList<>();
        var res = Minecraft.getInstance().getResourceManager().getResource(CONTENTS);
        if (res.isEmpty()) return out;
        try (Reader r = res.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            for (JsonElement ce : root.getAsJsonArray("categories")) {
                JsonObject c = ce.getAsJsonObject();
                String id = c.get("id").getAsString();
                List<Entry> entries = new ArrayList<>();
                for (JsonElement ee : c.getAsJsonArray("entries")) {
                    try {
                        Entry e = entry(ee.getAsJsonObject());
                        if (e != null) entries.add(e);
                    } catch (RuntimeException ex) {
                        EndOverhaul.LOGGER.warn("Skipping a guide entry in {} ({}): {}", id, ee, ex.toString());
                    }
                }
                if (entries.isEmpty()) continue;
                out.add(new Category(id, stack(c.get("icon").getAsString()),
                        Component.translatable("guide.endoverhaul.category." + id),
                        Component.translatable("guide.endoverhaul.category." + id + ".desc"), entries));
            }
        } catch (Exception e) {
            EndOverhaul.LOGGER.warn("The guide's contents ({}) could not be read: {}", CONTENTS, e.toString());
        }
        return out;
    }

    private static Entry entry(JsonObject o) {
        if (o.has("chapter")) {
            String id = o.get("chapter").getAsString();
            ItemStack icon = o.has("icon") ? stack(o.get("icon").getAsString()) : new ItemStack(BuiltInRegistries.ITEM.get(EndOverhaul.id("end_guide")));
            return new Entry(true, icon, Component.translatable("guide.endoverhaul.chapter." + id + ".title"),
                    Component.translatable("guide.endoverhaul.chapter." + id), "chapter/" + id);
        }
        String page = o.get("page").getAsString();
        ItemStack icon;
        Component title;
        if (o.has("enchantment")) {
            icon = enchantedBook(ResourceLocation.parse(o.get("enchantment").getAsString()));
            if (icon == null) return null;
            title = Component.translatable(ResourceLocation.parse(o.get("enchantment").getAsString()).toLanguageKey("enchantment"));
        } else {
            icon = stack(o.has("icon") ? o.get("icon").getAsString() : EndOverhaul.MODID + ":" + page);
            if (icon.isEmpty()) return null; // an item a pack or a later version took out
            title = o.has("title") ? Component.translatable(o.get("title").getAsString()) : icon.getHoverName();
        }
        return new Entry(false, icon, title, Component.translatable("info.endoverhaul." + page), page);
    }

    private static ItemStack stack(String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static ItemStack enchantedBook(ResourceLocation id) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        return level.registryAccess().lookup(Registries.ENCHANTMENT)
                .flatMap(r -> r.get(ResourceKey.create(Registries.ENCHANTMENT, id)))
                .map(h -> EnchantedBookItem.createForEnchantment(new EnchantmentInstance(h, h.value().getMaxLevel())))
                .orElse(null);
    }

    // --- layout ---------------------------------------------------------------------------------------------------

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = Math.max(2, (height - H) / 2);
        search = new EditBox(font, x0 + LEFT_X, y0 + BOTTOM - 14, PAGE_W, 14, Component.translatable("guide.endoverhaul.search"));
        search.setHint(Component.translatable("guide.endoverhaul.search").withStyle(ChatFormatting.GRAY));
        search.setMaxLength(40);
        search.setValue(lastQuery);
        search.setResponder(q -> {
            lastQuery = q;
            if (place.view() == View.HOME && place.spread() != 0) place = new Place(View.HOME, place.category(), null, 0);
            layout();
        });
        addRenderableWidget(search);
        back = addRenderableWidget(new PageButton(x0 + 20, y0 + H - 24, false, b -> turn(-1), true));
        forward = addRenderableWidget(new PageButton(x0 + W - 20 - 23, y0 + H - 24, true, b -> turn(1), true));
        layout();
    }

    /** Works out what the current spread shows. */
    private void layout() {
        rows.clear();
        lines = List.of();
        boolean home = place.view() == View.HOME;
        search.visible = home;
        if (!home) search.setFocused(false);
        switch (place.view()) {
            case HOME -> {
                List<Entry> found = found();
                if (found == null) {
                    spreads = 1;
                    for (int i = 0; i < categories.size(); i++) rows.add(new Row(x0 + RIGHT_X, y0 + TOP + 14 + i * homeStep(), PAGE_W, null, i));
                } else {
                    int per = (BOTTOM - TOP - 14) / ROW;
                    spreads = Math.max(1, (found.size() + per - 1) / per);
                    int from = place.spread() * per;
                    for (int i = from; i < Math.min(found.size(), from + per); i++)
                        rows.add(new Row(x0 + RIGHT_X, y0 + TOP + 14 + (i - from) * ROW, PAGE_W, found.get(i), place.category()));
                }
            }
            case CATEGORY -> {
                Category c = categories.get(place.category());
                int head = titleLines(c).size() + 1 + descLines(c).size(); // the title, a gap, the description
                int headRows = (head * LINE + ROW - 1) / ROW;
                int per = (BOTTOM - TOP) / ROW;
                // Page 0 is the left page of spread 0 (under the header); each page after holds per rows.
                int first = Math.max(0, per - headRows), n = c.entries().size();
                int pages = n <= first ? 1 : 1 + (n - first + per - 1) / per;
                spreads = Math.max(1, (pages + 1) / 2);
                for (int side = 0; side < 2; side++) {
                    int page = place.spread() * 2 + side;
                    int from = page == 0 ? 0 : first + (page - 1) * per, count = page == 0 ? first : per;
                    int top = page == 0 ? TOP + headRows * ROW : TOP;
                    for (int i = from; i < Math.min(n, from + count); i++)
                        rows.add(new Row(x0 + (side == 0 ? LEFT_X : RIGHT_X), y0 + top + (i - from) * ROW, PAGE_W, c.entries().get(i), place.category()));
                }
            }
            case ENTRY -> {
                lines = font.split(place.entry().text(), PAGE_W);
                int per = (BOTTOM - TOP) / LINE, first = per - 3;
                int pages = lines.size() <= first ? 1 : 1 + (lines.size() - first + per - 1) / per;
                spreads = Math.max(1, (pages + 1) / 2);
            }
        }
        back.visible = place.spread() > 0 || place.view() != View.HOME;
        forward.visible = place.spread() < spreads - 1;
        last = place;
    }

    /** Every entry whose title holds the search text, or null with no search. */
    private List<Entry> found() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return null;
        List<Entry> out = new ArrayList<>();
        for (Category c : categories)
            for (Entry e : c.entries())
                if (e.title().getString().toLowerCase(Locale.ROOT).contains(q) && out.stream().noneMatch(o -> o.key().equals(e.key()))) out.add(e);
        return out;
    }

    private void turn(int by) {
        int s = place.spread() + by;
        if (s < 0) {
            goBack();
            return;
        }
        if (s >= spreads) return;
        place = new Place(place.view(), place.category(), place.entry(), s);
        layout();
    }

    private void go(Place to) {
        history.push(place);
        place = to;
        layout();
    }

    private void goBack() {
        place = history.isEmpty() ? (place.view() == View.ENTRY ? new Place(View.CATEGORY, place.category(), null, 0) : new Place(View.HOME, 0, null, 0))
                : history.pop();
        layout();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    // --- input ----------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_4 && place.view() != View.HOME) {
            goBack();
            return true;
        }
        if (button == 0) {
            for (Row r : rows) {
                if (mx < r.x() || mx >= r.x() + r.w() || my < r.y() || my >= r.y() + rowHeight()) continue;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                if (r.entry() == null) go(new Place(View.CATEGORY, r.category(), null, 0));
                else go(new Place(View.ENTRY, categoryOf(r.entry(), r.category()), r.entry(), 0));
                return true;
            }
            if (place.view() != View.HOME && backLink(mx, my)) {
                goBack();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private int categoryOf(Entry e, int fallback) {
        for (int i = 0; i < categories.size(); i++) if (categories.get(i).entries().contains(e)) return i;
        return fallback;
    }

    private int rowHeight() {
        return place.view() == View.HOME && found() == null ? homeStep() : ROW;
    }

    /** The contents list's row step: 16, closer if a pack adds chapters, so the list stays on the page. */
    private int homeStep() {
        return Math.max(10, Math.min(16, (BOTTOM + 18 - TOP - 14) / Math.max(1, categories.size())));
    }

    private boolean backLink(double mx, double my) {
        int w = font.width(backText()), x = x0 + LEFT_X + (PAGE_W - w) / 2, y = y0 + H - 22;
        return mx >= x - 2 && mx < x + w + 2 && my >= y - 2 && my < y + LINE + 1;
    }

    private Component backText() {
        return Component.literal("\u2039 ").append(Component.translatable("guide.endoverhaul.back"));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy < 0) turn(1);
        else if (dy > 0 && place.spread() > 0) turn(-1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search.isFocused() && search.visible && key != GLFW.GLFW_KEY_ESCAPE && super.keyPressed(key, scan, mods)) return true;
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (place.view() != View.HOME) goBack();
                else {
                    // On the contents spread Backspace edits the search, focused or not.
                    setFocused(search);
                    search.setFocused(true);
                    search.keyPressed(key, scan, mods);
                }
                return true;
            }
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> {
                if (place.spread() > 0) turn(-1);
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> {
                turn(1);
                return true;
            }
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
    }

    @Override
    public boolean charTyped(char c, int mods) {
        // Typing anywhere on the contents spread goes to the search box.
        if (place.view() == View.HOME && !search.isFocused() && c > ' ') {
            setFocused(search);
            search.setFocused(true);
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return true; // as vanilla's book
    }

    // --- drawing --------------------------------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        g.blit(TEXTURE, x0, y0, 0, 0, W, H, 512, 256);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        switch (place.view()) {
            case HOME -> drawHome(g);
            case CATEGORY -> drawCategory(g);
            case ENTRY -> drawEntry(g, mx, my);
        }
        ItemStack hovered = ItemStack.EMPTY;
        for (Row r : rows) {
            boolean over = mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + rowHeight();
            if (over) g.fill(r.x() - 2, r.y() - 1, r.x() + r.w(), r.y() + rowHeight() - 1, HOVER);
            ItemStack icon = r.entry() == null ? categories.get(r.category()).icon() : r.entry().icon();
            Component name = r.entry() == null ? categories.get(r.category()).title() : r.entry().title();
            int iy = r.y() + (rowHeight() - 16) / 2 - 1;
            g.renderItem(icon, r.x(), iy);
            int color = r.entry() != null && r.entry().chapter() ? TITLE : INK;
            g.drawString(font, fit(name, r.w() - 20), r.x() + 19, r.y() + (rowHeight() - LINE) / 2, color, false);
            if (over && mx < r.x() + 16) hovered = icon;
        }
        if (place.view() != View.HOME) {
            Component b = backText();
            int w = font.width(b);
            g.drawString(font, b, x0 + LEFT_X + (PAGE_W - w) / 2, y0 + H - 22, backLink(mx, my) ? TITLE : FAINT, false);
        }
        if (spreads > 1) {
            Component n = Component.translatable("guide.endoverhaul.page", place.spread() + 1, spreads);
            g.drawString(font, n, x0 + RIGHT_X + (PAGE_W - font.width(n)) / 2, y0 + H - 22, FAINT, false);
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    /** A name cut to fit a row, with an ellipsis. */
    private FormattedCharSequence fit(Component c, int w) {
        if (font.width(c) <= w) return c.getVisualOrderText();
        String s = c.getString();
        while (!s.isEmpty() && font.width(Component.literal(s + "...").withStyle(c.getStyle())) > w) s = s.substring(0, s.length() - 1);
        return Component.literal(s.stripTrailing() + "...").withStyle(c.getStyle()).getVisualOrderText();
    }

    private void drawHome(GuiGraphics g) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x0 + LEFT_X + PAGE_W / 2.0F, y0 + TOP + 2, 0);
        pose.scale(1.35F, 1.35F, 1);
        Component t = Component.translatable("guide.endoverhaul.title");
        g.drawString(font, t, -font.width(t) / 2, 0, TITLE, false);
        pose.popPose();
        Component sub = Component.translatable("guide.endoverhaul.subtitle").withStyle(ChatFormatting.ITALIC);
        g.drawString(font, sub, x0 + LEFT_X + (PAGE_W - font.width(sub)) / 2, y0 + TOP + 17, FAINT, false);
        int y = y0 + TOP + 32;
        for (FormattedCharSequence l : font.split(Component.translatable("guide.endoverhaul.intro"), PAGE_W)) {
            if (y > y0 + BOTTOM - 26) break;
            g.drawString(font, l, x0 + LEFT_X, y, INK, false);
            y += LINE;
        }
        List<Entry> found = found();
        Component head = found == null ? Component.translatable("guide.endoverhaul.contents")
                : found.isEmpty() ? Component.translatable("guide.endoverhaul.no_results")
                : Component.translatable("guide.endoverhaul.results", found.size());
        g.drawString(font, head.copy().withStyle(ChatFormatting.BOLD), x0 + RIGHT_X, y0 + TOP, TITLE, false);
    }

    private List<FormattedCharSequence> titleLines(Category c) {
        return font.split(c.title().copy().withStyle(ChatFormatting.BOLD), PAGE_W);
    }

    /** The chapter's description, at most four lines (a long translation is cut, not spilled). */
    private List<FormattedCharSequence> descLines(Category c) {
        List<FormattedCharSequence> d = font.split(c.desc(), PAGE_W);
        return d.size() > 4 ? d.subList(0, 4) : d;
    }

    private void drawCategory(GuiGraphics g) {
        if (place.spread() != 0) return;
        Category c = categories.get(place.category());
        int y = y0 + TOP;
        for (FormattedCharSequence l : titleLines(c)) {
            g.drawString(font, l, x0 + LEFT_X, y, TITLE, false);
            y += LINE;
        }
        y += LINE;
        for (FormattedCharSequence l : descLines(c)) {
            g.drawString(font, l, x0 + LEFT_X, y, FAINT, false);
            y += LINE;
        }
    }

    private void drawEntry(GuiGraphics g, int mx, int my) {
        Entry e = place.entry();
        int per = (BOTTOM - TOP) / LINE, first = per - 3;
        for (int side = 0; side < 2; side++) {
            int page = place.spread() * 2 + side;
            int x = x0 + (side == 0 ? LEFT_X : RIGHT_X), y = y0 + TOP;
            int from, count;
            if (page == 0) {
                g.renderItem(e.icon(), x, y - 2);
                g.drawString(font, fit(e.title().copy().withStyle(ChatFormatting.BOLD), PAGE_W - 20), x + 19, y + 2, TITLE, false);
                if (mx >= x && mx < x + 16 && my >= y - 2 && my < y + 14 && !e.chapter()) g.renderTooltip(font, e.icon(), mx, my);
                y += 3 * LINE;
                from = 0;
                count = first;
            } else {
                from = first + (page - 1) * per;
                count = per;
            }
            for (int i = from; i < Math.min(lines.size(), from + count); i++) {
                g.drawString(font, lines.get(i), x, y, INK, false);
                y += LINE;
            }
        }
    }

    @Override
    public void onClose() {
        last = place;
        super.onClose();
    }
}
