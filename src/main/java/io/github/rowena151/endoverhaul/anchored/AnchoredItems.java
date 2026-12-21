package io.github.rowena151.endoverhaul.anchored;

import io.github.rowena151.endoverhaul.registry.ModAnchored;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * An Anchored item can't be lost to the End (docs/10): dropped there it never despawns, it floats up through void tears
 * instead of sinking, and one that falls into the void comes back up to the surface above where it fell.
 */
public final class AnchoredItems {
    private AnchoredItems() {}

    public static boolean anchored(ItemStack stack) {
        return stack.has(ModAnchored.ANCHORED.get());
    }

    /** Where an anchored item last lay safely (ground, or the tears' surface): the way back from a void with nothing below. */
    private static final String SAFE = "endoverhaul_anchor_safe";

    /** Never despawns in the End: each time its life runs out there it is given more (and only there). */
    public static void onExpire(ItemExpireEvent e) {
        ItemEntity item = e.getEntity();
        if (item.level().dimension() == Level.END && anchored(item.getItem())) e.addExtraLife(EndOverhaulConfig.anchoredExtraLife());
    }

    public static void onTick(EntityTickEvent.Pre e) {
        if (e.getEntity() instanceof ItemEntity item && item.level().dimension() == Level.END && anchored(item.getItem())) keep(item);
    }

    /**
     * One tick of an Anchored item in the End: floated up through the tears (both sides, so clients see it rise), and on
     * the server brought back from the void. Public for tests.
     */
    public static void keep(ItemEntity item) {
        Level level = item.level();
        boolean inTears = level.getFluidState(item.blockPosition()).getFluidType() == ModFluids.VOID_TEARS_TYPE.get();
        if (inTears) {
            Vec3 v = item.getDeltaMovement();
            double drag = EndOverhaulConfig.anchoredDrag();
            item.setDeltaMovement(v.x * drag, Math.max(v.y, EndOverhaulConfig.anchoredRise()), v.z * drag);
        }
        if (level.isClientSide) return;
        if ((item.onGround() || inTears) && item.getY() >= level.getMinBuildHeight())
            item.getPersistentData().putLong(SAFE, item.blockPosition().asLong());
        if (item.getY() >= level.getMinBuildHeight()) return;
        // Fallen into the void: back on the surface above where it fell (the sea's top, or land); over open void,
        // back where it last lay; failing both, held where it is rather than lost.
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, item.getBlockX(), item.getBlockZ());
        Vec3 to;
        if (top > level.getMinBuildHeight()) to = new Vec3(item.getX(), top + 0.5, item.getZ());
        else if (item.getPersistentData().contains(SAFE)) to = Vec3.atBottomCenterOf(net.minecraft.core.BlockPos.of(item.getPersistentData().getLong(SAFE))).add(0, 0.5, 0);
        else {
            item.setNoGravity(true);
            item.setDeltaMovement(Vec3.ZERO);
            item.teleportTo(item.getX(), level.getMinBuildHeight(), item.getZ());
            return;
        }
        item.teleportTo(to.x, to.y, to.z);
        item.setDeltaMovement(Vec3.ZERO);
        item.resetFallDistance();
    }

    public static void onTooltip(ItemTooltipEvent e) {
        if (anchored(e.getItemStack())) e.getToolTip().add(1, Component.translatable("tooltip.endoverhaul.anchored").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
