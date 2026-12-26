package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.mixin.EyeOfEnderAccessor;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
 * The Drifting Ender Eye (docs/07): thrown in the End it drifts toward the nearest First well (see
 * {@link Wells#locateFar}: out past {@code firstWells.wayfinderRange} too, so the Eyrie vault's eye leads out of the
 * domain), never a stronghold, and it never shatters: when its flight ends it goes back to the thrower if they are near, else
 * it settles where it stopped (hanging there if only void lies below). Elsewhere, or with no well in reach, it hangs
 * still in the hand. It is the vanilla eye entity carrying this item, so it looks and sounds like an eye.
 */
public class DriftingEyeItem extends TooltipItem {
    public DriftingEyeItem(Properties props) {
        super(props);
    }

    /** The nearest well to End (x, z) out to {@code firstWells.locateFar}, or null. Pure lookup: no chunk is loaded. */
    public static FirstWellSites.Site target(ServerLevel end, double x, double z) {
        return Wells.locateFar(end, x, z, 0).orElse(null);
    }

    /** The action bar line for a well past {@code firstWells.wayfinderRange}: the way it drifts and about how far, in hundreds. */
    public static Component farLine(double x, double z, FirstWellSites.Site g) {
        double dx = g.x() - x, dz = g.z() - z;
        return Component.translatable("message.endoverhaul.drifting_eye.far",
                Component.translatable("message.endoverhaul.well_entry.dir." + io.github.rowena151.endoverhaul.lattice.WellRoute.COMPASS[io.github.rowena151.endoverhaul.lattice.WellRoute.compass(dx, dz)]),
                String.format(java.util.Locale.ROOT, "%,d", Math.round(Math.sqrt(dx * dx + dz * dz) / 100.0) * 100));
    }

    /** Sends an eye carrying one of {@code stack} from (x, y, z) toward {@code g}; it survives its flight. */
    public static EyeOfEnder launch(ServerLevel end, double x, double y, double z, ItemStack stack, FirstWellSites.Site g, java.util.UUID thrower) {
        EyeOfEnder eye = new EyeOfEnder(end, x, y, z);
        eye.setItem(stack.copyWithCount(1));
        int ty = EndOverhaulConfig.wellIsletY();
        eye.signalTo(new BlockPos(g.x(), ty, g.z()));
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
        level.playSound(null, eye.getX(), eye.getY(), eye.getZ(), ModSounds.DRIFTING_EYE_FLY.get(), SoundSource.NEUTRAL, 0.6F, 1.6F);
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
        if (io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, eye.getBlockX(), eye.getBlockZ()) <= level.getMinBuildHeight())
            drop.setNoGravity(true);
        level.addFreshEntity(drop);
        return drop;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server))
            return level.dimension() == Level.END ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
        FirstWellSites.Site g = level.dimension() == Level.END ? target(server, player.getX(), player.getZ()) : null;
        if (g == null) {
            player.displayClientMessage(Component.translatable(level.dimension() == Level.END ? "message.endoverhaul.drifting_eye.still" : "message.endoverhaul.drifting_eye.elsewhere"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CRYSTAL_RING.get(), SoundSource.NEUTRAL, 0.6F, 0.6F);
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.fail(stack);
        }
        EyeOfEnder eye = launch(server, player.getX(), player.getY(0.5), player.getZ(), stack, g, player.getUUID());
        level.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DRIFTING_EYE_FLY.get(), SoundSource.NEUTRAL, 1.0F,
                Mth.lerp(level.random.nextFloat(), 0.33F, 0.5F));
        if (Wells.far(g, player.getX(), player.getZ())) player.displayClientMessage(farLine(player.getX(), player.getZ(), g), true);
        stack.consume(1, player);
        player.awardStat(Stats.ITEM_USED.get(this));
        player.swing(hand, true);
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(stack);
    }
}
