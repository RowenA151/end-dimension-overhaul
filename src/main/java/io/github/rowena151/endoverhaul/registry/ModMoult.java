package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.rasp.RaspEvents;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import io.github.rowena151.endoverhaul.skylayer.DragonSloughBlock;
import io.github.rowena151.endoverhaul.skylayer.EmptySkin;
import io.github.rowena151.endoverhaul.skylayer.SecondSkinItem;
import io.github.rowena151.endoverhaul.skylayer.SloughTattersBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Moult (docs/22): Dragon Slough, its Tatters, the Second Skin and the empty skin it leaves. */
public final class ModMoult {
    private ModMoult() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<DragonSloughBlock> DRAGON_SLOUGH = BLOCKS.register("dragon_slough",
            () -> new DragonSloughBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3F).sound(ModSounds.DRAGON_SLOUGH)
                    .noOcclusion().isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final DeferredItem<BlockItem> DRAGON_SLOUGH_ITEM = ITEMS.register("dragon_slough", () -> new TooltipBlockItem(DRAGON_SLOUGH.get(), new Item.Properties()));

    public static final DeferredBlock<SloughTattersBlock> SLOUGH_TATTERS = BLOCKS.register("slough_tatters",
            () -> new SloughTattersBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).instabreak().sound(ModSounds.DRAGON_SLOUGH)
                    .noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> SLOUGH_TATTERS_ITEM = ITEMS.register("slough_tatters", () -> new TooltipBlockItem(SLOUGH_TATTERS.get(), new Item.Properties()));

    public static final DeferredItem<SecondSkinItem> SECOND_SKIN = ITEMS.register("second_skin", () -> new SecondSkinItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<EntityType<?>, EntityType<EmptySkin>> EMPTY_SKIN = ENTITIES.register("empty_skin",
            () -> EntityType.Builder.of(EmptySkin::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).noSave().noSummon().build("empty_skin"));

    /** The Rasp (docs/22). MISC: only the sky's own spawner brings it. */
    public static final DeferredHolder<EntityType<?>, EntityType<Rasp>> RASP = ENTITIES.register("rasp",
            () -> EntityType.Builder.of(Rasp::new, MobCategory.MISC).sized(0.6F, 0.45F).eyeHeight(0.25F).clientTrackingRange(6).updateInterval(1).build("rasp"));
    public static final DeferredItem<DeferredSpawnEggItem> RASP_SPAWN_EGG = ITEMS.register("rasp_spawn_egg", () -> new DeferredSpawnEggItem(RASP, 0x434B60, 0xB9CC4E, new Item.Properties()) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.rasp_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(EMPTY_SKIN.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1).build()));
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(RASP.get(), Rasp.createAttributes().build()));
        RaspEvents.register();
        NeoForge.EVENT_BUS.addListener(EmptySkin::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(EmptySkin::onHurt);
        NeoForge.EVENT_BUS.addListener(EmptySkin::onTeleport);
    }
}
