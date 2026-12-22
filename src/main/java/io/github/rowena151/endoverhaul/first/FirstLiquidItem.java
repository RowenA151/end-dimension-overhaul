package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.block.XpAltarBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * First Liquid (Rowen, 2026-12-15: "a first wells liquid can create sculk"): poured on a block within an XP Altar's
 * reach, it soaks in and grows Seeped Sculk, the altar's fuel, on up to {@code altarSeepedPerBottle} connected exposed
 * solid blocks inside that reach. A second bottle grows the patch on past the first. Anywhere else it does nothing.
 */
public class FirstLiquidItem extends TooltipItem {
    /** What First Liquid soaks into: plain ground only, so it can never eat an ore, a build or a respawn anchor. */
    public static final net.minecraft.tags.TagKey<Block> SEEPS_INTO = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            io.github.rowena151.endoverhaul.EndOverhaul.id("seeps_into"));

    public FirstLiquidItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos at = ctx.getClickedPos();
        BlockPos altar = altarNear(level, at);
        if (altar == null) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        Player player = ctx.getPlayer();
        // Poured on grass, snow or a carpet, it soaks into the ground beneath.
        if (!level.getBlockState(at).is(SEEPS_INTO) && !level.getBlockState(at).is(XpAltarBlock.FUEL)) at = at.below();
        int grown = seep(sl, at, altar, EndOverhaulConfig.altarSeepedPerBottle(), player);
        if (grown == 0) {
            if (player != null) player.displayClientMessage(Component.translatable("message.endoverhaul.first_liquid.full"), true);
            return InteractionResult.FAIL;
        }
        sl.playSound(null, at, ModSounds.FIRST_LIQUID_SPILL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        sl.playSound(null, at, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (player != null) {
            ItemStack left = ItemUtils.createFilledResult(ctx.getItemInHand(), player, new ItemStack(Items.GLASS_BOTTLE));
            player.setItemInHand(ctx.getHand(), left);
        }
        return InteractionResult.CONSUME;
    }

    /** The XP Altar whose reach covers {@code pos}, nearest first, or null. */
    @Nullable
    public static BlockPos altarNear(BlockGetter level, BlockPos pos) {
        int r = EndOverhaulConfig.altarRadius();
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r)))
            if (level.getBlockState(p).is(ModRift.XP_ALTAR.get()) && (best == null || p.distSqr(pos) < best.distSqr(pos))) best = p.immutable();
        return best;
    }

    /**
     * Grows up to {@code max} Seeped Sculk outward from {@code start}, through the patch already there, on exposed solid
     * blocks inside the altar's reach. Returns how many grew.
     */
    public static int seep(ServerLevel level, BlockPos start, BlockPos altar, int max, @Nullable Player player) {
        int r = EndOverhaulConfig.altarRadius();
        BlockState seeped = ModRift.SEEPED_SCULK.get().defaultBlockState();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        int grown = 0;
        while (!queue.isEmpty() && grown < max) {
            BlockPos p = queue.poll();
            BlockState s = level.getBlockState(p);
            boolean fuel = s.is(XpAltarBlock.FUEL);
            if (!fuel && (!soaks(level, p, s) || player != null && !level.mayInteract(player, p))) continue;
            if (!fuel) {
                level.setBlock(p, seeped, Block.UPDATE_ALL);
                level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, p);
                level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 2, 0.25, 0.1, 0.25, 0.01);
                grown++;
            }
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = p.offset(dx, dy, dz);
                        if (Math.abs(n.getX() - altar.getX()) > r || Math.abs(n.getY() - altar.getY()) > r || Math.abs(n.getZ() - altar.getZ()) > r) continue;
                        if (seen.add(n)) queue.add(n);
                    }
        }
        return grown;
    }

    /** Ground stone, earth and end stone (#endoverhaul:seeps_into) with a face open to the air; never ores, builds or anchors. */
    private static boolean soaks(ServerLevel level, BlockPos p, BlockState s) {
        if (!s.is(SEEPS_INTO) || s.hasBlockEntity()) return false;
        for (Direction d : Direction.values()) if (!level.getBlockState(p.relative(d)).isSolidRender(level, p.relative(d))) return true;
        return false;
    }
}
