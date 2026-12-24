package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyObservatory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The nearest Halo's Starward Observatory in the generated sky (docs/22): its Trial Core knows its ground and its vault, and its urns hold something. */
final class SkyObservatorySmoke {
    private SkyObservatorySmoke() {}

    private static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException(why);
    }

    static void check(ServerLevel end, ClusterLattice l) {
        SkyLayout.Params p = SkyConfig.layout();
        SkyLayout.Halo best = null;
        for (int i = -6; i <= 6; i++)
            for (int j = -6; j <= 6; j++) {
                SkyLayout.Halo h = SkyLayout.halo(l, p, i, j);
                if (h != null && (best == null || Math.hypot(h.x(), h.z()) < Math.hypot(best.x(), best.z()))) best = h;
            }
        require(best != null, "no Halo anywhere near");
        SkyObservatory.Observatory o = SkyObservatory.at(p.observatory(), best);
        require(o != null, "the Halo at " + best + " has no Observatory");
        for (int cx = (o.x() - 22) >> 4; cx <= (o.x() + 22) >> 4; cx++)
            for (int cz = (o.z() - 22) >> 4; cz <= (o.z() + 22) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos core = new BlockPos(o.core()[0], o.core()[1], o.core()[2]), vault = new BlockPos(o.vault()[0], o.vault()[1], o.vault()[2]);
        require(end.getBlockEntity(core) instanceof TrialCoreBlockEntity, "no Trial Core at " + core + ": " + end.getBlockState(core));
        TrialCoreBlockEntity be = (TrialCoreBlockEntity) end.getBlockEntity(core);
        var theme = be.pickTheme(end, 0.5);
        require(theme != null && theme.id().equals("endoverhaul:starward_observatory"), "the Observatory's core runs " + (theme == null ? "no theme" : theme.id()));
        require(end.getBlockState(vault).is(ModDungeons.TRIAL_VAULT.get()) && be.nearestVault(end) != null, "no vault the core finds at " + vault + ": " + end.getBlockState(vault));
        int urns = 0;
        for (BlockPos q : BlockPos.betweenClosed(o.x() - 20, o.y() - 24, o.z() - 20, o.x() + 20, o.y(), o.z() + 20)) {
            if (!end.getBlockState(q).is(ModEndStone.FIRST_URN.get())) continue;
            urns++;
            require(end.getBlockEntity(q) instanceof RandomizableContainer c && c.getLootTable() != null, "an urn with no loot at " + q);
        }
        require(urns == o.urns(), "the Observatory holds " + urns + " urns");
        // its vault's table pays a chart sooner or later, drawn round one of the nearest Elder Aeries
        var near = io.github.rowena151.endoverhaul.loot.StarChartFunction.nearest(l, o.x(), o.z());
        require(!near.isEmpty(), "no Elder Aerie for the Observatory's Star Chart");
        net.minecraft.world.level.saveddata.maps.MapItemSavedData chart = null;
        for (int k = 0; k < 40 && chart == null; k++)
            for (var paid : io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity.rewards(end, vault, null, theme.id(), false, false))
                if (paid.is(net.minecraft.world.item.Items.FILLED_MAP) && net.minecraft.network.chat.Component.translatable("item.endoverhaul.star_chart").equals(paid.get(net.minecraft.core.component.DataComponents.ITEM_NAME)))
                    chart = net.minecraft.world.item.MapItem.getSavedData(paid, end);
        require(chart != null, "forty openings of the vault paid no Star Chart");
        var drawn = chart;
        var roost = near.stream().limit(SkyConfig.starChartAmong()).filter(r -> r.aerie().x() == drawn.centerX && r.aerie().z() == drawn.centerZ).findFirst().orElse(null);
        require(roost != null, "the Star Chart is drawn round " + drawn.centerX + " " + drawn.centerZ + ", no near Aerie");
        EndOverhaul.LOGGER.info("SMOKE Star Chart from {} {}: Elder Aerie {}", o.x(), o.z(), roost.aerie());
        EndOverhaul.LOGGER.info("SMOKE Starward Observatory at {} {} {}: core {}, vault {}", o.x(), o.y(), o.z(), core, vault);
    }
}
