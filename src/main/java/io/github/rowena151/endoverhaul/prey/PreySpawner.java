package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Natural prey spawns (2026-12-17): now and then near each player in the End, a little group of one kind appears in its
 * own biome (Scutters in the Wastes and its Obsidian and Duskcap patches, Chorus Moths in the Chorus Grove, both in the First Margin too, Scutters on the Ribbons and under the void kelp, Shardmoles on the Crystal Shelf), up to a cap per
 * kind, more often where a living domain's life reaches ({@link PreyLife}) or the land has its own ({@link OwnLife}).
 */
public final class PreySpawner {
    private PreySpawner() {}

    static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, EndOverhaul.id(name));
    }

    private static final ResourceKey<Biome> MARGIN = biome("first_margin"), RIBBONS = biome("ribbons");

    /** One kind of prey: its biome, whether it flies, and its config. */
    public enum Kind {
        SCUTTER(() -> ModPrey.SCUTTER.get(), biome("end_wastes"), false, EndOverhaulConfig::scutterSpawnInterval, EndOverhaulConfig::scutterSpawnChance,
                EndOverhaulConfig::scutterWildShare, EndOverhaulConfig::scutterSpawnCap, EndOverhaulConfig::scutterGroup,
                // the Wastes' patch biomes (V1-I) and the Inverted Shelf (1.0.0, End Stone tops over Wastes land) are Wastes ground too
                biome("obsidian_wastes"), biome("duskcap_forest"), biome("inverted_shelf"), biome("first_margin"), biome("ribbons"), biome("void_kelp_forest")),
        CHORUS_MOTH(() -> ModPrey.CHORUS_MOTH.get(), biome("chorus_grove"), true, EndOverhaulConfig::mothSpawnInterval, EndOverhaulConfig::mothSpawnChance,
                EndOverhaulConfig::mothWildShare, EndOverhaulConfig::mothSpawnCap, EndOverhaulConfig::mothGroup,
                biome("first_margin")), // the ring of chorus round a First well
        SHARDMOLE(() -> ModPrey.SHARDMOLE.get(), biome("crystal_shelf"), false, EndOverhaulConfig::shardmoleSpawnInterval,
                EndOverhaulConfig::shardmoleSpawnChance, EndOverhaulConfig::shardmoleWildShare, EndOverhaulConfig::shardmoleSpawnCap, EndOverhaulConfig::shardmoleGroup,
                // Dec 21: the Obsidian Wastes' Shard Crowns hold Shelf crystal too, so Shardmoles turn up there, at a share of the Shelf's rate
                biome("obsidian_wastes"));

        final Supplier<? extends EntityType<? extends Mob>> type;
        /** Its main biome. */
        public final ResourceKey<Biome> biome;
        /** Every biome it spawns in: the main one and any more. */
        final List<ResourceKey<Biome>> biomes;
        final boolean flies;
        final IntSupplier interval, cap, group;
        final DoubleSupplier chance, wild;

        @SafeVarargs
        Kind(Supplier<? extends EntityType<? extends Mob>> type, ResourceKey<Biome> biome, boolean flies, IntSupplier interval, DoubleSupplier chance,
                DoubleSupplier wild, IntSupplier cap, IntSupplier group, ResourceKey<Biome>... more) {
            this.type = type;
            this.biome = biome;
            List<ResourceKey<Biome>> all = new ArrayList<>();
            all.add(biome);
            all.addAll(List.of(more));
            this.biomes = List.copyOf(all);
            this.flies = flies;
            this.interval = interval;
            this.chance = chance;
            this.wild = wild;
            this.cap = cap;
            this.group = group;
        }

        /**
         * Its spawn chance's share in this biome: 1 in its main biome; a Shardmole on the Obsidian Wastes rolls at
         * {@code shardmoleObsidianShare} of its Shelf rate, a Chorus Moth or Scutter in the First Margin at {@code margin.preyShare},
         * a Scutter on the Ribbons at {@code openLand.ribbons.scutterShare}.
         */
        double biomeShare(net.minecraft.core.Holder<Biome> b) {
            if (b.is(MARGIN)) return io.github.rowena151.endoverhaul.config.MarginConfig.preyShare();
            if (b.is(RIBBONS)) return io.github.rowena151.endoverhaul.config.OpenLandConfig.ribbonScutters();
            if (this == SHARDMOLE && !b.is(biome)) return EndOverhaulConfig.shardmoleObsidianShare();
            return 1;
        }

        /** Whether it spawns in this biome. */
        boolean livesIn(net.minecraft.core.Holder<Biome> b) {
            for (ResourceKey<Biome> k : biomes) if (b.is(k)) return true;
            return false;
        }
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        long t = level.getGameTime();
        for (Kind k : Kind.values()) {
            int every = k.interval.getAsInt();
            if (every <= 0 || t % every != 0) continue;
            for (ServerPlayer p : level.players()) if (!p.isSpectator()) trySpawnNear(level, k, p, true);
        }
    }

    /**
     * Life at End block (x, z) (0..1): from the domain whose edge is nearest, if it is living, by {@link PreyLife#life}
     * on the share of its radius (x, z) lies out. Read-only.
     */
    public static double life(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return 0;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = EndZones.domainCluster(l, x / e, z / e);
        if (c.domainRadius() <= 0) return 0;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell());
        if (entry != null && entry.state() != DomainState.ACTIVE) return 0;
        return PreyLife.life(c.distance(x / e, z / e) / c.domainRadius(), EndOverhaulConfig.preyLifeFull(), EndOverhaulConfig.preyLifeHalfStep(),
                EndOverhaulConfig.preyLifeCutoff());
    }

    /**
     * One group of {@code k} near {@code p}, if under its cap and the spot picked is in its biome; the chance roll (scaled
     * by the spot's life) is skipped when {@code roll} is false. Returns those spawned. Public for tests and commands.
     */
    public static List<Mob> trySpawnNear(ServerLevel level, Kind k, ServerPlayer p, boolean roll) {
        List<Mob> out = new ArrayList<>();
        EntityType<? extends Mob> type = k.type.get();
        int range = EndOverhaulConfig.preySpawnRange();
        AABB box = new AABB(p.getX() - range, level.getMinBuildHeight(), p.getZ() - range, p.getX() + range, level.getMaxBuildHeight(), p.getZ() + range);
        int cap = k.cap.getAsInt(), near = level.getEntities(type, box, e -> e.isAlive()).size();
        if (near >= cap) return out;
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2, dist = range / 3.0 + r.nextDouble() * range * 2 / 3.0;
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return out;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (ground <= Math.max(level.getMinBuildHeight(), 0) + 1) return out; // the void or the tear sea: no land
        var here = level.getBiome(new BlockPos(x, ground, z));
        if (!k.livesIn(here)) return out;
        double boost = near == 0 ? io.github.rowena151.endoverhaul.config.MobLifeConfig.firstComerBoost() : 1; // nobody of its kind about: it is not long before some are
        if (roll && r.nextDouble() >= boost * k.chance.getAsDouble() * k.biomeShare(here) * PreyLife.share(Math.max(life(level, x, z), OwnLife.of(level, x, z)), k.wild.getAsDouble())) return out;
        int n = 1 + r.nextInt(Math.max(1, Math.min(k.group.getAsInt(), cap - near)));
        for (int i = 0; i < n; i++) {
            int mx = x + r.nextInt(5) - 2, mz = z + r.nextInt(5) - 2;
            if (!level.isPositionEntityTicking(new BlockPos(mx, 0, mz))) continue;
            int own = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mx, mz);
            if (own <= Math.max(level.getMinBuildHeight(), 0) + 1) continue;
            BlockPos under = new BlockPos(mx, own - 1, mz);
            if (!k.flies && (!level.getFluidState(under).isEmpty() || !level.getBlockState(under).isFaceSturdy(level, under, net.minecraft.core.Direction.UP))) continue;
            if (!k.livesIn(level.getBiome(new BlockPos(mx, own, mz)))) continue;
            Mob m = type.create(level);
            if (m == null) break;
            double y = k.flies ? own + 1 + r.nextDouble() * 3 : own;
            m.moveTo(mx + 0.5, y, mz + 0.5, r.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(m) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(m, level, MobSpawnType.NATURAL)) continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.NATURAL, null);
            if (m.isSpawnCancelled()) continue;
            if (level.addFreshEntity(m)) out.add(m);
        }
        return out;
    }
}
