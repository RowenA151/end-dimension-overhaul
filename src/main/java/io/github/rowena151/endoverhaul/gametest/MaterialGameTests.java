package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T9: Breath Gel and its block, Floating, Grazer Flank, Wyrm Scale, the dyes, paper and the Glow Ink Sac stand-in. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class MaterialGameTests {
    private MaterialGameTests() {}

    private static ItemStack craft(GameTestHelper h, int w, int ht, List<ItemStack> items) {
        var input = CraftingInput.of(w, ht, items);
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static List<ItemStack> of(Item item, int n) {
        return java.util.Collections.nCopies(n, new ItemStack(item));
    }

    private static void assertMakes(GameTestHelper h, ItemStack made, Item what, int count, String recipe) {
        h.assertTrue(made.is(what) && made.getCount() == count, recipe + " makes " + made);
    }

    @GameTest(template = "empty5")
    public static void theRecipes(GameTestHelper h) {
        assertMakes(h, craft(h, 3, 3, of(ModMaterials.BREATH_GEL.get(), 9)), ModMaterials.BREATH_GEL_BLOCK_ITEM.get(), 1, "nine gel");
        assertMakes(h, craft(h, 1, 1, of(ModMaterials.BREATH_GEL_BLOCK_ITEM.get(), 1)), ModMaterials.BREATH_GEL.get(), 9, "a gel block");
        assertMakes(h, craft(h, 1, 1, of(ModMaterials.WYRM_SCALE.get(), 1)), Items.PHANTOM_MEMBRANE, 1, "a wyrm scale");
        assertMakes(h, craft(h, 2, 2, of(ModMaterials.WYRM_SCALE.get(), 4)), Items.LEATHER, 1, "four wyrm scales");
        assertMakes(h, craft(h, 1, 1, of(ModBloom.BREATHBLOOM_ITEM.get(), 1)), Items.MAGENTA_DYE, 1, "a Breathbloom");
        assertMakes(h, craft(h, 2, 1, of(ModCoral.DOMAIN_CORAL_FAN.get().asItem(), 2)), Items.PINK_DYE, 2, "two coral fans");
        h.assertFalse(craft(h, 1, 1, of(ModCoral.DOMAIN_CORAL_FAN.get().asItem(), 1)).is(Items.PINK_DYE), "one fan no longer makes Coral Dust");
        assertMakes(h, craft(h, 1, 1, of(ModChorus.DRIFTBERRIES.get(), 1)), Items.LIGHT_BLUE_DYE, 1, "Driftberries");
        assertMakes(h, craft(h, 1, 1, of(ModGround.COBBLED_VOID_SLATE.get().asItem(), 1)), Items.BLACK_DYE, 1, "Cobbled Void Slate");
        assertMakes(h, craft(h, 2, 1, List.of(new ItemStack(Items.ITEM_FRAME), new ItemStack(ModGround.BREATH_MOSS_CARPET.get()))),
                Items.GLOW_ITEM_FRAME, 1, "an item frame and Breath Moss Carpet");
        assertMakes(h, craft(h, 3, 1, List.of(new ItemStack(ModChorusWood.CHORUS_LITTER_ITEM.get()), new ItemStack(ModChorus.STABLE_CHORUS_LITTER_ITEM.get()),
                new ItemStack(ModChorus.UNSTABLE_CHORUS_LITTER_ITEM.get()))), Items.PAPER, 3, "three mixed litter");
        var smelt = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(ModMaterials.GRAZER_FLANK.get())), h.getLevel());
        h.assertTrue(smelt.isPresent() && smelt.get().value().getResultItem(h.getLevel().registryAccess()).is(ModMaterials.COOKED_GRAZER_FLANK.get()), "flank does not cook");
        for (var type : new RecipeType<?>[] {RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING})
            h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor((RecipeType) type, new SingleRecipeInput(new ItemStack(ModMaterials.GRAZER_FLANK.get())), h.getLevel()).isPresent(),
                    "flank does not cook by " + type);
        // T9: Dragon's Breath comes only from the dragon (bottled from its breath clouds), never from Grazer gel.
        h.assertFalse(craft(h, 2, 1, List.of(new ItemStack(ModMaterials.BREATH_GEL.get()), new ItemStack(Items.GLASS_BOTTLE))).is(Items.DRAGON_BREATH),
                "gel bottles into Dragon's Breath");
        h.succeed();
    }

    private static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> p) {
        return PotionContents.createItemStack(Items.POTION, p);
    }

    @GameTest(template = "empty5")
    public static void breathGelBrewsTheFloatingLine(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        h.assertTrue(brewing.mix(new ItemStack(ModMaterials.BREATH_GEL.get()), potion(Potions.AWKWARD)).get(DataComponents.POTION_CONTENTS).is(ModMaterials.POTION_FLOATING),
                "awkward + gel is not Floating");
        h.assertTrue(brewing.mix(new ItemStack(Items.REDSTONE), potion(ModMaterials.POTION_FLOATING)).get(DataComponents.POTION_CONTENTS).is(ModMaterials.LONG_FLOATING),
                "redstone does not lengthen Floating");
        h.assertTrue(brewing.mix(new ItemStack(Items.GLOWSTONE_DUST), potion(ModMaterials.POTION_FLOATING)).get(DataComponents.POTION_CONTENTS).is(ModMaterials.STRONG_FLOATING),
                "glowstone does not strengthen Floating");
        h.assertTrue(brewing.mix(new ItemStack(ModMaterials.WYRM_SCALE.get()), potion(Potions.AWKWARD)).get(DataComponents.POTION_CONTENTS).is(Potions.SLOW_FALLING),
                "a wyrm scale does not brew like a membrane");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void floatingIsLightAndKeepsLevitationOff(GameTestHelper h) {
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        z.setNoAi(true);
        double g = z.getAttributeValue(Attributes.GRAVITY);
        z.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200));
        z.addEffect(new MobEffectInstance(ModMaterials.FLOATING, 200));
        h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) < g * 0.6, "Floating does not lighten: " + z.getAttributeValue(Attributes.GRAVITY));
        h.assertTrue(z.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) <= 0, "Floating still takes fall damage");
        z.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200));
        h.runAfterDelay(3, () -> {
            h.assertFalse(z.hasEffect(MobEffects.LEVITATION), "Levitation held while Floating");
            z.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void aGelBlockGlowsCancelsFallsAndBouncesSoftly(GameTestHelper h) {
        BlockPos pad = new BlockPos(2, 1, 2);
        h.setBlock(pad, ModMaterials.BREATH_GEL_BLOCK.get());
        var state = h.getBlockState(pad);
        h.assertTrue(state.getLightEmission() == EndOverhaulConfig.gelBlockLight(), "the gel block gives light " + state.getLightEmission());
        Zombie z = h.spawn(EntityType.ZOMBIE, pad.above());
        z.setNoAi(true);
        float health = z.getHealth();
        state.getBlock().fallOn(h.getLevel(), state, h.absolutePos(pad), z, 30.0F);
        h.assertTrue(z.getHealth() == health, "a 30 block fall onto gel hurt");
        z.setDeltaMovement(0, -1.0, 0);
        state.getBlock().updateEntityAfterFallOn(h.getLevel(), z);
        double up = z.getDeltaMovement().y;
        h.assertTrue(up > 0.3 && up < 1.0, "the bounce is not softer than slime's: " + up);
        z.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void breathMossCarpetMakesASignGlow(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, Blocks.OAK_SIGN);
        // Like the sac, the carpet only works on a sign with words on it.
        SignBlockEntity written = (SignBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        written.setText(written.getFrontText().setMessage(0, net.minecraft.network.chat.Component.literal("End")), true);
        written.setText(written.getBackText().setMessage(0, net.minecraft.network.chat.Component.literal("End")), false);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setPos(h.absolutePos(at.south(2)).getCenter());
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, h.absolutePos(at).getCenter());
        p.setYHeadRot(p.getYRot());
        ItemStack carpet = new ItemStack(ModGround.BREATH_MOSS_CARPET.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, carpet);
        BlockPos abs = h.absolutePos(at);
        p.gameMode.useItemOn(p, h.getLevel(), carpet, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.SOUTH, abs, false));
        SignBlockEntity sign = (SignBlockEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(sign.getFrontText().hasGlowingText() || sign.getBackText().hasGlowingText(), "the sign does not glow");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "grazer_flank")
    public static void aGrazerDropsFlankAndNoBreath(GameTestHelper h) {
        var g = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(2, 2, 2));
        g.kill();
        h.runAfterDelay(2, () -> {
            var items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8));
            h.assertTrue(items.stream().anyMatch(i -> i.getItem().is(ModMaterials.GRAZER_FLANK.get())), "no Grazer Flank");
            h.assertFalse(items.stream().anyMatch(i -> i.getItem().is(Items.DRAGON_BREATH)), "a Grazer dropped Dragon's Breath");
            h.assertTrue(items.stream().anyMatch(i -> i.getItem().is(ModMaterials.BREATH_GEL.get())), "its orbs gave no Breath Gel");
            items.forEach(ItemEntity::discard);
            h.succeed();
        });
    }
}
