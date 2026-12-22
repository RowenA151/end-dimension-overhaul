package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.enchant.VoidEnchantmentItem;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for loot and enchanting (build step 27): Void Enchantments and the Decaying City's cracked vaults. */
public final class ModEnchanting {
    private ModEnchanting() {}

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EndOverhaul.MODID);
    /** Which enchantment a Void Enchantment raises. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Holder<Enchantment>>> VOID_ENCHANTMENT =
            COMPONENTS.registerComponentType("void_enchantment", b -> b.persistent(Enchantment.CODEC).networkSynchronized(Enchantment.STREAM_CODEC));

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredItem<VoidEnchantmentItem> VOID_ENCHANTMENT_ITEM = ITEMS.register("void_enchantment",
            () -> new VoidEnchantmentItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredBlock<CrackedVaultBlock> CRACKED_VAULT = BLOCKS.register("cracked_vault",
            () -> new CrackedVaultBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(Sturdy.HARDNESS, Sturdy.BLAST)
                    .noLootTable().sound(SoundType.VAULT).noOcclusion()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CRACKED_VAULT_ITEM = ITEMS.registerSimpleBlockItem(CRACKED_VAULT);
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.GuardedVaultBlock> GUARDED_VAULT = BLOCKS.register("guarded_vault",
            () -> new io.github.rowena151.endoverhaul.block.GuardedVaultBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(Sturdy.HARDNESS, Sturdy.BLAST)
                    .noLootTable().sound(SoundType.VAULT).noOcclusion()
                    .lightLevel(s -> s.getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED) ? 0 : 6)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> GUARDED_VAULT_ITEM = ITEMS.registerSimpleBlockItem(GUARDED_VAULT);
    /** A Domain City's top vault: the best table, a guaranteed Void Enchantment, and the Custodian's (for now the shulkers') to keep. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.TopVaultBlock> TOP_VAULT = BLOCKS.register("top_vault",
            () -> new io.github.rowena151.endoverhaul.block.TopVaultBlock(BlockBehaviour.Properties.ofFullCopy(GUARDED_VAULT.get())));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> TOP_VAULT_ITEM = ITEMS.registerSimpleBlockItem(TOP_VAULT);

    /** The Eyrie Vault: a vanilla vault keyed to a Dragon Scale, in obsidian and dragon-scale red (see KeyedVaultBlock). */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.KeyedVaultBlock> EYRIE_VAULT = BLOCKS.register("eyrie_vault",
            () -> new io.github.rowena151.endoverhaul.block.KeyedVaultBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.VAULT).noLootTable(),
                    ModItems.DRAGON_SCALE, io.github.rowena151.endoverhaul.dragon.EyrieRewards.VAULT_LOOT));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> EYRIE_VAULT_ITEM = ITEMS.registerSimpleBlockItem(EYRIE_VAULT);
    /** The Keeper dungeon's vault: a vanilla vault keyed to the Keeper's Trial Key, in Void Slate bound with verdigris copper. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.KeyedVaultBlock> RUIN_VAULT = BLOCKS.register("ruin_vault",
            () -> new io.github.rowena151.endoverhaul.block.KeyedVaultBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.VAULT).noLootTable(),
                    ModItems.TRIAL_KEY, io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece.VAULT_LOOT));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> RUIN_VAULT_ITEM = ITEMS.registerSimpleBlockItem(RUIN_VAULT);

    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.VoidAltarBlock> VOID_ALTAR = BLOCKS.register("void_altar",
            () -> new io.github.rowena151.endoverhaul.block.VoidAltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable().sound(SoundType.SCULK_CATALYST).noOcclusion()
                    .lightLevel(s -> s.getValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT) ? 0 : 7)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> VOID_ALTAR_ITEM = ITEMS.registerSimpleBlockItem(VOID_ALTAR);

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrackedVaultBlockEntity>> CRACKED_VAULT_ENTITY =
            BLOCK_ENTITIES.register("cracked_vault", () -> BlockEntityType.Builder.of(CrackedVaultBlockEntity::new, CRACKED_VAULT.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity>> GUARDED_VAULT_ENTITY =
            BLOCK_ENTITIES.register("guarded_vault", () -> BlockEntityType.Builder.of(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity::new, GUARDED_VAULT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.rowena151.endoverhaul.block.TopVaultBlockEntity>> TOP_VAULT_ENTITY =
            BLOCK_ENTITIES.register("top_vault", () -> BlockEntityType.Builder.of(io.github.rowena151.endoverhaul.block.TopVaultBlockEntity::new, TOP_VAULT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity>> VOID_ALTAR_ENTITY =
            BLOCK_ENTITIES.register("void_altar", () -> BlockEntityType.Builder.of(io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity::new, VOID_ALTAR.get()).build(null));

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        // The keyed vaults use vanilla's vault block entity.
        bus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent e) ->
                e.modify(BlockEntityType.VAULT, EYRIE_VAULT.get(), RUIN_VAULT.get()));
    }
}
