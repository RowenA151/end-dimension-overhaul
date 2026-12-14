package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.DrifterSpawner;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.item.ChorusOnAStickItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Void Drifters (bestiary sphere 2): the creature, its bucket, the Bucket of Void Tears and Chorus Fruit on a Stick. */
public final class ModDrifters {
    private ModDrifters() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    /** Sized as the large kind; the small kind scales to 0.35 of it. */
    public static final DeferredHolder<EntityType<?>, EntityType<VoidDrifter>> VOID_DRIFTER = ENTITIES.register("void_drifter",
            () -> EntityType.Builder.of(VoidDrifter::new, MobCategory.WATER_AMBIENT).sized(2.0F, 0.8F).clientTrackingRange(10)
                    .build("void_drifter"));

    public static final DeferredItem<BucketItem> VOID_TEARS_BUCKET = ITEMS.register("void_tears_bucket",
            () -> new BucketItem(ModFluids.VOID_TEARS.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.void_tears_bucket").withStyle(ChatFormatting.GRAY));
                }
            });
    public static final DeferredItem<MobBucketItem> VOID_DRIFTER_BUCKET = ITEMS.register("void_drifter_bucket",
            () -> new MobBucketItem(VOID_DRIFTER.get(), ModFluids.VOID_TEARS.get(), SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.void_drifter_bucket").withStyle(ChatFormatting.GRAY));
                }
            });
    public static final DeferredItem<ChorusOnAStickItem> CHORUS_FRUIT_ON_A_STICK = ITEMS.register("chorus_fruit_on_a_stick",
            () -> new ChorusOnAStickItem(new Item.Properties().durability(100)));
    public static final DeferredItem<DeferredSpawnEggItem> VOID_DRIFTER_SPAWN_EGG = ITEMS.register("void_drifter_spawn_egg",
            () -> new DeferredSpawnEggItem(VOID_DRIFTER, 0x14101C, 0x6B3FA0, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.void_drifter_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(VOID_DRIFTER.get(), VoidDrifter.createAttributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(VOID_TEARS_BUCKET.get());
                e.accept(VOID_DRIFTER_BUCKET.get());
                e.accept(CHORUS_FRUIT_ON_A_STICK.get());
            }
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(VOID_DRIFTER_SPAWN_EGG.get());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(DrifterSpawner::onLevelTick);
    }
}
