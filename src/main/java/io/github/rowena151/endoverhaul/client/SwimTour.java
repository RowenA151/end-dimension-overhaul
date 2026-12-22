package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.HangingWatersSmoke;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Swims for real, through the client's own input in survival: along, down, up and floating on jump, in a tank of water in
 * the Overworld (what vanilla does), the same tank in the End, a Hanging Water and a tank of Void Tears. The log gives
 * each leg's speed and whether the player was swimming. Run with {@code scripts/tour.sh swim}.
 */
final class SwimTour {
    private SwimTour() {}

    private enum Leg {
        ALONG(0, true), DOWN(45, true), UP(-45, true), FLOAT(0, false);

        final float pitch;
        final boolean forward;

        Leg(float pitch, boolean forward) {
            this.pitch = pitch;
            this.forward = forward;
        }
    }

    private static final int LEG_TICKS = 30, TANK_Y = 200;
    private static volatile String place;
    private static int tick, swam;
    private static Vec3 from = Vec3.ZERO;
    private static boolean registered;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END), over = server.overworld();
        sink.add("swim-go", List.of("gamemode survival @s", "effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 4 true"), 40, SwimTour::listen);
        tank(server, sink, "overworld", over, Blocks.WATER.defaultBlockState());
        tank(server, sink, "end-water", end, Blocks.WATER.defaultBlockState());
        tank(server, sink, "end-tears", end, ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
        sink.add("swim-lake-load", List.of(), 900, () -> {
            var c = HangingWatersSmoke.nearestCairn(EndLattice.get(server));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, c.x() + 8.5, c.floor() + 4, c.z() + 8.5, 0, 0);
        });
        go(server, sink, "lake", () -> {
            var c = HangingWatersSmoke.nearestCairn(EndLattice.get(server));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, c.x() + 8.5, c.floor() + 4, c.z() + 8.5, 0, 0);
        });
    }

    private static void tank(MinecraftServer server, VisualPassTour.Sink sink, String name, ServerLevel level, BlockState liquid) {
        BlockPos at = new BlockPos(liquid.is(Blocks.WATER) ? 1000 : 1100, TANK_Y, 1000);
        Runnable in = () -> server.getPlayerList().getPlayers().get(0).teleportTo(level, at.getX() + 0.5, TANK_Y + 6, at.getZ() - 20, 0, 0);
        sink.add("swim-" + name + "-load", List.of(), 200, () -> {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-5, 0, -25), at.offset(5, 12, 25))) {
                boolean wall = p.getY() == TANK_Y || Math.abs(p.getX() - at.getX()) == 5 || Math.abs(p.getZ() - at.getZ()) == 25;
                level.setBlock(p, wall ? ModGround.VOID_SLATE.get().defaultBlockState() : liquid, Block.UPDATE_CLIENTS);
            }
            in.run();
        });
        go(server, sink, name, in);
    }

    private static void go(MinecraftServer server, VisualPassTour.Sink sink, String name, Runnable in) {
        sink.add("swim-" + name + "-along", List.of(), LEG_TICKS - 5, () -> {
            in.run();
            place = name;
            tick = 0;
        });
        sink.add("swim-" + name, List.of(), LEG_TICKS * Leg.values().length + 20, () -> {});
    }

    private static void listen() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent e) -> {
            if (place == null) return;
            Leg leg = leg();
            e.getInput().up = leg.forward;
            e.getInput().forwardImpulse = leg.forward ? 1 : 0;
            e.getInput().jumping = leg == Leg.FLOAT;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var me = Minecraft.getInstance().player;
            if (place == null || me == null) return;
            Leg leg = leg();
            Minecraft.getInstance().options.keySprint.setDown(leg.forward);
            me.setXRot(leg.pitch);
            me.setYRot(0);
            if (tick % LEG_TICKS == 10) { // the first half second is getting up to speed
                from = me.position();
                swam = 0;
            }
            if (me.isSwimming()) swam++;
            tick++;
            if (tick % LEG_TICKS != 0) return;
            Vec3 d = me.position().subtract(from).scale(20.0 / (LEG_TICKS - 11));
            EndOverhaul.LOGGER.info("TOUR swim {} {}: {} along, {} up a second; swimming {} of {} ticks, pose {}, eye in {}", place, leg,
                    String.format("%.2f", d.horizontalDistance()), String.format("%.2f", d.y), swam, LEG_TICKS - 10, me.getPose(), me.getEyeInFluidType());
            if (tick == LEG_TICKS * Leg.values().length) {
                place = null;
                Minecraft.getInstance().options.keySprint.setDown(false);
            }
        });
    }

    private static Leg leg() {
        return Leg.values()[Math.min(tick / LEG_TICKS, Leg.values().length - 1)];
    }
}
