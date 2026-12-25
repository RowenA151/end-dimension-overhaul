package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boss.BossCalls;
import io.github.rowena151.endoverhaul.boss.CrabBoulder;
import io.github.rowena151.endoverhaul.boss.GatheredHand;
import io.github.rowena151.endoverhaul.boss.GatheredHeartBlock;
import io.github.rowena151.endoverhaul.boss.GreatCrab;
import io.github.rowena151.endoverhaul.boss.GreatShellBlock;
import io.github.rowena151.endoverhaul.boss.TheGathered;
import io.github.rowena151.endoverhaul.boss.TrueWyrm;
import io.github.rowena151.endoverhaul.boss.WyrmStarBlock;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The bosses you call yourself and what they leave (Rowen 2026-12-25): {@code boss/}. */
public final class ModBosses {
    private ModBosses() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GreatCrab>> GREAT_CRAB = ENTITIES.register("great_crab",
            () -> EntityType.Builder.of(GreatCrab::new, MobCategory.MISC).sized(4.2F, 4.6F).eyeHeight(3.7F).fireImmune().clientTrackingRange(10).build("great_crab"));
    public static final DeferredHolder<EntityType<?>, EntityType<CrabBoulder>> CRAB_BOULDER = ENTITIES.register("crab_boulder",
            () -> EntityType.Builder.<CrabBoulder>of(CrabBoulder::new, MobCategory.MISC).sized(1.3F, 1.3F).clientTrackingRange(8).updateInterval(1).build("crab_boulder"));
    public static final DeferredItem<DeferredSpawnEggItem> GREAT_CRAB_SPAWN_EGG = egg("great_crab", GREAT_CRAB, 0x2B3354, 0xE2DDC0);

    public static final DeferredBlock<GreatShellBlock> GREAT_SHELL = BLOCKS.register("great_shell", () -> new GreatShellBlock(prize().mapColor(MapColor.SAND).sound(ModSounds.MARROW_BONE).lightLevel(s -> 7)));
    public static final DeferredItem<BlockItem> GREAT_SHELL_ITEM = item(GREAT_SHELL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GreatShellBlock.Entity>> GREAT_SHELL_BE =
            BLOCK_ENTITIES.register("great_shell", () -> BlockEntityType.Builder.of(GreatShellBlock.Entity::new, GREAT_SHELL.get()).build(null));

    public static final DeferredHolder<EntityType<?>, EntityType<TheGathered>> THE_GATHERED = ENTITIES.register("the_gathered",
            () -> EntityType.Builder.of(TheGathered::new, MobCategory.MISC).sized(2.5F, 6.2F).eyeHeight(5.4F).fireImmune().clientTrackingRange(10).build("the_gathered"));
    public static final DeferredHolder<EntityType<?>, EntityType<GatheredHand>> GATHERED_HAND = ENTITIES.register("gathered_hand",
            () -> EntityType.Builder.<GatheredHand>of(GatheredHand::new, MobCategory.MISC).sized(1.4F, 2.2F).fireImmune().clientTrackingRange(8).build("gathered_hand"));
    public static final DeferredItem<DeferredSpawnEggItem> THE_GATHERED_SPAWN_EGG = egg("the_gathered", THE_GATHERED, 0x0D1D25, 0x3FE6D2);

    public static final DeferredBlock<GatheredHeartBlock> GATHERED_HEART = BLOCKS.register("gathered_heart",
            () -> new GatheredHeartBlock(prize().mapColor(MapColor.COLOR_BLACK).sound(ModSounds.WELL_SCULK).lightLevel(s -> s.getValue(GatheredHeartBlock.FULL) ? 12 : 6)));
    public static final DeferredItem<BlockItem> GATHERED_HEART_ITEM = item(GATHERED_HEART);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GatheredHeartBlock.Entity>> GATHERED_HEART_BE =
            BLOCK_ENTITIES.register("gathered_heart", () -> BlockEntityType.Builder.of(GatheredHeartBlock.Entity::new, GATHERED_HEART.get()).build(null));

    public static final DeferredHolder<EntityType<?>, EntityType<TrueWyrm>> TRUE_WYRM = ENTITIES.register("true_wyrm",
            () -> EntityType.Builder.of(TrueWyrm::new, MobCategory.MISC).sized(3.4F, 3.2F).eyeHeight(1.9F).fireImmune().clientTrackingRange(16).updateInterval(1).build("true_wyrm"));
    public static final DeferredItem<DeferredSpawnEggItem> TRUE_WYRM_SPAWN_EGG = egg("true_wyrm", TRUE_WYRM, 0xC4CCF0, 0xFFF2C0);

    public static final DeferredBlock<WyrmStarBlock> WYRM_STAR = BLOCKS.register("wyrm_star", () -> new WyrmStarBlock(prize().mapColor(MapColor.QUARTZ).sound(ModSounds.MARROW_BONE).lightLevel(s -> 15)));
    public static final DeferredItem<BlockItem> WYRM_STAR_ITEM = item(WYRM_STAR);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WyrmStarBlock.Entity>> WYRM_STAR_BE =
            BLOCK_ENTITIES.register("wyrm_star", () -> BlockEntityType.Builder.of(WyrmStarBlock.Entity::new, WYRM_STAR.get()).build(null));

    /** A boss's block: nothing blows it up, no piston moves it, and a pickaxe takes it back. */
    private static BlockBehaviour.Properties prize() {
        return BlockBehaviour.Properties.of().strength(4.0F, 1200.0F).noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    private static DeferredItem<BlockItem> item(DeferredBlock<? extends Block> b) {
        return ITEMS.register(b.getId().getPath(), () -> new TooltipBlockItem(b.get(), new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int shell, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, shell, spots, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + name + "_spawn_egg").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(GREAT_CRAB.get(), GreatCrab.createAttributes().build());
            e.put(THE_GATHERED.get(), TheGathered.createAttributes().build());
            e.put(TRUE_WYRM.get(), TrueWyrm.createAttributes().build());
        });
        BossCalls.register();
    }
}
