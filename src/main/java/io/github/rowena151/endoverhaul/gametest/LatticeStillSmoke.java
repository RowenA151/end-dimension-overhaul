package io.github.rowena151.endoverhaul.gametest;

import com.mojang.authlib.GameProfile;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.travel.LatticeStill;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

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
            for (boolean all : new boolean[] {true, false}) {
                p.drop(all);
                ItemStack held = p.getMainHandItem();
                require(held.is(Items.ENDER_PEARL) && held.getCount() == 2, "what was dropped did not come back (" + mode + ", all " + all + "): " + held);
            }
            require(lattice.getEntitiesOfClass(ItemEntity.class, new AABB(feet).inflate(8)).isEmpty(), "something was dropped (" + mode + ")");
        }
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        require(!p.isUsingItem(), "a spyglass was raised");

        // The same hands work in the End, and what they began there stops on the way.
        ServerLevel end = server.getLevel(Level.END);
        BlockPos air = new BlockPos(0, 300, 0);
        end.setBlock(air.below(), Blocks.END_STONE.defaultBlockState(), 2);
        ServerPlayer outside = player(end, Vec3.atBottomCenterOf(air));
        try {
            require(placesTorch(outside, end, air), "no torch can be placed in the End either");
        } finally {
            end.setBlock(air, Blocks.AIR.defaultBlockState(), 2);
            end.setBlock(air.below(), Blocks.AIR.defaultBlockState(), 2);
        }
        outside.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
        outside.startUsingItem(InteractionHand.MAIN_HAND);
        require(outside.isUsingItem(), "no spyglass can be raised in the End either");
        LatticeStill.letGo(outside); // LatticeTravel.tick does this each tick of a ride
        require(!outside.isUsingItem(), "a spyglass raised in the End is still up in the Lattice");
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
