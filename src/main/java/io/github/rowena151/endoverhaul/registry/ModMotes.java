package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.mote.MoteSpawner;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Void Motes (bestiary sphere 1): the drifting light, its bottle, and the Void Well as a point of interest. */
public final class ModMotes {
    private ModMotes() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);

    /**
     * The box matches the model as drawn (VoidMoteRenderer scales the GeckoLib model 2.4x): its lattice frame spans
     * 3.6 px across and y 1.2 to 4.8 px, so 0.55 wide, 0.75 tall (from the feet up to the frame's top) and the eye at
     * the core, 3 px up (0.45).
     */
    public static final DeferredHolder<EntityType<?>, EntityType<VoidMote>> VOID_MOTE = ENTITIES.register("void_mote",
            () -> EntityType.Builder.of(VoidMote::new, MobCategory.AMBIENT).sized(0.55F, 0.75F).eyeHeight(0.45F).clientTrackingRange(6).build("void_mote"));
    public static final DeferredItem<BottledVoidMoteItem> BOTTLED_VOID_MOTE = ITEMS.register("bottled_void_mote",
            () -> new BottledVoidMoteItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    public static final ResourceKey<PoiType> VOID_WELL_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("void_well"));
    public static final DeferredHolder<PoiType, PoiType> VOID_WELL_POI_TYPE = POI_TYPES.register("void_well",
            () -> new PoiType(ImmutableSet.copyOf(ModFirst.VOID_WELL.get().getStateDefinition().getPossibleStates()), 0, 1));
    /** Void Froglights (ticket D): Void Motes gather by them and linger in their light. */
    public static final ResourceKey<PoiType> VOID_FROGLIGHT_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("void_froglight"));
    public static final DeferredHolder<PoiType, PoiType> VOID_FROGLIGHT_POI_TYPE = POI_TYPES.register("void_froglight",
            () -> new PoiType(ImmutableSet.<net.minecraft.world.level.block.state.BlockState>builder()
                    .addAll(ModTearPond.VIOLET_FROGLIGHT.get().getStateDefinition().getPossibleStates())
                    .addAll(ModTearPond.TEAL_FROGLIGHT.get().getStateDefinition().getPossibleStates())
                    .addAll(ModTearPond.PALE_FROGLIGHT.get().getStateDefinition().getPossibleStates()).build(), 0, 1));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        POI_TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(VOID_MOTE.get(), VoidMote.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(MoteSpawner::onLevelTick);
    }
}
