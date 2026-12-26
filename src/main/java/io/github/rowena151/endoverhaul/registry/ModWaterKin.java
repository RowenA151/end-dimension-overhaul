package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.BucketDispensing;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.waterkin.Bellfish;
import io.github.rowena151.endoverhaul.waterkin.Deepwisp;
import io.github.rowena151.endoverhaul.waterkin.Reedlance;
import io.github.rowena151.endoverhaul.waterkin.Tideray;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import io.github.rowena151.endoverhaul.waterkin.WaterKinSpawner;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The water kin of the Hanging Waters (docs/21): the Tideray, the Bellfish, the Deepwisp and the Reedlance, each the sister of a creature of the sky. */
public final class ModWaterKin {
    private ModWaterKin() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Tideray>> TIDERAY = type("tideray", Tideray::new, 1.1F, 0.35F);
    public static final DeferredHolder<EntityType<?>, EntityType<Bellfish>> BELLFISH = type("bellfish", Bellfish::new, 0.75F, 0.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<Deepwisp>> DEEPWISP = type("deepwisp", Deepwisp::new, 1.2F, 1.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<Reedlance>> REEDLANCE = type("reedlance", Reedlance::new, 0.6F, 0.45F);

    public static final DeferredItem<DeferredSpawnEggItem> TIDERAY_SPAWN_EGG = egg("tideray", TIDERAY, 0x1B3A44, 0x3FE6D2);
    public static final DeferredItem<DeferredSpawnEggItem> BELLFISH_SPAWN_EGG = egg("bellfish", BELLFISH, 0x4A3B78, 0xCFF7F2);
    public static final DeferredItem<DeferredSpawnEggItem> DEEPWISP_SPAWN_EGG = egg("deepwisp", DEEPWISP, 0x5B4E8C, 0x3FE6D2);
    public static final DeferredItem<DeferredSpawnEggItem> REEDLANCE_SPAWN_EGG = egg("reedlance", REEDLANCE, 0x2C4A3E, 0x8FD9A8);

    /** Those that fit in a Water Bucket, to take to other water. Of the Deepwisps only the small ones do. */
    public static final DeferredItem<MobBucketItem> TIDERAY_BUCKET = bucket("tideray", TIDERAY), BELLFISH_BUCKET = bucket("bellfish", BELLFISH),
            REEDLANCE_BUCKET = bucket("reedlance", REEDLANCE), DEEPWISP_BUCKET = bucket("deepwisp", DEEPWISP);
    public static final List<DeferredItem<MobBucketItem>> BUCKETS = List.of(TIDERAY_BUCKET, BELLFISH_BUCKET, REEDLANCE_BUCKET, DEEPWISP_BUCKET);

    private static DeferredItem<MobBucketItem> bucket(String name, Supplier<? extends EntityType<?>> type) {
        return ITEMS.register(name + "_bucket", () -> new MobBucketItem(type.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + name + "_bucket").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    /** The bucket item a creature of this kind goes into, or null. */
    @javax.annotation.Nullable
    public static Item bucketOf(EntityType<?> type) {
        return type == TIDERAY.get() ? TIDERAY_BUCKET.get() : type == BELLFISH.get() ? BELLFISH_BUCKET.get() : type == REEDLANCE.get() ? REEDLANCE_BUCKET.get() : type == DEEPWISP.get() ? DEEPWISP_BUCKET.get() : null;
    }

    // MISC: kept out of the natural mob caps; their own spawner places them.
    private static <T extends WaterKin> DeferredHolder<EntityType<?>, EntityType<T>> type(String name, EntityType.EntityFactory<T> make, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(make, MobCategory.MISC).sized(width, height).eyeHeight(height * 0.6F)
                .clientTrackingRange(6).updateInterval(2).build(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + name + "_spawn_egg").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(TIDERAY.get(), WaterKin.createAttributes(WaterKinConfig.tiderayHealth()).build());
            e.put(BELLFISH.get(), WaterKin.createAttributes(WaterKinConfig.bellfishHealth()).build());
            e.put(DEEPWISP.get(), WaterKin.createAttributes(WaterKinConfig.deepwispHealth()).build());
            e.put(REEDLANCE.get(), WaterKin.createAttributes(WaterKinConfig.reedlanceHealth()).build());
        });
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(BucketDispensing::register));
        NeoForge.EVENT_BUS.addListener(WaterKinSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> WaterKin.forget());
    }
}
