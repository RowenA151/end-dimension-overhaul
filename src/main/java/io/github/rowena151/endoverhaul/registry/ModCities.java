package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityDecayProcessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for End Cities in two states (build step 26). */
public final class ModCities {
    private ModCities() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.TooltipBlock> CRUMBLED_PURPUR = BLOCKS.register("crumbled_purpur",
            () -> new io.github.rowena151.endoverhaul.block.TooltipBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .requiresCorrectToolForDrops().strength(1.0F, 4.0F).sound(SoundType.TUFF)));

    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.FragmentRubbleBlock> FRAGMENT_RUBBLE = BLOCKS.register("fragment_rubble",
            () -> new io.github.rowena151.endoverhaul.block.FragmentRubbleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .strength(0.6F).sound(SoundType.TUFF).noOcclusion()));

    public static final DeferredRegister<StructureProcessorType<?>> PROCESSORS = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, EndOverhaul.MODID);
    public static final DeferredHolder<StructureProcessorType<?>, StructureProcessorType<CityDecayProcessor>> DECAY_PROCESSOR =
            PROCESSORS.register("city_decay", () -> () -> CityDecayProcessor.CODEC);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        PROCESSORS.register(bus);
        io.github.rowena151.endoverhaul.city.EndCities.register();
    }
}
