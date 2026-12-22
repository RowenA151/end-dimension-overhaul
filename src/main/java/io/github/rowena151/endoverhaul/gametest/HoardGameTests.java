package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.hoard.HoardSteeping;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Hoard Crystal: XP only when mined, itself with Silk Touch, Fortune adds XP; made by pouring levels into End Stone. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class HoardGameTests {
    private static ItemStack pick(GameTestHelper h, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> e, int lvl) {
        ItemStack s = new ItemStack(Items.IRON_PICKAXE);
        if (e != null) s.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(e), lvl);
        return s;
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void hoardCrystalDropsOnlyXpAndSilkTouchKeepsIt(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, ModHoard.HOARD_CRYSTAL.get());
        var state = h.getBlockState(at);
        ItemStack plain = pick(h, null, 0), silk = pick(h, Enchantments.SILK_TOUCH, 1), fortune = pick(h, Enchantments.FORTUNE, 3);
        h.assertTrue(Block.getDrops(state, level, abs, null, null, plain).isEmpty(), "plain pickaxe dropped items");
        var silkDrops = Block.getDrops(state, level, abs, null, null, silk);
        h.assertTrue(silkDrops.size() == 1 && silkDrops.get(0).is(ModHoard.HOARD_CRYSTAL_ITEM.get()), "Silk Touch dropped " + silkDrops);
                int lo = EndOverhaulConfig.hoardCrystalXpMin(), hi = EndOverhaulConfig.hoardCrystalXpMax(), per = EndOverhaulConfig.hoardCrystalFortuneXp();
        for (int i = 0; i < 20; i++) {
            int xp = EnchantmentHelper.processBlockExperience(level, plain, state.getExpDrop(level, abs, null, null, plain));
            h.assertTrue(xp >= lo && xp <= hi, "plain XP " + xp);
            int fx = EnchantmentHelper.processBlockExperience(level, fortune, state.getExpDrop(level, abs, null, null, fortune));
            h.assertTrue(fx >= lo + 3 * per && fx <= hi + 3 * per, "Fortune III XP " + fx);
            int sx = EnchantmentHelper.processBlockExperience(level, silk, state.getExpDrop(level, abs, null, null, silk));
            h.assertTrue(sx == 0, "Silk Touch XP " + sx);
        }
        // however much Fortune, mining one never gives back more than pouring one costs
        int most = io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.xpFor(level.getRandom(), 255);
        h.assertTrue(most <= EndOverhaulConfig.hoardCrystalSteepXp(), "mined for " + most + ", more than it costs to make");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void pouringLevelsIntoEndStoneSetsItIntoACrystal(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, Blocks.END_STONE);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        // with no levels, nothing happens
        h.assertFalse(HoardSteeping.pour(level, abs, player), "poured with no levels");
        h.assertBlockPresent(Blocks.END_STONE, at);
        player.giveExperienceLevels(30);
        player.giveExperiencePoints(5); // part of a bar too: nothing of it may be lost
        int before = HoardSteeping.totalPoints(player);
        h.assertTrue(HoardSteeping.pour(level, abs, player), "first pour");
        h.assertBlockPresent(ModHoard.STEEPED_END_STONE.get(), at);
        h.assertTrue(player.experienceLevel == 29, "took one level: " + player.experienceLevel);
        int held = ((SteepedEndStoneBlockEntity) level.getBlockEntity(abs)).points();
        h.assertTrue(held > 0 && held < EndOverhaulConfig.hoardCrystalSteepXp(), "held " + held);
        int pours = 1;
        while (level.getBlockState(abs).is(ModHoard.STEEPED_END_STONE.get()) && pours < 40) {
            HoardSteeping.pour(level, abs, player);
            pours++;
        }
        h.assertBlockPresent(ModHoard.HOARD_CRYSTAL.get(), at);
        int spent = before - HoardSteeping.totalPoints(player);
        int need = EndOverhaulConfig.hoardCrystalSteepXp();
        // the cost and no more: the last level's overflow came back (give or take rounding of the XP bar)
        h.assertTrue(Math.abs(spent - need) <= 1, "spent " + spent + " for " + need);
        // no orbs left behind by the stone that set
        h.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3)).isEmpty(), "orbs spilled when it set");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void breakingSteepedStoneGivesBackWhatItHolds(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, ModHoard.STEEPED_END_STONE.get().defaultBlockState().setValue(SteepedEndStoneBlock.STAGE, 2));
        ((SteepedEndStoneBlockEntity) level.getBlockEntity(abs)).setPoints(70);
        var drops = Block.getDrops(h.getBlockState(at), level, abs, level.getBlockEntity(abs), null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(io.github.rowena151.endoverhaul.registry.ModEndStone.END_COBBLESTONE.asItem()), "dropped " + drops);
        level.destroyBlock(abs, false);
        int orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3)).stream().mapToInt(HoardGameTests::worth).sum();
        h.assertTrue(orbs == 70, "gave back " + orbs);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void aCreativePourSetsTheStoneAndStoresNothing(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, Blocks.END_STONE);
        var player = h.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        h.assertTrue(HoardSteeping.pour(level, abs, player), "creative pour");
        h.assertBlockPresent(ModHoard.HOARD_CRYSTAL.get(), at);
        h.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3)).isEmpty(), "creative pour made orbs");
        h.succeed();
    }

    /** An orb's whole worth: award() can fold equal orbs into one with a count, which getValue doesn't show. */
    private static int worth(ExperienceOrb orb) {
        var tag = new net.minecraft.nbt.CompoundTag();
        orb.addAdditionalSaveData(tag);
        return orb.getValue() * Math.max(1, tag.getInt("Count"));
    }
}
