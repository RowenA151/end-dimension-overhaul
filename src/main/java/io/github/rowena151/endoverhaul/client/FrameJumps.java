package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Finds what comes or goes in one frame: flies the camera along a straight line at an even pace, compares every frame with the one before,
 * and logs the frames that changed far more than those beside them ({@code TOUR JUMP}), with both frames side by side in {@code jumps/}. A lightning
 * flash and a way out of solid rock show up too: look at the pictures. For the tour ({@code skyx-jump}).
 */
final class FrameJumps {
    private FrameJumps() {}

    /** A place and a way to look: End (x, y, z) of the eye, yaw, pitch. */
    record View(double x, double y, double z, double yaw, double pitch) {
        View toward(View o, double t) {
            return new View(x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t, yaw + (o.yaw - yaw) * t, pitch + (o.pitch - pitch) * t);
        }
    }

    /** One frame, small, the mean colour of each of its cells, and where the eye was. */
    private record Frame(int[] pixels, double[] cells, double x, double y, double z) {}

    /** The kept frames' size, and a cell's. */
    private static final int WIDE = 320, HIGH = 180, CELL = 10;
    /** Ticks at the start for the land to come in, and ticks of flight. */
    static final int REST = 140, FLIGHT = 360;
    private static final int WORST = 4;

    private static final List<Frame> FRAMES = new ArrayList<>();
    private static String name;
    private static View from, to;
    private static int tick = -1;
    private static boolean listening;

    /** Flies from {@code a} to {@code b}, then reports. */
    static void fly(String flight, View a, View b) {
        Minecraft.getInstance().execute(() -> {
            if (!listening) {
                listening = true;
                NeoForge.EVENT_BUS.addListener(FrameJumps::move);
                NeoForge.EVENT_BUS.addListener(FrameJumps::look);
            }
            name = flight;
            from = a;
            to = b;
            tick = 0;
            FRAMES.clear();
        });
    }

    private static void move(ClientTickEvent.Post e) {
        var player = Minecraft.getInstance().player;
        if (tick < 0 || player == null) return;
        View was = at(tick - 1), v = at(tick);
        player.setDeltaMovement(0, 0, 0);
        player.moveTo(v.x, v.y - player.getEyeHeight(), v.z, (float) v.yaw, (float) v.pitch);
        // after the tick, with where it was a tick ago: the frames until the next one lie evenly between the two
        player.xo = player.xOld = was.x;
        player.yo = player.yOld = was.y - player.getEyeHeight();
        player.zo = player.zOld = was.z;
        player.yRotO = (float) was.yaw;
        player.xRotO = (float) was.pitch;
        if (++tick > REST + FLIGHT) {
            tick = -1;
            report();
        }
    }

    private static View at(int tick) {
        return from.toward(to, Math.clamp((tick - REST) / (double) FLIGHT, 0, 1));
    }

    private static void look(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || tick <= REST) return;
        var target = Minecraft.getInstance().getMainRenderTarget();
        int[] pixels = new int[WIDE * HIGH];
        double[] cells = new double[pixels.length / (CELL * CELL) * 3];
        try (NativeImage image = new NativeImage(target.width, target.height, false)) {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            for (int y = 0; y < HIGH; y++)
                for (int x = 0; x < WIDE; x++) {
                    int c = image.getPixelRGBA(x * target.width / WIDE, target.height - 1 - y * target.height / HIGH);
                    pixels[y * WIDE + x] = c | 0xFF000000;
                    int cell = (y / CELL * (WIDE / CELL) + x / CELL) * 3;
                    for (int k = 0; k < 3; k++) cells[cell + k] += (c >> 8 * k & 255) / (double) (CELL * CELL);
                }
        }
        var eye = e.getCamera().getPosition();
        FRAMES.add(new Frame(pixels, cells, eye.x, eye.y, eye.z));
    }

    /** How much changed between two frames: the mean change of a cell's colour, of 255. */
    private static double change(Frame a, Frame b) {
        double sum = 0;
        for (int i = 0; i < a.cells.length; i++) sum += Math.abs(a.cells[i] - b.cells[i]);
        return sum / a.cells.length;
    }

    private static void report() {
        int n = FRAMES.size();
        double[] changed = new double[n], over = new double[n];
        for (int i = 1; i < n; i++) changed[i] = change(FRAMES.get(i - 1), FRAMES.get(i));
        for (int i = 3; i < n - 2; i++) {
            double[] beside = {changed[i - 2], changed[i - 1], changed[i + 1], changed[i + 2]};
            Arrays.sort(beside);
            over[i] = changed[i] - (beside[1] + beside[2]) / 2;
        }
        EndOverhaul.LOGGER.info("TOUR JUMP {}: {} frames, mean change {}", name, n, round(Arrays.stream(changed).average().orElse(0)));
        int[] worst = IntStream.range(0, n).boxed().sorted(Comparator.comparingDouble(i -> -over[i])).limit(WORST).mapToInt(i -> i).toArray();
        for (int k = 0; k < worst.length; k++) {
            int i = worst[k];
            if (over[i] <= 0) break;
            Frame f = FRAMES.get(i);
            EndOverhaul.LOGGER.info("TOUR JUMP {} {}: frame {} changed by {}, {} more than those beside it, at {} {} {}", name, k, i, round(changed[i]), round(over[i]), round(f.x), round(f.y), round(f.z));
            save(FRAMES.get(i - 1), f, new File(Minecraft.getInstance().gameDirectory, "jumps/" + name + "-" + k + ".png"));
        }
        FRAMES.clear();
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static void save(Frame before, Frame after, File file) {
        file.getParentFile().mkdirs();
        try (NativeImage both = new NativeImage(WIDE * 2, HIGH, false)) {
            for (int y = 0; y < HIGH; y++)
                for (int x = 0; x < WIDE; x++) {
                    both.setPixelRGBA(x, y, before.pixels[y * WIDE + x]);
                    both.setPixelRGBA(WIDE + x, y, after.pixels[y * WIDE + x]);
                }
            both.writeToFile(file);
        } catch (IOException ex) {
            EndOverhaul.LOGGER.warn("TOUR JUMP could not write {}", file, ex);
        }
    }
}
