package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.GroveSproutBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Dev-only stops for the visual pass (T22b): a showroom of the mod's newer blocks, plants and creatures on decks in
 * the End's sky beside the arrival island (End light, End sky),. Run with
 * {@code scripts/tour.sh vp} (or a narrower prefix such as {@code vp-trees}).
 */
final class VisualPassTour {
    @FunctionalInterface
    interface Sink {
        void add(String name, List<String> commands, int waitTicks, Runnable action);
    }

    private VisualPassTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, int ax, int az, Sink sink) {
        int bx = ax + 70, by = 150, bz = az + 70;
        ServerLevel end = server.getLevel(Level.END);
        String setup = "gamemode spectator @s";
        // --- Ground blocks: a 3x3 patch of each, then each stone set's stairs, slab and wall standing in front.
        sink.add("vp-go", List.of("gamerule sendCommandFeedback false", setup, "effect clear @s", "time set noon", tp(bx + 24.5, by + 9, bz - 8.5, 0, 35)), 200,
                () -> gui(false));
        String[] ground = {"chorus_loam", "pebbled_loam", "crusted_end_stone", "minecraft:end_stone", "breath_moss", "void_slate", "cobbled_void_slate",
                "polished_void_slate", "void_slate_bricks", "void_slate_tiles", "scorched_end_stone", "scorched_end_stone_bricks"};
        List<String> g = new ArrayList<>();
        g.add(END + "fill " + (bx - 3) + " " + (by - 1) + " " + (bz - 6) + " " + (bx + 50) + " " + (by - 1) + " " + (bz + 13) + " minecraft:end_stone");
        g.add(END + "fill " + (bx - 3) + " " + by + " " + (bz - 6) + " " + (bx + 50) + " " + (by + 12) + " " + (bz + 13) + " minecraft:air");
        for (int i = 0; i < ground.length; i++)
            g.add(END + "fill " + (bx + i * 4) + " " + (by - 1) + " " + bz + " " + (bx + i * 4 + 2) + " " + (by - 1) + " " + (bz + 2) + " " + id(ground[i]));
        g.add(END + "fill " + (bx + 16) + " " + by + " " + (bz + 1) + " " + (bx + 18) + " " + by + " " + (bz + 1) + " endoverhaul:breath_moss_carpet");
        String[] sets = {"cobbled_void_slate", "polished_void_slate", "void_slate_brick", "void_slate_tile", "scorched_end_stone_brick",
                "chorus_litter_brick", "stable_chorus_litter_brick", "unstable_chorus_litter_brick"};
        for (int i = 0; i < sets.length; i++) {
            int x = bx + 2 + i * 5;
            g.add(END + "setblock " + x + " " + by + " " + (bz - 3) + " endoverhaul:" + sets[i] + "_stairs[facing=south]");
            g.add(END + "setblock " + (x + 1) + " " + by + " " + (bz - 3) + " endoverhaul:" + sets[i] + "_slab");
            g.add(END + "fill " + (x + 2) + " " + by + " " + (bz - 3) + " " + (x + 2) + " " + (by + 1) + " " + (bz - 3) + " endoverhaul:" + sets[i] + "_wall");
        }
        // The gradient as worldgen lays it (End Stone, Crusted, Pebbled, Loam, Moss), dithered at each band's edge.
        String[] bands = {"minecraft:end_stone", "endoverhaul:crusted_end_stone", "endoverhaul:pebbled_loam", "endoverhaul:chorus_loam", "endoverhaul:breath_moss"};
        RandomSource r = RandomSource.create(22);
        for (int x = 0; x < 45; x++)
            for (int z = 0; z < 6; z++) {
                double t = x / 9.0 + (r.nextDouble() - 0.5) * 1.2;
                int b = Math.max(0, Math.min(bands.length - 1, (int) Math.floor(t)));
                g.add(END + "setblock " + (bx + x) + " " + (by - 1) + " " + (bz + 6 + z) + " " + bands[b]);
            }
        g.add(tp(bx + 24.5, by + 9, bz - 8.5, 0, 35));
        sink.add("vp-ground", g, 80, null);
        for (int i = 0; i < 4; i++)
            sink.add("vp-ground-close-" + (i + 1), List.of(tp(bx + 5.5 + i * 12, by + 5, bz - 5.5, 0, 45)), 30, null);
        sink.add("vp-ground-stairs", List.of(tp(bx + 12.5, by + 2.2, bz - 9.5, 0, 12)), 30, null);
        sink.add("vp-ground-stairs-2", List.of(tp(bx + 32.5, by + 2.2, bz - 9.5, 0, 12)), 30, null);
        sink.add("vp-ground-gradient", List.of(tp(bx + 22.5, by + 5, bz + 2.5, 0, 50)), 40, null);

        // --- A real Grove's edge (T22d): on the spawn domain, where the land crosses the soil bands. A spot on a ray in from
        // the Grove's edge where the island field has land for 60 blocks either side of a band's border, seen from above
        // on the outside, looking inward: End Stone to Crusted, Crusted to Pebbled, Pebbled to Loam.
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
        var spawn = l.cluster(0, 0);
        int e = l.settings().endScale();
        double ramp = EndOverhaulConfig.groveSoilRamp(), edgeR = (spawn.domainRadius() - EndOverhaulConfig.biomeMargin()) * (double) e;
        double[] borders = {0.25, 0.6, 1.0}; // into the patch ramp: thin, half, full cover
        String[] borderNames = {"thin", "half", "full"};
        for (int bi = 0; bi < borders.length; bi++) {
            int[] at = null;
            // Land (the island field's height over 20) for 48 blocks either side of the border, else 24 over 0.
            for (int[] want : new int[][] {{48, 20}, {24, 0}})
                for (int a = 0; a < 180 && at == null; a++) {
                    double ang = a * Math.PI * 2 / 180 + 0.05;
                    double ux = Math.cos(ang), uz = Math.sin(ang);
                    for (double rr = edgeR; rr > edgeR - ramp * 1.2 && at == null; rr -= 8) {
                        int x = spawn.centerX() * e + (int) (ux * rr), z = spawn.centerZ() * e + (int) (uz * rr);
                        double in = io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.inside(l, x, z) / ramp;
                        if (Math.abs(in - borders[bi]) > 0.01) continue;
                        boolean land = true;
                        for (int d = -want[0]; d <= want[0] && land; d += 8)
                            land = io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x + (int) (ux * d), z + (int) (uz * d)) > want[1];
                        if (land) at = new int[] {x, z, (int) Math.round(Math.toDegrees(Math.atan2(ux, -uz)))};
                    }
                }
            EndOverhaul.LOGGER.info("TOUR vp grove edge {}: {}", borderNames[bi], at == null ? "none" : at[0] + "," + at[1]);
            if (at == null) continue;
            // Back out along the ray 45 blocks and up 30, looking inward and down at the border.
            // Minecraft faces (-sin yaw, cos yaw): the camera stands outward of the border, back along the ray.
            double yaw = at[2], rad = Math.toRadians(yaw);
            double cx2 = at[0] + Math.sin(rad) * 45, cz2 = at[1] - Math.cos(rad) * 45;
            sink.add("vp-grove-edge-" + borderNames[bi] + "-go", List.of(setup, "time set noon", END + "tp @s " + cx2 + " 140 " + cz2), 160, null);
            sink.add("vp-grove-edge-" + borderNames[bi], List.of("execute in minecraft:the_end positioned " + at[0] + " 0 " + at[1] + " positioned over motion_blocking run tp @s "
                    + cx2 + " ~30 " + cz2 + " " + yaw + " 30"), 120, null);
        }

        // --- Blocks: Breath Gel, a powered Lift Pad, Mote Light, Brewer's Cage with a Brewer, Scale Piles, the vaults,
        // a Pith Joint with chorus on it and Driftvine below, and the three litter palettes.
        int kz = bz + 22;
        List<String> k = new ArrayList<>();
        k.add(END + "fill " + (bx - 3) + " " + (by - 1) + " " + (kz - 6) + " " + (bx + 50) + " " + (by - 1) + " " + (kz + 8) + " minecraft:end_stone");
        k.add(END + "fill " + (bx - 3) + " " + by + " " + (kz - 6) + " " + (bx + 50) + " " + (by + 12) + " " + (kz + 8) + " minecraft:air");
        k.add(END + "fill " + bx + " " + by + " " + kz + " " + (bx + 1) + " " + (by + 1) + " " + (kz + 1) + " endoverhaul:breath_gel_block");
        k.add(END + "setblock " + (bx + 4) + " " + (by - 1) + " " + kz + " endoverhaul:lift_pad[powered=true]{StoredXp:1000}");
        k.add(END + "setblock " + (bx + 7) + " " + by + " " + kz + " endoverhaul:mote_light");
        k.add(END + "setblock " + (bx + 10) + " " + by + " " + kz + " endoverhaul:brewer_cage");
        k.add(END + "summon endoverhaul:end_brewer " + (bx + 10.5) + " " + by + " " + (kz + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}");
        for (int i = 1; i <= 3; i++) k.add(END + "setblock " + (bx + 12 + i) + " " + by + " " + kz + " endoverhaul:scale_pile[layers=" + i + "]");
        String[] vaults = {"guarded_vault", "top_vault", "cracked_vault", "eyrie_vault", "ruin_vault"};
        for (int i = 0; i < vaults.length; i++) k.add(END + "setblock " + (bx + 18 + i * 2) + " " + by + " " + kz + " endoverhaul:" + vaults[i] + "[facing=north]");
        k.add(END + "setblock " + (bx + 28) + " " + by + " " + kz + " endoverhaul:wyrm_egg");
        // Pith arch: a post, a beam, a joint at its end with chorus on top and Driftvine hanging under it.
        int px = bx + 31;
        k.add(END + "fill " + px + " " + by + " " + kz + " " + px + " " + (by + 3) + " " + kz + " endoverhaul:chorus_pith[axis=y]");
        k.add(END + "fill " + (px + 1) + " " + (by + 3) + " " + kz + " " + (px + 3) + " " + (by + 3) + " " + kz + " endoverhaul:chorus_pith[axis=x]");
        k.add(END + "setblock " + (px + 4) + " " + (by + 3) + " " + kz + " endoverhaul:pith_joint");
        k.add(END + "setblock " + (px + 4) + " " + (by + 4) + " " + kz + " minecraft:chorus_flower[age=5]");
        k.add(END + "setblock " + (px + 4) + " " + (by + 2) + " " + kz + " endoverhaul:driftvine_plant[berries=true]");
        k.add(END + "setblock " + (px + 4) + " " + (by + 1) + " " + kz + " endoverhaul:driftvine_plant[berries=false]");
        k.add(END + "setblock " + (px + 4) + " " + by + " " + kz + " endoverhaul:driftvine[age=25]");
        k.add(END + "setblock " + (px + 2) + " " + (by + 2) + " " + kz + " endoverhaul:driftvine[age=25]");
        k.add(END + "setblock " + px + " " + (by + 4) + " " + kz + " endoverhaul:pith_joint");
        k.add(END + "setblock " + px + " " + (by + 5) + " " + kz + " endoverhaul:stabilised_chorus_flower");
        // Litter palettes: litter, block, bricks for each type, front row of the deck.
        String[] types = {"", "stable_", "unstable_"};
        for (int i = 0; i < 3; i++) {
            int x = bx + 38 + i * 4;
            k.add(END + "fill " + x + " " + by + " " + (kz + 2) + " " + (x + 2) + " " + by + " " + (kz + 2) + " endoverhaul:" + types[i] + "chorus_litter");
            k.add(END + "setblock " + x + " " + by + " " + kz + " endoverhaul:" + types[i] + "chorus_litter_block");
            k.add(END + "setblock " + (x + 1) + " " + by + " " + kz + " endoverhaul:" + types[i] + "chorus_litter_bricks");
            k.add(END + "setblock " + (x + 1) + " " + (by + 1) + " " + kz + " endoverhaul:" + types[i] + "chorus_litter_bricks");
            k.add(END + "setblock " + (x + 2) + " " + by + " " + kz + " endoverhaul:" + types[i] + "chorus_litter_block");
        }
        k.add(tp(bx + 22.5, by + 6, kz - 12.5, 0, 22));
        sink.add("vp-blocks", k, 100, null);
        sink.add("vp-blocks-left", List.of(tp(bx + 6.5, by + 2.6, kz - 5.5, 0, 18)), 40, null);
        sink.add("vp-blocks-vaults", List.of(tp(bx + 23.5, by + 2.4, kz - 5.5, 0, 12)), 40, null);
        sink.add("vp-blocks-pith", List.of(tp(bx + 33.5, by + 3.0, kz - 5.5, 0, 5)), 40, null);
        sink.add("vp-blocks-litter", List.of(tp(bx + 43.5, by + 3.0, kz - 4.5, 0, 30)), 40, null);
        sink.add("vp-blocks-lift", List.of(tp(bx + 4.5, by + 3, kz - 7.5, 0, -25)), 40, null);
        sink.add("vp-blocks-dark", List.of("time set midnight", tp(bx + 22.5, by + 6, kz - 12.5, 0, 22)), 40, null);

        // --- The five vaults side by side (visual pass, vaults): resting (sealed / inactive), open or active, and the two
        // keyed vaults ejecting, seen from 3, 10 and 25 blocks. Ticks are frozen so no vault's own logic flips the state
        // that was set (vanilla vaults go inactive without a player in range; guarded ones unseal with no shulkers).
        int vz = bz + 110;
        String[] rest = {"guarded_vault[facing=north,sealed=true]", "top_vault[facing=north,sealed=true]", "cracked_vault[facing=north]",
                "eyrie_vault[facing=north,vault_state=inactive]", "ruin_vault[facing=north,vault_state=inactive]"};
        String[] open = {"guarded_vault[facing=north,sealed=false]", "top_vault[facing=north,sealed=false]", "cracked_vault[facing=north]",
                "eyrie_vault[facing=north,vault_state=active]", "ruin_vault[facing=north,vault_state=active]"};
        String[] eject = {"eyrie_vault[facing=north,vault_state=ejecting]", "ruin_vault[facing=north,vault_state=ejecting]"};
        List<String> v = new ArrayList<>();
        v.add("tick unfreeze");
        v.add(END + "fill " + (bx - 4) + " " + (by - 1) + " " + (vz - 32) + " " + (bx + 56) + " " + (by - 1) + " " + (vz + 6) + " minecraft:end_stone");
        v.add(END + "fill " + (bx - 4) + " " + by + " " + (vz - 32) + " " + (bx + 56) + " " + (by + 10) + " " + (vz + 6) + " minecraft:air");
        // Facing south, +x is on the left: each row runs left to right from higher x. Resting at the right of the deck's
        // middle, open/active left of it, the two ejecting at the far left.
        for (int i = 0; i < 5; i++) {
            v.add(END + "setblock " + (bx + 42 - i * 2) + " " + by + " " + vz + " endoverhaul:" + rest[i]);
            v.add(END + "setblock " + (bx + 26 - i * 2) + " " + by + " " + vz + " endoverhaul:" + open[i]);
        }
        for (int i = 0; i < 2; i++) v.add(END + "setblock " + (bx + 12 - i * 2) + " " + by + " " + vz + " endoverhaul:" + eject[i]);
        v.add("tick freeze");
        sink.add("vp-vaults-go", List.of(setup, "time set noon", tp(bx + 26.5, by + 6, vz - 24.5, 0, 12)), 160, () -> gui(false));
        sink.add("vp-vaults-deck", v, 40, null);
        sink.add("vp-vaults-25", List.of(tp(bx + 26.5, by + 6, vz - 24.5, 0, 12)), 40, null);
        sink.add("vp-vaults-rest-10", List.of(tp(bx + 38.5, by + 2.5, vz - 9.5, 0, 14)), 40, null);
        sink.add("vp-vaults-rest-3a", List.of(tp(bx + 40.5, by + 0.6, vz - 2.5, 0, 20)), 30, null);
        sink.add("vp-vaults-rest-3b", List.of(tp(bx + 36.5, by + 0.6, vz - 2.5, 0, 20)), 30, null);
        sink.add("vp-vaults-open-10", List.of(tp(bx + 22.5, by + 2.5, vz - 9.5, 0, 14)), 40, null);
        sink.add("vp-vaults-open-3a", List.of(tp(bx + 24.5, by + 0.6, vz - 2.5, 0, 20)), 30, null);
        sink.add("vp-vaults-open-3b", List.of(tp(bx + 20.5, by + 0.6, vz - 2.5, 0, 20)), 30, null);
        sink.add("vp-vaults-eject-3", List.of(tp(bx + 11.5, by + 0.6, vz - 2.5, 0, 20)), 30, null);
        sink.add("vp-vaults-angle", List.of(tp(bx + 32.5, by + 2.0, vz - 3.5, -50, 22)), 30, null);
        // 2026-12-18: the Guarded and Top Vaults where they stand, on purpur (a Domain City), from 25 blocks and from 12.
        sink.add("vp-vaults-purpur-25", List.of(END + "fill " + (bx - 4) + " " + (by - 1) + " " + (vz - 32) + " " + (bx + 56) + " " + (by - 1) + " " + (vz + 6)
                + " minecraft:purpur_block", tp(bx + 26.5, by + 6, vz - 24.5, 0, 12)), 40, null);
        sink.add("vp-vaults-purpur-12", List.of(tp(bx + 32.5, by + 3, vz - 12.5, 0, 12)), 30, null);
        sink.add("vp-vaults-end", List.of("tick unfreeze"), 5, null);

        // --- Chain Posts (2026-12-17 redesign): three on an End Stone deck, seen still from 3 and 12 blocks, then stirred by
        // a player walking up (creative, not spectator: spectators don't stir them).
        int pz = bz + 170;
        List<String> cp = new ArrayList<>();
        cp.add(END + "fill " + (bx - 4) + " " + (by - 1) + " " + (pz - 20) + " " + (bx + 24) + " " + (by - 1) + " " + (pz + 8) + " minecraft:end_stone");
        cp.add(END + "fill " + (bx - 4) + " " + by + " " + (pz - 20) + " " + (bx + 24) + " " + (by + 8) + " " + (pz + 8) + " minecraft:air");
        cp.add(END + "fill " + (bx + 4) + " " + (by - 1) + " " + (pz - 2) + " " + (bx + 16) + " " + (by - 1) + " " + (pz + 3) + " endoverhaul:breath_moss");
        for (int i = 0; i < 3; i++) cp.add(END + "setblock " + (bx + 6 + i * 4) + " " + by + " " + pz + " endoverhaul:chain_post");
        sink.add("vp-chainpost-go", List.of(setup, tp(bx + 10.5, by + 4, pz - 12.5, 0, 14)), 160, () -> gui(false));
        sink.add("vp-chainpost-deck", cp, 40, null);
        sink.add("vp-chainpost-12", List.of(tp(bx + 10.5, by + 4, pz - 12.5, 0, 14)), 30, null);
        sink.add("vp-chainpost-3", List.of(tp(bx + 8.5, by + 2.2, pz - 2.6, 25, 24)), 30, null);
        sink.add("vp-chainpost-3b", List.of(), 12, null);
        sink.add("vp-chainpost-side", List.of(tp(bx + 3.2, by + 1.4, pz + 0.5, -90, 10)), 30, null);
        sink.add("vp-chainpost-stir", List.of("gamemode creative @s", "effect give @s minecraft:invisibility 60 0 true",
                tp(bx + 10.5, by, pz - 2.2, 0, 30)), 60, null);
        sink.add("vp-chainpost-stir-b", List.of(), 20, null);
        sink.add("vp-chainpost-end", List.of(setup), 5, null);

        // --- Trees: both pith-tree shapes for each chorus type, and a sprout-grown chorus plant of each type between them.
        int tz = bz + 60, ty = by - 30;
        List<String> t = new ArrayList<>();
        t.add("time set noon");
        t.add(END + "fill " + (bx - 6) + " " + (ty - 2) + " " + (tz - 10) + " " + (bx + 100) + " " + (ty - 2) + " " + (tz + 10) + " minecraft:end_stone");
        t.add(END + "fill " + (bx - 6) + " " + (ty - 1) + " " + (tz - 10) + " " + (bx + 100) + " " + (ty - 1) + " " + (tz + 10) + " endoverhaul:breath_moss");
        sink.add("vp-trees-go", List.of(tp(bx + 47.5, ty + 16, tz - 78.5, 0, -2)), 160, null);
        sink.add("vp-trees-deck", t, 20, null);
        sink.add("vp-trees", List.of(tp(bx + 47.5, ty + 16, tz - 78.5, 0, -2)), 120, () -> {
            RandomSource tr = RandomSource.create(1226);
            int i = 0;
            for (ChorusType type : ChorusType.values())
                for (ChorusTreeFeature.Shape shape : ChorusTreeFeature.Shape.values()) {
                    BlockPos base = new BlockPos(bx + i * 18, ty, tz);
                    boolean ok = ChorusTreeFeature.grow(end, base, tr, type, shape, true);
                    EndOverhaul.LOGGER.info("TOUR vp tree {} {} at {}: {}", type, shape, base, ok);
                    i++;
                }
            for (int j = 0; j < 3; j++) {
                ChorusType type = ChorusType.values()[j];
                BlockPos at = new BlockPos(bx + 9 + j * 36, ty, tz - 6);
                end.setBlock(at, type.sprout().defaultBlockState(), 3);
                if (type.sprout() instanceof GroveSproutBlock sprout) sprout.grow(end, at, tr);
            }
        });
        for (int j = 0; j < 3; j++) {
            int x0 = bx + j * 36;
            sink.add("vp-trees-" + ChorusType.values()[j].id(), List.of(tp(x0 + 9.5, ty + 12, tz - 40.5, 0, -6)), 50, null);
        }
        sink.add("vp-trees-vine", List.of(tp(bx + 0.5, ty + 5, tz - 14.5, 0, 0)), 40, null);
        sink.add("vp-trees-fork", List.of(tp(bx + 18.5, ty + 9, tz - 24.5, 0, -8)), 40, null);

        // --- Creatures: Puffwisps (one held, one free), a saddled large Drifter and Vaulter, Tear Frogs, Grazer variants,
        // a curled Wyrm, and Chorus Crawlers with AI on round a chorus plant and a crafted hive.
        int mzz = bz - 40, my = by;
        String sum = END + "summon endoverhaul:";
        String still = ",PersistenceRequired:1b,NoAI:1b}";
        List<String> m = new ArrayList<>();
        m.add("time set noon");
        // A rerun on a kept world: clear the last run's creatures and dropped items first.
        m.add("execute in minecraft:the_end positioned " + (bx + 20) + " " + my + " " + mzz + " run kill @e[type=!minecraft:player,distance=..60]");
        m.add(END + "fill " + (bx - 3) + " " + (my - 1) + " " + (mzz - 8) + " " + (bx + 44) + " " + (my - 1) + " " + (mzz + 8) + " minecraft:end_stone");
        m.add(END + "fill " + (bx - 3) + " " + my + " " + (mzz - 8) + " " + (bx + 44) + " " + (my + 12) + " " + (mzz + 8) + " minecraft:air");
        m.add(sum + "puffwisp " + (bx + 1.5) + " " + (my + 2.5) + " " + (mzz + 0.5) + " {Rotation:[180f,0f]" + still);
        m.add(sum + "puffwisp " + (bx + 4.5) + " " + (my + 3.5) + " " + (mzz + 2.5) + " {PersistenceRequired:1b}");
        m.add(sum + "void_drifter " + (bx + 9.5) + " " + (my + 1) + " " + (mzz + 0.5) + " {Large:1b,ChorusSaddle:1b,Rotation:[150f,0f]" + still);
        m.add(sum + "vaulter " + (bx + 16.5) + " " + my + " " + (mzz + 0.5) + " {ChorusSaddle:1b,Rotation:[120f,0f]" + still);
        String[] frogs = {"violet", "teal", "pale"};
        for (int i = 0; i < 3; i++) m.add(sum + "tear_frog " + (bx + 20.5 + i * 1.5) + " " + my + " " + (mzz - 2.5) + " {colour:\"" + frogs[i] + "\",Rotation:[180f,0f]" + still);
        String[] grazers = {"violet", "lavender", "rose_gold"};
        for (int i = 0; i < 3; i++) m.add(sum + "breath_grazer " + (bx + 26.5 + i * 3) + " " + (my + 1) + " " + (mzz + 1.5) + " {Variant:\"" + grazers[i] + "\",Rotation:[180f,0f]" + still);
        // A hollow in a little stone mound for the Wyrm to curl in.
        int wx = bx + 38, wz = mzz;
        m.add(END + "fill " + (wx - 1) + " " + my + " " + (wz - 1) + " " + (wx + 1) + " " + my + " " + (wz + 1) + " minecraft:end_stone");
        m.add(END + "setblock " + wx + " " + my + " " + wz + " minecraft:air");
        m.add(END + "setblock " + wx + " " + my + " " + (wz - 1) + " minecraft:air");
        m.add(sum + "wyrm " + (wx + 0.5) + " " + my + " " + (wz + 0.5) + " {Nook:" + new BlockPos(wx, my, wz).asLong() + "L,RestTicks:99999" + still);
        // A second Wyrm curled on open ground, to see the curl from the side.
        m.add(sum + "wyrm " + (wx + 0.5) + " " + my + " " + (wz + 5.5) + " {Nook:" + new BlockPos(wx, my, wz + 5).asLong() + "L,RestTicks:99999" + still);
        // Crawlers' plant and hive (the crawlers come in the action, after the blocks).
        int cx = bx + 42, cz = mzz - 4;
        m.add(END + "fill " + cx + " " + my + " " + cz + " " + cx + " " + (my + 2) + " " + cz + " minecraft:chorus_plant");
        m.add(END + "setblock " + cx + " " + (my + 3) + " " + cz + " minecraft:chorus_flower[age=5]");
        m.add(END + "setblock " + (cx + 1) + " " + (my + 1) + " " + cz + " minecraft:chorus_plant");
        m.add(END + "setblock " + (cx + 1) + " " + (my + 2) + " " + cz + " minecraft:chorus_flower[age=5]");
        m.add(END + "setblock " + (cx - 2) + " " + my + " " + (cz - 2) + " endoverhaul:chorus_hive");
        m.add(tp(bx + 20.5, my + 5, mzz - 14.5, 0, 15));
        sink.add("vp-mobs-go", List.of(setup, tp(bx + 20.5, my + 5, mzz - 14.5, 0, 15)), 160, null);
        sink.add("vp-mobs", m, 100, null);
        sink.add("vp-mobs-crawlers-spawn", List.of(), 40, () -> {
            BlockPos hive = new BlockPos(cx - 2, my, cz - 2), plant = new BlockPos(cx, my + 1, cz);
            for (int y = my; y <= my + 2; y++) {
                BlockPos p = new BlockPos(cx, y, cz);
                end.setBlock(p, net.minecraft.world.level.block.ChorusPlantBlock.getStateWithConnections(end, p, Blocks.CHORUS_PLANT.defaultBlockState()), 2);
            }
            BlockPos side = new BlockPos(cx + 1, my + 1, cz);
            end.setBlock(side, net.minecraft.world.level.block.ChorusPlantBlock.getStateWithConnections(end, side, Blocks.CHORUS_PLANT.defaultBlockState()), 2);
            List<ChorusCrawler> crawlers = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                ChorusCrawler c = ModCrawlers.CHORUS_CRAWLER.get().create(end);
                c.moveTo(cx - 1.5 + i, my, cz - 1.5, 180, 0);
                c.setPersistenceRequired();
                c.setHive(hive, true);
                end.addFreshEntity(c);
                crawlers.add(c);
            }
            // Feed the hive up to a weave, so one of them weaves while the others chew.
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToStabilise(); i++) crawlers.get(0).feed(end, plant);
            crawlers.get(0).emptyLoad();
        });
        sink.add("vp-mobs-wide", List.of(tp(bx + 20.5, my + 5, mzz - 14.5, 0, 15)), 20, null);
        sink.add("vp-mobs-puff", List.of(tp(bx + 2.5, my + 3, mzz - 4.5, 0, 5)), 40, null);
        sink.add("vp-mobs-drifter", List.of(tp(bx + 9.5, my + 4, mzz - 8.5, 0, 15)), 40, null);
        sink.add("vp-mobs-drifter-side", List.of(tp(bx + 3.0, my + 3, mzz + 0.5, -90, 15)), 40, null);
        sink.add("vp-mobs-vaulter", List.of(tp(bx + 16.5, my + 2.5, mzz - 5.0, 0, 15)), 40, null);
        sink.add("vp-mobs-frogs", List.of(tp(bx + 22.0, my + 1.6, mzz - 6.0, 0, 15)), 40, null);
        sink.add("vp-mobs-grazers", List.of(tp(bx + 29.5, my + 3, mzz - 6.0, 0, 12)), 40, null);
        sink.add("vp-mobs-wyrm", List.of(tp(wx + 0.5, my + 3.0, wz - 3.0, 0, 50)), 40, null);
        sink.add("vp-mobs-wyrm-side", List.of(tp(wx - 3.0, my + 1.2, wz + 5.5, -90, 15)), 40, null);
        // The open-ground curl up close: a three-quarter view and straight down on the ring.
        // (Chat feedback off from here on and a long wait, so the teleport lines have faded from the shots.)
        sink.add("vp-mobs-wyrm-close", List.of("gamerule sendCommandFeedback false", tp(wx + 1.9, my + 1.3, wz + 4.1, 45, 27)), 220, null);
        sink.add("vp-mobs-wyrm-top", List.of(tp(wx + 0.5, my + 2.3, wz + 5.5, 0, 90)), 40, null);
        sink.add("vp-mobs-crawlers", List.of(tp(cx - 0.5, my + 2.5, cz - 5.5, 0, 15)), 160, null);
        sink.add("vp-mobs-crawlers-2", List.of(), 200, null);
        sink.add("vp-mobs-crawlers-3", List.of(), 300, null);

        // --- Items and effect icons: a player stood on the deck with every mod effect, the compass in hand, a clump in
        // the off hand; then the inventory screen.
        List<String> h = new ArrayList<>(List.of("gamemode survival @s", "clear @s", "effect clear @s",
                "give @s endoverhaul:draconic_compass", "give @s endoverhaul:chorus_saddle", "give @s endoverhaul:breath_gel",
                "give @s endoverhaul:wyrm_scale", "give @s endoverhaul:driftberries", "give @s endoverhaul:scale_pile",
                "give @s endoverhaul:breath_gel_block", "give @s endoverhaul:bottled_void_mote", "give @s endoverhaul:lift_pad",
                "item replace entity @s weapon.offhand with endoverhaul:potion_clump[minecraft:potion_contents={potion:\"minecraft:swiftness\"}]"));
        for (String eff : new String[] {"floating", "unstable", "drifting", "weight", "pinned", "spatial_anchoring", "destabilised", "dimensional_phase"})
            h.add("effect give @s endoverhaul:" + eff + " infinite 0 false");
        h.add(tp(bx + 5.5, my, mzz - 5.5, 0, 10));
        sink.add("vp-hud", h, 80, () -> {
            gui(true);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().getToasts().clear()); // toasts cover the effect icons
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        });
        sink.add("vp-hud-back", List.of(), 30, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT)));
        sink.add("vp-hud-inventory", List.of(), 40, () -> Minecraft.getInstance().execute(() -> {
            var mc = Minecraft.getInstance();
            if (mc.player != null) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        }));
        sink.add("vp-hud-close", List.of(), 5, () -> Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().setScreen(null);
            Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            Minecraft.getInstance().options.hideGui = true;
        }));
        // Dropped items, so the 3D item models show.
        List<String> items = new ArrayList<>();
        String[] dropped = {"draconic_compass", "potion_clump[minecraft:potion_contents={potion:\"minecraft:swiftness\"}]", "chorus_saddle", "breath_gel",
                "wyrm_scale", "driftberries", "scale_pile", "pith_joint", "breath_gel_block"};
        for (int i = 0; i < dropped.length; i++)
            items.add(END + "summon minecraft:item " + (bx + 16.5 + i * 1.0) + " " + (my + 0.2) + " " + (mzz - 5.0)
                    + " {NoGravity:1b,PickupDelay:32767,Age:-32768,Item:{id:\"endoverhaul:" + dropped[i].replaceAll("\\[.*", "") + "\",count:1"
                    + (dropped[i].contains("[") ? ",components:{\"minecraft:potion_contents\":{potion:\"minecraft:swiftness\"}}" : "") + "}}");
        items.add("effect clear @s");
        items.add("clear @s");
        items.add(setup);
        items.add(tp(bx + 20.5, my + 1.0, mzz - 7.5, 0, 25));
        sink.add("vp-items", items, 60, null);

    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }

    private static String id(String s) {
        return s.contains(":") ? s : "endoverhaul:" + s;
    }

    private static String tp(double x, double y, double z, float yaw, float pitch) {
        return END + "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }
}
