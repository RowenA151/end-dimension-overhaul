package io.github.rowena151.endoverhaul.gametest;

import com.mojang.authlib.GameProfile;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * A traveller in the Lattice can place, break, use and drop nothing, in survival and in creative (Rowen, 2026-12-25;
 * {@code travel.LatticeStill}). A smoke check, because the game-test world has no Lattice.
 */
final class LatticeStillSmoke {
    private LatticeStillSmoke() {}

    private static final int SLOT = 4000;

    static void run(MinecraftServer server) {
        ServerLevel lattice = server.getLevel(ModLattice.LATTICE);
        require(lattice != null, "no Lattice");
        Vec3 park = LatticeTravel.parking(SLOT);
        LatticeTravel.buildCell(lattice, park);
        BlockPos feet = BlockPos.containing(park);
        ServerPlayer p = player(lattice, park);
        for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
            p.setGameMode(mode);
            require(!placesTorch(p, lattice, feet), "a torch was placed (" + mode + ")");
            BlockPos wall = feet.east();
            p.gameMode.handleBlockBreakAction(wall, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.WEST, lattice.getMaxBuildHeight(), 0);
            p.gameMode.destroyBlock(wall);
            require(lattice.getBlockState(wall).is(Blocks.BARRIER), "the cell was broken (" + mode + ")");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ENDER_PEARL, 2));
            p.gameMode.useItem(p, lattice, p.getMainHandItem(), InteractionHand.MAIN_HAND);
            require(!p.getCooldowns().isOnCooldown(Items.ENDER_PEARL), "a pearl was thrown (" + mode + ")");
            // Counted as they come: a search would miss an item whose chunk the server has not ticked yet.
            int[] dropped = {0};
            Consumer<EntityJoinLevelEvent> count = e -> {
                if (e.getLevel() == lattice && e.getEntity() instanceof ItemEntity) dropped[0]++;
            };
            NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, count);
            for (boolean all : new boolean[] {true, false}) {
                p.drop(all);
                ItemStack held = p.getMainHandItem();
                require(held.is(Items.ENDER_PEARL) && held.getCount() == 2, "what was dropped did not come back (" + mode + ", all " + all + "): " + held);
            }
            NeoForge.EVENT_BUS.unregister(count);
            require(dropped[0] == 0, "something was dropped (" + mode + ")");
        }
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        require(!p.isUsingItem(), "a spyglass was raised");

        // The same hands work in the End, and what they began there stops on the way.
        ServerLevel end = server.getLevel(Level.END);
        BlockPos air = new BlockPos(0, 300, 0);
        end.setBlock(air.below(), Blocks.END_STONE.defaultBlockState(), 2);
        // A connected player: a ride is sent to its rider.
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "still_rider"), false);
        ServerPlayer rider = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, rider, cookie);
        try {
            rider.setGameMode(GameType.SURVIVAL);
            rider.teleportTo(end, 0.5, 300, 0.5, 0, 0);
            rider.hasChangedDimension();
            require(placesTorch(rider, end, air), "no torch can be placed in the End either");
            rider.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
            rider.startUsingItem(InteractionHand.MAIN_HAND);
            require(rider.isUsingItem(), "no spyglass can be raised in the End either");
            require(LatticeTravel.enterGuided(rider, 3000, 0), "no ride began");
            require(Math.abs(rider.getYRot() + 90) < 1, "a rider bound east came in facing " + rider.getYRot());
            LatticeTravel.tick(rider);
            require(rider.level() == lattice && !rider.isUsingItem(), "a spyglass raised in the End is still up in the Lattice");
            require(!placesTorch(rider, lattice, rider.blockPosition()), "a rider placed a torch");
        } finally {
            server.getPlayerList().remove(rider);
            end.setBlock(air, Blocks.AIR.defaultBlockState(), 2);
            end.setBlock(air.below(), Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** A torch fits in the traveller's own space, where a full block would be refused anyway. */
    private static boolean placesTorch(ServerPlayer p, ServerLevel level, BlockPos feet) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 3));
        BlockPos floor = feet.below();
        p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        return !level.getBlockState(feet).isAir();
    }

    private static ServerPlayer player(ServerLevel level, Vec3 at) {
        ServerPlayer p = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "still_hands"));
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(at);
        return p;
    }

    private static void require(boolean ok, String what) {
        if (!ok) throw new IllegalStateException(what);
    }
}
