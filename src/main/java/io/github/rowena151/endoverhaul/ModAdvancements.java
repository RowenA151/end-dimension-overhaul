package io.github.rowena151.endoverhaul;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Awards the mod's code-driven advancements (data/endoverhaul/advancement, criteria named after the advancement, trigger
 * {@code minecraft:impossible}). Awarding one already done does nothing.
 */
public final class ModAdvancements {
    private ModAdvancements() {}

    public static void award(ServerPlayer p, String id) {
        AdvancementHolder adv = p.server.getAdvancements().get(EndOverhaul.id(id));
        if (adv != null && !p.getAdvancements().getOrStartProgress(adv).isDone()) p.getAdvancements().award(adv, id);
    }
}
