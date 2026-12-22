package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Alex's Mobs (optional): its rules load only with it, its End creatures keep to their biomes, its Void Worm leaves the
 * dragon be and its machines don't copy ours. Run with {@code -PwithAlexsMobs}; without it these pass on the tags alone.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class AlexsMobsGameTests {
    private AlexsMobsGameTests() {}

    /** Where each of its End creatures lives, of our biomes; nothing else of its may spawn in them. */
    private static final Map<String, Set<String>> HOMES = Map.of(
            "endergrade", Set.of("chorus_grove", "duskcap_forest", "breath_fen"),
            "cosmic_cod", Set.of("void_kelp_forest", "ribbons", "inverted_shelf"),
            "cosmaw", Set.of("void_kelp_forest", "ribbons", "end_wastes"),
            "spectre", Set.of("end_wastes", "ribbons", "crystal_shelf"),
            "enderiophage", Set.of("duskcap_forest", "obsidian_wastes"));

    @GameTest(template = "empty5", batch = "compat")
    public static void alexsMobsRulesLoadOnlyWithIt(GameTestHelper h) {
        boolean am = AlexsMobsCompat.loaded();
        var biome = h.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        for (String m : List.of("endergrade", "cosmic_cod", "cosmaw", "spectre", "enderiophage", "farseer")) {
            var id = EndOverhaul.id("compat/alexsmobs/no_" + m);
            h.assertTrue(biome.containsKey(id) == am, id + (am ? " didn't load with" : " loaded without") + " Alex's Mobs");
        }
        var cities = EndOverhaul.id("compat/alexsmobs/city_endermen");
        h.assertTrue(h.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.STRUCTURE_MODIFIERS).containsKey(cities) == am, cities + " with Alex's Mobs " + am);
        int creatures = 0;
        for (var ignored : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(AlexsMobsCompat.END_CREATURES)) creatures++;
        h.assertTrue(creatures == (am ? HOMES.size() : 0), "its End creatures in the tag: " + creatures);
        // a wrong id drops the whole tag
        h.assertTrue(BuiltInRegistries.ITEM.getTagOrEmpty(AlexsMobsCompat.NOT_TRANSMUTED).iterator().hasNext(), "the not_transmuted tag is empty");
        h.assertTrue(BuiltInRegistries.ITEM.getTagOrEmpty(AlexsMobsCompat.NOT_COPIED).iterator().hasNext(), "the not_copied tag is empty");
        h.succeed();
    }

    /** Read off the biomes as the game spawns from them, so a creature a port adds to the End shows up here. */
    @GameTest(template = "empty5", batch = "compat")
    public static void alexsMobsKeepToTheirBiomes(GameTestHelper h) {
        if (!AlexsMobsCompat.loaded()) {
            h.succeed();
            return;
        }
        Map<String, Set<String>> found = new TreeMap<>();
        for (var b : h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).holders().toList()) {
            if (!b.key().location().getNamespace().equals(EndOverhaul.MODID)) continue;
            for (MobCategory c : MobCategory.values())
                for (var s : b.value().getMobSettings().getMobs(c).unwrap())
                    if (AlexsMobsCompat.isTheirs(s.type))
                        found.computeIfAbsent(BuiltInRegistries.ENTITY_TYPE.getKey(s.type).getPath(), k -> new TreeSet<>()).add(b.key().location().getPath());
        }
        EndOverhaul.LOGGER.info("Alex's Mobs in our biomes: {}", found);
        h.assertTrue(found.equals(HOMES), "its creatures in our biomes: " + found);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void alexsMobsSpareTheDragonAndTheFirst(GameTestHelper h) {
        if (!AlexsMobsCompat.loaded()) {
            h.succeed();
            return;
        }
        Mob worm = mob(h, "void_worm");
        Mob bear = mob(h, "grizzly_bear");
        LivingEntity first = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 2, 1));
        LivingEntity dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
        LivingEntity cow = h.spawn(EntityType.COW, new BlockPos(3, 2, 1));
        dragon.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2, 3, 2)));
        worm.setTarget(dragon);
        h.assertTrue(worm.getTarget() == null, "the Void Worm turned on the dragon");
        bear.setTarget(first);
        h.assertTrue(bear.getTarget() == null, "a Grizzly Bear turned on the First");
        bear.setTarget(cow);
        h.assertTrue(bear.getTarget() == cow, "a Grizzly Bear can't hunt any more");
        float life = first.getHealth();
        first.hurt(h.getLevel().damageSources().mobAttack(bear), 4);
        h.assertTrue(first.getHealth() == life, "a Grizzly Bear hurt the First");
        cow.hurt(h.getLevel().damageSources().mobAttack(bear), 4);
        h.assertTrue(cow.getHealth() < cow.getMaxHealth(), "a Grizzly Bear can't hurt a cow any more");
        worm.discard();
        h.succeed();
    }

    /** Never added to the world: a whole Void Worm has no room in a test's box. */
    private static Mob mob(GameTestHelper h, String id) {
        var e = BuiltInRegistries.ENTITY_TYPE.get(AlexsMobsCompat.id(id)).create(h.getLevel());
        if (!(e instanceof Mob m)) throw new net.minecraft.gametest.framework.GameTestAssertException("no mob alexsmobs:" + id);
        m.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2, 2, 2)));
        return m;
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void alexsMobsDontCopyOurTreasures(GameTestHelper h) throws ReflectiveOperationException {
        if (!AlexsMobsCompat.loaded()) {
            h.succeed();
            return;
        }
        Class<?> config = Class.forName("com.github.alexthe666.alexsmobs.config.AMConfig");
        List<?> table = (List<?>) config.getField("transmutationBlacklist").get(null);
        List<?> cream = (List<?>) config.getField("mimicreamBlacklist").get(null);
        h.assertTrue(table.contains("endoverhaul:trial_key"), "its Transmutation Table can make Trial Keys: " + table);
        h.assertTrue(cream.contains("endoverhaul:dragonwing_elytra"), "its Mimicream can copy the Dragonwing Elytra: " + cream);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void aCosmawCatchesItsOwnerAboveTheTears(GameTestHelper h) {
        var end = h.getLevel().getServer().getLevel(Level.END);
        var here = EntityType.ARMOR_STAND.create(h.getLevel());
        h.assertTrue(AlexsMobsCompat.fallHeight(here, -30) == -30, "a fall outside the End changed");
        if (end != null) {
            var there = EntityType.ARMOR_STAND.create(end);
            h.assertTrue(AlexsMobsCompat.fallHeight(there, -30) <= -50, "a Cosmaw waits too long");
            h.assertTrue(AlexsMobsCompat.fallHeight(there, 60) == 60, "a Cosmaw catches an owner who stands on the islands");
        }
        h.succeed();
    }
}
