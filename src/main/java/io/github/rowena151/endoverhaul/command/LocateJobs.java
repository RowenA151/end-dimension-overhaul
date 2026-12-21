package io.github.rowena151.endoverhaul.command;

import io.github.rowena151.endoverhaul.config.LocateConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Runs {@code /endoverhaul locate} searches a slice at a time: every server tick the running searches share
 * {@code locateCommand.tickBudgetMs} between them, so a far search never stalls the server. One search per command source:
 * a new one replaces the last. Work that is safe off the server thread (biome sampling) runs on a worker instead and is
 * only polled here.
 */
public final class LocateJobs {
    private LocateJobs() {}

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** A search. {@link #step} runs on the server thread until the deadline (System.nanoTime) and says whether it is done. */
    public abstract static class Job {
        final CommandSourceStack source;
        final String what;
        long startedNanos;
        long lastProgress;
        volatile boolean cancelled;

        protected Job(CommandSourceStack source, String what) {
            this.source = source;
            this.what = what;
        }

        /** Works until {@code deadline}; true once finished. */
        protected abstract boolean step(long deadline);

        /** Sends the results (on the server thread). {@code partial}: stopped early by the timeout. */
        protected abstract void report(boolean partial);

        /** How far along it is, 0..1, for the action bar. */
        protected abstract double progress();

        /** Called when it is cancelled or replaced, to stop any worker. */
        protected void stop() {
            cancelled = true;
        }
    }

    private static final Map<String, Job> RUNNING = new LinkedHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> onTick(e));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            Job old = RUNNING.remove(e.getEntity().getStringUUID()); // nobody left to tell
            if (old != null) old.stop();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            RUNNING.values().forEach(Job::stop);
            RUNNING.clear();
        });
    }

    /** Starts a search for its source, replacing that source's running one. Tries to finish it at once within one budget. */
    public static void start(Job job) {
        Job old = RUNNING.remove(key(job.source));
        if (old != null) {
            old.stop();
            old.source.sendSystemMessage(Component.literal("Stopped the search for " + old.what + ".").withStyle(ChatFormatting.GRAY));
        }
        job.startedNanos = System.nanoTime();
        job.lastProgress = job.startedNanos;
        long deadline = job.startedNanos + budgetNanos();
        boolean done;
        try {
            done = job.step(deadline);
            if (done) job.report(false);
        } catch (RuntimeException ex) {
            fail(job, ex);
            return;
        }
        if (done) return;
        RUNNING.put(key(job.source), job);
        job.source.sendSystemMessage(Component.literal("Searching for " + job.what + "... ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("[Cancel]").withStyle(Style.EMPTY.withColor(ChatFormatting.RED).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/endoverhaul locate cancel"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Stop this search"))))));
    }

    /** Cancels the source's running search; false if it had none. */
    public static boolean cancel(CommandSourceStack source) {
        Job old = RUNNING.remove(key(source));
        if (old == null) return false;
        old.stop();
        return true;
    }

    /** Runs every search to the end now (tests and callers that need the answer in the same tick). */
    public static void drain(MinecraftServer server) {
        while (!RUNNING.isEmpty()) onTick(server, Long.MAX_VALUE);
    }

    static int running() {
        return RUNNING.size();
    }

    private static String key(CommandSourceStack source) {
        // Command blocks and the console have no entity: tell them apart by where they run from.
        return source.getEntity() != null ? source.getEntity().getStringUUID()
                : source.getTextName() + "@" + source.getLevel().dimension().location() + BlockPos.containing(source.getPosition()).toShortString();
    }

    /** A search that threw: logged and dropped, never left to throw again every tick. */
    private static void fail(Job job, RuntimeException ex) {
        job.stop();
        LOGGER.error("/endoverhaul locate: the search for {} failed", job.what, ex);
        job.source.sendFailure(Component.literal("The search for " + job.what + " failed: " + ex));
    }

    private static long budgetNanos() {
        return LocateConfig.tickBudgetMs() * 1_000_000L;
    }

    private static void onTick(ServerTickEvent.Post e) {
        if (!RUNNING.isEmpty()) onTick(e.getServer(), budgetNanos());
    }

    private static void onTick(MinecraftServer server, long budget) {
        long deadline = budget == Long.MAX_VALUE ? Long.MAX_VALUE : System.nanoTime() + budget;
        long timeout = LocateConfig.timeoutSeconds() * 1_000_000_000L;
        long progressEvery = LocateConfig.progressSeconds() * 1_000_000_000L;
        List<Map.Entry<String, Job>> jobs = new ArrayList<>(RUNNING.entrySet());
        for (int i = 0; i < jobs.size(); i++) {
            var entry = jobs.get(i);
            Job job = entry.getValue();
            // Each search gets an equal share of what is left of the budget.
            long s = System.nanoTime();
            long left = deadline == Long.MAX_VALUE ? Long.MAX_VALUE : s + Math.max(0, (deadline - s) / (jobs.size() - i));
            boolean done;
            try {
                done = job.step(left);
            } catch (RuntimeException ex) {
                RUNNING.remove(entry.getKey(), job);
                fail(job, ex);
                continue;
            }
            long t = System.nanoTime();
            boolean late = budget != Long.MAX_VALUE && t - job.startedNanos > timeout;
            if (done || late) {
                RUNNING.remove(entry.getKey(), job);
                job.stop();
                try {
                    job.report(!done);
                } catch (RuntimeException ex) {
                    fail(job, ex);
                }
            } else if (t - job.lastProgress >= progressEvery && job.source.getEntity() instanceof ServerPlayer p) {
                job.lastProgress = t;
                p.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT, "Searching for %s: %d%%", job.what,
                        Math.round(Math.min(1, Math.max(0, job.progress())) * 100))).withStyle(ChatFormatting.GRAY), true);
            }
        }
    }
}
