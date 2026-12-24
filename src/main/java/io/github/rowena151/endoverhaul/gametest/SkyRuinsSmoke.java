package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.skylayer.SkyRuins;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

/** The nearest ruin of each kind in the generated sky (docs/22): its loot is set and its shulkers cling where they should. */
final class SkyRuinsSmoke {
    private SkyRuinsSmoke() {}

    private static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException(why);
    }

    static void check(ServerLevel end, ClusterLattice l) {
        Map<SkyRuins.Kind, SkyRuins.Ruin> near = new EnumMap<>(SkyRuins.Kind.class);
        for (int i = -14; i <= 14; i++)
            for (int j = -14; j <= 14; j++) {
                SkyRuins.Ruin r = SkyRuins.ruin(l, SkyConfig.layout(), i, j);
                if (r != null) near.merge(r.kind(), r, (a, b) -> Math.hypot(a.x(), a.z()) <= Math.hypot(b.x(), b.z()) ? a : b);
            }
        for (SkyRuins.Kind kind : SkyRuins.Kind.values()) {
            SkyRuins.Ruin r = near.get(kind);
            require(r != null, "no " + kind + " anywhere near");
            for (int cx = (r.x() - 17) >> 4; cx <= (r.x() + 17) >> 4; cx++)
                for (int cz = (r.z() - 17) >> 4; cz <= (r.z() + 17) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            int loot = 0;
            for (BlockPos q : BlockPos.betweenClosed(r.x() - 17, SkyConfig.biomeBottom(), r.z() - 17, r.x() + 17, r.ground() + 26, r.z() + 17)) {
                var st = end.getBlockState(q);
                if (end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity vault) {
                    loot++;
                    require(vault.loot().location().getPath().equals(kind == SkyRuins.Kind.STRANDED_SHIP ? "chests/stranded_ship" : "chests/torn_tower") && end.getServer().reloadableRegistries().getLootTable(vault.loot()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                            "the vault at " + q + " holds " + vault.loot());
                    continue;
                }
                if (!st.is(ModEndStone.FIRST_URN.get())) continue;
                loot++;
                require(end.getBlockEntity(q) instanceof RandomizableContainer c && c.getLootTable() != null, "nothing in the " + st + " at " + q);
                require(end.getServer().reloadableRegistries().getLootTable(((RandomizableContainer) end.getBlockEntity(q)).getLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                        "no such loot table at " + q);
            }
            SmokeTest.noOverworldFurniture(end, "the ruin " + r, new BlockPos(r.x() - 17, r.ground() - 40, r.z() - 17), new BlockPos(r.x() + 17, r.ground() + 26, r.z() + 17));
            boolean tower = kind == SkyRuins.Kind.TORN_TOWER;
            int husks = 0;
            for (BlockPos q : BlockPos.betweenClosed(r.x() - 17, r.ground() - 4, r.z() - 17, r.x() + 17, r.ground() + 12, r.z() + 17)) if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModUnder.MOTH_HUSK.get())) husks++;
            require(husks >= 3 == (kind == SkyRuins.Kind.STRANDED_SHIP), husks + " husks in " + r);
            require(loot == (tower ? r.turret() ? 2 : 1 : r.urns() + (kind == SkyRuins.Kind.STRANDED_SHIP ? 1 : 0)), r + " holds " + loot);
            var shulkers = end.getEntitiesOfClass(Shulker.class, new AABB(r.x() - 17, r.ground() - 2, r.z() - 17, r.x() + 17, r.ground() + 26, r.z() + 17));
            // a chunk's entities come in a tick or more after its blocks, so none yet is no fault; one off its floor is
            for (Shulker s : shulkers) require(!end.getBlockState(s.blockPosition().relative(s.getAttachFace())).isAir(), "a shulker on nothing at " + s.blockPosition());
            EndOverhaul.LOGGER.info("SMOKE sky ruin {}: {} loot, {} shulkers loaded", r, loot, shulkers.size());
        }
    }
}
