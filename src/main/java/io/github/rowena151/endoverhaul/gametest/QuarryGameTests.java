package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryPiece;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure;
import io.github.rowena151.endoverhaul.structure.QuarryLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First's quarries (w4 ticket C): the piece cut into a block of End Stone, its vault and loot, its data. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class QuarryGameTests {
    /**
     * Built into a slab of End Stone: terraces cut down to the floor with obsidian faces and End Stone left on the lip, a
     * haul stair of polished void slate, the Cracked Vault on vault/obsidian_quarry in the bottom face, and one
     * persistent Peeled on the floor.
     */
    private static boolean armInOneChunk(ObsidianQuarryPiece piece, BlockPos o) {
        var post = piece.layout().liftPost();
        int px = Integer.signum(post.x()), pz = Integer.signum(post.z());
        return (o.getX() + post.x()) >> 4 == (o.getX() + post.x() - px * 3) >> 4 && (o.getZ() + post.z()) >> 4 == (o.getZ() + post.z() - pz * 3) >> 4;
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aQuarryIsCutInTerracesWithItsVaultAndGuard(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // The lift post's arm reaches three blocks in, and the piece builds the frame only from the post's own chunk (it
        // finds the post's ground there), so an arm across a chunk line hangs no chains. Where that falls depends on
        // where the test grid puts this test, so the quarry is moved a little to keep its post and arm in one chunk.
        BlockPos o = h.absolutePos(new BlockPos(2, 150, 2));
        for (int k = 0; k < 16 && !armInOneChunk(new ObsidianQuarryPiece(o, 20261214L), o); k++) o = o.offset(1, 0, 1);
        ObsidianQuarryPiece piece = new ObsidianQuarryPiece(o, 20261214L);
        QuarryLayout l = piece.layout();
        BoundingBox b = piece.getBoundingBox();
        int s = l.span() + 1;
        try {
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-s, -l.maxDepth - 6, -s), o.offset(s, 0, s))) level.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2 | 16);
            for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                    ChunkPos cp = new ChunkPos(cx, cz);
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1),
                            new BoundingBox(cp.getMinBlockX(), b.minY(), cp.getMinBlockZ(), cp.getMaxBlockX(), b.maxY(), cp.getMaxBlockZ()), cp, b.getCenter());
                }
            // every terrace is open over a worked floor; faces are cut obsidian, the lip stays End Stone
            int[] open = new int[l.maxDepth + 1];
            int faces = 0, stairs = 0, lip = 0;
            for (int x = -l.span(); x <= l.span(); x++)
                for (int z = -l.span(); z <= l.span(); z++) {
                    int d = l.depth(x, z);
                    if (d > 0) {
                        var fl = level.getBlockState(o.offset(x, -d, z));
                        h.assertTrue(level.getBlockState(o.offset(x, -d + 1, z)).isAir() || !fl.isAir(), "the cut at " + x + "," + z + " is not open");
                        if (level.getBlockState(o.offset(x, -d + 1, z)).isAir() && fl.isSolid()) open[d]++;
                        if (fl.is(ModGround.POLISHED_VOID_SLATE_STAIRS.get())) stairs++;
                    }
                    if (d == 0 && l.depth(x + 1, z) >= l.step) {
                        if (level.getBlockState(o.offset(x, -1, z)).is(Blocks.OBSIDIAN) || level.getBlockState(o.offset(x, -1, z)).is(Blocks.CRYING_OBSIDIAN)) faces++;
                        if (level.getBlockState(o.offset(x, 0, z)).is(Blocks.END_STONE)) lip++;
                    }
                }
            for (int t = 1; t <= l.tiers; t++) h.assertTrue(open[t * l.step] >= 8, "terrace " + t + " has only " + open[t * l.step] + " open columns");
            h.assertTrue(faces >= 4, "the pit's outer faces are not obsidian (" + faces + ")");
            h.assertTrue(lip >= 2, "the rim's End Stone lip is gone");
            h.assertTrue(stairs >= l.maxDepth - 2, "the haul stair has only " + stairs + " steps for a pit " + l.maxDepth + " deep");
            // the lift frame: a standing purpur post on the rim, chains hung from its arm, its fellow fallen
            var post = l.liftPost();
            int pillars = 0, chains = 0;
            for (int y = 1; y <= 6; y++) if (level.getBlockState(o.offset(post.x(), y, post.z())).is(Blocks.PURPUR_PILLAR)) pillars++;
            for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                if (level.getBlockState(q).is(Blocks.CHAIN)) chains++;
            h.assertTrue(pillars >= 3, "the lift post at " + post + " stands " + pillars + " pillars high");
            h.assertTrue(chains >= 3, "only " + chains + " chains in the quarry");
            // Dec 21: a seeded share of quarries keep a dormant Lift Pad under the chains
            int pads = 0;
            for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                if (level.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModLift.LIFT_PAD.get())) pads++;
            h.assertTrue(pads == (piece.hasLiftPad() ? 1 : 0), pads + " Lift Pads in a quarry that should have " + (piece.hasLiftPad() ? 1 : 0));
            BlockPos v = piece.vaultPos();
            h.assertTrue(level.getBlockState(v).is(ModEnchanting.CRACKED_VAULT.get()), "no Cracked Vault at " + v + ": " + level.getBlockState(v));
            h.assertTrue(level.getBlockEntity(v) instanceof CrackedVaultBlockEntity c && c.loot().equals(QuarryConfig.vaultLoot()), "the vault does not roll vault/obsidian_quarry");
            h.assertTrue(level.getBlockState(v.relative(piece.vaultFacing())).isAir() || level.getBlockState(v.relative(piece.vaultFacing())).is(Blocks.END_ROD),
                    "the vault's front is blocked");
            var peeled = level.getEntitiesOfClass(Peeled.class, AABB.of(b).inflate(2));
            h.assertTrue(peeled.size() == 1 && peeled.get(0).isPersistenceRequired(), peeled.size() + " Peeled hold the quarry");
            h.succeed();
        } finally {
            for (Entity e : level.getEntities((Entity) null, AABB.of(b).inflate(3), e -> !(e instanceof Player))) e.discard();
            for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    /** The vault's table pays in cut stone and the First's leavings, with the rare finds turning up over many opens. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theQuarryVaultPaysCutStoneAndFragments(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(QuarryConfig.vaultLoot());
        List<ItemStack> all = new ArrayList<>();
        int opens = 400;
        for (int i = 0; i < opens; i++)
            all.addAll(table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.VAULT)));
        int crying = count(all, Items.CRYING_OBSIDIAN), obsidian = count(all, Items.OBSIDIAN), frags = count(all, io.github.rowena151.endoverhaul.registry.ModFirst.ARCHITECTURAL_FRAGMENT.get());
        h.assertTrue(crying >= opens * 3 && obsidian >= opens * 4 && frags >= opens, "the vault pays too little: " + crying + " crying, " + obsidian + " obsidian, " + frags + " fragments");
        int echo = count(all, Items.ECHO_SHARD);
        h.assertTrue(echo > opens * 0.07 && echo < opens * 0.25, echo + " echo shards in " + opens + " opens");
        h.assertTrue(count(all, ModEnchanting.VOID_ENCHANTMENT_ITEM.get()) > 0, "no Void Enchantment in " + opens + " opens");
        h.succeed();
    }

    private static int count(List<ItemStack> all, net.minecraft.world.item.Item item) {
        return all.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** The structure stands only in the Obsidian Wastes, on its configured spread, and keeps off End Cities. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void quarriesAreRegisteredForTheObsidianWastes(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var structure = access.registryOrThrow(Registries.STRUCTURE).getHolder(ObsidianQuarryStructure.KEY);
        h.assertTrue(structure.isPresent(), "no endoverhaul:obsidian_quarry structure");
        var obsidian = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, EndOverhaul.id("obsidian_wastes")));
        var wastes = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, net.minecraft.resources.ResourceLocation.parse("minecraft:end_highlands")));
        h.assertTrue(structure.get().value().biomes().contains(obsidian), "quarries may not stand in the Obsidian Wastes");
        h.assertTrue(!structure.get().value().biomes().contains(wastes), "quarries may stand outside the Obsidian Wastes");
        var set = access.registryOrThrow(Registries.STRUCTURE_SET).get(EndOverhaul.id("obsidian_quarry"));
        h.assertTrue(set != null && set.placement() instanceof io.github.rowena151.endoverhaul.worldgen.QuarryPlacement p
                && p.spacing() == QuarryConfig.spacing() && p.separation() == QuarryConfig.separation() && p.saltValue() == ObsidianQuarryStructure.SALT,
                "the quarry set's placement is not the configured spread on the shared salt");
        h.succeed();
    }
}
