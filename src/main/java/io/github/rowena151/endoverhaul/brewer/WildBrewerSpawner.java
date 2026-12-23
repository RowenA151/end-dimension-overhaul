package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.fen.FenLife;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Wild End Brewers (T13a): besides the cities' ones, small groups live loose where there is something to brew, feral (they run
 * from a player until a Chorus Fruit or a lead calms them, as a Decaying City's do): the Chorus Grove, the Duskcap Forest,
 * whose sprouts they bud on, and an alive Breath Fen. Where breath is thick one may have grown into an Ingestor: often in the fen,
 * now and then in the Grove. Unlike the cities' ones a wild one leaves when no one is near, until a player calms, leads,
 * names or feeds it; then it is kept like every Brewer. The cap counts every Brewer near the player, wild or kept.
 */
public final class WildBrewerSpawner {
    private WildBrewerSpawner() {}

    private static final ResourceKey<Biome> DUSKCAP = ResourceKey.create(Registries.BIOME, EndOverhaul.id("duskcap_forest")),
            FEN = ResourceKey.create(Registries.BIOME, EndOverhaul.id("breath_fen"));

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || !EndOverhaulConfig.wildBrewers()) return;
        if (level.getGameTime() % EndOverhaulConfig.wildBrewerInterval() != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, p, level.random, true);
    }

    /** The share of its rate at which they come to a place of this biome and life: 0 where they don't live. */
    static double share(Holder<Biome> biome, double life) {
        if (biome.is(io.github.rowena151.endoverhaul.pond.TearFrog.CHORUS_GROVE)) return DomainLife.spawnShare(life, EndOverhaulConfig.quietGroveSpawnShare());
        if (biome.is(DUSKCAP)) return EndOverhaulConfig.duskcapBrewerShare();
        if (biome.is(FEN)) return life < FenConfig.deadLife() ? 0 : EndOverhaulConfig.fenBrewerShare(); // nothing lives in a dead fen
        return 0;
    }

    /** The chance that a group has an Ingestor with it. */
    private static double ingestorChance(Holder<Biome> biome) {
        return biome.is(FEN) ? EndOverhaulConfig.fenIngestorChance() : biome.is(DUSKCAP) ? 0 : EndOverhaulConfig.groveIngestorChance();
    }

    /**
     * One group near {@code p}, if there is room under the cap; returns those spawned. A few spots are looked at, since most
     * of them can lie over an island's edge or in another biome. The chance roll is skipped when {@code roll} is false.
     * Public for tests.
     */
    public static List<EndBrewer> trySpawnNear(ServerLevel level, ServerPlayer p, RandomSource r, boolean roll) {
        List<EndBrewer> out = new ArrayList<>();
        int range = EndOverhaulConfig.wildBrewerRange(), cap = EndOverhaulConfig.wildBrewerCap();
        int near = level.getEntitiesOfClass(EndBrewer.class, new AABB(p.blockPosition()).inflate(range, 64, range)).size();
        if (near >= cap) return out;
        for (int i = 0; i < EndOverhaulConfig.wildBrewerSpots(); i++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = range * (0.5 + 0.5 * r.nextDouble());
            int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
            BlockPos at = ground(level, x, z, 0);
            if (at == null) continue;
            var biome = level.getBiome(at);
            double share = share(biome, FenLife.life(level, at)); // a placed Heart counts as life too
            if (share <= 0) continue;
            double boost = near == 0 ? MobLifeConfig.firstComerBoost() : 1; // none about: it is not long before some are
            if (roll && r.nextDouble() >= boost * share * EndOverhaulConfig.wildBrewerChance()) return out;
            int n = Math.min(cap - near, 1 + r.nextInt(EndOverhaulConfig.wildBrewerGroup()));
            // none in a dead domain: it would shrink back at once (Destabilisation)
            if (r.nextDouble() < ingestorChance(biome) && Destabilisation.sheltered(level, Vec3.atCenterOf(at)))
                for (int j = 0; j < 12 && out.isEmpty(); j++) { // it needs level room, so not only the first spot
                    BlockPos own = ground(level, x + r.nextInt(17) - 8, z + r.nextInt(17) - 8, 1);
                    if (own != null && ingestorChance(level.getBiome(own)) > 0) add(level, own, r, true, out);
                }
            n -= out.size();
            for (int j = 0; j < n; j++) {
                BlockPos own = ground(level, x + r.nextInt(9) - 4, z + r.nextInt(9) - 4, 0);
                if (own != null && Math.abs(own.getY() - at.getY()) <= 4 && share(level.getBiome(own), 1) > 0) add(level, own, r, false, out);
            }
            if (!out.isEmpty()) return out;
        }
        return out;
    }

    /** The height of the land's top at (x, z), under any giant Duskcap: they live on the forest's floor, not up on its caps. */
    public static int floor(ServerLevel level, int x, int z) {
        int y = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        var q = new BlockPos.MutableBlockPos(x, y - 1, z);
        if (!duskcap(level.getBlockState(q))) return y;
        while (q.getY() > level.getMinBuildHeight() && (duskcap(level.getBlockState(q)) || !level.getBlockState(q).blocksMotion() && level.getFluidState(q).isEmpty())) q.move(Direction.DOWN);
        return q.getY() + 1;
    }

    private static boolean duskcap(BlockState s) {
        return s.is(ModPatchBiomes.DUSKCAP.get()) || s.is(ModPatchBiomes.DUSKCAP_STEM.get());
    }

    /** The spot on top of the land at (x, z) with sturdy ground for {@code reach} blocks to every corner, or null: the void, tears, an edge. */
    @Nullable
    private static BlockPos ground(ServerLevel level, int x, int z, int reach) {
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return null;
        int y = floor(level, x, z);
        if (y <= Math.max(level.getMinBuildHeight(), 0) + 1) return null;
        BlockPos at = new BlockPos(x, y, z);
        return stands(level, at, reach) ? at : null;
    }

    private static boolean stands(ServerLevel level, BlockPos at, int reach) {
        for (int dx = -reach; dx <= reach; dx += Math.max(1, reach))
            for (int dz = -reach; dz <= reach; dz += Math.max(1, reach)) {
                BlockPos under = at.offset(dx, -1, dz);
                if (!level.getFluidState(under).isEmpty() || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) return false;
            }
        return true;
    }

    private static boolean add(ServerLevel level, BlockPos at, RandomSource r, boolean ingestor, List<EndBrewer> out) {
        EndBrewer b = (ingestor ? ModBrewer.INGESTOR.get() : ModBrewer.END_BREWER.get()).create(level);
        if (b == null) return false;
        double lift = 0; // on the moss carpet of the ground, not in it
        for (BlockPos q : BlockPos.betweenClosed(at.offset(ingestor ? -1 : 0, 0, ingestor ? -1 : 0), at.offset(ingestor ? 1 : 0, 0, ingestor ? 1 : 0))) {
            var shape = level.getBlockState(q).getCollisionShape(level, q);
            if (!shape.isEmpty() && shape.max(Direction.Axis.Y) <= 0.125) lift = Math.max(lift, shape.max(Direction.Axis.Y));
        }
        b.moveTo(at.getX() + 0.5, at.getY() + lift, at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(b) || !EventHooks.checkSpawnPosition(b, level, MobSpawnType.NATURAL)) return false;
        EventHooks.finalizeMobSpawn(b, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (b.isSpawnCancelled()) return false;
        if (!ingestor) {
            b.makeWild(b.getRandom());
            Overfull.maybeWild(b, r);
        }
        b.setLoose(true); // leaves like any wild creature until a player calms, leads, names or feeds it
        return level.addFreshEntity(b) && out.add(b);
    }
}
