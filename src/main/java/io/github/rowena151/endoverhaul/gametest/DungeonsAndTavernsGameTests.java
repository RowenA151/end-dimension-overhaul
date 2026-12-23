package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Dungeons and Taverns (optional, mod id {@code mr_dungeons_andtaverns}): its End Castle, End Lighthouse and End Ship
 * are overridden to no biomes, so they never place in our End and no End structure set of its is live there; their
 * advancements are gone; Eyes of Ender still mean the Threshold Strongholds; its Overworld structures are untouched.
 * Without the mod none of the overrides load.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DungeonsAndTavernsGameTests {
    private DungeonsAndTavernsGameTests() {}

    static final String MODID = "mr_dungeons_andtaverns";
    /** The End Castle and End Ship by themselves (retired by its author, still on Modrinth for 1.21.1). */
    static final String CASTLE = "mr_dungeons_andtavernsendcastlestandalone";
    static final List<String> END_STRUCTURES = List.of("end_castle", "end_lighthouse", "end_ship");
    static final List<String> END_ADVANCEMENTS = List.of("end/find_end_castle", "end/find_end_lighthouse", "end/find_end_ship", "end/kill_phantom_boss");

    private static ResourceLocation dnt(String path) {
        return ResourceLocation.fromNamespaceAndPath("nova_structures", path);
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void dungeonsAndTavernsStaysOutOfTheEnd(GameTestHelper h) {
        boolean loaded = ModList.get().isLoaded(MODID), castle = ModList.get().isLoaded(CASTLE);
        var server = h.getLevel().getServer();
        var structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String s : END_STRUCTURES) {
            var structure = structures.get(dnt(s));
            if (!loaded && !(castle && !s.equals("end_lighthouse"))) h.assertTrue(structure == null, dnt(s) + " loaded without Dungeons and Taverns");
            else h.assertTrue(structure != null && structure.biomes().size() == 0, dnt(s) + " can still place: " + (structure == null ? "missing" : structure.biomes().size() + " biomes"));
        }
        var end = server.getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        for (var set : end.getChunkSource().getGeneratorState().possibleStructureSets())
            h.assertTrue(!set.unwrapKey().map(k -> k.location().getNamespace().equals("nova_structures")).orElse(false),
                    "a Dungeons and Taverns structure set is live in the End: " + set.unwrapKey().orElseThrow().location());
        for (String a : END_ADVANCEMENTS)
            h.assertTrue(server.getAdvancements().get(dnt(a)) == null, dnt(a) + " is an advancement for a structure that never places");
        var eyeTag = structures.getTag(StructureTags.EYE_OF_ENDER_LOCATED).orElseThrow();
        h.assertTrue(eyeTag.stream().noneMatch(st -> st.is(dnt("end_castle"))), "Eyes of Ender look for the End Castle");
        h.assertTrue(eyeTag.stream().anyMatch(st -> st.is(EndOverhaul.id("threshold_stronghold"))), "Eyes of Ender lost the Threshold Strongholds");
        if (loaded) {
            var tavern = structures.get(dnt("tavern_oak"));
            h.assertTrue(tavern != null && tavern.biomes().size() > 0, "Dungeons and Taverns' Overworld taverns were touched");
            h.assertTrue(structures.getTag(net.minecraft.tags.TagKey.create(Registries.STRUCTURE, dnt("end_castle"))).isPresent(), "its end_castle structure tag failed to load");
        }
        h.succeed();
    }
}
