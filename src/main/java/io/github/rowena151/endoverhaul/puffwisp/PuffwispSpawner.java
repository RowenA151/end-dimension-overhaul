package io.github.rowena151.endoverhaul.puffwisp;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Natural Puffwisp spawns (rare): now and then near a player in the End, one drifts in over the Wastes (the Obsidian
 * Wastes and the Duskcap Forest too), the Ribbons, the Crystal Shelf, or the edge of a Chorus Grove (a Grove spot with
 * non-Grove within {@code groveEdge} blocks), up to a small cap.
 */
public final class PuffwispSpawner {
    private PuffwispSpawner() {}

    static final ResourceKey<Biome> WASTES = ResourceKey.create(Registries.BIOME, EndOverhaul.id("end_wastes"));
    static final ResourceKey<Biome> SHELF = ResourceKey.create(Registries.BIOME, EndOverhaul.id("crystal_shelf"));
    static final ResourceKey<Biome> RIBBONS = ResourceKey.create(Registries.BIOME, EndOverhaul.id("ribbons"));
    static final ResourceKey<Biome> GROVE = ResourceKey.create(Registries.BIOME, EndOverhaul.id("chorus_grove"));

    private static final ResourceKey<Biome> KELP = ResourceKey.create(Registries.BIOME, EndOverhaul.id("void_kelp_forest"));

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int every = EndOverhaulConfig.puffwispSpawnInterval();
        if (every <= 0 || level.getGameTime() % every != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && level.random.nextDouble() < EndOverhaulConfig.puffwispSpawnChance()) trySpawnNear(level, p);
    }

    /** Whether a Puffwisp may drift in at (x, z): the Wastes, the Shelf, over the void kelp, or the Grove's edge. */
    public static boolean fits(ServerLevel level, int x, int z, int y) {
        var b = level.getBiome(new BlockPos(x, y, z));
        if (b.is(WASTES) || b.is(SHELF) || b.is(KELP) || b.is(RIBBONS) || b.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.OBSIDIAN_WASTES)
                || b.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_FOREST)
                || b.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.INVERTED_SHELF)) return true;
        if (!b.is(GROVE)) return false;
        int d = EndOverhaulConfig.puffwispGroveEdge();
        int[][] dirs = {{d, 0}, {-d, 0}, {0, d}, {0, -d}};
        for (int[] o : dirs) if (!level.getBiome(new BlockPos(x + o[0], y, z + o[1])).is(GROVE)) return true;
        return false;
    }

    /** One Puffwisp near {@code p} if there is room under the cap and a fitting spot; null if none. Public for tests. */
    @Nullable
    public static Puffwisp trySpawnNear(ServerLevel level, ServerPlayer p) {
        int range = EndOverhaulConfig.puffwispSpawnRange();
        AABB box = new AABB(p.getX() - range, level.getMinBuildHeight(), p.getZ() - range, p.getX() + range, level.getMaxBuildHeight(), p.getZ() + range);
        if (level.getEntitiesOfClass(Puffwisp.class, box, w -> w.skyHome() == null).size() >= EndOverhaulConfig.puffwispSpawnCap()) return null;
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 3.0 + r.nextDouble() * range * 2 / 3.0;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return null;
        double y = Puffwisp.cruiseY(level, x, z, p.getY() + 8, r.nextDouble());
        if (!fits(level, x, z, Mth.floor(y))) return null;
        Puffwisp w = ModPuffwisps.PUFFWISP.get().create(level);
        if (w == null) return null;
        w.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(w) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(w, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(w, level, level.getCurrentDifficultyAt(w.blockPosition()), MobSpawnType.NATURAL, null);
        if (w.isSpawnCancelled()) return null;
        return level.addFreshEntity(w) ? w : null;
    }
}
