package io.github.rowena151.endoverhaul.elder;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Natural Elder Wyrm spawns: rare, one at a time, near players in the heart of an old living domain (it must have
 * stood alive {@code elderWyrm.oldDomainDays}, and the spot's life must reach {@code minLife}). Never in a slain
 * domain, the Wastes or the Roost, and never over the void.
 */
public final class ElderWyrmSpawner {
    private ElderWyrmSpawner() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int interval = EndOverhaulConfig.elderWyrmSpawnInterval();
        if (interval <= 0 || level.getGameTime() % interval != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && level.random.nextDouble() < EndOverhaulConfig.elderWyrmSpawnChance()) trySpawnNear(level, p);
    }

    /** Ticks a domain has stood alive (since the world began, or since its resummon); -1 if it is not alive. Pure. */
    public static long aliveFor(boolean active, long firstSeen, long stateSince, long now) {
        if (!active) return -1;
        return stateSince == firstSeen ? now : now - stateSince;
    }

    /** An Elder Wyrm near {@code p}, if every condition holds; the one spawned, or null. Public for tests and the smoke. */
    @Nullable
    public static ElderWyrm trySpawnNear(ServerLevel level, ServerPlayer p) {
        io.github.rowena151.endoverhaul.lattice.Domain d = Domains.at(level, p.getX(), p.getZ());
        if (d == null) return null;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).touch(d, level.getGameTime());
        long alive = aliveFor(entry.state() == DomainState.ACTIVE, entry.firstSeen(), entry.stateSince(), level.getGameTime());
        if (alive < 0 || alive < EndOverhaulConfig.elderWyrmDomainDays() * 24000L) return null;
        int range = EndOverhaulConfig.elderWyrmSpawnRange(), cap = EndOverhaulConfig.elderWyrmSpawnCap();
        if (cap <= 0) return null;
        AABB box = new AABB(p.getX() - range, level.getMinBuildHeight(), p.getZ() - range, p.getX() + range, level.getMaxBuildHeight(), p.getZ() + range);
        if (level.getEntitiesOfClass(ElderWyrm.class, box, w -> !w.isTame()).size() >= cap) return null;
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 3.0 + r.nextDouble() * range * 2 / 3.0;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return null;
        // The spot must lie in the player's own (old, living) domain: a neighbour's may be young, or have its own Roost.
        if (!d.equals(Domains.livingAt(level, x, z)) || Domains.life(level, x + 0.5, z + 0.5) < EndOverhaulConfig.elderWyrmMinLife()) return null;
        int[] perch = Domains.perch(level, d);
        if (io.github.rowena151.endoverhaul.dragon.DragonArena.inRoost(x, z, perch[0], perch[1], EndOverhaulConfig.roostRadius())) return null;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1) return null;
        int lo = EndOverhaulConfig.elderWyrmHeightMin(), hi = EndOverhaulConfig.elderWyrmHeightMax();
        ElderWyrm w = ModElderWyrms.ELDER_WYRM.get().create(level);
        if (w == null) return null;
        w.moveTo(x + 0.5, ground + lo + r.nextInt(hi - lo + 1), z + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(w) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(w, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(w, level, level.getCurrentDifficultyAt(w.blockPosition()), MobSpawnType.NATURAL, null);
        if (w.isSpawnCancelled()) return null;
        return level.addFreshEntity(w) ? w : null;
    }
}
