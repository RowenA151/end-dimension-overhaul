package io.github.rowena151.endoverhaul.compat;

import com.teamremastered.endrem.config.ConfigHandler;
import com.teamremastered.endrem.item.EREnderEye;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * End Remastered (optional; Rowen 2026-12-23: "we will not take normal ender eyes. A random will be placed and they will
 * require one"). It turns Eyes of Ender away from vanilla's End portal frames and has players hunt its own eyes, no two
 * alike in one portal. Our 2×2 frame follows it: random eyes of its stand in the sockets, all but one
 * ({@code stronghold.endRemasteredEmpty}), and only one of its eyes that the frame doesn't hold yet fits there. The mod's
 * own setting that lets Eyes of Ender into frames holds for ours too.
 */
public final class EndRemastered {
    private EndRemastered() {}

    public static final String MODID = "endrem";
    /** The block it puts in place of a vanilla End portal frame that takes one of its eyes. */
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(MODID, "ancient_portal_frame");

    /** Read once, the first time a frame is built or used: long after items are registered, and safe from any world-gen thread. */
    private static final class Eyes {
        /** Every eye of its, other mods' and its config's too, in the order of their names. */
        static final List<Item> ALL = OptionalMod.get(MODID, "eyes in the Threshold frame",
                () -> BuiltInRegistries.ITEM.entrySet().stream().filter(e -> e.getValue() instanceof EREnderEye)
                        .sorted(java.util.Comparator.comparing(e -> e.getKey().location())).map(java.util.Map.Entry::getValue).toList(), List.of());
        static final boolean ENDER_EYES_FIT = OptionalMod.get(MODID, "setting for Eyes of Ender", () -> ConfigHandler.USE_EYE_OF_ENDER, false);
    }

    /** Whether our frames ask for its eyes. */
    public static boolean active() {
        return !Eyes.ALL.isEmpty();
    }

    /** Whether a plain Eye of Ender fits our frames. */
    public static boolean enderEyesFit() {
        return !active() || Eyes.ENDER_EYES_FIT;
    }

    public static boolean isEye(ItemStack stack) {
        return Eyes.ALL.contains(stack.getItem());
    }

    /** How many different eyes there are. */
    public static int kinds() {
        return Eyes.ALL.size();
    }

    /** Up to {@code count} different eyes, the same for the same seed; none without the mod. */
    public static List<Item> pick(int count, long seed) {
        List<Item> all = new ArrayList<>(Eyes.ALL);
        Collections.shuffle(all, new Random(seed));
        return List.copyOf(all.subList(0, Math.clamp(count, 0, all.size())));
    }

    /** Whether {@code s} is its End portal frame, which stands in for vanilla's once it holds one of its eyes. */
    public static boolean isPortalFrame(BlockState s) {
        return ModList.get().isLoaded(MODID) && BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(FRAME);
    }
}
