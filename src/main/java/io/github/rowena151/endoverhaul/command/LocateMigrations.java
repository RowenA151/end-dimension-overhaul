package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.config.MigrationConfig;
import io.github.rowena151.endoverhaul.migration.MigrationMap;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** {@code /endoverhaul locate migration}: the nearest flyway each way and the nearest round, worked out off the server thread. */
final class LocateMigrations {
    private LocateMigrations() {}

    static int run(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        var end = Locate.level(src, LocateStructures.Dim.END);
        if (!MigrationConfig.on()) {
            src.sendFailure(Component.literal("Migration routes are off (migration.enabled)"));
            return 0;
        }
        BlockPos from = Locate.originIn(src, LocateStructures.Dim.END);
        MigrationMap map = Migrations.map(end);
        src.sendSuccess(() -> Component.literal("Looking for migration routes..."), false);
        CompletableFuture.supplyAsync(() -> find(map, from), Util.backgroundExecutor()).whenCompleteAsync((found, error) -> {
            if (error != null) {
                io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.error("Migration search failed", error);
                src.sendFailure(Component.literal("The search failed; see the log"));
                return;
            }
            src.sendSuccess(() -> Component.literal("Nearest migration routes in the End:").withStyle(net.minecraft.ChatFormatting.GOLD), false);
            for (Locate.Found f : found) src.sendSuccess(() -> Locate.line(from, f), false);
        }, end.getServer());
        return 1;
    }

    private static List<Locate.Found> find(MigrationMap map, BlockPos from) {
        List<Locate.Found> out = new ArrayList<>();
        int range = map.params().flywayCell();
        for (int axis = 0; axis < 5; axis++) {
            int which = axis;
            // A flyway bends, so the nearest by a rough look is not always nearest: plan the few that may be.
            (axis == 4 ? map.nearDeep(from.getX(), from.getZ(), range / 2) : map.near(from.getX(), from.getZ(), axis < 2 ? range : range / 2)).stream()
                    .filter(k -> switch (which) {
                        case 2 -> k.kind() == MigrationMap.Kind.ROUND;
                        case 3 -> k.kind() == MigrationMap.Kind.CLIMB;
                        case 4 -> k.kind() == MigrationMap.Kind.UNDERTOW;
                        default -> k.kind() == MigrationMap.Kind.FLYWAY && k.axis() == which;
                    })
                    .sorted(Comparator.comparingDouble(k -> map.rough(k, from.getX(), from.getZ()))).limit(axis < 2 ? 3 : 12)
                    .map(k -> found(map, k, from)).filter(java.util.Objects::nonNull).min(Comparator.comparingDouble(Locate.Found::distance)).ifPresent(out::add);
        }
        return out;
    }

    private static Locate.Found found(MigrationMap map, MigrationMap.Key k, BlockPos from) {
        MigrationRoute r = map.plan(k);
        if (r == null) return null;
        double[] at = r.point(r.near(from.getX(), from.getY(), from.getZ()).along());
        BlockPos pos = BlockPos.containing(at[0], at[1], at[2]);
        int way = map.direction(k.axis(), k.line());
        String name = switch (k.kind()) {
            case ROUND -> "Moonfish round";
            case CLIMB -> "Skylance climb, up to a flyway";
            case UNDERTOW -> "Gloamfish undertow, in the deep void";
            case FLYWAY -> "Skyray flyway, running " + (k.axis() == 0 ? way > 0 ? "east" : "west" : way > 0 ? "south" : "north");
        };
        return new Locate.Found(name, (int) r.length() + (k.kind().closed() ? " blocks round" : " blocks to its next waypoint"), null, pos, true,
                Math.sqrt(pos.distSqr(from)), "/execute in minecraft:the_end run tp @s " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
    }
}
