package io.github.rowena151.endoverhaul.onlooker;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Onlookers are common in the Wastes (docs/19): most of the time one is within about 128 blocks of a player there,
 * high up, up to {@code onlooker.cap} near one player; in the deep Wastes they drift in twos and threes, up to
 * {@code deepCap}, and so they do low over the sculk of the Hushed Shoals. Some come full of XP, on their way to a
 * well ({@code onlooker.carrierChance}). Never inside a living domain, never near a First well, never over a Chorus Grove or a First
 * Margin.
 */
public final class OnlookerSpawner {
    private OnlookerSpawner() {}

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, EndOverhaul.id(path));
    }

    /** The deep Wastes' biome. */
    static final ResourceKey<Biome> DEEP = key("void_kelp_forest");
    /** The Wastes and everything laid over them: the open End past the domains, away from the First's lands. */
    private static final List<ResourceKey<Biome>> WASTES = List.of(key("end_wastes"), key("obsidian_wastes"), key("duskcap_forest"), key("inverted_shelf"),
            key("ribbons"), key("crystal_shelf"), DEEP);

    public static boolean wastes(Holder<Biome> b) {
        for (var k : WASTES) if (b.is(k)) return true;
        return false;
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int every = Math.max(1, OnlookerConfig.spawnInterval());
        if (level.getGameTime() % every != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : List.copyOf(level.players()))
            if (!p.isSpectator() && level.random.nextDouble() < OnlookerConfig.spawnChance()) trySpawnNear(level, p);
    }

    /**
     * Onlookers drifting in near {@code p}, if there is room under the cap and the spot fits: one in the Wastes, two
     * or three together in the deep Wastes. Returns those spawned (empty if none). Public for tests.
     */
    public static List<Onlooker> trySpawnNear(ServerLevel level, ServerPlayer p) {
        List<Onlooker> out = new ArrayList<>();
        int range = OnlookerConfig.spawnRange();
        AABB box = new AABB(p.getX() - range, level.getMinBuildHeight(), p.getZ() - range, p.getX() + range, level.getMaxBuildHeight(), p.getZ() + range);
        int near = level.getEntitiesOfClass(Onlooker.class, box, o -> o.skyHome() == null).size();
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2;
        int lo = OnlookerConfig.spawnMin(), hi = OnlookerConfig.spawnMax();
        double dist = lo + r.nextDouble() * (hi - lo);
        int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
        BlockPos col = new BlockPos(x, Mth.floor(p.getY()), z);
        if (!level.isPositionEntityTicking(col)) return out;
        boolean shoals = Onlooker.shoals(level, p.blockPosition()), deep = shoals || level.getBiome(col).is(DEEP);
        int cap = deep ? OnlookerConfig.deepCap() : OnlookerConfig.cap();
        if (near >= cap) return out;
        int group = deep ? OnlookerConfig.deepGroupMin() + r.nextInt(OnlookerConfig.deepGroupMax() - OnlookerConfig.deepGroupMin() + 1) : 1;
        group = Math.min(group, cap - near);
        double y = shoals ? p.getY() + 4 + r.nextInt(12) : Onlooker.cruiseY(level, x, z, p.getY() + 16, r.nextDouble());
        for (int i = 0; i < group; i++) {
            Onlooker o = spawnAt(level, x + r.nextInt(13) - 6, y + r.nextInt(7) - 3, z + r.nextInt(13) - 6);
            if (o == null) continue;
            if (!shoals && r.nextDouble() < OnlookerConfig.carrierChance()) o.setStray(OnlookerConfig.fullXp());
            out.add(o);
        }
        return out;
    }

    /** One Onlooker at (x, y, z) if the spot fits its habitat; null if not. Public for tests. */
    @Nullable
    public static Onlooker spawnAt(ServerLevel level, double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y, z);
        if (!fits(level, at)) return null;
        Onlooker o = ModOnlookers.ONLOOKER.get().create(level);
        if (o == null) return null;
        o.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360F, 0);
        if (!level.noCollision(o) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(o, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(o, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (o.isSpawnCancelled()) return null;
        return level.addFreshEntity(o) ? o : null;
    }

    /** The Wastes (any of their biomes), outside every living domain, far from every First well's well. */
    public static boolean fits(ServerLevel level, BlockPos at) {
        if (level.isLoaded(at) && Onlooker.shoals(level, at)) return true; // under everything, whatever lives above
        if (!level.isLoaded(at) || !wastes(level.getBiome(at))) return false;
        if (Domains.isActive(level, at.getX(), at.getZ())) return false;
        int d = OnlookerConfig.wellDistance();
        return d <= 0 || BottledVoidMoteItem.nearestWell(level, at, d).isEmpty();
    }
}
