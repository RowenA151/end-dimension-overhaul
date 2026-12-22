package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Drifters appear on the void-tear ocean near players in the End, in loaded chunks only, up to a cap per player
 * (higher in the Void Kelp Forest). They are ethereal, so they come and go with the player rather than being saved.
 */
public final class DrifterSpawner {
    private DrifterSpawner() {}

    public static final ResourceKey<Biome> KELP_FOREST = ResourceKey.create(Registries.BIOME, EndOverhaul.id("void_kelp_forest"));
    public static final ResourceKey<Biome> RIBBONS = ResourceKey.create(Registries.BIOME, EndOverhaul.id("ribbons"));

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int interval = EndOverhaulConfig.drifterInterval();
        if (level.getGameTime() % interval != 0 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p);
    }

    @Nullable
    public static VoidDrifter trySpawnNear(ServerLevel level, ServerPlayer p) {
        return trySpawnNear(level, p, true);
    }

    /**
     * One attempt near {@code p}; returns the Drifter spawned, or null. {@code tickingOnly} false lets a test that
     * runs before the server ticks (no chunk is entity-ticking yet) spawn into merely loaded chunks.
     */
    @Nullable
    public static VoidDrifter trySpawnNear(ServerLevel level, ServerPlayer p, boolean tickingOnly) {
        int range = EndOverhaulConfig.drifterRange();
        int cap = EndOverhaulConfig.drifterCap(), kelp = EndOverhaulConfig.drifterKelpCap(), ribbon = EndOverhaulConfig.drifterRibbonCap();
        cap = capAt(cap, p.getY());
        kelp = capAt(kelp, p.getY());
        ribbon = capAt(ribbon, p.getY());
        int near = level.getEntitiesOfClass(VoidDrifter.class, new AABB(p.blockPosition()).inflate(range, 128, range)).size();
        if (near >= Math.max(cap, Math.max(kelp, ribbon))) return null;
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 4.0 + r.nextDouble() * range * 0.75;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        // The Kelp Forest's Bells draw them: some tries are made in the hollow of a Bell in range.
        int[] inBell = bellSpot(level, p, range, r);
        if (inBell != null) {
            x = inBell[0];
            z = inBell[1];
        }
        BlockPos column = new BlockPos(x, 0, z);
        if (tickingOnly ? !level.isPositionEntityTicking(column) : !level.hasChunkAt(column)) return null; // loaded border chunks would freeze it
        BlockPos surface = surface(level, x, z);
        if (surface == null) return null;
        // Denser in the Void Kelp Forest and under the Ribbons' strips: the cap is the spawn spot's. Read from the 2D zone,
        // not the biome at the sea (the deep layer claims that height: docs/21).
        var zone = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(io.github.rowena151.endoverhaul.lattice.EndLattice.get(level.getServer()), x, z);
        if (near >= (zone == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.DEEP ? kelp
                : zone == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.RIBBON ? ribbon : cap)) return null;
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(level);
        if (d == null) return null;
        d.setLarge(r.nextDouble() < EndOverhaulConfig.drifterLargeShare());
        double y = surface.getY() + level.getFluidState(surface).getHeight(level, surface) - (d.isLarge() ? 0.35 : 1.2);
        d.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(d) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(d, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(d, level, level.getCurrentDifficultyAt(surface), MobSpawnType.NATURAL, null);
        if (d.isSpawnCancelled()) return null;
        level.addFreshEntity(d);
        return d;
    }

    /** The cap for a player at height {@code y}: more for one who has come down into the deep layer (approved 2026-12-20). A cap of 0 stays off there too. */
    public static int capAt(int cap, double y) {
        return cap > 0 && y < io.github.rowena151.endoverhaul.config.UnderConfig.biomeTop() ? Math.max(cap, io.github.rowena151.endoverhaul.config.HushedConfig.drifterCap()) : cap;
    }

    /**
     * A column in the hollow of a Void Kelp Forest Bell within {@code range} of {@code p}, on a {@code kelpBell.drifterPull}
     * chance; null otherwise (or with no Bell near).
     */
    @Nullable
    static int[] bellSpot(ServerLevel level, ServerPlayer p, int range, RandomSource r) {
        double pull = io.github.rowena151.endoverhaul.config.KelpBellConfig.drifterPull();
        if (pull <= 0 || r.nextDouble() >= pull) return null;
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull();
        if (l == null) return null;
        int cell = io.github.rowena151.endoverhaul.config.KelpBellConfig.cell();
        int ci = Math.floorDiv(p.getBlockX(), cell), cj = Math.floorDiv(p.getBlockZ(), cell);
        java.util.List<io.github.rowena151.endoverhaul.worldgen.KelpBells.Bell> bells = new java.util.ArrayList<>();
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++)
                io.github.rowena151.endoverhaul.worldgen.KelpBells.bell(l, ci + a, cj + b).ifPresent(bl -> {
                    if (Math.hypot(bl.x() - p.getX(), bl.z() - p.getZ()) <= range + bl.radius()) bells.add(bl);
                });
        if (bells.isEmpty()) return null;
        var bl = bells.get(r.nextInt(bells.size()));
        double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * bl.radius() * io.github.rowena151.endoverhaul.config.KelpBellConfig.ringInner() * 0.85;
        return new int[] {Mth.floor(bl.x() + Math.cos(a) * d), Mth.floor(bl.z() + Math.sin(a) * d)};
    }

    /** The top void-tear block of a column with at least two blocks of tears and room above; null if none. */
    @Nullable
    public static BlockPos surface(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z), z);
        for (int y = m.getY(); y > level.getMinBuildHeight(); y--) {
            m.setY(y);
            if (!VoidDrifter.isTears(level.getFluidState(m))) continue;
            BlockPos top = m.immutable();
            boolean deep = VoidDrifter.isTears(level.getFluidState(top.below()));
            boolean open = level.getBlockState(top.above()).isAir() && level.getBlockState(top.above(2)).isAir();
            return deep && open ? top : null;
        }
        return null;
    }
}
