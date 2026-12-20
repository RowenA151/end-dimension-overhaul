package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shellless Shulkers and their Cracked Shulker Shells (bestiary sphere 3). */
public final class ModShellless {
    private ModShellless() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: never spawned naturally, so it stays out of the monster cap; a shulker sheds into one.
    public static final DeferredHolder<EntityType<?>, EntityType<ShelllessShulker>> SHELLLESS = ENTITIES.register("shellless_shulker",
            () -> EntityType.Builder.of(ShelllessShulker::new, MobCategory.MISC).sized(0.5F, 0.5F).eyeHeight(0.3F).clientTrackingRange(8)
                    .build("shellless_shulker"));
    public static final DeferredItem<DeferredSpawnEggItem> SHELLLESS_SPAWN_EGG = ITEMS.register("shellless_shulker_spawn_egg",
            () -> new DeferredSpawnEggItem(SHELLLESS, 0xE8DCA8, 0x946794, new Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                        net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.shellless_shulker_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
    public static final DeferredItem<Item> CRACKED_SHELL = ITEMS.register("cracked_shulker_shell", () -> new TooltipItem(new Item.Properties()));

    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    /** A shulker whose shell has cracked (a Decaying City's): it shows the cracks, and is otherwise the same shulker. */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<Boolean>> CRACKED =
            ATTACHMENTS.register("cracked_shell", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> false)
                    .serialize(com.mojang.serialization.Codec.BOOL).build());

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ATTACHMENTS.register(bus);
        io.github.rowena151.endoverhaul.shellless.CrackedShells.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(SHELLLESS.get(), ShelllessShulker.createAttributes().build()));
    }
}
