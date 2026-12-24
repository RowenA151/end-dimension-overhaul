package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.dragon.RagwingNest;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.Homes;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** {@code scripts/tour.sh st-brood}: a Brood Heart in every state, and the nests of a Ragwing, two Veilwings and an Elder Wyrm with theirs. */
final class BroodTour {
    private BroodTour() {}

    private static final String END = "execute in minecraft:the_end anchored eyes run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        sink.add("st-brood-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s"),
                40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        ragwing:
        for (int i = 0; i < 25; i++)
            for (var w : l.cluster(i % 5 - 2, i / 5 - 2).wild()) {
                int x = w.centerX() * e, z = w.centerZ() * e;
                BlockPos heart = server.submit(() -> {
                    load(end, x, z, 3);
                    BlockPos nest = WildNest.lay(end, x, z);
                    if (nest != null) BigHomes.ragwing(end, w.key(), nest);
                    Homes.Home h = Homes.get(end).peek(Homes.ragwing(w.key()));
                    return h == null ? null : h.heart();
                }).join();
                if (heart == null) continue;
                look(sink, "rag", new BlockPos(x, heart.getY(), z), heart);
                break ragwing;
            }
        int n = 0;
        for (int i = -1; i <= 1 && n < 2; i++)
            for (int j = -1; j <= 1 && n < 2; j++) {
                int a = i, b = j, r = HomesConfig.veilwingNest() + RagwingNest.SPREAD;
                Homes.Home h = server.submit(() -> {
                    BlockPos nest = null;
                    for (int[] s : SkyHomes.islands(end, a, b)) {
                        load(end, s[0], s[2], (r >> 4) + 2);
                        nest = SkyHomes.layVeilwing(end, a, b);
                        if (nest != null) break;
                    }
                    return nest == null ? null : SkyHomes.veilwing(end, nest.getX(), nest.getZ());
                }).join();
                if (h == null || h.heart() == null) continue;
                look(sink, "veil" + ++n, h.nest(), h.heart());
                if (n < 2) continue;
                sink.add("st-brood-veil-home", List.of(tp(h.nest().getX() + 13, h.nest().getY() + 11, h.nest().getZ() + 10, h.nest().getX(), h.nest().getY() + 3, h.nest().getZ())), 200, () -> server.execute(() -> {
                    var d = ModSkyLife.SKY_DRAGON.get().create(end);
                    d.keepTo(h.nest().below(), SkyLayout.NEST);
                    d.moveTo(h.nest().getX() + 0.5, h.nest().getY(), h.nest().getZ() + 0.5, 30, 0);
                    end.addFreshEntity(d);
                    d.comeDown(end);
                }));
                sink.add("st-brood-veil-home-near", List.of(tp(h.nest().getX() - 7, h.nest().getY() + 13, h.nest().getZ() - 10, h.nest().getX(), h.nest().getY() + 1.5, h.nest().getZ())), 40, () -> server.execute(() -> {
                    for (var d : end.getEntities(ModSkyLife.SKY_DRAGON.get(), d -> true)) EndOverhaul.LOGGER.info("TOUR a Veilwing at {} {}, the nest at {}", d.position(), d.isInvisible(), h.nest());
                    Minecraft.getInstance().execute(() -> {
                        for (var d : Minecraft.getInstance().level.entitiesForRendering()) if (d.getType() == ModSkyLife.SKY_DRAGON.get()) EndOverhaul.LOGGER.info("TOUR drawn at {}", d.position());
                    });
                }));
            }
        var c = l.cluster(0, 0);
        int[] nest = SkyLayout.roost(l, SkyConfig.layout(), c).nest();
        BlockPos heart = server.submit(() -> {
            load(end, nest[0], nest[2], 2);
            return SkyHomes.layPerch(end, nest[0], nest[2]);
        }).join();
        if (heart != null) look(sink, "perch", new BlockPos(nest[0], nest[1] + 1, nest[2]), heart);
        // every state in a row, by the perch: no owner, waiting (between beats, in one), living (between, in one)
        int y = 440;
        List<String> row = new java.util.ArrayList<>();
        String[] states = {"owner=none,beat=false", "owner=waiting,beat=false", "owner=waiting,beat=true", "owner=living,beat=false", "owner=living,beat=true"};
        int cx = nest[0] + 40, cz = nest[2] + 40;
        row.add(END + "fill " + (cx - 2) + " " + y + " " + (cz - 2) + " " + (cx + 12) + " " + y + " " + (cz + 2) + " minecraft:end_stone_bricks");
        for (int i = 0; i < states.length; i++) row.add(END + "setblock " + (cx + i * 2) + " " + (y + 1) + " " + cz + " endoverhaul:brood_heart[" + states[i] + "]");
        row.add(END + "summon minecraft:item " + (cx + 10.5) + " " + (y + 1) + " " + (cz + 0.5) + " {NoGravity:1b,Item:{id:\"endoverhaul:brood_heart\",count:1}}");
        row.add(END + "tick freeze");
        row.add(tp(cx + 5, y + 3.2, cz + 6, cx + 5, y + 1.2, cz));
        sink.add("st-brood-row", row, 40, null);
        sink.add("st-brood-row-all", List.of(tp(cx + 5, y + 3.2, cz + 6, cx + 5, y + 1.2, cz)), 30, null);
        sink.add("st-brood-row-near", List.of(tp(cx + 7.6, y + 2.2, cz + 2.4, cx + 7.4, y + 1.4, cz + 0.5)), 30, null);
        sink.add("st-brood-row-end", List.of(END + "tick unfreeze"), 10, null);
    }

    /** A nest from three sides and its heart close by. */
    private static void look(VisualPassTour.Sink sink, String name, BlockPos nest, BlockPos heart) {
        double x = nest.getX() + 0.5, y = nest.getY(), z = nest.getZ() + 0.5, hx = heart.getX() + 0.5, hz = heart.getZ() + 0.5, d = Math.max(1, Math.hypot(hx - x, hz - z)), ux = (hx - x) / d, uz = (hz - z) / d;
        String p = "st-brood-" + name + "-";
        sink.add(p + "far", List.of(tp(x - ux * 24 + uz * 9, y + 11, z - uz * 24 - ux * 9, x, y + 1, z)), 260, null);
        sink.add(p + "in", List.of(tp(x - ux * 3, y + 2, z - uz * 3, hx, heart.getY() + 0.4, hz)), 60, null);
        sink.add(p + "near", List.of(tp(hx - ux * 2.2 + uz * 0.9, heart.getY() + 1.7, hz - uz * 2.2 - ux * 0.9, hx, heart.getY() + 0.4, hz)), 60, null);
    }

    private static void load(ServerLevel end, int x, int z, int r) {
        for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + (y - 1.62) + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
