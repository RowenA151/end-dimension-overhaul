package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Gallery tour, section "fight" (Dec 21 gallery): the arrival room and which gate is which, the repeatable satellite
 * dungeons (one of each arena look found round the spawn cluster, and a run under way), the three crystal towers, the
 * cluster dragon close and a few of its attacks, creature line-ups on a clean stage, the Swingline in use, and key items
 * shown in frames and held. Prefixes: {@code gal-fight-arr}, {@code gal-fight-dun}, {@code gal-fight-tow},
 * {@code gal-fight-dragon}, {@code gal-fight-mob}, {@code gal-fight-item}, {@code gal-fight-swing}.
 */
final class GalleryTourFight {
    private GalleryTourFight() {}

    private static final String OW = "execute in minecraft:overworld run ";
    private static final String END = "execute in minecraft:the_end run ";

    private static MinecraftServer server;
    private static ClusterLattice l;
    private static int e;
    private static Cluster c;

    static void stops(MinecraftServer srv, VisualPassTour.Sink sink) {
        server = srv;
        l = EndLattice.get(srv);
        e = l.settings().endScale();
        c = l.cluster(0, 0);
        arrival(sink);
        dungeons(sink);
        towers(sink);
        dragon(sink);
        mobs(sink);
        items(sink);
        swing(sink);
    }

    // ---------------------------------------------------------------- helpers

