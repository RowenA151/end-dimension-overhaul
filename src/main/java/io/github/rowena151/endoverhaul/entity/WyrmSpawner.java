package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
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
 * Ethereal spawning of Wyrms near players inside an active domain, alone or in pairs, at mid-height over land, up to a
 * cap that grows with the domain's age (as the Grazers' does, but sparser: draconics, not herd beasts).
 */
public final class WyrmSpawner {
    private WyrmSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % EndOverhaulConfig.wyrmInterval() != 0 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p, true);
    }

    /** The cap for a domain that has been active for {@code ticks}: base, plus capPerDay per day, up to maxCap. */
    public static int cap(long ticks) {
        double days = Math.max(0, ticks) / 24000.0;
        return Math.min(EndOverhaulConfig.wyrmMaxCap(), EndOverhaulConfig.wyrmBaseCap() + (int) Math.floor(days * EndOverhaulConfig.wyrmCapPerDay()));
    }

    /** One Wyrm or a pair near {@code p}, if it stands in a domain with life, below the cap; returns those spawned. */
    public static List<Wyrm> trySpawnNear(ServerLevel level, ServerPlayer p, boolean tickingOnly) {
        List<Wyrm> out = new ArrayList<>();
        // Any domain, living or lately slain (V1-A): the spot's life decides, so spawns thin out over the fade after
        // a kill instead of stopping at once.
        io.github.rowena151.endoverhaul.lattice.Domain c = Domains.at(level, p.getX(), p.getZ());
        if (c == null) return out;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).touch(c, level.getGameTime());
        long now = level.getGameTime();
        long age = entry.state() != io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE || entry.stateSince() == entry.firstSeen() ? now : now - entry.stateSince();
        int cap = cap(age);
        int range = EndOverhaulConfig.wyrmRange();
        int near = level.getEntitiesOfClass(Wyrm.class, new AABB(p.blockPosition()).inflate(range, 128, range), w -> !w.isHatchling()).size(); // hatchlings are not adults
        if (near >= cap) return out;
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 3.0 + r.nextDouble() * range * 2 / 3.0;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        BlockPos column = new BlockPos(x, 0, z);
        if (tickingOnly ? !level.isPositionEntityTicking(column) : !level.hasChunkAt(column)) return out;
        // The spot's life (V1-A): none spawn where it is thin, and fewer toward a domain's edge.
        double life = Domains.life(level, x, z);
        if (life < EndOverhaulConfig.lifeSpawnMin() || r.nextDouble() > life) return out;
        // Never in the Roost: the dragon's own ground (as for Grazers).
        int[] perch = Domains.perch(level, c);
        if (io.github.rowena151.endoverhaul.dragon.DragonArena.inRoost(x, z, perch[0], perch[1], EndOverhaulConfig.roostRadius())) return out;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1) return out; // over the tear ocean or the void
        int lo = EndOverhaulConfig.wyrmHeightMin(), hi = Math.max(lo, EndOverhaulConfig.wyrmHeightMax());
        int n = cap - near >= 2 && r.nextInt(3) == 0 ? 2 : 1;
        for (int i = 0; i < n; i++) {
            Wyrm w = ModWyrms.WYRM.get().create(level);
            if (w == null) break;
            // Each of a pair stands off up to 4 blocks; its height is measured over its own column, not the spawn
            // column's, or one off a cliff edge would sit below the cliff top (in an overhang or inside a hollow).
            int wx = x + r.nextInt(9) - 4, wz = z + r.nextInt(9) - 4;
            // The stand-off column can cross into the next chunk: the same loaded/ticking test as the spawn column's
            // (getHeight on an unloaded chunk would load it on the server thread), and never into the Roost.
            BlockPos own0 = new BlockPos(wx, 0, wz);
            if (tickingOnly ? !level.isPositionEntityTicking(own0) : !level.hasChunkAt(own0)) continue;
            if (io.github.rowena151.endoverhaul.dragon.DragonArena.inRoost(wx, wz, perch[0], perch[1], EndOverhaulConfig.roostRadius())) continue;
            int own = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, wx, wz);
            if (own <= Math.max(level.getMinBuildHeight(), 0) + 1) continue;
            w.moveTo(wx + 0.5, own + lo + r.nextInt(hi - lo + 1), wz + 0.5, r.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(w) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(w, level, MobSpawnType.NATURAL)) continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(w, level, level.getCurrentDifficultyAt(w.blockPosition()), MobSpawnType.NATURAL, null);
            if (w.isSpawnCancelled()) continue;
            if (level.addFreshEntity(w)) out.add(w);
        }
        return out;
    }
}
