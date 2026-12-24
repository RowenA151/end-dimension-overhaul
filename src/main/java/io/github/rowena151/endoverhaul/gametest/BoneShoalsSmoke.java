package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.BoneBreath;
import io.github.rowena151.endoverhaul.boneshoals.BoneShoals;
import io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock;
import io.github.rowena151.endoverhaul.boneshoals.MarrowBoneBlock;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boneshoals.KnuckleboneSpawner;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.terrain.DragonBones.Marrow;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** The smoke test's check of the Bone Shoals (2026-12-22): the nearest fallen dragon lies as its maths says, and breathes. */
public final class BoneShoalsSmoke {
    private BoneShoalsSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** The fall nearest the spawn Eyrie, or null within 12 grid cells. */
    @Nullable
    public static Dragonfall.Site nearest(ClusterLattice l) {
        Dragonfall falls = DragonfallSource.falls(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = falls.settings().cell();
        double cx = c0.centerX() * e, cz = c0.centerZ() * e, best = Double.MAX_VALUE;
        int ox = (int) Math.floor(cx / cell), oz = (int) Math.floor(cz / cell);
        Dragonfall.Site found = null;
        for (int r = 0; r <= 12 && (found == null || (r - 1) * (double) cell < Math.sqrt(best)); r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    Dragonfall.Site s = falls.site(ox + dx, oz + dz);
                    if (s == null) continue;
                    double d = (s.x() - cx) * (s.x() - cx) + (s.z() - cz) * (s.z() - cz);
                    if (d < best) {
                        best = d;
                        found = s;
                    }
                }
        return found;
    }

    /** Out of the skeleton's reach every bone stands on the ground or on bone that does. */
    private static int ribEnds(ServerLevel end, DragonBones bones, int x0, int z0, int reach) {
        java.util.Set<BlockPos> bone = new java.util.HashSet<>(), held = new java.util.HashSet<>();
        for (int cx = (x0 - reach) >> 4; cx <= (x0 + reach) >> 4; cx++)
            for (int cz = (z0 - reach) >> 4; cz <= (z0 + reach) >> 4; cz++) {
                if (bones.in(cx, cz)) continue;
                var chunk = end.getChunk(cx, cz, ChunkStatus.FULL, true);
                for (BlockPos p : BlockPos.betweenClosed(cx << 4, DragonBones.BOTTOM, cz << 4, (cx << 4) + 15, -20, (cz << 4) + 15)) if (chunk.getBlockState(p).is(Blocks.BONE_BLOCK)) bone.add(p.immutable());
            }
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>();
        int tall = 0;
        for (BlockPos p : bone) {
            BlockState under = end.getBlockState(p.below());
            if (!under.is(Blocks.BONE_BLOCK) && under.isSolidRender(end, p.below()) && held.add(p)) next.add(p);
            if (bone.contains(p.below(3)) && !bone.contains(p.above())) tall++;
        }
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (bone.contains(p.relative(d)) && held.add(p.relative(d))) next.add(p.relative(d));
        }
        bone.removeAll(held);
        require(bone.isEmpty(), bone.size() + " bones hang in the air by the fallen dragon, one at " + bone.stream().findFirst().orElse(null));
        return tall;
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        Dragonfall falls = DragonfallSource.falls(l);
        if (!falls.settings().enabled()) return;
        Dragonfall.Site site = nearest(l);
        require(site != null, "no fallen dragon within 12 grid cells");
        DragonBones bones = DragonfallSource.bones(l, site);
        int reach = (int) Math.ceil(site.half() + site.reach()), x0 = (int) site.x(), z0 = (int) site.z();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        java.util.Map<String, Integer> others = new java.util.TreeMap<>();
        int want = 0, stand = 0, marrow = 0, plumes = 0, slate = 0, ground = 0;
        java.util.Set<ChunkPos> all = new java.util.LinkedHashSet<>();
        for (int cx = (x0 - reach) >> 4; cx <= (x0 + reach) >> 4; cx++) for (int cz = (z0 - reach) >> 4; cz <= (z0 + reach) >> 4; cz++) if (bones.in(cx, cz)) all.add(new ChunkPos(cx, cz));
        CityLoadSmoke.load(end, all, "the Bone Shoals");
        EndOverhaul.LOGGER.info("SMOKE bone shoals: {} tops of rib ends in the outer ground", ribEnds(end, bones, x0, z0, reach));
        for (int cx = (x0 - reach) >> 4; cx <= (x0 + reach) >> 4; cx++)
            for (int cz = (z0 - reach) >> 4; cz <= (z0 + reach) >> 4; cz++) {
                if (!bones.in(cx, cz)) continue;
                end.getChunk(cx, cz, ChunkStatus.FULL, true);
                for (int x = cx << 4; x < (cx << 4) + 16; x++)
                    for (int z = cz << 4; z < (cz << 4) + 16; z++) {
                        for (int y = DragonBones.BOTTOM; y <= DragonBones.TOP; y++) {
                            BlockState s = end.getBlockState(m.set(x, y, z));
                            byte what = bones.at(x, y, z);
                            if (what != DragonBones.NONE) {
                                want++;
                                boolean isMarrow = (what & DragonBones.MARROW) != 0;
                                if (s.is(BoneShoals.block(what).getBlock())) stand++;
                                if (isMarrow) marrow++;
                            } else if (!s.isAir() && !s.is(ModBoneShoals.BONE_PLUME.get())) {
                                others.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1, Integer::sum);
                            } else if (s.is(ModBoneShoals.BONE_PLUME.get())) {
                                plumes++;
                                require(s.canSurvive(end, m), "a plume with no bone under it at " + m);
                            }
                        }
                        Dragonfall.Column c = DragonfallSource.column(falls, site, x, z);
                        if (site.outside(x + 0.5, z + 0.5) > 0 || !c.rock() || c.hi - c.lo < 3) continue;
                        ground++;
                        BlockState s = end.getBlockState(m.set(x, (int) Math.floor((c.hi + c.lo) / 2), z));
                        if (s.is(ModGround.VOID_SLATE.get()) || s.is(Blocks.BONE_BLOCK) || s.is(ModBoneShoals.MARROW_BONE.get()) || s.is(Blocks.END_STONE)) slate++;
                    }
            }
        require(want > 4000 && stand >= want * 0.995, "only " + stand + " of " + want + " bones stand at " + x0 + " " + z0);
        require(ground > 2000 && slate >= ground * 0.98, "only " + slate + " of " + ground + " columns of the broken ground are there at " + x0 + " " + z0);
        require(plumes > 40, "only " + plumes + " Bone Plumes at " + x0 + " " + z0);
        require(end.getBiome(new BlockPos(x0, (int) falls.settings().top(), z0)).is(UnderBiomes.BONE_KEY), "the fallen dragon's biome is wrong");
        int[] room = bones.room();
        List<int[]> urns = bones.urns(BoneShoals.URNS);
        require(urns.size() == BoneShoals.URNS, "room for only " + urns.size() + " urns in the skull at " + java.util.Arrays.toString(room));
        for (int[] u : urns) {
            BlockPos at = new BlockPos(u[0], u[1], u[2]);
            var loot = EndOverhaul.id(u == urns.get(0) ? "pots/dragonfall_marrow" : "pots/dragonfall");
            require(end.getBlockState(at).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()) && end.getBlockEntity(at) instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null && pot.getLootTable().location().equals(loot)
                    && end.getServer().reloadableRegistries().getLootTable(pot.getLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "no urn in the skull at " + at + ": " + end.getBlockState(at));
        }
        SmokeTest.noOverworldFurniture(end, "the dragon's skull", new BlockPos(room[0] - 14, room[1] - 8, room[2] - 14), new BlockPos(room[0] + 14, room[1] + 10, room[2] + 14));
        double[] mouth = bones.mouth(), way = bones.facing();
        List<Vec3> in = null;
        BlockPos from = null;
        // from the open ground on either side of the jaws
        for (int i = 0; i < 24 && in == null; i++) {
            double side = (i % 2 == 0 ? 1 : -1) * (12 + i % 4 / 2), out = i / 4 * 2 - 2;
            BlockPos p = TourRoute.footing(end, BlockPos.containing(mouth[0] + way[0] * out - way[1] * side, mouth[1] - 4, mouth[2] + way[1] * out + way[0] * side), 3);
            if (p != null) in = TourRoute.find(end, from = p, new BlockPos(room[0], room[1], room[2]), 3.2);
        }
        require(in != null, "nobody can walk from " + from + " beside the jaws up to the urns in the skull at " + java.util.Arrays.toString(room));

