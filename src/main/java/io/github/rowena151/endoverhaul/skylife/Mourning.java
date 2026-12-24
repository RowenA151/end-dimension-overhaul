package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.config.MourningConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * For some days after an Eyrie's dragon is slain, a Veilwing circles high over the empty perch (docs/22; docs/13: they are
 * the dragons that never came down). It is kin come to look: it calls to the one that is gone, harms nobody who leaves it
 * alone, and goes back up when its days are over or a new dragon sits there. It is the one that lives in the sky above, or
 * a neighbour of that one; nobody comes who does not live.
 */
public final class Mourning {
    private Mourning() {}

    private static final int EVERY = 100;

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.END || l.getGameTime() % EVERY != 53 || MourningConfig.ticks() <= 0
                    || !l.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
            for (ServerPlayer p : l.players())
                if (!p.isSpectator() && p.getY() < SkyConfig.biomeBottom()) come(l, p);
        });
    }

    /** Whether the Eyrie of {@code cell} is empty and mourned now. */
    static boolean mourned(ServerLevel end, CellPos cell) {
        DomainRegistry.Entry e = DomainRegistry.get(end.getServer()).peek(cell);
        if (e == null || e.state() != DomainState.SLAIN) return false;
        long since = end.getGameTime() - e.stateSince();
        return since >= MourningConfig.after() && since < MourningConfig.after() + MourningConfig.ticks();
    }

    /** Brings the mourner to the Eyrie {@code p} is at, if that one is mourned and nobody is there yet; returns who came. */
    public static List<SkyDragon> come(ServerLevel end, ServerPlayer p) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        var c = l.nearestCluster(p.getX() / e, p.getZ() / e);
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        double r = MourningConfig.range();
        if (Math.pow(p.getX() - perch[0], 2) + Math.pow(p.getZ() - perch[1], 2) > r * r || !mourned(end, c.cell()) || SkyDragon.shunned(end, p)) return List.of();
        if (!end.isPositionEntityTicking(new BlockPos(perch[0], 64, perch[1]))) return List.of();
        BlockPos over = SkyGround.heightmapPos(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(perch[0], 0, perch[1]));
        if (!end.getEntitiesOfClass(SkyDragon.class, new net.minecraft.world.phys.AABB(over).inflate(r, 128, r), d -> d.isAlive() && d.mourns() != null).isEmpty()) return List.of();
        int size = HomesConfig.veilwingStretch();
        int[][] by = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        for (int[] n : by) {
            double x = perch[0] + n[0] * size, z = perch[1] + n[1] * size;
            if (SkyHomes.bare(end, x, z)) continue;
            var home = SkyHomes.veilwing(end, x, z);
            Vec3 from = from(end, over, SkyHomes.whereabouts(end, home.key), p);
            if (from == null) return List.of();
            List<SkyDragon> out = BigHomes.bring(end, home, ModSkyLife.SKY_DRAGON.get(), i -> from.add(i * 14, i * 6, 0));
            for (SkyDragon d : out) d.mourn(over, c.cell());
            if (!out.isEmpty()) return out;
        }
        return List.of();
    }

    /** Where it flies in from: high up on the side its nest is on, as far out as the air there ticks, and not on top of {@code p}. */
    private static Vec3 from(ServerLevel end, BlockPos over, BlockPos nest, ServerPlayer p) {
        double a = nest == null ? end.random.nextDouble() * Math.PI * 2 : Math.atan2(nest.getZ() - over.getZ(), nest.getX() - over.getX());
        for (int far = 128; far >= 48; far -= 16)
            for (int k = 0; k < 8; k++) {
                double b = a + (k + 1) / 2 * (k % 2 == 0 ? 1 : -1) * Math.PI / 4;
                Vec3 at = new Vec3(over.getX() + Math.cos(b) * far, over.getY() + MourningConfig.height() + 4, over.getZ() + Math.sin(b) * far);
                if (at.distanceTo(p.position()) >= io.github.rowena151.endoverhaul.config.SkyLifeConfig.dragonSpawnMin() && end.isPositionEntityTicking(BlockPos.containing(at))
                        && SkySpawner.clear(end, new net.minecraft.world.phys.AABB(at, at).inflate(8, 5, 8))) return at;
            }
        return null;
    }
}
