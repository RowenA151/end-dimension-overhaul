package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeGates;
import io.github.rowena151.endoverhaul.mixin.EyeOfEnderAccessor;
import io.github.rowena151.endoverhaul.travel.LatticeSeals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * The Drifting Ender Eye (docs/07): thrown in the End it drifts toward the nearest Lattice Gate that still stands,
 * never a stronghold, and it never shatters: when its flight ends it goes back to the thrower if they are near, else
 * it settles where it stopped (hanging there if only void lies below). Elsewhere, or with no gate in reach, it hangs
 * still in the hand. It is the vanilla eye entity carrying this item, so it looks and sounds like an eye.
 */
public class DriftingEyeItem extends TooltipItem {
    public DriftingEyeItem(Properties props) {
        super(props);
    }

    /** The nearest unsealed gate within reach of End (x, z), or null. Pure lookup: no chunk is loaded. */
    public static LatticeGates.Gate target(ServerLevel end, double x, double z) {
        LatticeSeals seals = LatticeSeals.get(end.getServer());
        for (LatticeGates.Gate g : EndLattice.gates(end.getSeed()).near(x, z, EndOverhaulConfig.driftRange()))
            if (!seals.sealed(g.x(), g.z())) return g;
        return null;
    }

    /** Sends an eye carrying one of {@code stack} from (x, y, z) toward {@code g}; it survives its flight. */
    public static EyeOfEnder launch(ServerLevel end, double x, double y, double z, ItemStack stack, LatticeGates.Gate g, java.util.UUID thrower) {
        EyeOfEnder eye = new EyeOfEnder(end, x, y, z);
        eye.setItem(stack.copyWithCount(1));
        eye.signalTo(new BlockPos(g.x(), EndOverhaulConfig.latticeFloorY(), g.z()));
        ((EyeOfEnderAccessor) eye).endoverhaul$setSurvive(true);
        if (thrower != null) eye.setData(io.github.rowena151.endoverhaul.registry.ModLattice.DRIFT_OWNER, thrower);
        end.addFreshEntity(eye);
        return eye;
    }

    public static boolean isDrifting(EyeOfEnder eye) {
        return eye.getItem().getItem() instanceof DriftingEyeItem;
    }

    /** How far the thrower may be for the eye to come back to them, blocks. */
    private static final double RETURN_REACH = 64;

    /**
     * The end of a Drifting Ender Eye's flight (server side, from the eye's tick): back to the thrower, or set down
     * safely. Returns the item entity it left in the world, or null if it went into the thrower's inventory.
     */
    public static net.minecraft.world.entity.item.ItemEntity land(EyeOfEnder eye) {
        if (!(eye.level() instanceof ServerLevel level)) return null;
        level.playSound(null, eye.getX(), eye.getY(), eye.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.6F, 1.6F);
        ItemStack item = eye.getItem().copy();
        eye.discard();
        java.util.UUID owner = eye.getExistingData(io.github.rowena151.endoverhaul.registry.ModLattice.DRIFT_OWNER).orElse(null);
        Player p = owner == null ? null : level.getPlayerByUUID(owner);
        if (p != null && p.isAlive() && p.distanceTo(eye) <= RETURN_REACH) {
            if (!p.getInventory().add(item) && !item.isEmpty()) {
                var drop = new net.minecraft.world.entity.item.ItemEntity(level, p.getX(), p.getY(), p.getZ(), item);
                drop.setNoPickUpDelay();
                level.addFreshEntity(drop);
                return drop;
            }
            return null;
        }
        var drop = new net.minecraft.world.entity.item.ItemEntity(level, eye.getX(), eye.getY(), eye.getZ(), item);
        drop.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        // Nothing under it but void: it hangs where it stopped rather than fall out of the world.
        if (level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, eye.getBlockX(), eye.getBlockZ()) <= level.getMinBuildHeight())
            drop.setNoGravity(true);
        level.addFreshEntity(drop);
        return drop;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server))
            return level.dimension() == Level.END ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
        LatticeGates.Gate g = level.dimension() == Level.END ? target(server, player.getX(), player.getZ()) : null;
        if (g == null) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.drifting_eye.still"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.6F, 0.5F);
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.fail(stack);
        }
        EyeOfEnder eye = launch(server, player.getX(), player.getY(0.5), player.getZ(), stack, g, player.getUUID());
        level.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 1.0F,
                Mth.lerp(level.random.nextFloat(), 0.33F, 0.5F));
        stack.consume(1, player);
        player.awardStat(Stats.ITEM_USED.get(this));
        player.swing(hand, true);
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(stack);
    }
}