    private static ServerLevel end() {
        return server.getLevel(Level.END);
    }

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = !shown;
            Minecraft.getInstance().gui.getChat().clearMessages(false);
            Minecraft.getInstance().getToasts().clear();
        });
    }

    private static void camera(CameraType t) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(t));
    }

    /** Puts the tourist at (x, y, z) looking at (tx, ty, tz). */
    private static void look(ServerLevel lv, double x, double y, double z, double tx, double ty, double tz) {
        double lx = tx - x, ly = ty - y, lz = tz - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90);
        float pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        player().teleportTo(lv, x, y, z, yaw, pitch);
    }

    private static int ground(ServerLevel lv, int x, int z) {
        lv.getChunk(x >> 4, z >> 4);
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(lv, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** The Rift Gate block in the column (x, z), or null. */
    private static BlockPos gateIn(ServerLevel lv, int x, int z) {
        lv.getChunk(x >> 4, z >> 4);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int y = lv.getMaxBuildHeight() - 1; y > lv.getMinBuildHeight(); y--) {
                    BlockPos p = new BlockPos(x + dx, y, z + dz);
                    if (lv.getBlockState(p).getBlock() instanceof io.github.rowena151.endoverhaul.block.RiftGateBlock) return p;
                }
        return null;
    }

    // ---------------------------------------------------------------- arrival room

    private static BlockPos sealed;

    private static void arrival(VisualPassTour.Sink sink) {
        Satellite s = l.nearestSatellite(0, 0);
        int ax = s.x() * e, az = s.z() * e;
        sink.add("gal-fight-arr-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true", END + "tp @s " + ax + " 120 " + az), 160, () -> gui(false));
        sink.add("gal-fight-arr-room", List.of(), 120, () -> {
            var lv = end();
            int g = ground(lv, ax, az);
            look(lv, ax + 13.5, g + 11, az + 13.5, ax - 2, g, az - 2);
            for (Satellite o : c.satellites()) {
                if (o == s) continue;
                int[] h = io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(o, e);
                BlockPos g2 = gateIn(lv, h[0], h[1]);
                if (g2 != null && lv.getBlockState(g2).getValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED)) {
                    sealed = g2;
                    break;
                }
            }
            if (sealed == null) {
                // A slain-and-resummoned smoke world has every seal open: put this room's seal back for the picture.
                int[] h = io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(s, e);
                sealed = gateIn(lv, h[0], h[1]);
                if (sealed != null) lv.setBlock(sealed, lv.getBlockState(sealed).setValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED, true), 2);
            }
            EndOverhaul.LOGGER.info("TOUR gal arrival room {} {} ground {}, sealed half {}", ax, az, g, sealed);
        });
        sink.add("gal-fight-arr-room-2", List.of(), 60, () -> {
            var lv = end();
            int g = ground(lv, ax, az);
            look(lv, ax - 12.5, g + 9, az + 10.5, ax, g + 1, az - 2);
        });
        sink.add("gal-fight-arr-sealed", List.of(), 220, () -> {
            if (sealed == null) return;
            look(end(), sealed.getX() + 3.5, sealed.getY() + 2.0, sealed.getZ() + 2.5, sealed.getX() + 0.5, sealed.getY() + 0.8, sealed.getZ() + 0.5);
        });
        sink.add("gal-fight-arr-sealed-wide", List.of(), 40, () -> {
            if (sealed == null) return;
            look(end(), sealed.getX() + 9.5, sealed.getY() + 6.0, sealed.getZ() + 7.5, sealed.getX() + 0.5, sealed.getY() + 0.5, sealed.getZ() + 0.5);
        });
        // The extra gates on their waystones (to the dungeons), and the Threshold Key in hand before the sealed gate.
        List<RiftExtras.Extra> xs = io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, s);
        if (!xs.isEmpty()) {
            var x = xs.get(0);
            sink.add("gal-fight-arr-waystone", List.of(), 140, () -> {
                var lv = end();
                BlockPos w = gateIn(lv, x.nearX(), x.nearZ());
                EndOverhaul.LOGGER.info("TOUR gal waystone {} {} at {} ({} extras: {})", x.ref(), x.kind(), w, xs.size(), xs.stream().map(q -> q.kind().toString()).toList());
                if (w != null) look(lv, w.getX() + 5.5, w.getY() + 3.0, w.getZ() + 5.5, w.getX() + 0.5, w.getY() + 0.5, w.getZ() + 0.5);
            });
        }
        sink.add("gal-fight-arr-key", List.of("gamemode creative @s", "clear @s", "item replace entity @s weapon.mainhand with endoverhaul:trial_key"), 60, () -> {
            gui(true);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN));
            if (sealed == null) return;
            var p = player();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            look(end(), sealed.getX() + 2.6, sealed.getY() + 0.6, sealed.getZ() + 2.1, sealed.getX() + 0.5, sealed.getY() + 0.9, sealed.getZ() + 0.5);
        });
        sink.add("gal-fight-arr-open", List.of(), 60, () -> {
            if (sealed == null) return;
            var p = player();
            boolean ok = io.github.rowena151.endoverhaul.rift.RiftGates.openDragonPortal(end(), sealed, p, p.getMainHandItem());
            EndOverhaul.LOGGER.info("TOUR gal sealed gate opened by the key: {}", ok);
            gui(false);
        });
        sink.add("gal-fight-arr-open-2", List.of("clear @s", "gamemode spectator @s"), 40, () -> {
            if (sealed == null) return;
            look(end(), sealed.getX() + 4.5, sealed.getY() + 2.2, sealed.getZ() + 3.5, sealed.getX() + 0.5, sealed.getY() + 1.0, sealed.getZ() + 0.5);
        });
    }

    // ---------------------------------------------------------------- dungeons

    private record Dungeon(BlockPos core, BlockPos vault, String biome, String palette) {}

    private static final List<Dungeon> DUNGEONS = new ArrayList<>();

    private static void findDungeons() {
        if (!DUNGEONS.isEmpty()) return;
        var lv = end();
        List<String> palettes = new ArrayList<>();
        List<Cluster> clusters = List.of(c, l.cluster(1, 0), l.cluster(0, 1), l.cluster(-1, 0));
        for (Cluster cl : clusters)
            for (Satellite s : cl.satellites())
                for (var x : io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, s)) {
                    if (x.kind() != RiftExtras.Kind.DUNGEON || DUNGEONS.size() >= 4) continue;
                    String biome = lv.getBiome(new BlockPos(x.farX(), 64, x.farZ())).unwrapKey().map(k -> k.location().toString()).orElse("?");
                    String pal = io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.Palette.of(biome).name();
                    if (palettes.contains(pal) && cl != c) continue;
                    BlockPos core = null, vault = null;
                    for (int cx = -2; cx <= 2; cx++)
                        for (int cz = -2; cz <= 2; cz++) lv.getChunk((x.farX() >> 4) + cx, (x.farZ() >> 4) + cz);
                    int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(lv, Heightmap.Types.MOTION_BLOCKING, x.farX(), x.farZ());
                    for (BlockPos q : BlockPos.betweenClosed(new BlockPos(x.farX() - 26, top - 12, x.farZ() - 26), new BlockPos(x.farX() + 26, top + 8, x.farZ() + 26))) {
                        if (core == null && lv.getBlockState(q).is(ModDungeons.TRIAL_CORE.get())) core = q.immutable();
                        if (vault == null && lv.getBlockState(q).is(ModDungeons.TRIAL_VAULT.get())) vault = q.immutable();
                    }
                    EndOverhaul.LOGGER.info("TOUR gal dungeon {} in {} ({}): core {}, vault {}", x.ref(), biome, pal, core, vault);
                    if (core == null) continue;
                    if (palettes.contains(pal)) continue;
                    palettes.add(pal);
                    DUNGEONS.add(new Dungeon(core, vault == null ? core : vault, biome, pal));
                }
    }

    private static void dungeons(VisualPassTour.Sink sink) {
        sink.add("gal-fight-dun-find", List.of("gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> {
            gui(false);
            findDungeons();
        });
        for (int k = 0; k < 4; k++) {
            int i = k;
            sink.add("gal-fight-dun-" + k + "-go", List.of(), 220, () -> {
                if (i >= DUNGEONS.size()) return;
                var d = DUNGEONS.get(i);
                EndOverhaul.LOGGER.info("TOUR gal dungeon {}: {} {} core {}", i, d.biome(), d.palette(), d.core());
                look(end(), d.core().getX() - 20.5, d.core().getY() + 16, d.core().getZ() - 20.5, d.core().getX(), d.core().getY(), d.core().getZ());
            });
            sink.add("gal-fight-dun-" + k + "-wide", List.of(), 30, () -> {});
            sink.add("gal-fight-dun-" + k + "-core", List.of(), 40, () -> {
                if (i >= DUNGEONS.size()) return;
                var d = DUNGEONS.get(i);
                BlockPos a = d.core(), b = d.vault();
                // Between the two, a little to the side: core and vault both in view.
                double mx = (a.getX() + b.getX()) / 2.0, mz = (a.getZ() + b.getZ()) / 2.0;
                double dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ(), len = Math.max(1, Math.hypot(dx, dz));
                double sx = -dz / len, sz = dx / len;
                look(end(), mx + sx * (len * 0.6 + 2.5) + 0.5, a.getY() + 2.6, mz + sz * (len * 0.6 + 2.5) + 0.5, mx + 0.5, a.getY() + 0.6, mz + 0.5);
            });
        }
        // A keyed run under way at the first: the core lit, the first wave out on the floor.
        sink.add("gal-fight-dun-run-go", List.of(), 200, () -> {
            if (DUNGEONS.isEmpty()) return;
            var d = DUNGEONS.get(0);
            look(end(), d.core().getX() - 8.5, d.core().getY() + 3, d.core().getZ() - 8.5, d.core().getX(), d.core().getY(), d.core().getZ());
        });
        sink.add("gal-fight-dun-run", List.of("gamemode creative @s", "clear @s"), 20, () -> {
            if (DUNGEONS.isEmpty()) return;
            var d = DUNGEONS.get(0);
            var lv = end();
            var p = player();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            look(lv, d.core().getX() + 0.5, d.core().getY() + 2, d.core().getZ() + 3.5, d.core().getX() + 0.5, d.core().getY(), d.core().getZ() + 0.5);
            if (lv.getBlockEntity(d.core()) instanceof io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity be) {
                boolean ok = be.tryStart(p, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get()));
                EndOverhaul.LOGGER.info("TOUR gal dungeon run started {} theme {}", ok, be.theme());
            }
        });
        sink.add("gal-fight-dun-run-wave", List.of(), 80, () -> {
            if (DUNGEONS.isEmpty()) return;
            var d = DUNGEONS.get(0);
            look(end(), d.core().getX() - 9.5, d.core().getY() + 4, d.core().getZ() - 9.5, d.core().getX(), d.core().getY() + 1, d.core().getZ());
        });
        sink.add("gal-fight-dun-run-close", List.of(), 40, () -> {
            if (DUNGEONS.isEmpty()) return;
            var d = DUNGEONS.get(0);
            look(end(), d.core().getX() + 7.5, d.core().getY() + 2.6, d.core().getZ() - 6.5, d.core().getX(), d.core().getY() + 1, d.core().getZ());
        });
        sink.add("gal-fight-dun-done", List.of("gamemode spectator @s"), 5, null);
    }

    // ---------------------------------------------------------------- crystal towers

    private static int[] perch() {
        return DragonArena.perch(c, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
    }

    private static void towers(VisualPassTour.Sink sink) {
        long seed = server.overworld().getSeed();
        var pillars = io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(seed, c);
        int[] heights = pillars.stream().mapToInt(DragonArena.Pillar::height).toArray();
        var kinds = CrystalTowers.kinds(seed, c.cell().key(), heights, io.github.rowena151.endoverhaul.config.CrystalTowerConfig.keystones(),
                io.github.rowena151.endoverhaul.config.CrystalTowerConfig.ruinedShare());
        int[] perch = perch();
        sink.add("gal-fight-tow-go", List.of("gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true",
                END + "tp @s " + perch[0] + " 140 " + perch[1]), 200, () -> gui(false));
        for (CrystalTowers.Kind kind : CrystalTowers.Kind.values()) {
            int idx = kinds.indexOf(kind);
            if (idx < 0) continue;
            var p = pillars.get(idx);
            int x = perch[0] + p.dx(), z = perch[1] + p.dz();
            String n = "gal-fight-tow-" + kind.name().toLowerCase().replace('_', '-');
            sink.add(n, List.of(), 160, () -> {
                var lv = end();
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(lv, Heightmap.Types.MOTION_BLOCKING, x, z);
                int floor = ground(lv, perch[0], perch[1]);
                double h = Math.max(16, top - floor);
                double dx = perch[0] - x, dz = perch[1] - z, len = Math.max(1, Math.hypot(dx, dz));
                double dist = h * 0.75 + 5;
                // From the perch's side (the ladder faces it), a little off-axis.
                double ux = dx / len, uz = dz / len, sx = -uz, sz = ux;
                double cx = x + ux * dist + sx * dist * 0.25, cz = z + uz * dist + sz * dist * 0.25;
                EndOverhaul.LOGGER.info("TOUR gal tower {} at {} {} top {} floor {} height {}", kind, x, z, top, floor, p.height());
                look(lv, cx, top - h * 0.45, cz, x + 0.5, top - h * 0.5, z + 0.5);
            });
            sink.add(n + "-top", List.of(), 40, () -> {
                var lv = end();
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(lv, Heightmap.Types.MOTION_BLOCKING, x, z);
                double dx = perch[0] - x, dz = perch[1] - z, len = Math.max(1, Math.hypot(dx, dz));
                look(lv, x + dx / len * 7 + 0.5 - dz / len * 3, top + 2.5, z + dz / len * 7 + 0.5 + dx / len * 3, x + 0.5, top - 1.5, z + 0.5);
            });
        }
    }

    // ---------------------------------------------------------------- the dragon

    private static ClusterDragon dragonOf() {
        var lv = end();
        var ds = new ArrayList<ClusterDragon>();
        lv.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(ClusterDragon.class), d -> true, ds);
        return ds.isEmpty() ? null : ds.get(0);
    }

    /** Holds the dragon perched or hovering at the perch and stands the viewer at an offset, facing it. */
    private static void dragonView(double dx, double dy, double dz, boolean perched) {
        var d = dragonOf();
        if (d == null) {
            EndOverhaul.LOGGER.warn("TOUR gal no dragon");
            return;
        }
        var lv = end();
        int[] perch = perch();
        d.setNoAi(false);
        var phases = d.getPhaseManager();
        if (perched) {
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(lv, Heightmap.Types.MOTION_BLOCKING, perch[0], perch[1]);
            d.moveTo(perch[0] + 0.5, y, perch[1] + 0.5, d.getYRot(), 0);
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        } else {
            d.moveTo(perch[0] + 0.5, ground(lv, perch[0], perch[1]) + 40, perch[1] + 0.5, 0, 0);
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        }
        look(lv, d.getX() + dx, d.getY() + dy, d.getZ() + dz, d.getX(), d.getY() + 3, d.getZ());
    }

    private static void dragon(VisualPassTour.Sink sink) {
        int[] perch = perch();
        String wake = END + "endoverhaul dragon " + c.cell().i() + " " + c.cell().j() + " spawn";
        sink.add("gal-fight-dragon-wake", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "clear @s", "gamemode creative @s",
                "time set noon", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 255 true",
                END + "tp @s " + (perch[0] - 45.5) + " 120 " + (perch[1] - 45.5) + " -45 30", wake), 300, () -> gui(false));
        sink.add("gal-fight-dragon-spawn", List.of(wake, END + "kill @e[type=minecraft:enderman,distance=..200]"), 60, null);
        sink.add("gal-fight-dragon-fly-side", List.of("gamemode spectator @s"), 80, () -> dragonView(-30, 2, 4, false));
        sink.add("gal-fight-dragon-fly-side-2", List.of(), 60, () -> dragonView(-20, 4, 8, false));
        // Attacks: the tourist stands on a small deck in the air west of the perch as the target, seen from behind.
        Attack[] attacks = {Attack.GROUNDING_CHAIN, Attack.BREATH_SWEEP, Attack.ABYSS_BARRAGE, Attack.SPIRAL_BREATH, Attack.STARFALL_DIVE};
        for (Attack a : attacks) {
            String n = "gal-fight-dragon-atk-" + a.name().toLowerCase().replace('_', '-');
            sink.add(n + "-set", List.of("gamemode creative @s"), 30, () -> {
                var d = dragonOf();
                if (d == null) return;
                var lv = end();
                var p = player();
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                int gx = perch[0] - 26, gz = perch[1] - 6;
                int gy = Math.max(ground(lv, gx, gz), ground(lv, perch[0], perch[1])) + 6;
                for (int i = -3; i <= 3; i++)
                    for (int j = -3; j <= 3; j++) lv.setBlock(new BlockPos(gx + i, gy - 1, gz + j), net.minecraft.world.level.block.Blocks.END_STONE_BRICKS.defaultBlockState(), 2);
                d.moveTo(perch[0] + 0.5, gy + 14, perch[1] + 0.5, 0, 0);
                d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
                look(lv, gx + 0.5, gy, gz + 0.5, d.getX(), d.getY() + 2, d.getZ());
                camera(CameraType.THIRD_PERSON_BACK);
            });
            sink.add(n, List.of(), 20, () -> {
                var d = dragonOf();
                if (d == null) return;
                boolean ok = d.attacks().startForTests(end(), a, player());
                EndOverhaul.LOGGER.info("TOUR gal attack {} started {}", a, ok);
            });
            sink.add(n + "-b", List.of(), 15, null);
            sink.add(n + "-c", List.of(), 15, null);
            sink.add(n + "-d", List.of(), 20, null);
        }
        sink.add("gal-fight-dragon-atk-end", List.of("gamemode spectator @s"), 5, () -> camera(CameraType.FIRST_PERSON));
        // The model up close: a fresh NoAI dragon in each pose over a deck out in the void (it leaves on its 100th tick).
        Satellite s = l.nearestSatellite(0, 0);
        int mx = s.x() * e + 260, my = 120, mz = s.z() * e;
        sink.add("gal-fight-dragon-model-go", List.of("gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true", END + "tp @s " + (mx + 20.5) + " " + (my + 6) + " " + (mz + 0.5) + " 90 8"), 200, null);
        sink.add("gal-fight-dragon-model-deck", List.of(END + "fill " + (mx - 9) + " " + my + " " + (mz - 7) + " " + (mx + 9) + " " + my + " " + (mz + 7) + " minecraft:obsidian",
                END + "fill " + (mx - 9) + " " + (my + 1) + " " + (mz - 7) + " " + (mx + 9) + " " + (my + 30) + " " + (mz + 7) + " minecraft:air"), 20, null);
        Object[][] poses = {{"perch_idle", "side", 40}, {"perch_idle", "front", 40}, {"perch_roar", "front", 50}, {"perch_wing_stretch", "34", 60},
                {"hover", "34", 40}, {"fly", "side", 30}, {"breath", "34", 60}, {"charge_windup", "front", 40}};
        for (Object[] po : poses) {
            String clip = (String) po[0], view = (String) po[1];
            boolean air = !clip.startsWith("perch");
            double dy = air ? 8 : 1;
            String fc = " facing " + (mx + 0.5) + " " + (my + dy + 2.5) + " " + (mz + 0.5);
            String cam = switch (view) {
                case "side" -> END + "tp @s " + (mx + 12.5) + " " + (my + dy + 3) + " " + (mz + 0.5) + fc;
                case "front" -> END + "tp @s " + (mx + 1.5) + " " + (my + dy + 3.5) + " " + (mz - 9.5) + fc;
                default -> END + "tp @s " + (mx + 8.5) + " " + (my + dy + 4) + " " + (mz - 7.5) + fc;
            };
            sink.add("gal-fight-dragon-model-" + clip + "-" + view, List.of(END + "kill @e[type=endoverhaul:cluster_dragon,distance=..60]",
                    END + "summon endoverhaul:cluster_dragon " + (mx + 0.5) + " " + (my + dy + ClusterDragon.DROP) + " " + (mz + 0.5)
                            + " {NoAI:1b,PersistenceRequired:1b,CustomName:'\"anim:" + clip + "\"'}", cam), (Integer) po[2], null);
        }
        sink.add("gal-fight-dragon-model-clear", List.of(END + "kill @e[type=endoverhaul:cluster_dragon,distance=..60]"), 5, null);
        sink.add("gal-fight-dragon-done", List.of("gamemode spectator @s"), 5, () -> camera(CameraType.FIRST_PERSON));
    }

    // ---------------------------------------------------------------- creature line-ups

    private static final int SX = 6000, SY = 230, SZ = 6000;

    private static void row(List<String> out, int z, Object[][] mobs) {
        for (Object[] m : mobs) {
            double x = SX + ((Number) m[1]).doubleValue();
            String extra = m.length > 2 ? (String) m[2] : "";
            out.add(OW + "summon endoverhaul:" + m[0] + " " + x + " " + (SY + 1) + " " + (z + 0.5)
                    + " {PersistenceRequired:1b,NoAI:1b,Silent:1b,Rotation:[180f,0f]" + extra + ",Tags:[\"galf\"]}");
        }
    }

    private static void lineup(VisualPassTour.Sink sink, String name, int z, double half, double camBack, double camUp, Object[][] mobs, double[][] closes) {
        List<String> build = new ArrayList<>(List.of(OW + "kill @e[tag=galf]",
                OW + "fill " + (SX - 18) + " " + SY + " " + (z - 6) + " " + (SX + 18) + " " + SY + " " + (z + 6) + " minecraft:end_stone_bricks",
                OW + "fill " + (SX - 18) + " " + (SY + 1) + " " + (z - 6) + " " + (SX + 18) + " " + (SY + 12) + " " + (z + 6) + " minecraft:air"));
        row(build, z, mobs);
        sink.add("gal-fight-mob-" + name + "-go", List.of(OW + "tp @s " + SX + " " + (SY + 4) + " " + (z - 10)), 80, null);
        sink.add("gal-fight-mob-" + name + "-build", build, 40, null);
        sink.add("gal-fight-mob-" + name, List.of(), 40, () -> look(server.overworld(), SX + 0.5, SY + camUp, z - camBack, SX + 0.5, SY + 1.2, z + 0.5));
        int k = 0;
        for (double[] cl : closes) {
            double cx = SX + cl[0];
            sink.add("gal-fight-mob-" + name + "-close-" + (k++), List.of(), 30,
                    () -> look(server.overworld(), cx, SY + cl[2], z - cl[1], cx, SY + cl[3], z + 0.5));
        }
    }

    private static void mobs(VisualPassTour.Sink sink) {
        sink.add("gal-fight-mob-go", List.of("gamemode spectator @s", "time set noon", "weather clear", "effect clear @s", OW + "kill @e[tag=galf]",
                OW + "tp @s " + (SX + 0.5) + " " + (SY + 6) + " " + (SZ - 12.5) + " 0 15"), 200, () -> gui(false));
        lineup(sink, "gentle", SZ, 13, 7.0, 2.4, new Object[][] {{"scutter", -10.5}, {"shardmole", -8.2}, {"chorus_moth", -6, ",NoGravity:1b"}, {"tear_frog", -3.8},
                {"breath_grazer", -0.8}, {"void_drifter", 2.6}, {"puffwisp", 5.2, ",NoGravity:1b"}, {"void_mote", 7.2, ",NoGravity:1b"},
                {"vaulter", 9.8}, {"chorus_crawler", 12.4}}, new double[][] {{-7, 3.0, 1.4, 0.7}, {1.5, 3.6, 2.0, 1.2}, {9.5, 3.4, 1.9, 1.0}});
        lineup(sink, "hostile", SZ + 30, 14, 8.0, 2.8, new Object[][] {{"hollow", -12.5}, {"peeled", -10}, {"aberrant_enderman", -7.5}, {"seam_crawler", -4.8},
                {"chainbound_crawler", -2.2}, {"chime_crawler", 0.4}, {"shellless_shulker", 2.8}, {"shellward", 5.4, ",Awake:1b"}, {"tear_cube", 8, ",Size:1"},
                {"ingestor", 10.8}, {"end_brewer", 13.6}}, new double[][] {{-10, 3.6, 2.2, 1.6}, {-1, 3.2, 1.6, 0.8}, {9.5, 3.6, 2.2, 1.2}});
        lineup(sink, "big", SZ + 60, 15, 11.0, 4.0, new Object[][] {{"custodian", -12.5}, {"threshold_keeper", -6.5, ",Phase:1"}, {"onlooker", -1.5},
                {"young_dragon", 3}, {"wyrm", 7.5}, {"elder_wyrm", 13}}, new double[][] {{-9.5, 6.0, 3.0, 2.0}, {1, 5.5, 2.4, 1.2}, {10.5, 7.0, 3.2, 1.5}});
    }

    // ---------------------------------------------------------------- items

    private static final int IX = 6100, IY = 230, IZ = 6000;

    private static void items(VisualPassTour.Sink sink) {
        sink.add("gal-fight-item-go", List.of("gamemode spectator @s", "time set noon", "effect clear @s",
                OW + "tp @s " + (IX + 0.5) + " " + (IY + 3) + " " + (IZ - 6.5) + " 0 0"), 160, () -> gui(false));
        List<String> b = new ArrayList<>(List.of(OW + "kill @e[tag=galfi]",
                OW + "fill " + (IX - 8) + " " + (IY - 1) + " " + (IZ - 10) + " " + (IX + 8) + " " + (IY - 1) + " " + (IZ + 2) + " minecraft:end_stone_bricks",
                OW + "fill " + (IX - 8) + " " + IY + " " + (IZ - 10) + " " + (IX + 8) + " " + (IY + 8) + " " + IZ + " minecraft:air",
                OW + "fill " + (IX - 4) + " " + IY + " " + (IZ + 1) + " " + (IX + 4) + " " + (IY + 4) + " " + (IZ + 1) + " minecraft:purpur_block"));
        String[] row0 = {"trial_key", "swingline", "amethyst_spyglass", "end_guide", "sealed_first_liquid", "first_liquid"};
        String[] row1 = {"dragon_scale", "dragon_heart", "draconic_compass", "drifting_ender_eye", "wing_membrane", "dragonwing_elytra"};
        String[] row2 = {"hoard_crystal", "gravity_crystal", "rift_gate", "tuning_fork", "architectural_fragment", "wyrm_scale"};
        String[][] rows = {row0, row1, row2};
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < 6; i++)
                b.add(OW + "summon minecraft:glow_item_frame " + (IX - 3 + i + (i >= 3 ? 1 : 0)) + " " + (IY + 3 - r) + " " + IZ
                        + " {Facing:2b,Fixed:1b,Invisible:0b,Tags:[\"galfi\"],Item:{id:\"endoverhaul:" + rows[r][i] + "\",count:1}}");
        // Blocks: the Trial Core (idle, active), the Trial Vault, a sealed Rift Gate, on a plinth to the side.
        int bz = IZ - 7;
        b.add(OW + "setblock " + (IX - 4) + " " + IY + " " + bz + " endoverhaul:trial_core");
        b.add(OW + "setblock " + (IX - 2) + " " + IY + " " + bz + " endoverhaul:trial_core[state=active]");
        b.add(OW + "setblock " + IX + " " + IY + " " + bz + " endoverhaul:trial_core[state=cooling]");
        b.add(OW + "setblock " + (IX + 2) + " " + IY + " " + bz + " endoverhaul:trial_vault");
        b.add(OW + "setblock " + (IX + 4) + " " + IY + " " + bz + " endoverhaul:rift_gate[chained=true]");
        b.add(OW + "tp @s " + (IX + 0.5) + " " + (IY + 2.5) + " " + (IZ - 4.2) + " 0 0");
        sink.add("gal-fight-item-build", b, 60, null);
        sink.add("gal-fight-item-frames", List.of(OW + "tp @s " + (IX + 0.5) + " " + (IY + 2.1) + " " + (IZ - 2.9) + " 0 3"), 40, null);
        sink.add("gal-fight-item-blocks", List.of(OW + "tp @s " + (IX + 0.5) + " " + (IY + 2.0) + " " + (bz - 4.6) + " 0 20"), 40, null);
        // Held, first person: the Amethyst Spyglass and the Swingline (with the hand drawn, so the GUI shows).
        sink.add("gal-fight-item-held-spyglass", List.of("gamemode creative @s", "clear @s", "item replace entity @s weapon.mainhand with endoverhaul:amethyst_spyglass",
                OW + "tp @s " + (IX + 0.5) + " " + (IY + 0.0) + " " + (IZ - 9.5) + " 0 10"), 60, () -> {
            gui(true);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN));
        });
        sink.add("gal-fight-item-held-swingline", List.of("item replace entity @s weapon.mainhand with endoverhaul:swingline"), 30, null);
        sink.add("gal-fight-item-held-guide", List.of("item replace entity @s weapon.mainhand with endoverhaul:end_guide"), 30, null);
        sink.add("gal-fight-item-done", List.of("clear @s", "gamemode spectator @s"), 5, () -> gui(false));
    }

    // ---------------------------------------------------------------- the Swingline in use

    private static final int WX = 6200, WY = 200, WZ = 6000;

    private static void swing(VisualPassTour.Sink sink) {
        sink.add("gal-fight-swing-go", List.of("gamemode spectator @s", "time set noon", "effect clear @s",
                OW + "tp @s " + (WX + 0.5) + " " + (WY + 10) + " " + (WZ - 20.5) + " 0 10"), 160, () -> gui(false));
        List<String> b = new ArrayList<>(List.of(
                OW + "fill " + (WX - 12) + " " + WY + " " + (WZ - 12) + " " + (WX + 12) + " " + WY + " " + (WZ + 12) + " minecraft:end_stone",
                // An arch: two legs and a lintel 16 up, the rope's anchor.
                OW + "fill " + (WX - 6) + " " + (WY + 1) + " " + (WZ + 3) + " " + (WX - 5) + " " + (WY + 16) + " " + (WZ + 4) + " minecraft:purpur_pillar",
                OW + "fill " + (WX + 5) + " " + (WY + 1) + " " + (WZ + 3) + " " + (WX + 6) + " " + (WY + 16) + " " + (WZ + 4) + " minecraft:purpur_pillar",
                OW + "fill " + (WX - 6) + " " + (WY + 17) + " " + (WZ + 2) + " " + (WX + 6) + " " + (WY + 18) + " " + (WZ + 5) + " minecraft:purpur_block"));
        sink.add("gal-fight-swing-build", b, 40, null);
        sink.add("gal-fight-swing-cast", List.of("gamemode survival @s", "clear @s", "effect give @s minecraft:resistance infinite 255 true",
                "item replace entity @s weapon.mainhand with endoverhaul:swingline"), 4, () -> {
            var p = player();
            var ow = server.overworld();
            look(ow, WX + 0.5, WY + 7, WZ - 4.5, WX + 0.5, WY + 16.9, WZ + 3.5);
            camera(CameraType.THIRD_PERSON_BACK);
        });
        sink.add("gal-fight-swing-throw", List.of(), 12, () -> {
            var p = player();
            var h = io.github.rowena151.endoverhaul.swing.SwingHook.cast(server.overworld(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            EndOverhaul.LOGGER.info("TOUR gal swing hook cast {}", h);
        });
        sink.add("gal-fight-swing-a", List.of(), 10, () -> camera(CameraType.THIRD_PERSON_BACK));
        sink.add("gal-fight-swing-b", List.of(), 10, () -> camera(CameraType.THIRD_PERSON_FRONT));
        sink.add("gal-fight-swing-c", List.of(), 12, null);
        sink.add("gal-fight-swing-d", List.of(), 12, () -> {
            var h = io.github.rowena151.endoverhaul.swing.SwingHook.latchedOf(player());
            EndOverhaul.LOGGER.info("TOUR gal swing latched {}", h);
        });
        sink.add("gal-fight-swing-done", List.of("clear @s", "gamemode spectator @s"), 5, () -> camera(CameraType.FIRST_PERSON));
    }
}
