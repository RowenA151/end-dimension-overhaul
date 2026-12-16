package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.mount.Mounts;
import io.github.rowena151.endoverhaul.mount.Tether;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Mounts and handling (T17): the Chorus Saddle and the Tether Lead. */
public final class ModMounts {
    private ModMounts() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    /** Fits a Void Drifter or a tamed Vaulter (entity tag endoverhaul:chorus_saddleable). */
    public static final DeferredItem<Item> CHORUS_SADDLE = ITEMS.register("chorus_saddle", () -> new TooltipItem(new Item.Properties().stacksTo(1)));
    /** An End lead: holds through blinks and long drifts, and snaps only far out. */
    public static final DeferredItem<Item> TETHER_LEAD = ITEMS.register("tether_lead", () -> new TooltipItem(new Item.Properties()));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        Mounts.register();
        Tether.register();
    }
}
