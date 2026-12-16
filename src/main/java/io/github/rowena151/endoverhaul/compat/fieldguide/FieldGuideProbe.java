package io.github.rowena151.endoverhaul.compat.fieldguide;

import com.evandev.fieldguide.server.ServerFieldGuideManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Asks a loaded Field Guide what it made of the End's creatures. Only class-loaded when Field Guide is present (the
 * game test checks {@code ModList} first); everything else the mod gives Field Guide is plain data (lang, tags and
 * {@code data/endoverhaul/fieldguide/...}).
 */
public final class FieldGuideProbe {
    private FieldGuideProbe() {}

    /** The creatures among {@code ids} that Field Guide has no entry for; empty when every one is in the guide. */
    public static List<ResourceLocation> missing(Collection<ResourceLocation> ids) {
        ServerFieldGuideManager guide = ServerFieldGuideManager.getInstance();
        List<ResourceLocation> out = new ArrayList<>();
        for (ResourceLocation id : ids) {
            ResourceLocation prefixed = ResourceLocation.fromNamespaceAndPath("entity", id.getNamespace() + "/" + id.getPath());
            if (!guide.hasEntry(prefixed) && !guide.hasEntry(id)) out.add(id);
        }
        return out;
    }

    /** Spawn biomes Field Guide was given for {@code id} (from {@code fieldguide/biome_modifiers}), as biome ids. */
    public static List<String> biomes(ResourceLocation id) {
        List<String> out = new ArrayList<>();
        for (String s : ServerFieldGuideManager.getInstance().getBiomeAdditions()) {
            int bar = s.indexOf('|');
            if (bar > 0 && (s.substring(0, bar).equals(id.toString()) || s.substring(0, bar).equals("entity:" + id.getNamespace() + "/" + id.getPath())))
                out.add(s.substring(bar + 1));
        }
        return out;
    }
}
