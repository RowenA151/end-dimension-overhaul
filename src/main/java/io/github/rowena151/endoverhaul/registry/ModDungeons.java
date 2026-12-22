package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlock;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The repeatable dungeons (change plan, Dec 21): the Trial Core that runs a dungeon's waves and the Trial Vault that
 * pays each fighter once. Both are world gen's only (no item; they mine like vanilla's vault and drop nothing).
 */
public final class ModDungeons {
    private ModDungeons() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, EndOverhaul.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    public static final DeferredBlock<TrialCoreBlock> TRIAL_CORE = BLOCKS.register("trial_core",
            () -> new TrialCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable()
                    .sound(SoundType.VAULT).pushReaction(PushReaction.BLOCK).noOcclusion()
                    .lightLevel(s -> switch (s.getValue(TrialCoreBlock.STATE)) {
                        case ACTIVE -> 14;
                        case IDLE -> 8;
                        case CLEARED -> 7;
                        case COOLING -> 3;
                    })));
    public static final DeferredBlock<TrialVaultBlock> TRIAL_VAULT = BLOCKS.register("trial_vault",
            () -> new TrialVaultBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable()
                    .sound(SoundType.VAULT).pushReaction(PushReaction.BLOCK).noOcclusion()
                    .lightLevel(s -> s.getValue(TrialVaultBlock.READY) ? 12 : 5)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrialCoreBlockEntity>> TRIAL_CORE_ENTITY =
            BLOCK_ENTITIES.register("trial_core", () -> BlockEntityType.Builder.of(TrialCoreBlockEntity::new, TRIAL_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrialVaultBlockEntity>> TRIAL_VAULT_ENTITY =
            BLOCK_ENTITIES.register("trial_vault", () -> BlockEntityType.Builder.of(TrialVaultBlockEntity::new, TRIAL_VAULT.get()).build(null));

    /** An offshoot dungeon's island, the far end of a satellite's dungeon gate. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> DUNGEON_ISLAND_PIECE =
            PIECES.register("dungeon_island", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.structure.DungeonIslandPiece::new);

    /** A room of the halls under a trial dungeon's court. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> TRIAL_HALLS_PIECE =
            PIECES.register("trial_halls", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.structure.TrialHallsPiece::new);

    /** The free-standing arenas ({@code worldgen.WildDungeonSites}): structure type and placement. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>, net.minecraft.world.level.levelgen.structure.StructureType<io.github.rowena151.endoverhaul.structure.WildDungeonStructure>> WILD_DUNGEON =
            STRUCTURES.register("wild_dungeon", () -> () -> io.github.rowena151.endoverhaul.structure.WildDungeonStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>, net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<io.github.rowena151.endoverhaul.worldgen.WildDungeonPlacement>> WILD_PLACEMENT =
            PLACEMENTS.register("wild_dungeon", () -> () -> io.github.rowena151.endoverhaul.worldgen.WildDungeonPlacement.CODEC);

    /** Whether a player has been given their first-clear Threshold Key (dungeons.firstClearKey); kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> FIRST_KEY_GIVEN = ATTACHMENTS.register("dungeon_first_key",
            () -> AttachmentType.builder(() -> Boolean.FALSE).serialize(com.mojang.serialization.Codec.BOOL).copyOnDeath().build());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ATTACHMENTS.register(bus);
        PIECES.register(bus);
        STRUCTURES.register(bus);
        PLACEMENTS.register(bus);
        io.github.rowena151.endoverhaul.dungeon.DungeonThemes.register();
        // A hit on a wave creature joins the hitter to its run; a creature its finished run left behind is dropped.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) ->
                TrialCoreBlockEntity.creatureHurt(e.getEntity(), e.getSource().getEntity()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TrialCoreBlockEntity::creatureStrikes);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.MobSplitEvent e) ->
                e.getChildren().forEach(c -> TrialCoreBlockEntity.passStrength(e.getParent(), c)));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> {
            if (!e.loadedFromDisk() || e.getLevel().isClientSide()) return;
            if (TrialCoreBlockEntity.strayCreature(e.getEntity())) e.setCanceled(true);
        });
    }
}
