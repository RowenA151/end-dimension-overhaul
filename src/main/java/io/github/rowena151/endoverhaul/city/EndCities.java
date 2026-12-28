package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.moth.MothCocoonBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/**
 * Vanilla End Cities in two states (docs/10): one structure, the domain registry picking the state when a piece is
 * placed. A Domain City is built as vanilla builds it, dressed in amethyst (purple glass, amethyst pillars). A Decaying City loses tower tops and bridge spans, its
 * purpur crumbles and holes open, its shulkers are gone and its ships keep a damaged elytra at best. Every roll is
 * seeded from the world seed and the position, so a city decays the same way however its chunks are generated.
 * Reads only the seed's lattice and the registry's thread-safe view: safe on any world-gen thread.
 */
public final class EndCities {
    private EndCities() {}

    /** The state of the city whose piece this thread is placing; null for any other structure. */
    public static final ThreadLocal<CityState> CURRENT = new ThreadLocal<>();
    /** The state of the city whose pieces this thread is laying out (structure starts). */
    public static final ThreadLocal<CityState> LAYING_OUT = new ThreadLocal<>();
    /** The Overworld's game time as of the last server tick, for world-gen threads (structure starts carry no level). */
    private static volatile long gameTime;

    public static long gameTime() {
        return gameTime;
    }

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e) ->
                gameTime = e.getServer().overworld().getGameTime());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Load e) -> {
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel l && l.dimension() == net.minecraft.world.level.Level.OVERWORLD)
                gameTime = l.getGameTime();
        });
    }

    /**
     * Whether an End City may start at End (x, z): never within {@code cities.eyrieClearance} End blocks of its
     * cluster's centre (so never on an Eyrie; the rest of the domain is theirs, and so are the Wastes beyond), and never within {@code cities.satelliteClearance} End blocks of a satellite's or a wild nest's island.
     */
    public static boolean allowedAt(long seed, double x, double z) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        double lx = x / e, lz = z / e;
        Cluster c = l.nearestCluster(lx, lz);
        if (c.distance(lx, lz) * e < EndOverhaulConfig.cityEyrieClearance()) return false;
        double clear = (EndOverhaulConfig.satelliteIslandRadius() + EndOverhaulConfig.citySatelliteClearance()) / e;
        for (var s : c.satellites())
            if (Math.hypot(s.x() - lx, s.z() - lz) < clear) return false;
        for (var nest : l.domainsAround(lx, lz))
            if (nest.isWild() && nest.distance(lx, lz) < clear) return false;
        return true;
    }

    private static final String TAG = "endoverhaul_city";

    public static CityState read(net.minecraft.nbt.CompoundTag tag) {
        if (!tag.contains(TAG)) return null;
        try {
            return CityState.valueOf(tag.getString(TAG));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public static void write(net.minecraft.nbt.CompoundTag tag, CityState state) {
        if (state != null) tag.putString(TAG, state.name());
    }

    /**
     * The state a piece is placed in: the one stamped when its city was laid out; for a piece from before this mod
     * version, decided now from the start's position and stamped. Only End cities change: elsewhere (a command
     * placing one in the Overworld, say) a city is left as vanilla builds it.
     */
    public static CityState placing(CityPiece piece, WorldGenLevel level, BlockPos startAnchor) {
        if (level.getLevel().dimension() != net.minecraft.world.level.Level.END) return null;
        CityState s = piece.endoverhaul$cityState();
        if (s == null) {
            s = stateAt(level, startAnchor);
            piece.endoverhaul$setCityState(s);
        }
        return s;
    }

    /** The state a city generating at End (x, z) takes, given the level's current game time. */
    public static CityState stateAt(long seed, double x, double z, long gameTime) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        double lx = x / e, lz = z / e;
        Cluster c = l.nearestCluster(lx, lz);
        boolean near = c.distance(lx, lz) <= c.domainRadius() * EndOverhaulConfig.cityDomainEdge();
        if (!near) return CityState.DECAYING;
        DomainRegistry.Entry entry = DomainRegistry.viewOf(c.cell());
        if (entry != null && entry.state() == DomainState.ABANDONED) return CityState.DECAYING; // fully decayed
        boolean cleared = entry != null && entry.state() != DomainState.ACTIVE;
        long since = cleared ? gameTime - entry.stateSince() : 0;
        return CityState.choose(true, cleared, since, EndOverhaulConfig.cityDecayDays() * 24000L);
    }

    /** {@link #domainKey}'s answer for a city out in the Wastes, which no dragon's death decays. */
    public static final long NO_DOMAIN = Long.MIN_VALUE;

    /**
     * The registry key of the domain whose dragon's death decays a city at End (x, z), as {@link #stateAt} decides it
     * (the nearest cluster, within its radius times {@code cities.domainEdge}); {@link #NO_DOMAIN} in the Wastes.
     * Pure lattice maths.
     */
    public static long domainKey(long seed, double x, double z) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        double lx = x / e, lz = z / e;
        Cluster c = l.nearestCluster(lx, lz);
        return c.distance(lx, lz) <= c.domainRadius() * EndOverhaulConfig.cityDomainEdge() ? c.cell().key() : NO_DOMAIN;
    }

    /** Chunks from its start in which world gen builds a structure ({@code ChunkGenerator.createReferences}). */
    private static final int REACH = 8;

    /** Whether every one of {@code pieces}, of a structure that starts in {@code start}, will be built whole. */
    public static boolean withinReach(net.minecraft.world.level.ChunkPos start, java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces) {
        for (var p : pieces) {
            var b = p.getBoundingBox();
            if (b.minX() >> 4 < start.x - REACH || b.maxX() >> 4 > start.x + REACH || b.minZ() >> 4 < start.z - REACH || b.maxZ() >> 4 > start.z + REACH) return false;
        }
        return true;
    }

    /** The registry key of the domain nearest End (x, z), however far: for a city already known to belong to one. Pure lattice maths. */
    public static long nearestKey(long seed, double x, double z) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        return l.nearestCluster(x / e, z / e).cell().key();
    }

    public static CityState stateAt(WorldGenLevel level, BlockPos pos) {
        return stateAt(level.getSeed(), pos.getX(), pos.getZ(), level.getLevelData().getGameTime());
    }

    /** Whether a decaying city leaves out this whole piece (a tower's top, a span of bridge). */
    public static boolean dropsPiece(String template, long seed, BlockPos at) {
        double chance = switch (template) {
            case "tower_top", "fat_tower_top", "hall" -> EndOverhaulConfig.cityTopsLost();
            case "bridge_piece" -> EndOverhaulConfig.cityBridgeGaps();
            default -> 0;
        };
        return chance > 0 && CityState.roll(seed, at.getX(), at.getY(), at.getZ(), 1) < chance;
    }

    /** The settings a Domain City's piece is placed with: no decay, only the block swaps (ender chest to Ender Relay). */
    public static StructurePlaceSettings intact(StructurePlaceSettings vanilla, long seed) {
        StructurePlaceSettings s = vanilla.copy();
        s.addProcessor(new CityDecayProcessor(seed, 0f, 0f, 0f, 0f, 0f, 0f, true));
        return s;
    }

    /** The city base (the start's lowest block) of the city whose piece this thread is placing. */
    public static final ThreadLocal<Integer> BASE_Y = new ThreadLocal<>();

    /**
     * The settings a decaying piece is placed with: the vanilla ones plus age (docs/10; {@link CityRuin}): crumbling
     * and breaches, towers broken off in the ruined quarters, sagging, heaps and overgrowth. A ship is wreck: harder
     * worn, never collapsed with the towers (it flies apart from them), never grown over.
     */
    public static StructurePlaceSettings decaying(StructurePlaceSettings vanilla, String template, long seed, int baseY) {
        return decaying(vanilla, template, seed, baseY, CityPiece.NO_CUT, false);
    }

    /**
     * As {@link #decaying(StructurePlaceSettings, String, long, int)}, for a piece of a tower whose top leans or fell from
     * {@code leanCut} up. A {@code sound} piece ({@link CityTops}) never breaks off; a tower or bridge on the way to the altar
     * crumbles and is overgrown, but no hole opens in it and nothing that fell lies in the way, so the way holds.
     */
    public static StructurePlaceSettings decaying(StructurePlaceSettings vanilla, String template, long seed, int baseY, int leanCut, boolean sound) {
        boolean ship = "ship".equals(template), narrow = sound && CityTops.narrow(template);
        StructurePlaceSettings s = vanilla.copy();
        double scale = ship ? EndOverhaulConfig.cityShipDecay() : 1.0;
        var ruin = new CityDecayProcessor.Ruin(baseY, ship || sound ? 0f : (float) EndOverhaulConfig.cityCollapse(), narrow ? 0f : (float) EndOverhaulConfig.citySag(),
                sound ? 0f : (float) EndOverhaulConfig.cityDebris(), ship ? 0f : (float) EndOverhaulConfig.cityOvergrowth(), leanCut);
        s.addProcessor(new CityDecayProcessor(seed, (float) Math.min(1, EndOverhaulConfig.cityCrumble() * scale),
                narrow ? 0f : (float) Math.min(1, EndOverhaulConfig.cityHoles() * scale), (float) EndOverhaulConfig.cityTrimHoles(),
                (float) EndOverhaulConfig.cityLightsLost(), ship ? 0f : (float) EndOverhaulConfig.cityRubble(),
                "base_floor".equals(template) ? (float) EndOverhaulConfig.cityTearPools() : 0f, false,
                ship ? 0f : (float) EndOverhaulConfig.cityFirstGrowth(), ruin)); // a crashed ship is wreck, not a place the First build
        return s;
    }

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> DOMAIN_VAULT_LOOT =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("vault/end_city"));

    /**
     * A city chest becomes a vault (docs/10, no screens in the End). A Domain City's is a Guarded Vault, chained shut
     * while the city's shulkers around it live; clear them and it opens by hand. A Decaying City's is a Cracked Vault: its lock is broken and
     * it opens by hand, once per player, with leaner loot.
     */
    public static void vault(ServerLevelAccessor level, BlockPos chest, CityState state, net.minecraft.world.level.levelgen.structure.BoundingBox box) {
        vault(level, chest, state, box, false);
    }

    /** The chest marker in the fat tower's top room (local to the fat_tower_top template) whose chest is the city's top vault. */
    public static final BlockPos TOP_VAULT_MARKER = new BlockPos(3, 2, 11);

    /**
     * Whether the chest under the data marker at {@code marker} is the city's top vault: the first chest of the top room
     * of the fat tower, the tallest tower a city has (a city has at most one).
     */
    public static boolean topVault(String template, BlockPos marker, BlockPos templatePos, StructurePlaceSettings settings) {
        return EndOverhaulConfig.cityTopVault() && "fat_tower_top".equals(template)
                && marker.equals(templatePos.offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.calculateRelativePosition(settings, TOP_VAULT_MARKER)));
    }

    /** As {@link #vault(ServerLevelAccessor, BlockPos, CityState, net.minecraft.world.level.levelgen.structure.BoundingBox)}; {@code top} makes a Domain City's the top vault. */
    public static void vault(ServerLevelAccessor level, BlockPos chest, CityState state, net.minecraft.world.level.levelgen.structure.BoundingBox box, boolean top) {
        if (!box.isInside(chest)) return;
        var old = level.getBlockState(chest);
        // Any chest block: Quark's variant chests swap a city's chests for purpur ones before this runs. A replacement
        // that is not a chest at all (another mod's own) is left alone.
        if (!(old.getBlock() instanceof net.minecraft.world.level.block.ChestBlock)) return;
        Direction facing = old.hasProperty(net.minecraft.world.level.block.ChestBlock.FACING)
                ? old.getValue(net.minecraft.world.level.block.ChestBlock.FACING) : Direction.NORTH;
        // Clear the chest's block entity first: a chunk still generating keeps it otherwise, under the new block.
        level.getChunk(chest).removeBlockEntity(chest);
        level.setBlock(chest, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        if (state == CityState.DOMAIN) {
            var vault = top ? io.github.rowena151.endoverhaul.registry.ModEnchanting.TOP_VAULT.get() : io.github.rowena151.endoverhaul.registry.ModEnchanting.GUARDED_VAULT.get();
            level.setBlock(chest, vault.defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, facing), 2);
            // The top vault's keeper: a First the city set rigid (docs/19).
            if (top && EndOverhaulConfig.custodianEnabled()) io.github.rowena151.endoverhaul.custodian.Custodian.placeAtVault(level, chest, facing, box);
        } else {
            level.setBlock(chest, io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, facing), 2);
        }
    }

    /**
     * A decaying city's data markers: its shulkers have cracked shells, and about half have already shed into Shellless
     * Shulkers (Rowen: decaying cities should still have shulkers, with cracked shells or none); a ship's elytra
     * survives only sometimes, and damaged. Returns
     * true when it handled the marker (vanilla's handling is skipped). Chests are handled by {@link #vault}.
     */
    public static boolean decayingMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random,
            net.minecraft.world.level.levelgen.structure.BoundingBox box, StructurePlaceSettings settings) {
        long seed = level instanceof WorldGenLevel w ? w.getSeed() : 0;
        if (name.startsWith("Sentry")) {
            if (!box.isInside(pos)) return true;
            // A Shellless one walks, so only where the floor under it held (decay opens holes); a shelled one clings anywhere.
            boolean floor = level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
            boolean shed = floor && CityState.roll(seed, pos.getX(), pos.getY(), pos.getZ(), 11) < EndOverhaulConfig.decayingCityShellless();
            net.minecraft.world.entity.Mob mob;
            if (shed) {
                mob = io.github.rowena151.endoverhaul.registry.ModShellless.SHELLLESS.get().create(level.getLevel());
            } else {
                var shulker = net.minecraft.world.entity.EntityType.SHULKER.create(level.getLevel());
                if (shulker != null) io.github.rowena151.endoverhaul.shellless.CrackedShells.crack(shulker);
                mob = shulker;
            }
            if (mob == null) return true;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            mob.setPersistenceRequired(); // a city's creature, like vanilla's shulkers
            level.addFreshEntity(mob);
            return true;
        }
        if (!name.startsWith("Elytra")) return false;
        if (CityState.roll(seed, pos.getX(), pos.getY(), pos.getZ(), 2) < EndOverhaulConfig.cityElytraChance()) wings(pos, level, box, settings, true);
        return true;
    }

    /**
     * A ship's wings: an open Moth Cocoon on the wall where vanilla hangs its item frame (Rowen 2026-12-22: "remove elytra
     * from a frame and have it just be placed"). The First of the cities grew them so. {@code worn}: a wreck's, damaged.
     */
    public static void wings(BlockPos pos, ServerLevelAccessor level, net.minecraft.world.level.levelgen.structure.BoundingBox box, StructurePlaceSettings settings, boolean worn) {
        if (!box.isInside(pos) || !net.minecraft.world.level.Level.isInSpawnableBounds(pos)) return;
        Direction facing = settings.getRotation().rotate(Direction.SOUTH);
        // The wall it hangs on may have fallen away: patch it, or the cocoon would drop its elytra as a loose item.
        BlockPos wall = pos.relative(facing.getOpposite());
        if (!level.getBlockState(wall).isFaceSturdy(level, wall, facing))
            level.setBlock(wall, io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR.get().defaultBlockState(), 2);
        level.setBlock(pos, io.github.rowena151.endoverhaul.registry.ModUnder.MOTH_COCOON.get().defaultBlockState().setValue(MothCocoonBlock.FACING, facing)
                .setValue(MothCocoonBlock.STAGE, MothCocoonBlock.OPEN).setValue(MothCocoonBlock.WORN, worn), 2);
    }

    /**
     * The city's Brewers (bestiary sphere 2): each brewing stand becomes a Brewer's cage. A Domain City's is whole with
     * its Brewer inside; a Decaying City's is broken open and its Brewer, feral, has wandered off it.
     */
    public static void brewers(WorldGenLevel level, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template, BlockPos templatePos, StructurePlaceSettings settings, CityState state) {
        var box = settings.getBoundingBox();
        for (var info : template.filterBlocks(templatePos, settings, net.minecraft.world.level.block.Blocks.BREWING_STAND)) {
            BlockPos at = info.pos();
            if (box != null && !box.isInside(at)) continue;
            if (!level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.BREWING_STAND)) continue; // decayed away, or another mod's
            level.getChunk(at).removeBlockEntity(at);
            boolean broken = state == CityState.DECAYING;
            level.setBlock(at, io.github.rowena151.endoverhaul.registry.ModBrewer.BREWER_CAGE.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.brewer.BrewerCageBlock.BROKEN, broken), 2);
            brewer(level, at, broken);
        }
    }

    /** The Brewer of the cage at {@code at}: in it, or of a {@code broken} one, feral. */
    static void brewer(WorldGenLevel level, BlockPos at, boolean broken) {
        var b = io.github.rowena151.endoverhaul.registry.ModBrewer.END_BREWER.get().create(level.getLevel());
        if (b == null) return;
        b.moveTo(at.getX() + 0.5, at.getY() + 2 / 16.0, at.getZ() + 0.5, (float) (CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), 4) * 360), 0);
        if (broken) b.makeWild(net.minecraft.util.RandomSource.create(at.asLong() ^ level.getSeed()));
        if (broken && CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), 14) < io.github.rowena151.endoverhaul.config.OverfullConfig.wildChance()) b.overfillLater();
        b.setPersistenceRequired();
        level.addFreshEntity(b);
    }

    /**
     * Sometimes a spent Void Altar beside a city room's vault (an End City room as a point of interest for Overcharge):
     * on the first open floor spot next to it, never in front of it, rolled from the seed. A Domain City's charges at
     * full strength.
     */
    public static void roomAltar(ServerLevelAccessor level, BlockPos vault, net.minecraft.world.level.levelgen.structure.BoundingBox box, CityState state) {
        if (state == null || !box.isInside(vault)) return;
        long seed = level instanceof WorldGenLevel w ? w.getSeed() : level.getLevel().getSeed();
        if (CityState.roll(seed, vault.getX(), vault.getY(), vault.getZ(), 5) >= EndOverhaulConfig.cityOverchargeAltarChance()) return;
        var v = level.getBlockState(vault);
        if (!v.hasProperty(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING)) return; // no vault went in
        Direction front = v.getValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (d == front) continue;
            BlockPos at = vault.relative(d);
            if (!box.isInside(at)) continue;
            if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) continue;
            if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) continue;
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level, at, state == CityState.DOMAIN);
            return;
        }
    }
}
