package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.structure.CityUndercroftPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

/** {@code /endoverhaul locate undercroft}: the nearest End Cities with a trial hall under them; the button puts you at its foot. */
public final class LocateUndercrofts {
    private LocateUndercrofts() {}

    private static final int CITIES = 24, REACH = 10_000, SHOWN = 3;

    /** Asks the End Cities one at a time, nearest first, which of them have an undercroft. Lays those cities out; builds nothing. */
    private static final class Search {
        private final ServerLevel end;
        private final Holder<Structure> city;
        private final BlockPos from;
        private final int cities, wanted;
        private final LocateStructures.Search nearest;
        private final List<CityUndercroftPiece> found = new ArrayList<>();
        private List<LocateStructures.Hit> hits;
        private int asked;

        Search(ServerLevel end, BlockPos from, int cities, int wanted) {
            this.end = end;
            this.from = from;
            this.cities = cities;
            this.wanted = wanted;
            this.city = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(BuiltinStructures.END_CITY);
            this.nearest = new LocateStructures.Search(end, city, from, cities, REACH, new int[] {LocateStructures.LEGACY_CHECKS}, LocateStructures.LEGACY_RINGS);
        }

        boolean step(long deadline) {
            if (hits == null) {
                if (!nearest.step(deadline)) return false;
                hits = nearest.result();
            }
            while (asked < hits.size() && found.size() < wanted) {
                BlockPos at = hits.get(asked++).pos();
                var chunk = end.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
                var start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), city.value(), chunk);
                if (start != null && start.isValid())
                    for (var piece : start.getPieces()) if (piece instanceof CityUndercroftPiece u) found.add(u);
                if (System.nanoTime() > deadline) break;
            }
            return asked >= hits.size() || found.size() >= wanted;
        }

        double progress() {
            return hits == null ? nearest.progress() * 0.8 : 0.8 + 0.2 * asked / Math.max(1, hits.size());
        }
    }

    /** The undercrofts under the {@code cities} End Cities nearest {@code from}, nearest city first, all at once. */
    public static List<CityUndercroftPiece> near(ServerLevel end, BlockPos from, int cities) {
        Search s = new Search(end, from, cities, cities);
        s.step(Long.MAX_VALUE);
        return s.found;
    }

    static int run(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        BlockPos from = Locate.originIn(src, LocateStructures.Dim.END);
        Search s = new Search(Locate.level(src, LocateStructures.Dim.END), from, CITIES, SHOWN);
        LocateJobs.start(new LocateJobs.Job(src, "city undercrofts") {
            @Override
            protected boolean step(long deadline) {
                return s.step(deadline);
            }

            @Override
            protected double progress() {
                return s.progress();
            }

            @Override
            protected void report(boolean partial) {
                if (s.found.isEmpty()) {
                    src.sendFailure(Component.literal("No undercroft under the End Cities nearest you" + (partial ? " (the search ran out of time)" : "")));
                    return;
                }
                src.sendSuccess(() -> Component.literal("Nearest city undercrofts in the End:").withStyle(ChatFormatting.GOLD), false);
                for (CityUndercroftPiece u : s.found) {
                    BlockPos at = u.foot();
                    var f = new Locate.Found("City Undercroft", "Under the middle of the city's base floor", null, at, true,
                            LocateStructures.horizontal(from, at.getX(), at.getZ()), "/execute in minecraft:the_end run tp @s " + at.getX() + " " + at.getY() + " " + at.getZ());
                    src.sendSuccess(() -> Locate.line(from, f), false);
                }
            }
        });
        return 1;
    }
}
