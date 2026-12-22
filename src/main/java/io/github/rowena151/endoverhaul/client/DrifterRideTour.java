package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.DrifterSpawner;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev-only: a real client rides a Void Drifter with the real keys, with a pig on the second seat. Jump is held well past a
 * full bar, the way a player holds it; the leap goes through a hung strand of Void Tendrils and comes down in a glide; then
 * it is set on a slab of End Stone and ridden off it. Heights, speeds and the strand's fate go to the log ("TOUR ride ...").
 * Run with {@code scripts/tour.sh ride}.
 */
final class DrifterRideTour {
    private DrifterRideTour() {}

    private static MinecraftServer server;
    private static ServerLevel end;
    private static VoidDrifter mount;
    private static BlockPos sea;
    /** Client: ticks jump is still held, whether forward is held, the look, and the flight's record. */
    private static volatile int jumpTicks;
    private static volatile boolean forward, back, sprint, track, riding;
    private static volatile float look, yaw, turn;
    /** A film: no second rider. */
    private static boolean alone;
    private static double startY, peak, lastY, topX, topZ;
    private static int ticks;

    static void stops(MinecraftServer srv, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> keys());
        sink.add("ride-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode creative @s", "effect give @s minecraft:night_vision infinite 0 true"), 120, DrifterRideTour::setUp);
        sink.add("ride-seats", List.of(), 120, () -> {
            mount.teleportTo(sea.getX() + 0.5, sea.getY() + 0.6, sea.getZ() + 0.5); // it has drifted off since
            mount.setYRot(0.0F);
            aboard(); // once the client has the End: a ride started in the same tick as the trip there is lost
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().options.hideGui = true;
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
        });
        sink.add("ride-fed", List.of(), 9, () -> server.execute(() -> mount.feedPip()));
        sink.add("ride-fed-later", List.of(), 8, () -> server.execute(() -> mount.setFed(0)));
        sink.add("ride-rise", List.of(), 60, () -> { // held 40 ticks, then let go: 20 ticks into the rise
            jumpTicks = 40;
            track = true;
        });
        sink.add("ride-rise-later", List.of(), 5, null);
        sink.add("ride-top", List.of(), 57, null);
        for (int i = 0; i < 5; i++) sink.add("ride-flare-" + i, List.of(), 4, null);
        sink.add("ride-glide", List.of(), 40, () -> strand());
        sink.add("ride-dive", List.of(), 25, () -> look = 60.0F);
        sink.add("ride-plunge", List.of(), 25, () -> { look = 45.0F; forward = sprint = true; });
        sink.add("ride-swoop", List.of(), 10, () -> { look = -40.0F; forward = sprint = false; });
        sink.add("ride-brake", List.of(), 40, () -> { look = 0.0F; back = true; });
        sink.add("ride-down", List.of(), 200, () -> { back = false; mount.setChorusSaddled(true); });
        sink.add("ride-slab", List.of(), 40, () -> { track = false; slab(); });
        sink.add("ride-creep", List.of(), 240, () -> { aboard(); track = true; forward = true; });
        sink.add("ride-off-edge", List.of(), 200, null);
        sink.add("ride-pool", List.of(), 60, () -> { track = forward = false; pool(); });
        sink.add("ride-swim-top", List.of(), 40, () -> { aboard(); track = true; ticks = 0; look = 10.0F; });
        sink.add("ride-swim-down", List.of(), 22, () -> { look = 45.0F; forward = true; });
        sink.add("ride-swim-first", List.of(), 12, () -> { look = 0.0F; Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON)); });
        sink.add("ride-swim-up", List.of(), 14, () -> { look = -45.0F; Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK)); });
        sink.add("ride-swim-out", List.of(), 22, () -> sprint = true);
        sink.add("ride-done", List.of("kill @e[type=endoverhaul:void_drifter]"), 10, () -> { track = forward = sprint = false; });
    }

    /**
     * The ride as a short film: fed, a leap's glide, a plunge, the swoop out of it, then a swim in a hanging lake. The game is slowed
     * while it rolls, for the film goes by game time. Run with {@code scripts/drifter-clip.sh}.
     */
    static void clip(MinecraftServer srv, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        alone = true;
        FilmTour.ownCamera();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> keys());
        sink.add("clip-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode creative @s"), 160, DrifterRideTour::setUp);
        sink.add("clip-seat", List.of(), 160, () -> {
            mount.teleportTo(sea.getX() + 0.5, sea.getY() + 0.6, sea.getZ() + 0.5);
            mount.setChorusSaddled(true);
            aboard();
            view(CameraType.THIRD_PERSON_FRONT);
        });
        sink.add("clip-fed-roll", List.of(), 14, () -> roll("1-fed"));
        sink.add("clip-fed", List.of(), 50, () -> server.execute(() -> mount.feedPip()));
        sink.add("clip-leap", List.of(), 66, () -> { // the bar takes 40 ticks; the rise is left out
            cut();
            server.execute(() -> mount.setFed(0));
            view(CameraType.THIRD_PERSON_BACK);
            jumpTicks = 40;
            track = true;
        });
        sink.add("clip-glide", List.of(), 70, () -> roll("2-glide"));
        sink.add("clip-glide-front", List.of(), 44, () -> {
            view(CameraType.THIRD_PERSON_FRONT);
            roll("3-front");
        });
        sink.add("clip-turn", List.of(), 36, () -> {
            view(CameraType.THIRD_PERSON_BACK);
            turn = -2.5F;
            roll("3-turn");
        });
        sink.add("clip-turn-back", List.of(), 36, () -> turn = 2.5F);
        sink.add("clip-plunge", List.of(), 34, () -> {
            view(CameraType.THIRD_PERSON_BACK);
            turn = 0.0F;
            look = 45.0F;
            forward = sprint = true;
            roll("4-plunge");
        });
        sink.add("clip-swoop", List.of(), 40, () -> {
            look = -40.0F;
            forward = sprint = false;
            roll("5-swoop");
        });
        sink.add("clip-lake", List.of(), 900, () -> {
            cut();
            track = false;
            turn = 0.0F;
            look = 0.0F;
            riding = false;
            mount.ejectPassengers();
            var c = io.github.rowena151.endoverhaul.gametest.HangingWatersSmoke.nearestCairn(io.github.rowena151.endoverhaul.lattice.EndLattice.get(server));
            lake = new BlockPos(c.x(), c.floor(), c.z());
            var p = server.getPlayerList().getPlayers().get(0);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(end, c.x(), c.floor() + 30, c.z(), 0.0F, 0.0F);
        });
        sink.add("clip-lake-seat", List.of(), 160, DrifterRideTour::launch);
        sink.add("clip-swim", List.of(), 16, () -> roll("6-swim"));
        sink.add("clip-swim-down", List.of(), 34, () -> { look = 40.0F; forward = true; });
        sink.add("clip-swim-level", List.of(), 40, () -> look = 0.0F);
        sink.add("clip-swim-up", List.of(), 50, () -> { look = -45.0F; sprint = true; });
        sink.add("clip-done", List.of("kill @e[type=endoverhaul:void_drifter]"), 20, () -> {
            cut();
            forward = sprint = false;
        });
    }

    private static BlockPos lake;

    private static void view(CameraType type) {
        Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.setCameraType(type);
        });
    }

    private static void roll(String name) {
        FilmTour.cut();
        server.tickRateManager().setTickRate(4.0F);
        FilmTour.roll("drifter/" + name);
    }

    private static void cut() {
        FilmTour.cut();
        server.tickRateManager().setTickRate(20.0F);
    }

    /** Sets a new Drifter down where the lake is open and deep for the longest way, facing down it. */
    private static void launch() {
        int most = -1, bx = 0, by = 0, bz = 0, bd = 0;
        for (int x = lake.getX() - 48; x <= lake.getX() + 48; x += 4)
            for (int z = lake.getZ() - 48; z <= lake.getZ() + 48; z += 4) {
                int y = lake.getY() + 24;
                while (y > lake.getY() - 8 && !end.getFluidState(new BlockPos(x, y, z)).is(net.minecraft.tags.FluidTags.WATER)) y--;
                if (y <= lake.getY() - 8) continue;
                for (int d = 0; d < 8; d++) {
                    double sx = -Math.sin(d * Math.PI / 4), sz = Math.cos(d * Math.PI / 4);
                    int n = 0;
                    while (n < 60 && open(x + sx * n, y, z + sz * n, sx, sz)) n++;
                    if (n <= most) continue;
                    most = n;
                    bx = x;
                    by = y;
                    bz = z;
                    bd = d;
                }
            }
        EndOverhaul.LOGGER.info("TOUR clip lake: {} open blocks from {} {} {} towards {}", most, bx, by, bz, bd * 45);
        yaw = bd * 45.0F;
        mount = ModDrifters.VOID_DRIFTER.get().create(end);
        mount.setLarge(true);
        mount.setChorusSaddled(true);
        mount.setPersistenceRequired();
        mount.moveTo(bx + 0.5, by + 0.4, bz + 0.5, yaw, 0.0F);
        end.addFreshEntity(mount);
        aboard();
    }

    /** Water 7 deep and 5 wide under open air. */
    private static boolean open(double x, int y, double z, double sx, double sz) {
        for (int side = -2; side <= 2; side += 2) {
            for (int dy = 0; dy >= -7; dy--) if (!end.getFluidState(BlockPos.containing(x - sz * side, y + dy, z + sx * side)).is(net.minecraft.tags.FluidTags.WATER)) return false;
            for (int dy = 1; dy <= 5; dy++) if (!end.getBlockState(BlockPos.containing(x - sz * side, y + dy, z + sx * side)).isAir()) return false;
        }
        return true;
    }

    private static void keys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mount == null) return;
        if (riding && !(mc.player.getVehicle() instanceof VoidDrifter)) {
            // The client can miss the ride if it was still loading the End: ask again until it sits.
            if (mc.player.tickCount % 20 == 0) server.execute(DrifterRideTour::aboard);
            return;
        }
        mc.options.keyJump.setDown(jumpTicks > 0);
        if (jumpTicks > 0) jumpTicks--;
        mc.options.keyUp.setDown(forward);
        mc.options.keyDown.setDown(back);
        mc.options.keySprint.setDown(sprint);
        yaw += turn;
        mc.player.setYRot(yaw);
        mc.player.setXRot(look);
        if (!track || !(mc.player.getVehicle() instanceof VoidDrifter d)) return;
        if (ticks == 0) {
            startY = lastY = d.getY();
            peak = startY;
        }
        if (d.getY() > peak) {
            peak = d.getY();
            topX = d.getX();
            topZ = d.getZ();
        }
        if (d.verticalCollision && !d.verticalCollisionBelow)
            for (BlockPos b : BlockPos.betweenClosedStream(d.getBoundingBox().inflate(0.0, 0.5, 0.0)).map(BlockPos::immutable).toList())
                if (!d.level().getBlockState(b).getCollisionShape(d.level(), b).isEmpty()) EndOverhaul.LOGGER.info("TOUR ride bumped its head on {} at {}", d.level().getBlockState(b), b);
        if (ticks++ % 10 == 0) EndOverhaul.LOGGER.info("TOUR ride tick {}: z {} y {} (rose {}, peak {}), speed {} up, {} along, {} blocks past the top, on ground {}, riders {}", ticks, f(d.getZ()),
                f(d.getY()), f(d.getY() - startY), f(peak - startY), f(d.getY() - lastY), f(Math.hypot(d.getX() - d.xo, d.getZ() - d.zo)), f(Math.hypot(d.getX() - topX, d.getZ() - topZ)), d.onGround(), d.getPassengers().size());
        lastY = d.getY();
    }

    private static String f(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    /** Open sea, with the way over it cleared. */
    private static void setUp() {
        var p = server.getPlayerList().getPlayers().get(0);
        for (int i = 0; i < 400 && sea == null; i++) {
            int x = 3000 + i * 48, z = 3000;
            BlockPos s = DrifterSpawner.surface(load(x, z), x, z);
            boolean open = s != null && s.getY() < -50;
            if (open) sea = s;
        }
        if (sea == null) throw new IllegalStateException("no open sea found");
        // The deep layer hangs shards nearly everywhere: clear the leap's way, so its full height is what gets measured.
        for (int dz = -8; dz <= 190; dz++)
            for (int dx = -14; dx <= 14; dx++)
                for (int y = 1; y <= (dz > 90 ? 100 : 140); y++) {
                    BlockPos b = sea.offset(dx, y, dz);
                    if (!end.getBlockState(b).isAir()) end.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
                }
        if (alone) // room for the film's turn to the left
            for (BlockPos b : BlockPos.betweenClosed(sea.offset(-40, 85, 30), sea.offset(70, 130, 125))) {
                if (!end.getBlockState(b).isAir()) end.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
            }
        // A curtain of strands 16 ahead (wide, for it drifts a little before the client is aboard), hung from 60 up down to 20 up: the leap passes about 40 up there.
        for (int dx = -12; dx <= 12; dx++) {
            end.setBlock(sea.offset(dx, 60, 16), Blocks.END_STONE.defaultBlockState(), 2);
            for (int y = 59; y >= 20; y--) end.setBlock(sea.offset(dx, y, 16), ModWorldgen.VOID_TENDRIL.get().defaultBlockState(), 2);
        }
        mount = ModDrifters.VOID_DRIFTER.get().create(end);
        mount.setLarge(true);
        mount.setPersistenceRequired();
        mount.moveTo(sea.getX() + 0.5, sea.getY() + 0.6, sea.getZ() + 0.5, 0.0F, 0.0F);
        end.addFreshEntity(mount);
        p.teleportTo(end, mount.getX(), mount.getY() + 1.5, mount.getZ(), 0.0F, 0.0F);
    }

    private static void aboard() {
        riding = true;
        var p = server.getPlayerList().getPlayers().get(0);
        if (mount.isRemoved()) { // its chunk was put away before the player came: ride a new one
            EndOverhaul.LOGGER.info("TOUR ride: the Drifter was gone ({})", mount.getRemovalReason());
            VoidDrifter again = ModDrifters.VOID_DRIFTER.get().create(end);
            again.setLarge(true);
            again.setPersistenceRequired();
            again.moveTo(mount.getX(), mount.getY(), mount.getZ(), 0.0F, 0.0F);
            end.addFreshEntity(again);
            mount = again;
        }
        mount.ejectPassengers();
        end.getEntitiesOfClass(net.minecraft.world.entity.animal.Pig.class, mount.getBoundingBox().inflate(16.0)).forEach(net.minecraft.world.entity.Entity::discard);
        p.teleportTo(end, mount.getX(), mount.getY() + 1.5, mount.getZ(), 0.0F, 0.0F);
        p.startRiding(mount, true);
        if (alone) return;
        var pig = EntityType.PIG.create(end);
        pig.moveTo(mount.position());
        end.addFreshEntity(pig);
        pig.startRiding(mount, true);
        EndOverhaul.LOGGER.info("TOUR ride sea at {}, {} aboard", sea, mount.getPassengers().size());
    }

    private static ServerLevel load(int x, int z) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        return end;
    }

    private static void strand() {
        StringBuilder s = new StringBuilder();
        for (int y = 59; y >= 20; y--) {
            int n = 0;
            for (int dx = -12; dx <= 12; dx++) if (end.getBlockState(sea.offset(dx, y, 16)).is(ModWorldgen.VOID_TENDRIL.get())) n++;
            s.append(n).append(' ');
        }
        EndOverhaul.LOGGER.info("TOUR ride curtain, strands left of 25, top to bottom: {} (mobGriefing {})", s, end.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING));
    }

    /** A long pool of water hung in the air, the Drifter set down in one end of it. */
    private static void pool() {
        riding = false;
        BlockPos at = sea.offset(0, 60, 260);
        for (int x = -9; x <= 9; x++)
            for (int z = -8; z <= 70; z++) {
                load(at.getX() + x, at.getZ() + z);
                for (int y = -16; y <= 12; y++) {
                    boolean wall = Math.abs(x) == 9 || z == -8 || z == 70 || y == -16;
                    end.setBlock(at.offset(x, y, z), (y > 0 ? Blocks.AIR : wall ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), 2);
                }
            }
        mount.ejectPassengers();
        server.getPlayerList().getPlayers().get(0).teleportTo(end, at.getX() + 0.5, at.getY() + 3.0, at.getZ() + 0.5, 0.0F, 0.0F);
        mount.teleportTo(at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5);
    }

    /** A slab of End Stone well over the sea, the Drifter set down on it with its riders. */
    private static void slab() {
        ticks = 0;
        riding = false;
        BlockPos at = sea.offset(0, 60, 40);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) end.setBlock(at.offset(x, 0, z), Blocks.END_STONE.defaultBlockState(), 2);
        end.setBlock(at.offset(0, 1, 4), Blocks.END_STONE.defaultBlockState(), 2); // one block in its way
        // Off it while it is moved: a ridden one is where its rider's client says.
        mount.ejectPassengers();
        server.getPlayerList().getPlayers().get(0).teleportTo(end, at.getX() + 0.5, at.getY() + 3.0, at.getZ() - 0.5, 0.0F, 0.0F);
        mount.teleportTo(at.getX() + 0.5, at.getY() + 1.0, at.getZ() - 0.5);
    }
}
