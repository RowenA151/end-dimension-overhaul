package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.coral.DomainCoralBlock;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CoralGameTests {
    private static BlockPos heart(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), at);
        return at;
    }

    private static void unheart(GameTestHelper h, BlockPos at) {
        HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), at);
    }

    /** A 5x5 End Stone floor at y 0 with living coral in its middle; returns the coral's relative position. */
    private static BlockPos bed(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        BlockPos c = new BlockPos(2, 1, 2);
        h.setBlock(c, ModCoral.DOMAIN_CORAL.get());
        return c;
    }

    private static int count(GameTestHelper h, net.minecraft.world.level.block.Block b) {
        int n = 0;
        for (int x = 0; x < 5; x++) for (int y = 0; y < 4; y++) for (int z = 0; z < 5; z++) if (h.getBlockState(new BlockPos(x, y, z)).is(b)) n++;
        return n;
    }

    private static void use(GameTestHelper h, ServerPlayer p, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false));
    }

    @GameTest(template = "empty5", batch = "coral_breath")
    public static void breathCultivatesFedCoralAndMembraneMakesItSurge(GameTestHelper h) {
        BlockPos heart = heart(h);
        try {
            BlockPos c = bed(h);
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_BREATH));
            use(h, p, c);
            h.assertTrue(count(h, ModCoral.DOMAIN_CORAL.get()) == 2, "a bottle of breath did not grow one coral");
            h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle did not come back");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PHANTOM_MEMBRANE));
            use(h, p, c);
            h.assertTrue(count(h, ModCoral.DOMAIN_CORAL.get()) == 5, "a membrane did not make three coral surge");
            h.assertTrue(p.getMainHandItem().isEmpty(), "the membrane was not used up");
            h.getLevel().getServer().getPlayerList().remove(p);
        } finally {
            unheart(h, heart);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "coral_starved")
    public static void starvedCoralTakesNothingAndBleaches(GameTestHelper h) {
        // No domain and no Heart here: the coral is unfed.
        BlockPos c = bed(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_BREATH));
        use(h, p, c);
        h.assertTrue(count(h, ModCoral.DOMAIN_CORAL.get()) == 1 && p.getMainHandItem().is(Items.DRAGON_BREATH), "starved coral took the breath");
        h.getLevel().getServer().getPlayerList().remove(p);
        BlockPos abs = h.absolutePos(c);
        h.getBlockState(c).randomTick(h.getLevel(), abs, h.getLevel().random);
        h.assertBlockPresent(ModCoral.BLEACHED_DOMAIN_CORAL.get(), c);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "coral_regrow")
    public static void fedCoralSpreadsAndBleachedCoralWakes(GameTestHelper h) {
        BlockPos heart = heart(h);
        try {
            BlockPos c = bed(h);
            h.setBlock(new BlockPos(0, 1, 0), ModCoral.BLEACHED_DOMAIN_CORAL.get());
            BlockPos abs = h.absolutePos(c), dead = h.absolutePos(new BlockPos(0, 1, 0));
            for (int i = 0; i < 3000 && (count(h, ModCoral.DOMAIN_CORAL.get()) < 3 || h.getBlockState(new BlockPos(0, 1, 0)).is(ModCoral.BLEACHED_DOMAIN_CORAL.get())); i++) {
                h.getBlockState(c).randomTick(h.getLevel(), abs, h.getLevel().random);
                var d = h.getLevel().getBlockState(dead);
                if (d.is(ModCoral.BLEACHED_DOMAIN_CORAL.get())) d.randomTick(h.getLevel(), dead, h.getLevel().random);
            }
            h.assertTrue(count(h, ModCoral.DOMAIN_CORAL.get()) >= 3, "fed coral did not spread (or the bleached one did not wake)");
            h.assertBlockPresent(ModCoral.DOMAIN_CORAL.get(), new BlockPos(0, 1, 0));
            h.assertTrue(DomainCoralBlock.delay(0) < DomainCoralBlock.delay(1), "bleaching does not spread outward from the Eyrie");
        } finally {
            unheart(h, heart);
        }
        h.succeed();
    }

    /** Coral Dust wakes bleached coral, fans and wall fans where coral can live, and does nothing elsewhere (audit 2026-12-17). */
    @GameTest(template = "empty5", batch = "coral_dust")
    public static void coralDustWakesBleachedCoralOnlyWhereItCanLive(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        BlockPos coral = new BlockPos(2, 1, 2), fan = new BlockPos(1, 1, 1), wall = new BlockPos(3, 1, 2);
        h.setBlock(coral, ModCoral.BLEACHED_DOMAIN_CORAL.get());
        h.setBlock(fan, ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get());
        h.setBlock(new BlockPos(3, 1, 3), Blocks.END_STONE);
        h.setBlock(wall, ModCoral.BLEACHED_DOMAIN_CORAL_WALL_FAN.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.coral.DomainCoralWallFanBlock.FACING, net.minecraft.core.Direction.NORTH));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModCoral.CORAL_DUST.get(), 8));
        // No domain and no Heart: nothing feeds coral here, so the dust does nothing.
        use(h, p, coral);
        h.assertBlockPresent(ModCoral.BLEACHED_DOMAIN_CORAL.get(), coral);
        h.assertTrue(p.getMainHandItem().getCount() == 8, "dust was spent where coral cannot live");
        BlockPos heart = heart(h);
        try {
            use(h, p, coral);
            use(h, p, fan);
            use(h, p, wall);
            h.assertBlockPresent(ModCoral.DOMAIN_CORAL.get(), coral);
            h.assertBlockPresent(ModCoral.DOMAIN_CORAL_FAN.get(), fan);
            h.assertBlockPresent(ModCoral.DOMAIN_CORAL_WALL_FAN.get(), wall);
            h.assertTrue(h.getBlockState(wall).getValue(io.github.rowena151.endoverhaul.coral.DomainCoralWallFanBlock.FACING) == net.minecraft.core.Direction.NORTH,
                    "the wall fan turned as it woke");
            h.assertTrue(p.getMainHandItem().getCount() == 5, "each wake should spend one dust: " + p.getMainHandItem().getCount() + " left");
            // Living coral takes no dust.
            use(h, p, coral);
            h.assertTrue(p.getMainHandItem().getCount() == 5, "living coral took dust");
        } finally {
            unheart(h, heart);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "coral_brew")
    public static void coralDustStretchesATripleAscent(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        ItemStack triple = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, io.github.rowena151.endoverhaul.registry.ModPotions.ASCENT_TRIPLE);
        ItemStack out = brewing.mix(new ItemStack(ModCoral.CORAL_DUST.get()), triple);
        var contents = out.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        h.assertTrue(contents != null && contents.is(io.github.rowena151.endoverhaul.registry.ModPotions.ASCENT_CORAL), "Coral Dust did not brew a triple Ascent into the coral one");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "coral_ground")
    public static void coralLivesOnlyOnEndStone(GameTestHelper h) {
        BlockPos c = bed(h);
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        h.assertBlockNotPresent(ModCoral.DOMAIN_CORAL.get(), c);
        h.succeed();
    }
}
