package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

/**
 * Dev-only "seen" pass (2026-12-18): a first look in a real client at what had only passed tests. {@code seen-mobs}: the
 * five remade prey and Keeper companions posed in their clips on End decks, close up, and a Shellward and a Chainbound
 * Crawler fighting for real (charge, lash). {@code seen-dragon}: the wild dragon beside the Eyrie Dragon in its clips.
 * {@code seen-keeper}: the companions round a Keeper, staged and in a generated dungeon. {@code seen-hoard}: a Hoard
 * Crystal in an island core, the Steeped stages, and pouring XP by hand. {@code seen-peeled}: holding a Peeled's eyes.
 * {@code seen-sky}: the End's night sky by eye and through each glass. {@code seen-inst}: compass and clock in the End.
 * {@code seen-si}: Spyglass Improvements' Z zoom from a glass worn in Curios (with -PwithSpyglass -PwithCurios).
 * {@code seen-maybe-pinstone}: a generated Pinstone vein in the caves near the arrival, and a staged one in a cave wall
 * with an Enderman held beside it. {@code seen-maybe-first}: a Peeled stepping into a village's Void Well and the First
 * that steps out (docs/19).
 */
final class SeenTour {
    private SeenTour() {}

    /** anchored eyes: a /tp ... facing aims from the eyes, not the feet. */
    private static final String END = "execute in minecraft:the_end anchored eyes run ";
    /** A spectator's eyes are this far over where /tp puts it: aimed shots lower it by that much. */
    private static final double EYE = 1.62;
    private static final String NV = "effect give @s minecraft:night_vision infinite 0 true";

    static void stops(MinecraftServer server, int ax, int az, Cluster spawn, int e, String only, VisualPassTour.Sink sink) {
        // Decks in the End's sky well clear of the arrival island and of the other tours' decks.
        int bx = ax + 260, by = 160, bz = az - 260;
        if (want(only, "seen-mobs")) mobs(server, sink, bx, by, bz);
        if (want(only, "seen-dragon")) dragons(sink, bx, by - 40, bz + 120); // under the cloud deck
        if (want(only, "seen-keeper")) keeper(server, sink, bx + 120, by, bz);
        if (want(only, "seen-hoard")) hoard(server, sink, ax, az, bx + 120, by, bz + 60);
        if (want(only, "seen-peeled")) peeled(server, sink, bx + 200, by, bz);
        if (want(only, "seen-sky")) sky(server, sink, ax, az, spawn, e);
        if (want(only, "seen-inst")) instruments(sink, bx + 200, by, bz + 60);
        if (want(only, "seen-si")) spyglassImprovements(server, sink, ax / e, az / e);
        if (want(only, "seen-maybe-pinstone")) pinstone(server, sink, ax, az, bx + 280, by, bz);
        if (want(only, "seen-maybe-first")) firstFromPeeled(server, sink, bx + 280, by, bz + 60);
        sink.add("seen-end", List.of("gamemode spectator @s"), 2, () -> gui(true));
    }

    private static boolean want(String only, String prefix) {
        return only.startsWith(prefix) || prefix.startsWith(only);
    }

    // ---------------------------------------------------------------- mobs

    private static void mobs(MinecraftServer server, VisualPassTour.Sink sink, int x, int y, int z) {
        row(sink, "seen-mobs-scutter", "scutter", "", x, y, z, 1.4, 1.6,
                "idle", "idle_sniff", "walk", "run", "curl_in", "curled", "forage", "eat", "love");
        row(sink, "seen-mobs-shardmole", "shardmole", "", x, y, z + 10, 1.6, 1.8,
                "idle", "idle_sniff", "idle_scratch", "walk", "run", "dig_in", "burrowed", "dig_out");
        row(sink, "seen-mobs-moth", "chorus_moth", ",NoGravity:1b", x, y, z + 20, 1.4, 1.6,
                "fly", "drift", "hover", "rest", "rest_fan", "take_off", "startle", "dust_puff");
        row(sink, "seen-mobs-shellward", "shellward", "", x, y, z + 30, 2.4, 2.6,
                "dormant", "idle", "idle_peek", "walk", "run", "brace", "open_idle", "charge_hold", "fire", "bash");
        row(sink, "seen-mobs-chainbound", "chainbound_crawler", "", x, y, z + 40, 2.4, 2.6,
                "idle", "walk", "stalk", "lash_windup", "lash", "yank", "attack", "idle_groom");
        // For real: an awake Shellward and a Chainbound Crawler, each given a NoAI Zombie to fight (the Shellward charges
        // a Glare at range; the crawler rears and lashes its chain from 3-8 blocks). Frames a few ticks apart.
        int fz = z + 52;
        sink.add("seen-mobs-fight-go", List.of("gamemode spectator @s", "effect clear @s",
                END + "kill @e[type=endoverhaul:shellward,distance=..80,x=" + x + ",y=" + y + ",z=" + fz + "]",
                END + "fill " + (x - 4) + " " + y + " " + (fz - 6) + " " + (x + 16) + " " + y + " " + (fz + 6) + " minecraft:end_stone",
                END + "summon endoverhaul:shellward " + (x + 0.5) + " " + (y + 1) + " " + (fz - 2.5) + " {PersistenceRequired:1b,Awake:1b,Tags:[\"seenfight\"]}",
                END + "summon endoverhaul:chainbound_crawler " + (x + 0.5) + " " + (y + 1) + " " + (fz + 3.5) + " {PersistenceRequired:1b,Tags:[\"seenfight\"]}",
                END + "summon minecraft:zombie " + (x + 9.5) + " " + (y + 1) + " " + (fz - 2.5) + " {PersistenceRequired:1b,NoAI:1b,Invulnerable:1b,Tags:[\"seenprey\"],Rotation:[90f,0f]}",
                END + "summon minecraft:zombie " + (x + 6.5) + " " + (y + 1) + " " + (fz + 3.5) + " {PersistenceRequired:1b,NoAI:1b,Invulnerable:1b,Tags:[\"seenprey\"],Rotation:[90f,0f]}",
                END + "tp @s " + (x + 4.5) + " " + ((y + 3.2) - EYE) + " " + (fz - 9.5) + " facing " + (x + 3) + " " + (y + 1) + " " + (fz + 0.5)), 60, () -> gui(false));
        // The Shellward first (its target set now, the crawler's later), the camera following each.
        sink.add("seen-mobs-fight-aim", List.of(), 1, () -> aimFight(server, x, y, fz, "shellward"));
        String followWard = END + "execute at @e[type=endoverhaul:shellward,tag=seenfight,limit=1] run tp @p ~3.5 ~0.6 ~-3.5 facing entity @e[type=endoverhaul:shellward,tag=seenfight,limit=1] eyes";
        for (int f = 0; f < 14; f++) sink.add("seen-mobs-fight-ward-" + f, List.of(followWard), 4, null);
        sink.add("seen-mobs-fight-aim2", List.of(), 1, () -> aimFight(server, x, y, fz, "chainbound_crawler"));
        String followCrawler = END + "execute at @e[type=endoverhaul:chainbound_crawler,tag=seenfight,limit=1] run tp @p ~2 ~0.8 ~-4.5 facing entity @e[type=endoverhaul:chainbound_crawler,tag=seenfight,limit=1]";
        for (int f = 0; f < 20; f++) sink.add("seen-mobs-fight-crawler-" + f, List.of(followCrawler), 3, null);
        sink.add("seen-mobs-fight-end", List.of(END + "kill @e[tag=seenprey]", END + "kill @e[tag=seenfight]", END + "kill @e[type=item]", END + "kill @e[type=experience_orb]"), 5, () -> gui(true));
    }

