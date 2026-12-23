package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Neighbouring glowing blocks share a lamp under the shader packs that trace the light of every one (Rethinking Voxels and
 * its kin, Better Voxels). The End glows in sheets, not in torches: the crying obsidian of one view of the Obsidian Wastes
 * took such a pack from 40 frames a second to 15 (Rowen's laptop, 2026-12-23). Such a pack enters a block's light at the middle
 * of the block, which Iris tells it with every vertex; the glowing blocks of one kind in a cube of two by two by two all name
 * the same middle, so their light is one lamp, in the first of them. How the blocks themselves look does not change.
 * Read while sections are built, on their threads ({@code mixin/SodiumSharedLampsMixin}).
 */
public final class SharedLamps {
    private SharedLamps() {}

    /** Packs whose name holds this trace every lamp. */
    private static final String TRACING = "voxel";
    /** Light from which on such a pack takes a block for a lamp. */
    private static final int LAMP = 7;

    private static volatile boolean on;

    static void register() {
        // before any section of this frame is built; a change of pack builds them all anew
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> on = LookConfig.LAMPS_SHARED.get() >= 1 && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.dimension() == Level.END && DeckMesh.shaderPackInUse()
                && PackScale.packName().toLowerCase(java.util.Locale.ROOT).contains(TRACING));
    }

    private static volatile boolean told;

    /** Says once that it works: nothing else shows that Sodium and Iris are as the mixin knows them. */
    public static void shared() {
        if (told) return;
        told = true;
        EndOverhaul.LOGGER.info("Glowing blocks share lamps under this shader pack");
    }

    public static boolean on() {
        return on;
    }

    /** The block whose lamp {@code state} at {@code pos} shares: {@code pos} itself for a lamp of its own, or no lamp at all. */
    public static BlockPos lamp(BlockGetter level, BlockState state, BlockPos pos) {
        if (state.getLightEmission() < LAMP || !ours(state)) return pos;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int open = -1;
        for (int i = 0; i < 8; i++) { // the cube lies in one section, so what is in it is always built together
            at.set((pos.getX() & ~1) + (i & 1), (pos.getY() & ~1) + (i >> 1 & 1), (pos.getZ() & ~1) + (i >> 2));
            if (at.equals(pos)) return pos;
            BlockState there = level.getBlockState(at);
            if (!there.is(state.getBlock()) || there.getLightEmission() < LAMP) continue;
            int its = open(level, at);
            if (its == 0) continue; // walled in, it would light nothing
            if (open < 0) open = open(level, pos);
            // open to the same side, or touching: else one could light a cave and the other the ground above it
            if ((its & open) != 0 || at.distManhattan(pos) == 1) return at;
        }
        return pos;
    }

    private static boolean ours(BlockState state) {
        // a Tearspout's spray stands so high over its block that a neighbour's middle is out of reach for Iris (two blocks)
        return state.is(Blocks.CRYING_OBSIDIAN)
                || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(EndOverhaul.MODID) && !(state.getBlock() instanceof TearspoutBlock);
    }

    /** The faces of it that can be seen, a bit for each. */
    private static int open(BlockGetter level, BlockPos at) {
        int open = 0;
        for (Direction d : Direction.values()) {
            BlockPos beside = at.relative(d);
            if (!level.getBlockState(beside).isSolidRender(level, beside)) open |= 1 << d.ordinal();
        }
        return open;
    }
}
