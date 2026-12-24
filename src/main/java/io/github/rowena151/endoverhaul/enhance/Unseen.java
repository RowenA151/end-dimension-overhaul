package io.github.rowena151.endoverhaul.enhance;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Creatures that can't tell who hit them just now (Hushed). Server thread only; bosses always know. */
final class Unseen {
    private Unseen() {}

    private record Lost(UUID who, long until) {}

    private static final Map<LivingEntity, Lost> LOST = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(Unseen::notices);
    }

    /** {@code by} is out of {@code mob}'s mind for {@code ticks}. */
    static void lose(LivingEntity mob, LivingEntity by, int ticks) {
        if (!(mob instanceof Mob m) || !Blows.moves(mob) || ticks <= 0) return;
        LOST.remove(mob);
        LOST.put(mob, new Lost(by.getUUID(), mob.level().getGameTime() + ticks));
        if (m.getTarget() == by) m.setTarget(null);
        Blows.later(() -> { // the hit says who after this; it would tell its kin
            if (m.getLastHurtByMob() == by) m.setLastHurtByMob(null);
        });
        if (m.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET)) m.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
        m.getNavigation().stop();
    }

    private static void notices(LivingChangeTargetEvent e) {
        LivingEntity to = e.getNewAboutToBeSetTarget();
        if (to == null || LOST.isEmpty()) return;
        Lost l = LOST.get(e.getEntity());
        if (l == null) return;
        if (e.getEntity().level().getGameTime() >= l.until) LOST.remove(e.getEntity());
        else if (l.who.equals(to.getUUID())) e.setCanceled(true);
    }
}
