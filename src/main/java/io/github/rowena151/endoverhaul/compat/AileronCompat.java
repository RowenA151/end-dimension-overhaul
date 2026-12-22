package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * Aileron, the elytra overhaul: what a ridden Void Drifter's glide borrows from it (Rowen 2026-12-22: "handling a bit more
 * like its elytra when installed"). Aileron flies an elytra as vanilla does, tilts the view in turns and lifts a glider over
 * campfires; it does all that only for a player wearing one, so a mount does its own here, by the numbers in Aileron's own
 * config, read by reflection (its values change as the player edits them; without them, its defaults).
 */
public final class AileronCompat {
    private AileronCompat() {}

    /** Blocks down Aileron looks for a campfire. */
    private static final int LOOK_DOWN = 38;
    private static final Map<String, Method> GETTERS = new ConcurrentHashMap<>();
    private static Boolean on, tilts;
    private static volatile boolean unread;

    public static boolean on() {
        if (on == null) on = ModList.get().isLoaded("aileron");
        return on;
    }

    /** How strongly the view tilts in turns: 0 if switched off, or if another mod tilts it (Aileron stands aside for them too). */
    public static double roll() {
        if (tilts == null) tilts = !ModList.get().isLoaded("cameraoverhaul") && !ModList.get().isLoaded("do_a_barrel_roll");
        return on() && tilts && value("doCameraRoll", true) ? value("cameraRollScale", 1.0) : 0.0;
    }

    /** The share of a turn the view catches up with each tick. */
    public static double rollSpeed() {
        return on() ? value("cameraRollSpeed", 0.1) : 1.0;
    }

    /** The upward push of a lit campfire below {@code from}, blocks a tick, as Aileron gives an elytra: farther up with hay under it or other campfires beside it. */
    public static double updraft(Level level, BlockPos from) {
        if (!on() || !value("campfiresPushPlayers", true)) return 0.0;
        BlockPos.MutableBlockPos p = from.mutable();
        for (int down = 0; down < LOOK_DOWN && level.isInWorldBounds(p) && level.isEmptyBlock(p); down++) p.move(Direction.DOWN);
        BlockState fire = level.getBlockState(p);
        if (!fire.is(BlockTags.CAMPFIRES) || !fire.hasProperty(CampfireBlock.LIT) || !fire.getValue(CampfireBlock.LIT)) return 0.0;
        double most = value("campfirePushMaxStrength", 24.0F), least = value("campfirePushBaseStrength", 10.0F);
        int beside = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(p.relative(d)).getBlock() instanceof CampfireBlock) beside++;
        double range = fire.hasProperty(CampfireBlock.SIGNAL_FIRE) && fire.getValue(CampfireBlock.SIGNAL_FIRE) ? most : least + (most - least) / 4.0 * beside, up = Math.max(1.0, from.getY() - p.getY());
        return up < range ? Math.min(range / up / 7.0, 1.0) : 0.0;
    }

    /** A value of Aileron's config, or {@code or} if it cannot be read (said once in the log). */
    @SuppressWarnings("unchecked")
    private static <T> T value(String name, T or) {
        if (unread) return or;
        try {
            Method m = GETTERS.get(name);
            if (m == null) GETTERS.put(name, m = Class.forName("com.lodestar.aileron.AileronConfig").getMethod(name));
            return (T) or.getClass().cast(m.invoke(null));
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            unread = true;
            EndOverhaul.LOGGER.warn("Aileron's config cannot be read ({}): a Void Drifter's glide uses its default numbers", name, e);
            return or;
        }
    }
}
