package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.relay.RelayStore;
import io.github.rowena151.endoverhaul.relay.RelayView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Draws the Relay panel to the right of the ender chest's screen and turns clicks on it into {@link RelayView.Click}s.
 * Four columns of item kinds with their counts, scrolled with the wheel; the server holds the truth.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
public final class RelayPanel {
    private RelayPanel() {}

    private static final int COLS = 4, CELL = 18, PAD = 5, TITLE = 14, FOOT = 12;
    private static int scroll;

    /** The open screen if it is the player's ender chest (vanilla's, by its title). */
    private static AbstractContainerScreen<?> enderChest(Screen s) {
        if (!(s instanceof ContainerScreen cs) || !(cs.getMenu() instanceof ChestMenu)) return null;
        var conn = Minecraft.getInstance().getConnection();
        if (conn == null || !conn.hasChannel(RelayView.Click.TYPE)) return null; // a server without the mod
        return cs.getTitle().getContents() instanceof TranslatableContents t && t.getKey().equals("container.enderchest") ? cs : null;
    }

    private record Box(int x, int y, int w, int h, int rows) {
        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        /** The entry index under the mouse, -1 for the panel's empty part, -2 outside the grid. */
        int index(double mx, double my) {
            int gx = x + PAD, gy = y + TITLE;
            if (mx < gx || my < gy || mx >= gx + COLS * CELL || my >= gy + rows * CELL) return -2;
            int col = (int) ((mx - gx) / CELL), row = (int) ((my - gy) / CELL);
            int i = (row + scroll) * COLS + col;
            return i < shown().size() ? i : -1;
        }
    }

    /** The panel's screen area while {@code s} is the ender chest's screen (for recipe viewers to keep clear of). */
    public static java.util.Optional<net.minecraft.client.renderer.Rect2i> area(Screen s) {
        AbstractContainerScreen<?> c = enderChest(s);
        if (c == null) return java.util.Optional.empty();
        Box b = box(c);
        return java.util.Optional.of(new net.minecraft.client.renderer.Rect2i(b.x(), b.y(), b.w(), b.h()));
    }

    private static Box box(AbstractContainerScreen<?> s) {
        int h = s.getYSize(), rows = Math.max(1, (h - TITLE - FOOT - PAD) / CELL);
        return new Box(s.getGuiLeft() + s.getXSize() + 2, s.getGuiTop(), COLS * CELL + 2 * PAD, h, rows);
    }

    @SubscribeEvent
    static void render(ScreenEvent.Render.Post e) {
        AbstractContainerScreen<?> s = enderChest(e.getScreen());
        if (s == null) return;
        GuiGraphics g = e.getGuiGraphics();
        Box b = box(s);
        List<RelayStore.Entry> entries = shown();
        int maxScroll = Math.max(0, (entries.size() + COLS - 1) / COLS - b.rows());
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // over the screen's own items
        g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), 0xF0100818);
        g.renderOutline(b.x(), b.y(), b.w(), b.h(), 0xFF6E3FA8);
        g.drawString(font, Component.translatable("gui.endoverhaul.relay"), b.x() + PAD, b.y() + 4, 0xFFD9C2FF, false);
        int gx = b.x() + PAD, gy = b.y() + TITLE;
        for (int r = 0; r < b.rows(); r++)
            for (int c = 0; c < COLS; c++) g.fill(gx + c * CELL, gy + r * CELL, gx + c * CELL + 16, gy + r * CELL + 16, 0x40FFFFFF);
        int hovered = b.index(e.getMouseX(), e.getMouseY());
        for (int i = scroll * COLS; i < entries.size() && i < (scroll + b.rows()) * COLS; i++) {
            int slot = i - scroll * COLS, x = gx + (slot % COLS) * CELL, y = gy + (slot / COLS) * CELL;
            RelayStore.Entry en = entries.get(i);
            g.renderItem(en.item(), x, y);
            g.renderItemDecorations(font, en.item(), x, y, count(en.count()));
            if (i == hovered) g.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
        }
        g.drawString(font, Component.translatable("gui.endoverhaul.relay.total", count(RelayView.clientState.entries().stream().mapToLong(RelayStore.Entry::count).sum()),
                count(RelayView.clientState.cap())), b.x() + PAD, b.y() + b.h() - FOOT + 2, 0xFF9C88C0, false);
        g.pose().popPose();
        if (hovered >= 0 && s.getMenu().getCarried().isEmpty()) {
            RelayStore.Entry en = entries.get(hovered);
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), en.item()));
            lines.add(Component.translatable("gui.endoverhaul.relay.count", en.count()).withStyle(ChatFormatting.LIGHT_PURPLE));
            g.renderComponentTooltip(font, lines, e.getMouseX(), e.getMouseY());
        } else if (b.inside(e.getMouseX(), e.getMouseY()) && hovered == -1 && entries.isEmpty()) {
            g.renderTooltip(font, Component.translatable("gui.endoverhaul.relay.hint"), e.getMouseX(), e.getMouseY());
        }
    }

    /** The store newest first, as the panel shows it. */
    private static List<RelayStore.Entry> shown() {
        return RelayView.clientState.entries().reversed();
    }

    /** A count that fits a slot: 999, 1.2k, 15k. */
    static String count(long n) {
        if (n < 1000) return Long.toString(n);
        if (n < 10000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0);
        return (n / 1000) + "k";
    }

    @SubscribeEvent
    static void click(ScreenEvent.MouseButtonPressed.Pre e) {
        AbstractContainerScreen<?> s = enderChest(e.getScreen());
        if (s == null) return;
        Box b = box(s);
        if (!b.inside(e.getMouseX(), e.getMouseY())) return;
        e.setCanceled(true); // never a click through to the world (dropping the carried stack)
        if (e.getButton() != 0) return;
        int i = b.index(e.getMouseX(), e.getMouseY());
        boolean carrying = !s.getMenu().getCarried().isEmpty();
        if (i < 0 && !carrying) return;
        ItemStack kind = i >= 0 ? shown().get(i).item() : ItemStack.EMPTY;
        PacketDistributor.sendToServer(new RelayView.Click(s.getMenu().containerId, kind, Screen.hasShiftDown()));
    }

    /** Releases and drags over the panel stay ours too: vanilla would read them as outside the window and throw the cursor's stack. */
    @SubscribeEvent
    static void release(ScreenEvent.MouseButtonReleased.Pre e) {
        AbstractContainerScreen<?> s = enderChest(e.getScreen());
        if (s != null && box(s).inside(e.getMouseX(), e.getMouseY())) e.setCanceled(true);
    }

    @SubscribeEvent
    static void drag(ScreenEvent.MouseDragged.Pre e) {
        AbstractContainerScreen<?> s = enderChest(e.getScreen());
        if (s != null && box(s).inside(e.getMouseX(), e.getMouseY())) e.setCanceled(true);
    }

    @SubscribeEvent
    static void loggedOut(ClientPlayerNetworkEvent.LoggingOut e) {
        RelayView.clearClient();
        scroll = 0;
    }

    @SubscribeEvent
    static void scroll(ScreenEvent.MouseScrolled.Pre e) {
        AbstractContainerScreen<?> s = enderChest(e.getScreen());
        if (s == null || !box(s).inside(e.getMouseX(), e.getMouseY())) return;
        scroll = Math.max(0, scroll - (int) Math.signum(e.getScrollDeltaY()));
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void opened(ScreenEvent.Opening e) {
        if (enderChest(e.getNewScreen()) != null) scroll = 0;
    }
}
