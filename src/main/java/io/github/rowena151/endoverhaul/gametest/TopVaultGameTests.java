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
    @GameTest(template = "empty5", batch = "top_vault")
    public static void theTopVaultWaitsOnItsGuardsAndAlwaysGivesAVoidEnchantment(GameTestHelper h) {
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
        h.assertTrue(TopVaultBlockEntity.topGuards(l, abs) == 1, "the top vault does not see exactly its one guard");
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
        h.succeed();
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
}
