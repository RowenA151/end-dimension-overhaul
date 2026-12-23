package io.github.rowena151.endoverhaul.compat.workstations;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.OptionalMod;
import net.mehvahdjukaar.moonlight.api.set.BlockSetAPI;
import net.mehvahdjukaar.moonlight.api.set.wood.WoodType;

/**
 * Tells Moonlight that chorus is a wood, so the mods that build on its list treat it like oak: Sawmill cuts it, and Every
 * Compat gives it a crafting table, chest and the rest of whatever variant mods are in the game. Moonlight finds woods by
 * name and looks for a "chorus_log", but ours is Chorus Pith.
 */
public final class ChorusWoodType {
    private ChorusWoodType() {}

    /** From the mod constructor: Moonlight gathers its woods once every block is registered. */
    public static void register() {
        OptionalMod.run("moonlight", "chorus as a wood", () -> Finder.add());
    }

    /** Apart, so that Moonlight's classes load only with the mod. */
    private static final class Finder {
        static void add() {
            var chorus = new WoodType.Finder(EndOverhaul.id("chorus"));
            chorus.planks(EndOverhaul.id("chorus_planks"));
            chorus.log(EndOverhaul.id("chorus_pith"));
            chorus.addChild("wood", EndOverhaul.id("chorus_wood"));
            chorus.addChild("stripped_log", EndOverhaul.id("stripped_chorus_pith"));
            BlockSetAPI.addBlockTypeFinder(WoodType.class, chorus);
        }
    }
}
