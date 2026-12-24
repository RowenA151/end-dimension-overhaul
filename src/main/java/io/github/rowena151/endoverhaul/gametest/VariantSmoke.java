package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.SkyCrabs;
import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.variant.GaleScutter;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import io.github.rowena151.endoverhaul.variant.VariantSpawner;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** The variants on real land: the wind finds the next islet, a mole its underside, and the deep ones their sculk. */
final class VariantSmoke {
    private VariantSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    private static void load(ServerLevel end, int x, int z, int r) {
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    static void check(ServerLevel end, ClusterLattice l, Cluster spawn) {
        shoals(end, l, spawn);
        deep(end, l);
    }

    /** Ground on that islet itself: a ridge between two nests can hang 60 blocks over a chain of them, with nothing for the wind to reach. */
    @Nullable
    private static BlockPos islet(ServerLevel end, SkyLayout.Rock rock) {
        for (int i = 0; i < 5; i++) {
            BlockPos at = SkyCrabs.spot(end, new Vec3(rock.x(), 0, rock.z()), SkyConfig.biomeBottom(), q -> Math.abs(q.getY() - rock.top()) <= 20 && SkySpawner.skyBiome(end, q) != null);
            if (at != null) return at;
        }
        return null;
    }

    /** One of {@code type} at {@code first}, or at another spot on this islet if there is no room for it; null for none. */
    @Nullable
    private static <T extends Mob> T bring(ServerLevel end, SkyLayout.Rock rock, BlockPos first, EntityType<T> type) {
        for (int i = 0; i < 10; i++) {
            BlockPos p = i == 0 ? first : islet(end, rock);
            T m = p == null ? null : SkySpawner.add(end, type, Vec3.atBottomCenterOf(p));
            if (m != null) return m;
        }
        return null;
    }

    private static void shoals(ServerLevel end, ClusterLattice l, Cluster spawn) {
        SkyLayout.Params p = SkyConfig.layout();
        int e = l.settings().endScale(), ox = Math.floorDiv(spawn.centerX() * e, p.shoalCell()), oz = Math.floorDiv(spawn.centerZ() * e, p.shoalCell());
        List<SkyLayout.Rock> chain = List.of();
        for (int r = 0; r < 20 && chain.size() < 4; r++)
            for (int i = -r; i <= r && chain.size() < 4; i++)
                for (int j = -r; j <= r && chain.size() < 4; j++) if (Math.max(Math.abs(i), Math.abs(j)) == r) chain = SkyLayout.shoals(l, p, ox + i, oz + j);
        require(chain.size() >= 4, "no chain of islets near the spawn Eyrie");
        int found = 0, flights = 0, through = 0;
        for (SkyLayout.Rock rock : chain) {
            load(end, rock.x(), rock.z(), 48);
            BlockPos at = islet(end, rock);
            if (at == null) continue;
            found++;
            StormShardmole m = bring(end, rock, at, ModVariants.STORM_SHARDMOLE.get());
            require(m != null, "no Storm Shardmole came to " + at.toShortString());
            boolean dug = false;
            for (int i = 0; i < 40; i++) { // from many spots: plants stand on some
                BlockPos from = i == 0 ? at : islet(end, rock);
                if (from == null) continue;
                m.moveTo(Vec3.atBottomCenterOf(from));
                if (!m.down(end)) continue;
                dug = true;
                require(m.up(end) && m.getY() >= from.getY() - 1, "a Storm Shardmole could not come back up at " + from.toShortString());
            }
            if (dug) through++;
            m.discard();
            boolean flew = false;
            for (int i = 0; i < 6 && !flew; i++) { // from one spot in ten a bone or a stem is in the way, and a real one looks again from the next
                BlockPos next = i == 0 ? null : islet(end, rock);
                GaleScutter s = bring(end, rock, next == null ? at : next, ModVariants.GALE_SCUTTER.get());
                require(s != null, "no Gale Scutter came to " + at.toShortString());
                flew = s.blowAway(end, null);
                s.discard(); // or it stands where the next one is placed
            }
            if (flew) flights++;
            else EndOverhaul.LOGGER.info("SMOKE variants: no wind from {}", rock);
        }
        EndOverhaul.LOGGER.info("SMOKE variants, Starward Shoals at {} {}: {} islets, ground on {}, the wind took {} on, {} moles dug through", chain.getFirst().x(), chain.getFirst().z(), chain.size(), found, flights, through);
        require(found * 2 >= chain.size(), "ground on only " + found + " of " + chain.size() + " islets");
        require(flights >= found - 1, "the wind found another islet from only " + flights + " of " + found);
        require(through > 0, "no islet was thin enough to dig through");
    }

    private static void deep(ServerLevel end, ClusterLattice l) {
        if (HushedConfig.share() <= 0) return;
        DeepLayer.Slab s = HushedShoalsSmoke.nearest(l, 12);
        require(s != null, "no shoal in the Hushed Shoals within 60 cells");
        int x = (int) s.x(), z = (int) s.z();
        load(end, x, z, 64);
        for (EntityType<? extends Mob> type : List.of(ModVariants.HUSHED_SCUTTER.get(), ModVariants.HUSHED_PEELED.get())) {
            List<Mob> all = new ArrayList<>();
            int came = 0;
            for (int i = 0; i < 20; i++) {
                Mob m = VariantSpawner.near(end, type, new BlockPos(x, (int) s.top() + 2, z), Integer.MAX_VALUE, false);
                if (m == null) continue;
                came++;
                all.add(m);
                require(end.getBiome(m.blockPosition()).is(UnderBiomes.HUSHED_KEY) && end.noCollision(m), type.getDescriptionId() + " came to the wrong place: " + m.blockPosition().toShortString());
            }
            all.forEach(Mob::discard);
            EndOverhaul.LOGGER.info("SMOKE variants, Hushed Shoals at {} {}: {} of 20 tries brought a {}", x, z, came, type.getDescriptionId());
            require(came >= 12, "only " + came + " of 20 tries brought a " + type.getDescriptionId());
        }
    }
}
