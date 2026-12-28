package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.shell.SeekingBullet;
import io.github.rowena151.endoverhaul.shell.ShellLiftBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** More uses for Shulker Shells (Rowen 2026-12-28): the Shell Lift, and Shulker Bullets for the slingshots. */
public final class ModShells {
    private ModShells() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<ShellLiftBlock> SHELL_LIFT = BLOCKS.register("shell_lift",
            () -> new ShellLiftBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 6.0F).sound(ModSounds.SHELL_LIFT)
                    .lightLevel(s -> s.getValue(ShellLiftBlock.STAGE) * 3)));
    public static final DeferredItem<BlockItem> SHELL_LIFT_ITEM = ITEMS.registerSimpleBlockItem(SHELL_LIFT);

    /** Shot from the other hand by any slingshot ({@code sling.SlingAmmo}). */
    public static final DeferredItem<Item> SHULKER_BULLET = ITEMS.register("shulker_bullet", () -> new TooltipItem(new Item.Properties()));
    public static final DeferredHolder<EntityType<?>, EntityType<SeekingBullet>> BULLET = ENTITIES.register("shulker_bullet",
            () -> EntityType.Builder.<SeekingBullet>of(SeekingBullet::new, MobCategory.MISC).sized(0.3125F, 0.3125F).clientTrackingRange(8).updateInterval(1).build("shulker_bullet"));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }
}
