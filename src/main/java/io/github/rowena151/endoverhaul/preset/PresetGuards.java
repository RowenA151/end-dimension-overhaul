package io.github.rowena151.endoverhaul.preset;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.DragonData;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * What the server preset (docs/14) protects. On a public server (or with the setting forced): only the player who
 * killed a cluster's dragon may lift its Heart off the perch pedestal. Creative players are never stopped.
 */
public final class PresetGuards {
    private PresetGuards() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PresetGuards::onBreak);
        NeoForge.EVENT_BUS.addListener(PresetGuards::onPlace);
        NeoForge.EVENT_BUS.addListener(PresetGuards::onBreakSpeed);
    }

    /** Whether {@code pos} is a perch pedestal (the Heart's place on the bedrock socket in a cluster's nest). */
    public static boolean pedestal(ServerLevel end, BlockPos pos) {
        if (end.dimension() != Level.END || !end.getBlockState(pos.below()).is(Blocks.BEDROCK)) return false;
        var l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        var c = l.nearestCluster(pos.getX() / (double) e, pos.getZ() / (double) e);
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        return pos.getX() == perch[0] && pos.getZ() == perch[1];
    }

    /** Whether {@code p} may take the Heart at {@code pos}. */
    public static boolean mayLiftHeart(ServerLevel end, BlockPos pos, Player p) {
        if (!EndOverhaulConfig.heartKillerOnly() || p.getAbilities().instabuild || !pedestal(end, pos)) return true;
        var l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        UUID killer = DragonData.get(end.getServer()).killer(l.nearestCluster(pos.getX() / (double) e, pos.getZ() / (double) e).cell());
        return killer == null || killer.equals(p.getUUID()); // no recorded killer (the dragon died some other way): anyone
    }

    private static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Player p = e.getPlayer();
        if (e.getState().is(ModDomain.DRAGON_HEART.get()) && !mayLiftHeart(level, e.getPos(), p)) {
            e.setCanceled(true);
            p.displayClientMessage(Component.translatable("message.endoverhaul.preset.heart"), true);
        }
    }

    /**
     * A player who sets a Heart on a perch pedestal (to resummon) holds it until the next kill, which hands it to the
     * killer: so they can take their own Heart back, and nobody else can lift it mid-fight on a public server.
     */
    private static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !e.getPlacedBlock().is(ModDomain.DRAGON_HEART.get())) return;
        if (!(e.getEntity() instanceof Player p) || p instanceof net.neoforged.neoforge.common.util.FakePlayer || !pedestal(level, e.getPos())) return;
        var l = EndLattice.get(level.getServer());
        int s = l.settings().endScale();
        DragonData.get(level.getServer()).setKiller(l.nearestCluster(e.getPos().getX() / (double) s, e.getPos().getZ() / (double) s).cell(), p.getUUID());
    }

    /** Say no at once instead of after the whole dig. */
    private static void onBreakSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed e) {
        var pos = e.getPosition().orElse(null);
        Player p = e.getEntity();
        if (pos == null || p.getAbilities().instabuild) return;
        Level level = p.level();
        if (level instanceof ServerLevel sl && e.getState().is(ModDomain.DRAGON_HEART.get()) && !mayLiftHeart(sl, pos, p)) e.setNewSpeed(0);
    }
}
