package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.stray.StrayDoors;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** {@code /endoverhaul locate doorway}: the nearest caves that hold a stray doorway (docs/21), worked out off the server thread. */
public final class LocateDoorways {
    private LocateDoorways() {}

    static int run(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        var end = Locate.level(src, LocateStructures.Dim.END);
        if (!StrayHallConfig.on()) {
            src.sendFailure(Component.literal("Stray doorways are off (strayedHalls.enabled)"));
            return 0;
        }
        BlockPos from = Locate.originIn(src, LocateStructures.Dim.END);
        CaveSites sites = CaveBiomeDensity.sites(EndLattice.get(end.getServer()));
        int range = LocateConfig.doorwayRange(), shown = LocateConfig.defaultCount();
        src.sendSuccess(() -> Component.literal("Looking for stray doorways..."), false);
        CompletableFuture.supplyAsync(() -> find(sites, from, range, shown), Util.backgroundExecutor()).whenCompleteAsync((found, error) -> {
            if (error != null) {
                io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.error("Doorway search failed", error);
                src.sendFailure(Component.literal("The search failed; see the log"));
                return;
            }
            if (found.isEmpty()) {
                src.sendFailure(Component.literal("No cave within " + Locate.blocks(range) + " holds a stray doorway"));
                return;
            }
            src.sendSuccess(() -> Component.literal("Nearest stray doorways in the End:").withStyle(net.minecraft.ChatFormatting.GOLD), false);
            for (Place p : found) {
                BlockPos at = p.pos();
                Locate.Found f = new Locate.Found(p.site().kind().id().replace("endoverhaul:", "").replace('_', ' '), "A doorway into a Strayed Hall", null, at, true,
                        Math.sqrt(at.distSqr(from)), "/endoverhaul goto end pos " + p.before().getX() + " " + p.before().getY() + " " + p.before().getZ());
                src.sendSuccess(() -> Locate.line(from, f), false);
            }
        }, end.getServer());
        return 1;
    }

    /** A cave with a doorway, and the doorway. */
    public record Place(CaveSites.Site site, StrayDoors.Door door) {
        public BlockPos pos() {
            return door.about();
        }

        /** Two steps in front of it. */
        public BlockPos before() {
            return pos().relative(door.face(), 2);
        }
    }

    /** The nearest doorways within {@code range} blocks, nearest first. */
    public static List<Place> find(CaveSites sites, BlockPos from, int range, int most) {
        List<Place> out = new ArrayList<>();
        for (int k = 0; k < sites.kinds().size(); k++) {
            int cell = sites.kinds().get(k).cell(), n = range / cell + 1, cx = Math.floorDiv(from.getX(), cell), cz = Math.floorDiv(from.getZ(), cell);
            for (int i = cx - n; i <= cx + n; i++)
                for (int j = cz - n; j <= cz + n; j++) {
                    CaveSites.Site s = sites.site(k, i, j);
                    StrayDoors.Door d = s == null ? null : StrayDoors.of(s);
                    if (d != null && Math.hypot(d.x() - from.getX(), d.z() - from.getZ()) <= range) out.add(new Place(s, d));
                }
        }
        out.sort(Comparator.comparingDouble(p -> p.pos().distSqr(from)));
        return out.size() > most ? List.copyOf(out.subList(0, most)) : out;
    }
}
