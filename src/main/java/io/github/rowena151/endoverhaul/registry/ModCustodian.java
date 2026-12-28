package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.custodian.CustodianEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Custodian (docs/19): a First its End City set rigid, keeping the top vault. */
public final class ModCustodian {
    private ModCustodian() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: never spawned naturally; the city places one with its top vault.
    public static final DeferredHolder<EntityType<?>, EntityType<Custodian>> CUSTODIAN = ENTITIES.register("custodian",
            () -> EntityType.Builder.of(Custodian::new, MobCategory.MISC).sized(0.9F, 3.4F).eyeHeight(3.0F).fireImmune().clientTrackingRange(10).build("custodian"));
    /** A plate that came off one; it has no egg, being no creature. */
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.rowena151.endoverhaul.custodian.FallenPlate>> FALLEN_PLATE = ENTITIES.register("custodian_plate",
            () -> EntityType.Builder.of(io.github.rowena151.endoverhaul.custodian.FallenPlate::new, MobCategory.MISC).sized(0.5F, 0.25F).clientTrackingRange(6).noSave().noSummon().fireImmune().build("custodian_plate"));
    public static final DeferredItem<DeferredSpawnEggItem> CUSTODIAN_SPAWN_EGG = ITEMS.register("custodian_spawn_egg",
            () -> new DeferredSpawnEggItem(CUSTODIAN, 0xA97CA9, 0xDEDEA8, new net.minecraft.world.item.Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                        net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.custodian_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CUSTODIAN.get(), Custodian.createAttributes().build()));
        CustodianEvents.register();
    }
}
