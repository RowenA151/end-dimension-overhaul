package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The held Gravity Crystal (gravity-set mock-up, approved as shown): use it under a ceiling (within
 * {@code gravity.crystalCeiling}) to flip your own gravity for {@code gravity.crystalLevels} levels, then one XP point
 * every {@code gravity.crystalDrainTicks}. Using it again, running out of XP, leaving the End or walking off the ceiling's edge lets you go with
 * {@code gravity.crystalSlowFall} ticks of Slow Falling and a guarded fall. Works only in the End.
 */
public class GravityCrystalItem extends TooltipItem {
    public GravityCrystalItem(Properties props) {
        super(props);
    }

    private static boolean allowed(Level level) {
        return level.dimension() == Level.END || level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
    }

    /** Whether a solid ceiling lies within {@code gravity.crystalCeiling} blocks above {@code p}'s head. */
    public static boolean ceilingAbove(Level level, Player p) {
        BlockPos.MutableBlockPos q = BlockPos.containing(p.getX(), p.getBoundingBox().maxY, p.getZ()).mutable();
        for (int i = 0; i <= GravityConfig.crystalCeiling(); i++, q.move(0, 1, 0)) {
            if (level.isOutsideBuildHeight(q)) return false;
            if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty()) return true;
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (Upfall.crystalOn(p)) {
            release((ServerLevel) level, p);
        } else {
            String no = !allowed(level) ? "not_end" : p.isPassenger() ? "riding" : !ceilingAbove(level, p) ? "no_ceiling"
                    : !p.getAbilities().instabuild && p.experienceLevel < GravityConfig.crystalLevels() ? "no_xp" : null;
            if (no != null) {
                p.displayClientMessage(Component.translatable("message.endoverhaul.gravity_crystal." + no), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!p.getAbilities().instabuild) p.giveExperienceLevels(-GravityConfig.crystalLevels());
            p.getPersistentData().putBoolean(Upfall.CRYSTAL, true);
            Upfall.forget(p);
            level.playSound(null, p.blockPosition(), ModSounds.GRAVITY_CRYSTAL_TURN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        p.getCooldowns().addCooldown(this, GravityConfig.crystalCooldown());
        return InteractionResultHolder.consume(stack);
    }

    /** The crystal lets {@code p} go: gravity eases back, with Slow Falling to land. */
    public static void release(ServerLevel level, Player p) {
        p.getPersistentData().remove(Upfall.CRYSTAL);
        Upfall.forget(p);
        Upfall.soften(level, p, GravityConfig.crystalSlowFall());
        level.playSound(null, p.blockPosition(), ModSounds.GRAVITY_CRYSTAL_RELEASE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Each tick the crystal holds {@code p}: drains XP, and lets go when there is none left or outside the End. */
    static void tickHeld(ServerLevel level, Player p) {
        if (!allowed(level) || p.isSpectator()) {
            release(level, p);
            return;
        }
        // Walked off the ceiling's edge: it lets go rather than carry you up into the sky.
        if (p.tickCount % 10 == 0 && !ceilingAbove(level, p)) {
            release(level, p);
            return;
        }
        int every = GravityConfig.crystalDrainTicks();
        if (every <= 0 || p.getAbilities().instabuild || p.tickCount % every != 0) return;
        if (p.totalExperience <= 0 && p.experienceLevel <= 0 && p.experienceProgress <= 0) {
            release(level, p);
            return;
        }
        p.giveExperiencePoints(-1);
    }
}
