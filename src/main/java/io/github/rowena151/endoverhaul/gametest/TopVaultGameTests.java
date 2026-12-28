package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.block.GuardedVaultBlock;
import io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity;
import io.github.rowena151.endoverhaul.block.TopVaultBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class TopVaultGameTests {
    @GameTest(template = "empty5", batch = "top_vault", timeoutTicks = 400)
    public static void theTopVaultWaitsOnItsGuardsAndAlwaysGivesAVoidEnchantment(GameTestHelper h) {
        TestChunks.force(h, (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardRadius() + (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardStray() + 1);
        // Its guards' area, and how far they may stray from it, reaches past the test's own chunks, whose creatures load a little later: until then it can't tell (-1).
        h.startSequence().thenWaitUntil(() -> h.assertTrue(GuardedVaultBlockEntity.guards(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2))) >= 0,
                "the creatures round the top vault never loaded")).thenExecute(() -> topVaultGuards(h)).thenSucceed();
    }

    private static void topVaultGuards(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.TOP_VAULT.get());
        var abs = h.absolutePos(at);
        h.assertTrue(l.getBlockEntity(abs) instanceof TopVaultBlockEntity, "the top vault has no block entity of its own");
        for (var e : l.getEntitiesOfClass(LivingEntity.class, GuardedVaultBlockEntity.guardArea(abs), e -> e.getType() != EntityType.PLAYER)) e.discard();
        // A creature outside the guard tag keeps nothing shut; a shulker (in the tag) does.
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        zombie.setPersistenceRequired();
        zombie.setNoAi(true);
        var shulker = h.spawn(EntityType.SHULKER, new BlockPos(0, 1, 0));
        shulker.setPersistenceRequired();
        h.assertTrue(TopVaultBlockEntity.topGuards(l, abs) == 1, "the top vault sees " + TopVaultBlockEntity.topGuards(l, abs) + " guards, not its one");
        var p = h.makeMockServerPlayerInLevel();
        try {
            p.setGameMode(GameType.SURVIVAL);
            var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
            l.getBlockState(abs).useWithoutItem(l, p, hit);
            AABB around = new AABB(abs).inflate(3);
            h.assertTrue(l.getBlockState(abs).getValue(GuardedVaultBlock.SEALED), "the top vault unsealed with its guard alive");
            shulker.kill();
            for (var e : l.getEntitiesOfClass(ItemEntity.class, around)) e.discard();
            l.getBlockState(abs).useWithoutItem(l, p, hit);
            h.assertFalse(l.getBlockState(abs).getValue(GuardedVaultBlock.SEALED), "the chains held with its guard dead (a zombie is no guard)");
            boolean enchantment = l.getEntitiesOfClass(ItemEntity.class, around).stream().anyMatch(i -> i.getItem().is(ModEnchanting.VOID_ENCHANTMENT_ITEM.get()));
            h.assertTrue(enchantment, "the top vault gave no Void Enchantment");
            io.github.rowena151.endoverhaul.city.CityRuntimeDecay.crackVault(l, abs, l.getBlockState(abs));
            h.assertTrue(l.getBlockEntity(abs) instanceof CrackedVaultBlockEntity c && !(c instanceof GuardedVaultBlockEntity) && c.hasOpenedFor(p.getUUID()),
                    "decay did not leave a Cracked Vault that remembers its looters");
        } finally {
            l.getServer().getPlayerList().remove(p);
            zombie.discard();
        }
    }

    @GameTest(template = "empty", batch = "top_vault_marker")
    public static void theTopVaultIsTheFatTowersFirstChest(GameTestHelper h) {
        BlockPos origin = new BlockPos(100, 60, 100);
        for (Rotation r : Rotation.values()) {
            StructurePlaceSettings s = new StructurePlaceSettings().setRotation(r);
            BlockPos marker = origin.offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.calculateRelativePosition(s, new BlockPos(3, 2, 11)));
            BlockPos other = origin.offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.calculateRelativePosition(s, new BlockPos(5, 2, 13)));
            h.assertTrue(io.github.rowena151.endoverhaul.city.EndCities.topVault("fat_tower_top", marker, origin, s), "the first chest is not the top vault at " + r);
            h.assertFalse(io.github.rowena151.endoverhaul.city.EndCities.topVault("fat_tower_top", other, origin, s), "the second chest became a top vault at " + r);
            h.assertFalse(io.github.rowena151.endoverhaul.city.EndCities.topVault("third_floor_2", marker, origin, s), "another piece's chest became a top vault at " + r);
        }
        h.succeed();
    }

    /** The Eyrie and Ruin vaults are vanilla vaults in their own blocks: vanilla's block entity, key and once-per-player. */
    @GameTest(template = "empty5", batch = "top_vault")
    public static void theKeyedVaultsTakeTheirKeyOncePerPlayer(GameTestHelper h) {
        var l = h.getLevel();
        var vaults = new net.minecraft.world.level.block.Block[] {ModEnchanting.EYRIE_VAULT.get(), ModEnchanting.RUIN_VAULT.get()};
        var keys = new net.minecraft.world.item.Item[] {io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get(),
                io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get()};
        for (int i = 0; i < 2; i++) {
            BlockPos at = new BlockPos(1 + 2 * i, 1, 2);
            h.setBlock(at, vaults[i].defaultBlockState().setValue(net.minecraft.world.level.block.VaultBlock.STATE,
                    net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE));
            var abs = h.absolutePos(at);
            if (!(l.getBlockEntity(abs) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity vault)) {
                h.fail(vaults[i] + " has no vault block entity");
                return;
            }
            // No config set by hand: the block's own key and loot, as one placed from the creative tab gets.
            var p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() - 1.5, 0, 0);
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
            var hit = new BlockHitResult(abs.getCenter(), Direction.NORTH, abs, false);
            // The wrong key does nothing.
            p.setItemInHand(hand, new net.minecraft.world.item.ItemStack(keys[1 - i], 2));
            l.getBlockState(abs).useItemOn(p.getItemInHand(hand), l, p, hand, hit);
            h.assertTrue(p.getItemInHand(hand).getCount() == 2, vaults[i] + " took the other vault's key");
            p.setItemInHand(hand, new net.minecraft.world.item.ItemStack(keys[i], 2));
            l.getBlockState(abs).useItemOn(p.getItemInHand(hand), l, p, hand, hit);
            h.assertTrue(p.getItemInHand(hand).getCount() == 1, vaults[i] + " did not take its key");
            h.assertTrue(((io.github.rowena151.endoverhaul.mixin.VaultServerDataInvoker) vault.getServerData()).endoverhaul$rewardedPlayers().contains(p.getUUID()),
                    vaults[i] + " did not count the player as rewarded");
            h.assertTrue(l.getBlockState(abs).is(vaults[i]), vaults[i] + " turned into another block");
            // Opening the Eyrie Spire's vault earns its advancement (T22a); the Ruin vault's does not.
            var hoard = l.getServer().getAdvancements().get(io.github.rowena151.endoverhaul.EndOverhaul.id("the_spires_hoard"));
            h.assertTrue(hoard != null && p.getAdvancements().getOrStartProgress(hoard).isDone() == (i == 0),
                    vaults[i] + ": The Spire's Hoard done = " + (hoard != null && p.getAdvancements().getOrStartProgress(hoard).isDone()));
        }
        h.succeed();
    }
}
