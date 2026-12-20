package io.github.rowena151.endoverhaul.advancement;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's advancement triggers (data/endoverhaul/advancement; docs/03, Discovery). All fire on the server only. */
public final class ModTriggers {
    private ModTriggers() {}

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, EndOverhaul.MODID);

    public static final DeferredHolder<CriterionTrigger<?>, EndMomentTrigger> END_MOMENT = TRIGGERS.register("end_moment", EndMomentTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, WellOfferingTrigger> WELL_OFFERING = TRIGGERS.register("well_offering", WellOfferingTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, HollowFateTrigger> HOLLOW_FATE = TRIGGERS.register("hollow_fate", HollowFateTrigger::new);

    public static void register(IEventBus bus) {
        TRIGGERS.register(bus);
    }
}
