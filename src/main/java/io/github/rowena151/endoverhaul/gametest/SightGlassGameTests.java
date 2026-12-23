package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enchant.SightGlass;

import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** First-sight, the End's one enchantment: a gift of the First's and nobody else's. No vault holds an enchanted book of ours. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SightGlassGameTests {
    private static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "empty5", batch = "sight_glass")
    public static void firstSightReadsTheSkyOnlyThroughARaisedGlass(GameTestHelper h) {
        ServerPlayer p = player(h);
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        glass.enchant(ench(h, SightGlass.KEY), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        h.assertFalse(SightGlass.reads(p), "a First-sight spyglass reads the sky without being raised");
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isScoping() && SightGlass.reads(p), "a raised First-sight spyglass does not read the sky");
        p.releaseUsingItem();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** The End has no enchanted books of its own (Rowen, 2026-12-23), and what was in them comes from no table or villager. */
    @GameTest(template = "empty5", batch = "sight_glass", timeoutTicks = 400)
    public static void noEndVaultHoldsAnEnchantedBook(GameTestHelper h) {
        var reg = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var ours = reg.holders().filter(e -> e.key().location().getNamespace().equals(EndOverhaul.MODID)).toList();
        h.assertTrue(ours.size() == 1 && ours.getFirst().is(SightGlass.KEY), "the End's enchantments are " + ours);
        for (var tag : java.util.List.of(EnchantmentTags.IN_ENCHANTING_TABLE, EnchantmentTags.TRADEABLE, EnchantmentTags.ON_RANDOM_LOOT,
                EnchantmentTags.ON_TRADED_EQUIPMENT, EnchantmentTags.ON_MOB_SPAWN_EQUIPMENT))
            h.assertTrue(!ours.getFirst().is(tag), "First-sight is in " + tag.location());
        int crystals = 0;
        for (String id : new String[] {"vault/eyrie", "vault/end_city", "vault/end_city_top", "vault/decaying_city", "vault/keeper_dungeon"}) {
            var table = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id(id)));
            for (int i = 0; i < 200; i++) {
                LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                        .create(LootContextParamSets.VAULT);
                for (ItemStack s : table.getRandomItems(params)) {
                    h.assertFalse(s.is(Items.ENCHANTED_BOOK), id + " dropped " + s);
                    h.assertFalse(io.github.rowena151.endoverhaul.enhance.Charged.is(s), id + " dropped a charged material");
                    if (s.is(ModEnchanting.VOID_ENCHANTMENT_ITEM.get())) crystals++;
                }
            }
        }
        h.assertTrue(crystals > 0, "no vault gave a Void Enchantment");
        h.succeed();
    }
}
