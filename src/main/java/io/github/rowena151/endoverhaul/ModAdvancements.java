package io.github.rowena151.endoverhaul;

import io.github.rowena151.endoverhaul.advancement.HollowFateTrigger;
import io.github.rowena151.endoverhaul.advancement.ModTriggers;
import io.github.rowena151.endoverhaul.advancement.Moment;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Fires the mod's advancement triggers ({@link ModTriggers}) from the code that makes each thing happen. Every method
 * takes any entity and does nothing unless it is a real server player (never a machine's fake player).
 */
public final class ModAdvancements {
    private ModAdvancements() {}

    private static ServerPlayer player(Entity e) {
        return e instanceof ServerPlayer p && !(e instanceof FakePlayer) ? p : null;
    }

    public static void moment(Entity who, Moment m) {
        ServerPlayer p = player(who);
        if (p != null) ModTriggers.END_MOMENT.get().trigger(p, m);
    }

    public static void offering(Entity who, ItemStack offered) {
        ServerPlayer p = player(who);
        if (p != null && !offered.isEmpty()) ModTriggers.WELL_OFFERING.get().trigger(p, offered);
    }

    public static void hollow(Entity who, HollowFateTrigger.Fate fate) {
        ServerPlayer p = player(who);
        if (p != null) ModTriggers.HOLLOW_FATE.get().trigger(p, fate);
    }
}
