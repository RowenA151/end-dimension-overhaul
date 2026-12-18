package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.structure.EyrieArenaPiece;
import io.github.rowena151.endoverhaul.structure.EyrieArenaStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** M3: each cluster's dragon, its arena and its fight controller. */
public final class ModDragon {
    private ModDragon() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ClusterDragon>> CLUSTER_DRAGON = ENTITIES.register("cluster_dragon",
            () -> EntityType.Builder.<ClusterDragon>of(ClusterDragon::new, MobCategory.MONSTER).fireImmune().sized(16.0F, 8.0F)
                    .passengerAttachments(3.0F).clientTrackingRange(10).build("cluster_dragon"));
    public static final DeferredHolder<StructureType<?>, StructureType<EyrieArenaStructure>> EYRIE_ARENA =
            TYPES.register("eyrie_arena", () -> () -> EyrieArenaStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> EYRIE_ARENA_PIECE =
            PIECES.register("eyrie_arena", () -> (StructurePieceType) EyrieArenaPiece::new);
    /** The crystal pillars, each its own structure in its own chunk: they scatter too far from the perch for one piece. */
    public static final DeferredHolder<StructureType<?>, StructureType<io.github.rowena151.endoverhaul.structure.EyriePillarStructure>> EYRIE_PILLAR =
            TYPES.register("eyrie_pillar", () -> () -> io.github.rowena151.endoverhaul.structure.EyriePillarStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> EYRIE_PILLAR_PIECE =
            PIECES.register("eyrie_pillar", () -> (StructurePieceType) io.github.rowena151.endoverhaul.structure.EyriePillarPiece::new);

    private static final net.neoforged.neoforge.registries.DeferredRegister.Blocks BLOCKS = net.neoforged.neoforge.registries.DeferredRegister.createBlocks(EndOverhaul.MODID);
    private static final net.neoforged.neoforge.registries.DeferredRegister.Items ITEMS = net.neoforged.neoforge.registries.DeferredRegister.createItems(EndOverhaul.MODID);

    /** T13: shed scales lying on the nest. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.dragon.ScalePileBlock> SCALE_PILE = BLOCKS.register("scale_pile",
            () -> new io.github.rowena151.endoverhaul.dragon.ScalePileBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK).strength(0.4F).sound(io.github.rowena151.endoverhaul.registry.ModSounds.SCALE_PILE)
                    .noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> SCALE_PILE_ITEM = ITEMS.registerSimpleBlockItem(SCALE_PILE);

    /** T13: the Eyrie Spire, with its forecourt and the Eyrie portal. */
    public static final DeferredHolder<StructureType<?>, StructureType<io.github.rowena151.endoverhaul.structure.EyrieSpireStructure>> EYRIE_SPIRE =
            TYPES.register("eyrie_spire", () -> () -> io.github.rowena151.endoverhaul.structure.EyrieSpireStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> EYRIE_SPIRE_PIECE =
            PIECES.register("eyrie_spire", () -> (StructurePieceType) io.github.rowena151.endoverhaul.structure.EyrieSpirePiece::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        io.github.rowena151.endoverhaul.dragon.EyrieRewards.register();
        ENTITIES.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CLUSTER_DRAGON.get(), EnderDragon.createAttributes().build()));
        ClusterFights.register();
        io.github.rowena151.endoverhaul.dragon.DragonSense.register();
        io.github.rowena151.endoverhaul.dragon.EyrieSense.register(bus);
    }
}
