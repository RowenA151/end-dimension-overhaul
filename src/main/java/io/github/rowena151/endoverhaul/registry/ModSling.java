package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.effect.DazzledEffect;
import io.github.rowena151.endoverhaul.effect.Grounding;
import io.github.rowena151.endoverhaul.sling.Clinging;
import io.github.rowena151.endoverhaul.sling.PithSlingshotItem;
import io.github.rowena151.endoverhaul.sling.SlingPellet;
import io.github.rowena151.endoverhaul.sling.SlingshotItem;
import io.github.rowena151.endoverhaul.sling.SlungMob;
import io.github.rowena151.endoverhaul.sling.ThrownMote;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Slingshot, its End upgrade, what they shoot, the thrown Void Mote and the Dazzled effect (Rowen 2026-12-22). */
public final class ModSling {
    private ModSling() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredItem<SlingshotItem> SLINGSHOT = ITEMS.register("slingshot",
            () -> new SlingshotItem(new Item.Properties().durability(SlingConfig.durability())));
    public static final DeferredItem<PithSlingshotItem> PITH_SLINGSHOT = ITEMS.register("pith_slingshot",
            () -> new PithSlingshotItem(new Item.Properties().durability(SlingConfig.pithDurability())));

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(EndOverhaul.MODID);
    /** The creature sitting in a Pith Slingshot's pouch, as saved. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> LOADED =
            COMPONENTS.registerComponentType("slung_mob", b -> b.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<SlingPellet>> PELLET = ENTITIES.register("sling_pellet",
            () -> EntityType.Builder.<SlingPellet>of(SlingPellet::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("sling_pellet"));
    public static final DeferredHolder<EntityType<?>, EntityType<SlungMob>> SLUNG_MOB = ENTITIES.register("slung_mob",
            () -> EntityType.Builder.<SlungMob>of(SlungMob::new, MobCategory.MISC).sized(0.4F, 0.4F).passengerAttachments(0.0F).noSummon()
                    .clientTrackingRange(6).updateInterval(1).build("slung_mob"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownMote>> THROWN_MOTE = ENTITIES.register("thrown_void_mote",
            () -> EntityType.Builder.<ThrownMote>of(ThrownMote::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("thrown_void_mote"));

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EndOverhaul.MODID);
    /** A mob that looked into a bursting Void Mote: it loses you, and can't pick you out again until it wears off. */
    public static final DeferredHolder<MobEffect, DazzledEffect> DAZZLED = EFFECTS.register("dazzled", DazzledEffect::new);

    /** Plain shot, taken from anywhere in the inventory as a bow takes arrows; everything else has to be in the other hand. */
    public static final TagKey<Item> PLAIN_AMMO = TagKey.create(Registries.ITEM, EndOverhaul.id("slingshot_plain_ammo"));
    /** Things nobody can throw by hand that a slingshot shoots all the same ({@link SlingPellet} says what they do). */
    public static final TagKey<Item> PELLETS = TagKey.create(Registries.ITEM, EndOverhaul.id("slingshot_pellets"));
    /** Throwables a slingshot leaves alone (arrows, rockets). */
    public static final TagKey<Item> NOT_AMMO = TagKey.create(Registries.ITEM, EndOverhaul.id("slingshot_refuses"));
    /** Creatures that fit a Pith Slingshot (of the cubes, only the smallest). */
    public static final TagKey<EntityType<?>> FITS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("slingshot_mobs"));
    /** Of those, the ones that hold on to what they hit. */
    public static final TagKey<EntityType<?>> CLINGS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("slingshot_mobs_cling"));
    /** Bosses, dragons, Wyrms, Liths: no potion, fruit, flash or clinging thing of ours moves them. */
    public static final TagKey<EntityType<?>> UNMOVED = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("slingshot_leaves_alone"));
    /** Mobs no flash dazzles (bosses never are). */
    public static final TagKey<EntityType<?>> UNDAZZLED = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("never_dazzled"));
    /** Flying things Weight does not bring down: dragons, Wyrms, Liths (bosses never are). */
    public static final TagKey<EntityType<?>> STAYS_UP = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("weight_never_grounds"));
    /** Mobs that hover without being flyers by nature, which Weight brings down too (Blazes). */
    public static final TagKey<EntityType<?>> HOVERS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("weight_also_grounds"));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        NeoForge.EVENT_BUS.addListener(DazzledEffect::onTarget);
        NeoForge.EVENT_BUS.addListener(Grounding::onKnockBack);
        NeoForge.EVENT_BUS.addListener(Grounding::onBlast);
        NeoForge.EVENT_BUS.addListener(Clinging::onHurt);
        NeoForge.EVENT_BUS.addListener(Clinging::onTick);
        NeoForge.EVENT_BUS.addListener(PithSlingshotItem::onAnvil);
        NeoForge.EVENT_BUS.addListener(PithSlingshotItem::onGrindstone);
    }
}
