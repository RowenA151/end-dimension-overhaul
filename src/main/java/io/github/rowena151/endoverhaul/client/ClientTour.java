package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev-only automated look around, for checking rendering without a person at the keyboard (e.g. under Xvfb).
 * Enabled with {@code -Dendoverhaul.clientTour=true} (see the {@code tourClient} run): once a singleplayer world is
 * loaded it runs commands to move between the mod's landmarks, waits for chunks to draw, screenshots each stop into
 * {@code screenshots/}, then quits.
 */
public final class ClientTour {
    /** Whether a stop group is asked for: some ENDOVERHAUL_TOUR_ONLY prefix starts with {@code group}'s name. */
    private static boolean has(List<String> onlys, String group) {
        return onlys.stream().anyMatch(o -> o.startsWith(group));
    }

    /** The first ENDOVERHAUL_TOUR_ONLY prefix of {@code group}, for the tours that pick sub-stops from it. */
    private static String first(List<String> onlys, String group) {
        return onlys.stream().filter(o -> o.startsWith(group)).findFirst().orElse(group);
    }

    private record Stop(String name, List<String> commands, int waitTicks, Runnable action) {
        Stop(String name, List<String> commands, int waitTicks) {
            this(name, commands, waitTicks, null);
        }
    }

    private static final List<Stop> STOPS = new ArrayList<>();
    private static int index = -1, timer, startDelay = 200;

    private ClientTour() {}

