package io.github.rowena151.endoverhaul.life;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.rowena151.endoverhaul.registry.ModLife;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** {@code /endoverhaul life}: this chunk's applied life and catch-up, and the level's catch-up stats; {@code recheck} checks every loaded chunk now. */
public final class LifeCatchupCommand {
    private LifeCatchupCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("life")
                .executes(c -> {
                    CommandSourceStack src = c.getSource();
                    ServerLevel level = src.getLevel();
                    BlockPos at = BlockPos.containing(src.getPosition());
                    ChunkPos cp = new ChunkPos(at);
                    ChunkLife d = level.getChunkAt(at).getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
                    long[] s = LifeCatchup.stats(level);
                    String here = d == null ? "never checked (shows what world gen laid)"
                            : String.format("shows %s (live life here %.2f)%s%s", Long.toHexString(d.shown()),
                                    level.dimension() == net.minecraft.world.level.Level.END ? LifeEnv.END.life(level, at) : 0.0,
                                    d.catchingUp() ? String.format(", catching up to %s: %d/256 columns", Long.toHexString(d.target()), d.progress()) : "",
                                    d.redoAt() >= 0 ? ", due again at " + d.redoAt() : "");
                    String text = String.format("Chunk %d, %d: %s%nCatch-up: %d jobs, %d checks queued, %d chunks watched; last tick %.3f ms (%d blocks changed, %d read), worst %.3f ms / %d blocks; %d changed, %d checks in all",
                            cp.x, cp.z, here, s[0], s[1], s[2], s[3] / 1e6, s[5], s[7], s[4] / 1e6, s[6], s[8], s[9]);
                    src.sendSuccess(() -> Component.literal(text), false);
                    return 1;
                })
                .then(Commands.literal("pace").then(Commands.argument("scale", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0, 100)).executes(c -> {
                    double scale = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "scale");
                    LifeCatchup.setPaceScale(scale);
                    c.getSource().sendSuccess(() -> Component.literal("Catch-up paces x" + scale + " until the server stops"), true);
                    return 1;
                })))
                .then(Commands.literal("recheck").executes(c -> {
                    LifeCatchup.recheckAll(c.getSource().getLevel());
                    c.getSource().sendSuccess(() -> Component.literal("Every loaded chunk checks its life again"), true);
                    return 1;
                }));
    }
}
