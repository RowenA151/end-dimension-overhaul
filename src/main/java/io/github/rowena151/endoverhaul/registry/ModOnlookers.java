package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.onlooker.OnlookerLedger;
import io.github.rowena151.endoverhaul.onlooker.OnlookerSpawner;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The Onlooker (docs/19): a great drifting eye, common in the Wastes, that keeps each player's XP in one ledger all
 * Onlookers share. Its sounds and its ledger attachment live here, not in the shared registries.
 */
public final class ModOnlookers {
    private ModOnlookers() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EndOverhaul.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    // MISC: kept out of the natural mob caps; its own spawner places it.
    public static final DeferredHolder<EntityType<?>, EntityType<Onlooker>> ONLOOKER = ENTITIES.register("onlooker",
            () -> EntityType.Builder.of(Onlooker::new, MobCategory.MISC).sized(1.9F, 1.9F).eyeHeight(0.95F).clientTrackingRange(12)
                    .build("onlooker"));

    public static final DeferredItem<DeferredSpawnEggItem> ONLOOKER_SPAWN_EGG = ITEMS.register("onlooker_spawn_egg",
            () -> new DeferredSpawnEggItem(ONLOOKER, 0xE6DEEF, 0x7A3FD0, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.onlooker_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    /**
     * A player's ledger in points. Saved with the player (in the same file as their own XP, so no crash or restart can
     * split the two) and copied to the new body on death, as an ender chest is.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> LEDGER = ATTACHMENTS.register("onlooker_ledger",
            () -> AttachmentType.builder(() -> 0L).serialize(com.mojang.serialization.Codec.LONG).copyOnDeath().build());

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(EndOverhaul.id(name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.onlooker.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.onlooker.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.onlooker.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLINK = sound("entity.onlooker.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAW = sound("entity.onlooker.draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAY = sound("entity.onlooker.pay");
    public static final DeferredHolder<SoundEvent, SoundEvent> KEEP = sound("entity.onlooker.keep");

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        SOUNDS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(ONLOOKER.get(), Onlooker.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(OnlookerSpawner::onLevelTick);
        OnlookerLedger.register();
    }
}
