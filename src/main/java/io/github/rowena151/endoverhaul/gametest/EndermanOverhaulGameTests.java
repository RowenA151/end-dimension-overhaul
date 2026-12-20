package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.EndermanOverhaulCompat;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Enderman Overhaul (optional): its spawn rules load only with it, its End variants are in our tag only when it is
 * there, and our own Endermen are never taken for its.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EndermanOverhaulGameTests {
    private EndermanOverhaulGameTests() {}

    @GameTest(template = "empty5", batch = "compat")
    public static void spawnRulesLoadOnlyWithEndermanOverhaul(GameTestHelper h) {
        boolean eo = EndermanOverhaulCompat.loaded();
        var modifiers = h.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        for (String m : List.of("living_end_endermen", "no_end_islands_hunters")) {
            var id = ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "compat/endermanoverhaul/" + m);
            h.assertTrue(modifiers.containsKey(id) == eo, id + (eo ? " didn't load with" : " loaded without") + " Enderman Overhaul");
        }
        int variants = 0;
        for (var holder : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(EndermanOverhaulCompat.END_VARIANTS)) {
            variants++;
            h.assertTrue(EndermanOverhaulCompat.isTheirs(holder.value()), "a non-Enderman-Overhaul type in its tag: " + holder);
        }
        h.assertTrue(eo ? variants == 2 : variants == 0, "End variants in the tag: " + variants);
        h.assertFalse(EndermanOverhaulCompat.isTheirs(EntityType.ENDERMAN), "vanilla's Enderman taken for Enderman Overhaul's");
        h.assertFalse(EndermanOverhaulCompat.isTheirs(io.github.rowena151.endoverhaul.registry.ModAberrant.ABERRANT.get()), "the Aberrant taken for Enderman Overhaul's");
        h.succeed();
    }

    /** Its Endermen never turn on the First (run with Enderman Overhaul in the mods folder; passes trivially without). */
    @GameTest(template = "empty5", batch = "compat")
    public static void itsEndermenSpareTheFirst(GameTestHelper h) {
        if (!EndermanOverhaulCompat.loaded()) {
            h.succeed();
            return;
        }
        var type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath(EndermanOverhaulCompat.MODID, "end_enderman"));
        var first = h.spawn(io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(), new net.minecraft.core.BlockPos(1, 2, 1));
        if (!(h.spawn(type, new net.minecraft.core.BlockPos(3, 2, 3)) instanceof net.minecraft.world.entity.Mob man)) {
            h.fail("its End Enderman is not a mob");
            return;
        }
        man.setTarget(first);
        h.assertTrue(man.getTarget() == null, "its Enderman turned on the First");
        h.succeed();
    }
}