    /** Gives the fighters of type {@code type} (by registry path) the NoAI Zombie nearest each as a target. */
    private static void aimFight(MinecraftServer server, int x, int y, int fz, String type) {
        ServerLevel end = server.getLevel(Level.END);
        AABB box = new AABB(x - 6, y, fz - 8, x + 18, y + 6, fz + 8);
        var prey = end.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, box, m -> m.getTags().contains("seenprey"));
        for (var m : end.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box, m -> m.getTags().contains("seenfight")
                && BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals(type))) {
            net.minecraft.world.entity.monster.Zombie best = null;
            for (var p : prey) if (best == null || p.distanceToSqr(m) < best.distanceToSqr(m)) best = p;
            m.setTarget(best);
        }
    }

    /**
     * A row of NoAI {@code type}s on an End Stone deck in the End's sky, each named {@code anim:<clip>} so it holds that
     * clip (Anims.tourPose), all facing west; a wide shot, one close-up of each from the side, and one from the front
     * and above. Names hidden.
     */
    private static void row(VisualPassTour.Sink sink, String stop, String type, String nbt, int x0, int y, int z, double gap, double cam, String... clips) {
        List<String> cmds = new ArrayList<>(List.of("gamemode spectator @s", "effect clear @s",
                END + "kill @e[type=endoverhaul:" + type + "]", END + "kill @e[type=item]", END + "kill @e[type=experience_orb]", END + "kill @e[type=endoverhaul:shellless_shulker]",
                END + "fill " + (x0 - 3) + " " + y + " " + (z - 3) + " " + (x0 + (int) Math.ceil(gap * clips.length) + 2) + " " + y + " " + (z + 3) + " minecraft:end_stone"));
        boolean flies = nbt.contains("NoGravity");
        for (int i = 0; i < clips.length; i++)
            cmds.add(END + "summon endoverhaul:" + type + " " + (x0 + 0.5 + gap * i) + " " + (y + (flies && !clips[i].startsWith("rest") ? 1.8 : 1)) + " " + (z + 0.5)
                    + " {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f],CustomName:'\"anim:" + clips[i] + "\"'" + nbt + "}");
        double mid = x0 + 0.5 + gap * (clips.length - 1) / 2.0;
        String view = END + "tp @s " + mid + " " + (y + 2.2) + " " + (z + 0.5 - cam * clips.length / 2.2) + " 0 12";
        cmds.add(view);
        // there first: /fill and /summon need the chunks loaded
        sink.add(stop + "-arrive", List.of("gamemode spectator @s", view), 60, () -> gui(false));
        sink.add(stop + "-go", cmds, 60, null);
        sink.add(stop, List.of(), 20, null);
        for (int i = 0; i < clips.length; i++) {
            double mx = x0 + 0.5 + gap * i, my = y + (flies && !clips[i].startsWith("rest") ? 2.0 : 1.3);
            sink.add(stop + "-" + i + "-" + clips[i], List.of(END + "tp @s " + (mx - cam * 0.35) + " " + ((my - 0.3 + cam * 0.55) - EYE) + " " + (z + 0.5 - cam)
                    + " facing " + mx + " " + my + " " + (z + 0.5)), 20, null);
        }
        // The first one face on (it faces west), a little above, then from behind.
        sink.add(stop + "-front", List.of(END + "tp @s " + (x0 + 0.5 - cam * 1.1) + " " + ((y + 1 + cam * 0.5) - EYE) + " " + (z + 0.5 - cam * 0.4)
                + " facing " + (x0 + 0.5) + " " + (y + 1.3) + " " + (z + 0.5)), 20, null);
        sink.add(stop + "-back", List.of(END + "tp @s " + (x0 + 0.5 + gap * 0.5) + " " + ((y + 1 + cam * 0.6) - EYE) + " " + (z + 0.5 + cam * 0.6)
                + " facing " + (x0 + 0.5) + " " + (y + 1.2) + " " + (z + 0.5)), 20, null);
        sink.add(stop + "-end", List.of(END + "kill @e[type=endoverhaul:" + type + "]", END + "kill @e[type=item]", END + "kill @e[type=experience_orb]"), 2, () -> gui(true));
    }

    // ---------------------------------------------------------------- dragons

    /**
     * The wild dragon beside the Eyrie Dragon, each held in a clip (anim:<clip>). A NoAI dragon renders heading 0 and
     * in its flying pose's render drop, so it is summoned that much above the deck. A dragon outside its cluster's
     * record leaves on its 100th tick, so every frame summons them afresh.
     */
    private static void dragons(VisualPassTour.Sink sink, int x, int y, int z) {
        double drop = io.github.rowena151.endoverhaul.dragon.ClusterDragon.DROP;
        arrive(sink, "seen-dragon-arrive", x + 12, y + 8, z + 40);
        sink.add("seen-dragon-go", List.of("gamemode spectator @s", "effect clear @s",
                END + "fill " + (x - 20) + " " + y + " " + (z - 14) + " " + (x + 44) + " " + y + " " + (z + 14) + " minecraft:end_stone",
                END + "tp @s " + (x + 12.5) + " " + (y + 8) + " " + (z + 40.5) + " 180 8"), 100, () -> gui(false));
        String[][] shots = {
                // clip, camera: side (both), wild close, wild front-top
                {"perch_idle", "both"}, {"perch_idle", "wild"}, {"perch_idle", "side"}, {"fly", "side"}, {"perch_idle", "front"}, {"perch_idle", "top"},
                {"perch_wing_stretch", "both"}, {"perch_roar", "wild"}, {"perch_sniff", "wild"}, {"perch_shake", "wild"},
                {"fly", "both"}, {"fly", "wild"}, {"fly", "front"}, {"glide", "both"}, {"glide", "top"}, {"hover", "wild"},
                {"soar", "wild"}, {"charge", "wild"}, {"breath", "wild"}, {"rest_curled", "both"}, {"land", "wild"}};
        for (String[] s : shots) {
            String clip = s[0], cam = s[1];
            List<String> cmds = new ArrayList<>(List.of(END + "kill @e[type=endoverhaul:cluster_dragon,tag=seendragon]"));
            // their small moves are laid over a pose (DragonMotion.Now.held)
            String held = switch (clip) {
                case "perch_wing_stretch", "perch_sniff", "perch_shake" -> clip.substring(6) + "+perch_idle";
                case "perch_roar", "breath" -> clip + "+perch_idle";
                case "soar" -> "glide";
                case "charge" -> "dive";
                default -> clip;
            };
            cmds.add(END + "summon endoverhaul:cluster_dragon " + (x + 0.5) + " " + (y + 1 + drop) + " " + (z + 0.5)
                    + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"seendragon\"],CustomName:'\"anim:" + held + "\"'}");
            cmds.add(END + "summon endoverhaul:cluster_dragon " + (x + 24.5) + " " + (y + 1 + drop * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wildDragonScale())
                    + " " + (z + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Wild:1,Tags:[\"seendragon\"],CustomName:'\"anim:" + held + "\"'}");
            int wx = x + 24;
            cmds.add(END + switch (cam) {
                case "both" -> "tp @s " + (x + 12.5) + " " + ((y + 6) - EYE) + " " + (z + 24.5) + " facing " + (x + 12.5) + " " + (y + 3) + " " + (z + 0.5);
                case "wild" -> "tp @s " + (wx + 0.5) + " " + ((y + 4) - EYE) + " " + (z + 9.5) + " facing " + (wx + 0.5) + " " + (y + 2.5) + " " + (z + 0.5);
                case "side" -> "tp @s " + (wx + 10.5) + " " + ((y + 4) - EYE) + " " + (z + 0.5) + " facing " + (wx + 0.5) + " " + (y + 2.5) + " " + (z + 0.5);
                case "front" -> "tp @s " + (wx + 0.5) + " " + ((y + 4) - EYE) + " " + (z - 9.5) + " facing " + (wx + 0.5) + " " + (y + 2.5) + " " + (z + 0.5);
                default -> "tp @s " + (wx + 5.5) + " " + ((y + 11) - EYE) + " " + (z + 5.5) + " facing " + (wx + 0.5) + " " + (y + 1) + " " + (z + 0.5);
            });
            sink.add("seen-dragon-" + clip + "-" + cam, cmds, 50, null);
        }
        // The same pair in the End's own light from a little further off, and night vision on, to read the hides.
        sink.add("seen-dragon-nv", List.of(NV, END + "kill @e[type=endoverhaul:cluster_dragon,tag=seendragon]",
                END + "summon endoverhaul:cluster_dragon " + (x + 0.5) + " " + (y + 1 + drop) + " " + (z + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"seendragon\"],CustomName:'\"anim:perch_idle\"'}",
                END + "summon endoverhaul:cluster_dragon " + (x + 24.5) + " " + (y + 1 + drop * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wildDragonScale()) + " " + (z + 0.5)
                        + " {NoAI:1b,PersistenceRequired:1b,Wild:1,Tags:[\"seendragon\"],CustomName:'\"anim:perch_idle\"'}",
                END + "tp @s " + (x + 12.5) + " " + ((y + 6) - EYE) + " " + (z + 24.5) + " facing " + (x + 12.5) + " " + (y + 3) + " " + (z + 0.5)), 50, null);
        sink.add("seen-dragon-end", List.of("effect clear @s", END + "kill @e[type=endoverhaul:cluster_dragon,tag=seendragon]"), 5, () -> gui(true));
    }

    // ---------------------------------------------------------------- keeper

    private static void keeper(MinecraftServer server, VisualPassTour.Sink sink, int x, int y, int z) {
        String still = "{NoAI:1b,PersistenceRequired:1b,Rotation:[%sf,0f]%s}";
        arrive(sink, "seen-keeper-arrive", x, y + 4, z - 12);
        sink.add("seen-keeper-stage", List.of("gamemode spectator @s", "effect clear @s",
                END + "kill @e[type=endoverhaul:threshold_keeper,tag=seenk]",
                END + "fill " + (x - 10) + " " + y + " " + (z - 10) + " " + (x + 10) + " " + y + " " + (z + 10) + " minecraft:stone_bricks",
                END + "summon endoverhaul:threshold_keeper " + (x + 0.5) + " " + (y + 1) + " " + (z + 2.5) + " " + String.format(still, "180", ",Phase:1,Tags:[\"seenk\"]"),
                END + "summon endoverhaul:shellward " + (x - 3.5) + " " + (y + 1) + " " + (z + 0.5) + " " + String.format(still, "200", ",Awake:1b,Tags:[\"seenk\"]"),
                END + "summon endoverhaul:shellward " + (x + 4.5) + " " + (y + 1) + " " + (z + 0.5) + " " + String.format(still, "160", ",Tags:[\"seenk\"]"),
                END + "summon endoverhaul:chainbound_crawler " + (x - 1.5) + " " + (y + 1) + " " + (z - 2.5) + " " + String.format(still, "190", ",Tags:[\"seenk\"]"),
                END + "summon endoverhaul:chainbound_crawler " + (x + 2.5) + " " + (y + 1) + " " + (z - 3.0) + " " + String.format(still, "170", ",Tags:[\"seenk\"]"),
                END + "tp @s " + (x + 0.5) + " " + ((y + 3.5) - EYE) + " " + (z - 8.5) + " facing " + (x + 0.5) + " " + (y + 1.5) + " " + (z + 0.5)), 120, () -> gui(false));
        sink.add("seen-keeper-stage-side", List.of(END + "tp @s " + (x + 10.5) + " " + ((y + 3.5) - EYE) + " " + (z - 6.5) + " facing " + (x + 0.5) + " " + (y + 1.5) + " " + (z + 0.5)), 30, null);
        sink.add("seen-keeper-stage-close", List.of(END + "tp @s " + (x - 0.5) + " " + ((y + 2.5) - EYE) + " " + (z - 6.5) + " facing " + (x + 0.5) + " " + (y + 1) + " " + (z - 1.5)), 30, null);
        sink.add("seen-keeper-stage-end", List.of(END + "kill @e[tag=seenk]"), 5, () -> gui(true));
        // And as a generated dungeon has them: the Keeper's hall with its dormant Shellwards and the spawner's crawlers.
        StructTourKeeper.keeperStops(server, "seen-keeper-dgn", sink);
        // Then each Shellward of that hall up close, facing it, and the Keeper's hall from behind its throne.
        for (int k = 0; k < 2; k++) {
            int kk = k;
            sink.add("seen-keeper-dgn-ward-" + k, List.of("effect give @s minecraft:night_vision infinite 0 true"), 40, () -> {
                ServerPlayer pl = tourist(server);
                var wards = pl.serverLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.Shellward.class, pl.getBoundingBox().inflate(48), w -> true);
                wards.sort(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(pl)));
                EndOverhaul.LOGGER.info("TOUR seen-keeper wards near the hall: {}", wards.size());
                if (wards.size() <= kk) return;
                var w = wards.get(kk);
                var f = net.minecraft.world.phys.Vec3.directionFromRotation(0, w.getYRot());
                double cx = w.getX() + f.x * 3.2, cz = w.getZ() + f.z * 3.2, cy = w.getY() + 1.6;
                double dx = w.getX() - cx, dy = w.getY() + 0.6 - cy, dz = w.getZ() - cz;
                pl.teleportTo(pl.serverLevel(), cx, cy - EYE, cz, (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90),
                        (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            });
        }
    }

    // ---------------------------------------------------------------- hoard

    private static BlockPos hoardFound;

    private static void hoard(MinecraftServer server, VisualPassTour.Sink sink, int ax, int az, int x, int y, int z) {
        // A Hoard Crystal where it formed: the nearest one in the arrival island's core, a pocket opened beside it.
        sink.add("seen-hoard-find", List.of("gamemode spectator @s", "effect clear @s"), 40, () -> {
            ServerLevel end = server.getLevel(Level.END);
            var crystal = BuiltInRegistries.BLOCK.get(EndOverhaul.id("hoard_crystal"));
            hoardFound = null;
            int found = 0;
            for (int r = 0; r <= 8 && hoardFound == null; r++)
                for (int cx = -r; cx <= r; cx++)
                    for (int cz = -r; cz <= r; cz++) {
                        if (Math.max(Math.abs(cx), Math.abs(cz)) != r) continue;
                        var ch = end.getChunk((ax >> 4) + cx, (az >> 4) + cz, ChunkStatus.FULL, true);
                        for (int lx = 0; lx < 16; lx++)
                            for (int lz = 0; lz < 16; lz++)
                                for (int yy = end.getMinBuildHeight(); yy < 140; yy++) {
                                    BlockPos p = new BlockPos(ch.getPos().getMinBlockX() + lx, yy, ch.getPos().getMinBlockZ() + lz);
                                    if (ch.getBlockState(p).is(crystal)) {
                                        found++;
                                        if (hoardFound == null) hoardFound = p;
                                    }
                                }
                    }
            EndOverhaul.LOGGER.info("TOUR seen-hoard: nearest Hoard Crystal {} ({} in its ring)", hoardFound, found);
            if (hoardFound == null) return;
            // Open a 3x3x3 pocket west of it (End Stone and Void Slate only), and stand in it facing the crystal.
            for (int dx = -4; dx <= -2; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = hoardFound.offset(dx, dy, dz);
                        if (!end.getBlockState(p).is(crystal)) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = hoardFound.offset(-1, dy, dz);
                    if (!end.getBlockState(p).is(crystal) && !p.equals(hoardFound.west())) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            end.setBlock(hoardFound.west(), Blocks.AIR.defaultBlockState(), 2);
        });
        sink.add("seen-hoard-core", List.of(), 160, () -> {
            if (hoardFound == null) return;
            ServerPlayer p = tourist(server);
            p.teleportTo(server.getLevel(Level.END), hoardFound.getX() - 3.5, hoardFound.getY() - 1.0, hoardFound.getZ() + 0.5, -90F, 10F);
        });
        sink.add("seen-hoard-core-later", List.of(), 30, null);
        sink.add("seen-hoard-core-nv", List.of(NV), 30, null);
        // On a deck in a closed dark room: End Stone, the three Steeped stages and a Hoard Crystal, by their own light.
        arrive(sink, "seen-hoard-room-arrive", x + 3, y + 3, z - 4);
        List<String> room = new ArrayList<>(List.of("effect clear @s",
                END + "fill " + (x - 4) + " " + (y - 1) + " " + (z - 6) + " " + (x + 8) + " " + (y + 5) + " " + (z + 4) + " minecraft:obsidian hollow",
                END + "fill " + (x - 3) + " " + y + " " + (z - 5) + " " + (x + 7) + " " + y + " " + (z + 3) + " minecraft:end_stone"));
        String[] blocks = {"minecraft:end_stone", "endoverhaul:steeped_end_stone[stage=1]", "endoverhaul:steeped_end_stone[stage=2]",
                "endoverhaul:steeped_end_stone[stage=3]", "endoverhaul:hoard_crystal"};
        for (int i = 0; i < blocks.length; i++) room.add(END + "setblock " + (x - 1 + i * 2) + " " + (y + 1) + " " + (z + 1) + " " + blocks[i]);
        room.add(END + "tp @s " + (x + 3.5) + " " + ((y + 2.2) - EYE) + " " + (z - 3.5) + " facing " + (x + 3.5) + " " + (y + 1.5) + " " + (z + 1.5));
        sink.add("seen-hoard-room-dark", room, 80, () -> gui(false));
        sink.add("seen-hoard-room-nv", List.of(NV), 30, null);
        sink.add("seen-hoard-room-close", List.of(END + "tp @s " + (x + 5.5) + " " + ((y + 2.0) - EYE) + " " + (z - 0.8) + " facing " + (x + 6.5) + " " + (y + 1.5) + " " + (z + 1.5)), 40, null);
        // Every charge, 1 to 8 over 9 to 16, by their own light; then few, half and full in the hand.
        List<String> all = new ArrayList<>(List.of("effect clear @s", END + "fill " + (x - 3) + " " + (y + 1) + " " + (z + 1) + " " + (x + 7) + " " + (y + 4) + " " + (z + 3) + " minecraft:air"));
        for (int c = 1; c <= 16; c++)
            all.add(END + "setblock " + (x + 6 - (c - 1) % 8) + " " + (y + (c > 8 ? 1 : 3)) + " " + (z + 2) + " endoverhaul:hoard_crystal[charges=" + c + "]");
        all.add(END + "tp @s " + (x + 3) + " " + ((y + 2.9) - EYE) + " " + (z - 3.0) + " facing " + (x + 3) + " " + (y + 2.5) + " " + (z + 2.5));
        sink.add("seen-hoard-room-charges", all, 60, null);
        sink.add("seen-hoard-room-charges-nv", List.of(NV), 30, null);
        for (int c : new int[] {1, 8, 16})
            sink.add("seen-hoard-room-hand-" + c, List.of("effect clear @s", "gamemode creative @s", END + "fill " + (x - 3) + " " + (y + 1) + " " + (z - 5) + " " + (x + 7) + " " + (y + 4) + " " + (z + 3) + " minecraft:air",
                    END + "tp @s " + (x + 3) + " " + (y + 1) + " " + (z - 3.0) + " 0 10",
                    "item replace entity @s weapon.mainhand with endoverhaul:hoard_crystal[minecraft:block_state={charges:\"" + c + "\"}]"), 40, () -> gui(true));
        sink.add("seen-hoard-room-hand-away", List.of("clear @s", "gamemode spectator @s"), 5, () -> gui(false));
        // Pouring XP by hand: survival, ten levels, crouch-use one End Stone block with an empty hand, two pours a shot.
        // The block poured into is the deck block in front of the player's feet, looked down on.
        int px = x + 3, py = y + 1, pz = z - 2;
        String stand = END + "tp @s " + (px + 0.5) + " " + py + " " + (pz - 0.9) + " 0 55";
        sink.add("seen-hoard-pour-go", List.of("effect clear @s", NV, "gamemode survival @s", "xp set @s 0 points", "xp set @s 10 levels", "effect give @s minecraft:resistance infinite 255 true", stand), 40, () -> {
            gui(true);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyShift.setDown(true));
        });
        for (int n = 0; n < 7; n++) {
            sink.add("seen-hoard-pour-" + n, List.of(stand), 16, () -> Minecraft.getInstance().execute(() -> {
                var mc = Minecraft.getInstance();
                mc.options.keyShift.setDown(true);
                KeyMapping.click(mc.options.keyUse.getKey());
            }));
            sink.add("seen-hoard-pour-" + n + "-b", List.of(), 16, () -> {
                Minecraft.getInstance().execute(() -> KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey()));
                server.execute(() -> {
                    var lvl = server.getLevel(Level.END);
                    BlockPos b = new BlockPos(px, py - 1, pz);
                    var be = lvl.getBlockEntity(b);
                    ServerPlayer pl = tourist(server);
                    EndOverhaul.LOGGER.info("TOUR seen-hoard pour: block {} points {}, player level {} ({} points)", lvl.getBlockState(b),
                            be instanceof io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity st ? st.points() : -1,
                            pl.experienceLevel, io.github.rowena151.endoverhaul.hoard.HoardSteeping.totalPoints(pl));
                });
            });
        }
        // Glyphs off a Hoard Crystal in the dark room, close, a few frames.
        sink.add("seen-hoard-glyphs", List.of("effect clear @s", "gamemode spectator @s", END + "setblock " + (x + 3) + " " + (y + 1) + " " + (z + 1) + " endoverhaul:hoard_crystal",
                END + "tp @s " + (x + 3.5) + " " + ((y + 1.8) - EYE) + " " + (z - 0.6) + " facing " + (x + 3.5) + " " + (y + 1.5) + " " + (z + 1.5)), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyShift.setDown(false)));
        for (int f = 0; f < 4; f++) sink.add("seen-hoard-glyphs-" + f, List.of(), 3, null);
        sink.add("seen-hoard-end", List.of("effect clear @s", "gamemode spectator @s", "xp set @s 0 levels"), 5,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyShift.setDown(false)));
    }

    // ---------------------------------------------------------------- peeled

    /**
     * Holding a Peeled's eyes: a survival player (Resistance, nothing on the head) 12 blocks off, past its 8-block look
     * at players, stares it in the eye. After peeled.stareTicks it stops and turns its head on the player, holds that
     * for peeled.lookBackTicks, then attacks. It stands rooted (speed 0) until the attack, so the stare holds.
     */
    private static void peeled(MinecraftServer server, VisualPassTour.Sink sink, int x, int y, int z) {
        String aim = END + "execute as @p at @s anchored eyes run tp @s ~ ~ ~ facing entity @e[type=endoverhaul:peeled,tag=seenp,limit=1] eyes";
        String look = END + "tp @s " + (x - 11.5) + " " + (y + 1) + " " + (z + 0.5);
        arrive(sink, "seen-peeled-arrive", x - 6, y + 3, z - 6);
        sink.add("seen-peeled-go", List.of("gamemode spectator @s", "effect clear @s", END + "kill @e[type=endoverhaul:peeled,tag=seenp]",
                END + "fill " + (x - 14) + " " + y + " " + (z - 4) + " " + (x + 3) + " " + y + " " + (z + 4) + " minecraft:end_stone",
                END + "summon endoverhaul:peeled " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " {PersistenceRequired:1b,Rotation:[0f,0f],Tags:[\"seenp\"],"
                        + "attributes:[{id:\"minecraft:generic.movement_speed\",base:0.0d}]}",
                look + " 0 0"), 60, () -> gui(false));
        // A side view first: where it looks with no one staring.
        sink.add("seen-peeled-before", List.of(END + "tp @s " + (x - 5.5) + " " + ((y + 2.5) - EYE) + " " + (z - 8.5) + " facing " + (x + 0.5) + " " + (y + 2.5) + " " + (z + 0.5)), 30, null);
        sink.add("seen-peeled-stare", List.of("clear @s", "gamemode survival @s", "effect give @s minecraft:resistance infinite 255 true",
                "effect give @s minecraft:saturation infinite 0 true", look + " 0 0", aim), 4, () -> fov(30)); // narrowed, to see its head from 12 blocks
        // ~stareTicks of staring at it, shot every 10 ticks, then the look back and the attack.
        for (int f = 0; f < 14; f++) {
            int ff = f;
            sink.add("seen-peeled-stare-" + f, List.of(aim), 10, () -> server.execute(() -> {
                var lvl = server.getLevel(Level.END);
                for (var p : lvl.getEntitiesOfClass(io.github.rowena151.endoverhaul.peeled.Peeled.class, new AABB(x - 20, y, z - 10, x + 20, y + 8, z + 10),
                        m -> m.getTags().contains("seenp")))
                    EndOverhaul.LOGGER.info("TOUR seen-peeled frame {}: looking back {}, target {}, creepy {}, head yaw {} body {}", ff, p.isLookingBack(),
                            p.getTarget() == null ? "-" : p.getTarget().getName().getString(), p.isCreepy(), p.getYHeadRot(), p.yBodyRot);
            }));
        }
        // Once it attacks, let it walk: it comes for the player.
        sink.add("seen-peeled-free", List.of(END + "attribute @e[type=endoverhaul:peeled,tag=seenp,limit=1] minecraft:generic.movement_speed base set 0.3"), 10, null);
        for (int f = 0; f < 4; f++) sink.add("seen-peeled-come-" + f, List.of(), 8, null);
        sink.add("seen-peeled-end", List.of("gamemode spectator @s", "effect clear @s", END + "kill @e[type=endoverhaul:peeled,tag=seenp]"), 5, () -> {
            fov(70);
            gui(true);
        });
    }

    // ---------------------------------------------------------------- maybes (docs/19)

    private static BlockPos pinFound;

    private static void pinstone(MinecraftServer server, VisualPassTour.Sink sink, int ax, int az, int x, int y, int z) {
        var pin = BuiltInRegistries.BLOCK.get(EndOverhaul.id("pinstone"));
        // Where it formed: the nearest Pinstone to the arrival, a pocket opened beside it so the camera can stand there.
        sink.add("seen-maybe-pinstone-find", List.of("gamemode spectator @s", "effect clear @s"), 40, () -> server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            pinFound = null;
            int found = 0;
            for (int r = 0; r <= 10 && pinFound == null; r++)
                for (int cx = -r; cx <= r; cx++)
                    for (int cz = -r; cz <= r; cz++) {
                        if (Math.max(Math.abs(cx), Math.abs(cz)) != r) continue;
                        var ch = end.getChunk((ax >> 4) + cx, (az >> 4) + cz, ChunkStatus.FULL, true);
                        for (int lx = 0; lx < 16; lx++)
                            for (int lz = 0; lz < 16; lz++)
                                for (int yy = end.getMinBuildHeight(); yy < 120; yy++) {
                                    BlockPos p = new BlockPos(ch.getPos().getMinBlockX() + lx, yy, ch.getPos().getMinBlockZ() + lz);
                                    if (ch.getBlockState(p).is(pin)) {
                                        found++;
                                        if (pinFound == null) pinFound = p;
                                    }
                                }
                    }
            EndOverhaul.LOGGER.info("TOUR seen-maybe-pinstone: nearest Pinstone {} ({} in its ring)", pinFound, found);
            if (pinFound == null) return;
            for (int dx = -4; dx <= -1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = pinFound.offset(dx, dy, dz);
                        if (!end.getBlockState(p).is(pin)) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
        }));
        sink.add("seen-maybe-pinstone-vein", List.of(NV), 160, () -> server.execute(() -> {
            if (pinFound == null) return;
            tourist(server).teleportTo(server.getLevel(Level.END), pinFound.getX() - 3.5, pinFound.getY() - 1.0, pinFound.getZ() + 0.5, -90F, 10F);
        }));
        // Staged: a cave wall of End Stone and Void Slate with a vein of Pinstone in it, an Enderman held beside it.
        arrive(sink, "seen-maybe-pinstone-arrive", x, y + 3, z - 8);
        List<String> cmds = new ArrayList<>(List.of("effect clear @s", NV,
                END + "kill @e[type=minecraft:enderman,tag=seenpin]",
                END + "fill " + (x - 5) + " " + (y - 1) + " " + (z - 6) + " " + (x + 5) + " " + (y - 1) + " " + (z + 3) + " minecraft:end_stone",
                END + "fill " + (x - 5) + " " + y + " " + (z + 2) + " " + (x + 5) + " " + (y + 5) + " " + (z + 3) + " minecraft:end_stone",
                END + "fill " + (x - 5) + " " + (y + 3) + " " + (z + 2) + " " + (x + 5) + " " + (y + 5) + " " + (z + 3) + " endoverhaul:void_slate"));
        int[][] vein = {{-1, 1}, {0, 1}, {0, 2}, {1, 2}, {1, 3}, {2, 3}, {0, 0}};
        for (int[] v : vein) cmds.add(END + "setblock " + (x + v[0]) + " " + (y + v[1]) + " " + (z + 2) + " endoverhaul:pinstone");
        cmds.add(END + "summon minecraft:enderman " + (x - 2.5) + " " + y + " " + (z + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Tags:[\"seenpin\"],Rotation:[200f,0f]}");
        cmds.add(END + "tp @s " + (x + 0.5) + " " + ((y + 2.2) - EYE) + " " + (z - 5.5) + " facing " + (x + 0.5) + " " + (y + 2) + " " + (z + 2));
        sink.add("seen-maybe-pinstone-wall", cmds, 80, () -> gui(false));
        sink.add("seen-maybe-pinstone-close", List.of(END + "tp @s " + (x + 2.5) + " " + ((y + 2.2) - EYE) + " " + (z - 1.0) + " facing " + (x + 0.5) + " " + (y + 2) + " " + (z + 2)), 40, null);
        sink.add("seen-maybe-pinstone-end", List.of(END + "kill @e[type=minecraft:enderman,tag=seenpin]", "effect clear @s"), 5, () -> gui(true));
    }

    private static void firstFromPeeled(MinecraftServer server, VisualPassTour.Sink sink, int x, int y, int z) {
        BlockPos heart = new BlockPos(x, y, z);
        arrive(sink, "seen-maybe-first-arrive", x, y + 3, z - 8);
        List<String> cmds = new ArrayList<>(List.of("gamemode spectator @s", "effect clear @s",
                END + "kill @e[type=endoverhaul:peeled,tag=seenwell]",
                END + "fill " + (x - 9) + " " + y + " " + (z - 9) + " " + (x + 9) + " " + y + " " + (z + 9) + " minecraft:end_stone",
                END + "fill " + (x - 9) + " " + (y + 1) + " " + (z - 9) + " " + (x + 9) + " " + (y + 6) + " " + (z + 9) + " minecraft:air",
                END + "fill " + (x - 1) + " " + y + " " + (z - 1) + " " + (x + 1) + " " + y + " " + (z + 1) + " endoverhaul:void_well",
                END + "setblock " + x + " " + y + " " + z + " endoverhaul:well_heart"));
        sink.add("seen-maybe-first-build", cmds, 40, () -> gui(false));
        // The village counted now (as its census would): its First rise out of the well and stand round it.
        sink.add("seen-maybe-first-well-site", List.of(
                END + "summon endoverhaul:peeled " + (x + 0.5) + " " + (y + 1) + " " + (z - 3.5) + " {PersistenceRequired:1b,NoAI:1b,Tags:[\"seenwell\"],Rotation:[0f,0f]}",
                END + "tp @s " + (x + 6.5) + " " + ((y + 3.5) - EYE) + " " + (z - 6.5) + " facing " + (x + 0.5) + " " + (y + 1.5) + " " + (z + 0.5)), 80, () -> server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            if (end.getBlockEntity(heart) instanceof io.github.rowena151.endoverhaul.block.WellHeartBlockEntity be) {
                be.settle(end);
                be.count(end);
                EndOverhaul.LOGGER.info("TOUR seen-maybe-first: village of {}", be.first(end).size());
            }
        }));
        // The Peeled steps in; a moment later (peeled.stepOutTicks) a First steps out. Frames through the arrival.
        sink.add("seen-maybe-first-stepin", List.of(), 6, () -> server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            for (var p : end.getEntitiesOfClass(io.github.rowena151.endoverhaul.peeled.Peeled.class, new AABB(heart).inflate(8), m -> m.getTags().contains("seenwell"))) {
                var be = p.stepIn(end, heart);
                EndOverhaul.LOGGER.info("TOUR seen-maybe-first: stepped in {}, coming {}", be != null, be == null ? 0 : be.pendingFirst());
            }
        }));
        int step = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.peeledStepOutTicks();
        sink.add("seen-maybe-first-out-0", List.of(), Math.max(1, step - 4), null);
        for (int f = 1; f <= 4; f++) sink.add("seen-maybe-first-out-" + f, List.of(), 5, null);
        sink.add("seen-maybe-first-after", List.of(), 40, () -> server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            if (end.getBlockEntity(heart) instanceof io.github.rowena151.endoverhaul.block.WellHeartBlockEntity be)
                for (var f : be.first(end)) EndOverhaul.LOGGER.info("TOUR seen-maybe-first: member {} role {}", f.getUUID(), f.role());
        }));
        sink.add("seen-maybe-first-end", List.of(), 5, () -> gui(true));
    }

    // ---------------------------------------------------------------- sky

    /**
     * The End's night sky (the lattice's lights): from the spawn domain's Eyrie side and from the Wastes past its edge,
     * by eye, then through a raised spyglass (no names), a First-sight spyglass and a First-sight Amethyst Spyglass (names).
     */
    private static void sky(MinecraftServer server, VisualPassTour.Sink sink, int ax, int az, Cluster c, int e) {
        int ex = c.centerX() * e, ez = c.centerZ() * e, rad = c.domainRadius() * e;
        String star = "[minecraft:enchantments={levels:{\"endoverhaul:first_sight\":1}}]";
        int[][] spots = {{ex - rad / 2, ez - rad / 3, 140}, {ex + rad + 400, ez, 120}};
        String[] where = {"domain", "wastes"};
        for (int i = 0; i < 2; i++) {
            int sx = spots[i][0], sz = spots[i][1], sy = spots[i][2];
            String p = "seen-sky-" + where[i];
            String at = END + "tp @s " + (sx + 0.5) + " " + sy + " " + (sz + 0.5) + " ";
            sink.add(p + "-eye-e", List.of("gamemode creative @s", "clear @s", "effect clear @s", at + "-90 -30"), i == 0 ? 200 : 260, () -> {
                gui(false);
                useKey(false);
            });
            sink.add(p + "-eye-w", List.of(at + "90 -30"), 30, null);
            sink.add(p + "-eye-up", List.of(at + "0 -75"), 30, null);
            sink.add(p + "-scope-plain", List.of("item replace entity @s weapon.mainhand with minecraft:spyglass", at + "-90 -30"), 40, () -> {
                gui(true);
                useKey(true);
            });
            sink.add(p + "-scope-firstsight", List.of("item replace entity @s weapon.mainhand with minecraft:spyglass" + star, at + "-90 -30"), 40, () -> useKey(true));
            sink.add(p + "-scope-amethyst-firstsight", List.of("item replace entity @s weapon.mainhand with endoverhaul:amethyst_spyglass" + star, at + "-90 -30"), 40,
                    () -> useKey(true));
            sink.add(p + "-scope-done", List.of("clear @s"), 10, () -> useKey(false));
        }
        // The lattice's lights are the Overworld's night sky (docs/06; none in the End): over the spawn satellite at
        // midnight, by eye (faint), through a plain spyglass (clear, no names), a First-sight one and a First-sight
        // Amethyst Spyglass (named).
        int ox = ax / e, oz = az / e;
        String ow = "execute in minecraft:overworld anchored eyes run ";
        String at = ow + "tp @s " + (ox + 0.5) + " 230 " + (oz + 0.5) + " ";
        sink.add("seen-sky-ow-eye-e", List.of("gamemode creative @s", "clear @s", "effect clear @s", "time set 18000", "weather clear", at + "-90 -25"), 200, () -> {
            gui(false);
            useKey(false);
        });
        sink.add("seen-sky-ow-eye-w", List.of(at + "90 -25"), 30, null);
        // Aim where the lattice's lights are thickest (worked out on the client from the lights it draws).
        sink.add("seen-sky-ow-eye-aim", List.of(), 30, () -> aimAtLights(server));
        sink.add("seen-sky-ow-eye-aim-later", List.of(), 20, null);
        for (String[] g : new String[][] {{"plain", "minecraft:spyglass"}, {"firstsight", "minecraft:spyglass" + star},
                {"amethyst-firstsight", "endoverhaul:amethyst_spyglass" + star}}) {
            sink.add("seen-sky-ow-scope-" + g[0], List.of("item replace entity @s weapon.mainhand with " + g[1]), 50, () -> {
                gui(true);
                useKey(true);
            });
            sink.add("seen-sky-ow-scope-" + g[0] + "-held", List.of(), 60, () -> useKey(true));
        }
        sink.add("seen-sky-ow-done", List.of("clear @s", "time set noon", "gamemode spectator @s"), 10, () -> useKey(false));
    }

    private static float[] skyAim;

    /**
     * Turns the player toward the busiest patch of the lattice's lights the client draws (most lights within 12 degrees,
     * between 15 and 70 degrees up), and logs how many it draws.
     */
    private static void aimAtLights(MinecraftServer server) {
        var mc = Minecraft.getInstance();
        mc.execute(() -> {
            var cam = mc.gameRenderer.getMainCamera().getPosition();
            var all = SkyRenderer.seen(SkyRenderer.lights(cam.x, cam.z), cam.x, cam.z);
            io.github.rowena151.endoverhaul.sky.SkyMath.Light best = null;
            int bestN = -1;
            for (var l : all) {
                double up = Math.toDegrees(Math.asin(l.dir().y()));
                if (up < 15 || up > 70) continue;
                int n = 0;
                for (var o : all) if (l.dir().angleTo(o.dir()) < Math.toRadians(12)) n++;
                if (n > bestN) {
                    bestN = n;
                    best = l;
                }
            }
            EndOverhaul.LOGGER.info("TOUR seen-sky: client draws {} lights here; busiest patch {} lights", all.size(), bestN);
            if (best == null) return;
            var d = best.dir();
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x(), d.z())), pitch = (float) -Math.toDegrees(Math.asin(d.y()));
            server.execute(() -> {
                ServerPlayer p = tourist(server);
                p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), yaw, pitch);
            });
        });
    }

    // ---------------------------------------------------------------- compass, clock

    /** A compass and a clock held in the End, at three headings and twice at one, to see the needle and face settle. */
    private static void instruments(VisualPassTour.Sink sink, int x, int y, int z) {
        String at = END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " ";
        arrive(sink, "seen-inst-arrive", x, y + 2, z);
        sink.add("seen-inst-go", List.of("gamemode creative @s", "clear @s", "effect clear @s", END + "setblock " + x + " " + y + " " + z + " minecraft:end_stone",
                "item replace entity @s weapon.mainhand with minecraft:compass", at + "0 30"), 80, () -> gui(true));
        for (String h : List.of("0", "90", "180", "270"))
            sink.add("seen-inst-compass-" + h, List.of(at + h + " 30"), 20, null);
        sink.add("seen-inst-compass-270-again", List.of(), 20, null);
        sink.add("seen-inst-clock", List.of("item replace entity @s weapon.mainhand with minecraft:clock", at + "0 30"), 30, null);
        sink.add("seen-inst-clock-again", List.of("time add 6000"), 40, null);
        sink.add("seen-inst-clock-turned", List.of(at + "180 30"), 20, null);
        sink.add("seen-inst-done", List.of("clear @s", "time set noon"), 5, null);
    }

    // ---------------------------------------------------------------- Spyglass Improvements + Curios

    /**
     * With Spyglass Improvements and Curios (scripts: -PwithSpyglass -PwithCurios): a First-sight Amethyst Spyglass worn
     * in the charm slot, nothing in hand, survival; Spyglass Improvements' hotkey zooms through it (our mixin on its
     * Curios check), and the sky names its lights.
     */
    private static void spyglassImprovements(MinecraftServer server, VisualPassTour.Sink sink, int x, int z) {
        var mods = net.neoforged.fml.ModList.get();
        if (!mods.isLoaded(io.github.rowena151.endoverhaul.compat.SpyglassImprovementsCompat.MODID) || !mods.isLoaded("curios")) {
            EndOverhaul.LOGGER.info("TOUR seen-si skipped: Spyglass Improvements or Curios not loaded");
            return;
        }
        // Over the spawn satellite at midnight (the lattice's lights are the Overworld's), on a barrier block.
        String star = "[minecraft:enchantments={levels:{\"endoverhaul:first_sight\":1}}]";
        String ow = "execute in minecraft:overworld run ";
        String at = ow + "tp @s " + (x + 0.5) + " 230 " + (z + 0.5);
        sink.add("seen-si-go", List.of("gamemode creative @s", "clear @s", "effect clear @s", "time set 18000", "weather clear",
                ow + "setblock " + x + " 229 " + z + " minecraft:barrier", at + " -90 -25"), 200, () -> gui(true));
        sink.add("seen-si-aim", List.of(), 30, () -> aimAtLights(server));
        sink.add("seen-si-wear", List.of("gamemode survival @s", "clear @s", "curios replace charm 0 @s with endoverhaul:amethyst_spyglass" + star), 40, null);
        sink.add("seen-si-zoom", List.of(), 60, () -> siKey(true));
        sink.add("seen-si-zoom-later", List.of(), 30, () -> siKey(true));
        sink.add("seen-si-release", List.of(), 30, () -> siKey(false));
        // A plain worn spyglass (no First-sight): zooms, but names nothing.
        sink.add("seen-si-plain", List.of("curios replace charm 0 @s with minecraft:spyglass"), 50, () -> siKey(true));
        sink.add("seen-si-plain-release", List.of(), 20, () -> siKey(false));
        sink.add("seen-si-done", List.of("curios replace charm 0 @s with minecraft:air", "gamemode spectator @s", "time set noon"), 5, null);
    }

    /** Holds or lets go of Spyglass Improvements' hotkey, and logs what the sky would read through. */
    private static void siKey(boolean down) {
        Minecraft.getInstance().execute(() -> {
            try {
                var key = (KeyMapping) Class.forName("me.juancarloscp52.spyglass_improvements.client.SpyglassImprovementsClient").getField("useSpyglass").get(null);
                key.setDown(down);
                var p = Minecraft.getInstance().player;
                EndOverhaul.LOGGER.info("TOUR seen-si key {}: scoping {}, worn {}, zoomed {}", down, p.isScoping(),
                        io.github.rowena151.endoverhaul.sky.Spyglasses.worn(p), io.github.rowena151.endoverhaul.sky.Spyglasses.zoomed(p));
            } catch (ReflectiveOperationException ex) {
                EndOverhaul.LOGGER.warn("TOUR no Spyglass Improvements hotkey", ex);
            }
        });
    }

    // ---------------------------------------------------------------- helpers

    /** Goes there first and waits: /fill, /setblock and /summon need the chunks loaded. */
    private static void arrive(VisualPassTour.Sink sink, String name, double x, double y, double z) {
        sink.add(name, List.of("gamemode spectator @s", END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 0.5) + " 0 20"), 80, null);
    }

    private static ServerPlayer tourist(MinecraftServer server) {
        return server.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = !shown;
            Minecraft.getInstance().gui.getChat().clearMessages(false); // setup commands' red "nothing to clear" lines
        });
    }

    private static void fov(int degrees) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.fov().set(degrees));
    }

    private static void useKey(boolean down) {
        Minecraft.getInstance().execute(() -> KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), down));
    }
}