    public static void registerIfEnabled() {
        if (!Boolean.getBoolean("endoverhaul.clientTour")) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        // The terrain fog each shot was taken with, after every mod's say (receives cancelled events too).
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, (net.neoforged.neoforge.client.event.ViewportEvent.RenderFog e) -> {
            if (e.getMode() == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) lastFog = e.getFarPlaneDistance();
        });
    }

    private static float lastFog;

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        if (index < 0) {
            // A fresh world drops the player in survival, where it can fall and die before the first stop: a dead
            // player ignores every teleport. Respawn if need be, and tour as a spectator from the first tick.
            if (mc.player.isDeadOrDying()) {
                mc.player.respawn();
                return;
            }
            var uuid = mc.player.getUUID();
            var server = mc.getSingleplayerServer();
            server.executeBlocking(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                if (p != null && !p.isSpectator()) p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            });
        }
        if (startDelay-- > 0 || index >= STOPS.size()) return; // done: the client takes a few ticks to stop
        if (index < 0) {
            plan(mc);
            index = 0;
            run(mc, STOPS.get(0));
            return;
        }
        Runnable each = perTick;
        if (each != null) mc.getSingleplayerServer().execute(each);
        if (--timer > 0) return;
        Stop s = STOPS.get(index);
        // Read now: the callback runs on the IO pool after the next stop has begun (and after mc.stop() on the last).
        float fog = lastFog, yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
        int renderDist = mc.options.getEffectiveRenderDistance() * 16;
        var camera = mc.gameRenderer.getMainCamera().getPosition();
        LampCount.log(s.name(), 8);
        String near = BlockAir.report();
        Screenshot.grab(mc.gameDirectory, "tour-" + (index + 1) + "-" + s.name() + ".png", mc.getMainRenderTarget(),
                c -> EndOverhaul.LOGGER.info("TOUR {} (fog far plane {}, render distance {}, camera {} yaw {} pitch {}) near{}", c.getString(), fog,
                        renderDist, camera, yaw, pitch, near));
        if (++index >= STOPS.size()) {
            EndOverhaul.LOGGER.info("TOUR DONE");
            mc.stop();
            return;
        }
        run(mc, STOPS.get(index));
    }

    /** Dev: holds the cluster dragon in place (hovering, or perched if asked) and stands the viewer at an offset from
     *  it, facing it. Not NoAI: a NoAI dragon's client copy never takes position updates. */
    private static int[] fogEdge;

    private static net.minecraft.core.BlockPos bloomAt;

    /** Takes the tourist to the Chorus Grove nearest the perch. */
    private static void bloomGrove(int[] perch) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var end = server.getLevel(net.minecraft.world.level.Level.END);
            var grove = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("chorus_grove"));
            var at = end.findClosestBiome3d(b -> b.is(grove), new net.minecraft.core.BlockPos(perch[0], 70, perch[1]), 3200, 32, 64);
            if (at == null) {
                io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.warn("TOUR no Chorus Grove near the perch");
                return;
            }
            server.getPlayerList().getPlayers().get(0).teleportTo(end, at.getFirst().getX() + 0.5, 110, at.getFirst().getZ() + 0.5, 0, 60);
        });
    }

    /** The open Breathbloom nearest the tourist with level ground beside it gets an Ingestor ready to pour, and the tourist a side view. */
    private static void bloomIngestor() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            var end = p.serverLevel();
            var blooms = end.getPoiManager().findAllClosestFirstWithType(h -> h.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM_POI_TYPE.getKey()), b -> true,
                    p.blockPosition(), 128, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(com.mojang.datafixers.util.Pair::getSecond).toList();
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR {} Breathblooms near", blooms.size());
            for (var b : blooms) {
                if (!io.github.rowena151.endoverhaul.brewer.CultureBloomBlock.takes(end, b)) continue;
                boolean level = true;
                for (int dx = -5; dx <= 2 && level; dx++) for (int dz = -5; dz <= 1 && level; dz++) {
                    var q = b.offset(dx, 0, dz);
                    level = end.getBlockState(q).getCollisionShape(end, q).isEmpty() && end.getBlockState(q.above()).getCollisionShape(end, q.above()).isEmpty()
                            && end.getBlockState(q.above(2)).getCollisionShape(end, q.above(2)).isEmpty() && end.getBlockState(q.below()).isSolid();
                }
                // The one it will pick: no other as near to where it stands.
                var stand = b.offset(-3, 0, 0);
                if (!level || blooms.stream().anyMatch(o -> !o.equals(b) && o.distSqr(stand) <= 10)) continue;
                bloomAt = b;
                var i = io.github.rowena151.endoverhaul.registry.ModBrewer.INGESTOR.get().create(end);
                var tag = i.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                tag.putInt("Stock", 3);
                tag.put("Seed", new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLAZE_POWDER).save(end.registryAccess()));
                i.load(tag);
                i.setNoAi(true);
                i.setPersistenceRequired();
                i.moveTo(b.getX() - 2.7, b.getY(), b.getZ() + 0.5, -90, 0);
                i.yBodyRot = i.yHeadRot = -90;
                end.addFreshEntity(i);
                p.teleportTo(end, b.getX() + 0.6, b.getY() + 0.2, b.getZ() - 3.6, 14, 8);
                return;
            }
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.warn("TOUR no open Breathbloom on level ground");
        });
    }

    /** Right up to the bloom it poured into. */
    private static void bloomClose() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            if (bloomAt != null) p.teleportTo(p.serverLevel(), bloomAt.getX() + 0.9, bloomAt.getY() - 0.1, bloomAt.getZ() - 1.2, 14, 32);
        });
    }

    /** From the perch west to where the island ends; stand 8 blocks inside it, or fly 28 out past it, looking out. */
    private static void fogEdge(int[] perch, boolean out) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var end = server.getLevel(net.minecraft.world.level.Level.END);
            if (fogEdge == null) {
                int x = perch[0], z = perch[1], ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                for (int step = 0; step < 200; step++, x -= 4) {
                    end.getChunk(x >> 4, z >> 4);
                    int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (y < 10) break;
                    ground = y;
                }
                fogEdge = new int[] {x, ground, z};
            }
            var p = server.getPlayerList().getPlayers().get(0);
            double x = out ? fogEdge[0] - 28 : fogEdge[0] + 12;
            double y = out ? fogEdge[1] + 3 : io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) x, fogEdge[2]) + 1.6;
            p.teleportTo(end, x + 0.5, y, fogEdge[2] + 0.5, 90.0F, 5.0F);
        });
    }

    /**
     * Stands the tourist over a seam mouth, looking down into it; or, with {@code cache}, on the cave floor in front of a
     * sealed cache's Polished Void Slate mark, facing it. A copied tour world's chunks are already generated, so this
     * generates fresh chunks round the Eyrie of the cluster at {@code (fx, fz)} (the feature records what it cuts, see
     * {@link io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature#MOUTHS}) until it has one with room for the view.
     */
    private static void seamView(int fx, int fz, boolean cache) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        var end = server.getLevel(net.minecraft.world.level.Level.END);
        var p = server.getPlayerList().getPlayers().get(0);
        var hm = net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        int cx = fx >> 4, cz = fz >> 4;
        for (int ring = 0; ring <= 14; ring++) {
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++)
                    if (Math.max(Math.abs(i), Math.abs(j)) == ring) end.getChunk(cx + i, cz + j);
            if (!cache)
                for (BlockPos m : io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.MOUTHS) {
                    int x = m.getX(), z = m.getZ(), rim = end.getHeight(hm, x - 3, z);
                    BlockPos cam = BlockPos.containing(x - 5.5, rim + 7.6, z - 5.5);
                    if (end.getHeight(hm, x, z) > m.getY() + 1 || !end.getBlockState(cam).isAir()) continue;
                    p.teleportTo(end, x - 5.5, rim + 6, z - 5.5, -45.0F, 40.0F);
                    EndOverhaul.LOGGER.info("TOUR seam mouth at {} (rim {})", m, rim);
                    return;
                }
            else
                for (BlockPos pot : io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES) {
                    var st = end.getBlockState(pot);
                    if (!st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) continue;
                    var facing = st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
                    // Caches sit in tight deep cracks: open a viewing room in front of the mark (plain stone only, so its
                    // sacs stay), 1 to 5 blocks out, 3 wide and 3 tall from the mark's level.
                    var side = facing.getClockWise();
                    BlockPos mark = pot.relative(facing);
                    for (int k = 1; k <= 5; k++)
                        for (int w = -1; w <= 1; w++)
                            for (int y = 0; y <= 2; y++) {
                                BlockPos q = mark.relative(facing, k).relative(side, w).above(y);
                                if (io.github.rowena151.endoverhaul.crawler.SeamCaches.stone(end, q)) end.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                            }
                    BlockPos eye = mark.relative(facing, 4);
                    p.teleportTo(end, eye.getX() + 0.5, eye.getY(), eye.getZ() + 0.5, facing.getOpposite().toYRot(), 8.0F);
                    EndOverhaul.LOGGER.info("TOUR seam cache at {} facing {}, seen from {}: mark {}, under it {}, pot {}", pot, facing, eye, end.getBlockState(mark),
                            end.getBlockState(mark.below()), end.getBlockState(pot));
                    return;
                }
        }
        EndOverhaul.LOGGER.info("TOUR no seam {} found round {} {} ({} mouths, {} caches noted: {})", cache ? "cache" : "mouth", fx, fz,
                io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.MOUTHS.size(), io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES.size(), io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES);
    }

    private static void boxView(int[] perch, double dx, double dy, double dz, boolean perched, boolean wild) {
        Minecraft.getInstance().getEntityRenderDispatcher().setRenderHitBoxes(true);
        for (var d : Minecraft.getInstance().getSingleplayerServer().getLevel(net.minecraft.world.level.Level.END).getEntities(
                net.minecraft.world.level.entity.EntityTypeTest.forClass(io.github.rowena151.endoverhaul.dragon.ClusterDragon.class), d -> true)) if (d.isWild() != wild) d.setWild(wild ? 1 : 0);
        dragonView(perch, dx, dy, dz, perched);
    }

    private static void dragonView(int[] perch, double dx, double dy, double dz, boolean perched) {
        var end = Minecraft.getInstance().getSingleplayerServer().getLevel(net.minecraft.world.level.Level.END);
        var dragons = new ArrayList<io.github.rowena151.endoverhaul.dragon.ClusterDragon>();
        end.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(io.github.rowena151.endoverhaul.dragon.ClusterDragon.class), d -> true, dragons);
        if (dragons.isEmpty()) return;
        var d = dragons.get(0);
        d.setNoAi(false); // an older run may have saved it NoAI
        var phases = d.getPhaseManager();
        if (perched) {
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, perch[0], perch[1]);
            d.moveTo(perch[0] + 0.5, y, perch[1] + 0.5, d.getYRot(), 0);
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        } else {
            d.moveTo(perch[0] + 0.5, 175, perch[1] + 0.5, 0, 0); // clear air, facing north
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        }
        var player = player0();
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        double x = d.getX() + dx, y = d.getY() + dy, z = d.getZ() + dz;
        double lx = d.getX() - x, ly = d.getY() + 3 - y, lz = d.getZ() - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        player.teleportTo(end, x, y, z, yaw, pitch);
    }

    /** The touring player, captured on the render thread (stops run on the server thread). */
    private static java.util.UUID tourist;

    private static net.minecraft.server.level.ServerPlayer player0() {
        return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayer(tourist);
    }

    /** Run on the server thread every tick of the current stop (set by its action), as a player tracking something would. */
    private static volatile Runnable perTick;

    /** For a stop's action: run {@code r} on the server thread every tick until the next stop. */
    static void eachTick(Runnable r) {
        perTick = r;
    }

    /** The stop has shown all it has to: on to the next within {@code ticks}. */
    static void soon(int ticks) {
        Minecraft.getInstance().execute(() -> timer = Math.min(timer, ticks));
    }

    private static void run(Minecraft mc, Stop s) {
        perTick = null;
        EndOverhaul.LOGGER.info("TOUR stop {}: {}", s.name(), s.commands());
        var server = mc.getSingleplayerServer();
        var uuid = tourist = mc.player.getUUID();
        // On the server thread: entities added from the render thread race the server's entity tracker and can
        // never reach the client (the Cluster Dragon didn't).
        server.executeBlocking(() -> {
            var player = server.getPlayerList().getPlayer(uuid);
            var src = player.createCommandSourceStack().withPermission(4);
            if (s.action() != null) s.action().run();
            for (String c : s.commands()) server.getCommands().performPrefixedCommand(src, c);
        });
        timer = s.waitTicks();
    }

    /** Every loaded Cluster Dragon in the End. */
    private static List<io.github.rowena151.endoverhaul.dragon.ClusterDragon> dragons() {
        var found = new ArrayList<io.github.rowena151.endoverhaul.dragon.ClusterDragon>();
        Minecraft.getInstance().getSingleplayerServer().getLevel(Level.END).getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(
                io.github.rowena151.endoverhaul.dragon.ClusterDragon.class), d -> true, found);
        return found;
    }

    /** A new dragon seen from beside its nest: high on its circle, coming down, settling; then killed in the air and flying home to die. */
    private static void arriveStops(ClusterLattice l, Cluster c, String end) {
        int e = l.settings().endScale();
        int[] perch = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(c, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
        String dragon = "@e[type=endoverhaul:cluster_dragon,limit=1]";
        // a player, not a spectator, or it would never come down: put back in the air each stop, drifting a little between
        String look = end + "tp @s " + (perch[0] - 26) + " 100 " + (perch[1] - 26) + " facing entity " + dragon;
        STOPS.add(new Stop("arrive-go", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "clear @s", "gamerule sendCommandFeedback false",
                "gamemode creative @s", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:slow_falling infinite 0 true",
                end + "tp @s " + (perch[0] - 26) + " 110 " + (perch[1] - 26) + " -45 0"), 200));
        // the one that came while the land loaded has settled by now: send it off and watch the next one from the start
        STOPS.add(new Stop("arrive-clear", List.of(), 5, () -> dragons().forEach(net.minecraft.world.entity.Entity::discard)));
        STOPS.add(new Stop("arrive-spawn", List.of(end + "endoverhaul dragon " + c.cell().i() + " " + c.cell().j() + " spawn"), 5));
        for (int i = 0; i < 22; i++) STOPS.add(new Stop("arrive-" + (char) ('a' + i), List.of(look), 20));
        STOPS.add(new Stop("arrive-up", List.of(), 10, () -> {
            for (var d : dragons()) {
                d.moveTo(perch[0] + 40, 130, perch[1] + 30, 0, 0);
                d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
            }
        }));
        STOPS.add(new Stop("arrive-killed", List.of(end + "damage " + dragon + " 100000 minecraft:player_attack by @s", look), 10));
        for (int i = 0; i < 6; i++) STOPS.add(new Stop("arrive-killed-" + (char) ('a' + i), List.of(look), 20));
    }

    /**
     * The offshoot dungeon islands round the spawn cluster's satellites (the far ends of their DUNGEON gates): each arena
     * from above and from its side, to see it sit in its island (P3-1 of the Dec 21 audit).
     */
    private static void dungeonStops(net.minecraft.server.MinecraftServer server, ClusterLattice l, String end) {
        ServerLevel endL = server.getLevel(Level.END);
        int r = io.github.rowena151.endoverhaul.config.DungeonConfig.islandRadius(), n = 0;
        for (Satellite s : l.cluster(0, 0).satellites())
            for (var x : io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, s)) {
                if (x.kind() != io.github.rowena151.endoverhaul.rift.RiftExtras.Kind.DUNGEON || n >= 3) continue;
                double dx = x.farX() - x.nearX(), dz = x.farZ() - x.nearZ(), len = Math.max(1, Math.hypot(dx, dz));
                int cx = x.farX() + (int) Math.round(dx / len * (r - 2)), cz = x.farZ() + (int) Math.round(dz / len * (r - 2));
                endL.getChunk(cx >> 4, cz >> 4, ChunkStatus.FULL, true);
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(endL, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
                n++;
                String face = " facing " + (cx + 0.5) + " " + y + " " + (cz + 0.5);
                STOPS.add(new Stop("dungeon" + n + "-above", List.of("gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true",
                        end + "tp @s " + (cx - 16.5) + " " + (y + 22) + " " + (cz - 16.5) + face), 260));
                STOPS.add(new Stop("dungeon" + n + "-side", List.of(end + "tp @s " + (cx + 30.5) + " " + (y + 6) + " " + (cz + 8.5) + face), 160));
                STOPS.add(new Stop("dungeon" + n + "-floor", List.of(end + "tp @s " + (cx + 0.5 - dx / len * 14) + " " + (y + 1.5) + " " + (cz + 0.5 - dz / len * 14)
                        + " facing " + (cx + 0.5) + " " + (y + 1) + " " + (cz + 0.5)), 120));
            }
    }

    /** Works out coordinates on the server thread's data (read-only lookups plus forced chunk loads). */
    private static void plan(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster c = l.cluster(0, 0);
        Satellite s = l.nearestSatellite(0, 0);
        ServerLevel ow = server.overworld();
        ow.getChunk(s.x() >> 4, s.z() >> 4, ChunkStatus.FULL, true);
        int fy = 64;
        for (int y = ow.getMinBuildHeight(); y < ow.getMaxBuildHeight(); y++)
            if (ow.getBlockState(new BlockPos(s.x() - 1, y, s.z())).is(ModBlocks.THRESHOLD_FRAME.get())) {
                fy = y;
                break;
            }
        // Stronghold origin: frame corner is (11, 1, 42) from it.
        int ox = s.x() - 11, oy = fy - 1, oz = s.z() - 42;
        String ow1 = "execute in minecraft:overworld run ";
        String end = "execute in minecraft:the_end run ";
        List<String> base = List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "effect give @s minecraft:night_vision infinite 0 true");
        STOPS.add(new Stop("stronghold-entrance", cat(base, ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 28) + " " + (oz - 24.5) + " 0 40"), 160));
        STOPS.add(new Stop("stronghold-library", List.of(ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 3) + " " + (oz + 22.5) + " 0 15"), 100));
        STOPS.add(new Stop("stronghold-storeroom", List.of(ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 2.6) + " " + (oz + 32.5) + " 0 15"), 80));
        STOPS.add(new Stop("stronghold-frame", List.of(ow1 + "tp @s " + (ox + 12) + " " + (oy + 3.2) + " " + (oz + 39.8) + " facing "
                + (ox + 12) + " " + (oy + 1.5) + " " + (oz + 43)), 80));
        // Nothing generated is empty (structure audit ticket D): the reading table, what the map room's barrels hold.
        STOPS.add(new Stop("stronghold-table", List.of(ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 2.4) + " " + (oz + 24.2) + " facing "
                + (ox + 11.5) + " " + (oy + 1.6) + " " + (oz + 26.5)), 60));
        STOPS.add(new Stop("stronghold-loot", List.of( // the map room's barrels, on the library's floor (the rooms themselves: st-strong)
                ow1 + "loot spawn " + (ox + 10.5) + " " + (oy + 1.2) + " " + (oz + 28.5) + " loot endoverhaul:chests/threshold_survey",
                ow1 + "loot spawn " + (ox + 12.5) + " " + (oy + 1.2) + " " + (oz + 28.5) + " loot endoverhaul:chests/threshold_survey",
                ow1 + "loot spawn " + (ox + 11.5) + " " + (oy + 1.2) + " " + (oz + 29.5) + " loot endoverhaul:chests/threshold_supplies",
                ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 1.4) + " " + (oz + 26.5) + " facing " + (ox + 11.5) + " " + (oy + 1) + " " + (oz + 29.5)), 60));
        STOPS.add(new Stop("stronghold-loot-clear", List.of(ow1 + "execute as @e[type=item,distance=..40] run kill @s"), 20));
        StructTourKeeper.keeperStops(server, "keeper", (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        STOPS.add(new Stop("keeper-back", List.of(ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 2.6) + " " + (oz + 32.5) + " 0 15"), 60));
        // Overcharge (T16): the shimmer on a held tool, an overcharged potion, worn armour, and the vault room's spent altar.
        STOPS.add(new Stop("overcharge-altar", List.of("gamemode creative @s",
                ow1 + "tp @s " + (ox + 11.5) + " " + (oy + 1) + " " + (oz + 33.5) + " facing " + (ox + 14.5) + " " + (oy + 1.5) + " " + (oz + 33.5)), 60,
                () -> overchargeKit(mc, net.minecraft.client.CameraType.FIRST_PERSON)));
        STOPS.add(new Stop("overcharge-hand", List.of(ow1 + "tp @s ~ ~ ~ ~ 35"), 40, () -> overchargeKit(mc, net.minecraft.client.CameraType.FIRST_PERSON)));
        STOPS.add(new Stop("overcharge-armour", List.of(), 60, () -> overchargeKit(mc, net.minecraft.client.CameraType.THIRD_PERSON_FRONT)));
        STOPS.add(new Stop("overcharge-done", List.of("clear @s", "gamemode spectator @s"), 5,
                () -> mc.execute(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON))));
        STOPS.add(new Stop("frame-room", List.of(ow1 + "tp @s " + (ox + 12) + " " + (oy + 4) + " " + (oz + 39) + " 0 40"), 120));
        int ax = s.x() * e, az = s.z() * e;
        STOPS.add(new Stop("arrival-room", List.of("effect clear @s minecraft:night_vision", end + "tp @s " + (ax - 5.5) + " 90 " + (az - 7.5) + " -35 30"), 260));
        // A Decaying City's cracked shell beside a whole one, on a platform up in the sky over the arrival island.
        STOPS.add(new Stop("cracked-shulker", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true", "time set noon",
                end + "fill " + (ax - 3) + " 199 " + (az + 20) + " " + (ax + 3) + " 199 " + (az + 24) + " minecraft:purpur_block",
                end + "tp @s " + (ax + 0.5) + " 200.6 " + (az + 18.5) + " 0 15"), 120, () -> {
            var theEnd = Minecraft.getInstance().getSingleplayerServer().getLevel(net.minecraft.world.level.Level.END);
            for (int side = -1; side <= 1; side += 2) {
                var sh = net.minecraft.world.entity.EntityType.SHULKER.create(theEnd);
                sh.moveTo(ax + side * 1.5 + 0.5, 200, az + 22 + 0.5);
                sh.setNoAi(true);
                if (side < 0) io.github.rowena151.endoverhaul.shellless.CrackedShells.crack(sh);
                theEnd.addFreshEntity(sh);
            }
        }));
        STOPS.add(new Stop("satellite-island", List.of(end + "tp @s " + (ax - 60.5) + " 110 " + (az - 60.5) + " -45 25"), 260));
        int ex = c.centerX() * e, ez = c.centerZ() * e;
        STOPS.add(new Stop("eyrie", List.of(end + "tp @s " + (ex - 120.5) + " 150 " + (ez - 120.5) + " -45 30"), 300));
        // w6 "Seams worth the dark": a seam mouth on the Eyrie's island (a narrow hole down to a chamber), then a sealed
        // cache's void-slate mark from inside its cave. Both found on the server from the generated blocks.
        Cluster seamCluster = l.cluster(1, 0);
        int seamX = seamCluster.centerX() * e, seamZ = seamCluster.centerZ() * e;
        STOPS.add(new Stop("seam-mouth", List.of("effect give @s minecraft:night_vision infinite 0 true"), 300, () -> seamView(seamX, seamZ, false)));
        STOPS.add(new Stop("seam-cache", List.of("effect give @s minecraft:night_vision infinite 0 true"), 300, () -> seamView(seamX, seamZ, true)));
        final int SEA = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL; // the tears' surface
        STOPS.add(new Stop("void-tears", List.of(end + "tp @s " + (ex + 230.5) + " " + (SEA + 20) + " " + (ez + 0.5) + " 90 10"), 260));
        // The open sea halfway to the next cluster, where tear spires break the surface.
        Cluster c2 = l.cluster(1, 0);
        int mx = (c.centerX() + c2.centerX()) / 2 * e, mz = (c.centerZ() + c2.centerZ()) / 2 * e;
        ServerLevel seaL = server.getLevel(Level.END);
        int[] spire = null;
        for (int r = 0; r <= 4 && spire == null; r++)
            for (int cx = -r; cx <= r && spire == null; cx++)
                for (int cz = -r; cz <= r && spire == null; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) != r) continue;
                    var ch = seaL.getChunk((mx >> 4) + cx, (mz >> 4) + cz, ChunkStatus.FULL, true);
                    for (int bx = 0; bx < 16 && spire == null; bx++)
                        for (int bz = 0; bz < 16 && spire == null; bz++) {
                            BlockPos q = new BlockPos(ch.getPos().getMinBlockX() + bx, SEA + 3, ch.getPos().getMinBlockZ() + bz);
                            var st = ch.getBlockState(q);
                            if (st.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || st.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
                                    || st.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN))
                                spire = new int[] {q.getX(), q.getZ()};
                        }
                }
        if (spire == null) spire = new int[] {mx, mz};
        // A Lith on a lane found near the open sea halfway to the next cluster (the smoke test finds one there too).
        String lithSel = "@e[type=endoverhaul:lith,limit=1,sort=nearest]";
        STOPS.add(new Stop("lith-arrive", List.of(end + "tp @s " + (mx + 0.5) + " 90 " + (mz + 0.5)), 200));
        STOPS.add(new Stop("lith", List.of("execute in minecraft:the_end positioned " + mx + " 64 " + mz + " run endoverhaul lith find",
                "execute in minecraft:the_end at " + lithSel + " run tp @s ~7 ~3 ~7 facing entity " + lithSel), 160));
        STOPS.add(new Stop("lith-ride", List.of("gamemode creative @s", "ride @s mount " + lithSel), 120));
        STOPS.add(new Stop("lith-under", List.of("ride @s dismount", "gamemode spectator @s", "execute in minecraft:the_end at " + lithSel + " run tp @s ~6 ~-4 ~6 facing entity " + lithSel), 80));
        STOPS.add(new Stop("void-tears-spires", List.of(end + "tp @s " + (spire[0] - 24.5) + " " + (SEA + 14) + " " + (spire[1] + 0.5) + " -90 5"), 260));
        STOPS.add(new Stop("void-tears-spires-dark", List.of("effect clear @s minecraft:night_vision", end + "tp @s " + (spire[0] + 0.5) + " " + (SEA + 10) + " " + (spire[1] + 24.5) + " 180 0"), 200));
        // M2: the chained lattice halves, an XP Altar, every gate texture stage and the items in hand.
        ServerLevel endLevel = server.getLevel(Level.END);
        int[] sh = io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(s, e);
        int sy = gateY(endLevel, sh[0], sh[1]);
        STOPS.add(new Stop("rift-gate-arrival", List.of(end + "tp @s " + (sh[0] + 3.5) + " " + (sy + 1.6) + " " + (sh[1] + 3.5) + " 135 25"), 200));
        int[] eh = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(c, s, e);
        int ey = gateY(endLevel, eh[0], eh[1]);
        STOPS.add(new Stop("eyrie-ring", List.of(end + "tp @s " + (ex + 0.5) + " " + (ey + 16) + " " + (ez + 0.5) + " 0 90"), 240));
        var altar = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, EndOverhaul.id("xp_altar")));
        var found = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, net.minecraft.core.HolderSet.direct(altar), BlockPos.ZERO, 150, false);
        if (found != null) {
            BlockPos ap = found.getFirst(), block = ap;
            ow.getChunk(ap.getX() >> 4, ap.getZ() >> 4, ChunkStatus.FULL, true);
            search:
            for (int y = ow.getMinBuildHeight(); y < ow.getMaxBuildHeight(); y++)
                for (int dx = -2; dx <= 17; dx++) // anywhere in the start's chunk (a site steps aside off broken ground)
                    for (int dz = -2; dz <= 17; dz++) {
                        BlockPos p = ap.offset(dx, 0, dz).atY(y);
                        if (ow.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModRift.XP_ALTAR.get())) {
                            block = p;
                            break search;
                        }
                    }
            STOPS.add(new Stop("xp-altar", List.of(ow1 + "tp @s " + (block.getX() - 2.5) + " " + (block.getY() + 2.2) + " " + (block.getZ() - 2.5) + " -45 30"), 200));
            EndOverhaul.LOGGER.info("TOUR XP Altar block at {}", block);
        }
        int gy = 200;
        String at = ow1 + "setblock ";
        STOPS.add(new Stop("gate-cracks", List.of(
                ow1 + "fill " + (ox + 3) + " " + gy + " " + (oz - 15) + " " + (ox + 13) + " " + gy + " " + (oz - 13) + " minecraft:smooth_stone",
                at + (ox + 4) + " " + (gy + 1) + " " + (oz - 14) + " endoverhaul:rift_gate[chained=true]",
                at + (ox + 6) + " " + (gy + 1) + " " + (oz - 14) + " endoverhaul:rift_gate[cracks=0]",
                at + (ox + 8) + " " + (gy + 1) + " " + (oz - 14) + " endoverhaul:rift_gate[cracks=1]",
                at + (ox + 10) + " " + (gy + 1) + " " + (oz - 14) + " endoverhaul:rift_gate[cracks=2]",
                at + (ox + 12) + " " + (gy + 1) + " " + (oz - 14) + " endoverhaul:rift_gate[cracks=3]",
                ow1 + "tp @s " + (ox + 8.5) + " " + (gy + 4) + " " + (oz - 19.5) + " 0 30"), 140));
        // T8: the 3D flora, the Chain Post and the gates' star windows, on a strip of Breath Moss at night.
        int floraY = gy + 10;
        String[] flora = {"domain_coral", "bleached_domain_coral", "domain_coral_fan", "bleached_domain_coral_fan", "breathbloom[open=false]",
                "breathbloom[open=true]", "grove_sprout", "chain_post", "rift_gate[cracks=0]", "rift_gate[chained=true]"};
        List<String> bed = new ArrayList<>();
        bed.add(ow1 + "fill " + (ox + 1) + " " + floraY + " " + (oz - 16) + " " + (ox + 22) + " " + floraY + " " + (oz - 12) + " endoverhaul:breath_moss");
        bed.add(ow1 + "fill " + (ox + 1) + " " + (floraY + 1) + " " + (oz - 16) + " " + (ox + 22) + " " + (floraY + 4) + " " + (oz - 12) + " minecraft:air");
        for (int i = 0; i < flora.length; i++)
            bed.add(at + (ox + 2 + i * 2) + " " + (floraY + (flora[i].startsWith("rift_gate") ? 2 : 1)) + " " + (oz - 14) + " endoverhaul:" + flora[i]);
        bed.add(at + (ox + 2) + " " + (floraY + 1) + " " + (oz - 13) + " endoverhaul:domain_coral_wall_fan[facing=north]");
        bed.add(at + (ox + 2) + " " + (floraY + 1) + " " + (oz - 12) + " minecraft:end_stone");
        bed.add("time set 18000");
        bed.add("gamemode spectator @s");
        String floraView = ow1 + "tp @s " + (ox + 8.5) + " " + (floraY + 3.5) + " " + (oz - 19.5) + " 0 25";
        STOPS.add(new Stop("flora-models-go", List.of("gamemode spectator @s", floraView), 100)); // load the chunks first
        bed.add(floraView);
        STOPS.add(new Stop("flora-models", bed, 100));
        STOPS.add(new Stop("flora-models-right", List.of(ow1 + "tp @s " + (ox + 17.5) + " " + (floraY + 2.5) + " " + (oz - 18.0) + " 0 20"), 60));
        STOPS.add(new Stop("flora-models-right-2", List.of(), 15));
        STOPS.add(new Stop("flora-models-gates", List.of(ow1 + "tp @s " + (ox + 19.5) + " " + (floraY + 3.4) + " " + (oz - 16.8) + " 0 25"), 40));
        STOPS.add(new Stop("flora-models-post", List.of(ow1 + "tp @s " + (ox + 18.5) + " " + (floraY + 2.2) + " " + (oz - 15.5) + " 60 10"), 40));
        STOPS.add(new Stop("flora-models-close", List.of(ow1 + "tp @s " + (ox + 4.0) + " " + (floraY + 2.0) + " " + (oz - 16.5) + " 0 20"), 40));
        // End Rod uses (2026-12-16): a Wayfinder stone whose rod turns to the nearest Lattice Gate, Void Motes perched on
        // a rod, a Puffwisp roosting over a rod post. With endRods.* at 0/false (the "before") the rods are only lights.
        int rodY = gy + 20, rodZ = oz - 26;
        List<String> rods = new ArrayList<>();
        for (String t : new String[] {"void_mote", "puffwisp"}) // a kept tour world still has the last run's
            rods.add(ow1 + "kill @e[type=endoverhaul:" + t + ",x=" + (ox - 10) + ",y=" + (rodY - 10) + ",z=" + (rodZ - 20) + ",dx=40,dy=40,dz=40]");
        rods.add(ow1 + "fill " + (ox + 1) + " " + rodY + " " + (rodZ - 5) + " " + (ox + 20) + " " + rodY + " " + (rodZ + 4) + " minecraft:end_stone");
        rods.add(ow1 + "fill " + (ox + 1) + " " + (rodY + 1) + " " + (rodZ - 5) + " " + (ox + 20) + " " + (rodY + 12) + " " + (rodZ + 4) + " minecraft:air");
        rods.add(at + (ox + 4) + " " + (rodY + 1) + " " + rodZ + " minecraft:obsidian");
        rods.add(at + (ox + 4) + " " + (rodY + 2) + " " + rodZ + " minecraft:crying_obsidian");
        rods.add(at + (ox + 4) + " " + (rodY + 3) + " " + rodZ + " minecraft:end_rod[facing=up]");
        rods.add(at + (ox + 10) + " " + (rodY + 1) + " " + rodZ + " minecraft:end_rod[facing=up]");
        for (int[] m : new int[][] {{2, 2, -3}, {-1, 3, 3}, {1, 4, -2}})
            rods.add(ow1 + "summon endoverhaul:void_mote " + (ox + 10.5 + m[0]) + " " + (rodY + m[1]) + " " + (rodZ + 0.5 + m[2]) + " {PersistenceRequired:1b}");
        for (int k = 1; k <= 3; k++) rods.add(at + (ox + 16) + " " + (rodY + k) + " " + rodZ + " minecraft:end_rod[facing=up]");
        rods.add(ow1 + "summon endoverhaul:puffwisp " + (ox + 18.5) + " " + (rodY + 6) + " " + (rodZ - 6.5) + " {PersistenceRequired:1b}");
        rods.add("time set 18000");
        String rodView = ow1 + "tp @s " + (ox + 10.5) + " " + (rodY + 5.5) + " " + (rodZ - 13.5) + " 0 18";
        STOPS.add(new Stop("endrods-go", List.of("gamemode spectator @s", rodView), 100)); // load the chunks first
        rods.add(rodView);
        STOPS.add(new Stop("endrods-build", rods, 20));
        BlockPos wayRod = new BlockPos(ox + 4, rodY + 3, rodZ);
        STOPS.add(new Stop("endrods", List.of(), 600, () -> {
            var owl = Minecraft.getInstance().getSingleplayerServer().overworld();
            if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.rodWayfinderStones())
                io.github.rowena151.endoverhaul.lift.EndRodUses.orient(owl, wayRod);
        }));
        STOPS.add(new Stop("endrods-close", List.of(ow1 + "tp @s " + (ox + 10.5) + " " + (rodY + 3.2) + " " + (rodZ - 5.5) + " 0 20"), 40));
        // T10: the three Grazer colours side by side, and a Wyrm curled in a hollow (stone deck in the sky, noon).
        int cy = gy + 20;
        String sumG = ow1 + "summon endoverhaul:breath_grazer ";
        long nookAt = new BlockPos(ox + 12, cy + 1, oz - 14).asLong();
        STOPS.add(new Stop("creatures-variants-go", List.of("gamemode spectator @s", ow1 + "tp @s " + (ox + 6.5) + " " + (cy + 3) + " " + (oz - 21.5) + " 0 10"), 100));
        STOPS.add(new Stop("creatures-variants", List.of("time set noon",
                ow1 + "fill " + (ox) + " " + cy + " " + (oz - 18) + " " + (ox + 15) + " " + cy + " " + (oz - 10) + " minecraft:end_stone",
                ow1 + "fill " + (ox + 11) + " " + (cy + 1) + " " + (oz - 15) + " " + (ox + 13) + " " + (cy + 1) + " " + (oz - 13) + " minecraft:end_stone",
                ow1 + "setblock " + (ox + 12) + " " + (cy + 1) + " " + (oz - 14) + " minecraft:air",
                ow1 + "setblock " + (ox + 12) + " " + (cy + 1) + " " + (oz - 15) + " minecraft:air",
                sumG + (ox + 2.5) + " " + (cy + 2) + " " + (oz - 14.5) + " {PersistenceRequired:1b,NoAI:1b,Variant:\"violet\",Rotation:[200f,0f]}",
                sumG + (ox + 5.5) + " " + (cy + 2) + " " + (oz - 14.5) + " {PersistenceRequired:1b,NoAI:1b,Variant:\"lavender\",Rotation:[180f,0f]}",
                sumG + (ox + 8.5) + " " + (cy + 2) + " " + (oz - 14.5) + " {PersistenceRequired:1b,NoAI:1b,Variant:\"rose_gold\",Rotation:[160f,0f]}",
                ow1 + "summon endoverhaul:wyrm " + (ox + 12.5) + " " + (cy + 1) + " " + (oz - 13.5) + " {PersistenceRequired:1b,NoAI:1b,Nook:" + nookAt + "L,RestTicks:99999}",
                ow1 + "tp @s " + (ox + 6.5) + " " + (cy + 3) + " " + (oz - 21.5) + " 0 10"), 100));
        STOPS.add(new Stop("creatures-variants-wyrm", List.of(ow1 + "tp @s " + (ox + 12.5) + " " + (cy + 3.5) + " " + (oz - 17.0) + " 0 45"), 40));
        // T13a: a menagerie of the reworked creatures, each in one of its idles (NoAI still animates), two shots apart.
        int my = cy, mz0 = oz - 50; // clear of the Vaulter deck (T12) at oz - 34..-24
        String sum = ow1 + "summon endoverhaul:";
        String still = " {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}";
        STOPS.add(new Stop("menagerie-go", List.of("gamemode spectator @s", ow1 + "tp @s " + (ox + 9.5) + " " + (my + 4) + " " + (mz0 - 9.5) + " 0 15"), 100));
        STOPS.add(new Stop("menagerie", List.of("time set noon",
                ow1 + "fill " + (ox - 2) + " " + my + " " + (mz0 - 3) + " " + (ox + 22) + " " + my + " " + (mz0 + 4) + " minecraft:end_stone",
                sum + "the_first " + (ox + 0.5) + " " + (my + 1) + " " + (mz0 + 0.5) + still,
                sum + "hollow " + (ox + 3.5) + " " + (my + 1) + " " + (mz0 + 0.5) + still,
                sum + "peeled " + (ox + 6.5) + " " + (my + 1) + " " + (mz0 + 0.5) + still,
                sum + "aberrant_enderman " + (ox + 9.5) + " " + (my + 1) + " " + (mz0 + 0.5) + still,
                sum + "end_brewer " + (ox + 12.5) + " " + (my + 1) + " " + (mz0 - 1.5) + still,
                sum + "shellless_shulker " + (ox + 14.5) + " " + (my + 1) + " " + (mz0 - 1.5) + still,
                sum + "seam_crawler " + (ox + 16.5) + " " + (my + 1) + " " + (mz0 - 1.5) + still,
                sum + "tear_cube " + (ox + 19.5) + " " + (my + 1) + " " + (mz0 - 1.5) + " {PersistenceRequired:1b,NoAI:1b,Size:1}",
                sum + "void_mote " + (ox + 12.5) + " " + (my + 3) + " " + (mz0 - 2.5) + still,
                sum + "ingestor " + (ox + 17.5) + " " + (my + 1) + " " + (mz0 + 3.0) + still,
                ow1 + "tp @s " + (ox + 9.5) + " " + (my + 4) + " " + (mz0 - 9.5) + " 0 15"), 100));
        STOPS.add(new Stop("menagerie-later", List.of(), 120));
        STOPS.add(new Stop("menagerie-close", List.of(ow1 + "tp @s " + (ox + 4.5) + " " + (my + 2.5) + " " + (mz0 - 4.5) + " 0 10"), 60));
        // ETF (run the client with -PwithEtf): six of each creature side by side, so its random variants (pale, deep,
        // mottled) show, at noon and again at midnight, where the glow layers (glowmasks, ETF _e) show.
        int etfZ = oz - 150;
        String[][] etf = {{"scutter", "1.2"}, {"shardmole", "1.4"}, {"chorus_moth", "1.2"}, {"chainbound_crawler", "1.6"}, {"shellward", "1.8"},
                {"seam_crawler", "1.6"}, {"chorus_crawler", "1.0"}, {"peeled", "1.4"}, {"the_first", "1.4"}, {"hollow", "1.4"},
                {"void_drifter", "2.6"}, {"puffwisp", "2.4"}, {"wyrm", "3.5"}, {"tear_cube", "1.4"}};
        for (int i = 0; i < etf.length; i++) etfRow("etf-" + etf[i][0], ow1, etf[i][0], ox, gy + 20, etfZ - i * 12, Double.parseDouble(etf[i][1]));
        // T12: three Vaulters on a deck: at rest, half charged (four nubs lit, half an arch) and fully charged (arched, all lit).
        int vtY = gy + 20, vtZ = oz - 30;
        String sumV = ow1 + "summon endoverhaul:vaulter ";
        STOPS.add(new Stop("vaulter-go", List.of("gamemode spectator @s", ow1 + "tp @s " + (ox + 7.5) + " " + (vtY + 4) + " " + (vtZ - 9.5) + " 0 18"), 100));
        STOPS.add(new Stop("vaulter", List.of("time set noon", "kill @e[type=endoverhaul:vaulter]",
                ow1 + "fill " + ox + " " + vtY + " " + (vtZ - 4) + " " + (ox + 15) + " " + vtY + " " + (vtZ + 6) + " minecraft:end_stone",
                sumV + (ox + 2.5) + " " + (vtY + 1) + " " + (vtZ + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f],ChorusSaddle:1b}", // T17: saddled
                sumV + (ox + 7.5) + " " + (vtY + 1) + " " + (vtZ + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f],Charge:15}",
                sumV + (ox + 12.5) + " " + (vtY + 1) + " " + (vtZ + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f],Charge:30}",
                ow1 + "tp @s " + (ox + 7.5) + " " + (vtY + 4) + " " + (vtZ - 9.5) + " 0 18"), 100));
        STOPS.add(new Stop("vaulter-close", List.of(ow1 + "tp @s " + (ox + 5.0) + " " + (vtY + 2.5) + " " + (vtZ - 3.5) + " -30 15"), 40));
        // The Custodian (docs/19) in a purpur room: a First beside it for the silhouette, then Custodians held watched
        // (locked), winding up, open after a blink, and half come loose (six plates shed). Named anim:<clip> to hold a pose.
        int cuY = gy + 20, cuZ = oz - 60;
        String cuSum = ow1 + "summon endoverhaul:";
        String cuStill = " {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]%s}";
        STOPS.add(new Stop("custodian-go", List.of("gamemode spectator @s", ow1 + "tp @s " + (ox + 8.5) + " " + (cuY + 4) + " " + (cuZ - 10.5) + " 0 12"), 100,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
        STOPS.add(new Stop("custodian", List.of("time set noon", "kill @e[type=endoverhaul:custodian]", "kill @e[type=endoverhaul:the_first]",
                ow1 + "fill " + (ox - 2) + " " + cuY + " " + (cuZ - 4) + " " + (ox + 19) + " " + cuY + " " + (cuZ + 4) + " minecraft:purpur_block",
                ow1 + "fill " + (ox - 2) + " " + (cuY + 1) + " " + (cuZ + 3) + " " + (ox + 19) + " " + (cuY + 6) + " " + (cuZ + 3) + " minecraft:purpur_pillar",
                ow1 + "fill " + (ox + 1) + " " + (cuY + 2) + " " + (cuZ + 3) + " " + (ox + 2) + " " + (cuY + 4) + " " + (cuZ + 3) + " minecraft:magenta_stained_glass",
                ow1 + "fill " + (ox + 15) + " " + (cuY + 2) + " " + (cuZ + 3) + " " + (ox + 16) + " " + (cuY + 4) + " " + (cuZ + 3) + " minecraft:magenta_stained_glass",
                ow1 + "setblock " + (ox + 8) + " " + (cuY + 1) + " " + (cuZ + 2) + " endoverhaul:top_vault[facing=north]",
                cuSum + "the_first " + (ox + 0.5) + " " + (cuY + 1) + " " + (cuZ + 0.5) + String.format(cuStill, ""),
                cuSum + "custodian " + (ox + 4.5) + " " + (cuY + 1) + " " + (cuZ + 0.5) + String.format(cuStill, ",CustomName:'\"anim:idle_watched\"'"),
                cuSum + "custodian " + (ox + 9.5) + " " + (cuY + 1) + " " + (cuZ + 0.5) + String.format(cuStill, ",CustomName:'\"anim:windup\"'"),
                cuSum + "custodian " + (ox + 13.5) + " " + (cuY + 1) + " " + (cuZ + 0.5) + String.format(cuStill, ",CustomName:'\"anim:open\"'"),
                cuSum + "custodian " + (ox + 17.5) + " " + (cuY + 1) + " " + (cuZ + 0.5) + String.format(cuStill, ",CustomName:'\"anim:idle_watched\"',Shed:6"),
                ow1 + "tp @s " + (ox + 8.5) + " " + (cuY + 4) + " " + (cuZ - 10.5) + " 0 12"), 100));
        STOPS.add(new Stop("custodian-watched", List.of(ow1 + "tp @s " + (ox + 4.5) + " " + (cuY + 2.8) + " " + (cuZ - 4.5) + " 0 5"), 40));
        STOPS.add(new Stop("custodian-open", List.of(ow1 + "tp @s " + (ox + 13.5) + " " + (cuY + 2.8) + " " + (cuZ - 4.5) + " 0 5"), 40));
        STOPS.add(new Stop("custodian-face", List.of(ow1 + "tp @s " + (ox + 4.3) + " " + (cuY + 2.45) + " " + (cuZ - 1.6) + " 0 4"), 30));
        STOPS.add(new Stop("custodian-face-open", List.of(ow1 + "tp @s " + (ox + 13.3) + " " + (cuY + 2.45) + " " + (cuZ - 1.6) + " 0 4"), 30));
        STOPS.add(new Stop("custodian-night", List.of("time set midnight", ow1 + "tp @s " + (ox + 8.5) + " " + (cuY + 3.2) + " " + (cuZ - 6.5) + " 0 8"), 40));
        STOPS.add(new Stop("custodian-noon", List.of("time set noon"), 5));
        STOPS.add(new Stop("custodian-side", List.of(ow1 + "tp @s " + (ox + 7.0) + " " + (cuY + 2.6) + " " + (cuZ - 2.0) + " -60 5"), 40));
        STOPS.add(new Stop("custodian-back", List.of(ow1 + "tp @s " + (ox + 6.5) + " " + (cuY + 3.0) + " " + (cuZ + 2.4) + " 150 15"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false)));
        STOPS.add(new Stop("vaulter-night", List.of("time set midnight", ow1 + "tp @s " + (ox + 11.0) + " " + (vtY + 3.0) + " " + (vtZ - 4.0) + " 10 20"), 40));
        // docs/19: the Elder Wyrm, coiled on a deck and hovering beside it, then ridden (seen from behind and from the
        // front), then its clips in a row. High over the other decks, clear of them.
        int ewY = gy + 60, ewZ = oz - 30;
        String sumE = ow1 + "summon endoverhaul:elder_wyrm ";
        STOPS.add(new Stop("elderwyrm-go", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                ow1 + "tp @s " + (ox + 8.5) + " " + (ewY + 5) + " " + (ewZ - 13.5) + " 0 18"), 100));
        STOPS.add(new Stop("elderwyrm", List.of("time set noon", ow1 + "tp @e[type=endoverhaul:elder_wyrm] " + ox + " -200 " + ewZ, ow1 + "tp @e[tag=ewhusk] " + ox + " -200 " + ewZ, // into the void: no loot on the deck
                ow1 + "fill " + (ox - 2) + " " + ewY + " " + (ewZ - 6) + " " + (ox + 18) + " " + ewY + " " + (ewZ + 6) + " minecraft:end_stone",
                sumE + (ox + 13.5) + " " + (ewY + 1) + " " + (ewZ + 0.5) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[150f,0f],CustomName:'\"anim:curl\"'}",
                sumE + (ox + 3.5) + " " + (ewY + 4) + " " + (ewZ + 0.5) + " {PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[120f,0f],CustomName:'\"anim:hover\"'}",
                sumE + (ox + 8.5) + " " + (ewY + 8) + " " + (ewZ + 16.5) + " {PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[180f,0f],Tags:[\"ewride\"]}",
                // a stand-in rider (a Husk holding the stick) on one seen side on, to check the seat
                sumE + (ox + 32.5) + " " + (ewY + 7) + " " + (ewZ + 0.5) + " {PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[90f,0f],Passengers:[{id:\"minecraft:husk\",Tags:[\"ewhusk\"],NoAI:1b,Silent:1b,PersistenceRequired:1b,HandItems:[{id:\"endoverhaul:breathbloom_on_a_stick\",count:1},{}]}]}",
                ow1 + "tp @s " + (ox + 8.5) + " " + (ewY + 5) + " " + (ewZ - 13.5) + " 0 18"), 100,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
        STOPS.add(new Stop("elderwyrm-coiled", List.of(ow1 + "tp @s " + (ox + 11.0) + " " + (ewY + 4.5) + " " + (ewZ - 5.5) + " -20 26"), 60));
        STOPS.add(new Stop("elderwyrm-hover", List.of(ow1 + "tp @s " + (ox + 0.5) + " " + (ewY + 6.5) + " " + (ewZ - 7.0) + " 15 15"), 60));
        STOPS.add(new Stop("elderwyrm-rider-side", List.of(ow1 + "tp @s " + (ox + 30.5) + " " + (ewY + 9.0) + " " + (ewZ - 10.0) + " -10 12"), 60));
        STOPS.add(new Stop("elderwyrm-ride", List.of("gamemode creative @s", "item replace entity @s weapon.mainhand with endoverhaul:breathbloom_on_a_stick",
                ow1 + "tp @s " + (ox + 8.5) + " " + (ewY + 9) + " " + (ewZ + 16.5) + " 180 25",
                "ride @s mount @e[type=endoverhaul:elder_wyrm,tag=ewride,limit=1]"), 80,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK))));
        STOPS.add(new Stop("elderwyrm-ride-front", List.of(), 60,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT))));
        STOPS.add(new Stop("elderwyrm-ride-first", List.of(), 60,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON))));
        STOPS.add(new Stop("elderwyrm-ride-end", List.of("ride @s dismount", "item replace entity @s weapon.mainhand with minecraft:air", "gamemode spectator @s"), 5,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false)));
        animRow("elderwyrm-anim", ow1, "elder_wyrm", "", ox, ewY, ewZ + 40, 7.0, 9.0,
                "hover", "hover+carry", "swim", "swim+carry", "hover+tame", "slither", "curl", "coil", "death");
        animEnd("elderwyrm-anim");
        // The Elder Wyrm's body close up: one hanging in the air, one swimming, one stretching, one going
        // along the ground and one coiled, side on, from above and from three quarters, so a joint
        // that opens or steps shows.
        int ebZ = ewZ + 70;
        String[] ebClips = {"hover", "swim", "hover+stretch", "slither", "curl"};
        STOPS.add(new Stop("elderwyrm-body-go", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                ow1 + "tp @s " + (ox + 2.0) + " " + (ewY + 2.6) + " " + (ebZ - 6.0) + " 0 12"), 100));
        List<String> eb = new ArrayList<>(List.of("time set noon", ow1 + "tp @e[type=endoverhaul:elder_wyrm,tag=!ewride,tag=!ewhusk] " + ox + " -200 " + ebZ, // into the void: no loot on the deck
                ow1 + "fill " + (ox - 4) + " " + ewY + " " + (ebZ - 4) + " " + (ox + 12) + " " + ewY + " " + (ebZ + 8 * ebClips.length) + " minecraft:end_stone"));
        for (int i = 0; i < ebClips.length; i++)
            eb.add(sumE + (ox + 0.5) + " " + (ewY + 1) + " " + (ebZ + 0.5 + 8 * i) + " {PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[90f,0f],Tags:[\"ewbody\"],CustomName:'\"anim:" + ebClips[i] + "\"'}");
        STOPS.add(new Stop("elderwyrm-body-setup", eb, 100, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
        STOPS.add(new Stop("elderwyrm-body-straight-side", List.of(ow1 + "tp @s " + (ox + 1.5) + " " + (ewY + 2.0) + " " + (ebZ - 4.0) + " 0 8"), 40));
        STOPS.add(new Stop("elderwyrm-body-straight-34", List.of(ow1 + "tp @s " + (ox - 3.5) + " " + (ewY + 4.5) + " " + (ebZ - 4.5) + " -40 30"), 30));
        STOPS.add(new Stop("elderwyrm-body-swim-side", List.of(ow1 + "tp @s " + (ox + 1.5) + " " + (ewY + 2.0) + " " + (ebZ + 4.0) + " 0 8"), 30));
        STOPS.add(new Stop("elderwyrm-body-swim-top", List.of(ow1 + "tp @s " + (ox + 1.5) + " " + (ewY + 5.5) + " " + (ebZ + 8.5) + " 0 90"), 30));
        STOPS.add(new Stop("elderwyrm-body-swim-top-later", List.of(), 12));
        STOPS.add(new Stop("elderwyrm-body-swim-back", List.of(ow1 + "tp @s " + (ox + 8.5) + " " + (ewY + 4.0) + " " + (ebZ + 5.5) + " 120 25"), 30));
        STOPS.add(new Stop("elderwyrm-body-stretch-side", List.of(ow1 + "tp @s " + (ox + 1.5) + " " + (ewY + 2.2) + " " + (ebZ + 12.0) + " 0 5"), 30));
        STOPS.add(new Stop("elderwyrm-body-slither-34", List.of(ow1 + "tp @s " + (ox - 2.5) + " " + (ewY + 4.0) + " " + (ebZ + 19.5) + " -30 30"), 30));
        STOPS.add(new Stop("elderwyrm-body-slither-top", List.of(ow1 + "tp @s " + (ox + 1.5) + " " + (ewY + 5.5) + " " + (ebZ + 24.5) + " 0 90"), 30));
        STOPS.add(new Stop("elderwyrm-body-coil", List.of(ow1 + "tp @s " + (ox + 0.5) + " " + (ewY + 3.6) + " " + (ebZ + 29.5) + " 0 40"), 30));
        STOPS.add(new Stop("elderwyrm-body-coil-top", List.of(ow1 + "tp @s " + (ox + 0.5) + " " + (ewY + 5.0) + " " + (ebZ + 32.5) + " 0 90"), 30));
        animEnd("elderwyrm-body");
        // The Elder Wyrm's neck into its skull, close up: held level (hover), turning (look_around), curling round to eat,
        // refusing and shaking, side on, from three quarters front and back, and from above, so a step at the join shows.
        int enZ = ewZ + 120;
        String[] enClips = {"hover", "hover+look_around", "hover+eat", "hover+refuse", "hover+shake"};
        STOPS.add(new Stop("elderwyrm-neck-go", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                ow1 + "tp @s " + (ox - 0.7) + " " + (ewY + 2.0) + " " + (enZ - 3.0) + " 0 8"), 100));
        List<String> en = new ArrayList<>(List.of("time set noon", ow1 + "tp @e[type=endoverhaul:elder_wyrm,tag=ewneck] " + ox + " -200 " + enZ,
                ow1 + "fill " + (ox - 6) + " " + ewY + " " + (enZ - 4) + " " + (ox + 6) + " " + ewY + " " + (enZ + 6 * enClips.length) + " minecraft:end_stone"));
        for (int i = 0; i < enClips.length; i++)
            en.add(sumE + (ox + 0.5) + " " + (ewY + 1) + " " + (enZ + 0.5 + 6 * i) + " {PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[90f,0f],Tags:[\"ewneck\"],CustomName:'\"anim:" + enClips[i] + "\"'}");
        STOPS.add(new Stop("elderwyrm-neck-setup", en, 100, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
        for (int i = 0; i < enClips.length; i++) {
            double z = enZ + 0.5 + 6 * i;
            String cn = enClips[i].replace("hover+", "").replace('_', '-');
            // the join sits 1.9 blocks ahead of the summon point (toward -x), about a block up; jy is where the
            // camera's feet go for an eye level with it
            double jx = ox + 0.5 - 1.9, jy = ewY + 2.0 - 1.62;
            STOPS.add(new Stop("elderwyrm-neck-" + cn + "-side", List.of(ow1 + "tp @s " + jx + " " + (jy - 0.1) + " " + (z - 2.2) + " 0 4"), 30));
            STOPS.add(new Stop("elderwyrm-neck-" + cn + "-34", List.of(ow1 + "tp @s " + (jx - 1.5) + " " + (jy + 1.0) + " " + (z - 1.5) + " -45 25"), 30));
            STOPS.add(new Stop("elderwyrm-neck-" + cn + "-back", List.of(ow1 + "tp @s " + (jx + 1.5) + " " + (jy + 1.0) + " " + (z - 1.5) + " 45 25"), 30));
            STOPS.add(new Stop("elderwyrm-neck-" + cn + "-top", List.of(ow1 + "tp @s " + jx + " " + (jy + 2.2) + " " + z + " 0 90"), 30));
        }
        animEnd("elderwyrm-neck");
        // T11: the remodelled Tear Frogs (three colours) and a Chorus Crawler on a chorus stem by a hive.
        int fz = oz - 48; // clear of the Vaulter deck (T12)
        String sumF = ow1 + "summon endoverhaul:tear_frog ";
        STOPS.add(new Stop("frogs-crawler-go", List.of("gamemode spectator @s", ow1 + "tp @s " + (ox + 6.5) + " " + (cy + 2.5) + " " + (fz - 4.5) + " 0 25"), 100));
        STOPS.add(new Stop("frogs-crawler", List.of("time set noon",
                ow1 + "fill " + ox + " " + cy + " " + (fz - 2) + " " + (ox + 12) + " " + cy + " " + (fz + 4) + " minecraft:end_stone",
                sumF + (ox + 2.5) + " " + (cy + 1) + " " + (fz + 0.5) + " {PersistenceRequired:1b,NoAI:1b,colour:\"violet\",Rotation:[200f,0f]}",
                sumF + (ox + 4.5) + " " + (cy + 1) + " " + (fz + 0.5) + " {PersistenceRequired:1b,NoAI:1b,colour:\"teal\",Rotation:[150f,0f]}",
                sumF + (ox + 6.5) + " " + (cy + 1) + " " + (fz + 0.5) + " {PersistenceRequired:1b,NoAI:1b,colour:\"pale\",Rotation:[180f,0f]}",
                ow1 + "fill " + (ox + 9) + " " + (cy + 1) + " " + (fz + 1) + " " + (ox + 9) + " " + (cy + 3) + " " + (fz + 1) + " minecraft:chorus_plant",
                ow1 + "setblock " + (ox + 9) + " " + (cy + 4) + " " + (fz + 1) + " minecraft:chorus_flower[age=5]",
                ow1 + "setblock " + (ox + 10) + " " + (cy + 2) + " " + (fz + 1) + " endoverhaul:chorus_hive",
                ow1 + "summon endoverhaul:chorus_crawler " + (ox + 8.6) + " " + (cy + 1) + " " + (fz + 0.6) + " {PersistenceRequired:1b,NoAI:1b,Rotation:[160f,0f]}",
                ow1 + "tp @s " + (ox + 6.5) + " " + (cy + 2.5) + " " + (fz - 4.5) + " 0 25"), 100));
        STOPS.add(new Stop("frogs-crawler-close", List.of(ow1 + "tp @s " + (ox + 4.5) + " " + (cy + 2.6) + " " + (fz - 1.0) + " 0 50"), 200));
        STOPS.add(new Stop("frogs-crawler-hive", List.of(ow1 + "tp @s " + (ox + 8.0) + " " + (cy + 2.2) + " " + (fz - 1.5) + " 20 20"), 40));
        // Animation pass: creatures posed in named clips (Anims.tourPose), side on and from above. One line per creature.
        int anY = gy + 20, anZ = oz - 70;
        animRow("anim-chorus-crawler", ow1, "chorus_crawler", "", ox, anY, anZ, 1.6, 2.2,
                "idle", "walk", "scurry", "climb", "chew", "weave", "idle_scan");
        STOPS.add(new Stop("anim-chorus-crawler-stem", List.of(ow1 + "fill " + (ox + 4) + " " + (anY + 1) + " " + anZ + " " + (ox + 4) + " " + (anY + 3) + " " + anZ + " minecraft:chorus_plant",
                ow1 + "tp @s " + (ox + 5.0) + " " + (anY + 1.8) + " " + (anZ - 1.6) + " 0 15"), 30));
        animEnd("anim-chorus-crawler");
        animRow("anim-tear-frog", ow1, "tear_frog", ",colour:\"violet\"", ox, anY, anZ + 8, 1.8, 2.4,
                "idle", "walk", "hop_fast", "leap", "croak", "tongue", "idle_settle");
        animEnd("anim-tear-frog");
        animRow("anim-vaulter", ow1, "vaulter", "", ox, anY, anZ + 16, 5.0, 6.0,
                "idle", "walk", "charge", "leap", "glide", "idle_rear");
        animEnd("anim-vaulter");
        animRow("anim-seam-crawler", ow1, "seam_crawler", "", ox, anY, anZ + 24, 2.6, 3.2,
                "idle", "walk", "stalk", "freeze", "climb", "attack", "idle_groom");
        animEnd("anim-seam-crawler");
        animRow("anim-shellless", ow1, "shellless_shulker", "", ox, anY, anZ + 32, 1.6, 2.0,
                "idle", "walk", "run", "leap", "bite", "idle_look", "cling");
        animEnd("anim-shellless");
        animRow("anim-tear-cube", ow1, "tear_cube", ",Size:1", ox, anY, anZ + 40, 2.0, 2.6,
                "idle", "crouch", "hop", "fall", "land", "idle_wobble", "idle_settle");
        animEnd("anim-tear-cube");
        animRow("anim-lith", ow1, "lith", ",NoGravity:1b", ox, anY + 3, anZ + 56, 9.0, 9.0,
                "drift", "drift_roll", "drift_stir", "dock", "undock", "limp", "crumble");
        animEnd("anim-lith");
        STOPS.add(new Stop("rift-items", List.of("gamemode creative @s", "clear @s",
                "give @s endoverhaul:rift_gate", "give @s endoverhaul:rift_tether", "give @s endoverhaul:tuning_fork",
                "give @s endoverhaul:broken_rift_gate", "give @s endoverhaul:severed_tether", "give @s endoverhaul:xp_altar",
                "effect give @s minecraft:slow_falling infinite 0 true",
                ow1 + "tp @s " + (ox + 8.5) + " " + (gy + 1) + " " + (oz - 17.5) + " 0 25"), 120));
        // M3: the spawn cluster's arena and its dragon (only a non-spectator wakes it).
        int[] perch = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(c, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
        String wake = end + "endoverhaul dragon " + c.cell().i() + " " + c.cell().j() + " spawn";
        String face = "execute in minecraft:the_end at @e[type=endoverhaul:cluster_dragon,limit=1] run tp @s ~-22 ~8 ~-22 facing entity @e[type=endoverhaul:cluster_dragon,limit=1]";
        STOPS.add(new Stop("dragon-arena", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "clear @s",
                "gamemode creative @s", "effect give @s minecraft:slow_falling infinite 0 true", "effect give @s minecraft:night_vision infinite 0 true",
                end + "tp @s " + (perch[0] - 45.5) + " " + 120 + " " + (perch[1] - 45.5) + " -45 30", wake), 400));
        STOPS.add(new Stop("dragon-near", List.of(wake, face), 60));
        STOPS.add(new Stop("dragon-near-2", List.of(wake, face), 60));
        // T13: the Eyrie Spire, from across the Eyrie, its forecourt, the break and lift, the vault pod, and from the perch.
        int[] sp = io.github.rowena151.endoverhaul.dragon.EyrieLayout.spire(ex, ez, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spireOffset());
        // held, or they are gone again before their heights are read
        endLevel.getServer().submit(() -> {
            for (int cx = perch[0] - 48 >> 4; cx <= perch[0] + 48 >> 4; cx++) for (int cz = perch[1] - 48 >> 4; cz <= perch[1] + 48 >> 4; cz++) endLevel.setChunkForced(cx, cz, true);
            endLevel.setChunkForced(sp[0] >> 4, (sp[1] - 11) >> 4, true);
        }).join();
        for (int cx = perch[0] - 48 >> 4; cx <= perch[0] + 48 >> 4; cx++) for (int cz = perch[1] - 48 >> 4; cz <= perch[1] + 48 >> 4; cz++) endLevel.getChunk(cx, cz, ChunkStatus.FULL, true);
        endLevel.getChunk(sp[0] >> 4, (sp[1] - 11) >> 4, ChunkStatus.FULL, true);
        int spy = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(endLevel, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sp[0], sp[1] - 11);
        String spireSetup = "gamemode spectator @s";
        STOPS.add(new Stop("spire-far", List.of(spireSetup, "effect give @s minecraft:night_vision infinite 0 true", "time set noon",
                end + "tp @s " + (sp[0] - 44.5) + " " + (spy + 22) + " " + (sp[1] - 30.5) + " facing " + sp[0] + " " + (spy + 20) + " " + sp[1]), 300));
        // The storm a killed dragon leaves over its Eyrie: a low mist, with the Spire and the sky clear over it.
        BlockPos stormAt = new BlockPos(perch[0], io.github.rowena151.endoverhaul.skylayer.SkyGround.height(endLevel, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, perch[0] + 6, perch[1]), perch[1]);
        STOPS.add(new Stop("spire-storm", List.of("effect clear @s", end + "tp @s " + (perch[0] + 8.5) + " " + (stormAt.getY() + 16) + " " + (perch[1] + 0.5) + " facing " + sp[0] + " " + (spy + 24) + " " + sp[1]), 340,
                () -> {
                    // its clouds first: the mist goes with them
                    io.github.rowena151.endoverhaul.domain.Breath.storm(endLevel, stormAt, 12, 2400);
                    io.github.rowena151.endoverhaul.domain.BreathStormMist.begin(endLevel, stormAt, 0);
                }));
        // Then as a player who won stands in it, over the ground and up at the storm it breaks open, and near its end.
        int[] stood = null;
        double steepest = Double.MAX_VALUE;
        for (int out = 8; out <= 24; out += 4)
            for (int turn = 0; turn < 24; turn++) {
                // the most level place that sees the Spire over the mist
                int sx = perch[0] + (int) Math.round(Math.cos(turn * Math.PI / 12) * out), sz = perch[1] + (int) Math.round(Math.sin(turn * Math.PI / 12) * out);
                int own = groundAt(endLevel, sx, sz);
                double far = Math.hypot(sp[0] - sx, sp[1] - sz), cost = 0;
                for (int t = 1; t <= 16; t++) {
                    int rise = groundAt(endLevel, sx + (int) Math.round((sp[0] - sx) / far * t), sz + (int) Math.round((sp[1] - sz) / far * t)) - own;
                    cost += rise > 0 ? 4 * rise : -rise;
                }
                for (int side = 0; side < 8; side++) cost += 2 * Math.abs(groundAt(endLevel, sx + (int) Math.round(Math.cos(side * Math.PI / 4) * 3), sz + (int) Math.round(Math.sin(side * Math.PI / 4) * 3)) - own);
                if (cost < steepest) {
                    steepest = cost;
                    stood = new int[] {sx, sz};
                }
            }
        int stands = groundAt(endLevel, stood[0], stood[1]);
        EndOverhaul.LOGGER.info("TOUR storm mist: perch {} {} {}, stands at {} {} {}", perch[0], stormAt.getY(), perch[1], stood[0], stands, stood[1]);
        String eye = end + "tp @s " + (stood[0] + 0.5) + " " + stands + " " + (stood[1] + 0.5) + " ";
        STOPS.add(new Stop("spire-storm-eye", List.of("gamemode creative @s", eye + "facing " + sp[0] + " " + (stands + 5) + " " + sp[1]), 60));
        STOPS.add(new Stop("spire-storm-up", List.of(eye + "facing " + perch[0] + " " + (stormAt.getY() + 40) + " " + perch[1]), 20));
        STOPS.add(new Stop("spire-storm-late", List.of(eye + "facing " + sp[0] + " " + (stands + 5) + " " + sp[1]), 640));
        // End Rod sparkles that drift past the eyes.
        STOPS.add(new Stop("spire-storm-sparkle", List.of(eye + "facing " + sp[0] + " " + (stands + 5) + " " + sp[1], "particle minecraft:end_rod ^ ^1.62 ^0.8 0.35 0.3 0.35 0.002 30 force @s", "particle minecraft:end_rod ^ ^1.62 ^5 1.5 1 1.5 0.002 30 force @s"), 6));
        STOPS.add(new Stop("spire-storm-end", List.of("effect give @s minecraft:night_vision infinite 0 true"), 5,
                () -> io.github.rowena151.endoverhaul.domain.BreathStormMist.end(endLevel, stormAt)));
        STOPS.add(new Stop("spire-court", List.of(spireSetup,
                end + "tp @s " + (sp[0] + 6.5) + " " + (spy + 3) + " " + (sp[1] - 24.5) + " facing " + sp[0] + " " + (spy + 8) + " " + (sp[1] - 4)), 160));
        STOPS.add(new Stop("spire-break", List.of(spireSetup,
                end + "tp @s " + (sp[0] + 14.5) + " " + (spy + 17) + " " + (sp[1] - 10.5) + " facing " + sp[0] + " " + (spy + 18) + " " + sp[1]), 160));
        STOPS.add(new Stop("spire-lift", List.of(spireSetup,
                end + "tp @s " + (sp[0] + 1.5) + " " + (spy + 11) + " " + (sp[1] + 0.5) + " 0 -80"), 120));
        STOPS.add(new Stop("spire-pod", List.of(spireSetup,
                end + "tp @s " + (sp[0] - 24.5) + " " + (spy + 26) + " " + (sp[1] - 8.5) + " facing " + (sp[0] - 10) + " " + (spy + 20) + " " + (sp[1] + 3)), 160));
        STOPS.add(new Stop("spire-from-perch", List.of(spireSetup,
                end + "tp @s " + (perch[0] + 0.5) + " " + (spy + 30) + " " + (perch[1] + 24.5) + " facing " + sp[0] + " " + (spy + 18) + " " + sp[1]), 160));
        // T22b: from the 3x3 portal in the forecourt (where a player arrives), with and without night vision.
        int[] portal = io.github.rowena151.endoverhaul.structure.EyriePortal.corner(c, e);
        endLevel.getChunk(portal[0] >> 4, portal[1] >> 4, ChunkStatus.FULL, true);
        int py = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(endLevel, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, portal[0] + 1, portal[1] + 1);
        String fromPortal = end + "tp @s " + (portal[0] + 1.5) + " " + (py + 1.6) + " " + (portal[1] + 1.5) + " facing " + sp[0] + " " + (spy + 16) + " " + sp[1];
        STOPS.add(new Stop("spire-from-portal", List.of(spireSetup, "effect give @s minecraft:night_vision infinite 0 true", fromPortal), 120, () -> {
            // Log the chorus rooted round the Spire: in its footprint (the Spire's own pith-root chorus), and in the
            // chorus margin round it (wild chorus, which should be next to none).
            int inFoot = 0, inMargin = 0, m = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spireChorusMargin();
            for (int dx = -14 - m; dx <= 14 + m; dx++)
                for (int dz = -24 - m; dz <= 18 + m; dz++)
                    for (int y = spy - 20; y < spy + 10; y++) {
                        var st = endLevel.getBlockState(new BlockPos(sp[0] + dx, y, sp[1] + dz));
                        if (!st.is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT)) continue;
                        var below = endLevel.getBlockState(new BlockPos(sp[0] + dx, y - 1, sp[1] + dz));
                        if (below.is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT) || below.isAir()) continue; // only roots
                        if (Math.abs(dx) <= 14 && dz >= -24 && dz <= 18) inFoot++;
                        else inMargin++;
                    }
            EndOverhaul.LOGGER.info("TOUR spire chorus roots: {} in the footprint, {} in the {}-block margin", inFoot, inMargin, m);
        }));
        STOPS.add(new Stop("spire-from-portal-dark", List.of("effect clear @s minecraft:night_vision", fromPortal), 60));
        STOPS.add(new Stop("spire-from-perch-dark", List.of(end + "tp @s " + (perch[0] + 0.5) + " " + (spy + 30) + " " + (perch[1] + 24.5)
                + " facing " + sp[0] + " " + (spy + 18) + " " + sp[1]), 80));
        // Visibility in a fight without night vision: the dragon and a breath cloud from 60 blocks out.
        STOPS.add(new Stop("dragon-fog", List.of(wake, "effect clear @s minecraft:night_vision",
                "execute in minecraft:the_end at @e[type=endoverhaul:cluster_dragon,limit=1] run summon minecraft:area_effect_cloud ~ ~-4 ~"
                        + " {Particle:{type:\"minecraft:dragon_breath\"},Radius:3.5f,Duration:600,WaitTime:0,RadiusPerTick:0f}",
                end + "tp @s " + (perch[0] - 42.5) + " 110 " + (perch[1] - 42.5) + " facing " + perch[0] + " 80 " + perch[1]), 100));
        // Rowen's report: fog in the Eyrie. Standing on the ground in the domain's chorus, then 40 blocks up.
        STOPS.add(new Stop("fog-go", List.of("gamemode spectator @s", end + "tp @s " + (perch[0] - 60) + " 120 " + (perch[1] - 60)), 200));
        STOPS.add(new Stop("fog-ground", List.of(end + "execute positioned " + (perch[0] - 60) + " 0 " + (perch[1] - 60)
                + " positioned over motion_blocking run tp @s ~ ~1.6 ~ -45 5"), 80));
        STOPS.add(new Stop("fog-above", List.of(end + "execute positioned " + (perch[0] - 60) + " 0 " + (perch[1] - 60)
                + " positioned over motion_blocking run tp @s ~ ~40 ~ -45 5"), 60));
        // T4: the fog's change between standing in the grove and flying out over the void. On the ground near an island's
        // edge, then just out over the void (half a second later), then settled.
        STOPS.add(new Stop("fog-edge-ground", List.of("gamemode spectator @s", "effect clear @s"), 120, () -> fogEdge(perch, false)));
        STOPS.add(new Stop("fog-edge-out", List.of(), 10, () -> fogEdge(perch, true)));
        STOPS.add(new Stop("fog-edge-out-settled", List.of(), 120));
        // Rowen: the breath layer over a domain was never seen. From the ground looking up, from above, and from outside.
        int dr = c.domainRadius() * e;
        STOPS.add(new Stop("breath-below", List.of("gamemode spectator @s", "effect clear @s", "time set 18000",
                end + "tp @s " + (perch[0] - 90) + " 120 " + (perch[1] - 90)), 120,
                () -> {}));
        STOPS.add(new Stop("breath-below-up", List.of(end + "execute positioned " + (perch[0] - 90) + " 0 " + (perch[1] - 90)
                + " positioned over motion_blocking run tp @s ~ ~2 ~ -45 -35"), 60));
        STOPS.add(new Stop("breath-above", List.of(end + "tp @s " + (perch[0] - 90) + " 230 " + (perch[1] - 90) + " -45 30"), 60));
        STOPS.add(new Stop("breath-outside", List.of(end + "tp @s " + (c.centerX() * e - dr - 200) + " 140 " + (c.centerZ() * e) + " -90 -5"), 160));
        // Rowen: the storm as bodies of cloud drifting in to the centre. Full moon (the strongest storm) from the ground,
        // near the eye, from above, from the side at the dome's edge and from outside; then the calm of the new moon.
        int sx = c.centerX() * e, sz = c.centerZ() * e;
        STOPS.add(new Stop("storm-below", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "gamemode spectator @s",
                "effect clear @s", "time set 18000", end + "tp @s " + (sx - 520) + " 95 " + (sz - 380) + " facing " + (sx - 250) + " 230 " + (sz - 180)), 200));
        STOPS.add(new Stop("storm-below-later", List.of(), 100));
        STOPS.add(new Stop("storm-eye", List.of(end + "tp @s " + (sx - 60) + " 110 " + (sz - 30) + " facing " + sx + " 230 " + sz), 80));
        STOPS.add(new Stop("storm-above", List.of(end + "tp @s " + (sx - 700) + " 300 " + (sz - 500) + " facing " + (sx - 300) + " 170 " + (sz - 200)), 80));
        STOPS.add(new Stop("storm-inside", List.of(end + "tp @s " + (sx - 900) + " 185 " + (sz + 400) + " facing " + sx + " 185 " + sz), 60));
        STOPS.add(new Stop("storm-side", List.of(end + "tp @s " + (sx + dr - 40) + " 150 " + (sz + 30) + " facing " + sx + " 190 " + sz), 100));
        STOPS.add(new Stop("storm-outside", List.of(end + "tp @s " + (sx - dr - 160) + " 200 " + sz + " facing " + sx + " 180 " + sz), 100));
        STOPS.add(new Stop("storm-calm", List.of("time set 114000", end + "tp @s " + (sx - 520) + " 95 " + (sz - 380) + " facing " + (sx - 250) + " 230 " + (sz - 180)), 120));
        // The far view in a Dragon Storm: the storm as a dark bank from well outside the domain, then from just inside its
        // rim looking in (the wall past where the cells are drawn one by one). After the calm, so the storm's quickened
        // clock does not move the shots before it.
        String stormW = "endoverhaul weather " + c.cell().i() + " " + c.cell().j() + " ";
        STOPS.add(new Stop("storm-wall", List.of("time set 18000", stormW + "dragon_storm 600", end + "tp @s " + (sx - dr - 600) + " 190 " + (sz + 50) + " facing " + sx + " 200 " + sz), 120));
        STOPS.add(new Stop("storm-wall-edge", List.of(end + "tp @s " + (sx - dr + 60) + " 150 " + (sz - 60) + " facing " + sx + " 215 " + sz), 100));
        STOPS.add(new Stop("storm-wall-clear", List.of(stormW + "clear 1"), 40));
        STOPS.add(new Stop("storm-done", List.of("time set 18000"), 5));
        // Rowen: Grazers rise to graze the breath layer for long stretches, then come down to rest packed at a nest.
        int[] nestAt = {perch[0] - 70, perch[1] - 70};
        List<String> herd = new ArrayList<>(List.of("kill @e[type=endoverhaul:breath_grazer]"));
        for (int i = 0; i < 3; i++) herd.add(end + "execute positioned " + (nestAt[0] + i * 3) + " 0 " + nestAt[1]
                + " positioned over motion_blocking run summon endoverhaul:breath_grazer ~ ~2 ~ {PersistenceRequired:1b}");
        herd.add(end + "execute positioned " + (nestAt[0] - 14) + " 0 " + (nestAt[1] - 14) + " positioned over motion_blocking run tp @s ~ ~4 ~ facing "
                + nestAt[0] + " 150 " + nestAt[1]);
        STOPS.add(new Stop("grazers-go", List.of("gamemode spectator @s", "effect clear @s", "time set 18000",
                end + "tp @s " + nestAt[0] + " 120 " + nestAt[1]), 200));
        STOPS.add(new Stop("grazers-rise", herd, 60));
        STOPS.add(new Stop("grazers-rising", List.of(), 500, () -> holdGrazers(true)));
        STOPS.add(new Stop("grazers-layer", List.of(end + "tp @s " + (nestAt[0] - 25) + " 150 " + (nestAt[1] - 25) + " facing " + nestAt[0] + " 158 " + nestAt[1]), 600, () -> holdGrazers(true)));
        STOPS.add(new Stop("grazers-home", List.of(end + "execute positioned " + (nestAt[0] - 14) + " 0 " + (nestAt[1] - 14)
                + " positioned over motion_blocking run tp @s ~ ~4 ~ facing " + nestAt[0] + " 70 " + nestAt[1]), 900, () -> holdGrazers(false)));
        // The dragon's model, held still: in flight from the side and from below, then perched.
        String dragonSel = "@e[type=endoverhaul:cluster_dragon,limit=1]";
        STOPS.add(new Stop("dragon-model-wake", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "clear @s",
                "gamemode creative @s", "effect give @s minecraft:night_vision infinite 0 true",
                end + "tp @s " + (perch[0] - 45.5) + " 120 " + (perch[1] - 45.5) + " -45 30"), 60));
        // Clear the stage: Endermen crowd the camera, and an older world copy can hold a stray dragon.
        STOPS.add(new Stop("dragon-model-clear", List.of(end + "kill @e[type=minecraft:enderman,distance=..200]",
                end + "kill @e[type=minecraft:ender_dragon]"), 20));
        // Spawned a stop after the player arrives: an add-entity packet sent in the same tick as the dimension change
        // can reach the client's old level.
        STOPS.add(new Stop("dragon-model-spawn", List.of(wake), 60));
        STOPS.add(new Stop("dragon-model-side", List.of(), 80, () -> dragonView(perch, -28, 2, 0, false)));
        STOPS.add(new Stop("dragon-model-face", List.of(), 60, () -> dragonView(perch, 0, 4, 30, false)));
        STOPS.add(new Stop("dragon-model-perched", List.of(), 100, () -> dragonView(perch, -9, 5, -9, true)));
        // Left alone it curls up on the perch (the camera is a spectator, which never wakes it).
        STOPS.add(new Stop("dragon-model-rest", List.of(), 140, () -> {
            var theEnd = Minecraft.getInstance().getSingleplayerServer().getLevel(net.minecraft.world.level.Level.END);
            var dragons = new ArrayList<io.github.rowena151.endoverhaul.dragon.ClusterDragon>();
            theEnd.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(io.github.rowena151.endoverhaul.dragon.ClusterDragon.class), d -> true, dragons);
            if (!dragons.isEmpty()) dragons.get(0).restNow();
        }));
        // Its hit boxes over it (the Sovereign, then as a Ragwing) in the air; on its feet: scripts/film.sh dragonblows, the takes called boxes.
        for (boolean wild : new boolean[] {false, true}) {
            String who = wild ? "ragwing" : "sovereign";
            STOPS.add(new Stop("dragon-boxes-" + who + "-air", List.of(), 80, () -> boxView(perch, -18, 0, 0, false, wild)));
        }
        STOPS.add(new Stop("dragon-boxes-done", List.of(), 5, () -> Minecraft.getInstance().getEntityRenderDispatcher().setRenderHitBoxes(false)));
        // A First well's well court and role sites, from above and from the ground.
        {
            var theEnd = server.getLevel(net.minecraft.world.level.Level.END);
            var structures = theEnd.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var village = structures.getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well")));
            var vfound = village.map(v -> theEnd.getChunkSource().getGenerator().findNearestMapStructure(theEnd, net.minecraft.core.HolderSet.direct(v), BlockPos.ZERO, 100, false)).orElse(null);
            if (vfound != null) {
                int vx = vfound.getFirst().getX() + 8, vz = vfound.getFirst().getZ() + 8;
                theEnd.getChunk(vx >> 4, vz >> 4);
                int vy = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(theEnd, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, vx, vz);
                STOPS.add(new Stop("village-above", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true", "time set noon",
                        end + "tp @s " + (vx - 20.5) + " " + (vy + 22) + " " + (vz - 20.5) + " -45 40"), 300));
                STOPS.add(new Stop("village-wide", List.of(end + "tp @s " + (vx - 62.5) + " " + (vy + 45) + " " + (vz - 40.5) + " -57 34"), 260));
                STOPS.add(new Stop("village-over", List.of(end + "tp @s " + (vx + 0.5) + " " + (vy + 75) + " " + (vz + 0.5) + " 0 90"), 160));
                STOPS.add(new Stop("village-far", List.of(end + "tp @s " + (vx + 100.5) + " " + (vy + 14) + " " + (vz + 60.5) + " 121 8"), 260));
                STOPS.add(new Stop("village-ring", List.of(end + "tp @s " + (vx + 38.5) + " " + (vy + 5) + " " + (vz - 14.5) + " 70 10"), 160));
                STOPS.add(new Stop("village-ring-2", List.of(end + "tp @s " + (vx - 20.5) + " " + (vy + 5) + " " + (vz + 24.5) + " -140 12"), 160));
                STOPS.add(new Stop("village-top-east", List.of(end + "tp @s " + (vx + 12.5) + " " + (vy + 14) + " " + (vz + 0.5) + " 0 90"), 80));
                STOPS.add(new Stop("village-top-west", List.of(end + "tp @s " + (vx - 11.5) + " " + (vy + 14) + " " + (vz + 0.5) + " 0 90"), 80));
                STOPS.add(new Stop("village-top-north", List.of(end + "tp @s " + (vx + 0.5) + " " + (vy + 14) + " " + (vz - 11.5) + " 0 90"), 80));
                STOPS.add(new Stop("village-top-south", List.of(end + "tp @s " + (vx + 0.5) + " " + (vy + 14) + " " + (vz + 12.5) + " 0 90"), 80));
                STOPS.add(new Stop("village-ground", List.of(end + "tp @s " + (vx - 9.5) + " " + (vy + 3) + " " + (vz + 0.5) + " -90 10"), 120));
                STOPS.add(new Stop("village-east", List.of(end + "tp @s " + (vx + 5.5) + " " + (vy + 3) + " " + (vz + 0.5) + " -90 10"), 120));
                STOPS.add(new Stop("village-west", List.of(end + "tp @s " + (vx - 4.5) + " " + (vy + 3) + " " + (vz + 0.5) + " 90 10"), 120));
                STOPS.add(new Stop("village-north", List.of(end + "tp @s " + (vx + 0.5) + " " + (vy + 3) + " " + (vz - 4.5) + " 180 10"), 120));
                STOPS.add(new Stop("village-south", List.of(end + "tp @s " + (vx + 0.5) + " " + (vy + 3) + " " + (vz + 5.5) + " 0 10"), 120));
            }
        }
        STOPS.add(new Stop("perch-hill", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                end + "tp @s " + (perch[0] - 55.5) + " 105 " + (perch[1] - 55.5) + " -45 15"), 260));
        // The island field past the Eyrie's edge: debris of mixed sizes and the stepping stones out to the satellites.
        STOPS.add(new Stop("islands-field", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                end + "tp @s " + (perch[0] + 260.5) + " 150 " + (perch[1] + 260.5) + " -45 40"), 300));
        STOPS.add(new Stop("perch", List.of(end + "tp @s " + (perch[0] - 12.5) + " " + 80 + " " + (perch[1] - 12.5) + " -45 35"), 100));
        STOPS.add(new Stop("chart", List.of("gamemode creative @s", end + "tp @s " + (ax + 0.5) + " 80 " + (az + 0.5) + " 0 60",
                "clear @s", "loot give @s loot endoverhaul:vault/keeper_dungeon", "effect give @s minecraft:slow_falling infinite 0 true"), 200));
        // M3 step 16: the network in the Overworld night sky, from the spawn area, after lighting a few clusters' links.
        List<String> light = new ArrayList<>(List.of("gamemode spectator @s", "effect clear @s", "time set 18000", "weather clear"));
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) light.add(end + "endoverhaul dragon " + i + " " + j + " light");
        light.add(ow1 + "tp @s " + (s.x() + 0.5) + " 200 " + (s.z() + 0.5) + " 0 -60");
        STOPS.add(new Stop("sky-up", light, 200));
        STOPS.add(new Stop("sky-east", List.of(ow1 + "tp @s " + (s.x() + 0.5) + " 200 " + (s.z() + 0.5) + " -90 -20"), 60));
        STOPS.add(new Stop("sky-west", List.of(ow1 + "tp @s " + (s.x() + 0.5) + " 200 " + (s.z() + 0.5) + " 90 -20"), 60));
        STOPS.add(new Stop("sky-zenith", List.of(ow1 + "tp @s " + (s.x() + 0.5) + " 200 " + (s.z() + 0.5) + " 0 -90"), 60));
        // The same view with an Amethyst Spyglass in hand: distant lights lift off the horizon, merged ones separate.
        STOPS.add(new Stop("sky-amethyst-east", List.of("item replace entity @s weapon.mainhand with endoverhaul:amethyst_spyglass",
                ow1 + "tp @s " + (s.x() + 0.5) + " 200 " + (s.z() + 0.5) + " -90 -20"), 60));
        STOPS.add(new Stop("sky-amethyst-west", List.of(ow1 + "tp @s " + (s.x() + 0.5) + " 200 " + (s.z() + 0.5) + " 90 -20"), 60));
        // Rowen's report: through a raised spyglass the lights bunched in one spot. Raise the plain and the Amethyst Spyglass for real.
        STOPS.add(new Stop("sky-scope-plain", List.of("gamemode creative @s", "clear @s", "item replace entity @s weapon.mainhand with minecraft:spyglass",
                ow1 + "tp @s " + (s.x() + 0.5) + " 320 " + (s.z() + 0.5) + " -90 -15"), 80, () -> {
            Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), true));
        }));
        STOPS.add(new Stop("sky-scope-amethyst", List.of("item replace entity @s weapon.mainhand with endoverhaul:amethyst_spyglass",
                ow1 + "tp @s " + (s.x() + 0.5) + " 320 " + (s.z() + 0.5) + " -90 -15"), 80));
        STOPS.add(new Stop("sky-scope-amethyst-south", List.of(ow1 + "tp @s " + (s.x() + 0.5) + " 320 " + (s.z() + 0.5) + " 0 -15"), 60));
        STOPS.add(new Stop("sky-scope-unscoped", List.of(ow1 + "tp @s " + (s.x() + 0.5) + " 320 " + (s.z() + 0.5) + " -90 -15"), 40,
                () -> Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), false))));
        if (net.neoforged.fml.ModList.get().isLoaded(io.github.rowena151.endoverhaul.compat.SpyglassImprovementsCompat.MODID)) {
            // With Spyglass Improvements: its hotkey raises an Amethyst Spyglass kept in the inventory, and puts it back.
            STOPS.add(new Stop("sky-si-prep", List.of(), 40, () -> Minecraft.getInstance().execute(() -> {
                var cm = Minecraft.getInstance();
                if (cm.player.isDeadOrDying()) cm.player.respawn();
                cm.setScreen(null);
            })));
            STOPS.add(new Stop("sky-si-hotkey", List.of(ow1 + "setblock " + s.x() + " 319 " + s.z() + " minecraft:barrier", "gamemode survival @s", "clear @s", "item replace entity @s inventory.11 with endoverhaul:amethyst_spyglass",
                    ow1 + "tp @s " + (s.x() + 0.5) + " 320 " + (s.z() + 0.5) + " -90 -12"), 100, () -> siKey(true)));
            STOPS.add(new Stop("sky-si-release", List.of(), 40, () -> siKey(false)));
            STOPS.add(new Stop("sky-si-after", List.of(), 10, () -> Minecraft.getInstance().execute(() -> {
                var p = Minecraft.getInstance().player;
                var held = new ArrayList<String>();
                for (int i = 0; i < p.getInventory().getContainerSize(); i++)
                    if (!p.getInventory().getItem(i).isEmpty()) held.add(i + "=" + p.getInventory().getItem(i));
                EndOverhaul.LOGGER.info("TOUR SI after release: inventory {}, scoping {}", held, p.isScoping());
            })));
        }
        STOPS.add(new Stop("sky-amethyst-done", List.of("clear @s"), 5));
        // Dev: ENDOVERHAUL_TOUR_ONLY=<prefix> runs only the stops whose names start with it; several prefixes, comma
        // separated (e.g. storm-below,sight-end,pk), run each one's stops in tour order in one client launch.
        String only = System.getenv("ENDOVERHAUL_TOUR_ONLY");
        List<String> onlys = only == null ? List.of() : java.util.Arrays.stream(only.split(",")).map(String::strip).filter(x -> !x.isEmpty()).toList();
        boolean all = onlys.isEmpty();
        if (all || onlys.stream().anyMatch(o -> "city".startsWith(o) || o.startsWith("city"))) cityStops(server, l, c, end);
        if (has(onlys, "arrive")) arriveStops(l, c, end);
        if (has(onlys, "perf")) PerfTour.stops(server, l, c, end, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // perf pass: never in the full tour
        if (all || has(onlys, "court")) courtStops(server, l, c, end);
        if (all || has(onlys, "dungeon")) dungeonStops(server, l, end);
        if (all || has(onlys, "first")) {
            // The First at a well, on an end stone stage high over the Overworld ruin (no First well worldgen yet).
            int wx = ox - 40, wy = oy + 60, wz = oz;
            STOPS.add(new Stop("first-arrive", List.of("time set noon", ow1 + "tp @s " + (wx + 0.5) + " " + (wy + 4) + " " + (wz - 8.5) + " 0 20"), 80));
            STOPS.add(new Stop("first-well", List.of(ow1 + "fill " + (wx - 6) + " " + wy + " " + (wz - 6) + " " + (wx + 6) + " " + wy + " " + (wz + 6) + " minecraft:end_stone",
                    ow1 + "fill " + (wx - 1) + " " + (wy + 1) + " " + (wz - 1) + " " + (wx + 1) + " " + (wy + 1) + " " + (wz + 1) + " endoverhaul:void_well",
                    ow1 + "summon endoverhaul:the_first " + (wx + 3.5) + " " + (wy + 1) + " " + (wz + 0.5) + " {NoAI:1b,Rotation:[90f,0f]}",
                    ow1 + "summon endoverhaul:the_first " + (wx - 2.5) + " " + (wy + 1) + " " + (wz + 3.5) + " {Rotation:[200f,0f]}",
                    ow1 + "tp @s " + (wx + 0.5) + " " + (wy + 4) + " " + (wz - 8.5) + " 0 20"), 100));
            STOPS.add(new Stop("first-close", List.of(ow1 + "tp @s " + (wx + 6.5) + " " + (wy + 2.5) + " " + (wz - 1.5) + " 60 10"), 60));
            // A generated village in the End's Wastes.
            ServerLevel endL = server.getLevel(Level.END);
            var vh = endL.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.STRUCTURE, EndOverhaul.id("first_well")));
            var vf = endL.getChunkSource().getGenerator().findNearestMapStructure(endL, net.minecraft.core.HolderSet.direct(vh), BlockPos.ZERO, 100, false);
            if (vf != null) {
                BlockPos v = vf.getFirst();
                int vx = v.getX() + 8, vz = v.getZ() + 8;
                STOPS.add(new Stop("first-well-site-arrive", List.of("gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true", end + "tp @s " + (vx + 0.5) + " 100 " + (vz - 12.5) + " 0 40"), 120));
                STOPS.add(new Stop("first-well-site", List.of("execute in minecraft:the_end positioned " + vx + " 0 " + vz
                        + " positioned over motion_blocking run tp @s ~0.5 ~5 ~-9.5 0 25"), 200));
                // Void Motes round the well, held in place, seen up close.
                String vm = "execute in minecraft:the_end positioned " + vx + " 0 " + vz + " positioned over motion_blocking run summon endoverhaul:void_mote ";
                STOPS.add(new Stop("first-well-site-motes", List.of(vm + "~1.5 ~1.5 ~-1 {PersistenceRequired:1b,NoAI:1b}", vm + "~-1 ~2.2 ~0.5 {PersistenceRequired:1b,NoAI:1b}",
                        vm + "~0.3 ~3 ~1.2 {PersistenceRequired:1b,NoAI:1b}", vm + "~2.5 ~2.6 ~1.5 {PersistenceRequired:1b,NoAI:1b}",
                        "execute in minecraft:the_end positioned " + vx + " 0 " + vz + " positioned over motion_blocking run tp @s ~0.5 ~2.5 ~-5.5 facing ~0.5 ~2 ~0.5"), 80));
                // A Hollow, half faded, drifting past the village's edge.
                STOPS.add(new Stop("first-well-site-hollow", List.of("execute in minecraft:the_end positioned " + vx + " 0 " + vz
                        + " positioned over motion_blocking run summon endoverhaul:hollow ~4 ~1 ~-10 {PersistenceRequired:1b,NoAI:1b,Fade:0.5f,Rotation:[90f,0f]}",
                        "execute in minecraft:the_end positioned " + vx + " 0 " + vz + " positioned over motion_blocking run tp @s ~0.5 ~3 ~-16 facing ~4 ~2.5 ~-10"), 80));
                // A Peeled beside a vanilla Enderman for comparison, held still.
                String pe = "execute in minecraft:the_end positioned " + vx + " 0 " + vz + " positioned over motion_blocking run summon ";
                STOPS.add(new Stop("first-well-site-peeled", List.of(pe + "endoverhaul:peeled ~-8 ~ ~-12 {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}",
                        pe + "minecraft:enderman ~-10 ~ ~-12 {PersistenceRequired:1b,NoAI:1b,Rotation:[180f,0f]}",
                        "execute in minecraft:the_end positioned " + vx + " 0 " + vz + " positioned over motion_blocking run tp @s ~-9 ~1.6 ~-17 facing ~-9 ~1.5 ~-12"), 80));
            }
        }
        if (all || has(onlys, "roles")) {
            // Every First role side by side, held in the air over the Overworld ruin, then a Shellless Shulker and Void Motes up close.
            int rx = ox - 40, ry = oy + 80, rz = oz;
            String[] roles = {"wellkeeper", "mender", "gatherer", "wayfinder", "mourner", "elder"};
            List<String> build = new ArrayList<>(List.of("time set noon"));
            for (int i = 0; i < roles.length; i++)
                build.add(ow1 + "summon endoverhaul:the_first " + (rx - 6.25 + i * 2.5) + " " + (ry + 1) + " " + (rz + 2.5)
                        + " {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],Role:\"" + roles[i] + "\"}");
            build.add(ow1 + "summon endoverhaul:shellless_shulker " + (rx - 1.0) + " " + (ry + 1) + " " + (rz - 3.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[200f,0f]}");
            build.add(ow1 + "summon endoverhaul:void_mote " + (rx + 1.0) + " " + (ry + 1.6) + " " + (rz - 3.5) + " {NoAI:1b,PersistenceRequired:1b}");
            build.add(ow1 + "summon endoverhaul:void_mote " + (rx + 1.8) + " " + (ry + 2.1) + " " + (rz - 3.0) + " {NoAI:1b,PersistenceRequired:1b}");
            build.add(ow1 + "tp @s " + (rx + 0.5) + " " + (ry + 3) + " " + (rz - 7.5) + " 0 5");
            STOPS.add(new Stop("roles-line", build, 100));
            STOPS.add(new Stop("roles-left", List.of(ow1 + "tp @s " + (rx - 3.5) + " " + (ry + 2.6) + " " + (rz - 2.0) + " 0 0"), 60));
            STOPS.add(new Stop("roles-right", List.of(ow1 + "tp @s " + (rx + 4.0) + " " + (ry + 2.6) + " " + (rz - 2.0) + " 0 0"), 60));
            STOPS.add(new Stop("roles-back", List.of(ow1 + "tp @s " + (rx + 0.5) + " " + (ry + 3) + " " + (rz + 9.5) + " 180 5"), 60));
            STOPS.add(new Stop("roles-small", List.of(ow1 + "tp @s " + (rx + 0.3) + " " + (ry + 1.5) + " " + (rz - 6.0) + " 0 10"), 60));
        }
        if (has(onlys, "anim-first")) {
            // Animation pass: every First role in a row on a deck, held in each idle in turn (Anims.forcedIdle), then one
            // walking past in its stretch-phase stride, shot every three ticks.
            int ax0 = ox - 70, ay0 = oy + 70, az0 = oz;
            String[] roles = {"none", "wellkeeper", "mender", "gatherer", "wayfinder", "mourner", "elder"};
            List<String> build = new ArrayList<>(List.of("time set noon", "kill @e[type=endoverhaul:the_first]",
                    ow1 + "fill " + (ax0 - 12) + " " + ay0 + " " + (az0 - 8) + " " + (ax0 + 12) + " " + ay0 + " " + (az0 + 6) + " minecraft:end_stone"));
            for (int i = 0; i < roles.length; i++)
                build.add(ow1 + "summon endoverhaul:the_first " + (ax0 - 9 + i * 3 + 0.5) + " " + (ay0 + 1) + " " + (az0 + 0.5)
                        + " {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],Role:\"" + roles[i] + "\"}");
            String view = ow1 + "tp @s " + (ax0 + 0.5) + " " + (ay0 + 2.6) + " " + (az0 - 9.5) + " 0 6";
            build.add(view);
            STOPS.add(new Stop("anim-first-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", view), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-first-idle-0", build, 100, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0));
            for (int n = 1; n <= 9; n++) {
                int k = n;
                STOPS.add(new Stop("anim-first-idle-" + n, List.of(), 50, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k));
            }
            STOPS.add(new Stop("anim-first-close-left", List.of(ow1 + "tp @s " + (ax0 - 4.5) + " " + (ay0 + 2.4) + " " + (az0 - 5.0) + " 0 5"), 30,
                    () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 8));
            STOPS.add(new Stop("anim-first-close-right", List.of(ow1 + "tp @s " + (ax0 + 5.5) + " " + (ay0 + 2.4) + " " + (az0 - 5.0) + " 0 5"), 30));
            STOPS.add(new Stop("anim-first-close-right-9", List.of(), 50, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 9));
            STOPS.add(new Stop("anim-first-walk-go", List.of("kill @e[type=endoverhaul:the_first]",
                    ow1 + "summon endoverhaul:the_first " + (ax0 - 10.5) + " " + (ay0 + 1) + " " + (az0 - 2.5) + " {PersistenceRequired:1b,Rotation:[-90f,0f],Tags:[\"tourwalker\"]}",
                    ow1 + "tp @s " + (ax0 + 0.5) + " " + (ay0 + 2.6) + " " + (az0 - 12.5) + " 0 6"), 20,
                    () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1));
            for (int n = 0; n < 24; n++)
                STOPS.add(new Stop("anim-first-walk-" + n, List.of(), 3, () -> {
                    var lvl = server.overworld();
                    for (var f : lvl.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.TheFirst.class,
                            new net.minecraft.world.phys.AABB(ax0 - 14, ay0, az0 - 10, ax0 + 14, ay0 + 6, az0 + 8), x -> x.getTags().contains("tourwalker")))
                        if (f.getNavigation().isDone()) f.getNavigation().moveTo(ax0 + 10.5, ay0 + 1, az0 - 2.5, 1.0);
                }));
        }
        // The Crawlers, their attacks and nests: CrawlerTour.
        if (has(onlys, "crawl")) CrawlerTour.stops(ox + 80, 200, oz - 120, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        // Animation pass (fliers): AnimFlyTour.
        if (has(onlys, "film")) FilmTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // living mobs, on film
        if (has(onlys, "anim-fly")) AnimFlyTour.stops(server, ox + 40, oz - 120, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "pilgrim")) {
            // A First visiting the Overworld at night (docs/07): a grass deck with sculk, the visitor looking up at the sky.
            int vx = ox - 70, vy = oy + 70, vz = oz + 90;
            String view = ow1 + "tp @s " + (vx + 2.0) + " " + (vy + 2.4) + " " + (vz - 3.0) + " 15 -8";
            List<String> deck = new java.util.ArrayList<>(List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", "gamerule doDaylightCycle false",
                    "time set midnight", "weather clear", "effect clear @s minecraft:night_vision", "kill @e[type=endoverhaul:the_first]",
                    ow1 + "fill " + (vx - 9) + " " + vy + " " + (vz - 6) + " " + (vx + 9) + " " + vy + " " + (vz + 8) + " minecraft:grass_block",
                    ow1 + "fill " + (vx - 9) + " " + (vy - 1) + " " + (vz - 6) + " " + (vx + 9) + " " + (vy - 1) + " " + (vz + 8) + " minecraft:dirt",
                    ow1 + "fill " + (vx - 1) + " " + vy + " " + (vz + 1) + " " + (vx + 2) + " " + vy + " " + (vz + 4) + " minecraft:sculk",
                    ow1 + "setblock " + (vx + 3) + " " + vy + " " + (vz + 3) + " minecraft:sculk",
                    ow1 + "setblock " + (vx - 2) + " " + vy + " " + (vz + 2) + " minecraft:sculk",
                    ow1 + "setblock " + (vx + 1) + " " + vy + " " + (vz + 5) + " minecraft:sculk_catalyst",
                    ow1 + "setblock " + (vx + 2) + " " + (vy + 1) + " " + (vz + 1) + " minecraft:sculk_vein[down=true]",
                    ow1 + "setblock " + (vx - 3) + " " + (vy + 1) + " " + (vz + 4) + " minecraft:short_grass",
                    ow1 + "setblock " + (vx + 4) + " " + (vy + 1) + " " + (vz + 1) + " minecraft:short_grass",
                    ow1 + "summon endoverhaul:the_first " + (vx + 0.5) + " " + (vy + 1) + " " + (vz + 2.5)
                            + " {NoAI:1b,PersistenceRequired:1b,Pilgrim:1b,Rotation:[160f,-35f]}",
                    view));
            // Out there first (a fill needs its chunks loaded), then the deck, then the shot.
            STOPS.add(new Stop("pilgrim-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", view), 100,
                    () -> Minecraft.getInstance().execute(() -> {
                        Minecraft.getInstance().options.hideGui = true;
                        Minecraft.getInstance().options.gamma().set(1.0);
                    })));
            STOPS.add(new Stop("pilgrim-deck", deck, 60));
            STOPS.add(new Stop("pilgrim-night", List.of(view), 60));
        }
        if (has(onlys, "anim-hollow")) {
            // Animation pass: two Hollows held in the air over a deck (one whole, one more than half faded), each idle in turn.
            int hx = ox - 70, hy = oy + 70, hz = oz + 30;
            String view = ow1 + "tp @s " + (hx + 0.5) + " " + (hy + 3.5) + " " + (hz - 7.5) + " 0 5";
            STOPS.add(new Stop("anim-hollow-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", view), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-hollow-idle-0", List.of("time set noon", "kill @e[type=endoverhaul:hollow]",
                    ow1 + "fill " + (hx - 6) + " " + hy + " " + (hz - 4) + " " + (hx + 6) + " " + hy + " " + (hz + 4) + " minecraft:end_stone",
                    ow1 + "summon endoverhaul:hollow " + (hx - 1.5) + " " + (hy + 1.5) + " " + (hz + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[160f,0f]}",
                    ow1 + "summon endoverhaul:hollow " + (hx + 2.5) + " " + (hy + 1.5) + " " + (hz + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[200f,0f],Fade:0.8f}",
                    view), 100, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0));
            for (int n = 1; n <= 5; n++) {
                int k = n;
                STOPS.add(new Stop("anim-hollow-idle-" + n, List.of(), 140, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k));
            }
            STOPS.add(new Stop("anim-hollow-death", List.of("kill @e[type=endoverhaul:hollow]"), 14,
                    () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1));
        }
        if (has(onlys, "anim-aberrant")) {
            // The Aberrant's hunt tells (audit 2 ticket E): one marking a blink's landing spot (the mote column in front of it),
            // one dazed by a miss, one wailing before a shriek. Moods are held (NoAI), so the particles keep coming.
            int abx = ox - 150, aby = oy + 70, abz = oz + 60;
            String view = ow1 + "tp @s " + (abx + 0.5) + " " + (aby + 2.8) + " " + (abz - 8.5) + " 0 10";
            String nbt = " {NoAI:1b,PersistenceRequired:1b,Rotation:[%sf,0f],Tags:[\"%s\"]}";
            STOPS.add(new Stop("anim-aberrant-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", view), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-aberrant-plain", List.of("time set noon", "kill @e[type=endoverhaul:aberrant_enderman]",
                    ow1 + "fill " + (abx - 9) + " " + aby + " " + (abz - 6) + " " + (abx + 9) + " " + aby + " " + (abz + 5) + " minecraft:end_stone",
                    ow1 + "summon endoverhaul:aberrant_enderman " + (abx - 4.5) + " " + (aby + 1) + " " + (abz + 2.5) + String.format(nbt, 200, "tour_ab_mark"),
                    ow1 + "summon endoverhaul:aberrant_enderman " + (abx + 0.5) + " " + (aby + 1) + " " + (abz + 1.5) + String.format(nbt, 180, "tour_ab_daze"),
                    ow1 + "summon endoverhaul:aberrant_enderman " + (abx + 4.5) + " " + (aby + 1) + " " + (abz + 2.5) + String.format(nbt, 160, "tour_ab_wail"),
                    view), 60));
            Runnable moods = () -> {
                for (var ab : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.aberrant.Aberrant.class,
                        new net.minecraft.world.phys.AABB(abx - 12, aby, abz - 8, abx + 12, aby + 6, abz + 8))) {
                    if (ab.getTags().contains("tour_ab_mark"))
                        ab.holdMood(io.github.rowena151.endoverhaul.aberrant.Aberrant.MARKING, new net.minecraft.world.phys.Vec3(abx - 3.0, aby + 1, abz - 1.5));
                    else if (ab.getTags().contains("tour_ab_daze")) ab.holdMood(io.github.rowena151.endoverhaul.aberrant.Aberrant.DAZED, null);
                    else if (ab.getTags().contains("tour_ab_wail")) ab.holdMood(io.github.rowena151.endoverhaul.aberrant.Aberrant.WAILING, null);
                }
            };
            STOPS.add(new Stop("anim-aberrant-moods", List.of(), 60, moods));
            STOPS.add(new Stop("anim-aberrant-mark", List.of(ow1 + "tp @s " + (abx - 3.5) + " " + (aby + 2.4) + " " + (abz - 5.5) + " 0 10"), 30));
            STOPS.add(new Stop("anim-aberrant-wail", List.of(ow1 + "tp @s " + (abx + 4.5) + " " + (aby + 2.8) + " " + (abz - 2.5) + " 0 10"), 30));
            STOPS.add(new Stop("anim-aberrant-end", List.of("kill @e[type=endoverhaul:aberrant_enderman]"), 5));
        }
        if (has(onlys, "anim-peeled")) {
            // Animation pass: two Peeled on a deck held in each idle in turn, then one walking past, shot every two ticks.
            int pdx = ox - 70, pdy = oy + 70, pdz = oz + 60;
            String view = ow1 + "tp @s " + (pdx + 0.5) + " " + (pdy + 2.6) + " " + (pdz - 6.5) + " 0 8";
            STOPS.add(new Stop("anim-peeled-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", view), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-peeled-idle-0", List.of("time set noon", "kill @e[type=endoverhaul:peeled]",
                    ow1 + "fill " + (pdx - 12) + " " + pdy + " " + (pdz - 6) + " " + (pdx + 12) + " " + pdy + " " + (pdz + 4) + " minecraft:end_stone",
                    ow1 + "summon endoverhaul:peeled " + (pdx - 1.5) + " " + (pdy + 1) + " " + (pdz + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[160f,0f]}",
                    ow1 + "summon endoverhaul:peeled " + (pdx + 2.5) + " " + (pdy + 1) + " " + (pdz + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[220f,0f]}",
                    view), 100, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0));
            for (int n = 1; n <= 6; n++) {
                int k = n;
                STOPS.add(new Stop("anim-peeled-idle-" + n, List.of(), 70, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k));
            }
            STOPS.add(new Stop("anim-peeled-walk-go", List.of("kill @e[type=endoverhaul:peeled]",
                    ow1 + "summon endoverhaul:peeled " + (pdx + 4.5) + " " + (pdy + 1) + " " + (pdz - 1.5) + " {PersistenceRequired:1b,Rotation:[90f,0f],Tags:[\"tourwalker\"]}",
                    ow1 + "tp @s " + (pdx + 0.5) + " " + (pdy + 1.8) + " " + (pdz - 7.5) + " 0 5"), 20, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1));
            for (int n = 0; n < 24; n++)
                STOPS.add(new Stop("anim-peeled-walk-" + n, List.of(), 2, () -> {
                    for (var pe : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.peeled.Peeled.class,
                            new net.minecraft.world.phys.AABB(pdx - 14, pdy, pdz - 8, pdx + 14, pdy + 6, pdz + 6), x -> x.getTags().contains("tourwalker")))
                        if (pe.getNavigation().isDone()) pe.getNavigation().moveTo(pdx - 10.5, pdy + 1, pdz - 1.5, 0.8);
                }));
        }
        if (has(onlys, "anim-keeper")) {
            // Animation pass: two awake Threshold Keepers held in each idle, four posed in the gaits and stance (named
            // anim:<clip>), one-shots triggered on the pair, then one walking past, shot every two ticks.
            int kx = ox - 110, ky = oy + 70, kz = oz + 60;
            String kview = ow1 + "tp @s " + (kx + 0.5) + " " + (ky + 2.6) + " " + (kz - 6.0) + " 0 8";
            String awake = "{NoAI:1b,PersistenceRequired:1b,Phase:1,Rotation:[%sf,0f]%s}";
            STOPS.add(new Stop("anim-keeper-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", kview), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-keeper-idle-0", List.of("time set noon", "kill @e[type=endoverhaul:threshold_keeper]",
                    ow1 + "fill " + (kx - 14) + " " + ky + " " + (kz - 10) + " " + (kx + 14) + " " + ky + " " + (kz + 6) + " minecraft:stone_bricks",
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx - 2.0) + " " + (ky + 1) + " " + (kz + 0.5) + " " + String.format(awake, "150", ""),
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx + 3.0) + " " + (ky + 1) + " " + (kz + 0.5) + " " + String.format(awake, "230", ""),
                    kview), 100, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0));
            for (int n = 1; n <= 5; n++) {
                int k = n;
                for (int f = 0; f < 3; f++)
                    STOPS.add(new Stop("anim-keeper-idle-" + n + "-" + f, List.of(), f == 0 ? 60 : 40,
                            () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k));
            }
            for (String a : List.of("slam", "glare", "phase_shift"))
                for (int f = 0; f < 4; f++) {
                    int ff = f;
                    STOPS.add(new Stop("anim-keeper-" + a + "-" + f, List.of(), f == 0 ? 30 : 7, () -> {
                        if (ff == 0) server.execute(() -> {
                            for (var kp : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.ThresholdKeeper.class,
                                    new net.minecraft.world.phys.AABB(kx - 14, ky, kz - 10, kx + 14, ky + 6, kz + 6)))
                                kp.triggerAnim("action", a);
                        });
                    }));
                }
            STOPS.add(new Stop("anim-keeper-clear", List.of("kill @e[type=endoverhaul:threshold_keeper]"), 100));
            STOPS.add(new Stop("anim-keeper-gaits", List.of("kill @e[type=item]",
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx - 6.0) + " " + (ky + 1) + " " + (kz + 0.5) + " " + String.format(awake, "90", ",CustomName:'\"anim:stride\"'"),
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx - 2.0) + " " + (ky + 1) + " " + (kz + 0.5) + " " + String.format(awake, "90", ",CustomName:'\"anim:stalk\"'"),
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx + 2.0) + " " + (ky + 1) + " " + (kz + 0.5) + " " + String.format(awake, "90", ",CustomName:'\"anim:run\"'"),
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx + 6.0) + " " + (ky + 1) + " " + (kz + 0.5) + " " + String.format(awake, "150", ",CustomName:'\"anim:combat_stance\"'"),
                    ow1 + "tp @s " + (kx + 0.5) + " " + (ky + 2.0) + " " + (kz - 8.0) + " 0 5"), 100, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1));
            for (int n = 0; n < 8; n++) STOPS.add(new Stop("anim-keeper-gaits-" + n, List.of(), 3));
            STOPS.add(new Stop("anim-keeper-clear-2", List.of("kill @e[type=endoverhaul:threshold_keeper]"), 100));
            STOPS.add(new Stop("anim-keeper-walk-go", List.of("kill @e[type=item]",
                    ow1 + "summon endoverhaul:threshold_keeper " + (kx + 5.5) + " " + (ky + 1) + " " + (kz - 1.5) + " {PersistenceRequired:1b,Phase:1,Rotation:[90f,0f],Tags:[\"tourwalker\"]}",
                    ow1 + "tp @s " + (kx + 0.5) + " " + (ky + 2.0) + " " + (kz - 8.0) + " 0 5"), 20));
            for (int n = 0; n < 24; n++)
                STOPS.add(new Stop("anim-keeper-walk-" + n, List.of(), 2, () -> server.execute(() -> {
                    for (var kp : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.ThresholdKeeper.class,
                            new net.minecraft.world.phys.AABB(kx - 14, ky, kz - 10, kx + 14, ky + 6, kz + 6), x -> x.getTags().contains("tourwalker")))
                        if (kp.getNavigation().isDone()) kp.getNavigation().moveTo(kx - 12.5, ky + 1, kz - 1.5, 0.8);
                })));
        }
        if (has(onlys, "anim-brewer")) {
            // Animation pass: two End Brewers held in each idle, one-shots triggered on them, the states and gaits bposed
            // (named anim:<clip>), then one walking past; shot close, as it is small.
            int bx = ox - 150, by = oy + 70, bz = oz + 60;
            String bview = ow1 + "tp @s " + (bx + 0.5) + " " + (by + 1.9) + " " + (bz - 3.2) + " 0 18";
            String bstill = "{NoAI:1b,PersistenceRequired:1b,Rotation:[%sf,0f]%s}";
            STOPS.add(new Stop("anim-brewer-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", bview), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-brewer-idle-0", List.of("time set noon", "kill @e[type=endoverhaul:end_brewer]",
                    ow1 + "fill " + (bx - 8) + " " + by + " " + (bz - 6) + " " + (bx + 8) + " " + by + " " + (bz + 4) + " minecraft:smooth_stone",
                    ow1 + "summon endoverhaul:end_brewer " + (bx - 0.4) + " " + (by + 1) + " " + (bz + 0.5) + " " + String.format(bstill, "160", ""),
                    ow1 + "summon endoverhaul:end_brewer " + (bx + 1.6) + " " + (by + 1) + " " + (bz + 0.5) + " " + String.format(bstill, "215", ""),
                    bview), 80, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0));
            for (int n = 1; n <= 5; n++) {
                int k = n;
                for (int f = 0; f < 3; f++)
                    STOPS.add(new Stop("anim-brewer-idle-" + n + "-" + f, List.of(), f == 0 ? 45 : 30,
                            () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k));
            }
            for (String a : List.of("feed", "take_clump", "hurt"))
                for (int f = 0; f < 3; f++) {
                    int ff = f;
                    STOPS.add(new Stop("anim-brewer-" + a + "-" + f, List.of(), f == 0 ? 25 : 5, () -> {
                        if (ff == 0) server.execute(() -> {
                            for (var b : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.EndBrewer.class,
                                    new net.minecraft.world.phys.AABB(bx - 8, by, bz - 6, bx + 8, by + 4, bz + 4)))
                                b.triggerAnim("action", a);
                        });
                    }));
                }
            STOPS.add(new Stop("anim-brewer-clear", List.of("kill @e[type=endoverhaul:end_brewer]"), 60));
            List<String> bposed = List.of("walk", "flee", "brewing", "ready", "demonstrate");
            List<String> bcmds = new java.util.ArrayList<>(List.of("kill @e[type=item]", ow1 + "tp @s " + (bx + 0.5) + " " + (by + 2.0) + " " + (bz - 4.6) + " 0 16"));
            for (int i = 0; i < bposed.size(); i++)
                bcmds.add(ow1 + "summon endoverhaul:end_brewer " + (bx - 3.5 + 1.75 * i) + " " + (by + 1) + " " + (bz + 0.5) + " "
                        + String.format(bstill, i < 2 ? "90" : "180", ",CustomName:'\"anim:" + bposed.get(i) + "\"'"));
            STOPS.add(new Stop("anim-brewer-poses", bcmds, 60, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1));
            for (int n = 0; n < 8; n++) STOPS.add(new Stop("anim-brewer-poses-" + n, List.of(), 3));
            STOPS.add(new Stop("anim-brewer-clear-2", List.of("kill @e[type=endoverhaul:end_brewer]"), 60));
            STOPS.add(new Stop("anim-brewer-walk-go", List.of("kill @e[type=item]",
                    ow1 + "summon endoverhaul:end_brewer " + (bx + 2.5) + " " + (by + 1) + " " + (bz - 0.5) + " {PersistenceRequired:1b,Rotation:[90f,0f],Tags:[\"tourwalker\"]}",
                    ow1 + "tp @s " + (bx + 0.5) + " " + (by + 2.0) + " " + (bz - 4.6) + " 0 16"), 20));
            for (int n = 0; n < 24; n++)
                STOPS.add(new Stop("anim-brewer-walk-" + n, List.of(), 2, () -> server.execute(() -> {
                    for (var b : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.EndBrewer.class,
                            new net.minecraft.world.phys.AABB(bx - 8, by, bz - 6, bx + 8, by + 4, bz + 4), x -> x.getTags().contains("tourwalker")))
                        if (b.getNavigation().isDone()) b.getNavigation().moveTo(bx - 6.5, by + 1, bz - 0.5, 1.0);
                })));
        }
        if (has(onlys, "anim-ingestor")) {
            // Animation pass: two Ingestors held in each idle, one-shots triggered on them, then the lumber and the
            // cultivating state posed (named anim:<clip>).
            int ix = ox - 190, iy = oy + 70, iz = oz + 60;
            String iview = ow1 + "tp @s " + (ix + 0.5) + " " + (iy + 3.4) + " " + (iz - 8.5) + " 0 12";
            String istill = "{NoAI:1b,PersistenceRequired:1b,Rotation:[%sf,0f]%s}";
            STOPS.add(new Stop("anim-ingestor-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", iview), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-ingestor-idle-0", List.of("time set noon", "kill @e[type=endoverhaul:ingestor]",
                    ow1 + "fill " + (ix - 12) + " " + iy + " " + (iz - 10) + " " + (ix + 12) + " " + iy + " " + (iz + 6) + " minecraft:smooth_stone",
                    ow1 + "summon endoverhaul:ingestor " + (ix - 2.2) + " " + (iy + 1) + " " + (iz + 0.5) + " " + String.format(istill, "165", ""),
                    ow1 + "summon endoverhaul:ingestor " + (ix + 3.2) + " " + (iy + 1) + " " + (iz + 0.5) + " " + String.format(istill, "210", ""),
                    iview), 80, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0));
            for (int n = 1; n <= 5; n++) {
                int k = n;
                for (int f = 0; f < 3; f++)
                    STOPS.add(new Stop("anim-ingestor-idle-" + n + "-" + f, List.of(), f == 0 ? 45 : 30,
                            () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k));
            }
            for (String a : List.of("feed", "give", "pour", "hurt"))
                for (int f = 0; f < 3; f++) {
                    int ff = f;
                    STOPS.add(new Stop("anim-ingestor-" + a + "-" + f, List.of(), f == 0 ? 30 : 7, () -> {
                        if (ff == 0) server.execute(() -> {
                            for (var g : server.overworld().getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.Ingestor.class,
                                    new net.minecraft.world.phys.AABB(ix - 12, iy, iz - 10, ix + 12, iy + 6, iz + 6)))
                                g.triggerAnim("action", a);
                        });
                    }));
                }
            STOPS.add(new Stop("anim-ingestor-clear", List.of("kill @e[type=endoverhaul:ingestor]"), 80));
            STOPS.add(new Stop("anim-ingestor-poses", List.of("kill @e[type=item]",
                    ow1 + "summon endoverhaul:ingestor " + (ix - 2.2) + " " + (iy + 1) + " " + (iz + 0.5) + " " + String.format(istill, "90", ",CustomName:'\"anim:walk\"'"),
                    ow1 + "summon endoverhaul:ingestor " + (ix + 3.2) + " " + (iy + 1) + " " + (iz + 0.5) + " " + String.format(istill, "180", ",CustomName:'\"anim:cultivate\"'")),
                    40, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1));
            for (int n = 0; n < 8; n++) STOPS.add(new Stop("anim-ingestor-poses-" + n, List.of(), 6));
        }
        if (has(onlys, "ingestor-bloom")) {
            // The Ingestor pours into a wild Breathbloom: one is looked for in the nearest Chorus Grove, and an Ingestor set by it.
            STOPS.add(new Stop("ingestor-bloom-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", "time set noon"), 300, () -> {
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true);
                bloomGrove(perch);
            }));
            STOPS.add(new Stop("ingestor-bloom-set", List.of(), 10, ClientTour::bloomIngestor));
            for (int n = 0; n < 9; n++) STOPS.add(new Stop("ingestor-bloom-" + n, List.of(), 9));
            STOPS.add(new Stop("ingestor-bloom-close", List.of(), 20, ClientTour::bloomClose));
        }
        if (has(onlys, "ingestor-pour")) {
            // The Ingestor's liquids (Rowen 2026-12-22): one with Blaze Powder grown pours into a cauldron; more cauldrons
            // stand by, a level each of other cultures, for their colours, and bottled cultures lie in front.
            int ix = ox - 190, iy = oy + 70, iz = oz + 120;
            String iview = ow1 + "tp @s " + (ix + 2.5) + " " + (iy + 4.2) + " " + (iz - 5.5) + " 0 32";
            List<String> set = new java.util.ArrayList<>(List.of("time set noon", "gamerule sendCommandFeedback false",
                    ow1 + "fill " + (ix - 10) + " " + iy + " " + (iz - 10) + " " + (ix + 14) + " " + iy + " " + (iz + 6) + " minecraft:end_stone",
                    ow1 + "setblock " + (ix + 3) + " " + (iy + 1) + " " + iz + " minecraft:cauldron",
                    ow1 + "summon endoverhaul:ingestor " + (ix - 0.5) + " " + (iy + 1) + " " + (iz + 0.5)
                            + " {NoAI:1b,PersistenceRequired:1b,Rotation:[-90f,0f],Stock:3,Seed:{id:\"minecraft:blaze_powder\",count:1}}"));
            String[] cultures = {"minecraft:nether_wart", "minecraft:sugar", "minecraft:ghast_tear"};
            for (int n = 0; n < cultures.length; n++) {
                set.add(ow1 + "setblock " + (ix + 5 + n % 2) + " " + (iy + 1) + " " + (iz - 3 + n) + " endoverhaul:culture_cauldron[level=" + (n + 1) + "]{culture:{id:\"" + cultures[n] + "\",count:1}}");
                set.add("item replace entity @s hotbar." + n + " with endoverhaul:bottled_culture[endoverhaul:culture=\"" + cultures[n] + "\"]");
            }
            set.add("item replace entity @s hotbar.3 with endoverhaul:bottled_culture[endoverhaul:culture=\"minecraft:blaze_powder\"]");
            set.add("item replace entity @s hotbar.4 with minecraft:potion[minecraft:potion_contents={potion:\"minecraft:swiftness\"}]");
            set.add("item replace entity @s hotbar.5 with endoverhaul:void_tears_bottle");
            STOPS.add(new Stop("ingestor-pour-go", List.of("gamemode spectator @s", iview), 100));
            STOPS.add(new Stop("ingestor-pour-set", set, 5));
            for (int n = 0; n < 8; n++) STOPS.add(new Stop("ingestor-pour-" + n, n == 0 ? List.of(iview) : List.of(), 9));
            STOPS.add(new Stop("ingestor-pour-bottles", List.of("gamemode creative @s", "tp @s ~ ~-3 ~"), 20));
        }
        if (has(onlys, "anim-dragon")) {
            // Animation pass: one NoAI Cluster Dragon (it floats where summoned) posed in each clip in turn by name
            // (anim:<clip>, looped), seen side on from far enough back to hold the whole wingspan; frames sample it. A NoAI
            // dragon renders heading 0 (its renderer turns it by the flight history, never filled without AI), and in the
            // flying pose's render drop, so it is summoned that much above the floor.
            int dx = ox - 260, dy = oy + 80, dz = oz + 60;
            String dview = ow1 + "tp @s " + (dx + 17.5) + " " + (dy + 4) + " " + (dz + 0.5) + " 90 5";
            STOPS.add(new Stop("anim-dragon-go", List.of("gamemode spectator @s", "gamerule sendCommandFeedback false", "time set noon", dview), 100,
                    () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
            STOPS.add(new Stop("anim-dragon-floor", List.of(
                    ow1 + "fill " + (dx - 16) + " " + dy + " " + (dz - 12) + " " + (dx + 16) + " " + dy + " " + (dz + 12) + " minecraft:smooth_stone"), 20));
            // clip, frames, ticks between frames
            Object[][] dshots = {{"perch_idle", 1, 1}, {"wing_stretch+perch_idle", 8, 12}, {"perch_roar+perch_idle", 7, 9}, {"land", 11, 5},
                    {"takeoff", 9, 5}, {"fly", 9, 3}, {"fly_tired", 8, 4}, {"hover", 5, 6}, {"glide", 1, 1}, {"bank_left+glide", 1, 1},
                    {"dive", 2, 10}, {"breath+perch_idle", 8, 9}, {"replant+perch_idle", 7, 8}, {"lie_down", 9, 10},
                    {"rest_curled", 2, 80}, {"wake_up", 8, 9}, {"walk", 8, 5}, {"warn", 2, 20}, {"resummon", 9, 10}};
            // A dragon outside its cluster's record leaves on its 100th tick, so each frame is a fresh dragon shot
            // `wait` ticks into its clip (the clip starts when it is summoned).
            for (Object[] dshot : dshots) {
                String a = (String) dshot[0];
                int frames = (Integer) dshot[1], gap = (Integer) dshot[2];
                for (int f = 0; f < frames; f++)
                    STOPS.add(new Stop("anim-dragon-" + a.replace('+', '-') + "-" + f, List.of("kill @e[type=endoverhaul:cluster_dragon]",
                            ow1 + "summon endoverhaul:cluster_dragon " + (dx + 0.5) + " " + (dy + 1 + io.github.rowena151.endoverhaul.dragon.ClusterDragon.DROP) + " " + (dz + 0.5)
                                    + " {NoAI:1b,PersistenceRequired:1b,CustomName:'\"anim:" + a + "\"'}", dview), Math.min(95, 8 + f * gap)));
            }
            STOPS.add(new Stop("anim-dragon-clear", List.of("kill @e[type=endoverhaul:cluster_dragon]"), 20));
        }
        if (has(onlys, "st-lean")) StructTourLean.stops(server, l, c, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-under")) StructTourUndercroft.stops(server, l, c, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-cityrooms")) StructTourCities.stops(server, l, c, true, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-ownrooms")) StructTourCities.ownRooms(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-roof")) StructTourCities.roofs(server, l, c, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-ship")) StructTourCities.ships(server, l, c, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-cities")) StructTourCities.stops(server, l, c, false, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-strong")) StructTourKeeper.strongholdStops(server, l, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-main")) StructTourKeeper.mainStrongholdStops(server, c, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-keeper")) StructTourKeeper.keeperStops(server, "st-keeper", (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-well")) StructTourWell.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-xp")) StructTourXpAltar.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "vp")) VisualPassTour.stops(server, ax, az, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-nest")) StructTourNest.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-clutch")) StructTourClutch.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-brood")) BroodTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "family")) FamilyTour.stops(server.getLevel(net.minecraft.world.level.Level.END), (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-ragnest")) StructTourRagwing.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-eyrie")) StructTourEyrie.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-spire")) StructTourSpire.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-landing")) StructTourLanding.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "visa")) StructTourVisa.stops(server, first(onlys, "visa"), (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-breath")) StructTourBreath.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "v1i")) StructTourPatchBiomes.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "quarry")) StructTourQuarry.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "halls")) HallsTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "stray")) StrayTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "cvf")) CaveFixTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-relay")) StructTourRelay.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "waypost")) StructTourWaypost.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-waystone")) StructTourWaystones.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-arch-")) StructTourArch.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-cathedral")) StructTourCathedral.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "st-arrival")) StructTourArrival.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "causeway")) StructTourCauseway.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // w6 A
        if (has(onlys, "stoneroad")) StructTourCauseway.roadStops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "well-ages")) StructTourWellAges.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if ((has(onlys, "st-extra") || has(onlys, "st-heart")))
            StructTourExtras.stops(server, onlys.stream().filter(o -> o.startsWith("st-extra") || o.startsWith("st-heart")).findFirst().orElseThrow(), (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "hush")) HushedShoalsTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the deep layer's sculk
        if (has(onlys, "bones")) BoneShoalsTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the deep layer's fallen dragon
        if (has(onlys, "waters")) HangingWatersTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the deep layer's water
        if (has(onlys, "stray")) HangingWatersTour.stray(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // Void Tendrils under ordinary islands
        if (has(onlys, "swim")) SwimTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // swimming in the End's water and tears
        if (has(onlys, "sling")) SlingTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the slingshots and what they shoot
        if (has(onlys, "deepx")) DeepLayerTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the reshaped deep layer
        if (has(onlys, "deepwalk")) DeepWalkTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // random spots of the deep and the caves
        if (has(onlys, "starfall")) StarfallTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/11: Starfall
        if (has(onlys, "skyx")) SkyLayerTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/22: the sky layer
        if (has(onlys, "crystals")) CrystalTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // Upfall and Shelf Crystal at play distance
        if (has(onlys, "shells")) ShellTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // Shell Lift, Shulker Bullets
        if (has(onlys, "inv")) InvertedShelfTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "wfx")) WorldFixesTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // Dec 21 world fixes
        if (has(onlys, "ctower")) TowerTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the crystal towers, one of each kind
        if (has(onlys, "citylift")) CityLiftTour.stops(server, l, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the crystal towers, one of each kind
        if (has(onlys, "cityclimb")) CityClimbTour.stops(server, l, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // a player on foot from the ground floor to the altar
        if (has(onlys, "cityown")) CityOwnRoomsTour.stops(server, l, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the cities' own rooms where world gen built them, and the Custodian met in its hall
        if (has(onlys, "sight")) FirstSightTour.stops(server, ax, az, c, e, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/20
        if (has(onlys, "pk")) IrisPackTour.stops(c, e, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/14: under a real shader pack
        if (has(onlys, "seen")) SeenTour.stops(server, ax, az, c, e, first(onlys, "seen"), (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "bl")) BiomeLifeTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/11: thin biomes (w3-biomes)
        if (has(onlys, "open")) OpenBiomesTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the open biomes
        if (has(onlys, "life")) LifeTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // Dec 21: life catch-up
        if (has(onlys, "dsky-break")) DomainSkyTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // a storm at its dragon's death and return
        if (has(onlys, "dsky-storm")) DomainSkyTour.ground(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // a Dragon Storm on the ground
        if (has(onlys, "survey")) SurveyTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // places by lot
        if (has(onlys, "grow")) GrowthTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/11: Grove, Kelp Forest, Duskcap Forest, Fen
        if (has(onlys, "fen")) FenTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/20: the Breath Fen
        if (has(onlys, "onlooker")) OnlookerTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/19: onlooker
        if (has(onlys, "young")) YoungDragonTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/20: young dragons, ages
        if (has(onlys, "parasol")) ParasolTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/11: the Parasol pith trees
        if (has(onlys, "home")) HomeFieldTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // gameplay audit C: Drift field at home
        if (has(onlys, "livable")) LivableTour.stops(server, ax, az, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/08: the home blocks
        if (has(onlys, "pack3d")) Pack3dTour.stops(ax, az, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (has(onlys, "gear")) GearTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // ranged gear and shields
        if (has(onlys, "enh")) EnhanceTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // enhancements, and the creatures that charge the materials
        if (has(onlys, "fx")) FxTour.stops(server, onlys, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // effects as a fighter sees them
        if (has(onlys, "polish")) PolishTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // polish Dec 21: End light, sky, glows
        if (has(onlys, "mounts")) MountRideTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // real keys on a Vaulter and an Elder Wyrm
        if (has(onlys, "clip")) DrifterRideTour.clip(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the same ride as a short film
        if (has(onlys, "ride")) DrifterRideTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // a real ridden Drifter: leap height, glide, creep
        if (has(onlys, "music")) MusicTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/16: which piece plays where
        if (has(onlys, "ambience")) AmbienceTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/16: what each biome sounds like
        if (has(onlys, "trial")) TrialTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // Trial Core and Vault looks
        if (has(onlys, "cocoon")) CocoonTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the Moth Cocoon and a ship's wings
        if (has(onlys, "textures")) TextureTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // redrawn block and item textures
        if (has(onlys, "viewer")) ViewerTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // our recipes in JEI, EMI or REI
        if (has(onlys, "guide")) GuideTour.stops((n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // the guide book and creative tabs
        if (has(onlys, "maps")) MapTour.stops(ax, az, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/14: portal icons in the map mods
        if (has(onlys, "play")) PlayTour.stops(server, onlys, ax, az, c, e, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // a survival bot plays the End
        if (has(onlys, "distant")) DistantTour.stops(server, first(onlys, "distant"), (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action))); // docs/14: Distant Horizons and C2ME
        if (has(onlys, "v1j")) TerrainTour.stops(server, (n, cmds, wait, action) -> STOPS.add(new Stop(n, cmds, wait, action)));
        if (all || has(onlys, "dead")) deadStops(mc, server);
        if (all || has(onlys, "lattice")) latticeStops(mc, server);
        if (all || has(onlys, "biome") || has(onlys, "drifter")) biomeStops(server);
        if (all || has(onlys, "dome") || has(onlys, "rough")) domeAndRoughStops(server, l, c, end);
        if (all || has(onlys, "weather")) weatherStops(server);
        // Playtest 2026-12-16: the void-tear sea from above just outside the spawn domain (an unknowable moving
        // surface, no floor showing through), and the life of the domain halfway out from its Eyrie.
        int domR = c.domainRadius() * e;
        STOPS.add(new Stop("look-void-floor", List.of("gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true",
                end + "tp @s " + (ex + domR + 140.5) + " 36 " + (ez + 0.5) + " -90 35"), 260));
        // 2026-12-17: the sea now lies low (VoidTearsBlock.SEA_LEVEL, -56 since the End went down to -64) and shaded near-black: from an island it should read as vanilla's void.
        STOPS.add(new Stop("void-as-void", List.of("gamemode spectator @s", "time set noon", "effect clear @s minecraft:night_vision",
                end + "tp @s " + (ex + domR + 60.5) + " 95 " + (ez + 0.5) + " -90 40"), 260));
        STOPS.add(new Stop("void-as-void-low", List.of(end + "tp @s " + (ex + domR + 140.5) + " 20 " + (ez + 0.5) + " -90 20"), 200));
        int lifeX = ex + domR / 2;
        var lifeChunk = seaL.getChunk(lifeX >> 4, ez >> 4, ChunkStatus.FULL, true);
        int lifeY = Math.max(70, io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(lifeChunk, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lifeX & 15, ez & 15));
        STOPS.add(new Stop("look-domain-life", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active",
                end + "tp @s " + (lifeX + 0.5) + " " + (lifeY + 10) + " " + (ez + 0.5) + " -90 30"), 260));
        if (!all) STOPS.removeIf(st -> onlys.stream().noneMatch(st.name()::startsWith));
        EndOverhaul.LOGGER.info("TOUR planned {} stops; ruin origin {} {} {}, arrival {} {}, Eyrie {} {}", STOPS.size(), ox, oy, oz, ax, az, ex, ez);
    }

    /** The dome at the spawn domain's edge from outside and in, and rough Wastes islands past it. */
    private static void domeAndRoughStops(net.minecraft.server.MinecraftServer server, ClusterLattice l, Cluster c, String end) {
        int e = l.settings().endScale();
        int ex = c.centerX() * e, ez = c.centerZ() * e, rad = c.domainRadius() * e;
        STOPS.add(new Stop("dome-outside", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active",
                "gamemode spectator @s", "time set 18000", "effect clear @s minecraft:night_vision",
                end + "tp @s " + (ex + rad + 90.5) + " 130 " + (ez + 0.5) + " 70 8"), 240));
        STOPS.add(new Stop("dome-outside-wide", List.of(end + "tp @s " + (ex + rad + 260.5) + " 175 " + (ez + 40.5) + " 80 12"), 200));
        STOPS.add(new Stop("dome-inside", List.of(end + "tp @s " + (ex + rad - 60.5) + " 120 " + (ez + 0.5) + " -90 -12"), 200));
        // Rough islands: walk out from the domain's edge along +x until the 2D island field shows land past the Margin.
        for (String kind : new String[] {"rough-wastes", "rough-deep"}) {
            double want = kind.equals("rough-wastes") ? io.github.rowena151.endoverhaul.config.EndOverhaulConfig.biomeMargin() + 80
                    : 1060; // far out past the domain (the rough deep-Wastes terrain; the Kelp Forest itself lies anywhere since Dec 21)
            int[] land = null;
            for (int a = 0; a < 64 && land == null; a++) {
                double ang = a * 0.37;
                for (int d = 0; d < 400 && land == null; d += 8) {
                    double ox = c.centerX() + Math.cos(ang) * (c.domainRadius() + want + d), oz = c.centerZ() + Math.sin(ang) * (c.domainRadius() + want + d);
                    int x = (int) (ox * e), z = (int) (oz * e);
                    if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) > 60
                            && io.github.rowena151.endoverhaul.lattice.EndZones.pastEdge(l, ox, oz) > want - 20) land = new int[] {x, z};
                }
            }
            if (land == null) continue;
            STOPS.add(new Stop(kind, List.of("time set 6000", "effect give @s minecraft:night_vision infinite 0 true",
                    end + "tp @s " + (land[0] - 70.5) + " 115 " + (land[1] - 70.5) + " -45 22"), 320));
            STOPS.add(new Stop(kind + "-under", List.of(end + "tp @s " + (land[0] - 60.5) + " 20 " + (land[1] - 60.5) + " -45 -18"), 160));
        }
        // A big spire (terrain, worldgen/BigSpireDensity): the nearest one past the Margin, from the side and from its foot.
        var spire = io.github.rowena151.endoverhaul.worldgen.BigSpireDensity.nearest(l,
                (int) ((c.centerX() + c.domainRadius() + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.biomeMargin() + 100) * e), c.centerZ() * e, 24);
        if (spire != null) {
            int my = spire.baseY() + (int) (spire.height() / 2);
            STOPS.add(new Stop("rough-bigspire", List.of("time set 6000", "effect give @s minecraft:night_vision infinite 0 true",
                    end + "tp @s " + (spire.x() - 70.5) + " " + (my + 10) + " " + (spire.z() - 40.5) + " facing " + spire.x() + " " + my + " " + spire.z()), 320));
            STOPS.add(new Stop("rough-bigspire-far", List.of(end + "tp @s " + (spire.x() + 110.5) + " " + (my + 30) + " " + (spire.z() + 90.5) + " facing " + spire.x() + " " + my + " " + spire.z()), 200));
        }
    }

    /** A Domain City near the spawn Eyrie, and a Decaying one near a neighbouring domain marked long dead. */
    private static void cityStops(net.minecraft.server.MinecraftServer server, ClusterLattice l, Cluster spawn, String end) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale();
        Cluster dead = l.cluster(spawn.cell().i() + 1, spawn.cell().j());
        server.submit(() -> io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).setState(dead.cell(),
                io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                the.getGameTime() - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
        var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        for (Cluster k : List.of(spawn, dead)) {
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(k.centerX() * e, 64, k.centerZ() * e), 64, false);
            if (found == null) continue;
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) continue;
            var box = start.getBoundingBox();
            var mid = box.getCenter();
            int r = Math.max(box.getXSpan(), box.getZSpan());
            String look = " facing " + mid.getX() + " " + mid.getY() + " " + mid.getZ();
            String name = k == spawn ? "city-domain" : "city-decaying";
            STOPS.add(new Stop(name, List.of("gamemode spectator @s", "time set 6000",
                    end + "tp @s " + (mid.getX() - r * 0.7) + " " + (box.maxY() + 10) + " " + (mid.getZ() - r * 0.7) + look), 400));
            STOPS.add(new Stop(name + "-close", List.of(end + "tp @s " + (mid.getX() - 14) + " " + (box.minY() + 18) + " " + (mid.getZ() - 14) + look), 200));
        }
    }

    /**
     * The arrival court (the old gate ruins' stones, moved beside a spawn-cluster arrival room), one of each form: from the room's side,
     * from beyond it looking back, from the side, close at the Wayfinder stone and urn, and from above.
     */
    private static void courtStops(net.minecraft.server.MinecraftServer server, ClusterLattice l, Cluster c, String end) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale();
        var room = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, EndOverhaul.id("arrival_room")));
        var forms = new java.util.HashSet<Integer>();
        int k = 0;
        for (Cluster near : l.clustersAround(c.centerX(), c.centerZ(), 1)) for (Satellite s : near.satellites()) {
            if (forms.size() == 3) break;
            int rx = s.x() * e, rz = s.z() * e;
            var start = the.getChunk(rx >> 4, rz >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(room.value());
            if (start == null) continue;
            var court = start.getPieces().stream().filter(p -> p instanceof io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece)
                    .map(p -> (io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece) p).findFirst().orElse(null);
            if (court == null) continue;
            if (!forms.add(court.formForTest())) continue; // one of each form
            BlockPos o = court.originForTest();
            double ux = Math.signum(o.getX() - rx) * (Math.abs(o.getX() - rx) >= Math.abs(o.getZ() - rz) ? 1 : 0);
            double uz = ux != 0 ? 0 : Math.signum(o.getZ() - rz);
            double px = -uz, pz = ux, cx = o.getX() + 0.5, cy = o.getY(), cz = o.getZ() + 0.5;
            String n = "court" + (k == 0 ? "" : "-" + k);
            String at = " facing " + cx + " " + (cy + 1) + " " + cz;
            EndOverhaul.LOGGER.info("TOUR arrival court {} at {} (form {}), room at {} {}", n, o.toShortString(), court.formForTest(), rx, rz);
            STOPS.add(new Stop(n + "-approach", List.of("gamemode spectator @s", "effect clear @s minecraft:night_vision",
                    end + "tp @s " + (cx - ux * 13 + px * 5) + " " + (cy + 12) + " " + (cz - uz * 13 + pz * 5) + at), 300));
            STOPS.add(new Stop(n + "-beyond", List.of(end + "tp @s " + (cx + ux * 18) + " " + (cy + 8) + " " + (cz + uz * 18) + at), 120));
            STOPS.add(new Stop(n + "-side", List.of(end + "tp @s " + (cx + px * 16 + ux * 2) + " " + (cy + 4) + " " + (cz + pz * 16 + uz * 2) + at), 120));
            double sx = cx + ux * 6, sz = cz + uz * 6;
            STOPS.add(new Stop(n + "-cairn", List.of(end + "tp @s " + (cx + ux * 1.5 + px * 3) + " " + (cy + 2) + " " + (cz + uz * 1.5 + pz * 3)
                    + " facing " + sx + " " + (cy + 1.5) + " " + sz), 120));
            STOPS.add(new Stop(n + "-above", List.of(end + "tp @s " + (cx - ux * 4) + " " + (cy + 26) + " " + (cz - uz * 4) + at), 120));
            k++;
        }
        if (k == 0) EndOverhaul.LOGGER.warn("TOUR no spawn-cluster arrival room has a court");
    }

    /**
     * T14, domain weather in the spawn domain: a Dragon Storm over the Roost (its deck spiralling in, a purple bolt on a
     * pillar), then in the grove an Ember Fall, a Hush, and a Mote Swarm by night; clear again at the end.
     */
    private static void weatherStops(net.minecraft.server.MinecraftServer server) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int ex = c.centerX() * e, ez = c.centerZ() * e;
        int[] perch = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(c, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
        int gx = ex + 70, gz = ez - 30; // the Enhanced Grove on the Eyrie's own island
        String end = "execute in minecraft:the_end ";
        String cell = c.cell().i() + " " + c.cell().j();
        String w = "endoverhaul weather " + cell + " ";
        ServerLevel endL = server.getLevel(Level.END);
        STOPS.add(new Stop("weather-storm", List.of("gamemode spectator @s", "time set 6000", "effect give @s minecraft:night_vision infinite 0 true",
                "endoverhaul domain set " + cell + " active", w + "dragon_storm 900",
                end + "run tp @s " + (perch[0] - 70.5) + " 150 " + (perch[1] - 70.5) + " -45 25"), 300));
        STOPS.add(new Stop("weather-storm-near", List.of(end + "run tp @s " + (perch[0] - 45.5) + " 135 " + (perch[1] - 45.5) + " -45 8"), 120));
        STOPS.add(new Stop("weather-storm-bolt", List.of(), 2, () -> {
            var pillars = io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(endL.getSeed(), c);
            for (int i = 0; i < pillars.size(); i++) {
                BlockPos at = io.github.rowena151.endoverhaul.dragon.Roost.ground(endL, perch[0] + pillars.get(i).dx(), perch[1] + pillars.get(i).dz());
                if (at == null) continue;
                EndOverhaul.LOGGER.info("TOUR purple strike at {} scorched {}", at, io.github.rowena151.endoverhaul.weather.DomainWeather.strike(endL, at));
            }
        }));
        STOPS.add(new Stop("weather-storm-grove-go", List.of(end + "run tp @s " + gx + " 120 " + gz), 160));
        STOPS.add(new Stop("weather-storm-grove", List.of(end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~ ~6 ~ 90 -5"), 160));
        STOPS.add(new Stop("weather-ember", List.of("effect clear @s minecraft:night_vision", w + "ember_fall 900",
                end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~ ~4 ~ 30 10"), 300));
        STOPS.add(new Stop("weather-hush", List.of(w + "hush 900"), 300));
        STOPS.add(new Stop("weather-swarm", List.of("time set 18000", w + "mote_swarm 900",
                end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~ ~5 ~ 120 15"), 320));
        STOPS.add(new Stop("weather-swarm-wide", List.of(end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~-12 ~14 ~-12 -45 35"), 80));
        STOPS.add(new Stop("weather-clear", List.of(w + "clear", "time set 6000"), 240));
    }

    /** A Chorus Grove inside the spawn cluster's domain, and the tendrils under a deep-Wastes island. */
    private static void biomeStops(net.minecraft.server.MinecraftServer server) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int gx = (int) ((c.centerX() + c.domainRadius() * 0.5) * e), gz = c.centerZ() * e;
        // The Grove is pockets now (V1-D): the nearest spot to the Eyrie deep in a pocket over thick land.
        search:
        for (double f = 0.1; f < 0.7; f += 0.01)
            for (int k = 0; k < 48; k++) {
                double a = k * Math.PI / 24;
                int x = (int) ((c.centerX() + Math.cos(a) * c.domainRadius() * f) * e), z = (int) ((c.centerZ() + Math.sin(a) * c.domainRadius() * f) * e);
                if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.groveDepth(l, x, z) > 50
                        && io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) > 50) {
                    gx = x;
                    gz = z;
                    break search;
                }
            }
        String end = "execute in minecraft:the_end ";
        // High over the domain: the Grove's pockets among the Wastes (chorus trees, moss and soil on some islands, bare End Stone on others).
        // Under the breath clouds (about y 160), so the islands show.
        STOPS.add(new Stop("biome-high-arrive", List.of("gamemode spectator @s", "time set 6000", end + "run tp @s " + gx + " 138 " + gz + " 0 90"), 300));
        STOPS.add(new Stop("biome-high", List.of(end + "run tp @s " + gx + " 138 " + gz + " 0 90"), 120));
        STOPS.add(new Stop("biome-high-oblique", List.of(end + "run tp @s " + (gx - 120) + " 130 " + (gz - 120) + " -45 28"), 200));
        STOPS.add(new Stop("biome-high-back", List.of(end + "run tp @s " + (gx + 120) + " 130 " + (gz + 120) + " 135 28"), 200));
        STOPS.add(new Stop("biome-grove-arrive", List.of("gamemode spectator @s", "time set 6000", end + "run tp @s " + gx + " 120 " + gz), 200));
        STOPS.add(new Stop("biome-grove", List.of(end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~ ~3 ~ 30 10"), 100));
        // A herd of Breath Grazers over the grove (the final model), held still for the camera, one feeding in a cloud.
        String g = end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run summon endoverhaul:breath_grazer ";
        STOPS.add(new Stop("biome-grove-grazer", List.of(g + "~3 ~4 ~6 {PersistenceRequired:1b,NoAI:1b,Rotation:[200f,0f]}", g + "~-2 ~5 ~9 {PersistenceRequired:1b,NoAI:1b,Rotation:[160f,0f]}",
                g + "~6 ~6 ~12 {PersistenceRequired:1b,NoAI:1b,Rotation:[120f,0f]}",
                end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~ ~5 ~ 0 10"), 100));
        STOPS.add(new Stop("biome-grove-grazer-close", List.of(end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~6 ~6 ~2 facing ~3 ~5 ~6"), 60));
        // Two End Brewers (stand-in model): one bubbling with Regeneration, one empty.
        String br = end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run summon endoverhaul:end_brewer ";
        STOPS.add(new Stop("biome-grove-brewer", List.of(br + "~4 ~ ~3 {PersistenceRequired:1b,NoAI:1b,BrewState:1,BrewTicks:99999,Potion:\"minecraft:regeneration\",Rotation:[200f,0f]}",
                br + "~2 ~ ~5 {PersistenceRequired:1b,NoAI:1b,Rotation:[160f,0f]}",
                end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~3 ~2 ~0 facing ~3 ~0.5 ~4"), 80));
        // A pair of Wyrms drifting over the grove, one seen side-on up close.
        String w = end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run summon endoverhaul:wyrm ";
        STOPS.add(new Stop("biome-grove-wyrm", List.of(w + "~-10 ~12 ~8 {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f]}", w + "~-6 ~15 ~14 {PersistenceRequired:1b,NoAI:1b,Rotation:[140f,0f]}",
                end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~-10 ~13 ~2 facing ~-10 ~12 ~8"), 100));
        // A Wyrm's shadow beside them, held still.
        STOPS.add(new Stop("biome-grove-wyrm-shadow", List.of(end + "positioned " + gx + " 0 " + gz
                + " positioned over motion_blocking run summon endoverhaul:wyrm_shadow ~-12 ~13 ~6 {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f]}",
                end + "positioned " + gx + " 0 " + gz + " positioned over motion_blocking run tp @s ~-12 ~13.5 ~3 facing ~-12 ~13 ~6"), 60));
        var rnd = new java.util.Random(11);
        for (int i = 0; i < 20000; i++) {
            int x = rnd.nextInt(400000) - 200000, z = rnd.nextInt(400000) - 200000;
            if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x, z) != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.DEEP) continue;
            if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) < 60) continue;
            STOPS.add(new Stop("biome-kelp-arrive", List.of(end + "run tp @s " + (x + 14) + " 8 " + z), 200));
            STOPS.add(new Stop("biome-kelp", List.of(end + "run tp @s " + (x + 18) + " 6 " + z + " facing " + x + " 22 " + z), 100));
            // Void Drifters on the tears there: two large, three small, held still for the camera.
            String nbt = "{PersistenceRequired:1b,NoAI:1b,Large:%db}";
            STOPS.add(new Stop("drifter", List.of(
                    // The first large one carries a rider-sized stand, to check the seat against the model.
                    end + "run summon endoverhaul:void_drifter " + (x + 26) + " -0.45 " + (z - 2)
                            + " {PersistenceRequired:1b,NoAI:1b,Large:1b,Passengers:[{id:\"minecraft:armor_stand\",ShowArms:1b}]}",
                    end + "run summon endoverhaul:void_drifter " + (x + 31) + " -0.45 " + (z + 3) + " {PersistenceRequired:1b,NoAI:1b,Large:1b,ChorusSaddle:1b}", // T17: saddled
                    end + "run summon endoverhaul:void_drifter " + (x + 24) + " -1.3 " + (z + 2) + " " + String.format(nbt, 0),
                    end + "run summon endoverhaul:void_drifter " + (x + 25) + " -1.3 " + (z + 4) + " " + String.format(nbt, 0),
                    end + "run summon endoverhaul:void_drifter " + (x + 28) + " -1.3 " + (z - 4) + " " + String.format(nbt, 0),
                    end + "run tp @s " + (x + 20) + " 2.5 " + z + " facing " + (x + 27) + " -0.5 " + z), 120));
            STOPS.add(new Stop("drifter-close", List.of(end + "run tp @s " + (x + 23) + " 1.2 " + (z - 1) + " facing " + (x + 26) + " -0.5 " + (z - 2)), 60));
            break;
        }
        // The Crystal Shelf: spires on an outer-Wastes island, seen from just off its edge.
        var srnd = new java.util.Random(23);
        for (int i = 0; i < 20000; i++) {
            int x = srnd.nextInt(400000) - 200000, z = srnd.nextInt(400000) - 200000;
            if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x, z)
                    != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.SHELF) continue;
            if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) < 60) continue;
            STOPS.add(new Stop("biome-shelf-arrive", List.of(end + "run tp @s " + x + " 120 " + z), 200));
            STOPS.add(new Stop("biome-shelf", List.of(end + "positioned " + x + " 0 " + z + " positioned over motion_blocking run tp @s ~-18 ~9 ~-18 facing ~ ~2 ~"), 100));
            break;
        }
    }

    /**
     * A ride through the Lattice (w5 B): from a standing well near the spawn cluster along its well road, shot mid-flight
     * looking ahead (the bound figure with its glimpse label and sign stars, passing wells), again a moment later, and
     * then with the gaze held on the nearest passing well (the divert hint on the action bar).
     */
    private static void latticeStops(Minecraft mc, net.minecraft.server.MinecraftServer server) {
        // The End before and after the rides: under a shader pack, which the Lattice goes without, both must look the same.
        List<String> home = List.of("gamemode spectator @s", "execute in minecraft:the_end run tp @s 0.5 110 -140.5 0 10");
        STOPS.add(new Stop("lattice-before", home, 160));
        STOPS.add(new Stop("lattice-ride", List.of(), 100, () -> latticeRide(server)));
        STOPS.add(new Stop("lattice-ride-2", List.of(), 30));
        // Third person, the inventory, a pop-up and a chat line are all asked for: the shot must show the sky alone.
        STOPS.add(new Stop("lattice-ride-locked", List.of("say A line of chat"), 16, () -> mc.execute(() -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            mc.getToasts().addToast(new net.minecraft.client.gui.components.toasts.SystemToast(
                    net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION, net.minecraft.network.chat.Component.literal("A pop-up"), null));
            if (mc.player != null) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            EndOverhaul.LOGGER.info("TOUR LATTICE LOCK in the Lattice {}, screen {}", LatticeClient.inLattice(), mc.screen);
        })));
        STOPS.add(new Stop("lattice-ride-look", List.of(), 16, () -> perTick = ClientTour::lookAtPassingWell));
        STOPS.add(new Stop("lattice-ride-star", List.of(), 16, () -> perTick = () -> lookAtFixedStar(false)));
        STOPS.add(new Stop("lattice-ride-star-open", List.of(), 16, () -> perTick = () -> lookAtFixedStar(true)));
        // A ride in to the origin: what stands over it, from the corner of the eye (there) and looked at (gone), far, halfway and near.
        STOPS.add(new Stop("lattice-eye-far", List.of(), 60, () -> {
            var p = player0();
            var end = server.getLevel(net.minecraft.world.level.Level.END);
            if (p == null || end == null) return;
            p.teleportTo(end, 40000.5, 200, 0.5, 90, 0);
            EndOverhaul.LOGGER.info("TOUR LATTICE EYE ride in {}", io.github.rowena151.endoverhaul.travel.LatticeTravel.enterGuided(p, 1500, 0));
            perTick = () -> besideMarker(14);
        }));
        STOPS.add(new Stop("lattice-eye-gone", List.of(), 60, () -> perTick = () -> besideMarker(0)));
        for (String at : List.of("half", "nearer", "near")) STOPS.add(new Stop("lattice-eye-" + at, List.of(), 70, () -> perTick = () -> besideMarker(30)));
        // Another ride, on which every key the game and the mods beside us have is pressed, as the keyboard sends it: none may
        // open a thing or turn the view. F12 beforehand: Quark's camera mode, if it is here, is on as the ride begins.
        STOPS.add(new Stop("lattice-keys-in", List.of(), 60, () -> {
            mc.execute(() -> mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), org.lwjgl.glfw.GLFW.GLFW_KEY_F12, 0, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0));
            latticeRide(server);
        }));
        var keys = latticeKeys(mc);
        STOPS.add(new Stop("lattice-keys", List.of(), keys.size() + 8, () -> {
            int[] at = {-1};
            perTick = () -> mc.execute(() -> {
                if (at[0] >= 0 && at[0] < keys.size()) {
                    var key = keys.get(at[0]);
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key.getKey().getValue(), 0, 0, 0);
                    if (mc.screen != null || !mc.options.getCameraType().isFirstPerson() || mc.options.hideGui)
                        EndOverhaul.LOGGER.warn("TOUR LATTICE LOCK broken by {} ({}): screen {}, view {}, HUD off {}", key.getName(),
                                key.getTranslatedKeyMessage().getString(), mc.screen, mc.options.getCameraType(), mc.options.hideGui);
                    mc.setScreen(null);
                    mc.options.hideGui = false;
                }
                if (++at[0] < keys.size())
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), keys.get(at[0]).getKey().getValue(), 0, 1, 0);
                else if (at[0] == keys.size())
                    EndOverhaul.LOGGER.info("TOUR LATTICE LOCK {} keys pressed, still in the Lattice {}", keys.size(), LatticeClient.inLattice());
            });
        }));
        STOPS.add(new Stop("lattice-after", home, 160));
    }

    /** Turns the traveller to look {@code aside} degrees to the right of what stands over the origin, and says how much of it is there. */
    private static void besideMarker(float aside) {
        var p = player0();
        if (p == null) return;
        var trip = p.getData(io.github.rowena151.endoverhaul.registry.ModLattice.TRIP);
        if (!trip.active()) return;
        double[] m = io.github.rowena151.endoverhaul.lattice.LatticeSky.marker(trip.x(), trip.z(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.latticeSky());
        float up = (float) Math.toDegrees(Math.asin(m[1]));
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-m[0], m[2])) + aside, aside == 0 ? -up : -Math.max(0, up - aside));
        if (p.tickCount % 10 == 0) EndOverhaul.LOGGER.info("TOUR LATTICE EYE {} blocks out, {} degrees wide, looked {} beside it, there {}",
                Math.round(Math.hypot(trip.x(), trip.z())), Math.round(m[3] * 2), aside, String.format(java.util.Locale.ROOT, "%.2f", LatticeMarker.there()));
    }

    /** Starts a ride from a standing well near the spawn cluster. */
    private static void latticeRide(net.minecraft.server.MinecraftServer server) {
        var p = player0();
        var end = server.getLevel(net.minecraft.world.level.Level.END);
        if (p == null || end == null) return;
        var l = EndLattice.get(server);
        io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site from = null;
        for (var s : io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).near(0, 0, 14000))
            if (io.github.rowena151.endoverhaul.worldgen.FirstSites.standing(l, s.ri(), s.rj()).isPresent()) {
                from = s;
                break;
            }
        if (from == null) {
            EndOverhaul.LOGGER.warn("TOUR no standing well for the Lattice ride");
            return;
        }
        // Facing away from the origin: the road leads on out into the Wastes.
        float yaw = (float) Math.toDegrees(Math.atan2(-from.x(), from.z()));
        var to = io.github.rowena151.endoverhaul.first.Wells.road(end, from.x() + 0.5, from.z() + 0.5, yaw, null, 64);
        if (to.isEmpty()) {
            EndOverhaul.LOGGER.warn("TOUR no well road from {} {}", from.x(), from.z());
            return;
        }
        for (var s : io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).near(from.x(), from.z(), 6000)) // as one who has been to them
            if (io.github.rowena151.endoverhaul.first.Wells.stands(end, s)) io.github.rowena151.endoverhaul.first.KnownWells.learn(p, s.x(), s.z());
        p.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        p.teleportTo(end, from.x() + 0.5, 200, from.z() + 0.5, yaw + 180, 0); // their back to it: the ride itself turns them
        int tx = to.get().x(), tz = to.get().z();
        boolean in = io.github.rowena151.endoverhaul.travel.LatticeTravel.enterGuided(p, tx, tz);
        EndOverhaul.LOGGER.info("TOUR Lattice ride from {} {} to {} {} ({}): facing {}", from.x(), from.z(), tx, tz, in, p.getYRot());
    }

    /** One mapping for each keyboard key in use, but those that should still work on a ride (chat, commands) or act on the window. */
    private static List<net.minecraft.client.KeyMapping> latticeKeys(Minecraft mc) {
        var o = mc.options;
        var leave = List.of(o.keyChat, o.keyCommand, o.keyScreenshot, o.keyFullscreen, o.keyJump);
        var taken = new java.util.HashSet<com.mojang.blaze3d.platform.InputConstants.Key>();
        for (var key : leave) taken.add(key.getKey());
        var out = new ArrayList<net.minecraft.client.KeyMapping>();
        for (var key : o.keyMappings)
            if (!key.isUnbound() && key.getKey().getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM && taken.add(key.getKey())) out.add(key);
        return out;
    }

    /** The tourist's gaze on the first Fixed Star of their sky; {@code known}: as one who has touched it. */
    private static void lookAtFixedStar(boolean known) {
        var p = player0();
        if (p == null) return;
        var trip = p.getData(io.github.rowena151.endoverhaul.registry.ModLattice.TRIP);
        if (!trip.active()) return;
        int[] s = io.github.rowena151.endoverhaul.travel.LatticeRoad.stars(p, trip);
        if (s.length < 3) return;
        if (known) p.setData(io.github.rowena151.endoverhaul.registry.ModLattice.KNOWN_STARS,
                io.github.rowena151.endoverhaul.skylayer.KnownStars.of(p).with(s[0], s[1]));
        var c = io.github.rowena151.endoverhaul.travel.LatticeRoad.starDirs(List.<int[]>of(new int[] {s[0], s[1]}), trip.x(), trip.z(), trip.targetX(), trip.targetZ()).get(0);
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-c.x(), c.z())), (float) -Math.toDegrees(Math.asin(c.y())));
    }

    /** The tourist's gaze on the nearest passing well that can be picked, as a player tracking it would hold it. */
    private static int[] lookedAt;

    private static void lookAtPassingWell() {
        var p = player0();
        if (p == null) return;
        var server = p.server;
        var trip = p.getData(io.github.rowena151.endoverhaul.registry.ModLattice.TRIP);
        if (!trip.active()) return;
        var l = EndLattice.get(server);
        List<int[]> ok = new ArrayList<>();
        for (var s : io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).near(trip.x(), trip.z(), io.github.rowena151.endoverhaul.config.LatticeSkyConfig.wellRange()))
            if (io.github.rowena151.endoverhaul.worldgen.FirstSites.standing(l, s.ri(), s.rj()).isPresent()
                    && io.github.rowena151.endoverhaul.lattice.LatticeGlimpse.divertable(s.x(), s.z(), trip.x(), trip.z(), trip.targetX(), trip.targetZ(),
                            trip.entryX(), trip.entryZ(), io.github.rowena151.endoverhaul.config.LatticeSkyConfig.divertClear())) ok.add(new int[] {s.x(), s.z()});
        List<int[]> picked = new ArrayList<>();
        var dirs = io.github.rowena151.endoverhaul.travel.LatticeRoad.pickable(ok, trip.x(), trip.z(), trip.targetX(), trip.targetZ(),
                io.github.rowena151.endoverhaul.config.LatticeSkyConfig.wellLook(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.latticeSky(), picked);
        if (dirs.isEmpty()) return;
        int k = 0;
        for (int i = 0; i < picked.size(); i++)
            if (lookedAt != null && picked.get(i)[0] == lookedAt[0] && picked.get(i)[1] == lookedAt[1]) k = i; // keep tracking the same one
        lookedAt = picked.get(k);
        var c = dirs.get(k);
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-c.x(), c.z())), (float) -Math.toDegrees(Math.asin(c.y())));
    }

    /** The First's small frame in the nearest Ancient City, then the city's cold room and its mural. */
    private static void deadStops(Minecraft mc, net.minecraft.server.MinecraftServer server) {
        ServerLevel ow = server.overworld();
        var city = ow.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.ANCIENT_CITY);
        var found = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, net.minecraft.core.HolderSet.direct(city), BlockPos.ZERO, 100, false);
        if (found == null) return;
        BlockPos start = found.getFirst(), portal = null;
        var dead = io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get();
        for (int cx = -4; cx <= 4 && portal == null; cx++)
            for (int cz = -4; cz <= 4 && portal == null; cz++) {
                var ch = ow.getChunk((start.getX() >> 4) + cx, (start.getZ() >> 4) + cz);
                for (BlockPos q : BlockPos.betweenClosed(ch.getPos().getMinBlockX(), -60, ch.getPos().getMinBlockZ(), ch.getPos().getMaxBlockX(), -1, ch.getPos().getMaxBlockZ()))
                    if (ch.getBlockState(q).is(dead) && !ch.getBlockState(q.below()).is(dead)) {
                        portal = q.immutable();
                        break;
                    }
            }
        if (portal == null) {
            EndOverhaul.LOGGER.warn("TOUR no First frame near the Ancient City at {}", start);
            return;
        }
        BlockPos fr = portal;
        var front = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.besidePortal(ow, fr);
        double bx = front.x + (front.x - (fr.getX() + 0.5)) * 2, bz = front.z + (front.z - (fr.getZ() + 0.5)) * 2;
        String ow1 = "execute in minecraft:overworld run ";
        STOPS.add(new Stop("dead-frame", List.of("gamemode creative @s", "effect give @s minecraft:night_vision infinite 0 true",
                ow1 + "tp @s " + bx + " " + (fr.getY() + 0.2) + " " + bz + " facing " + (fr.getX() + 0.5) + " " + (fr.getY() + 1) + " " + (fr.getZ() + 0.5)), 200));
        STOPS.add(new Stop("dead-room", List.of(), 140, () -> server.submit(() -> {
            var p = mc.player == null ? null : server.getPlayerList().getPlayer(mc.player.getUUID());
            var t = p == null ? null : io.github.rowena151.endoverhaul.deadlattice.DeadLattice.enterCity(ow, p, fr);
            if (t != null) p.changeDimension(t);
        }).join()));
        String in = "execute in endoverhaul:dead_lattice run tp @s ~ ~ ~ ";
        STOPS.add(new Stop("dead-room-door", List.of(in + "180 5"), 60));
        STOPS.add(new Stop("dead-mural", List.of("execute in endoverhaul:dead_lattice run tp @s ~ ~1 ~10 0 -12"), 60));
    }

    /** Charged gear on the tourist (server side), and the camera to look at it with. */
    private static void overchargeKit(Minecraft mc, net.minecraft.client.CameraType camera) {
        var p = mc.getSingleplayerServer().getPlayerList().getPlayer(tourist);
        if (p == null) return;
        long id = 7;
        p.setData(io.github.rowena151.endoverhaul.registry.ModOvercharge.CHARGE_ID, id);
        java.util.function.Function<net.minecraft.world.item.Item, net.minecraft.world.item.ItemStack> charged = item -> {
            var st = new net.minecraft.world.item.ItemStack(item);
            st.set(io.github.rowena151.endoverhaul.registry.ModOvercharge.CHARGE.get(),
                    new io.github.rowena151.endoverhaul.overcharge.Charge(48, 64, id, java.util.Optional.empty(), true, java.util.Optional.empty()));
            st.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            return st;
        };
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, charged.apply(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        var potion = net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.SWIFTNESS);
        io.github.rowena151.endoverhaul.overcharge.GoldenChorus.apply(potion);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, potion);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, charged.apply(net.minecraft.world.item.Items.IRON_HELMET));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, charged.apply(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, charged.apply(net.minecraft.world.item.Items.NETHERITE_LEGGINGS));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_BOOTS));
        p.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModOvercharge.GOLDEN_CHORUS_FRUIT.get(), 3));
        mc.execute(() -> mc.options.setCameraType(camera));
    }

    private static int gateY(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--)
            if (level.getBlockState(new BlockPos(x, y, z)).is(io.github.rowena151.endoverhaul.registry.ModRift.RIFT_GATE.get())) return y;
        EndOverhaul.LOGGER.warn("TOUR no Rift Gate in column {} {}", x, z);
        return 80;
    }

    private static List<String> cat(List<String> a, String b) {
        List<String> out = new ArrayList<>(a);
        out.add(b);
        return out;
    }

    static boolean inEnd(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.END;
    }

    /** Holds every Breath Grazer in the End in the layer (true) or at its nest (false), logging where they are. */
    private static void holdGrazers(boolean layer) {
        var theEnd = Minecraft.getInstance().getSingleplayerServer().getLevel(net.minecraft.world.level.Level.END);
        var all = new ArrayList<io.github.rowena151.endoverhaul.entity.BreathGrazer>();
        theEnd.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(io.github.rowena151.endoverhaul.entity.BreathGrazer.class), g -> true, all);
        for (var g : all) {
            g.holdPhase(layer, g.nest() != null ? g.nest() : g.blockPosition());
            EndOverhaul.LOGGER.info("TOUR grazer {} at {}, nest {}, layer {}", g.getId(), g.blockPosition(), g.nest(), layer);
        }
    }

    /** Holds or lets go of Spyglass Improvements' hotkey, and logs what the player is scoping with. */
    private static void siKey(boolean down) {
        Minecraft.getInstance().execute(() -> {
            try {
                var key = (net.minecraft.client.KeyMapping) Class.forName("me.juancarloscp52.spyglass_improvements.client.SpyglassImprovementsClient")
                        .getField("useSpyglass").get(null);
                key.setDown(down);
                var p = Minecraft.getInstance().player;
                EndOverhaul.LOGGER.info("TOUR SI key {}: offhand {}, using {}, scoping {}", down, p.getOffhandItem(), p.getUseItem(), p.isScoping());
            } catch (ReflectiveOperationException e) {
                EndOverhaul.LOGGER.warn("TOUR no Spyglass Improvements hotkey", e);
            }
        });
    }

    /**
     * Animation pass: a row of NoAI {@code type}s on an end stone deck, each named {@code anim:<clip>} so it plays that
     * clip (Anims.tourPose), facing west; shots from the side (twice, a moment apart) and from above, names hidden.
     */
    /** Animation pass: shows the HUD again after a row (and its extra stops). */
    private static void animEnd(String stop) {
        STOPS.add(new Stop(stop + "-end", List.of(), 1, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false)));
    }

    private static void animRow(String stop, String ow1, String type, String nbt, int x0, int y, int z, double gap, double camDist, String... clips) {
        List<String> cmds = new ArrayList<>(List.of("time set noon", "gamemode spectator @s", "effect give @s minecraft:night_vision infinite 0 true",
                ow1 + "kill @e[type=endoverhaul:" + type + "]",
                ow1 + "fill " + (x0 - 2) + " " + y + " " + (z - 3) + " " + (x0 + (int) Math.ceil(gap * clips.length) + 2) + " " + y + " " + (z + 3) + " minecraft:end_stone"));
        for (int i = 0; i < clips.length; i++)
            cmds.add(ow1 + "summon endoverhaul:" + type + " " + (x0 + 0.5 + gap * i) + " " + (y + 1) + " " + (z + 0.5)
                    + " {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f],CustomName:'\"anim:" + clips[i] + "\"'" + nbt + "}");
        double mid = x0 + 0.5 + gap * (clips.length - 1) / 2.0;
        cmds.add(ow1 + "tp @s " + mid + " " + (y + 1.6) + " " + (z + 0.5 - camDist * clips.length / 2.5) + " 0 12");
        STOPS.add(new Stop(stop + "-go", cmds, 100, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
        STOPS.add(new Stop(stop, List.of(), 40));
        STOPS.add(new Stop(stop + "-later", List.of(), 7));
        STOPS.add(new Stop(stop + "-near", List.of(ow1 + "tp @s " + (x0 + 0.5 + gap) + " " + (y + 1.5) + " " + (z + 0.5 - camDist) + " 0 18"), 30));
        STOPS.add(new Stop(stop + "-top", List.of(ow1 + "tp @s " + mid + " " + (y + 1 + camDist * clips.length / 2.5) + " " + (z + 0.5) + " 0 90"), 30));
        STOPS.add(new Stop(stop + "-top-near", List.of(ow1 + "tp @s " + (x0 + 0.5 + gap) + " " + (y + 1 + camDist) + " " + (z + 0.5) + " 0 90"), 30));
    }

    /** Six NoAI copies of one creature in a row on a stone deck, shot at noon and at midnight (ETF variants and glow). */
    private static void etfRow(String stop, String ow1, String type, int x0, int y, int z, double gap) {
        int n = 6;
        List<String> cmds = new ArrayList<>(List.of("time set noon", "gamemode spectator @s", "effect clear @s",
                ow1 + "kill @e[type=endoverhaul:" + type + "]",
                ow1 + "fill " + (x0 - 2) + " " + y + " " + (z - 3) + " " + (x0 + (int) Math.ceil(gap * n) + 2) + " " + y + " " + (z + 3) + " minecraft:end_stone"));
        for (int i = 0; i < n; i++)
            cmds.add(ow1 + "summon endoverhaul:" + type + " " + (x0 + 0.5 + gap * i) + " " + (y + 1) + " " + (z + 0.5)
                    + " {PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[" + (150 + i * 12) + "f,0f]}");
        double mid = x0 + 0.5 + gap * (n - 1) / 2.0;
        cmds.add(ow1 + "tp @s " + mid + " " + (y + 1.5 + gap) + " " + (z + 0.5 - gap * 3.4) + " 0 20");
        STOPS.add(new Stop(stop + "-go", cmds, 100, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true)));
        STOPS.add(new Stop(stop, List.of(), 40));
        STOPS.add(new Stop(stop + "-night", List.of("time set midnight"), 40));
    }

    private static int groundAt(net.minecraft.server.level.ServerLevel level, int x, int z) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
    }
}