        Knucklebone crab = null;
        for (int i = 0; i < 40 && crab == null; i++) crab = KnuckleboneSpawner.trySpawn(end, l, site, new BlockPos(x0, 0, z0));
        require(crab != null, "no Knucklebone finds room among the bones at " + x0 + " " + z0);
        require(end.noCollision(crab) && !end.getBlockState(crab.blockPosition().below()).isAir(), "a Knucklebone turned up in the air or in the ground at " + crab.blockPosition());
        crab.discard();

        int travel = BoneShoalsConfig.travelTicks(), glow = BoneShoalsConfig.glowTicks();
        BoneBreath.runForTests(end, bones, 0, Math.min(travel, glow) / 2);
        int[] half = count(end, bones);
        // how much lies in the half the light has gone through depends on how the dragon fell; what matters is that all of it, and nothing else, answered
        double gone = Math.min(travel, glow) / 2 / (double) travel;
        long reached = bones.allMarrow().stream().filter(b -> b.when() < gone).count();
        require(reached > marrow / 10 && reached < marrow, "half way through the breath the light has passed " + reached + " of " + marrow + " marrow");
        int wrong = 0;
        for (Marrow b : bones.allMarrow()) {
            BlockState st = end.getBlockState(new BlockPos(b.x(), b.y(), b.z()));
            if (!st.is(ModBoneShoals.MARROW_BONE.get()) || st.getValue(MarrowBoneBlock.MARROW) != MarrowBoneBlock.DIM != b.when() < gone) wrong++;
        }
        require(wrong <= marrow * 0.02 + 1, wrong + " of " + marrow + " marrow are not as the light left them half way through the breath (" + half[1] + " lit, " + half[2] + " full, " + half[0] + " dim, " + reached + " passed)");
        BoneBreath.runForTests(end, bones, Math.min(travel, glow) / 2, travel + glow + 1);
        int[] after = count(end, bones);
        require(after[1] == 0, after[1] + " marrow still lit after the breath has gone");
        require(after[2] > 0 && after[2] <= 2 * BoneShoalsConfig.fullMost(), after[2] + " marrow left full by one breath");
        var lungs = bones.lungs();
        require(lungs.size() >= 4, "only " + lungs.size() + " Breath Bones in the dragon at " + x0 + " " + z0);
        int open = 0;
        for (DragonBones.Lung b : lungs) {
            BlockPos p = new BlockPos(b.x(), b.y(), b.z());
            require(end.getBlockState(p).is(ModBoneShoals.BREATH_BONE.get()) && !end.getBlockState(p).getValue(BreathBoneBlock.BREATHING), "no Breath Bone at rest at " + p + " but " + end.getBlockState(p));
            if (!end.getBlockState(p.above()).isCollisionShapeFullBlock(end, p.above())) open++;
        }
        require(open >= lungs.size() - 1, "only " + open + " of " + lungs.size() + " Breath Bones lie open");
        // take them all and it never breathes again; put one back and it does, weaker
        for (DragonBones.Lung b : lungs) end.removeBlock(new BlockPos(b.x(), b.y(), b.z()), false);
        BoneBreath.runForTests(end, bones, 0, Math.min(travel, glow) / 2);
        require(count(end, bones)[1] == 0, "a dragon with no Breath Bone left still breathes");
        BlockPos back = new BlockPos(lungs.get(0).x(), lungs.get(0).y(), lungs.get(0).z());
        end.setBlockAndUpdate(back, ModBoneShoals.BREATH_BONE.get().defaultBlockState());
        BoneBreath.runForTests(end, bones, 0, Math.min(travel, glow) / 2);
        require(count(end, bones)[1] > 0, "with a Breath Bone put back it does not breathe");
        BoneBreath.runForTests(end, bones, Math.min(travel, glow) / 2, travel + glow + 1);
        for (DragonBones.Lung b : lungs) end.setBlockAndUpdate(new BlockPos(b.x(), b.y(), b.z()), ModBoneShoals.BREATH_BONE.get().defaultBlockState());
        EndOverhaul.LOGGER.info("SMOKE Breath Bones at {}", lungs);
        EndOverhaul.LOGGER.info("SMOKE round the fallen dragon: {}", others);
        EndOverhaul.LOGGER.info("SMOKE fallen dragon at {} {} ({} bones, {} marrow, {} full after a breath, {} plumes, chest {})", x0, z0, want, marrow, after[2], plumes, java.util.Arrays.toString(room));
    }

    /** How much of its marrow is dim, lit and full. */
    private static int[] count(ServerLevel end, DragonBones bones) {
        int[] n = new int[3];
        for (Marrow m : bones.allMarrow()) {
            BlockState s = end.getBlockState(new BlockPos(m.x(), m.y(), m.z()));
            if (s.is(ModBoneShoals.MARROW_BONE.get())) n[s.getValue(MarrowBoneBlock.MARROW)]++;
        }
        return n;
    }
}
