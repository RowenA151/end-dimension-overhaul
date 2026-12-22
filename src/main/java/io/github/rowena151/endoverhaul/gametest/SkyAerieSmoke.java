package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylayer.SkyAerie;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The Elder Aerie of a generated Roost (docs/22): its Trial Core knows its ground and its vault, and its nests hold what they should. */
final class SkyAerieSmoke {
    private SkyAerieSmoke() {}

    private static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException(why);
    }

    static void check(ServerLevel end, ClusterLattice l, Cluster spawn) {
        SkyAerie.Aerie a = SkyLayout.roost(l, SkyConfig.layout(), spawn).aerie();
        require(a != null, "the spawn Roost has no Elder Aerie");
        int reach = a.form().reach();
        for (int cx = (a.x() - reach) >> 4; cx <= (a.x() + reach) >> 4; cx++)
            for (int cz = (a.z() - reach) >> 4; cz <= (a.z() + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos core = new BlockPos(a.core()[0], a.core()[1], a.core()[2]), vault = new BlockPos(a.vault()[0], a.vault()[1], a.vault()[2]);
        require(end.getBlockEntity(core) instanceof TrialCoreBlockEntity, "no Trial Core at " + core + ": " + end.getBlockState(core));
        TrialCoreBlockEntity be = (TrialCoreBlockEntity) end.getBlockEntity(core);
        var theme = be.pickTheme(end, 0.5);
        require(theme != null && theme.id().startsWith("endoverhaul:elder_aerie_"), "the Aerie's core runs " + (theme == null ? "no theme" : theme.id()));
        require(end.getBlockState(vault).is(ModDungeons.TRIAL_VAULT.get()) && be.nearestVault(end) != null, "no vault the core finds at " + vault + ": " + end.getBlockState(vault));
        var face = end.getBlockState(vault).getValue(TrialVaultBlock.FACING);
        require((core.getX() - vault.getX()) * face.getStepX() + (core.getZ() - vault.getZ()) * face.getStepZ() > 0, "the vault at " + vault + " turns its back on the core");
        int urns = 0, eggs = 0;
        for (BlockPos q : BlockPos.betweenClosed(a.x() - reach, SkyConfig.biomeBottom(), a.z() - reach, a.x() + reach, end.getMaxBuildHeight() - 1, a.z() + reach)) {
            var st = end.getBlockState(q);
            if (st.is(ModEndStone.FIRST_URN.get())) {
                urns++;
                require(end.getBlockEntity(q) instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null, "an urn with no loot at " + q);
            } else if (st.is(ModWyrms.WYRM_EGG.get())) {
                eggs++;
                require(end.getBlockTicks().hasScheduledTick(q, ModWyrms.WYRM_EGG.get()), "an egg that will never hatch at " + q);
            }
        }
        require(urns == a.urns() && eggs == a.eggs(), "the Aerie holds " + urns + " urns and " + eggs + " eggs");
        EndOverhaul.LOGGER.info("SMOKE Elder Aerie {} at {} {} {}: core {}, vault {}, theme {}", a.form(), a.x(), a.base(), a.z(), core, vault, theme.id());
    }
}
