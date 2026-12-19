package io.github.rowena151.endoverhaul.hoard;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Making a Hoard Crystal by hand (Rowen 2026-12-18: "created by funneling a ton of EXP into end stone"). Crouch-use End
 * Stone with an empty hand, the same move that feeds a Drift Crystal: it takes about one of your levels and the stone
 * turns to Steeped End Stone, which keeps the points. Once {@code hoardCrystalSteepXp} points are in (160, about ten levels from
 * zero) it sets into a Hoard Crystal; any points over that go back to you. Nothing is lost on the way: breaking Steeped
 * End Stone gives back what it holds.
 */
public final class HoardSteeping {
    private HoardSteeping() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(HoardSteeping::onUse);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Player player = e.getEntity();
        if (e.getHand() != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty()
                || !player.getOffhandItem().isEmpty()) return;
        Level level = e.getLevel();
        if (!level.getBlockState(e.getPos()).is(Blocks.END_STONE) || !mayPour(level, e.getPos(), player)) return;
        if (!level.isClientSide) pour(level, e.getPos(), player);
        e.setCanceled(true);
        e.setCancellationResult(level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
    }

    /** Spectators, Adventure players, fake players and protected spots can't steep stone. */
    public static boolean mayPour(Level level, BlockPos pos, Player player) {
        return !player.isSpectator() && player.mayBuild() && level.mayInteract(player, pos)
                && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer);
    }

    /** A player's XP as points: what their levels cost plus the bar. */
    public static int totalPoints(Player p) {
        int l = p.experienceLevel;
        long sum = l <= 16 ? (long) l * l + 6L * l : l <= 31 ? (long) (2.5 * l * l - 40.5 * l + 360) : (long) (4.5 * l * l - 162.5 * l + 2220);
        sum += Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    /** Points one level is worth to a player at {@code level} (what climbing from level-1 to level took). */
    private static int levelWorth(int level) {
        int l = Math.max(0, level - 1);
        return l >= 30 ? 112 + (l - 30) * 9 : l >= 15 ? 37 + (l - 15) * 5 : 7 + l * 2;
    }

    /**
     * Pours about one of the player's levels into End Stone or Steeped End Stone at {@code pos}; true if any went in.
     * It works in points: the stone is credited exactly what the player lost, and never more than it still needs, so
     * nothing is lost or made. A creative player sets the stone at once and stores nothing (any points a survival
     * player poured come back out as orbs).
     */
    public static boolean pour(Level level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        boolean steeped = state.is(ModHoard.STEEPED_END_STONE.get());
        if (!steeped && !state.is(Blocks.END_STONE)) return false;
        if (!mayPour(level, pos, player)) return false;
        int need = EndOverhaulConfig.hoardCrystalSteepXp();
        int held = steeped && level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be ? be.points() : 0;
        if (player.getAbilities().instabuild) {
            if (level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be) be.setPoints(0);
            if (held > 0 && level instanceof ServerLevel sl) net.minecraft.world.entity.ExperienceOrb.award(sl, net.minecraft.world.phys.Vec3.atCenterOf(pos), held);
            set(level, pos, player);
            return true;
        }
        int have = totalPoints(player);
        if (have <= 0) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.hoard_crystal.no_xp"), true);
            return false;
        }
        int want = Math.min(Math.min(need - held, have), Math.max(1, levelWorth(player.experienceLevel)));
        player.giveExperiencePoints(-want);
        int took = Math.max(0, have - totalPoints(player));
        if (took <= 0) return false;
        int total = held + took;
        if (total >= need) {
            if (level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be) be.setPoints(0); // spent: nothing spills
            if (total > need) player.giveExperiencePoints(total - need);
            set(level, pos, player);
            return true;
        }
        int stage = Math.max(1, Math.min(3, 1 + total * 3 / need));
        BlockState next = ModHoard.STEEPED_END_STONE.get().defaultBlockState().setValue(SteepedEndStoneBlock.STAGE, stage);
        if (!steeped || state.getValue(SteepedEndStoneBlock.STAGE) != stage) level.setBlock(pos, next, 3);
        if (level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be) be.setPoints(total);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 1.6F);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.4);
        report(player, total);
        return true;
    }

    private static void set(Level level, BlockPos pos, Player player) {
        level.setBlock(pos, ModHoard.HOARD_CRYSTAL.get().defaultBlockState(), 3);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.6F);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.6);
        player.displayClientMessage(Component.translatable("message.endoverhaul.hoard_crystal.set"), true);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.HOARD_MADE);
        // Steeped in place against a placed Drift Crystal or a Lift Pad: a battery as much as one set down.
        if (HoardCrystalBlock.touchesConsumer(level, pos)) io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.HOARD_BATTERY);
    }

    public static void report(Player player, int points) {
        player.displayClientMessage(Component.translatable("message.endoverhaul.hoard_crystal.steeped", points, EndOverhaulConfig.hoardCrystalSteepXp()), true);
    }
}
