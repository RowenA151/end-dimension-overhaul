package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Ethereal spawning, computed from the domain registry: Grazers appear in herds near players inside an active domain,
 * up to a cap that grows with the domain's age (sparse after a fresh resummon, dense in an old undisturbed one).
 */
public final class GrazerSpawner {
    private GrazerSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % EndOverhaulConfig.grazerInterval() != 0 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p, true);
    }

    /** The cap for a domain that has been active for {@code ticks}: base, plus capPerDay per day, up to maxCap. */
    public static int cap(long ticks) {
        double days = Math.max(0, ticks) / 24000.0;
        return Math.min(EndOverhaulConfig.grazerMaxCap(), EndOverhaulConfig.grazerBaseCap() + (int) Math.floor(days * EndOverhaulConfig.grazerCapPerDay()));
    }

    /** One herd near {@code p}, if it stands in a domain with life, below its cap; returns those spawned. Public for tests. */
    public static List<BreathGrazer> trySpawnNear(ServerLevel level, ServerPlayer p, boolean tickingOnly) {
        List<BreathGrazer> out = new ArrayList<>();
        // Any domain, living or lately slain (V1-A): the spot's life decides, so spawns thin out over the fade after
        // a kill instead of stopping at once.
        io.github.rowena151.endoverhaul.lattice.Domain c = Domains.at(level, p.getX(), p.getZ());
        if (c == null) return out;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).touch(c, level.getGameTime());
        // A domain first seen active has stood since the world began (every domain starts alive); a resummoned one
        // since its resummon, so it starts sparse.
        long now = level.getGameTime();
        long age = entry.state() != io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE || entry.stateSince() == entry.firstSeen() ? now : now - entry.stateSince();
        // The Enhanced Grove (T13) holds a few more.
        int cap = (int) Math.round(cap(age) * io.github.rowena151.endoverhaul.worldgen.EyrieGen.groveFactor(level.getSeed(), p.getX(), p.getZ(),
                EndOverhaulConfig.enhancedGrazerFactor()));
        int range = EndOverhaulConfig.grazerRange();
        int near = level.getEntitiesOfClass(BreathGrazer.class, new AABB(p.getX() - range, level.getMinBuildHeight(), p.getZ() - range, p.getX() + range, level.getMaxBuildHeight(), p.getZ() + range)).size();
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 3.0 + r.nextDouble() * range * 2 / 3.0;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        BlockPos column = new BlockPos(x, 0, z);
        if (tickingOnly ? !level.isPositionEntityTicking(column) : !level.hasChunkAt(column)) return out;
        // An alive Breath Fen holds more: the Grazers nest there (docs/20).
        cap = (int) Math.round(cap * io.github.rowena151.endoverhaul.fen.FenLife.grazerFactor(level, column));
        if (near >= cap) return out;
        // The spot's life (V1-A): none spawn where it is thin, and fewer toward a domain's edge.
        double life = Domains.life(level, x, z);
        if (life < EndOverhaulConfig.lifeSpawnMin() || r.nextDouble() > life) return out;
        // Never in the Roost: the dragon's own ground.
        int[] perch = Domains.perch(level, c);
        if (io.github.rowena151.endoverhaul.dragon.DragonArena.inRoost(x, z, perch[0], perch[1], EndOverhaulConfig.roostRadius())) return out;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1) return out; // over the void-tear ocean or the void: no land to graze
        int herd = 1 + r.nextInt(Math.max(1, Math.min(EndOverhaulConfig.grazerHerd(), cap - near)));
        for (int i = 0; i < herd; i++) {
            BreathGrazer g = ModGrazers.BREATH_GRAZER.get().create(level);
            if (g == null) break;
            // Each member floats over its own ground: the herd's spread can reach past a cliff edge.
            int mx = x + r.nextInt(7) - 3, mz = z + r.nextInt(7) - 3;
            BlockPos own0 = new BlockPos(mx, 0, mz);
            if (tickingOnly ? !level.isPositionEntityTicking(own0) : !level.hasChunkAt(own0)) continue;
            int own = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, mx, mz);
            if (own <= Math.max(level.getMinBuildHeight(), 0) + 1) continue;
            g.moveTo(mx + 0.5, own + 3 + r.nextInt(5), mz + 0.5, r.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(g) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(g, level, MobSpawnType.NATURAL)) continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(g, level, level.getCurrentDifficultyAt(g.blockPosition()), MobSpawnType.NATURAL, null);
            if (g.isSpawnCancelled()) continue;
            if (level.addFreshEntity(g)) out.add(g);
        }
        return out;
    }
}
