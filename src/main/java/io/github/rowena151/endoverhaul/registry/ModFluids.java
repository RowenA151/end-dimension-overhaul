package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    private ModFluids() {}

    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, EndOverhaul.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(net.minecraft.core.registries.Registries.FLUID, EndOverhaul.MODID);

    public static final DeferredHolder<FluidType, FluidType> VOID_TEARS_TYPE = TYPES.register("void_tears", () -> new FluidType(
            FluidType.Properties.create().descriptionId("block.endoverhaul.void_tears").density(3000).viscosity(6000)
                    .lightLevel(2).canSwim(true).canDrown(false).canExtinguish(true).supportsBoating(false)
                    .motionScale(0.002).fallDistanceModifier(0F)
                    .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_FILL, net.minecraft.sounds.SoundEvents.BUCKET_FILL)
                    .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_EMPTY, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY)) {
        /** Players only: a mob that could swim would float on the tear sea for good instead of sinking out of the world. */
        @Override
        public boolean canSwim(net.minecraft.world.entity.Entity entity) {
            return entity instanceof net.minecraft.world.entity.player.Player;
        }
    });

    private static BaseFlowingFluid.Properties props() {
        return new BaseFlowingFluid.Properties(VOID_TEARS_TYPE, ModFluids.VOID_TEARS, ModFluids.FLOWING_VOID_TEARS)
                .block(ModFluids.VOID_TEARS_BLOCK).bucket(ModDrifters.VOID_TEARS_BUCKET).slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(20).explosionResistance(100F);
    }

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> VOID_TEARS = FLUIDS.register("void_tears", () -> new BaseFlowingFluid.Source(props()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_VOID_TEARS =
            FLUIDS.register("flowing_void_tears", () -> new BaseFlowingFluid.Flowing(props()));

    public static final DeferredBlock<VoidTearsBlock> VOID_TEARS_BLOCK = ModBlocks.BLOCKS.register("void_tears",
            () -> new VoidTearsBlock(VOID_TEARS.get(), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).replaceable()
                    .noCollission().strength(100.0F).pushReaction(PushReaction.DESTROY).noLootTable().liquid().lightLevel(s -> s.getValue(net.minecraft.world.level.block.LiquidBlock.LEVEL) == 8 ? 8 : 2) /* falling tears shine */));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }
}
