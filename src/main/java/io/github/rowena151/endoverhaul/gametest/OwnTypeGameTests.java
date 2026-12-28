package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Every entity of ours has its own type from Entity's constructor on. Vanilla's EnderDragon passes on a type of its own there;
 * BadOptimizations keeps the renderer of the type it sees at that moment, and drew our dragon as vanilla's (Rowen, 2026-12-28).
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class OwnTypeGameTests {
    private OwnTypeGameTests() {}

    @GameTest(template = "empty5")
    public static void everyEntityHasItsOwnTypeAsItIsMade(GameTestHelper h) {
        Map<Entity, EntityType<?>> made = new java.util.IdentityHashMap<>();
        // posted at the end of Entity's own constructor, before any subclass's
        Consumer<EntityEvent.EntityConstructing> watch = e -> made.put(e.getEntity(), e.getEntity().getType());
        List<String> wrong = new ArrayList<>();
        int ours = 0;
        NeoForge.EVENT_BUS.addListener(EntityEvent.EntityConstructing.class, watch);
        try {
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(EndOverhaul.MODID)) continue;
                Entity e = type.create(h.getLevel());
                if (e == null) continue;
                ours++;
                if (made.get(e) != type || e.getType() != type) wrong.add(EntityType.getKey(type).getPath() + " was made as " + made.get(e) + " and is " + e.getType());
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(watch);
        }
        h.assertTrue(ours > 40, "only " + ours + " of our entities could be made");
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        h.succeed();
    }
}
