package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.skylife.SkyFlyers;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.skylife.Slipstream;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The sky biomes' skyfish (docs/22): the Skyray, the Moonfish and the Skylance; the deep void's Gloamfish; and every school, flock and drift the sky spawner brings. */
public final class ModSkyfish {
    private ModSkyfish() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: kept out of the natural mob caps; the sky spawner places them.
    public static final DeferredHolder<EntityType<?>, EntityType<Skyfish>> SKYRAY = ENTITIES.register("skyray",
            () -> EntityType.Builder.<Skyfish>of((t, l) -> new Skyfish(t, l, Skyfish.Species.SKYRAY), MobCategory.MISC).sized(0.9F, 0.4F).eyeHeight(0.25F)
                    .clientTrackingRange(8).updateInterval(2).build("skyray"));
    public static final DeferredHolder<EntityType<?>, EntityType<Skyfish>> MOONFISH = ENTITIES.register("moonfish",
            () -> EntityType.Builder.<Skyfish>of((t, l) -> new Skyfish(t, l, Skyfish.Species.MOONFISH), MobCategory.MISC).sized(0.7F, 0.75F).eyeHeight(0.4F)
                    .clientTrackingRange(8).updateInterval(2).build("moonfish"));

    public static final DeferredHolder<EntityType<?>, EntityType<Skyfish>> SKYLANCE = ENTITIES.register("skylance",
            () -> EntityType.Builder.<Skyfish>of((t, l) -> new Skyfish(t, l, Skyfish.Species.SKYLANCE), MobCategory.MISC).sized(0.9F, 0.5F).eyeHeight(0.25F)
                    .clientTrackingRange(8).updateInterval(2).build("skylance"));
    public static final DeferredHolder<EntityType<?>, EntityType<Skyfish>> GLOAMFISH = ENTITIES.register("gloamfish",
            () -> EntityType.Builder.<Skyfish>of((t, l) -> new Skyfish(t, l, Skyfish.Species.GLOAMFISH), MobCategory.MISC).sized(0.8F, 0.65F).eyeHeight(0.35F)
                    .clientTrackingRange(8).updateInterval(2).build("gloamfish"));

    public static final DeferredItem<DeferredSpawnEggItem> SKYRAY_SPAWN_EGG = egg("skyray", SKYRAY, 0x22304F, 0x3FE6D2);
    public static final DeferredItem<DeferredSpawnEggItem> MOONFISH_SPAWN_EGG = egg("moonfish", MOONFISH, 0x9FC9DC, 0xF2E2A0);
    public static final DeferredItem<DeferredSpawnEggItem> SKYLANCE_SPAWN_EGG = egg("skylance", SKYLANCE, 0xB9C4DC, 0x22304F);
    public static final DeferredItem<DeferredSpawnEggItem> GLOAMFISH_SPAWN_EGG = egg("gloamfish", GLOAMFISH, 0x141A30, 0xDFF6F4);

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
            e.put(SKYRAY.get(), Skyfish.createAttributes().build());
            e.put(MOONFISH.get(), Skyfish.createAttributes().build());
            e.put(SKYLANCE.get(), Skyfish.createAttributes().build());
            e.put(GLOAMFISH.get(), Skyfish.createAttributes().build());
        });
        SkyFlyers.register();
        io.github.rowena151.endoverhaul.migration.Migrations.register(bus);
        NeoForge.EVENT_BUS.addListener(Slipstream::onPlayerTick);
    }
}
