package io.github.rowena151.endoverhaul.skylayer;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModSky;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The sky's islands (docs/22): every crag, ring, brood rock and islet ({@link SkyLayout#shapesNear}) that reaches this
 * chunk, filled from pure shape maths inside this chunk only. Placed last (top layer step), so no earlier feature's
 * heightmap ever sees the sky; reads the seed and the lattice, never a level's live state (C2ME safe). A chunk with
 * nothing in its sky costs a few hash lookups.
 */
public class SkyLayerFeature extends Feature<NoneFeatureConfiguration> {
    public SkyLayerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static final ResourceKey<LootTable> AERIE_URN = loot("pots/elder_aerie"), MOORING_URN = loot("pots/slipped_mooring"), STAR_URN = loot("pots/starward_observatory"),
            TOWER_VAULT = loot("chests/torn_tower"), SHIP_VAULT = loot("chests/stranded_ship"), MOULT_URN = loot("pots/moult"), HOARD = loot("vault/trial_halls");

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id(path));
    }

    /** The loot a container of material {@code m} is laid with; null for anything else. */
    private static ResourceKey<LootTable> loot(SkyShapes.Mat m) {
        return switch (m) {
            case URN -> AERIE_URN;
            case RUIN_URN -> MOORING_URN;
            case MOULT_URN -> MOULT_URN;
            case STAR_URN -> STAR_URN;
            default -> null;
        };
    }

    /** Cost counters for the smoke test's report: [chunks, nanos, chunks with a shape, nanos in those, blocks set]. */
    public static final java.util.concurrent.atomic.AtomicLongArray STATS = new java.util.concurrent.atomic.AtomicLongArray(5);

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!SkyConfig.islands()) return false;
        long t0 = System.nanoTime();
        int[] n = {0};
        boolean placed = placeTimed(ctx, n);
        long dt = System.nanoTime() - t0;
        STATS.incrementAndGet(0);
        STATS.addAndGet(1, dt);
        if (n[0] >= 0) {
            STATS.incrementAndGet(2);
            STATS.addAndGet(3, dt);
            STATS.addAndGet(4, n[0]);
        }
        return placed;
    }

    private boolean placeTimed(FeaturePlaceContext<NoneFeatureConfiguration> ctx, int[] n) {
        n[0] = -1;
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        ClusterLattice lattice = EndLattice.forSeed(level.getSeed());
        List<SkyShapes.Shape> shapes = SkyLayout.shapesNear(lattice, SkyConfig.layout(), x0, z0);
        if (shapes.isEmpty()) return false;
        n[0] = 0;
        int top = level.getMaxBuildHeight() - 1, bottom = level.getMinBuildHeight();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean[] any = {false};
        List<BlockPos> chorus = new java.util.ArrayList<>(), crystal = new java.util.ArrayList<>();
        for (SkyShapes.Shape s : shapes)
            s.fill(x0, z0, (x, y, z, m) -> {
                if (y < bottom || y > top || x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) return;
                p.set(x, y, z);
                boolean vine = m == SkyShapes.Mat.VINE || m == SkyShapes.Mat.VINE_RIPE || m == SkyShapes.Mat.VINE_TIP;
                if (vine && !level.isEmptyBlock(p)) return; // a vine never cuts into the island under it
                if (m.living()) {
                    living(level, p, m);
                    return;
                }
                level.setBlock(p, m == SkyShapes.Mat.HOARD ? io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.natural(level.getSeed(), p) : state(m), 2);
                // world gen places a block without its onPlace, which starts an egg's clock: a fresh egg starts it on its first tick
                if (m == SkyShapes.Mat.WYRM_EGG)
                    level.scheduleTick(p.immutable(), io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get(), 0);
                if (m == SkyShapes.Mat.CHORUS || m == SkyShapes.Mat.CHORUS_FLOWER) chorus.add(p.immutable());
                if (m == SkyShapes.Mat.SHELF_CRYSTAL) crystal.add(p.immutable());
                if ((m == SkyShapes.Mat.TRIAL_CORE || m == SkyShapes.Mat.OBSERVATORY_CORE) && level.getBlockEntity(p) instanceof io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity core) {
                    // its themes are its own biome's, whatever a pack does to the biome there
                    core.setGround((m == SkyShapes.Mat.TRIAL_CORE ? SkyLayout.Biome.HIGH_ROOST : SkyLayout.Biome.HALO).id);
                    core.setWild(); // like the other dungeons with no gate home, it pays no Threshold Keys
                }
                if (level.getBlockEntity(p) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity hoard) hoard.setLoot(m.name().startsWith("CITY_VAULT") ? TOWER_VAULT : m.name().startsWith("SHIP_VAULT") ? SHIP_VAULT : HOARD);
                ResourceKey<LootTable> loot = loot(m);
                if (loot != null) net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, ctx.random(), p.immutable(), loot);
                any[0] = true;
                n[0]++;
            });
        // where two islands have grown through each other, a cut stalk goes: foot first, so what stood on it goes too
        for (BlockPos at : chorus) {
            BlockState s = level.getBlockState(at);
            if ((s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER)) && !s.canSurvive(level, at)) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        }
        // a stalk stands inside this chunk whole, so joining its pieces reads no neighbour that is still to be made
        for (BlockPos at : chorus)
            if (level.getBlockState(at).is(Blocks.CHORUS_PLANT))
                level.setBlock(at, net.minecraft.world.level.block.ChorusPlantBlock.getStateWithConnections(level, at, Blocks.CHORUS_PLANT.defaultBlockState()), 2);
        io.github.rowena151.endoverhaul.shelf.CrystalShelfFeature.fit(level, crystal);
        return any[0];
    }

    /** Who still lives in a ruin or a dungeon, on the floor under {@code p}: a shulker clinging to it as in the cities, or one of the First, held or long free. */
    private static void living(WorldGenLevel level, BlockPos p, SkyShapes.Mat m) {
        net.minecraft.server.level.ServerLevel in = level.getLevel();
        net.minecraft.world.entity.Mob who = switch (m) {
            case YOKED -> {
                var k = ModCityFolk.YOKED.get().create(in);
                if (k == null) yield null;
                k.setHome(p);
                k.setDomainKey(EndCities.nearestKey(level.getSeed(), p.getX(), p.getZ())); // the dragon it hauled for: its irons open when that one dies
                yield k;
            }
            case WICK -> { // no dragon keeps it any more: only a hand opens its lamp
                var w = ModCityFolk.WICK.get().create(in);
                if (w != null) w.setHome(p);
                yield w;
            }
            case STILLED, MENDER -> {
                var s = ModCityFolk.STILLED.get().create(in);
                if (s == null) yield null;
                s.setHome(p);
                s.setFree();
                if (m == SkyShapes.Mat.STILLED) s.keepWithin(io.github.rowena151.endoverhaul.config.StilledConfig.watcherRadius());
                yield s;
            }
            default -> {
                var s = net.minecraft.world.entity.EntityType.SHULKER.create(in);
                if (s != null) s.setPersistenceRequired();
                yield s;
            }
        };
        if (who == null) return;
        float turn = m == SkyShapes.Mat.SHULKER ? 0 : (float) (SkyLayout.unit(SkyLayout.hash(level.getSeed(), p.getX(), p.getZ(), p.getY())) * 360);
        who.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, turn, 0);
        level.addFreshEntity(who);
    }

    private static BlockState vault(Direction face) {
        return io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_VAULT.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock.FACING, face);
    }

    private static BlockState head(Direction face) {
        return Blocks.DRAGON_WALL_HEAD.defaultBlockState().setValue(net.minecraft.world.level.block.WallSkullBlock.FACING, face);
    }

    private static BlockState husk(Direction face) {
        return io.github.rowena151.endoverhaul.registry.ModUnder.MOTH_HUSK.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.moth.MothHuskBlock.FACING, face);
    }

    /** A pane that runs along {@code axis}. */
    private static BlockState pane(net.minecraft.world.level.block.Block glass, Direction.Axis axis) {
        boolean x = axis == Direction.Axis.X;
        return glass.defaultBlockState().setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, x).setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, x)
                .setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, !x).setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, !x);
    }

    private static BlockState cracked(Direction face) {
        return io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, face);
    }

    /** The block for each sky material. */
    public static BlockState state(SkyShapes.Mat m) {
        return switch (m) {
            case END_STONE -> Blocks.END_STONE.defaultBlockState();
            case OBSIDIAN -> Blocks.OBSIDIAN.defaultBlockState();
            case VOID_SLATE -> io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get().defaultBlockState();
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICKS.defaultBlockState();
            case BONE -> Blocks.BONE_BLOCK.defaultBlockState();
            case BONE_X -> Blocks.BONE_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X);
            case BONE_Z -> Blocks.BONE_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z);
            case STORMGLASS -> ModSky.STORMGLASS.get().defaultBlockState().setValue(StormglassBlock.NATURAL, true).setValue(StormglassBlock.TIP, false);
            case STORMGLASS_TIP -> ModSky.STORMGLASS.get().defaultBlockState().setValue(StormglassBlock.NATURAL, true);
            case BREATH_MOSS -> io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get().defaultBlockState();
            case BRICK_POST -> Blocks.END_STONE_BRICK_WALL.defaultBlockState();
            case SCALE_PILE -> io.github.rowena151.endoverhaul.registry.ModDragon.SCALE_PILE.get().defaultBlockState();
            case SCALE_HEAP -> io.github.rowena151.endoverhaul.registry.ModDragon.SCALE_PILE.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.dragon.ScalePileBlock.LAYERS, 3);
            case FIXED_STAR -> ModSky.FIXED_STAR.get().defaultBlockState();
            case END_ROD -> Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP);
            case DRIFT_CRYSTAL -> io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true);
            case SCORCHED -> io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get().defaultBlockState();
            case HOARD -> io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get().defaultBlockState();
            case VINE -> io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE_PLANT.get().defaultBlockState();
            case VINE_RIPE -> io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE_PLANT.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES, true);
            case VINE_TIP -> io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE.get().defaultBlockState();
            case SHELF_CRYSTAL -> io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL.get().defaultBlockState();
            case CRYSTAL_CLUSTER_DOWN -> io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_CLUSTER.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, Direction.DOWN);
            case BREATHBLOOM -> io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM.get().defaultBlockState();
            case CHORUS -> Blocks.CHORUS_PLANT.defaultBlockState();
            case CHORUS_FLOWER -> Blocks.CHORUS_FLOWER.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, 5);
            case TEARS -> io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
            case TRIAL_CORE, OBSERVATORY_CORE -> io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_CORE.get().defaultBlockState();
            case TRIAL_VAULT_NORTH -> vault(Direction.NORTH);
            case TRIAL_VAULT_EAST -> vault(Direction.EAST);
            case TRIAL_VAULT_SOUTH -> vault(Direction.SOUTH);
            case TRIAL_VAULT_WEST -> vault(Direction.WEST);
            case URN, RUIN_URN, STAR_URN, MOULT_URN -> io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState();
            case CHAIN -> Blocks.CHAIN.defaultBlockState();
            case SLOUGH -> io.github.rowena151.endoverhaul.registry.ModMoult.DRAGON_SLOUGH.get().defaultBlockState();
            case TATTERS -> io.github.rowena151.endoverhaul.registry.ModMoult.SLOUGH_TATTERS.get().defaultBlockState().setValue(SloughTattersBlock.TIP, false);
            case TATTERS_TIP -> io.github.rowena151.endoverhaul.registry.ModMoult.SLOUGH_TATTERS.get().defaultBlockState();
            case PURPUR -> Blocks.PURPUR_BLOCK.defaultBlockState();
            case CRUMBLED_PURPUR -> io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR.get().defaultBlockState();
            case PURPUR_PILLAR -> Blocks.PURPUR_PILLAR.defaultBlockState();
            case PURPUR_BEAM_X -> Blocks.PURPUR_PILLAR.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X);
            case PURPUR_BEAM_Z -> Blocks.PURPUR_PILLAR.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z);
            case PURPUR_SLAB -> Blocks.PURPUR_SLAB.defaultBlockState();
            case MAGENTA_GLASS -> Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();
            case CRACKED_BRICKS -> io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState();
            case CITY_VAULT_NORTH, SHIP_VAULT_NORTH, CRACKED_VAULT_NORTH -> cracked(Direction.NORTH);
            case CITY_VAULT_EAST, SHIP_VAULT_EAST, CRACKED_VAULT_EAST -> cracked(Direction.EAST);
            case CITY_VAULT_SOUTH, SHIP_VAULT_SOUTH, CRACKED_VAULT_SOUTH -> cracked(Direction.SOUTH);
            case CITY_VAULT_WEST, SHIP_VAULT_WEST, CRACKED_VAULT_WEST -> cracked(Direction.WEST);
            case HEAD_NORTH -> head(Direction.NORTH);
            case HUSK_NORTH -> husk(Direction.NORTH);
            case HEAD_EAST -> head(Direction.EAST);
            case HUSK_EAST -> husk(Direction.EAST);
            case HEAD_SOUTH -> head(Direction.SOUTH);
            case HUSK_SOUTH -> husk(Direction.SOUTH);
            case HEAD_WEST -> head(Direction.WEST);
            case HUSK_WEST -> husk(Direction.WEST);
            case MAGENTA_PANE_X -> pane(Blocks.MAGENTA_STAINED_GLASS_PANE, Direction.Axis.X);
            case MAGENTA_PANE_Z -> pane(Blocks.MAGENTA_STAINED_GLASS_PANE, Direction.Axis.Z);
            case PINK_PANE_X -> pane(Blocks.PINK_STAINED_GLASS_PANE, Direction.Axis.X);
            case PINK_PANE_Z -> pane(Blocks.PINK_STAINED_GLASS_PANE, Direction.Axis.Z);
            case END_COBBLE -> io.github.rowena151.endoverhaul.registry.ModEndStone.END_COBBLESTONE.get().defaultBlockState();
            case CHISELED_BRICKS -> io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState();
            case UPFALL_BEAM -> io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.FACING, Direction.UP)
                    .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.NATURAL, true)
                    .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.SPAN, SkyGreat.BEAM);
            case SCULK -> Blocks.SCULK.defaultBlockState();
            case SHULKER, YOKED, STILLED, WICK, MENDER -> Blocks.AIR.defaultBlockState(); // an entity, not a block: place() adds it
            case SPORE_PUFF -> io.github.rowena151.endoverhaul.registry.ModPatchBiomes.SPORE_PUFF.get().defaultBlockState();
            case WYRM_EGG -> io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.FRESH, true);
        };
    }
}
