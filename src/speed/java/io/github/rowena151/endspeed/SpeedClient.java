package io.github.rowena151.endspeed;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The client's side of a run: from the title screen into a new world, a head that keeps turning, and how long each frame took. */
final class SpeedClient implements SpeedRun.Eyes {
    /** Degrees a tick: once round in 12 seconds. */
    private static final float TURN = 1.5f;
    /** Milliseconds from which a frame counts as hanging. */
    private static final int HANGS = Integer.getInteger("endspeed.hangs", 12);

    private final long[] frames = new long[1 << 20];
    private volatile int count;
    private volatile long last;
    private final SpeedRun.Hung hung = new SpeedRun.Hung();
    private volatile Thread drawer;
    private boolean making;
    /** Ticks another mod's screen has stood where the title screen belongs (Distant Horizons asks about updates there). */
    private int other;
    private double title, madeAt;
    private SpeedRun run;
    private final StageClock stages = Boolean.getBoolean("endspeed.stages") ? new StageClock() : null;

    static void register() {
        SpeedClient c = new SpeedClient();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> c.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> c.frame());
    }

    private void tick(Minecraft mc) {
        if (other == 1) title = SpeedRun.uptime();
        if (!making && mc.getOverlay() == null && mc.level == null && (mc.screen instanceof TitleScreen || mc.screen != null && ++other > 100)) {
            making = true;
            if (other == 0) title = SpeedRun.uptime();
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.options.pauseOnLostFocus = false;
            mc.options.renderDistance().set(Integer.getInteger("endspeed.view", 12));
            mc.options.simulationDistance().set(Integer.getInteger("endspeed.sim", 8));
            madeAt = SpeedRun.uptime();
            var rules = new GameRules();
            var settings = new LevelSettings("endspeed", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("endspeed-" + System.currentTimeMillis(), settings, new WorldOptions(SpeedRun.SEED, true, false),
                    WorldPresets::createNormalWorldDimensions, mc.screen);
            return;
        }
        if (mc.player != null && mc.screen != null && !(mc.screen instanceof ReceivingLevelScreen)) mc.setScreen(null); // some mods greet a player with one
        if (run == null && mc.player != null && mc.screen == null && mc.getSingleplayerServer() != null) {
            run = new SpeedRun(mc.getSingleplayerServer(), this);
            run.note("start", "seconds", title);
            run.note("new world", "seconds", SpeedRun.uptime() - madeAt);
            run.start();
        }
        if (run != null && mc.player != null) {
            mc.player.setYRot(mc.player.getYRot() + TURN);
            mc.player.setXRot(10);
        }
    }

    private void frame() {
        long now = System.nanoTime();
        int n = count;
        if (last != 0 && n < frames.length) {
            frames[n] = now - last;
            count = n + 1;
        }
        drawer = Thread.currentThread();
        last = now;
    }

    @Override
    public void open() {
        if (stages != null) stages.open();
        hung.again();
        count = 0;
    }

    @Override
    public void close(SpeedRun run, String where) {
        if (stages != null) stages.close(run, where);
        long[] all = Arrays.copyOf(frames, count);
        if (all.length == 0) return;
        Arrays.sort(all);
        double sum = 0, slow = 0;
        for (long f : all) sum += f;
        int worst = Math.max(1, all.length / 100);
        for (int i = all.length - worst; i < all.length; i++) slow += all[i];
        run.note(where, "fps", all.length / (sum / 1e9));
        run.note(where, "fps, slowest 1%", worst / (slow / 1e9));
        run.note(where, "longest frame ms", all[all.length - 1] / 1e6);
    }

    @Override
    public void look(SpeedRun run) {
        if (drawer != null) hung.look(drawer, "frame", last, HANGS);
    }

    @Override
    public boolean see() {
        return true;
    }

    @Override
    public void quit() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(mc::stop);
    }
}
